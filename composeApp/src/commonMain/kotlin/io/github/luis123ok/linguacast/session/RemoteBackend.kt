package io.github.luis123ok.linguacast.session

import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.TranscriptState
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Joins a session hosted by LinguaCast Desktop. This device only captures speech (or just watches);
 * translation and analysis happen once on the host, and the result is streamed back here.
 * Runs unchanged on Android and in the browser thanks to Ktor's multiplatform WebSocket client.
 */
class RemoteBackend(
    parentScope: CoroutineScope,
    private val httpClient: HttpClient,
    address: String,
    private val deviceName: String,
) : TranscriptBackend {

    private val url = SessionCodec.toWebSocketUrl(address)
    private val scope = CoroutineScope(parentScope.coroutineContext + SupervisorJob(parentScope.coroutineContext[Job]))
    private val outbox = Channel<SessionMessage>(capacity = 64)

    private val _state = MutableStateFlow(TranscriptState())
    override val state: StateFlow<TranscriptState> = _state.asStateFlow()

    private val _connectionInfo = MutableStateFlow<ConnectionInfo?>(ConnectionInfo("Connecting…", url, connected = false))
    override val connectionInfo: StateFlow<ConnectionInfo?> = _connectionInfo.asStateFlow()

    init {
        scope.launch { connectForever() }
    }

    override fun onPartial(speaker: String, text: String) {
        outbox.trySend(SessionMessage.Partial(speaker, text))
    }

    override fun onUtterance(speaker: String, text: String, languageHint: Language?) {
        if (text.isNotBlank()) outbox.trySend(SessionMessage.Utterance(speaker, text.trim(), languageHint))
    }

    override fun onAudio(speaker: String, wav: ByteArray) {
        _state.update { it.copy(error = "Audio input can't be sent to a host. Use text speech recognition.") }
    }

    override fun clear() {
        outbox.trySend(SessionMessage.Clear)
    }

    override fun close() {
        outbox.close()
        scope.cancel()
    }

    /** Keeps reconnecting with a small back-off, so a Wi-Fi hiccup doesn't end the session. */
    private suspend fun connectForever() {
        var backoffMs = 1_000L
        while (true) {
            try {
                httpClient.webSocket(urlString = url) {
                    send(Frame.Text(SessionCodec.encode(SessionMessage.Hello(deviceName))))
                    backoffMs = 1_000L
                    val sender = launch {
                        for (message in outbox) send(Frame.Text(SessionCodec.encode(message)))
                    }
                    try {
                        for (frame in incoming) {
                            if (frame is Frame.Text) handle(frame.readText())
                        }
                    } finally {
                        sender.cancel()
                    }
                }
                _connectionInfo.value = ConnectionInfo("Disconnected", "Host closed the session. Retrying…", connected = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _connectionInfo.value = ConnectionInfo(
                    title = "Can't reach host",
                    detail = "$url — ${e.message ?: "connection failed"}. Retrying…",
                    connected = false,
                )
            }
            delay(backoffMs)
            backoffMs = (backoffMs * 2).coerceAtMost(10_000L)
        }
    }

    private fun handle(text: String) {
        when (val message = SessionCodec.decode(text)) {
            is SessionMessage.StateSync -> {
                _state.value = message.state
                _connectionInfo.value = ConnectionInfo(
                    title = "Connected to ${message.hostName}",
                    detail = "${message.connectedDevices} device(s) in this session",
                    connected = true,
                )
            }
            else -> Unit
        }
    }
}
