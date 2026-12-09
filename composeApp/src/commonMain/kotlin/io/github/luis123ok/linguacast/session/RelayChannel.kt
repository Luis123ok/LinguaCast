package io.github.luis123ok.linguacast.session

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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * A meeting room on the internet: a Supabase Realtime broadcast channel, spoken to directly with its
 * Phoenix WebSocket protocol through Ktor. Because it is plain `commonMain` code, the same client runs on
 * Android, Desktop and in the browser, and works across any network (no IP addresses, no port forwarding).
 */
class RelayChannel(parentScope: CoroutineScope, private val httpClient: HttpClient, roomCode: String) {
    // Own lifetime (ended by close()), so a goodbye message can still go out after the screen is gone.
    private val scope = CoroutineScope(parentScope.coroutineContext.minusKey(Job) + SupervisorJob())
    private val topic = "realtime:linguacast-${RoomCode.normalize(roomCode).lowercase()}"
    private val outbox = Channel<SessionMessage>(capacity = 64)
    private val json = Json { ignoreUnknownKeys = true }

    private val _incoming = MutableSharedFlow<SessionMessage>(extraBufferCapacity = 128)
    val incoming: SharedFlow<SessionMessage> = _incoming.asSharedFlow()

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    private val _problem = MutableStateFlow<String?>(null)
    val problem: StateFlow<String?> = _problem.asStateFlow()

    init {
        if (RelayConfig.isConfigured) {
            scope.launch { connectForever() }
        } else {
            _problem.value = "Online meetings are not configured (see RelayConfig.kt)."
        }
    }

    fun send(message: SessionMessage) {
        outbox.trySend(message)
    }

    /** Closes the room connection, sending [farewell] first when we are still connected. */
    fun close(farewell: SessionMessage? = null) {
        if (farewell != null && _connected.value) {
            outbox.trySend(farewell)
            outbox.close()
            scope.launch {
                delay(FAREWELL_DELAY_MS)
                scope.cancel()
            }
        } else {
            outbox.close()
            scope.cancel()
        }
    }

    private suspend fun connectForever() {
        var backoffMs = 1_000L
        while (true) {
            try {
                httpClient.webSocket(urlString = RelayConfig.webSocketUrl()) {
                    var ref = 0
                    fun nextRef() = (++ref).toString()
                    val joinRef = nextRef()
                    send(Frame.Text(joinMessage(joinRef).toString()))

                    val heartbeat = launch {
                        while (true) {
                            delay(HEARTBEAT_MS)
                            send(Frame.Text(heartbeatMessage(nextRef()).toString()))
                        }
                    }
                    val sender = launch {
                        for (message in outbox) send(Frame.Text(broadcastMessage(message, nextRef(), joinRef).toString()))
                    }
                    try {
                        for (frame in this@webSocket.incoming) {
                            if (frame !is Frame.Text) continue
                            if (handle(frame.readText(), joinRef)) backoffMs = 1_000L
                        }
                    } finally {
                        heartbeat.cancel()
                        sender.cancel()
                        _connected.value = false
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _problem.value = "Can't reach the meeting server: ${e.message ?: "connection failed"}. Retrying…"
            }
            _connected.value = false
            delay(backoffMs)
            backoffMs = (backoffMs * 2).coerceAtMost(15_000L)
        }
    }

    /** Returns true when the frame confirms a healthy connection. */
    private suspend fun handle(text: String, joinRef: String): Boolean {
        val frame = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return false
        val event = frame["event"]?.jsonPrimitive?.content
        val payload = frame["payload"] as? JsonObject
        return when (event) {
            "phx_reply" -> {
                val isJoinReply = frame["ref"]?.jsonPrimitive?.content == joinRef
                val ok = payload?.get("status")?.jsonPrimitive?.content == "ok"
                if (isJoinReply) {
                    _connected.value = ok
                    _problem.value = if (ok) null else "The meeting server refused to join: ${payload?.get("response")}"
                }
                ok
            }
            "broadcast" -> {
                val inner = payload?.get("payload") as? JsonObject
                val encoded = inner?.get(FIELD)?.jsonPrimitive?.content
                encoded?.let { SessionCodec.decode(it) }?.let { _incoming.emit(it) }
                true
            }
            "phx_error", "phx_close" -> {
                _connected.value = false
                false
            }
            else -> false
        }
    }

    private fun joinMessage(ref: String) = buildJsonObject {
        put("topic", topic)
        put("event", "phx_join")
        putJsonObject("payload") {
            putJsonObject("config") {
                putJsonObject("broadcast") {
                    put("self", false)
                    put("ack", false)
                }
                putJsonObject("presence") { put("key", "") }
                put("private", false)
            }
            // Legacy anon keys are JWTs and double as the access token; new publishable keys are not.
            if (RelayConfig.SUPABASE_PUBLISHABLE_KEY.startsWith("eyJ")) put("access_token", RelayConfig.SUPABASE_PUBLISHABLE_KEY)
        }
        put("ref", ref)
        put("join_ref", ref)
    }

    private fun broadcastMessage(message: SessionMessage, ref: String, joinRef: String) = buildJsonObject {
        put("topic", topic)
        put("event", "broadcast")
        putJsonObject("payload") {
            put("type", "broadcast")
            put("event", EVENT)
            putJsonObject("payload") { put(FIELD, SessionCodec.encode(message)) }
        }
        put("ref", ref)
        put("join_ref", joinRef)
    }

    private fun heartbeatMessage(ref: String) = buildJsonObject {
        put("topic", "phoenix")
        put("event", "heartbeat")
        putJsonObject("payload") {}
        put("ref", ref)
    }

    private companion object {
        const val EVENT = "session"
        const val FIELD = "m"
        const val HEARTBEAT_MS = 25_000L
        const val FAREWELL_DELAY_MS = 800L
    }
}
