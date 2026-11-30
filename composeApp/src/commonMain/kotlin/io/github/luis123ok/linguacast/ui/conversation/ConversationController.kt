package io.github.luis123ok.linguacast.ui.conversation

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

/** One of the two people sitting face to face. */
enum class Side { NEAR, FAR }

/**
 * Face-to-face mode: the screen is split in two halves, one per person.
 * Each person taps their own microphone; the other half shows the translation, facing the other person.
 */
class ConversationController(
    scope: CoroutineScope,
    val backend: TranscriptBackend,
    val speech: SpeechInput,
) {
    private val _languages = MutableStateFlow(mapOf(Side.NEAR to Language.SPANISH, Side.FAR to Language.ENGLISH))
    val languages: StateFlow<Map<Side, Language>> = _languages.asStateFlow()

    private val _activeSide = MutableStateFlow<Side?>(null)

    /** Which half is currently listening, if any. */
    val activeSide: StateFlow<Side?> = _activeSide.asStateFlow()

    private val _speechError = MutableStateFlow<String?>(null)
    val speechError: StateFlow<String?> = _speechError.asStateFlow()

    private val collector: Job = scope.launch {
        speech.events.collect(::handle)
    }

    fun toggleMic(side: Side) {
        val wasActive = _activeSide.value
        if (speech.isListening.value) {
            speech.stop()
            wasActive?.let { backend.onPartial(it.name, "") }
            _activeSide.value = null
            if (wasActive == side) return
        }
        _speechError.value = null
        _activeSide.value = side
        speech.start(languageOf(side))
    }

    /** Swaps which language each half speaks. */
    fun swapLanguages() {
        _languages.value = mapOf(Side.NEAR to languageOf(Side.FAR), Side.FAR to languageOf(Side.NEAR))
    }

    fun languageOf(side: Side): Language = _languages.value.getValue(side)

    fun clear() = backend.clear()

    fun dispose() {
        collector.cancel()
        speech.release()
        backend.close()
    }

    private fun handle(event: SpeechEvent) {
        val side = _activeSide.value ?: Side.NEAR
        when (event) {
            is SpeechEvent.Partial -> backend.onPartial(side.name, event.text)
            is SpeechEvent.Final -> backend.onUtterance(side.name, event.text, languageOf(side))
            is SpeechEvent.Audio -> backend.onAudio(side.name, event.wav)
            is SpeechEvent.Error -> _speechError.value = event.message
        }
    }
}
