package io.github.luis123ok.linguacast.ui.meeting

import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.Segment
import io.github.luis123ok.linguacast.session.RelayConfig
import io.github.luis123ok.linguacast.session.RoomCode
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

/**
 * Everything a meeting room screen does, as plain Kotlin shared by every platform:
 * microphone, captions in my language, chat, read-aloud and language changes.
 */
class MeetingController(
    scope: CoroutineScope,
    val backend: TranscriptBackend,
    val speech: SpeechInput,
    val myName: String,
    /** Shared with the backend, which tells the host which language to translate into for me. */
    private val language: MutableStateFlow<Language>,
    val isHost: Boolean,
    code: String,
    private val voice: TextToSpeaker = SilentSpeaker,
    readAloudInitially: Boolean = false,
    startWithMic: Boolean = false,
    private val onLanguageChanged: (Language) -> Unit = {},
    private val onReadAloudChanged: (Boolean) -> Unit = {},
) {
    val roomCode: String = RoomCode.format(code)
    val shareLink: String = RelayConfig.shareLink(code)

    /** Language I speak and read in this meeting. */
    val myLanguage: StateFlow<Language> = language.asStateFlow()

    private val _micOn = MutableStateFlow(false)

    /** What the user chose; the microphone may still pause briefly while a translation is read aloud. */
    val micOn: StateFlow<Boolean> = _micOn.asStateFlow()

    private val _captionsOn = MutableStateFlow(true)
    val captionsOn: StateFlow<Boolean> = _captionsOn.asStateFlow()

    private val _readAloud = MutableStateFlow(readAloudInitially)
    val readAloud: StateFlow<Boolean> = _readAloud.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _speechError = MutableStateFlow<String?>(null)
    val speechError: StateFlow<String?> = _speechError.asStateFlow()

    private val _unreadChat = MutableStateFlow(0)

    /** Chat messages from others that arrived while the chat panel was closed. */
    val unreadChat: StateFlow<Int> = _unreadChat.asStateFlow()

    private var chatOpen = false
    private val seen = mutableSetOf<String>()
    private val readQueue = Channel<Pair<String, Language>>(Channel.UNLIMITED)

    private val collector: Job = scope.launch { speech.events.collect(::handle) }

    private val reader: Job = scope.launch {
        var firstState = true
        launch {
            backend.state.collect { state ->
                // Lines that existed before I joined are neither read aloud nor counted as unread.
                onSegments(state.segments, isNew = !firstState)
                firstState = false
            }
        }
        for ((text, lang) in readQueue) readAloud(text, lang)
    }

    init {
        if (startWithMic) toggleMic()
    }

    fun toggleMic() {
        if (_micOn.value) {
            _micOn.value = false
            voice.stop()
            speech.stop()
            backend.onPartial(myName, "")
        } else {
            _micOn.value = true
            _speechError.value = null
            speech.start(language.value)
        }
    }

    fun toggleCaptions() {
        _captionsOn.value = !_captionsOn.value
    }

    fun toggleReadAloud() {
        val enabled = !_readAloud.value
        _readAloud.value = enabled
        onReadAloudChanged(enabled)
        if (!enabled) voice.stop()
    }

    fun setLanguage(newLanguage: Language) {
        if (newLanguage == language.value) return
        language.value = newLanguage
        onLanguageChanged(newLanguage)
        if (_micOn.value) {
            speech.stop()
            speech.start(newLanguage)
        }
    }

    fun sendChat(text: String) {
        if (text.isNotBlank()) backend.onChat(myName, text)
    }

    fun setChatOpen(open: Boolean) {
        chatOpen = open
        if (open) _unreadChat.value = 0
    }

    fun clear() = backend.clear()

    fun dispose() {
        collector.cancel()
        reader.cancel()
        voice.release()
        speech.release()
        backend.close()
    }

    private fun onSegments(segments: List<Segment>, isNew: Boolean) {
        segments.forEach { segment ->
            if (segment.isPending || !seen.add(segment.id)) return@forEach
            val fromSomeoneElse = segment.speaker != myName
            if (!isNew || !fromSomeoneElse) return@forEach
            if (segment.isChat) {
                if (!chatOpen) _unreadChat.value += 1
            } else if (_readAloud.value) {
                segment.textFor(language.value)?.let { readQueue.trySend(it to language.value) }
            }
        }
    }

    /** Pauses the microphone so the app does not hear (and re-translate) its own voice. */
    private suspend fun readAloud(text: String, lang: Language) {
        val listening = speech.isListening.value
        if (listening) speech.stop()
        _isSpeaking.value = true
        try {
            voice.speak(text, lang)
        } finally {
            _isSpeaking.value = false
            if (listening && _micOn.value) speech.start(language.value)
        }
    }

    private fun handle(event: SpeechEvent) {
        when (event) {
            is SpeechEvent.Partial -> backend.onPartial(myName, event.text)
            is SpeechEvent.Final -> backend.onUtterance(myName, event.text, event.language ?: language.value)
            is SpeechEvent.Audio -> backend.onAudio(myName, event.wav)
            is SpeechEvent.Error -> _speechError.value = event.message
        }
    }
}
