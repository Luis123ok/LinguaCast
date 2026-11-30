package io.github.luis123ok.linguacast.ui.live

import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.session.TranscriptBackend
import io.github.luis123ok.linguacast.speech.SpeechEvent
import io.github.luis123ok.linguacast.speech.SpeechInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class LiveMode(val title: String) {
    SOLO("Live Translator"),
    DEMO("Demo"),
    HOST("Hosting Live Captions"),
    JOIN("Live Captions"),
}

/**
 * Connects a [SpeechInput] (platform specific) to a [TranscriptBackend] (local, host or remote).
 * Plain Kotlin + coroutines, so it is shared by all platforms and easy to unit test.
 */
class LiveController(
    scope: CoroutineScope,
    val mode: LiveMode,
    val backend: TranscriptBackend,
    val speech: SpeechInput,
    private val speakerName: () -> String,
) {
    private val _spokenLanguage = MutableStateFlow(if (speech.supportsAutoLanguage) null else Language.SPANISH)

    /** Language the user says they speak; `null` = auto-detect. */
    val spokenLanguage: StateFlow<Language?> = _spokenLanguage.asStateFlow()

    private val _speechError = MutableStateFlow<String?>(null)
    val speechError: StateFlow<String?> = _speechError.asStateFlow()

    private val collector: Job = scope.launch {
        speech.events.collect(::handle)
    }

    fun toggleMic() {
        if (speech.isListening.value) {
            speech.stop()
            backend.onPartial(speakerName(), "")
        } else {
            _speechError.value = null
            speech.start(_spokenLanguage.value)
        }
    }

    fun selectLanguage(language: Language?) {
        if (language == null && !speech.supportsAutoLanguage) return
        _spokenLanguage.value = language
        if (speech.isListening.value) {
            speech.stop()
            speech.start(language)
        }
    }

    fun clear() = backend.clear()

    fun dispose() {
        collector.cancel()
        speech.release()
        backend.close()
    }

    private fun handle(event: SpeechEvent) {
        when (event) {
            is SpeechEvent.Partial -> backend.onPartial(speakerName(), event.text)
            is SpeechEvent.Final -> backend.onUtterance(
                speaker = event.speaker ?: speakerName(),
                text = event.text,
                languageHint = event.language ?: _spokenLanguage.value,
            )
            is SpeechEvent.Audio -> backend.onAudio(speakerName(), event.wav)
            is SpeechEvent.Error -> _speechError.value = event.message
        }
    }
}
