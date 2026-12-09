package io.github.luis123ok.linguacast.ui.conversation

import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.LanguagePair
import io.github.luis123ok.linguacast.session.TranscriptBackend
import io.github.luis123ok.linguacast.speech.SilentSpeaker
import io.github.luis123ok.linguacast.speech.SpeechEvent
import io.github.luis123ok.linguacast.speech.SpeechInput
import io.github.luis123ok.linguacast.speech.TextToSpeaker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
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
    private val voice: TextToSpeaker = SilentSpeaker,
    readAloudInitially: Boolean = false,
    private val onReadAloudChanged: (Boolean) -> Unit = {},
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

    private val _readAloud = MutableStateFlow(readAloudInitially)

    /** When on, each translation is spoken in the listener's language. */
    val readAloud: StateFlow<Boolean> = _readAloud.asStateFlow()

    private val spoken = mutableSetOf<String>()
    private val readQueue = Channel<Pair<String, Language>>(Channel.UNLIMITED)

    private val collector: Job = scope.launch {
        speech.events.collect(::handle)
    }

    private val reader: Job = scope.launch {
        launch {
            backend.state.collect { state ->
                state.segments.forEach { segment ->
                    val translation = segment.translation ?: return@forEach
                    if (!spoken.add(segment.id) || !_readAloud.value) return@forEach
                    // Spoken in the language of the person who is listening (the other side).
                    val listener = if (segment.speaker == Side.NEAR.name) Side.FAR else Side.NEAR
                    readQueue.trySend(translation to languageOf(listener))
                }
            }
        }
        for ((text, language) in readQueue) readAloud(text, language)
    }

    fun toggleReadAloud() {
        val enabled = !_readAloud.value
        _readAloud.value = enabled
        onReadAloudChanged(enabled)
        if (!enabled) voice.stop()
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
        reader.cancel()
        voice.release()
        speech.release()
        backend.close()
    }

    /** Pauses the microphone while speaking, so the app does not translate its own voice. */
    private suspend fun readAloud(text: String, language: Language) {
        val side = _activeSide.value
        val listening = speech.isListening.value
        if (listening) speech.stop()
        try {
            voice.speak(text, language)
        } finally {
            if (listening && side != null && _activeSide.value == side) speech.start(languageOf(side))
        }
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
