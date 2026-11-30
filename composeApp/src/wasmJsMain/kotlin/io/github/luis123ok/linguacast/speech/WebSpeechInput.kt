package io.github.luis123ok.linguacast.speech

import io.github.luis123ok.linguacast.model.Language
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Speech recognition with the browser's Web Speech API (Chrome and Edge),
 * called from Kotlin/Wasm through JavaScript interop.
 */
class WebSpeechInput : SpeechInput {
    override val engineName = "Browser Web Speech API"
    override val supportsAutoLanguage = false

    private val _isListening = MutableStateFlow(false)
    override val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _events = MutableSharedFlow<SpeechEvent>(extraBufferCapacity = 64)
    override val events: Flow<SpeechEvent> = _events.asSharedFlow()

    private var recognizer: JsAny? = null
    private var language: Language = Language.SPANISH

    override fun start(language: Language?) {
        this.language = language ?: Language.SPANISH
        val created = createRecognizer(
            lang = this.language.speechLocale,
            onPartial = { text -> _events.tryEmit(SpeechEvent.Partial(text)) },
            onFinal = { text -> if (text.isNotBlank()) _events.tryEmit(SpeechEvent.Final(text.trim(), this.language)) },
            onError = ::handleError,
            onEnd = ::handleEnd,
        )
        if (created == null) {
            _events.tryEmit(SpeechEvent.Error("This browser has no speech recognition. Please use Chrome or Edge."))
            return
        }
        recognizer = created
        _isListening.value = true
        startRecognizer(created)
    }

    override fun stop() {
        _isListening.value = false
        recognizer?.let { stopRecognizer(it) }
        recognizer = null
    }

    private fun handleError(error: String) {
        when (error) {
            "no-speech", "aborted" -> Unit // onEnd will restart if needed
            "not-allowed", "service-not-allowed" -> {
                _isListening.value = false
                _events.tryEmit(SpeechEvent.Error("Microphone permission denied by the browser."))
            }
            else -> _events.tryEmit(SpeechEvent.Error("Speech recognition error: $error"))
        }
    }

    /** Browsers end recognition after a while of silence; restart to keep listening continuously. */
    private fun handleEnd() {
        val current = recognizer
        if (_isListening.value && current != null) startRecognizer(current)
    }
}

private fun createRecognizer(
    lang: String,
    onPartial: (String) -> Unit,
    onFinal: (String) -> Unit,
    onError: (String) -> Unit,
    onEnd: () -> Unit,
): JsAny? = js(
    """{
    const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SR) return null;
    const r = new SR();
    r.lang = lang;
    r.continuous = true;
    r.interimResults = true;
    r.onresult = (event) => {
        let interim = '';
        for (let i = event.resultIndex; i < event.results.length; i++) {
            const result = event.results[i];
            if (result.isFinal) { onFinal(result[0].transcript); } else { interim += result[0].transcript; }
        }
        onPartial(interim);
    };
    r.onerror = (e) => onError(String(e.error || 'unknown'));
    r.onend = () => onEnd();
    return r;
}""",
)

private fun startRecognizer(recognizer: JsAny): Unit = js("{ try { recognizer.start(); } catch (e) {} }")

private fun stopRecognizer(recognizer: JsAny): Unit = js("{ try { recognizer.stop(); } catch (e) {} }")
