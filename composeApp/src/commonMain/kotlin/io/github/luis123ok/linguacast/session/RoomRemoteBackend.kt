package io.github.luis123ok.linguacast.session

import io.github.luis123ok.linguacast.ai.TranslationEngine
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.LanguagePair
import io.github.luis123ok.linguacast.model.Participant
import io.github.luis123ok.linguacast.model.TranscriptState
import io.ktor.client.HttpClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Joins an online meeting with a code or a link. Speech recognized on this device is sent to the
 * meeting host, which translates it once; the shared captions come back through the same room.
 * No Gemini key is needed on participant devices.
 */
class RoomRemoteBackend(
    parentScope: CoroutineScope,
    httpClient: HttpClient,
    code: String,
    private val deviceName: String,
    /** Optional: lets devices that record raw audio (Desktop) transcribe locally and send text. */
    private val transcriber: TranslationEngine? = null,
    /** Language this participant reads; the host translates the meeting into it. */
    private val language: StateFlow<Language?> = MutableStateFlow(null),
) : TranscriptBackend {

    private val scope = CoroutineScope(parentScope.coroutineContext + SupervisorJob(parentScope.coroutineContext[Job]))
    private val roomCode = RoomCode.normalize(code)
    private val channel = RelayChannel(scope, httpClient, roomCode)

    private val _state = MutableStateFlow(TranscriptState())
    override val state: StateFlow<TranscriptState> = _state.asStateFlow()

    private val _participants = MutableStateFlow<List<Participant>>(emptyList())
    override val participants: StateFlow<List<Participant>> = _participants.asStateFlow()

    private val _meetingName = MutableStateFlow("")
    override val meetingName: StateFlow<String> = _meetingName.asStateFlow()

    private val hostName = MutableStateFlow<String?>(null)
    private val devices = MutableStateFlow(0)

    private val _connectionInfo = MutableStateFlow<ConnectionInfo?>(null)
    override val connectionInfo: StateFlow<ConnectionInfo?> = _connectionInfo.asStateFlow()

    /** Latest words being spoken; sent at a gentle pace instead of on every recognizer update. */
    private val pendingPartial = MutableStateFlow<Pair<String, String>?>(null)

    init {
        scope.launch {
            channel.incoming.collect { message ->
                if (message is SessionMessage.StateSync) {
                    _state.value = message.state
                    hostName.value = message.hostName
                    devices.value = message.connectedDevices
                    _meetingName.value = message.meetingName
                    _participants.value = message.participants
                }
            }
        }
        // Say hello on connect, when our language changes and every few seconds, so the host knows we are still here.
        scope.launch {
            combine(channel.connected, language) { connected, _ -> connected }.collect { connected ->
                if (connected) sayHello()
            }
        }
        scope.launch {
            while (true) {
                delay(HELLO_INTERVAL_MS)
                if (channel.connected.value) sayHello()
            }
        }
        scope.launch {
            var lastSent: Pair<String, String>? = null
            while (true) {
                delay(PARTIAL_INTERVAL_MS)
                val partial = pendingPartial.value
                if (partial != null && partial != lastSent) {
                    channel.send(SessionMessage.Partial(partial.first, partial.second))
                    lastSent = partial
                }
            }
        }
        scope.launch {
            combine(channel.connected, channel.problem, hostName, devices) { connected, problem, host, count ->
                val code = RoomCode.format(roomCode)
                when {
                    problem != null -> ConnectionInfo("Meeting $code", problem, connected = false, roomCode = code)
                    !connected -> ConnectionInfo(
                        "Joining meeting $code…",
                        "Connecting to the meeting server",
                        connected = false,
                        roomCode = code,
                    )
                    host == null -> ConnectionInfo(
                        title = "Meeting $code",
                        detail = "Connected. Waiting for the host… (check the code if this takes long)",
                        connected = true,
                        roomCode = code,
                        shareLink = RelayConfig.shareLink(roomCode),
                    )
                    else -> ConnectionInfo(
                        title = "Meeting $code · hosted by $host",
                        detail = "$count device(s) in this meeting",
                        connected = true,
                        roomCode = code,
                        shareLink = RelayConfig.shareLink(roomCode),
                    )
                }
            }.collect { _connectionInfo.value = it }
        }
    }

    override fun onPartial(speaker: String, text: String) {
        pendingPartial.value = speaker to text
    }

    override fun onUtterance(speaker: String, text: String, languageHint: Language?) {
        if (text.isBlank()) return
        pendingPartial.value = speaker to ""
        channel.send(SessionMessage.Utterance(speaker, text.trim(), languageHint))
    }

    override fun onChat(sender: String, text: String) {
        if (text.isBlank()) return
        channel.send(SessionMessage.Utterance(sender, text.trim(), languageHint = null, chat = true))
    }

    override fun onAudio(speaker: String, wav: ByteArray) {
        val engine = transcriber ?: run {
            _state.update { it.copy(error = "Add a Gemini API key on the Home tab to speak from this device in a meeting.") }
            return
        }
        scope.launch {
            try {
                val result = engine.transcribeAndTranslate(wav, LanguagePair.DEFAULT, emptyList())
                onUtterance(speaker, result.transcript, result.language ?: language.value)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.userMessage()) }
            }
        }
    }

    override fun clear() {
        channel.send(SessionMessage.Clear)
    }

    override fun close() {
        channel.close(farewell = SessionMessage.Bye(deviceName))
        scope.cancel()
    }

    private fun sayHello() = channel.send(SessionMessage.Hello(deviceName, language.value))

    private companion object {
        const val HELLO_INTERVAL_MS = 15_000L
        const val PARTIAL_INTERVAL_MS = 350L
    }
}
