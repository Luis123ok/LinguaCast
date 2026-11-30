package io.github.luis123ok.linguacast.session

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * A WebSocket server other devices on the same Wi-Fi can join.
 * Only Desktop implements it (a phone or a browser tab can't easily act as a server);
 * everything else about a live session is shared code.
 */
interface LiveHost {
    /** Addresses other devices can type to join, e.g. "192.168.1.5:8765". */
    val addresses: List<String>
    val connectedClients: StateFlow<Int>
    val incoming: Flow<SessionMessage>

    /** Starts listening. [welcomeMessage] is sent to every device right after it connects. */
    fun start(welcomeMessage: () -> SessionMessage)

    fun broadcast(message: SessionMessage)
    fun stop()
}
