package io.github.luis123ok.linguacast.session

import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.Participant
import io.github.luis123ok.linguacast.model.TranscriptState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    /** Language the host reads; participants each announce their own. */
    private val hostLanguage: StateFlow<Language> = MutableStateFlow(Language.ENGLISH),
    meetingTitle: String = "",
) : TranscriptBackend by processing {

    private val scope = CoroutineScope(parentScope.coroutineContext + SupervisorJob(parentScope.coroutineContext[Job]))

    private val _connectionInfo = MutableStateFlow<ConnectionInfo?>(null)
    override val connectionInfo: StateFlow<ConnectionInfo?> = _connectionInfo

    private val _participants = MutableStateFlow(listOf(Participant(hostName, hostLanguage.value, isHost = true)))
    override val participants: StateFlow<List<Participant>> = _participants.asStateFlow()

    private val _meetingName = MutableStateFlow(meetingTitle)
    override val meetingName: StateFlow<String> = _meetingName.asStateFlow()

    init {
        // Every sentence is translated into the language of each person in the room.
        processing.meetingLanguages = { _participants.value.mapNotNull { it.language }.toSet() }

        scope.launch {
            combine(host.participants, hostLanguage) { others, language ->
                listOf(Participant(hostName, language, isHost = true)) +
                    others.filterKeys { it != hostName }.map { (name, lang) -> Participant(name, lang) }
            }.collect { _participants.value = it }
        }

        host.start { snapshot(processing.state.value) }

        scope.launch {
            host.incoming.collect { message ->
                when (message) {
                    is SessionMessage.Partial -> processing.onPartial(message.speaker, message.text)
                    is SessionMessage.Utterance -> if (message.chat) {
                        processing.onChat(message.speaker, message.text)
                    } else {
                        processing.onUtterance(message.speaker, message.text, message.languageHint)
                    }
                    is SessionMessage.Clear -> processing.clear()
                    is SessionMessage.Hello, is SessionMessage.Bye, is SessionMessage.StateSync -> Unit
                }
            }
        }

        scope.launch {
            combine(processing.state, _participants) { state, _ -> state }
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

    private fun snapshot(state: TranscriptState) = SessionMessage.StateSync(
        hostName = hostName,
        connectedDevices = host.connectedClients.value,
        state = state,
        meetingName = _meetingName.value,
        participants = _participants.value,
    )
}
