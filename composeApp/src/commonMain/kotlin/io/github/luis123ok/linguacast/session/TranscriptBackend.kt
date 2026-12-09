package io.github.luis123ok.linguacast.session

import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.Participant
import io.github.luis123ok.linguacast.model.TranscriptState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Where recognized speech goes. Screens don't know (or care) whether the AI runs on this device
 * ([ProcessingBackend]), on this device while sharing with others ([HostBackend]) or on another
 * device in the room ([RemoteBackend]).
 */
interface TranscriptBackend {
    val state: StateFlow<TranscriptState>

    /** Extra info shown in the UI (e.g. "Hosting on ws://192.168.1.5:8765/live · 2 devices"). */
    val connectionInfo: StateFlow<ConnectionInfo?>

    fun onPartial(speaker: String, text: String)
    fun onUtterance(speaker: String, text: String, languageHint: Language?)
    fun onAudio(speaker: String, wav: ByteArray)

    /** A typed chat message; it is translated like speech. */
    fun onChat(sender: String, text: String) = onUtterance(sender, text, null)

    /** Everyone in the meeting (empty outside meetings). */
    val participants: StateFlow<List<Participant>> get() = NoParticipants

    /** Title of the meeting, if any. */
    val meetingName: StateFlow<String> get() = NoMeetingName

    fun clear()
    fun close()
}

private val NoParticipants: StateFlow<List<Participant>> = MutableStateFlow(emptyList())
private val NoMeetingName: StateFlow<String> = MutableStateFlow("")

data class ConnectionInfo(
    val title: String,
    val detail: String,
    val connected: Boolean,
    /** Online meeting code, e.g. "K7Q-M2X". */
    val roomCode: String? = null,
    /** Link anyone can open to join the online meeting. */
    val shareLink: String? = null,
)
