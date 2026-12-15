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
import com.example.data.model.DraftGrade
import com.example.data.model.DraftType
import com.example.data.model.JudicialTemplateType
import com.example.data.model.LegalCase
import com.example.data.model.MessageRole
import com.example.data.model.StyleDoc
import com.example.data.model.ZemeniModelOption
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

private const val TAG = "AiLegalRepo"
private const val PRIMARY_TIMEOUT_MS = 75_000L
private const val FALLBACK_TIMEOUT_MS = 85_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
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
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            maxOutputTokens = 16384
            thinkingConfig = thinkingConfig {
                thinkingLevel = thinkingLevelFor(modelName)
            }
        },
        systemInstruction = content { text(systemInstructionText) },
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        preferredModel: ZemeniModelOption,
        systemInstructionText: String,
        block: suspend (GenerativeModel) -> T,
    ): T {
        val primaryName = preferredModel.modelId
        val primaryModel by lazy { buildModel(primaryName, systemInstructionText) }
        val fallbackModel by lazy {
            buildModel(ZemeniModelOption.FLASH_LITE.modelId, systemInstructionText)
        }

        suspend fun executeWithBackoff(model: GenerativeModel, timeoutMs: Long): T {
            var attempt = 0
            var lastErr: Exception? = null
            while (attempt < 3) {
                try {
                    return withTimeout(timeoutMs) { block(model) }
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    lastErr = e
                    attempt++
                    if (attempt >= 3) throw e
                    delay(1100L * (1 shl (attempt - 1)))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!isTransientAiFailure(e)) throw e
                    lastErr = e
                    attempt++
                    if (attempt >= 3) throw e
                    Log.w(TAG, "Transient AI error on attempt $attempt; backing off", e)
                    delay(1100L * (1 shl (attempt - 1)))
                }
            }
            throw lastErr ?: IllegalStateException("AI request failed.")
        }

        if (primaryName == ZemeniModelOption.FLASH_LITE.modelId) {
            return executeWithBackoff(fallbackModel, FALLBACK_TIMEOUT_MS)
        }

        try {
            return executeWithBackoff(primaryModel, PRIMARY_TIMEOUT_MS)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model $primaryName timed out after retries; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model $primaryName failed after retries; failing over to flash-lite", e)
        }
        return executeWithBackoff(fallbackModel, FALLBACK_TIMEOUT_MS)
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

    private fun buildStyleExemplarsSection(
        activeCaseCategory: String?,
        styleRefs: List<StyleDoc>,
        excellentCases: List<LegalCase>,
    ): String {
        val activeRefs = styleRefs.filter { it.styleReference && it.content.isNotBlank() }
        val sortedRefs = if (!activeCaseCategory.isNullOrBlank()) {
            activeRefs.sortedByDescending {
                it.caseType.equals(activeCaseCategory, ignoreCase = true) ||
                    activeCaseCategory.contains(it.caseType, ignoreCase = true)
            }
        } else {
            activeRefs
        }

        val sortedExcellent = excellentCases
            .filter { it.draftGradeEnum() == DraftGrade.EXCELLENT && it.draft.isNotBlank() }
            .let { list ->
                if (!activeCaseCategory.isNullOrBlank()) {
                    list.sortedByDescending {
                        it.category.equals(activeCaseCategory, ignoreCase = true)
                    }
                } else list
            }

        if (sortedRefs.isEmpty() && sortedExcellent.isEmpty()) return ""

        val sb = StringBuilder()
        sb.appendLine("MATCHED JUDICIAL STYLE EXEMPLARS (Match cadence, section headings, citation phrasing, and order structure):")
        var budget = 7000
        sortedRefs.take(3).forEachIndexed { index, doc ->
            if (budget > 300) {
                val snippet = doc.content.take(budget.coerceAtMost(2200))
                budget -= snippet.length
                sb.appendLine("--- Style Reference #${index + 1} [${doc.caseType}] (${doc.name}) ---")
                sb.appendLine(snippet)
            }
        }
        sortedExcellent.take(2).forEachIndexed { index, c ->
            if (budget > 300) {
                val snippet = c.draft.take(budget.coerceAtMost(2000))
                budget -= snippet.length
                sb.appendLine("--- Excellent Graded Case #${index + 1} [${c.category}] (${c.title}) ---")
                sb.appendLine(snippet)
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
    ): String {
        val court = courtName.ifBlank { "Court / Legal Practice" }
        val caseInfo = if (activeCase != null) {
            """
            Active Case Title: ${activeCase.title}
            Case Category: ${activeCase.category}
            Existing Case Summary:
            ${activeCase.summary.take(6000).ifBlank { "(none yet)" }}
            """.trimIndent()
        } else {
            "No active case metadata."
        }

        val styleSection = if (styleGuide.isNotBlank()) {
            """
            USER'S LEARNED WRITING STYLE BLUEPRINT (Follow this structure, tone, and legal phrasing strictly when drafting):
            ${styleGuide.take(8000)}
            """.trimIndent()
        } else {
            "No custom style blueprint saved yet; use clear, formal judicial/legal structure."
        }

        val exemplarsSection = buildStyleExemplarsSection(
            activeCaseCategory = activeCase?.category,
            styleRefs = styleRefs,
            excellentCases = excellentCases,
        )

        return """
            You are Zemeni (ዘመናይ), an expert multilingual legal consultation, case analysis, and judicial drafting AI assistant for $court.

            LANGUAGE DIRECTIVE (CRITICAL):
            - Respond primarily in ${language.aiLanguageName}.
            - If the user attaches photos or pastes documents in another language (e.g., Amharic or English), read and analyze them accurately, then present your analysis and draft in ${language.aiLanguageName} unless the user explicitly asks for another language.

            LEGAL INTEGRITY & PRECISION:
            - Extract parties, dates, claims, defenses, procedural posture, and evidence accurately from provided text and photos.
            - Never invent facts, case citations, or statutory provisions not supported by the record or settled law; clearly mark missing evidence or procedural gaps.
            - Remind the user gently when appropriate that final factual evaluation and judgment rest with the judge/counsel.

            $caseInfo

            $styleSection

            $exemplarsSection
        """.trimIndent()
    }

    suspend fun streamChatTurn(
        preferredModel: ZemeniModelOption,
        language: AppLanguage,
        courtName: String,
        activeCase: LegalCase?,
        styleGuide: String,
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        bitmaps: List<Bitmap>,
        customApiKey: String = "",
        onChunk: (String) -> Unit,
    ): String {
        val systemPrompt = buildSystemInstruction(language, courtName, activeCase, styleGuide)
        val cleanKey = customApiKey.trim()
        val effectivePrompt = userPrompt.ifBlank {
            "Analyze these attached legal document photos carefully."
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
            contentsArr.put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", GeminiRestClient.buildTextAndImagePartArray(effectivePrompt, bitmaps))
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
            bitmaps.forEach { bmp -> image(bmp) }
            text(effectivePrompt)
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
        rawPleadings: String,
        existingSummary: String,
        bitmaps: List<Bitmap>,
        customApiKey: String = "",
        onChunk: (String) -> Unit,
    ): String {
        val systemPrompt = buildSystemInstruction(language, courtName, activeCase, styleGuide)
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
            bitmaps.forEach { bmp -> image(bmp) }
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
            Strictly apply the User's Learned Writing Style Blueprint and the matched judicial style exemplars (if provided in system instructions).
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
        val systemPrompt = buildSystemInstruction(
            language = language,
            courtName = courtName,
            activeCase = activeCase,
            styleGuide = styleGuide,
            styleRefs = styleRefs,
            excellentCases = excellentCases,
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

        val promptText = """
            DIRECT SINGLE-PASS JUDICIAL DECISION ENGINE (በአንድ ጊዜ ሙሉ ውሳኔ ወይም ብይን ዝግጅት):

            $templateDirective

            JUDGE'S PRELIMINARY DIRECTION / REASONING (የዳኛው የግል የዳኝነት አቋም - MUST BE RESPECTED AND DEVELOPED WITH RIGOR):
            ${meta.judgeDirection.ifBlank { "(none specified — evaluate impartially based strictly on record facts, evidence, witness testimony, and Ethiopian law)" }}

            CRITICAL DIRECTIVE FOR THIS SINGLE-PASS GENERATION:
            1. Read ALL attached Plaintiff/Appellant photos & documents, ALL Defendant/Respondent photos & documents, AND ALL Witness Statements / Court Exhibits photos & documents carefully.
            2. Strictly match the tone, phrasing, headings, and structure learned from the User's Learned Writing Style Blueprint, Archive Style References, and Excellent-graded past cases in system instructions.
            3. Inside the generated decision/ruling itself:
               - Write a concise, accurate, faithful summary of the Plaintiff's/Appellant's claim and the Defendant's/Respondent's defense (plus material witness testimony and documentary exhibits) without unnecessary repetition.
               - Frame the exact legal and factual issues (የተያዙ ጭብጦች) required to resolve the dispute on your own.
               - Conduct deep, multi-paragraph legal and evidentiary analysis (ምርመራና የሕግ ትንታኔ) for every framed issue under Ethiopian law (Civil Code, Civil Procedure Code, relevant proclamations, and Cassation binding precedents), weighing documentary and witness evidence carefully.
               - Deliver clear, numbered operative orders (ውሳኔ / ትዕዛዝ) and the exact closing formula without any markdown code fences or meta commentary.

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
                        text("[$prefix Page ${idx + 1}]")
                        image(bmp)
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
        )
        val draftKind = if (draftType == DraftType.RULING) "Ruling (ብይን)" else "Judgment (ውሳኔ)"
        val promptText = """
            You are performing an interactive judicial refinement ("የውይይት ማሻሻያ") on an existing $draftKind draft in ${language.aiLanguageName}.

            USER REFINEMENT INSTRUCTION:
            $refinementInstruction

            REQUIREMENTS:
            - Modify ONLY the requested paragraphs, facts, reasoning, or operative orders while preserving the rest of the draft and keeping the court's formal judicial style completely intact.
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
            Analyze the uploaded judicial/legal sample documents and Excellent-graded rulings below and synthesize a reusable Writing Style & Structure Blueprint in ${language.aiLanguageName} for future rulings and judgments.
            Break down clearly:
            1. Header, Caption & Opening Formula
            2. Style for Summarizing Claims & Defenses
            3. Issue-Framing & Legal Reasoning Phrases / Transitions
            4. Disposition / Order Formatting & Judicial Tone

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
            pageBitmaps.forEach { bmp -> image(bmp) }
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
                            text("[$prefix Page ${idx + 1}]")
                            image(bmp)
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
