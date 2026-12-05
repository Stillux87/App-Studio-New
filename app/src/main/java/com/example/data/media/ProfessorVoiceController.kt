package com.example.data.media

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice as AndroidTtsVoice
import android.util.Log
import com.example.data.ai.GeminiProfessorService
import com.example.data.ai.SynthesizedAudio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.UUID

enum class VoiceEngineStatus(val labelIt: String) {
    READY("Pronto · Voce Gemini"),
    LISTENING("Il Professore ti ascolta..."),
    THINKING("Il Professore sta riflettendo..."),
    SPEAKING_GEMINI("Voce nativa Gemini attiva"),
    SPEAKING_FALLBACK("Voce italiana dispositivo (fallback)"),
    ERROR("Microfono o audio non disponibile")
}

class ProfessorVoiceController(
    private val context: Context,
    private val geminiService: GeminiProfessorService,
    private val scope: CoroutineScope
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var fallbackTts: TextToSpeech? = null
    private var ttsReady = false
    private var mediaPlayer: MediaPlayer? = null
    private var audioTrack: AudioTrack? = null
    private var speakJob: Job? = null
    private val audioCache = object : LinkedHashMap<String, SynthesizedAudio>(24, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, SynthesizedAudio>?): Boolean = size > 24
    }

    private val _status = MutableStateFlow(VoiceEngineStatus.READY)
    val status: StateFlow<VoiceEngineStatus> = _status.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _soundLevel = MutableStateFlow(0f)
    val soundLevel: StateFlow<Float> = _soundLevel.asStateFlow()

    private val _lastSpokenText = MutableStateFlow("")
    val lastSpokenText: StateFlow<String> = _lastSpokenText.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    init {
        fallbackTts = TextToSpeech(context.applicationContext) { initStatus ->
            if (initStatus == TextToSpeech.SUCCESS) {
                fallbackTts?.language = Locale.ITALIAN
                selectBestItalianNeuralVoice(fallbackTts)
                fallbackTts?.setSpeechRate(1.02f)
                fallbackTts?.setPitch(1.0f)
                ttsReady = true
            }
        }
    }

    private fun selectBestItalianNeuralVoice(tts: TextToSpeech?) {
        try {
            val voices = tts?.voices ?: return
            val italianVoices = voices.filter { it.locale?.language.equals("it", ignoreCase = true) }
            val best = italianVoices.maxByOrNull { v ->
                var score = v.quality
                if (v.name.contains("network", ignoreCase = true)) score += 150
                if (v.name.contains("itd", ignoreCase = true) || v.name.contains("itc", ignoreCase = true)) score += 80
                if (v.quality >= AndroidTtsVoice.QUALITY_HIGH) score += 100
                score
            }
            if (best != null) {
                tts.voice = best
                Log.i("ProfessorVoice", "Selected fallback Italian voice: ${best.name} (quality=${best.quality})")
            }
        } catch (e: Exception) {
            Log.w("ProfessorVoice", "Could not select neural fallback voice: ${e.message}")
        }
    }

    fun startListening(
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopSpeaking()
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _status.value = VoiceEngineStatus.ERROR
                onError("Riconoscimento vocale non disponibile su questo dispositivo. Puoi scrivere la risposta!")
                return@post
            }
            try {
                speechRecognizer?.destroy()
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                speechRecognizer = recognizer
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                        _status.value = VoiceEngineStatus.LISTENING
                        _partialTranscript.value = ""
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        _soundLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _soundLevel.value = 0f
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _soundLevel.value = 0f
                        _status.value = VoiceEngineStatus.READY
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Problema audio del microfono."
                            SpeechRecognizer.ERROR_NO_MATCH -> "Non ho sentito bene, prova a ripetere!"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Nessuna voce rilevata. Tocca il microfono per riprovare."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permesso microfono necessario per parlare."
                            else -> "Riprova a parlare o scrivi la tua risposta."
                        }
                        onError(msg)
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _soundLevel.value = 0f
                        _status.value = VoiceEngineStatus.READY
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull().orEmpty().trim()
                        if (text.isNotBlank()) {
                            _partialTranscript.value = text
                            onFinalResult(text)
                        } else {
                            onError("Non ho capito bene, riprova!")
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull().orEmpty()
                        if (partial.isNotBlank()) {
                            _partialTranscript.value = partial
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "it-IT")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "it-IT")
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                recognizer.startListening(intent)
            } catch (e: Exception) {
                Log.e("ProfessorVoice", "Failed to start speech recognizer", e)
                _isListening.value = false
                _status.value = VoiceEngineStatus.ERROR
                onError("Microfono non disponibile: ${e.localizedMessage ?: "errore sconosciuto"}")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }
            _isListening.value = false
            _soundLevel.value = 0f
            if (!_isSpeaking.value) {
                _status.value = VoiceEngineStatus.READY
            }
        }
    }

    fun speak(text: String, voiceEnabled: Boolean = true) {
        if (!voiceEnabled || text.isBlank()) return
        stopSpeaking()
        _lastSpokenText.value = text
        speakJob = scope.launch {
            _status.value = VoiceEngineStatus.THINKING
            val segments = splitIntoSpeechSegments(text)
            var anyGeminiPlayed = false
            for (segment in segments) {
                val cacheKey = segment.trim()
                val cached = synchronized(audioCache) { audioCache[cacheKey] }
                if (cached != null && cached.bytes.isNotEmpty()) {
                    val ok = playAudioBytes(cached.bytes, cached.mimeType)
                    if (ok) {
                        anyGeminiPlayed = true
                        continue
                    }
                }
                val streamedOk = streamAndPlaySegment(segment)
                if (streamedOk) {
                    anyGeminiPlayed = true
                } else {
                    if (!anyGeminiPlayed) {
                        // Fall back seamlessly to high-quality Italian neural TTS on device
                        speakWithFallbackTts(text)
                    }
                    return@launch
                }
            }
            _isSpeaking.value = false
            _status.value = VoiceEngineStatus.READY
        }
    }

    private suspend fun streamAndPlaySegment(segment: String): Boolean = withContext(Dispatchers.IO) {
        var track: AudioTrack? = null
        var sampleRate = 24000
        var detectedMime = "audio/L16;codec=pcm;rate=24000"
        val cacheBuffer = ByteArrayOutputStream()
        var streamedPcm = false
        val nonPcmBuffer = ByteArrayOutputStream()

        try {
            geminiService.streamProfessorSpeech(segment).collect { chunk ->
                detectedMime = chunk.mimeType
                val isPcm = detectedMime.contains("pcm", ignoreCase = true) ||
                    detectedMime.contains("L16", ignoreCase = true)

                if (isPcm) {
                    if (track == null) {
                        sampleRate = extractSampleRate(detectedMime) ?: 24000
                        val minBuf = AudioTrack.getMinBufferSize(
                            sampleRate,
                            AudioFormat.CHANNEL_OUT_MONO,
                            AudioFormat.ENCODING_PCM_16BIT
                        ).coerceAtLeast(4096)
                        track = AudioTrack.Builder()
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
                            .setBufferSizeInBytes(minBuf * 2)
                            .setTransferMode(AudioTrack.MODE_STREAM)
                            .build()
                        audioTrack = track
                        _isSpeaking.value = true
                        _status.value = VoiceEngineStatus.SPEAKING_GEMINI
                        track?.play()
                    }
                    streamedPcm = true
                    cacheBuffer.write(chunk.bytes)
                    track?.write(chunk.bytes, 0, chunk.bytes.size, AudioTrack.WRITE_BLOCKING)
                } else {
                    nonPcmBuffer.write(chunk.bytes)
                }
            }

            if (streamedPcm) {
                // Allow AudioTrack buffer tail to drain cleanly
                kotlinx.coroutines.delay(180L)
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
                if (audioTrack === track) audioTrack = null
                val allBytes = cacheBuffer.toByteArray()
                if (allBytes.isNotEmpty()) {
                    synchronized(audioCache) {
                        audioCache[segment.trim()] = SynthesizedAudio(allBytes, detectedMime)
                    }
                }
                return@withContext true
            }

            val nonPcmBytes = nonPcmBuffer.toByteArray()
            if (nonPcmBytes.isNotEmpty()) {
                synchronized(audioCache) {
                    audioCache[segment.trim()] = SynthesizedAudio(nonPcmBytes, detectedMime)
                }
                return@withContext playAudioBytes(nonPcmBytes, detectedMime)
            }
            false
        } catch (e: CancellationException) {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
            if (audioTrack === track) audioTrack = null
            throw e
        } catch (e: Exception) {
            Log.w("ProfessorVoice", "Streaming Gemini TTS failed: ${e.message}")
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
            if (audioTrack === track) audioTrack = null
            false
        }
    }

    private fun splitIntoSpeechSegments(raw: String, maxChars: Int = 260): List<String> {
        val cleaned = raw.replace("*", "").replace("#", "").replace("\n", ". ").trim()
        if (cleaned.length <= maxChars) return listOf(cleaned)
        val sentences = cleaned.split(Regex("(?<=[.!?])\\s+"))
        val segments = mutableListOf<String>()
        val current = StringBuilder()
        for (s in sentences) {
            if (s.isBlank()) continue
            if (current.length + s.length + 1 > maxChars && current.isNotEmpty()) {
                segments += current.toString().trim()
                current.clear()
            }
            if (current.isNotEmpty()) current.append(' ')
            current.append(s)
        }
        if (current.isNotEmpty()) segments += current.toString().trim()
        return segments.take(4) // Keep spoken feedback snappy
    }

    fun repeatLast(voiceEnabled: Boolean = true) {
        val last = _lastSpokenText.value
        if (last.isNotBlank()) speak(last, voiceEnabled)
    }

    private suspend fun playAudioBytes(bytes: ByteArray, mimeType: String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                _isSpeaking.value = true
                _status.value = VoiceEngineStatus.SPEAKING_GEMINI
                if (mimeType.contains("pcm", ignoreCase = true) || mimeType.contains("L16", ignoreCase = true)) {
                    val sampleRate = extractSampleRate(mimeType) ?: 24000
                    val minBuf = AudioTrack.getMinBufferSize(
                        sampleRate,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    )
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
                        .setBufferSizeInBytes(maxOf(minBuf, bytes.size))
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    audioTrack = track
                    track.write(bytes, 0, bytes.size)
                    track.play()
                    val durationMs = (bytes.size.toLong() * 1000L) / (sampleRate * 2L)
                    kotlinx.coroutines.delay(durationMs.coerceAtLeast(300L))
                    track.stop()
                    track.release()
                    audioTrack = null
                    _isSpeaking.value = false
                    _status.value = VoiceEngineStatus.READY
                    true
                } else {
                    val ext = when {
                        mimeType.contains("wav") -> ".wav"
                        mimeType.contains("ogg") -> ".ogg"
                        else -> ".mp3"
                    }
                    val tempFile = File(context.cacheDir, "prof_voice_${UUID.randomUUID()}$ext")
                    tempFile.writeBytes(bytes)
                    val player = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        setDataSource(tempFile.absolutePath)
                        prepare()
                        setOnCompletionListener {
                            _isSpeaking.value = false
                            _status.value = VoiceEngineStatus.READY
                            tempFile.delete()
                            release()
                            mediaPlayer = null
                        }
                        setOnErrorListener { mp, _, _ ->
                            _isSpeaking.value = false
                            _status.value = VoiceEngineStatus.READY
                            tempFile.delete()
                            mp.release()
                            mediaPlayer = null
                            true
                        }
                        start()
                    }
                    mediaPlayer = player
                    true
                }
            } catch (e: Exception) {
                Log.w("ProfessorVoice", "Could not play Gemini audio bytes, falling back to device TTS", e)
                _isSpeaking.value = false
                false
            }
        }

    private fun extractSampleRate(mimeType: String): Int? {
        val match = Regex("rate=(\\d+)").find(mimeType)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    private fun speakWithFallbackTts(text: String) {
        val tts = fallbackTts
        if (!ttsReady || tts == null) {
            _isSpeaking.value = false
            _status.value = VoiceEngineStatus.READY
            return
        }
        val utteranceId = UUID.randomUUID().toString()
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {
                _isSpeaking.value = true
                _status.value = VoiceEngineStatus.SPEAKING_FALLBACK
            }

            override fun onDone(id: String?) {
                _isSpeaking.value = false
                _status.value = VoiceEngineStatus.READY
            }

            @Deprecated("Deprecated in Android API")
            override fun onError(id: String?) {
                _isSpeaking.value = false
                _status.value = VoiceEngineStatus.READY
            }
        })
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stopSpeaking() {
        speakJob?.cancel()
        speakJob = null
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
        try {
            fallbackTts?.stop()
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
        if (!_isListening.value) {
            _status.value = VoiceEngineStatus.READY
        }
    }

    fun release() {
        stopListening()
        stopSpeaking()
        mainHandler.post {
            speechRecognizer?.destroy()
            speechRecognizer = null
        }
        fallbackTts?.shutdown()
        fallbackTts = null
    }
}
