package io.github.luis123ok.linguacast

import io.github.luis123ok.linguacast.speech.SilentSpeaker
import io.github.luis123ok.linguacast.speech.SpeechInput
import io.github.luis123ok.linguacast.speech.TextToSpeaker
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope

/** Name of the current platform, e.g. "Android", "Desktop", "Web". */
expect val platformName: String

/** Milliseconds since 1970-01-01 UTC. */
expect fun currentTimeMillis(): Long

/** Offset of the device's time zone from UTC at [epochMillis], in minutes (e.g. -300 for Lima). */
expect fun utcOffsetMinutes(epochMillis: Long): Int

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
    /** Whether the app may already use the microphone. */
    val hasMicrophonePermission: () -> Boolean = { true },
    /** Asks the user for the microphone (Android); calls back with the answer. */
    val requestMicrophonePermission: (onResult: (Boolean) -> Unit) -> Unit = { it(true) },
)
