package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.example.data.model.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "ZemenaiVoiceEngine"
private const val DEFAULT_TTS_MODEL = "gemini-3.1-flash-tts-preview"
private const val DEFAULT_VOICE_NAME = "Charon"
private const val DEFAULT_MAX_CHUNK_LENGTH = 450
private const val TTS_REQUEST_TIMEOUT_MS = 30_000L
private const val AUDIO_CACHE_LIMIT = 12

private val SENTENCE_SPLIT_REGEX = Regex("(?<=[።፡፡?!.])\\s+")
private val PARAGRAPH_SPLIT_REGEX = Regex("\\n\\s*\\n")
private val SAMPLE_RATE_REGEX = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE)

enum class ZemenaiVoiceStatus {
    IDLE,
    LOADING,
    PLAYING,
    PAUSED,
    STOPPED,
    ERROR,
}

data class ZemenaiVoiceQueueState(
    val chunks: List<String> = emptyList(),
    val currentIndex: Int = -1,
    val totalChunks: Int = 0,
    val currentChunkText: String = "",
)

data class ZemenaiVoiceState(
    val isPanelVisible: Boolean = false,
    val isSheetExpanded: Boolean = false,
    val sourceTitle: String = "",
    val status: ZemenaiVoiceStatus = ZemenaiVoiceStatus.IDLE,
    val statusDetail: String = "",
    val errorMessage: String? = null,
    val voiceName: String = DEFAULT_VOICE_NAME,
    val queue: ZemenaiVoiceQueueState = ZemenaiVoiceQueueState(),
) {
    val isActiveAudio: Boolean
        get() = status == ZemenaiVoiceStatus.LOADING ||
            status == ZemenaiVoiceStatus.PLAYING ||
            status == ZemenaiVoiceStatus.PAUSED
}

/**
 * Splits Amharic and English legal text into paragraph- and sentence-aware TTS chunks
 * up to [maxChunkLength] characters, preserving Ethiopic punctuation boundaries (። ፡).
 */
fun splitZemenaiChunks(
    text: String,
    maxChunkLength: Int = DEFAULT_MAX_CHUNK_LENGTH,
): List<String> {
    val normalized = text.replace("\r\n", "\n").trim()
    if (normalized.isEmpty()) return emptyList()
    val safeLimit = maxChunkLength.coerceAtLeast(1)

    val paragraphs = normalized
        .split(PARAGRAPH_SPLIT_REGEX)
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    val rawUnits = mutableListOf<String>()
    for (para in paragraphs) {
        val sentences = para
            .split(SENTENCE_SPLIT_REGEX)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        for (sentence in sentences) {
            if (sentence.length <= safeLimit) {
                rawUnits += sentence
            } else {
                var offset = 0
                while (offset < sentence.length) {
                    val end = (offset + safeLimit).coerceAtMost(sentence.length)
                    val piece = sentence.substring(offset, end).trim()
                    if (piece.isNotEmpty()) {
                        rawUnits += piece
                    }
                    offset = end
                }
            }
        }
    }

    val merged = mutableListOf<String>()
    var buffer = ""
    for (unit in rawUnits) {
        if (buffer.isEmpty()) {
            buffer = unit
        } else if (buffer.length + unit.length + 1 <= safeLimit) {
            buffer = "$buffer $unit"
        } else {
            merged += buffer
            buffer = unit
        }
    }
    if (buffer.isNotEmpty()) {
        merged += buffer
    }
    return merged
}

fun parseSampleRateFromMime(mimeType: String, defaultRate: Int = 24000): Int {
    val match = SAMPLE_RATE_REGEX.find(mimeType) ?: return defaultRate
    return match.groupValues.getOrNull(1)?.toIntOrNull()?.takeIf { it in 8000..96000 } ?: defaultRate
}

fun pcm16ToWavBytes(
    pcmBytes: ByteArray,
    sampleRate: Int = 24000,
    channels: Int = 1,
): ByteArray {
    val bitsPerSample = 16
    val byteRate = sampleRate * channels * bitsPerSample / 8
    val blockAlign = channels * bitsPerSample / 8
    val dataSize = pcmBytes.size
    val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)

    buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
    buffer.putInt(36 + dataSize)
    buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
    buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
    buffer.putInt(16)
    buffer.putShort(1.toShort())
    buffer.putShort(channels.toShort())
    buffer.putInt(sampleRate)
    buffer.putInt(byteRate)
    buffer.putShort(blockAlign.toShort())
    buffer.putShort(bitsPerSample.toShort())
    buffer.put("data".toByteArray(Charsets.US_ASCII))
    buffer.putInt(dataSize)
    buffer.put(pcmBytes)
    return buffer.array()
}

fun preparePlayableAudio(bytes: ByteArray, mimeType: String): Pair<ByteArray, String> {
    val lowerMime = mimeType.lowercase()
    return when {
        "l16" in lowerMime || "pcm" in lowerMime -> {
            val rate = parseSampleRateFromMime(mimeType)
            pcm16ToWavBytes(bytes, sampleRate = rate) to "wav"
        }
        "wav" in lowerMime -> bytes to "wav"
        "mpeg" in lowerMime || "mp3" in lowerMime -> bytes to "mp3"
        "ogg" in lowerMime -> bytes to "ogg"
        "aac" in lowerMime -> bytes to "aac"
        "mp4" in lowerMime || "m4a" in lowerMime -> bytes to "m4a"
        else -> {
            // If raw bytes do not start with a known audio container magic header, wrap as PCM16 WAV
            val isRiff = bytes.size >= 4 &&
                bytes[0] == 'R'.code.toByte() &&
                bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() &&
                bytes[3] == 'F'.code.toByte()
            if (isRiff) {
                bytes to "wav"
            } else {
                pcm16ToWavBytes(bytes, sampleRate = parseSampleRateFromMime(mimeType)) to "wav"
            }
        }
    }
}

class ZemenaiVoiceController(
    private val appContext: Context,
    private val scope: CoroutineScope,
    private val modelName: String = DEFAULT_TTS_MODEL,
    private val voiceName: String = DEFAULT_VOICE_NAME,
    private val maxChunkLength: Int = DEFAULT_MAX_CHUNK_LENGTH,
) {
    private val _state = MutableStateFlow(ZemenaiVoiceState(voiceName = voiceName))
    val state: StateFlow<ZemenaiVoiceState> = _state.asStateFlow()

    private val sessionCounter = AtomicInteger(0)
    private var playbackJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var lastLanguage: AppLanguage = AppLanguage.AMHARIC

    private val audioCache = object : LinkedHashMap<String, Pair<ByteArray, String>>(AUDIO_CACHE_LIMIT, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<ByteArray, String>>?): Boolean =
            size > AUDIO_CACHE_LIMIT
    }

    @OptIn(PublicPreviewAPI::class)
    private val ttsModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(voice = Voice(voiceName))
            },
        )
    }

    fun speak(
        text: String,
        language: AppLanguage,
        sourceTitle: String,
        expandSheet: Boolean = true,
    ) {
        lastLanguage = language
        val chunks = splitZemenaiChunks(text, maxChunkLength)
        if (chunks.isEmpty()) {
            _state.update {
                it.copy(
                    isPanelVisible = true,
                    isSheetExpanded = expandSheet,
                    sourceTitle = sourceTitle,
                    status = ZemenaiVoiceStatus.IDLE,
                    errorMessage = null,
                    queue = ZemenaiVoiceQueueState(),
                )
            }
            return
        }

        _state.update {
            it.copy(
                isPanelVisible = true,
                isSheetExpanded = expandSheet,
                sourceTitle = sourceTitle,
                errorMessage = null,
                queue = ZemenaiVoiceQueueState(
                    chunks = chunks,
                    currentIndex = 0,
                    totalChunks = chunks.size,
                    currentChunkText = chunks.first(),
                ),
            )
        }
        startQueueFrom(startIndex = 0, language = language)
    }

    fun openReaderSheet() {
        _state.update { it.copy(isPanelVisible = true, isSheetExpanded = true) }
    }

    fun collapseReaderSheet() {
        val current = _state.value
        if (current.isActiveAudio || current.status == ZemenaiVoiceStatus.ERROR) {
            _state.update { it.copy(isSheetExpanded = false) }
        } else {
            _state.update { it.copy(isSheetExpanded = false, isPanelVisible = false) }
        }
    }

    fun dismissCompletely() {
        stop()
        _state.update { it.copy(isSheetExpanded = false, isPanelVisible = false) }
    }

    fun pause() {
        val player = mediaPlayer ?: return
        if (_state.value.status == ZemenaiVoiceStatus.PLAYING) {
            runCatching {
                if (player.isPlaying) {
                    player.pause()
                    _state.update { it.copy(status = ZemenaiVoiceStatus.PAUSED) }
                }
            }.onFailure { err ->
                Log.w(TAG, "Pause failed", err)
            }
        }
    }

    fun resume(language: AppLanguage = lastLanguage) {
        lastLanguage = language
        val cur = _state.value
        val player = mediaPlayer
        if (cur.status == ZemenaiVoiceStatus.PAUSED && player != null) {
            runCatching {
                player.start()
                _state.update { it.copy(status = ZemenaiVoiceStatus.PLAYING, errorMessage = null) }
            }.onFailure { err ->
                Log.e(TAG, "Resume failed", err)
                _state.update {
                    it.copy(
                        status = ZemenaiVoiceStatus.ERROR,
                        errorMessage = err.localizedMessage ?: "Audio resume failed.",
                    )
                }
            }
            return
        }

        val chunks = cur.queue.chunks
        if (chunks.isNotEmpty() &&
            cur.status != ZemenaiVoiceStatus.PLAYING &&
            cur.status != ZemenaiVoiceStatus.LOADING
        ) {
            val targetIndex = cur.queue.currentIndex.takeIf { it in chunks.indices } ?: 0
            startQueueFrom(startIndex = targetIndex, language = language)
        }
    }

    fun next(language: AppLanguage = lastLanguage) {
        lastLanguage = language
        val cur = _state.value
        val chunks = cur.queue.chunks
        if (chunks.isEmpty()) return
        val nextIndex = cur.queue.currentIndex + 1
        if (nextIndex >= chunks.size) {
            stop()
            return
        }
        startQueueFrom(startIndex = nextIndex, language = language)
    }

    fun prev(language: AppLanguage = lastLanguage) {
        lastLanguage = language
        val cur = _state.value
        val chunks = cur.queue.chunks
        if (chunks.isEmpty()) return
        val prevIndex = (cur.queue.currentIndex - 1).coerceAtLeast(0)
        startQueueFrom(startIndex = prevIndex, language = language)
    }

    fun jumpTo(index: Int, language: AppLanguage = lastLanguage) {
        lastLanguage = language
        val chunks = _state.value.queue.chunks
        if (index !in chunks.indices) return
        startQueueFrom(startIndex = index, language = language)
    }

    fun stop() {
        sessionCounter.incrementAndGet()
        playbackJob?.cancel()
        playbackJob = null
        scope.launch(Dispatchers.Main.immediate) {
            releasePlayerOnMain()
        }
        _state.update { cur ->
            val chunks = cur.queue.chunks
            cur.copy(
                status = ZemenaiVoiceStatus.STOPPED,
                statusDetail = "",
                errorMessage = null,
                queue = ZemenaiVoiceQueueState(
                    chunks = chunks,
                    currentIndex = -1,
                    totalChunks = chunks.size,
                    currentChunkText = "",
                ),
            )
        }
    }

    fun release() {
        sessionCounter.incrementAndGet()
        playbackJob?.cancel()
        playbackJob = null
        scope.launch(Dispatchers.Main.immediate) {
            releasePlayerOnMain()
        }
        audioCache.clear()
        runCatching {
            appContext.cacheDir.listFiles { file ->
                file.name.startsWith("zemeni_charon_")
            }?.forEach { it.delete() }
        }
    }

    private fun startQueueFrom(startIndex: Int, language: AppLanguage) {
        val token = sessionCounter.incrementAndGet()
        playbackJob?.cancel()

        val chunks = _state.value.queue.chunks
        if (startIndex !in chunks.indices) return

        playbackJob = scope.launch {
            withContext(Dispatchers.Main.immediate) {
                releasePlayerOnMain()
            }

            try {
                for (index in startIndex until chunks.size) {
                    if (sessionCounter.get() != token) return@launch
                    val chunkText = chunks[index]

                    _state.update { cur ->
                        cur.copy(
                            status = ZemenaiVoiceStatus.LOADING,
                            statusDetail = "${index + 1}/${chunks.size}",
                            errorMessage = null,
                            queue = ZemenaiVoiceQueueState(
                                chunks = chunks,
                                currentIndex = index,
                                totalChunks = chunks.size,
                                currentChunkText = chunkText,
                            ),
                        )
                    }

                    val (audioBytes, ext) = fetchOrCachedAudio(chunkText, language)
                    if (sessionCounter.get() != token) return@launch

                    val tempFile = withContext(Dispatchers.IO) {
                        val file = File(appContext.cacheDir, "zemeni_charon_${token}_$index.$ext")
                        file.writeBytes(audioBytes)
                        file
                    }

                    try {
                        playFileSuspending(
                            file = tempFile,
                            token = token,
                        )
                    } finally {
                        withContext(Dispatchers.IO) {
                            tempFile.delete()
                        }
                    }
                }

                if (sessionCounter.get() == token) {
                    _state.update { cur ->
                        cur.copy(
                            status = ZemenaiVoiceStatus.IDLE,
                            statusDetail = "",
                            errorMessage = null,
                            queue = ZemenaiVoiceQueueState(
                                chunks = chunks,
                                currentIndex = -1,
                                totalChunks = chunks.size,
                                currentChunkText = "",
                            ),
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (sessionCounter.get() == token) {
                    Log.e(TAG, "Charon voice playback error", e)
                    _state.update { cur ->
                        cur.copy(
                            status = ZemenaiVoiceStatus.ERROR,
                            statusDetail = "",
                            errorMessage = e.localizedMessage ?: "Voice generation failed.",
                        )
                    }
                }
            }
        }
    }

    private suspend fun fetchOrCachedAudio(
        chunkText: String,
        language: AppLanguage,
    ): Pair<ByteArray, String> {
        val cacheKey = "${language.name}::$voiceName::$chunkText"
        synchronized(audioCache) {
            audioCache[cacheKey]?.let { return it }
        }

        val prompt = """
            Read the following ${language.aiLanguageName} text clearly, calmly, and naturally.
            Do not add, remove, summarize, or translate anything:

            $chunkText
        """.trimIndent()

        val response = withTimeout(TTS_REQUEST_TIMEOUT_MS) {
            withContext(Dispatchers.IO) {
                ttsModel.generateContent(prompt)
            }
        }

        val audioPart = response.inlineDataParts.firstOrNull { part ->
            part.mimeType.startsWith("audio/", ignoreCase = true) || part.inlineData.isNotEmpty()
        } ?: error("Gemini TTS returned no audio data for this chunk.")

        val playable = preparePlayableAudio(audioPart.inlineData, audioPart.mimeType)
        synchronized(audioCache) {
            audioCache[cacheKey] = playable
        }
        return playable
    }

    private suspend fun playFileSuspending(file: File, token: Int) {
        withContext(Dispatchers.Main) {
            if (sessionCounter.get() != token) return@withContext

            suspendCancellableCoroutine<Unit> { cont ->
                releasePlayerOnMain()

                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setOnCompletionListener {
                        if (cont.isActive) {
                            cont.resume(Unit)
                        }
                    }
                    setOnErrorListener { _, what, extra ->
                        if (cont.isActive) {
                            cont.resumeWithException(
                                IllegalStateException("Audio player error (what=$what, extra=$extra)")
                            )
                        }
                        true
                    }
                }
                mediaPlayer = player

                cont.invokeOnCancellation {
                    releasePlayerOnMain()
                }

                try {
                    player.setDataSource(file.absolutePath)
                    player.prepare()
                    if (sessionCounter.get() != token) {
                        releasePlayerOnMain()
                        if (cont.isActive) cont.cancel()
                        return@suspendCancellableCoroutine
                    }
                    _state.update { it.copy(status = ZemenaiVoiceStatus.PLAYING, errorMessage = null) }
                    player.start()
                } catch (e: Exception) {
                    releasePlayerOnMain()
                    if (cont.isActive) {
                        cont.resumeWithException(e)
                    }
                }
            }
        }
    }

    private fun releasePlayerOnMain() {
        val player = mediaPlayer ?: return
        mediaPlayer = null
        runCatching {
            player.setOnCompletionListener(null)
            player.setOnErrorListener(null)
            if (player.isPlaying) {
                player.stop()
            }
            player.reset()
        }
        runCatching {
            player.release()
        }
    }
}
