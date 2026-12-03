package io.github.luis123ok.linguacast

import io.github.luis123ok.linguacast.speech.SilentSpeaker
import io.github.luis123ok.linguacast.speech.SpeechInput
import io.github.luis123ok.linguacast.speech.TextToSpeaker
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope

/** Name of the current platform, e.g. "Android", "Desktop", "Web". */
expect val platformName: String

/** Ktor client with the right engine for each platform (OkHttp, CIO or the browser's fetch). */
expect fun createHttpClient(): HttpClient

/**
 * The small set of things each platform must provide. Everything else — UI, AI, live sessions —
 * lives in `commonMain`.
 */
class PlatformServices(
    val speechInputFactory: (CoroutineScope) -> SpeechInput,
    /** Voice that reads translations aloud. */
    val textToSpeakerFactory: () -> TextToSpeaker = { SilentSpeaker },
    /** Pre-filled API key, e.g. from the GEMINI_API_KEY environment variable on Desktop. */
    val defaultApiKey: String? = null,
    /** Meeting to join right away, e.g. from a shared link (?room=K7QM2X) on the Web. */
    val initialRoomCode: String? = null,
)
