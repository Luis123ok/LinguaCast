package io.github.luis123ok.linguacast.session

import io.github.luis123ok.linguacast.model.Language
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Hosts an online meeting from any platform (phone, browser or desktop). The host's device translates
 * everybody's speech once, with its own Gemini key, and broadcasts the shared captions to the room.
 */
class RelayLiveHost(parentScope: CoroutineScope, httpClient: HttpClient, code: String = RoomCode.generate()) : LiveHost {

    private val scope = CoroutineScope(parentScope.coroutineContext + SupervisorJob(parentScope.coroutineContext[Job]))
    private val channel = RelayChannel(scope, httpClient, code)
    private val lastSeen = mutableMapOf<String, TimeSource.Monotonic.ValueTimeMark>()
    private val languages = mutableMapOf<String, Language?>()
    private var welcomeMessage: () -> SessionMessage? = { null }

    override val roomCode: String = RoomCode.normalize(code)
    override val shareLink: String = RelayConfig.shareLink(roomCode)
    override val problem: StateFlow<String?> = channel.problem
    override val broadcastIntervalMs: Long = 400L

    private val _participants = MutableStateFlow<Map<String, Language?>>(emptyMap())
    override val participants: StateFlow<Map<String, Language?>> = _participants.asStateFlow()

    private val _connectedClients = MutableStateFlow(0)
    override val connectedClients: StateFlow<Int> = _connectedClients.asStateFlow()

    private val _incoming = MutableSharedFlow<SessionMessage>(extraBufferCapacity = 128)
    override val incoming: Flow<SessionMessage> = _incoming.asSharedFlow()

    override fun start(welcomeMessage: () -> SessionMessage) {
        this.welcomeMessage = welcomeMessage
        scope.launch {
            channel.incoming.collect { message ->
                when (message) {
                    is SessionMessage.StateSync -> Unit // only the host sends these
                    is SessionMessage.Hello -> {
                        val isNew = message.deviceName !in lastSeen
                        languages[message.deviceName] = message.language
                        markSeen(message.deviceName)
                        if (isNew) channel.send(welcomeMessage())
                    }
                    is SessionMessage.Bye -> {
                        lastSeen.remove(message.deviceName)
                        languages.remove(message.deviceName)
                        publish()
                    }
                    is SessionMessage.Partial -> {
                        markSeen(message.speaker)
                        _incoming.emit(message)
                    }
                    is SessionMessage.Utterance -> {
                        markSeen(message.speaker)
                        _incoming.emit(message)
                    }
                    is SessionMessage.Clear -> _incoming.emit(message)
                }
            }
        }
        // Participants say hello every few seconds; forget the ones that went quiet.
        scope.launch {
            while (true) {
                delay(5.seconds)
                lastSeen.entries.removeAll { it.value.elapsedNow() > PARTICIPANT_TIMEOUT }
                languages.keys.retainAll(lastSeen.keys)
                publish()
            }
        }
    }

    override fun broadcast(message: SessionMessage) {
        val trimmed = if (message is SessionMessage.StateSync) {
            // Keep each message small: the newest lines are what participants need.
            message.copy(state = message.state.copy(segments = message.state.segments.takeLast(MAX_SYNCED_SEGMENTS)))
        } else {
            message
        }
        channel.send(trimmed)
    }

    override fun stop() {
        channel.close()
        scope.cancel()
    }

    private fun markSeen(device: String) {
        lastSeen[device] = TimeSource.Monotonic.markNow()
        publish()
    }

    private fun publish() {
        _connectedClients.value = lastSeen.size
        _participants.value = lastSeen.keys.associateWith { languages[it] }
    }

    private companion object {
        const val MAX_SYNCED_SEGMENTS = 40
        val PARTICIPANT_TIMEOUT = 45.seconds
    }
}
