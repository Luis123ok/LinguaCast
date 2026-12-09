package io.github.luis123ok.linguacast.ui.live

import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.LanguagePair
import io.github.luis123ok.linguacast.model.Segment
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

enum class LiveMode(val title: String) {
    SOLO("Real-time translation"),
    DEMO("Demo"),
    MEETING_HOST("Meeting"),
    MEETING_JOIN("Meeting"),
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
    initialPair: LanguagePair = LanguagePair.DEFAULT,
    private val onPairChanged: (LanguagePair) -> Unit = {},
    private val voice: TextToSpeaker = SilentSpeaker,
    readAloudInitially: Boolean = false,
    private val onReadAloudChanged: (Boolean) -> Unit = {},
) {
    private val _languagePair = MutableStateFlow(initialPair)

    /** The two languages being interpreted (Solo and Host modes). */
    val languagePair: StateFlow<LanguagePair> = _languagePair.asStateFlow()

    /** Joined devices follow the host's languages, and the demo has a fixed script. */
    val canChoosePair: Boolean get() = mode == LiveMode.SOLO || mode == LiveMode.MEETING_HOST

    private val _spokenLanguage = MutableStateFlow(if (speech.supportsAutoLanguage) null else initialPair.first)

    /** Language the user says they speak; `null` = auto-detect. */
    val spokenLanguage: StateFlow<Language?> = _spokenLanguage.asStateFlow()

    private val _speechError = MutableStateFlow<String?>(null)
    val speechError: StateFlow<String?> = _speechError.asStateFlow()

    private val _readAloud = MutableStateFlow(readAloudInitially)

    /** When on, every new translation is read aloud. */
    val readAloud: StateFlow<Boolean> = _readAloud.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)

    /** True while a translation is being read aloud (the microphone is paused meanwhile). */
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    /** What the user asked for: keep listening after a translation has been read aloud. */
    private var wantsToListen = false
    private val alreadyRead = mutableSetOf<String>()
    private val readQueue = Channel<Pair<String, Language>>(Channel.UNLIMITED)

    private val collector: Job = scope.launch {
        speech.events.collect(::handle)
    }

    private val reader: Job = scope.launch {
        var firstState = true
        launch {
            backend.state.collect { state ->
                // Sentences that already existed when the screen opened (e.g. joining a meeting) are not read.
                queueNewTranslations(state.segments, speakThem = !firstState)
                firstState = false
            }
        }
        for ((text, language) in readQueue) readAloud(text, language)
    }

    fun toggleMic() {
        if (speech.isListening.value || _isSpeaking.value) {
            wantsToListen = false
            voice.stop()
            speech.stop()
            backend.onPartial(speakerName(), "")
        } else {
            wantsToListen = true
            _speechError.value = null
            speech.start(_spokenLanguage.value)
        }
    }

    fun toggleReadAloud() {
        val enabled = !_readAloud.value
        _readAloud.value = enabled
        onReadAloudChanged(enabled)
        if (!enabled) voice.stop()
    }

    /** Reads one translation on demand (the ▶ button on a caption). */
    fun speak(text: String, language: Language) {
        readQueue.trySend(text to language)
    }

    fun selectPair(pair: LanguagePair) {
        _languagePair.value = pair
        onPairChanged(pair)
        val spoken = _spokenLanguage.value
        if (spoken != null && !pair.contains(spoken)) selectLanguage(if (speech.supportsAutoLanguage) null else pair.first)
    }

    /** Languages offered in the "I speak" selector. */
    fun speakableLanguages(): List<Language> = if (canChoosePair) {
        listOf(_languagePair.value.first, _languagePair.value.second)
    } else {
        Language.entries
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
        reader.cancel()
        voice.release()
        speech.release()
        backend.close()
    }

    private fun queueNewTranslations(segments: List<Segment>, speakThem: Boolean) {
        segments.forEach { segment ->
            val translation = segment.translation ?: return@forEach
            if (!alreadyRead.add(segment.id)) return@forEach
            // Only new sentences are read, and only while "read aloud" is on.
            if (speakThem && _readAloud.value) readQueue.trySend(translation to (segment.target ?: _languagePair.value.second))
        }
    }

    /** Pauses the microphone so the app does not hear (and re-translate) its own voice. */
    private suspend fun readAloud(text: String, language: Language) {
        val resume = speech.isListening.value
        if (resume) speech.stop()
        _isSpeaking.value = true
        try {
            voice.speak(text, language)
        } finally {
            _isSpeaking.value = false
            if (resume && wantsToListen) speech.start(_spokenLanguage.value)
        }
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
