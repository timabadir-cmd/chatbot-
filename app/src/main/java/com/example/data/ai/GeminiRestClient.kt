package com.example.data.ai

import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

class GeminiRestException(
    val statusCode: Int,
    message: String,
) : Exception(message)

object GeminiRestClient {

    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"

    private fun jpegQualityForCount(totalImages: Int): Int = when {
        totalImages <= 6 -> 84
        totalImages <= 14 -> 72
        totalImages <= 24 -> 62
        else -> 52
    }

    private fun encodeBitmapInlinePart(bmp: Bitmap, quality: Int): JSONObject {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        return JSONObject().put(
            "inlineData",
            JSONObject()
                .put("mimeType", "image/jpeg")
                .put("data", b64),
        )
    }

    fun buildTextAndImagePartArray(
        promptText: String,
        bitmaps: List<Bitmap>,
    ): JSONArray {
        val parts = JSONArray()
        val quality = jpegQualityForCount(bitmaps.size)
        bitmaps.forEach { bmp ->
            if (!bmp.isRecycled) {
                parts.put(encodeBitmapInlinePart(bmp, quality))
            }
        }
        parts.put(JSONObject().put("text", promptText))
        return parts
    }

    fun buildLabeledCaseEvidencePartArray(
        sections: List<Triple<String, String, List<Bitmap>>>,
        promptText: String,
    ): JSONArray {
        val parts = JSONArray()
        val totalImages = sections.sumOf { it.third.size }
        val quality = jpegQualityForCount(totalImages)
        sections.forEach { (header, itemPrefix, bitmaps) ->
            if (bitmaps.isNotEmpty()) {
                parts.put(JSONObject().put("text", header))
                bitmaps.forEachIndexed { idx, bmp ->
                    if (!bmp.isRecycled) {
                        parts.put(JSONObject().put("text", "[$itemPrefix Page ${idx + 1}]"))
                        parts.put(encodeBitmapInlinePart(bmp, quality))
                    }
                }
            }
        }
        parts.put(JSONObject().put("text", promptText))
        return parts
    }

    fun buildAudioPartArray(
        promptText: String,
        audioBytes: ByteArray,
        mimeType: String,
    ): JSONArray {
        val parts = JSONArray()
        val b64 = Base64.encodeToString(audioBytes, Base64.NO_WRAP)
        parts.put(
            JSONObject().put(
                "inlineData",
                JSONObject()
                    .put("mimeType", mimeType)
                    .put("data", b64),
            )
        )
        parts.put(JSONObject().put("text", promptText))
        return parts
    }

    fun buildRestCandidateModels(preferredModelId: String): List<String> {
        val mapped = when (preferredModelId) {
            "gemini-4-hydrogen" -> listOf(
                "gemini-3.1-pro-preview",
                "gemini-3-flash-preview",
                "gemini-3.1-flash-lite-preview",
            )
            "gemini-3.8-flash" -> listOf(
                "gemini-3-flash-preview",
                "gemini-3.1-flash-lite-preview",
            )
            "gemini-3.5-flash-lite" -> listOf(
                "gemini-3.1-flash-lite-preview",
                "gemini-3-flash-preview",
            )
            else -> listOf(
                preferredModelId,
                "gemini-3-flash-preview",
                "gemini-3.1-flash-lite-preview",
            )
        }
        return mapped.distinct()
    }

    private fun isRetryableStatus(statusCode: Int): Boolean =
        statusCode == 429 || statusCode == 500 || statusCode == 502 || statusCode == 503 || statusCode == 504

    suspend fun generateTtsAudio(
        apiKey: String,
        modelId: String,
        prompt: String,
        voiceName: String = "Charon",
    ): Pair<ByteArray, String> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", prompt)),
                        )
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("responseModalities", JSONArray().put("AUDIO"))
                    put(
                        "speechConfig",
                        JSONObject().put(
                            "voiceConfig",
                            JSONObject().put(
                                "prebuiltVoiceConfig",
                                JSONObject().put("voiceName", voiceName),
                            ),
                        ),
                    )
                },
            )
        }

        val responseBody = postJson(
            urlStr = "$BASE_URL/$modelId:generateContent",
            apiKey = apiKey,
            bodyJson = payload.toString(),
            readTimeoutMs = 30_000,
        )
        extractAudioFromResponseJson(responseBody)
            ?: throw GeminiRestException(200, "Gemini TTS response contained no audio data.")
    }

    fun extractAudioFromResponseJson(rawJson: String): Pair<ByteArray, String>? {
        val root = JSONObject(rawJson)
        val candidates = root.optJSONArray("candidates") ?: return null
        for (i in 0 until candidates.length()) {
            val content = candidates.optJSONObject(i)?.optJSONObject("content") ?: continue
            val parts = content.optJSONArray("parts") ?: continue
            for (j in 0 until parts.length()) {
                val part = parts.optJSONObject(j) ?: continue
                val inlineData = part.optJSONObject("inlineData")
                    ?: part.optJSONObject("inline_data")
                    ?: continue
                val dataB64 = inlineData.optString("data", "")
                val mimeType = inlineData.optString("mimeType", "").ifBlank {
                    inlineData.optString("mime_type", "audio/L16;rate=24000")
                }
                if (dataB64.isNotBlank()) {
                    val bytes = Base64.decode(dataB64, Base64.DEFAULT)
                    if (bytes.isNotEmpty()) {
                        return bytes to mimeType
                    }
                }
            }
        }
        return null
    }

    suspend fun streamGenerateContent(
        apiKey: String,
        preferredModelId: String,
        systemInstructionText: String,
        contentsJson: JSONArray,
        onChunk: (String) -> Unit,
    ): String {
        val candidates = buildRestCandidateModels(preferredModelId)
        var lastError: Exception? = null

        for (modelId in candidates) {
            var attempt = 0
            while (attempt < 3) {
                try {
                    return streamSingleModel(
                        apiKey = apiKey,
                        modelId = modelId,
                        systemInstructionText = systemInstructionText,
                        contentsJson = contentsJson,
                        onChunk = onChunk,
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: GeminiRestException) {
                    if (e.statusCode in listOf(401, 403)) throw e
                    if (e.statusCode == 400 && "api key" in e.message.orEmpty().lowercase()) throw e
                    lastError = e
                    if (isRetryableStatus(e.statusCode) && attempt < 2) {
                        attempt++
                        delay(1200L * (1 shl (attempt - 1)))
                        continue
                    }
                    break
                } catch (e: Exception) {
                    lastError = e
                    if (attempt < 1) {
                        attempt++
                        delay(1000L)
                        continue
                    }
                    break
                }
            }
        }
        throw lastError ?: IllegalStateException("Gemini REST request failed.")
    }

    suspend fun generateSingleTurnContent(
        apiKey: String,
        preferredModelId: String,
        systemInstructionText: String,
        contentsJson: JSONArray,
    ): String {
        val candidates = buildRestCandidateModels(preferredModelId)
        var lastError: Exception? = null

        for (modelId in candidates) {
            var attempt = 0
            while (attempt < 3) {
                try {
                    val payload = buildGeneratePayload(systemInstructionText, contentsJson)
                    val responseBody = postJson(
                        urlStr = "$BASE_URL/$modelId:generateContent",
                        apiKey = apiKey,
                        bodyJson = payload.toString(),
                        readTimeoutMs = 45_000,
                    )
                    return extractTextFromCandidateJson(JSONObject(responseBody)).trim()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: GeminiRestException) {
                    if (e.statusCode in listOf(401, 403)) throw e
                    if (e.statusCode == 400 && "api key" in e.message.orEmpty().lowercase()) throw e
                    lastError = e
                    if (isRetryableStatus(e.statusCode) && attempt < 2) {
                        attempt++
                        delay(1200L * (1 shl (attempt - 1)))
                        continue
                    }
                    break
                } catch (e: Exception) {
                    lastError = e
                    if (attempt < 1) {
                        attempt++
                        delay(1000L)
                        continue
                    }
                    break
                }
            }
        }
        throw lastError ?: IllegalStateException("Gemini REST request failed.")
    }

    suspend fun testConnection(
        apiKey: String,
        preferredModelId: String,
    ): String {
        val contentsArr = JSONArray().put(
            JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", "Reply with OK.")))
        )
        return generateSingleTurnContent(
            apiKey = apiKey,
            preferredModelId = preferredModelId,
            systemInstructionText = "",
            contentsJson = contentsArr,
        )
    }

    private suspend fun streamSingleModel(
        apiKey: String,
        modelId: String,
        systemInstructionText: String,
        contentsJson: JSONArray,
        onChunk: (String) -> Unit,
    ): String = withContext(Dispatchers.IO) {
        val payload = buildGeneratePayload(systemInstructionText, contentsJson)
        val conn = (URL("$BASE_URL/$modelId:streamGenerateContent?alt=sse").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 90_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "text/event-stream")
            setRequestProperty("x-goog-api-key", apiKey.trim())
        }

        try {
            conn.outputStream.use { out ->
                out.write(payload.toString().toByteArray(Charsets.UTF_8))
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw GeminiRestException(code, parseRestErrorMessage(code, errBody))
            }

            val accumulated = StringBuilder()
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    currentCoroutineContext().ensureActive()
                    val trimmed = line?.trim().orEmpty()
                    if (!trimmed.startsWith("data:")) continue
                    val jsonStr = trimmed.removePrefix("data:").trim()
                    if (jsonStr.isEmpty() || jsonStr == "[DONE]") continue
                    val delta = runCatching {
                        val chunkObj = JSONObject(jsonStr)
                        val chunkError = chunkObj.optJSONObject("error")?.optString("message", "").orEmpty()
                        if (chunkError.isNotBlank()) {
                            throw GeminiRestException(400, chunkError)
                        }
                        val blockReason = chunkObj.optJSONObject("promptFeedback")?.optString("blockReason", "").orEmpty()
                        if (blockReason.isNotBlank() && accumulated.isEmpty()) {
                            throw GeminiRestException(400, "Response blocked by safety policy ($blockReason).")
                        }
                        extractTextFromCandidateJson(chunkObj)
                    }.getOrElse { err ->
                        if (err is GeminiRestException) throw err
                        ""
                    }
                    if (delta.isNotEmpty()) {
                        accumulated.append(delta)
                        withContext(Dispatchers.Main) {
                            onChunk(accumulated.toString())
                        }
                    }
                }
            }
            if (accumulated.isEmpty()) {
                throw GeminiRestException(502, "Gemini returned an empty stream for model $modelId.")
            }
            accumulated.toString()
        } finally {
            conn.disconnect()
        }
    }

    private fun buildGeneratePayload(
        systemInstructionText: String,
        contentsJson: JSONArray,
    ): JSONObject = JSONObject().apply {
        if (systemInstructionText.isNotBlank()) {
            put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemInstructionText)),
                ),
            )
        }
        put("contents", contentsJson)
        put(
            "generationConfig",
            JSONObject().put("maxOutputTokens", 16384),
        )
    }

    private fun extractTextFromCandidateJson(root: JSONObject): String {
        val candidates = root.optJSONArray("candidates") ?: return ""
        val sb = StringBuilder()
        val firstParts = candidates.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts")
            ?: return ""
        for (i in 0 until firstParts.length()) {
            val part = firstParts.optJSONObject(i) ?: continue
            if (part.optBoolean("thought", false)) continue
            val text = part.optString("text", "")
            if (text.isNotEmpty()) sb.append(text)
        }
        return sb.toString()
    }

    private fun postJson(
        urlStr: String,
        apiKey: String,
        bodyJson: String,
        readTimeoutMs: Int,
    ): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = readTimeoutMs
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("x-goog-api-key", apiKey.trim())
        }
        return try {
            conn.outputStream.use { out ->
                out.write(bodyJson.toByteArray(Charsets.UTF_8))
            }
            val code = conn.responseCode
            if (code in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw GeminiRestException(code, parseRestErrorMessage(code, errBody))
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun parseRestErrorMessage(code: Int, rawErrorBody: String): String {
        val parsed = runCatching {
            JSONObject(rawErrorBody).optJSONObject("error")?.optString("message", "")
        }.getOrNull().orEmpty()
        return if (parsed.isNotBlank()) "HTTP $code: $parsed" else "HTTP $code request failed."
    }
}
