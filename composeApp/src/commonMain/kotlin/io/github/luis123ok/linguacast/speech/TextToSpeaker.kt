package io.github.luis123ok.linguacast.speech

import io.github.luis123ok.linguacast.model.Language

/**
 * Reads translations aloud. Implementations:
 * - Android → `android.speech.tts.TextToSpeech`
 * - Desktop → the operating system's voice (Windows SAPI, macOS `say`, Linux `espeak-ng`)
 * - Web → the browser's `speechSynthesis`
 */
interface TextToSpeaker {
    /** Speaks [text] in [language] and returns when it has finished (or failed). */
    suspend fun speak(text: String, language: Language)

    fun stop()

    fun release() = stop()
}

/** Used where no voice is available. */
object SilentSpeaker : TextToSpeaker {
    override suspend fun speak(text: String, language: Language) = Unit

    override fun stop() = Unit
}
