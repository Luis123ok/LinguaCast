package io.github.luis123ok.linguacast.speech

import io.github.luis123ok.linguacast.ai.TranslationEngine
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.LanguagePair
import io.github.luis123ok.linguacast.session.userMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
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

    /**
     * Listens for up to [LISTEN_TIMEOUT] and returns the language of the first real sentence.
     * Short noises (a cough, a click) come back as empty transcripts and are skipped.
     */
    suspend fun identify(pair: LanguagePair): Result {
        if (!isSupported) return Result.Failed("Automatic detection needs the Android or Desktop app. Pick the language by hand.")
        var heard = ""
        return try {
            val detected = withTimeoutOrNull(LISTEN_TIMEOUT) {
                coroutineScope {
                    val sentences = Channel<SpeechEvent>(Channel.UNLIMITED)
                    val collector = launch(start = CoroutineStart.UNDISPATCHED) {
                        speech.events.collect { if (it !is SpeechEvent.Partial) sentences.send(it) }
                    }
                    speech.start(null)
                    var language: Language? = null
                    while (language == null) {
                        val result = when (val event = sentences.receive()) {
                            is SpeechEvent.Error -> throw IllegalStateException(event.message)
                            is SpeechEvent.Final -> engine.translate(event.text, null, pair, emptyList())
                            is SpeechEvent.Audio -> engine.transcribeAndTranslate(event.wav, pair, emptyList())
                            is SpeechEvent.Partial -> continue
                        }
                        if (result.transcript.isNotBlank()) heard = result.transcript
                        language = result.language.takeIf { result.transcript.isNotBlank() }
                    }
                    collector.cancel()
                    language
                }
            }
            when {
                detected != null -> Result.Detected(detected)
                heard.isNotBlank() -> Result.Failed(
                    "Heard \"$heard\" but couldn't tell the language. It may not be one of the 10 supported.",
                )
                else -> Result.Failed("Didn't hear a clear sentence. Ask the other person to speak a bit closer and try again.")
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

    private companion object {
        val LISTEN_TIMEOUT = 20.seconds
    }
}
