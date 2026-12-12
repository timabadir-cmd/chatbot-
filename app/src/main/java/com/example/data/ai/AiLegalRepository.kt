package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.core.graphics.scale
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.example.data.model.DraftGrade
import com.example.data.model.DraftType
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
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "AiLegalRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

        if (primaryName == ZemeniModelOption.FLASH_LITE.modelId) {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model $primaryName timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model $primaryName hit transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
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
}
