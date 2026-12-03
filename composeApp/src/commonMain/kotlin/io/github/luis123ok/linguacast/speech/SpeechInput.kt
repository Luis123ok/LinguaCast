package io.github.luis123ok.linguacast.speech

import io.github.luis123ok.linguacast.model.Language
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Something the speech source reports while listening. */
sealed interface SpeechEvent {
    /** Words recognized so far in the current utterance (still changing). */
    data class Partial(val text: String) : SpeechEvent

    /** A finished utterance as text. [speaker] overrides the device name (used by the demo). */
    data class Final(val text: String, val language: Language?, val speaker: String? = null) : SpeechEvent

    /** A finished utterance as raw audio (WAV) — the AI engine will transcribe it. */
    class Audio(val wav: ByteArray) : SpeechEvent

    data class Error(val message: String) : SpeechEvent
}

/**
 * The only piece that really differs per platform:
 * - Android → `android.speech.SpeechRecognizer`, or raw audio + [VoiceActivityDetector] in "Auto" mode
 * - Desktop → microphone via `javax.sound` + [VoiceActivityDetector], transcribed by Gemini
 * - Web → the browser's Web Speech API
 */
interface SpeechInput {
    /** Human-readable name of the engine, shown in the UI. */
    val engineName: String

    /** True when the engine can figure out the spoken language by itself. */
    val supportsAutoLanguage: Boolean

    val isListening: StateFlow<Boolean>
    val events: Flow<SpeechEvent>

    /** Microphone loudness from 0 to 1 while listening (0 when the engine can't report it). */
    val level: StateFlow<Float> get() = SilentLevel

    /** Starts listening. [language] = null means "auto-detect" when [supportsAutoLanguage]. */
    fun start(language: Language?)

    fun stop()

    /** Releases native resources. */
    fun release() = stop()
}

private val SilentLevel: StateFlow<Float> = MutableStateFlow(0f)
