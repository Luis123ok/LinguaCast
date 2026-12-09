package io.github.luis123ok.linguacast.speech

import io.github.luis123ok.linguacast.ai.TranslationEngine
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.LanguagePair
import io.github.luis123ok.linguacast.session.userMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/**
 * "Identify language": listens to one sentence from the other person and asks the AI which language it is.
 * Works where the speech engine can listen without knowing the language first (Android and Desktop).
 */
class LanguageIdentifier(private val speech: SpeechInput, private val engine: TranslationEngine) {

    sealed interface Result {
        data class Detected(val language: Language) : Result

        data class Failed(val message: String) : Result
    }

    val isSupported: Boolean get() = speech.supportsAutoLanguage
    val level: StateFlow<Float> get() = speech.level

    /** Listens until the first sentence ends (or [LISTEN_TIMEOUT]) and returns its language. */
    suspend fun identify(pair: LanguagePair): Result {
        if (!isSupported) return Result.Failed("Automatic detection needs the Android or Desktop app. Pick the language by hand.")
        return try {
            val event = coroutineScope {
                val firstSentence = async(start = CoroutineStart.UNDISPATCHED) {
                    speech.events.first { it is SpeechEvent.Final || it is SpeechEvent.Audio || it is SpeechEvent.Error }
                }
                speech.start(null)
                withTimeoutOrNull(LISTEN_TIMEOUT) { firstSentence.await() }.also { firstSentence.cancel() }
            }
            when (event) {
                null -> Result.Failed("Didn't hear anything. Ask the other person to speak a bit closer.")
                is SpeechEvent.Error -> Result.Failed(event.message)
                is SpeechEvent.Final -> engine.translate(event.text, null, pair, emptyList()).language.toResult()
                is SpeechEvent.Audio -> engine.transcribeAndTranslate(event.wav, pair, emptyList()).language.toResult()
                is SpeechEvent.Partial -> Result.Failed("Try again")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Failed(e.userMessage())
        } finally {
            speech.stop()
        }
    }

    fun release() = speech.release()

    private fun Language?.toResult(): Result =
        this?.let { Result.Detected(it) } ?: Result.Failed("Couldn't recognize the language. It may not be one of the 10 supported.")

    private companion object {
        val LISTEN_TIMEOUT = 15.seconds
    }
}
