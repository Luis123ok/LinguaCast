package io.github.luis123ok.linguacast.session

import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.Participant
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
    data class Hello(val deviceName: String, val language: Language? = null) : SessionMessage

    /** Client → host: this participant left the meeting. */
    @Serializable
    @SerialName("bye")
    data class Bye(val deviceName: String) : SessionMessage

    /** Client → host: words being spoken right now. */
    @Serializable
    @SerialName("partial")
    data class Partial(val speaker: String, val text: String) : SessionMessage

    /** Client → host: a finished utterance (or a typed chat message when [chat] is true) to translate. */
    @Serializable
    @SerialName("utterance")
    data class Utterance(val speaker: String, val text: String, val languageHint: Language? = null, val chat: Boolean = false) :
        SessionMessage

    /** Host → clients: the full, authoritative conversation state. */
    @Serializable
    @SerialName("state")
    data class StateSync(
        val hostName: String,
        val connectedDevices: Int,
        val state: TranscriptState,
        val meetingName: String = "",
        val participants: List<Participant> = emptyList(),
    ) : SessionMessage

    /** Client → host: ask the host to clear the conversation. */
    @Serializable
    @SerialName("clear")
    data object Clear : SessionMessage
}

object SessionCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        classDiscriminator = "type"
    }

    fun encode(message: SessionMessage): String = json.encodeToString(SessionMessage.serializer(), message)

    fun decode(text: String): SessionMessage? = runCatching {
        json.decodeFromString(SessionMessage.serializer(), text)
    }.getOrNull()
}
