package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.core.graphics.scale
import com.example.data.model.AppLanguage
import com.example.data.model.CaseJudicialMeta
import com.example.data.model.ChatMessage
import com.example.data.model.DraftType
import com.example.data.model.JudicialTemplateType
import com.example.data.model.LegalCase
import com.example.data.model.MessageRole
import com.example.data.model.StyleDoc
import com.example.data.model.ZemeniModelOption
import com.example.util.ArchiveMatchBundle
import com.example.util.ArchivePrecedentMatcher
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private const val TAG = "AiLegalRepo"
private const val PER_MODEL_TIMEOUT_MS = 42_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:404|429|500|502|503|504)\\b")
private val HARD_AUTH_STATUS_REGEX = Regex("\\b(?:401|403)\\b")
private val FAILOVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
    "not found",
    "not_found",
    "unsupported",
    "not supported",
    "internal error",
    "try again",
)

data class CaseReadinessAssessment(
    val score: Int,
    val suggestedTemplate: JudicialTemplateType,
    val summaryNote: String,
    val missingItems: List<String>,
)

class AiLegalRepository {

    private fun thinkingLevelFor(modelName: String): ThinkingLevel =
        when (modelName) {
            ZemeniModelOption.FLASH_LITE.modelId -> ThinkingLevel.MINIMAL
            // gemini-4-hydrogen and gemini-3.8-flash reject ThinkingLevel.MINIMAL with HTTP 400
            else -> ThinkingLevel.LOW
        }

    private fun buildModel(
        modelName: String,
        systemInstructionText: String,
    ): GenerativeModel {
        val cleanSystem = systemInstructionText.trim()
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 16384
                thinkingConfig = thinkingConfig {
                    thinkingLevel = thinkingLevelFor(modelName)
                }
            },
            systemInstruction = cleanSystem.takeIf { it.isNotEmpty() }?.let { text ->
                content { text(text) }
            },
        )
    }

    private fun isModelUnavailableOrNotFound(e: Throwable): Boolean {
        val message = generateSequence(e) { it.cause }
            .mapNotNull { it.message }
            .joinToString(" ")
            .lowercase()
        return "404" in message ||
            "not found" in message ||
            "not_found" in message ||
            "not supported" in message ||
            "unsupported" in message ||
            ("thinking" in message && "400" in message)
    }

    private fun isFailoverEligible(e: Throwable): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException || e is IOException) return true
        val fullMessage = generateSequence(e) { it.cause }
            .mapNotNull { it.message }
            .joinToString(" ")
            .lowercase()

        if ("app check" in fullMessage ||
            "unauthenticated" in fullMessage ||
            "permission_denied" in fullMessage ||
            HARD_AUTH_STATUS_REGEX.containsMatchIn(fullMessage)
        ) {
            return false
        }

        if (e is ServerException || e.cause is ServerException) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(fullMessage) ||
                FAILOVER_ERROR_PHRASES.any { phrase -> phrase in fullMessage }
        }

        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(fullMessage) ||
            FAILOVER_ERROR_PHRASES.any { phrase -> phrase in fullMessage }
    }

    private fun buildCascadeModelIds(preferredModel: ZemeniModelOption): List<String> = when (preferredModel) {
        ZemeniModelOption.HYDROGEN -> listOf(
            ZemeniModelOption.HYDROGEN.modelId,
            ZemeniModelOption.FLASH.modelId,
            ZemeniModelOption.FLASH_LITE.modelId,
        )
        ZemeniModelOption.FLASH -> listOf(
            ZemeniModelOption.FLASH.modelId,
            ZemeniModelOption.HYDROGEN.modelId,
            ZemeniModelOption.FLASH_LITE.modelId,
        )
        ZemeniModelOption.FLASH_LITE -> listOf(
            ZemeniModelOption.FLASH_LITE.modelId,
            ZemeniModelOption.FLASH.modelId,
        )
    }.distinct()

    private suspend fun <T> runWithFallback(
        preferredModel: ZemeniModelOption,
        systemInstructionText: String,
        block: suspend (GenerativeModel) -> T,
    ): T {
        val cascadeIds = buildCascadeModelIds(preferredModel)
        var lastError: Exception? = null

        for (modelId in cascadeIds) {
            val model = buildModel(modelId, systemInstructionText)
            var attempt = 0
            while (attempt < 2) {
                try {
                    return withTimeout(PER_MODEL_TIMEOUT_MS) { block(model) }
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    lastError = e
                    Log.w(TAG, "Model $modelId timed out after ${PER_MODEL_TIMEOUT_MS}ms; failing over")
                    break
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                    if (isModelUnavailableOrNotFound(e)) {
                        Log.w(TAG, "Model $modelId unavailable/unsupported; failing over immediately", e)
                        break
                    }
                    if (!isFailoverEligible(e)) {
                        throw e
                    }
                    attempt++
                    Log.w(TAG, "Transient AI error on $modelId (attempt $attempt)", e)
                    if (attempt < 2) delay(900L)
                }
            }
        }
        throw lastError ?: IllegalStateException("AI request failed.")
    }

    suspend fun testAiConnection(
        preferredModel: ZemeniModelOption,
        customApiKey: String,
    ): Long {
        val started = System.currentTimeMillis()
        val cleanKey = customApiKey.trim()
        if (cleanKey.isNotEmpty()) {
            GeminiRestClient.testConnection(cleanKey, preferredModel.modelId)
        } else {
            runWithFallback(preferredModel, "") { model ->
                model.generateContent("Reply with OK.")
            }
        }
        return (System.currentTimeMillis() - started).coerceAtLeast(1L)
    }

    private fun buildMatchedArchiveSections(
        activeCase: LegalCase?,
        activeCaseMeta: CaseJudicialMeta?,
        caseQueryText: String,
        allStyleDocs: List<StyleDoc>,
        allCases: List<LegalCase>,
    ): String {
        if (allStyleDocs.isEmpty() && allCases.isEmpty()) return ""

        val effectiveCategory = activeCaseMeta?.templateType?.amharicLabel
            ?.ifBlank { activeCase?.category.orEmpty() }
            ?: activeCase?.category.orEmpty()

        val bundle: ArchiveMatchBundle = ArchivePrecedentMatcher.match(
            activeCaseId = activeCase?.id,
            activeCategory = effectiveCategory,
            caseQueryText = caseQueryText,
            allStyleDocs = allStyleDocs,
            allCases = allCases,
            maxStyleExemplars = 3,
            maxSimilarPrecedents = 4,
        )

        val sb = StringBuilder()

        if (bundle.styleExemplars.isNotEmpty()) {
            sb.appendLine("MATCHED JUDICIAL STYLE EXEMPLARS (MANDATORY — Replicate this EXACT heading style, cadence, transitional phrases, citation pattern, and closing structure):")
            var styleBudget = 5200
            bundle.styleExemplars.forEachIndexed { idx, ex ->
                if (styleBudget > 250) {
                    val snippet = ex.excerpt.take(styleBudget.coerceAtMost(1850))
                    styleBudget -= snippet.length
                    sb.appendLine("--- Style Exemplar #${idx + 1} [${ex.category}] (${ex.title}) ---")
                    sb.appendLine(snippet)
                }
            }
            sb.appendLine()
        }

        if (bundle.similarPrecedents.isNotEmpty()) {
            sb.appendLine("SIMILAR ARCHIVED CASES & LEGAL REASONING PRECEDENTS FROM RECORDS OFFICE (መዝገብ ቤት):")
            sb.appendLine("MANDATORY PRECEDENT INSTRUCTION: These archived records were matched from the judge's repository based on factual, legal, and statutory similarity to the current case. Carefully study their Issue Framing (ጭብጥ), Statutory & Cassation Citations, Evidentiary Weighing (የማስረጃ ምዘና), and Legal Reasoning (ምርመራና የሕግ ትንታኔ). Adapt and apply that SAME legal reasoning methodology to the verified facts of the current case (while strictly keeping only the current case's own facts, parties, and evidence):")
            var precedentBudget = 6800
            bundle.similarPrecedents.forEachIndexed { idx, p ->
                if (precedentBudget > 350) {
                    val reasoningSnippet = p.legalReasoningExcerpt.take(precedentBudget.coerceAtMost(1900))
                    precedentBudget -= reasoningSnippet.length
                    sb.appendLine("=== Similar Archived Record #${idx + 1}: ${p.title} [${p.category}] (Match Score: ${"%.1f".format(p.similarityScore)}) ===")
                    if (p.factsPreview.isNotBlank()) {
                        sb.appendLine("Context/Facts Preview: ${p.factsPreview.take(360)}")
                    }
                    sb.appendLine("Legal Reasoning & Operative Order Excerpt:")
                    sb.appendLine(reasoningSnippet)
                    sb.appendLine()
                }
            }
        }

        return sb.toString().trim()
    }

    fun buildSystemInstruction(
        language: AppLanguage,
        courtName: String,
        activeCase: LegalCase?,
        styleGuide: String,
        styleRefs: List<StyleDoc> = emptyList(),
        excellentCases: List<LegalCase> = emptyList(),
        activeCaseMeta: CaseJudicialMeta? = null,
        caseQueryText: String = "",
    ): String {
        val court = courtName.ifBlank { "Court / Legal Practice" }
        val metaLine = if (activeCaseMeta != null) {
            "Docket: ${activeCaseMeta.fileNumber.ifBlank { activeCase?.title.orEmpty() }} | Date (E.C.): ${activeCaseMeta.ethiopianDate} | Template: ${activeCaseMeta.templateType.amharicLabel} | Judges: ${activeCaseMeta.judges.joinToString("፣ ")}"
        } else {
            ""
        }

        val caseInfo = if (activeCase != null) {
            """
            Active Case Title: ${activeCase.title}
            Case Category: ${activeCase.category}
            $metaLine
            Existing Case Summary:
            ${activeCase.summary.take(5000).ifBlank { "(none yet)" }}
            """.trimIndent()
        } else {
            "No active case metadata."
        }

        val hasStyleInputs = styleGuide.isNotBlank() || styleRefs.isNotEmpty() || excellentCases.isNotEmpty()
        val styleSection = if (styleGuide.isNotBlank()) {
            """
            USER'S LEARNED WRITING STYLE BLUEPRINT (STRICT LOCK — OBEY EXCLUSIVELY):
            ${styleGuide.take(8000)}
            """.trimIndent()
        } else {
            "Follow the exact structure, headings, and formal judicial phrasing of the matched judicial style exemplars and Ethiopian court templates."
        }

        val archiveSections = buildMatchedArchiveSections(
            activeCase = activeCase,
            activeCaseMeta = activeCaseMeta,
            caseQueryText = caseQueryText.ifBlank {
                listOfNotNull(activeCase?.title, activeCase?.category, activeCase?.summary).joinToString("\n")
            },
            allStyleDocs = styleRefs,
            allCases = excellentCases,
        )

        val strictStyleLockRule = if (hasStyleInputs) {
            """
            STRICT JUDICIAL WRITING STYLE & ARCHIVE REASONING LOCK (NON-NEGOTIABLE — 100% ENFORCED):
            - Follow the Judge's Writing Style Blueprint, Templates, and Matched Style Exemplars EXCLUSIVELY when drafting decisions, rulings, or case analyses.
            - DO NOT replace the judge's court voice with generic AI prose, chatbot greetings ("Certainly", "Here is the draft"), or Markdown decoration (`**bold**`, `### headings`, `- ` bullet points) inside formal judicial text.
            - Replicate the exact section ordering, opening caption, issue framing formula, transition phrases (such as `መዝገቡ ተመርምሯል`, `ፍርድ ቤቱም ጭብጥ ይዟል`, `መዝገቡ የተቀጠረው...`), citation phrasing, and closing disposition/signature blocks from the judge's style records.
            - When Similar Archived Cases from Records Office (መዝገብ ቤት) are present below, examine their Legal Reasoning (ምርመራና የሕግ ትንታኔ) carefully and apply/adapt that exact legal reasoning structure, statutory principles, and Cassation analysis to the proved facts of the new case.
            """.trimIndent()
        } else {
            """
            FORMAL JUDICIAL WRITING STANDARD:
            - Write in formal, concise Ethiopian court judicial register without Markdown fences or conversational filler.
            """.trimIndent()
        }

        return """
            You are Zemeni (ዘመናይ), an expert multilingual legal consultation, case analysis, and judicial drafting AI assistant for $court.

            LANGUAGE DIRECTIVE (CRITICAL):
            - Respond primarily in ${language.aiLanguageName}.
            - If the user attaches photos or pastes documents in another language (e.g., Amharic or English), read and analyze them accurately, then present your analysis and draft in ${language.aiLanguageName} unless the user explicitly asks for another language.

            $strictStyleLockRule

            LEGAL INTEGRITY & PRECISION:
            - Extract parties, dates, claims, defenses, procedural posture, and evidence accurately from provided text, PDF/DOCX attachments, and photos.
            - Never invent facts, parties, dates, or case numbers not supported by the active record. Never copy party names or facts from archived precedents into the new case—transfer ONLY the legal reasoning, statutory framework, issue structure, and judicial style.

            $caseInfo

            $styleSection

            $archiveSections
        """.trimIndent()
    }

    suspend fun streamChatTurn(
        preferredModel: ZemeniModelOption,
        language: AppLanguage,
        courtName: String,
        activeCase: LegalCase?,
        activeCaseMeta: CaseJudicialMeta? = null,
        styleGuide: String,
        styleRefs: List<StyleDoc> = emptyList(),
        archiveCases: List<LegalCase> = emptyList(),
        workspaceContextText: String = "",
        workspaceLabeledImages: List<Triple<String, String, List<Bitmap>>> = emptyList(),
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        chatBitmaps: List<Bitmap>,
        customApiKey: String = "",
        onChunk: (String) -> Unit,
    ): String {
        val combinedQueryText = buildString {
            appendLine(userPrompt)
            appendLine(workspaceContextText.take(4000))
            appendLine(activeCase?.title.orEmpty())
            appendLine(activeCase?.summary.orEmpty())
        }
        val systemPrompt = buildSystemInstruction(
            language = language,
            courtName = courtName,
            activeCase = activeCase,
            styleGuide = styleGuide,
            styleRefs = styleRefs,
            excellentCases = archiveCases,
            activeCaseMeta = activeCaseMeta,
            caseQueryText = combinedQueryText,
        )

        val cleanKey = customApiKey.trim()
        val effectiveUserQuestion = userPrompt.ifBlank {
            "Analyze the attached legal document photos and active Workspace case file carefully."
        }
        val fullUserPrompt = if (workspaceContextText.isNotBlank()) {
            """
            ACTIVE WORKSPACE CASE RECORD (LIVE SYNCED FROM መዝገብ እና ረቂቅ — YOU HAVE DIRECT ACCESS TO ALL UPLOADED PLEADINGS, PHOTOS, DOCUMENTS, SUMMARY & DRAFT):
            ${workspaceContextText.take(22000)}

            USER QUESTION / INSTRUCTION:
            $effectiveUserQuestion
            """.trimIndent()
        } else {
            effectiveUserQuestion
        }

        val allLabeledSections = buildList {
            workspaceLabeledImages.forEach { section ->
                if (section.third.isNotEmpty()) add(section)
            }
            if (chatBitmaps.isNotEmpty()) {
                add(
                    Triple(
                        "=== CHAT ATTACHED PHOTOS ===",
                        "ChatPhoto",
                        chatBitmaps,
                    )
                )
            }
        }

        if (cleanKey.isNotEmpty()) {
            val contentsArr = JSONArray()
            historyMessages
                .filter { it.text.isNotBlank() }
                .takeLast(18)
                .forEach { msg ->
                    val roleStr = if (msg.roleEnum() == MessageRole.USER) "user" else "model"
                    contentsArr.put(
                        JSONObject()
                            .put("role", roleStr)
                            .put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                    )
                }
            val currentParts = if (allLabeledSections.isNotEmpty()) {
                GeminiRestClient.buildLabeledCaseEvidencePartArray(
                    sections = allLabeledSections,
                    promptText = fullUserPrompt,
                )
            } else {
                GeminiRestClient.buildTextAndImagePartArray(fullUserPrompt, emptyList())
            }
            contentsArr.put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", currentParts)
            )
            return GeminiRestClient.streamGenerateContent(
                apiKey = cleanKey,
                preferredModelId = preferredModel.modelId,
                systemInstructionText = systemPrompt,
                contentsJson = contentsArr,
                onChunk = onChunk,
            )
        }

        val trimmedHistory = historyMessages
            .filter { it.text.isNotBlank() }
            .takeLast(18)
            .map { msg ->
                val roleStr = if (msg.roleEnum() == MessageRole.USER) "user" else "model"
                content(roleStr) { text(msg.text) }
            }

        val userContent: Content = content("user") {
            allLabeledSections.forEach { (header, prefix, bmps) ->
                if (bmps.isNotEmpty()) {
                    text(header)
                    bmps.forEachIndexed { idx, bmp ->
                        if (!bmp.isRecycled) {
                            text("[$prefix Page ${idx + 1}]")
                            image(bmp)
                        }
                    }
                }
            }
            text(fullUserPrompt)
        }

        return runWithFallback(preferredModel, systemPrompt) { model ->
            val chat = model.startChat(history = trimmedHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun streamCaseSummary(
        preferredModel: ZemeniModelOption,
        language: AppLanguage,
        courtName: String,
        activeCase: LegalCase?,
        styleGuide: String,
        styleRefs: List<StyleDoc> = emptyList(),
        archiveCases: List<LegalCase> = emptyList(),
        rawPleadings: String,
        existingSummary: String,
        bitmaps: List<Bitmap>,
        customApiKey: String = "",
        onChunk: (String) -> Unit,
    ): String {
        val systemPrompt = buildSystemInstruction(
            language = language,
            courtName = courtName,
            activeCase = activeCase,
            styleGuide = styleGuide,
            styleRefs = styleRefs,
            excellentCases = archiveCases,
            caseQueryText = "$rawPleadings\n$existingSummary",
        )
        val promptText = """
            Produce a thorough, well-structured legal case summary in ${language.aiLanguageName} with clear headings:
            1. Parties & Procedural Posture
            2. Key Dates & Timeline
            3. Plaintiff/Appellant Claims & Relief Sought
            4. Defendant/Respondent Defenses & Objections
            5. Submitted Evidence & Witness Highlights
            6. Core Factual & Legal Issues to Resolve

            Existing Saved Summary (merge/update if relevant):
            ${existingSummary.take(4000).ifBlank { "(none)" }}

            Newly Pasted Pleadings / Notes:
            ${rawPleadings.take(15000).ifBlank { "(none — analyze attached photos)" }}
        """.trimIndent()

        val cleanKey = customApiKey.trim()
        if (cleanKey.isNotEmpty()) {
            val contentsArr = JSONArray().put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", GeminiRestClient.buildTextAndImagePartArray(promptText, bitmaps))
            )
            return GeminiRestClient.streamGenerateContent(
                apiKey = cleanKey,
                preferredModelId = preferredModel.modelId,
                systemInstructionText = systemPrompt,
                contentsJson = contentsArr,
                onChunk = onChunk,
            )
        }

        val promptContent = content {
            bitmaps.forEach { bmp -> if (!bmp.isRecycled) image(bmp) }
            text(promptText)
        }

        return runWithFallback(preferredModel, systemPrompt) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun streamRulingOrJudgmentDraft(
        preferredModel: ZemeniModelOption,
        language: AppLanguage,
        courtName: String,
        activeCase: LegalCase?,
        styleGuide: String,
        styleRefs: List<StyleDoc> = emptyList(),
        excellentCases: List<LegalCase> = emptyList(),
        draftType: DraftType,
        summaryText: String,
        recentMessages: List<ChatMessage>,
        customApiKey: String = "",
        onChunk: (String) -> Unit,
    ): String {
        val systemPrompt = buildSystemInstruction(
            language = language,
            courtName = courtName,
            activeCase = activeCase,
            styleGuide = styleGuide,
            styleRefs = styleRefs,
            excellentCases = excellentCases,
            caseQueryText = summaryText,
        )
        val draftKind = if (draftType == DraftType.RULING) {
            "Preliminary / Procedural Ruling (ብይን)"
        } else {
            "Final Judgment (ውሳኔ)"
        }
        val chatContext = recentMessages.takeLast(8).joinToString("\n") {
            "${it.role}: ${it.text.take(1000)}"
        }

        val promptText = """
            Draft a complete, court-ready $draftKind in ${language.aiLanguageName}.
            STRICT STYLE & PRECEDENT REQUIREMENT:
            - Follow the User's Learned Writing Style Blueprint and Matched Style Exemplars EXCLUSIVELY (no generic AI intros or Markdown bullets).
            - Apply the legal reasoning framework from Similar Archived Cases in Records Office (if present in system instructions) directly to these proved facts.
            Include:
            - Court header & case identification ($courtName, ${activeCase?.title.orEmpty()})
            - Concise statement of claims, defenses, and procedural history
            - Framed legal/factual issues
            - Reasoned legal analysis & weighing of evidence
            - Clear operative order / disposition (leave placeholders like [Date] or [Signature] where specific record details are missing rather than inventing facts).

            Case Summary:
            ${summaryText.take(14000).ifBlank { "(none)" }}

            Recent Consultation Notes:
            ${chatContext.ifBlank { "(none)" }}
        """.trimIndent()

        val cleanKey = customApiKey.trim()
        if (cleanKey.isNotEmpty()) {
            val contentsArr = JSONArray().put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", promptText)))
            )
            return GeminiRestClient.streamGenerateContent(
                apiKey = cleanKey,
                preferredModelId = preferredModel.modelId,
                systemInstructionText = systemPrompt,
                contentsJson = contentsArr,
                onChunk = onChunk,
            )
        }

        return runWithFallback(preferredModel, systemPrompt) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(promptText).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generateDirectJudicialDecision(
        preferredModel: ZemeniModelOption,
        language: AppLanguage,
        courtName: String,
        activeCase: LegalCase?,
        meta: CaseJudicialMeta,
        styleGuide: String,
        styleRefs: List<StyleDoc>,
        excellentCases: List<LegalCase>,
        plaintiffText: String,
        defendantText: String,
        witnessNotesText: String,
        extractedPlaintiffDocText: String,
        extractedDefendantDocText: String,
        extractedWitnessDocText: String,
        plaintiffBitmaps: List<Bitmap>,
        defendantBitmaps: List<Bitmap>,
        witnessBitmaps: List<Bitmap>,
        existingSummary: String,
        recentMessages: List<ChatMessage>,
        customApiKey: String = "",
        onChunk: (String) -> Unit,
    ): String {
        val combinedPlaintiffText = buildString {
            if (plaintiffText.isNotBlank()) appendLine(plaintiffText.trim())
            if (extractedPlaintiffDocText.isNotBlank()) {
                if (isNotEmpty()) appendLine()
                appendLine("[Uploaded Plaintiff/Appellant Documents Text]")
                appendLine(extractedPlaintiffDocText.trim())
            }
        }.trim()

        val combinedDefendantText = buildString {
            if (defendantText.isNotBlank()) appendLine(defendantText.trim())
            if (extractedDefendantDocText.isNotBlank()) {
                if (isNotEmpty()) appendLine()
                appendLine("[Uploaded Defendant/Respondent Documents Text]")
                appendLine(extractedDefendantDocText.trim())
            }
        }.trim()

        val combinedWitnessText = buildString {
            if (witnessNotesText.isNotBlank()) appendLine(witnessNotesText.trim())
            if (extractedWitnessDocText.isNotBlank()) {
                if (isNotEmpty()) appendLine()
                appendLine("[Uploaded Witness Statements & Court Exhibits Text]")
                appendLine(extractedWitnessDocText.trim())
            }
        }.trim()

        val archiveMatchQuery = buildString {
            appendLine(meta.fileNumber)
            appendLine(meta.templateType.amharicLabel)
            appendLine(meta.judgeDirection)
            appendLine(combinedPlaintiffText.take(4000))
            appendLine(combinedDefendantText.take(4000))
            appendLine(combinedWitnessText.take(2500))
            appendLine(existingSummary.take(2500))
        }

        val systemPrompt = buildSystemInstruction(
            language = language,
            courtName = courtName,
            activeCase = activeCase,
            styleGuide = styleGuide,
            styleRefs = styleRefs,
            excellentCases = excellentCases,
            activeCaseMeta = meta,
            caseQueryText = archiveMatchQuery,
        )
        val templateDirective = JudicialTemplates.buildTemplateBlueprint(
            meta = meta,
            activeCase = activeCase,
            courtName = courtName,
            language = language,
        )
        val chatContext = recentMessages.takeLast(6).joinToString("\n") {
            "${it.role}: ${it.text.take(800)}"
        }

        val promptText = """
            DIRECT SINGLE-PASS JUDICIAL DECISION ENGINE (በአንድ ጊዜ ሙሉ ውሳኔ ወይም ብይን ዝግጅት):

            $templateDirective

            JUDGE'S PRELIMINARY DIRECTION / REASONING (የዳኛው የግል የዳኝነት አቋም - MUST BE RESPECTED AND DEVELOPED WITH RIGOR):
            ${meta.judgeDirection.ifBlank { "(none specified — evaluate impartially based strictly on record facts, evidence, witness testimony, and Ethiopian law)" }}

            CRITICAL DIRECTIVES FOR THIS SINGLE-PASS GENERATION:
            1. Read ALL attached Plaintiff/Appellant photos & documents, ALL Defendant/Respondent photos & documents, AND ALL Witness Statements / Court Exhibits photos & documents carefully.
            2. STRICT STYLE-ONLY COMPLIANCE: Write EXCLUSIVELY in the voice, section headings, transitional formulas, statutory citation style, and signature block defined by the User's Learned Writing Style Blueprint, the selected Ethiopian court template, and Matched Style Exemplars in system instructions. Zero generic AI intros, zero Markdown bullets (`-`, `*`, `##`), zero code fences.
            3. MANDATORY ARCHIVE LEGAL REASONING TRANSFER: Examine the "SIMILAR ARCHIVED CASES & LEGAL REASONING PRECEDENTS" matched in system instructions. Adopt and adapt their issue-framing pattern, statutory/Cassation legal reasoning, evidentiary analysis structure, and operative order phrasing to the verified facts of this case.
            4. Inside the decision/ruling itself:
               - Write a concise, faithful summary of the Plaintiff's/Appellant's claim and the Defendant's/Respondent's defense (plus material witness testimony and exhibits).
               - Frame the exact legal and factual issues (የተያዙ ጭብጦች) required to resolve the dispute.
               - Conduct deep, multi-paragraph legal and evidentiary analysis (ምርመራና የሕግ ትንታኔ) for every framed issue under Ethiopian law and binding Cassation jurisprudence.
               - Deliver clear, numbered operative orders (ውሳኔ / ትዕዛዝ) and the exact closing formula.

            RECORD INPUTS (TEXT & EXTRACTED DOCUMENTS):
            - Plaintiff / Appellant Pleadings & Documents:
            ${combinedPlaintiffText.take(14000).ifBlank { "(see attached Plaintiff/Appellant photos or PDF pages)" }}

            - Defendant / Respondent Defense & Documents:
            ${combinedDefendantText.take(14000).ifBlank { "(see attached Defendant/Respondent photos or PDF pages)" }}

            - Witness Statements & Other Court-Filed Documents:
            ${combinedWitnessText.take(12000).ifBlank { "(none textually — see attached Witness/Court document photos or PDF pages if provided)" }}

            - Prior Case Notes / Existing Context:
            ${existingSummary.take(4000).ifBlank { "(none)" }}

            - Recent Judicial Consultation Notes:
            ${chatContext.ifBlank { "(none)" }}

            Produce the complete, formal, court-ready judicial decision or ruling directly now.
        """.trimIndent()

        val labeledSections = listOf(
            Triple(
                "=== (A) የከሳሽ / ይግባኝ ባይ ክስ (PLAINTIFF / APPELLANT CLAIM PHOTOS & PDF PAGES) ===",
                "Plaintiff/Appellant",
                plaintiffBitmaps,
            ),
            Triple(
                "=== (B) የተከሳሽ / መልስ ሰጪ መልስ (DEFENDANT / RESPONDENT DEFENSE PHOTOS & PDF PAGES) ===",
                "Defendant/Respondent",
                defendantBitmaps,
            ),
            Triple(
                "=== (C) የምስክሮች ቃል እና ሌሎች የችሎት ሰነዶች (WITNESS STATEMENTS & COURT EXHIBITS) ===",
                "Witness/CourtDoc",
                witnessBitmaps,
            ),
        )

        val cleanKey = customApiKey.trim()
        if (cleanKey.isNotEmpty()) {
            val parts = GeminiRestClient.buildLabeledCaseEvidencePartArray(
                sections = labeledSections,
                promptText = promptText,
            )
            val contentsArr = JSONArray().put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", parts)
            )
            return GeminiRestClient.streamGenerateContent(
                apiKey = cleanKey,
                preferredModelId = preferredModel.modelId,
                systemInstructionText = systemPrompt,
                contentsJson = contentsArr,
                onChunk = onChunk,
            )
        }

        val promptContent = content {
            labeledSections.forEach { (header, prefix, bitmaps) ->
                if (bitmaps.isNotEmpty()) {
                    text(header)
                    bitmaps.forEachIndexed { idx, bmp ->
                        if (!bmp.isRecycled) {
                            text("[$prefix Page ${idx + 1}]")
                            image(bmp)
                        }
                    }
                }
            }
            text(promptText)
        }

        return runWithFallback(preferredModel, systemPrompt) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun streamRefineDraft(
        preferredModel: ZemeniModelOption,
        language: AppLanguage,
        courtName: String,
        activeCase: LegalCase?,
        styleGuide: String,
        styleRefs: List<StyleDoc> = emptyList(),
        excellentCases: List<LegalCase> = emptyList(),
        draftType: DraftType,
        currentDraft: String,
        refinementInstruction: String,
        customApiKey: String = "",
        onChunk: (String) -> Unit,
    ): String {
        val systemPrompt = buildSystemInstruction(
            language = language,
            courtName = courtName,
            activeCase = activeCase,
            styleGuide = styleGuide,
            styleRefs = styleRefs,
            excellentCases = excellentCases,
            caseQueryText = "$refinementInstruction\n${currentDraft.take(4000)}",
        )
        val draftKind = if (draftType == DraftType.RULING) "Ruling (ብይን)" else "Judgment (ውሳኔ)"
        val promptText = """
            You are performing an interactive judicial refinement ("የውይይት ማሻሻያ") on an existing $draftKind draft in ${language.aiLanguageName}.

            USER REFINEMENT INSTRUCTION:
            $refinementInstruction

            REQUIREMENTS:
            - Modify ONLY the requested paragraphs, facts, reasoning, or operative orders while preserving the rest of the draft and keeping the judge's learned writing style strictly intact.
            - Return the FULL revised $draftKind text ready to replace the draft viewer, with no markdown code fences or meta chatter.

            CURRENT DRAFT:
            ${currentDraft.take(24000)}
        """.trimIndent()

        val cleanKey = customApiKey.trim()
        if (cleanKey.isNotEmpty()) {
            val contentsArr = JSONArray().put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", promptText)))
            )
            return GeminiRestClient.streamGenerateContent(
                apiKey = cleanKey,
                preferredModelId = preferredModel.modelId,
                systemInstructionText = systemPrompt,
                contentsJson = contentsArr,
                onChunk = onChunk,
            )
        }

        return runWithFallback(preferredModel, systemPrompt) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(promptText).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun streamLearnStyleGuide(
        preferredModel: ZemeniModelOption,
        language: AppLanguage,
        courtName: String,
        docsText: List<Pair<String, String>>,
        customApiKey: String = "",
        onChunk: (String) -> Unit,
    ): String {
        val systemPrompt = buildSystemInstruction(language, courtName, null, "")
        val combinedDocs = docsText.mapIndexed { idx, (name, body) ->
            "--- Document ${idx + 1}: $name ---\n${body.take(7000)}"
        }.joinToString("\n\n")

        val promptText = """
            Analyze the uploaded judicial/legal sample documents and Excellent-graded rulings below and synthesize a strict, actionable Writing Style & Legal Reasoning Blueprint in ${language.aiLanguageName} for future rulings and judgments.
            Break down clearly:
            1. Header, Caption & Exact Opening Formula
            2. Style for Summarizing Claims, Defenses & Evidence
            3. Issue-Framing & Legal Reasoning Phrases / Transitions / Statutory & Cassation Citation Style
            4. Disposition / Operative Order Formatting & Judicial Signature Closing

            Sample Documents:
            $combinedDocs
        """.trimIndent()

        val cleanKey = customApiKey.trim()
        if (cleanKey.isNotEmpty()) {
            val contentsArr = JSONArray().put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", promptText)))
            )
            return GeminiRestClient.streamGenerateContent(
                apiKey = cleanKey,
                preferredModelId = preferredModel.modelId,
                systemInstructionText = systemPrompt,
                contentsJson = contentsArr,
                onChunk = onChunk,
            )
        }

        return runWithFallback(preferredModel, systemPrompt) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(promptText).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun extractTextFromPdfPages(
        preferredModel: ZemeniModelOption,
        fileName: String,
        pageBitmaps: List<Bitmap>,
        customApiKey: String = "",
    ): String {
        val systemPrompt = """
            You are a precise legal document OCR and text extractor.
            Extract all readable text verbatim from the provided court/legal document pages in their original language(s) (including Amharic/Ge'ez script or English).
            Preserve headings, paragraph numbers, dates, and case numbers cleanly. Return ONLY the extracted document text without commentary.
        """.trimIndent()

        val instruction = "Extract the full verbatim text of '$fileName' across these ${pageBitmaps.size} page(s)."
        val cleanKey = customApiKey.trim()
        if (cleanKey.isNotEmpty()) {
            val contentsArr = JSONArray().put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", GeminiRestClient.buildTextAndImagePartArray(instruction, pageBitmaps))
            )
            return GeminiRestClient.generateSingleTurnContent(
                apiKey = cleanKey,
                preferredModelId = preferredModel.modelId,
                systemInstructionText = systemPrompt,
                contentsJson = contentsArr,
            )
        }

        val promptContent = content {
            pageBitmaps.forEach { bmp -> if (!bmp.isRecycled) image(bmp) }
            text(instruction)
        }

        return runWithFallback(preferredModel, systemPrompt) { model ->
            model.generateContent(promptContent).text.orEmpty().trim()
        }
    }

    suspend fun decodeAndCompressBitmap(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1280,
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val rawW = boundsOpts.outWidth
            val rawH = boundsOpts.outHeight
            if (rawW <= 0 || rawH <= 0) return@withContext null

            var sampleSize = 1
            while (rawW / sampleSize > maxDimension * 2 || rawH / sampleSize > maxDimension * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val w = decoded.width
            val h = decoded.height
            if (w <= maxDimension && h <= maxDimension) {
                decoded
            } else {
                val scale = maxDimension.toFloat() / maxOf(w, h)
                val targetW = (w * scale).toInt().coerceAtLeast(1)
                val targetH = (h * scale).toInt().coerceAtLeast(1)
                val scaled = decoded.scale(targetW, targetH)
                if (scaled !== decoded) decoded.recycle()
                scaled
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode bitmap from $uri", e)
            null
        }
    }

    suspend fun transcribeAudioFile(
        preferredModel: ZemeniModelOption,
        language: AppLanguage,
        audioBytes: ByteArray,
        mimeType: String,
        customApiKey: String = "",
    ): String {
        val normalizedMime = mimeType.trim().ifBlank { "audio/mpeg" }.let {
            if (it == "application/octet-stream") "audio/mpeg" else it
        }
        val systemPrompt = """
            You are an accurate judicial court stenographer and bilingual Amharic/English audio transcriber.
            Transcribe spoken audio verbatim in ${language.aiLanguageName} (keeping Amharic Ge'ez script and English terms exact).
            Output ONLY the transcribed text without commentary, timestamps, or markdown wrappers.
        """.trimIndent()
        val instruction = "Transcribe this legal/judicial audio recording verbatim in ${language.aiLanguageName}."

        val cleanKey = customApiKey.trim()
        if (cleanKey.isNotEmpty()) {
            val contentsArr = JSONArray().put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", GeminiRestClient.buildAudioPartArray(instruction, audioBytes, normalizedMime))
            )
            return GeminiRestClient.generateSingleTurnContent(
                apiKey = cleanKey,
                preferredModelId = preferredModel.modelId,
                systemInstructionText = systemPrompt,
                contentsJson = contentsArr,
            )
        }

        val promptContent = content {
            inlineData(audioBytes, normalizedMime)
            text(instruction)
        }
        return runWithFallback(preferredModel, systemPrompt) { model ->
            model.generateContent(promptContent).text.orEmpty().trim()
        }
    }

    suspend fun assessCaseReadiness(
        preferredModel: ZemeniModelOption,
        language: AppLanguage,
        courtName: String,
        activeCase: LegalCase?,
        meta: CaseJudicialMeta,
        plaintiffText: String,
        defendantText: String,
        witnessNotesText: String,
        extractedPlaintiffDocText: String,
        extractedDefendantDocText: String,
        extractedWitnessDocText: String,
        plaintiffBitmaps: List<Bitmap>,
        defendantBitmaps: List<Bitmap>,
        witnessBitmaps: List<Bitmap>,
        customApiKey: String = "",
    ): CaseReadinessAssessment {
        val systemPrompt = buildSystemInstruction(
            language = language,
            courtName = courtName,
            activeCase = activeCase,
            styleGuide = "",
            activeCaseMeta = meta,
        )
        val promptText = """
            Evaluate the completeness and readiness of this case record for judicial drafting ("Sort, Score & Decide").

            Current Docket / File No: ${meta.fileNumber.ifBlank { "(missing)" }}
            Ethiopian Date: ${meta.ethiopianDate.ifBlank { "(missing)" }}
            Current Selected Template: ${meta.templateType.name} (${meta.templateType.amharicLabel})
            Assigned Judges: ${meta.judges.joinToString(", ")}
            Judge Direction: ${meta.judgeDirection.ifBlank { "(none)" }}

            Evidence Summary:
            - Plaintiff photos/PDF pages attached: ${plaintiffBitmaps.size}
            - Plaintiff text/docs: ${(plaintiffText + "\n" + extractedPlaintiffDocText).trim().take(5000).ifBlank { "(none)" }}
            - Defendant photos/PDF pages attached: ${defendantBitmaps.size}
            - Defendant text/docs: ${(defendantText + "\n" + extractedDefendantDocText).trim().take(5000).ifBlank { "(none)" }}
            - Witness/Court exhibit photos/PDF pages attached: ${witnessBitmaps.size}
            - Witness/Court exhibit text/docs: ${(witnessNotesText + "\n" + extractedWitnessDocText).trim().take(4000).ifBlank { "(none)" }}

            Return ONLY a valid JSON object (no markdown fences) with these exact keys:
            {
              "score": <integer 0 to 100 representing record completeness>,
              "suggestedTemplate": "<one of APPEAL_JUDGMENT, DIRECT_JUDGMENT, RULING>",
              "summaryNote": "<concise 1-2 sentence judicial readiness note in ${language.aiLanguageName}>",
              "missingItems": ["<missing item or recommendation 1 in ${language.aiLanguageName}>", "<missing item 2>"]
            }
        """.trimIndent()

        val labeledSections = listOf(
            Triple("=== PLAINTIFF EVIDENCE ===", "Plaintiff", plaintiffBitmaps),
            Triple("=== DEFENDANT EVIDENCE ===", "Defendant", defendantBitmaps),
            Triple("=== WITNESS & COURT EXHIBITS ===", "Witness/CourtDoc", witnessBitmaps),
        )

        val cleanKey = customApiKey.trim()
        val rawResponse = if (cleanKey.isNotEmpty()) {
            val parts = GeminiRestClient.buildLabeledCaseEvidencePartArray(
                sections = labeledSections,
                promptText = promptText,
            )
            val contentsArr = JSONArray().put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", parts)
            )
            GeminiRestClient.generateSingleTurnContent(
                apiKey = cleanKey,
                preferredModelId = preferredModel.modelId,
                systemInstructionText = systemPrompt,
                contentsJson = contentsArr,
            )
        } else {
            val promptContent = content {
                labeledSections.forEach { (header, prefix, bitmaps) ->
                    if (bitmaps.isNotEmpty()) {
                        text(header)
                        bitmaps.forEachIndexed { idx, bmp ->
                            if (!bmp.isRecycled) {
                                text("[$prefix Page ${idx + 1}]")
                                image(bmp)
                            }
                        }
                    }
                }
                text(promptText)
            }
            runWithFallback(preferredModel, systemPrompt) { model ->
                model.generateContent(promptContent).text.orEmpty().trim()
            }
        }

        return parseReadinessAssessmentJson(rawResponse, meta.templateType)
    }

    companion object {
        fun parseReadinessAssessmentJson(
            rawText: String,
            fallbackTemplate: JudicialTemplateType,
        ): CaseReadinessAssessment {
            val cleaned = rawText
                .replace("```json", "", ignoreCase = true)
                .replace("```", "")
                .trim()
            val start = cleaned.indexOf('{')
            val end = cleaned.lastIndexOf('}')
            val jsonCandidate = if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned

            return runCatching {
                val obj = JSONObject(jsonCandidate)
                val score = obj.optInt("score", 50).coerceIn(0, 100)
                val rawTpl = obj.optString("suggestedTemplate", fallbackTemplate.name).uppercase()
                val suggested = when {
                    "APPEAL" in rawTpl -> JudicialTemplateType.APPEAL_JUDGMENT
                    "RULING" in rawTpl -> JudicialTemplateType.RULING
                    "DIRECT" in rawTpl -> JudicialTemplateType.DIRECT_JUDGMENT
                    else -> fallbackTemplate
                }
                val note = obj.optString("summaryNote", "").trim()
                val arr = obj.optJSONArray("missingItems")
                val missing = buildList {
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val item = arr.optString(i, "").trim()
                            if (item.isNotEmpty()) add(item)
                        }
                    }
                }
                CaseReadinessAssessment(
                    score = score,
                    suggestedTemplate = suggested,
                    summaryNote = note.ifEmpty { cleaned.take(240) },
                    missingItems = missing,
                )
            }.getOrElse {
                CaseReadinessAssessment(
                    score = 50,
                    suggestedTemplate = fallbackTemplate,
                    summaryNote = cleaned.take(300).ifBlank { "Case assessment completed." },
                    missingItems = emptyList(),
                )
            }
        }
    }
}
