package io.github.luis123ok.linguacast.session

import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.TranscriptState
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Messages exchanged over the WebSocket of a Live Captions session.
 * The same sealed hierarchy is compiled for every platform, so client and host can never disagree.
 */
@Serializable
sealed interface SessionMessage {

    /** Client → host: first message after connecting. */
    @Serializable
    @SerialName("hello")
    data class Hello(val deviceName: String) : SessionMessage

    /** Client → host: words being spoken right now. */
    @Serializable
    @SerialName("partial")
    data class Partial(val speaker: String, val text: String) : SessionMessage

    /** Client → host: a finished utterance to translate. */
    @Serializable
    @SerialName("utterance")
    data class Utterance(val speaker: String, val text: String, val languageHint: Language? = null) : SessionMessage

    /** Host → clients: the full, authoritative conversation state. */
    @Serializable
    @SerialName("state")
    data class StateSync(val hostName: String, val connectedDevices: Int, val state: TranscriptState) : SessionMessage

    /** Client → host: ask the host to clear the conversation. */
    @Serializable
    @SerialName("clear")
    data object Clear : SessionMessage
}

object SessionCodec {
    const val DEFAULT_PORT = 8765
    const val PATH = "/live"

    private val json = Json {
        ignoreUnknownKeys = true
        classDiscriminator = "type"
    }

    fun encode(message: SessionMessage): String = json.encodeToString(SessionMessage.serializer(), message)

    fun decode(text: String): SessionMessage? = runCatching {
        json.decodeFromString(SessionMessage.serializer(), text)
    }.getOrNull()

    /** Accepts "192.168.1.5", "192.168.1.5:8765" or a full "ws://…" URL. */
    fun toWebSocketUrl(address: String): String {
        val trimmed = address.trim().removeSuffix("/")
        if (trimmed.startsWith("ws://") || trimmed.startsWith("wss://")) {
            return if (trimmed.endsWith(PATH)) trimmed else trimmed + PATH
        }
        val withPort = if (':' in trimmed) trimmed else "$trimmed:$DEFAULT_PORT"
        return "ws://$withPort$PATH"
    }
}
