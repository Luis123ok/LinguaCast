package io.github.luis123ok.linguacast.ui.conversation

import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.LanguagePair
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
    val speech: SpeechInput,
    initialPair: LanguagePair = LanguagePair.DEFAULT,
    createBackend: (languagePair: () -> LanguagePair) -> TranscriptBackend,
) {
    private val _languages = MutableStateFlow(mapOf(Side.NEAR to initialPair.first, Side.FAR to initialPair.second))
    val languages: StateFlow<Map<Side, Language>> = _languages.asStateFlow()

    /** Translations always go between the two people's languages. */
    val backend: TranscriptBackend = createBackend { LanguagePair(languageOf(Side.NEAR), languageOf(Side.FAR)) }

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

    /** Changes one person's language. */
    fun setLanguage(side: Side, language: Language) {
        val otherSide = if (side == Side.NEAR) Side.FAR else Side.NEAR
        // Choosing the other person's language swaps both, so the two halves never share one.
        _languages.value = if (language == languageOf(otherSide)) {
            mapOf(side to language, otherSide to languageOf(side))
        } else {
            _languages.value + (side to language)
        }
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
