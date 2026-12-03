package io.github.luis123ok.linguacast.session

import io.github.luis123ok.linguacast.model.TranscriptState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch

/**
 * Processes speech locally (like [ProcessingBackend]) and mirrors the conversation to every device
 * connected to the [LiveHost]. Connected phones/browsers can also speak: their text arrives here,
 * gets translated once, and the result is broadcast to everyone.
 */
@OptIn(FlowPreview::class)
class HostBackend(
    parentScope: CoroutineScope,
    private val processing: ProcessingBackend,
    private val host: LiveHost,
    private val hostName: String,
) : TranscriptBackend by processing {

    private val scope = CoroutineScope(parentScope.coroutineContext + SupervisorJob(parentScope.coroutineContext[Job]))

    private val _connectionInfo = MutableStateFlow<ConnectionInfo?>(null)
    override val connectionInfo: StateFlow<ConnectionInfo?> = _connectionInfo

    init {
        host.start { snapshot(processing.state.value) }

        scope.launch {
            host.incoming.collect { message ->
                when (message) {
                    is SessionMessage.Partial -> processing.onPartial(message.speaker, message.text)
                    is SessionMessage.Utterance -> processing.onUtterance(message.speaker, message.text, message.languageHint)
                    is SessionMessage.Clear -> processing.clear()
                    is SessionMessage.Hello, is SessionMessage.StateSync -> Unit
                }
            }
        }

        scope.launch {
            combine(processing.state, host.connectedClients) { state, _ -> state }
                .sample(host.broadcastIntervalMs)
                .collect { host.broadcast(snapshot(it)) }
        }

        scope.launch {
            combine(host.connectedClients, host.problem) { count, problem -> count to problem }.collect { (count, problem) ->
                val devices = if (count == 1) "1 device connected" else "$count devices connected"
                _connectionInfo.value = ConnectionInfo(
                    title = if (host.roomCode != null) "You are hosting this meeting" else "Hosting live captions",
                    detail = problem ?: devices,
                    connected = problem == null,
                    addresses = host.addresses,
                    roomCode = host.roomCode?.let(RoomCode::format),
                    shareLink = host.shareLink,
                )
            }
        }
    }

    override fun close() {
        host.stop()
        scope.cancel()
        processing.close()
    }

    private fun snapshot(state: TranscriptState) =
        SessionMessage.StateSync(hostName = hostName, connectedDevices = host.connectedClients.value, state = state)
}
