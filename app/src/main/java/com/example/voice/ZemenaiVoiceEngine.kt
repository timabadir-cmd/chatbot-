package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.ai.GeminiRestClient
import com.example.data.model.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "ZemenaiVoiceEngine"
private const val DEFAULT_VOICE_NAME = "Charon"
private const val DEFAULT_MAX_CHUNK_LENGTH = 450
private const val TTS_REQUEST_TIMEOUT_MS = 28_000L
private const val AUDIO_CACHE_LIMIT = 12
private const val DISK_AUDIO_CACHE_DIR = "tts_audio_cache"
private const val DISK_AUDIO_CACHE_LIMIT = 60

private val FIREBASE_TTS_MODELS = listOf(
    "gemini-3.1-flash-tts-preview",
    "gemini-3.8-flash-tts",
)
private val REST_TTS_MODELS = listOf(
    "gemini-3.1-flash-tts-preview",
)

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
    val fallbackNotice: String? = null,
    val usingDeviceTts: Boolean = false,
    val voiceName: String = DEFAULT_VOICE_NAME,
    val queue: ZemenaiVoiceQueueState = ZemenaiVoiceQueueState(),
) {
    val isActiveAudio: Boolean
        get() = status == ZemenaiVoiceStatus.LOADING ||
            status == ZemenaiVoiceStatus.PLAYING ||
            status == ZemenaiVoiceStatus.PAUSED
}

sealed interface PreparedAudio {
    data class Pcm16(val pcmBytes: ByteArray, val sampleRate: Int) : PreparedAudio
    data class Encoded(val bytes: ByteArray, val extension: String) : PreparedAudio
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
            if (isRiffWaveHeader(bytes)) {
                bytes to "wav"
            } else {
                pcm16ToWavBytes(bytes, sampleRate = parseSampleRateFromMime(mimeType)) to "wav"
            }
        }
    }
}

fun prepareAudioForPlayback(bytes: ByteArray, mimeType: String): PreparedAudio {
    val lowerMime = mimeType.lowercase()
    if ("l16" in lowerMime || "pcm" in lowerMime) {
        val sampleRate = parseSampleRateFromMime(mimeType)
        val rawPcm = if (isRiffWaveHeader(bytes) && bytes.size > 44) {
            bytes.copyOfRange(44, bytes.size)
        } else {
            bytes
        }
        return PreparedAudio.Pcm16(pcmBytes = rawPcm, sampleRate = sampleRate)
    }

    if (isRiffWaveHeader(bytes) && bytes.size > 44 && bytes[20] == 1.toByte()) {
        val headerBuf = ByteBuffer.wrap(bytes, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
        val rate = headerBuf.getInt(24).takeIf { it in 8000..96000 } ?: 24000
        return PreparedAudio.Pcm16(
            pcmBytes = bytes.copyOfRange(44, bytes.size),
            sampleRate = rate,
        )
    }

    return when {
        "mpeg" in lowerMime || "mp3" in lowerMime -> PreparedAudio.Encoded(bytes, "mp3")
        "ogg" in lowerMime -> PreparedAudio.Encoded(bytes, "ogg")
        "aac" in lowerMime -> PreparedAudio.Encoded(bytes, "aac")
        "mp4" in lowerMime || "m4a" in lowerMime -> PreparedAudio.Encoded(bytes, "m4a")
        "wav" in lowerMime -> PreparedAudio.Encoded(bytes, "wav")
        else -> PreparedAudio.Pcm16(pcmBytes = bytes, sampleRate = parseSampleRateFromMime(mimeType))
    }
}

private fun isRiffWaveHeader(bytes: ByteArray): Boolean =
    bytes.size >= 12 &&
        bytes[0] == 'R'.code.toByte() &&
        bytes[1] == 'I'.code.toByte() &&
        bytes[2] == 'F'.code.toByte() &&
        bytes[3] == 'F'.code.toByte() &&
        bytes[8] == 'W'.code.toByte() &&
        bytes[9] == 'A'.code.toByte() &&
        bytes[10] == 'V'.code.toByte() &&
        bytes[11] == 'E'.code.toByte()

class ZemenaiVoiceController(
    private val appContext: Context,
    private val scope: CoroutineScope,
    private val voiceName: String = DEFAULT_VOICE_NAME,
    private val maxChunkLength: Int = DEFAULT_MAX_CHUNK_LENGTH,
) {
    private val _state = MutableStateFlow(ZemenaiVoiceState(voiceName = voiceName))
    val state: StateFlow<ZemenaiVoiceState> = _state.asStateFlow()

    private val sessionCounter = AtomicInteger(0)
    private val isPausedFlow = MutableStateFlow(false)
    private var playbackJob: Job? = null
    private var prefetchJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var audioTrack: AudioTrack? = null
    private var lastLanguage: AppLanguage = AppLanguage.AMHARIC
    private var customGeminiApiKey: String = ""
    private var preferredWorkingFirebaseModel: String? = null
    private var preferredWorkingRestModel: String? = null

    private val audioCache = object : LinkedHashMap<String, PreparedAudio>(AUDIO_CACHE_LIMIT, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, PreparedAudio>?): Boolean =
            size > AUDIO_CACHE_LIMIT
    }

    private val firebaseTtsModels = mutableMapOf<String, GenerativeModel>()

    @OptIn(PublicPreviewAPI::class)
    private fun getOrCreateFirebaseTtsModel(modelId: String): GenerativeModel =
        firebaseTtsModels.getOrPut(modelId) {
            Firebase.ai.generativeModel(
                modelName = modelId,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.AUDIO)
                    speechConfig = SpeechConfig(voice = Voice(voiceName))
                },
            )
        }

    // Lazy Android on-device TextToSpeech fallback so reading never fails silently
    private var deviceTts: TextToSpeech? = null
    private var deviceTtsDeferred: CompletableDeferred<Boolean>? = null
    private var deviceUtteranceCont: kotlin.coroutines.Continuation<Unit>? = null
    private var deviceUtteranceId: String? = null

    fun setCustomApiKey(apiKey: String) {
        val clean = apiKey.trim()
        if (clean != customGeminiApiKey) {
            customGeminiApiKey = clean
            preferredWorkingRestModel = null
        }
    }

    fun speak(
        text: String,
        language: AppLanguage,
        sourceTitle: String,
        apiKey: String = customGeminiApiKey,
        expandSheet: Boolean = true,
    ) {
        setCustomApiKey(apiKey)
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
                    fallbackNotice = null,
                    usingDeviceTts = false,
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
                fallbackNotice = null,
                usingDeviceTts = false,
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
        if (_state.value.status != ZemenaiVoiceStatus.PLAYING) return

        if (_state.value.usingDeviceTts) {
            // Device TTS cannot mid-utterance pause reliably across APIs; stop utterance and pause at current chunk
            sessionCounter.incrementAndGet()
            playbackJob?.cancel()
            playbackJob = null
            stopDeviceTtsUtterance()
            _state.update { it.copy(status = ZemenaiVoiceStatus.PAUSED) }
            return
        }

        isPausedFlow.value = true
        val player = mediaPlayer
        if (player != null) {
            runCatching {
                if (player.isPlaying) {
                    player.pause()
                }
            }.onFailure { err ->
                Log.w(TAG, "MediaPlayer pause failed", err)
            }
        }
        val track = audioTrack
        if (track != null) {
            runCatching { track.pause() }.onFailure { err ->
                Log.w(TAG, "AudioTrack pause failed", err)
            }
        }
        _state.update { it.copy(status = ZemenaiVoiceStatus.PAUSED) }
    }

    fun resume(language: AppLanguage = lastLanguage) {
        lastLanguage = language
        val cur = _state.value
        if (cur.status == ZemenaiVoiceStatus.PAUSED && !cur.usingDeviceTts) {
            val player = mediaPlayer
            val track = audioTrack
            if (player != null) {
                runCatching {
                    isPausedFlow.value = false
                    player.start()
                    _state.update { it.copy(status = ZemenaiVoiceStatus.PLAYING, errorMessage = null) }
                }.onFailure { err ->
                    Log.e(TAG, "MediaPlayer resume failed", err)
                    _state.update {
                        it.copy(
                            status = ZemenaiVoiceStatus.ERROR,
                            errorMessage = err.localizedMessage ?: "Audio resume failed.",
                        )
                    }
                }
                return
            } else if (track != null) {
                runCatching {
                    track.play()
                    isPausedFlow.value = false
                    _state.update { it.copy(status = ZemenaiVoiceStatus.PLAYING, errorMessage = null) }
                }.onFailure { err ->
                    Log.e(TAG, "AudioTrack resume failed", err)
                    _state.update {
                        it.copy(
                            status = ZemenaiVoiceStatus.ERROR,
                            errorMessage = err.localizedMessage ?: "Audio resume failed.",
                        )
                    }
                }
                return
            }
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
        isPausedFlow.value = false
        prefetchJob?.cancel()
        prefetchJob = null
        playbackJob?.cancel()
        playbackJob = null
        stopDeviceTtsUtterance()
        scope.launch(Dispatchers.Main.immediate) {
            releaseMediaPlayersOnMain()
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
        isPausedFlow.value = false
        prefetchJob?.cancel()
        prefetchJob = null
        playbackJob?.cancel()
        playbackJob = null
        stopDeviceTtsUtterance()
        runCatching {
            deviceTts?.setOnUtteranceProgressListener(null)
            deviceTts?.shutdown()
            deviceTts = null
        }
        scope.launch(Dispatchers.Main.immediate) {
            releaseMediaPlayersOnMain()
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
        isPausedFlow.value = false
        prefetchJob?.cancel()
        prefetchJob = null
        playbackJob?.cancel()
        stopDeviceTtsUtterance()

        val chunks = _state.value.queue.chunks
        if (startIndex !in chunks.indices) return

        playbackJob = scope.launch {
            withContext(Dispatchers.Main.immediate) {
                releaseMediaPlayersOnMain()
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

                    val cloudResult = runCatching {
                        fetchOrCachedCloudAudio(chunkText, language)
                    }

                    if (sessionCounter.get() != token) return@launch

                    val cloudAudio = cloudResult.getOrNull()
                    if (cloudAudio != null) {
                        _state.update { cur ->
                            cur.copy(usingDeviceTts = false, fallbackNotice = null)
                        }
                        prefetchNextChunk(chunks, index + 1, language, token)
                        playPreparedAudio(cloudAudio, token, index)
                    } else {
                        val cloudErr = cloudResult.exceptionOrNull()
                        if (cloudErr is CancellationException) throw cloudErr
                        val reason = cloudErr?.localizedMessage?.take(140) ?: "Cloud TTS unavailable"
                        Log.w(TAG, "Cloud Charon TTS failed ($reason); falling back to device TextToSpeech", cloudErr)

                        val fallbackMsg = if (language == AppLanguage.AMHARIC) {
                            "የ Charon AI ድምጽ አልተገኘም ($reason) — በመሣሪያው ድምጽ እያነበበ ነው።"
                        } else {
                            "Charon AI voice unavailable ($reason) — reading with device voice."
                        }
                        _state.update { cur ->
                            cur.copy(
                                usingDeviceTts = true,
                                fallbackNotice = fallbackMsg,
                            )
                        }
                        speakWithDeviceTtsSuspending(
                            chunkText = chunkText,
                            language = language,
                            token = token,
                            index = index,
                            cloudFailureReason = reason,
                        )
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
                    Log.e(TAG, "Voice playback failed", e)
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

    private fun prefetchNextChunk(
        chunks: List<String>,
        nextIndex: Int,
        language: AppLanguage,
        token: Int,
    ) {
        if (nextIndex !in chunks.indices) return
        prefetchJob?.cancel()
        val nextText = chunks[nextIndex]
        prefetchJob = scope.launch {
            if (sessionCounter.get() != token) return@launch
            runCatching {
                fetchOrCachedCloudAudio(nextText, language)
            }.onFailure { err ->
                if (err is CancellationException) throw err
            }
        }
    }

    private suspend fun fetchOrCachedCloudAudio(
        chunkText: String,
        language: AppLanguage,
    ): PreparedAudio {
        val activeKey = customGeminiApiKey
        val modeTag = if (activeKey.isNotBlank()) "REST" else "FIREBASE"
        val cacheKey = "$modeTag::${language.name}::$voiceName::$chunkText"
        synchronized(audioCache) {
            audioCache[cacheKey]?.let { return it }
        }

        // Check persistent disk cache before hitting network
        val diskHit = withContext(Dispatchers.IO) {
            readFromDiskCache(cacheKey)
        }
        if (diskHit != null) {
            synchronized(audioCache) {
                audioCache[cacheKey] = diskHit
            }
            return diskHit
        }

        val (rawBytes, mimeType) = if (activeKey.isNotBlank()) {
            fetchViaRestApiKey(activeKey, chunkText)
        } else {
            fetchViaFirebaseAi(chunkText)
        }

        val prepared = prepareAudioForPlayback(rawBytes, mimeType)
        synchronized(audioCache) {
            audioCache[cacheKey] = prepared
        }
        withContext(Dispatchers.IO) {
            writeToDiskCache(cacheKey, prepared)
        }
        return prepared
    }

    private fun ttsCacheDir(): File = File(appContext.cacheDir, DISK_AUDIO_CACHE_DIR).apply {
        if (!exists()) mkdirs()
    }

    private fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (b in digest) {
                val i = b.toInt() and 0xFF
                if (i < 0x10) append('0')
                append(Integer.toHexString(i))
            }
        }
    }

    private fun readFromDiskCache(cacheKey: String): PreparedAudio? {
        return runCatching {
            val dir = ttsCacheDir()
            val prefix = "${sha256Hex(cacheKey)}."
            val match = dir.listFiles { f -> f.isFile && f.name.startsWith(prefix) && !f.name.endsWith(".tmp") }
                ?.firstOrNull() ?: return null
            val bytes = match.readBytes()
            if (bytes.isEmpty()) return null
            match.setLastModified(System.currentTimeMillis())
            val suffix = match.name.removePrefix(prefix)
            when {
                suffix.startsWith("pcm_") -> {
                    val sampleRate = suffix.removePrefix("pcm_").toIntOrNull()?.coerceIn(8000, 48000) ?: 24000
                    PreparedAudio.Pcm16(bytes, sampleRate)
                }
                suffix.startsWith("enc_") -> {
                    val ext = suffix.removePrefix("enc_").ifBlank { "wav" }
                    PreparedAudio.Encoded(bytes, ext)
                }
                else -> null
            }
        }.getOrNull()
    }

    private fun writeToDiskCache(cacheKey: String, prepared: PreparedAudio) {
        runCatching {
            val dir = ttsCacheDir()
            val hash = sha256Hex(cacheKey)
            val fileName = when (prepared) {
                is PreparedAudio.Pcm16 -> "$hash.pcm_${prepared.sampleRate}"
                is PreparedAudio.Encoded -> "$hash.enc_${prepared.extension.ifBlank { "wav" }}"
            }
            val bytes = when (prepared) {
                is PreparedAudio.Pcm16 -> prepared.pcmBytes
                is PreparedAudio.Encoded -> prepared.bytes
            }
            if (bytes.isEmpty()) return
            val target = File(dir, fileName)
            val tmp = File(dir, "$fileName.tmp")
            tmp.writeBytes(bytes)
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            // Enforce bounded LRU cache size on disk
            val files = dir.listFiles { f -> f.isFile && !f.name.endsWith(".tmp") }
                ?.sortedBy { it.lastModified() } ?: return
            if (files.size > DISK_AUDIO_CACHE_LIMIT) {
                files.take(files.size - DISK_AUDIO_CACHE_LIMIT).forEach { it.delete() }
            }
        }
    }

    private suspend fun fetchViaRestApiKey(
        apiKey: String,
        prompt: String,
    ): Pair<ByteArray, String> {
        val modelsToTry = buildList {
            preferredWorkingRestModel?.let { add(it) }
            REST_TTS_MODELS.forEach { if (it !in this) add(it) }
        }
        var lastError: Exception? = null
        for (modelId in modelsToTry) {
            try {
                val res = withTimeout(TTS_REQUEST_TIMEOUT_MS) {
                    GeminiRestClient.generateTtsAudio(
                        apiKey = apiKey,
                        modelId = modelId,
                        prompt = prompt,
                        voiceName = voiceName,
                    )
                }
                preferredWorkingRestModel = modelId
                return res
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "REST TTS attempt with $modelId failed: ${e.message}")
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Gemini REST TTS failed.")
    }

    private suspend fun fetchViaFirebaseAi(
        prompt: String,
    ): Pair<ByteArray, String> {
        val modelsToTry = buildList {
            preferredWorkingFirebaseModel?.let { add(it) }
            FIREBASE_TTS_MODELS.forEach { if (it !in this) add(it) }
        }
        var lastError: Exception? = null
        for (modelId in modelsToTry) {
            try {
                val response = withTimeout(TTS_REQUEST_TIMEOUT_MS) {
                    withContext(Dispatchers.IO) {
                        getOrCreateFirebaseTtsModel(modelId).generateContent(prompt)
                    }
                }
                val candidateParts = response.inlineDataParts.ifEmpty {
                    response.candidates
                        .flatMap { it.content.parts }
                        .filterIsInstance<InlineDataPart>()
                }
                val audioPart = candidateParts.firstOrNull { part ->
                    part.inlineData.isNotEmpty() &&
                        (part.mimeType.startsWith("audio/", ignoreCase = true) || part.mimeType.isBlank())
                } ?: candidateParts.firstOrNull { it.inlineData.isNotEmpty() }
                    ?: error("Model $modelId returned no audio data.")

                preferredWorkingFirebaseModel = modelId
                return audioPart.inlineData to audioPart.mimeType
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Firebase TTS attempt with $modelId failed: ${e.message}")
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Firebase AI Logic TTS failed.")
    }

    private suspend fun playPreparedAudio(
        prepared: PreparedAudio,
        token: Int,
        chunkIndex: Int,
    ) {
        when (prepared) {
            is PreparedAudio.Pcm16 -> playPcmWithAudioTrack(
                pcmBytes = prepared.pcmBytes,
                sampleRate = prepared.sampleRate,
                token = token,
            )
            is PreparedAudio.Encoded -> {
                val tempFile = withContext(Dispatchers.IO) {
                    File(appContext.cacheDir, "zemeni_charon_${token}_$chunkIndex.${prepared.extension}")
                        .also { it.writeBytes(prepared.bytes) }
                }
                try {
                    playFileSuspending(file = tempFile, token = token)
                } finally {
                    withContext(Dispatchers.IO) {
                        tempFile.delete()
                    }
                }
            }
        }
    }

    private suspend fun playPcmWithAudioTrack(
        pcmBytes: ByteArray,
        sampleRate: Int,
        token: Int,
    ) = withContext(Dispatchers.IO) {
        if (pcmBytes.isEmpty() || sessionCounter.get() != token) return@withContext

        val frameBytes = 2 // 16-bit mono
        val totalFrames = pcmBytes.size / frameBytes
        val minBufSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(sampleRate * frameBytes / 4)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBufSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = track
        try {
            track.play()
            _state.update { it.copy(status = ZemenaiVoiceStatus.PLAYING, errorMessage = null) }

            var offset = 0
            val writeChunkSize = (sampleRate / 10) * frameBytes
            while (offset < pcmBytes.size && sessionCounter.get() == token) {
                if (isPausedFlow.value) {
                    runCatching { track.pause() }
                    isPausedFlow.first { !it || sessionCounter.get() != token }
                    if (sessionCounter.get() != token) break
                    runCatching { track.play() }
                }
                val toWrite = (pcmBytes.size - offset).coerceAtMost(writeChunkSize)
                val written = track.write(pcmBytes, offset, toWrite)
                if (written < 0) {
                    throw IllegalStateException("AudioTrack write error: $written")
                }
                offset += written
            }

            // Drain tail frames so last syllables aren't clipped
            var stallTicks = 0
            var lastHead = -1
            while (sessionCounter.get() == token) {
                if (isPausedFlow.value) {
                    runCatching { track.pause() }
                    isPausedFlow.first { !it || sessionCounter.get() != token }
                    if (sessionCounter.get() != token) break
                    runCatching { track.play() }
                }
                val head = runCatching { track.playbackHeadPosition }.getOrDefault(totalFrames)
                if (head >= totalFrames || stallTicks > 20) break
                if (head == lastHead) stallTicks++ else stallTicks = 0
                lastHead = head
                delay(40L)
            }
        } finally {
            if (audioTrack === track) audioTrack = null
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING || track.playState == AudioTrack.PLAYSTATE_PAUSED) {
                    track.pause()
                    track.flush()
                    track.stop()
                }
            }
            runCatching { track.release() }
        }
    }

    private suspend fun playFileSuspending(file: File, token: Int) {
        withContext(Dispatchers.Main) {
            if (sessionCounter.get() != token) return@withContext

            suspendCancellableCoroutine<Unit> { cont ->
                releaseMediaPlayersOnMain()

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
                    releaseMediaPlayersOnMain()
                }

                try {
                    player.setDataSource(file.absolutePath)
                    player.prepare()
                    if (sessionCounter.get() != token) {
                        releaseMediaPlayersOnMain()
                        if (cont.isActive) cont.cancel()
                        return@suspendCancellableCoroutine
                    }
                    _state.update { it.copy(status = ZemenaiVoiceStatus.PLAYING, errorMessage = null) }
                    player.start()
                } catch (e: Exception) {
                    releaseMediaPlayersOnMain()
                    if (cont.isActive) {
                        cont.resumeWithException(e)
                    }
                }
            }
        }
    }

    private suspend fun ensureDeviceTtsReady(): Boolean = withContext(Dispatchers.Main) {
        val existingDeferred = deviceTtsDeferred
        if (deviceTts != null && existingDeferred?.isCompleted == true) {
            return@withContext runCatching { existingDeferred.await() }.getOrDefault(false)
        }

        val deferred = existingDeferred ?: CompletableDeferred<Boolean>().also { def ->
            deviceTtsDeferred = def
            lateinit var created: TextToSpeech
            created = TextToSpeech(appContext) { initStatus ->
                val ok = initStatus == TextToSpeech.SUCCESS
                if (ok) {
                    created.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    created.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}

                        override fun onDone(utteranceId: String?) {
                            if (utteranceId == deviceUtteranceId) {
                                val c = deviceUtteranceCont
                                deviceUtteranceCont = null
                                deviceUtteranceId = null
                                c?.resume(Unit)
                            }
                        }

                        @Suppress("OVERRIDE_DEPRECATION")
                        override fun onError(utteranceId: String?) {
                            if (utteranceId == deviceUtteranceId) {
                                val c = deviceUtteranceCont
                                deviceUtteranceCont = null
                                deviceUtteranceId = null
                                c?.resumeWithException(IllegalStateException("Device TTS failed."))
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            if (utteranceId == deviceUtteranceId) {
                                val c = deviceUtteranceCont
                                deviceUtteranceCont = null
                                deviceUtteranceId = null
                                c?.resumeWithException(IllegalStateException("Device TTS error ($errorCode)."))
                            }
                        }

                        override fun onStop(utteranceId: String?, interrupted: Boolean) {
                            if (utteranceId == deviceUtteranceId) {
                                val c = deviceUtteranceCont
                                deviceUtteranceCont = null
                                deviceUtteranceId = null
                                c?.resume(Unit)
                            }
                        }
                    })
                }
                def.complete(ok)
            }
            deviceTts = created
        }

        withTimeoutOrNull(4_500L) { deferred.await() } ?: false
    }

    private suspend fun speakWithDeviceTtsSuspending(
        chunkText: String,
        language: AppLanguage,
        token: Int,
        index: Int,
        cloudFailureReason: String,
    ) {
        val ready = ensureDeviceTtsReady()
        val tts = deviceTts
        if (!ready || tts == null) {
            throw IllegalStateException("Charon TTS failed ($cloudFailureReason) and device TextToSpeech is unavailable.")
        }

        withContext(Dispatchers.Main) {
            if (sessionCounter.get() != token) return@withContext

            val preferredLocale = Locale.forLanguageTag(language.speechLocaleTag)
            val availability = tts.isLanguageAvailable(preferredLocale)
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                tts.language = preferredLocale
            } else if (language == AppLanguage.AMHARIC) {
                val fallbackAm = Locale.forLanguageTag("am")
                if (tts.isLanguageAvailable(fallbackAm) >= TextToSpeech.LANG_AVAILABLE) {
                    tts.language = fallbackAm
                }
            } else {
                tts.language = Locale.US
            }

            val utteranceId = "zemeni_dev_${token}_$index"
            suspendCancellableCoroutine<Unit> { cont ->
                deviceUtteranceId = utteranceId
                deviceUtteranceCont = cont

                cont.invokeOnCancellation {
                    if (deviceUtteranceId == utteranceId) {
                        deviceUtteranceId = null
                        deviceUtteranceCont = null
                    }
                    runCatching { tts.stop() }
                }

                _state.update { it.copy(status = ZemenaiVoiceStatus.PLAYING, errorMessage = null) }
                val speakRes = tts.speak(chunkText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                if (speakRes == TextToSpeech.ERROR && cont.isActive) {
                    deviceUtteranceId = null
                    deviceUtteranceCont = null
                    cont.resumeWithException(
                        IllegalStateException("Charon TTS failed ($cloudFailureReason) and device speech failed.")
                    )
                }
            }
        }
    }

    private fun stopDeviceTtsUtterance() {
        deviceUtteranceId = null
        deviceUtteranceCont = null
        runCatching { deviceTts?.stop() }
    }

    private fun releaseMediaPlayersOnMain() {
        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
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

        val track = audioTrack
        audioTrack = null
        if (track != null) {
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING || track.playState == AudioTrack.PLAYSTATE_PAUSED) {
                    track.pause()
                    track.flush()
                    track.stop()
                }
            }
            runCatching { track.release() }
        }
    }
}
