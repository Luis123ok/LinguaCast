package io.github.luis123ok.linguacast.speech

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import io.github.luis123ok.linguacast.model.Language
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Android speech input with two modes:
 * - **A language is chosen** → Android's [SpeechRecognizer]: fast, shows words while you speak.
 * - **Auto** (`language == null`) → raw microphone audio cut by the shared [VoiceActivityDetector] and sent to
 *   Gemini, which hears the audio and detects the language by itself. Nobody has to pick a language.
 */
class AndroidSpeechInput(private val context: Context, private val scope: CoroutineScope, private val requestPermission: () -> Unit) :
    SpeechInput {
    override val engineName: String get() = if (autoMode) "Auto-detect (Gemini audio)" else "Android SpeechRecognizer"
    override val supportsAutoLanguage = true

    private val _isListening = MutableStateFlow(false)
    override val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _level = MutableStateFlow(0f)
    override val level: StateFlow<Float> = _level.asStateFlow()

    private val _events = MutableSharedFlow<SpeechEvent>(extraBufferCapacity = 64)
    override val events: Flow<SpeechEvent> = _events.asSharedFlow()

    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var language: Language = Language.SPANISH
    private var autoMode = true
    private var audioJob: Job? = null

    override fun start(language: Language?) {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermission()
            _events.tryEmit(SpeechEvent.Error("Microphone permission is needed. Allow it and tap the mic again."))
            return
        }
        autoMode = language == null
        _isListening.value = true
        if (autoMode) {
            startAudioCapture()
        } else {
            startRecognizer(language!!)
        }
    }

    override fun stop() {
        _isListening.value = false
        _level.value = 0f
        handler.removeCallbacksAndMessages(null)
        audioJob?.cancel()
        audioJob = null
        recognizer?.stopListening()
        recognizer?.cancel()
    }

    override fun release() {
        stop()
        recognizer?.destroy()
        recognizer = null
    }

    // ---------------- Auto mode: raw audio → Gemini ----------------

    @SuppressLint("MissingPermission") // checked in start()
    private fun startAudioCapture() {
        audioJob = scope.launch(Dispatchers.IO) {
            val rate = VoiceActivityDetector.SAMPLE_RATE
            val minBuffer = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val record = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                rate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBuffer, VoiceActivityDetector.FRAME_BYTES * 4),
            )
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release()
                _isListening.value = false
                _events.tryEmit(SpeechEvent.Error("Could not open the microphone."))
                return@launch
            }
            val detector = VoiceActivityDetector()
            val frame = ByteArray(VoiceActivityDetector.FRAME_BYTES)
            try {
                record.startRecording()
                while (isActive) {
                    val read = record.read(frame, 0, frame.size)
                    if (read <= 0) continue
                    val result = detector.process(frame, read)
                    _level.value = detector.level
                    _events.emitFor(result)
                }
            } finally {
                record.stop()
                record.release()
                _level.value = 0f
            }
        }
    }

    // ---------------- Chosen language: Android SpeechRecognizer ----------------

    private fun startRecognizer(language: Language) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _isListening.value = false
            _events.tryEmit(SpeechEvent.Error("Speech recognition is not available on this device (install the Google app)."))
            return
        }
        this.language = language
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply { setRecognitionListener(listener) }
        }
        listenOnce()
    }

    private fun listenOnce() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.speechLocale)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            // Shorter pause before a sentence is considered finished → translation starts sooner.
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 700L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 500L)
        }
        recognizer?.startListening(intent)
    }

    /** Small delay avoids ERROR_RECOGNIZER_BUSY when restarting right after a result. */
    private fun restartIfStillListening() {
        handler.postDelayed({ if (_isListening.value && !autoMode) listenOnce() }, RESTART_DELAY_MS)
    }

    private val listener = object : RecognitionListener {
        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (!text.isNullOrBlank()) _events.tryEmit(SpeechEvent.Partial(text))
        }

        override fun onResults(results: Bundle?) {
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (!text.isNullOrBlank()) _events.tryEmit(SpeechEvent.Final(text, language))
            restartIfStillListening()
        }

        override fun onError(error: Int) {
            when (error) {
                // Silence or nothing understood: just keep listening.
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                SpeechRecognizer.ERROR_CLIENT,
                -> restartIfStillListening()
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    _isListening.value = false
                    _events.tryEmit(SpeechEvent.Error("Microphone permission denied."))
                }
                else -> {
                    _isListening.value = false
                    _events.tryEmit(SpeechEvent.Error("Speech recognizer error ($error). Tap the mic to retry."))
                }
            }
        }

        override fun onRmsChanged(rmsdB: Float) {
            // Typical range is about -2 dB (silence) to 10 dB (loud speech).
            _level.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
        }

        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private companion object {
        const val RESTART_DELAY_MS = 150L
    }
}
