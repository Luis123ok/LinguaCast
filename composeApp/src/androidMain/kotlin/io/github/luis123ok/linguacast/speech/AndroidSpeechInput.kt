package io.github.luis123ok.linguacast.speech

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import io.github.luis123ok.linguacast.model.Language
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Continuous speech recognition with Android's built-in [SpeechRecognizer].
 * Android stops after each pause, so we restart automatically to keep listening until the user taps stop.
 * Must be used from the main thread.
 */
class AndroidSpeechInput(
    private val context: Context,
    private val requestPermission: () -> Unit,
) : SpeechInput {
    override val engineName = "Android SpeechRecognizer"
    override val supportsAutoLanguage = false

    private val _isListening = MutableStateFlow(false)
    override val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _events = MutableSharedFlow<SpeechEvent>(extraBufferCapacity = 64)
    override val events: Flow<SpeechEvent> = _events.asSharedFlow()

    private var recognizer: SpeechRecognizer? = null
    private var language: Language = Language.SPANISH

    override fun start(language: Language?) {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermission()
            _events.tryEmit(SpeechEvent.Error("Microphone permission is needed. Allow it and tap the mic again."))
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _events.tryEmit(SpeechEvent.Error("Speech recognition is not available on this device (install Google app)."))
            return
        }
        this.language = language ?: Language.SPANISH
        _isListening.value = true
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply { setRecognitionListener(listener) }
        }
        listenOnce()
    }

    override fun stop() {
        _isListening.value = false
        handler.removeCallbacksAndMessages(null)
        recognizer?.stopListening()
        recognizer?.cancel()
    }

    override fun release() {
        stop()
        recognizer?.destroy()
        recognizer = null
    }

    private fun listenOnce() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.speechLocale)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1_200L)
        }
        recognizer?.startListening(intent)
    }

    private val handler = Handler(Looper.getMainLooper())

    /** Small delay avoids ERROR_RECOGNIZER_BUSY when restarting right after a result. */
    private fun restartIfStillListening() {
        handler.postDelayed({ if (_isListening.value) listenOnce() }, RESTART_DELAY_MS)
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
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> restartIfStillListening()
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY, SpeechRecognizer.ERROR_CLIENT -> restartIfStillListening()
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

        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private companion object {
        const val RESTART_DELAY_MS = 150L
    }
}
