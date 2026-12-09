package io.github.luis123ok.linguacast.session

import io.github.luis123ok.linguacast.model.Language
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The host side of a shared session: [RelayLiveHost] is an online meeting room anyone can join with a code or a link.
 */
interface LiveHost {
    /** Online meeting code, or null for a local-network host. */
    val roomCode: String? get() = null

    /** Link to join the online meeting, or null for a local-network host. */
    val shareLink: String? get() = null

    /** Human-readable connection problem, if any. */
    val problem: StateFlow<String?> get() = NoProblem

    /** How often the shared state is re-sent; online rooms use a slower pace to save messages. */
    val broadcastIntervalMs: Long get() = 120L

    val connectedClients: StateFlow<Int>

    /** Connected participants and the language each one reads. */
    val participants: StateFlow<Map<String, Language?>> get() = NoParticipants
    val incoming: Flow<SessionMessage>

    /** Starts listening. [welcomeMessage] is sent to every device right after it connects. */
    fun start(welcomeMessage: () -> SessionMessage)

    fun broadcast(message: SessionMessage)
    fun stop()
}

private val NoProblem: StateFlow<String?> = MutableStateFlow(null)
private val NoParticipants: StateFlow<Map<String, Language?>> = MutableStateFlow(emptyMap())
