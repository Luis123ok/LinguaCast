package io.github.luis123ok.linguacast.session

import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.DefaultWebSocketSession
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.ConcurrentHashMap

/** Desktop-only WebSocket server (Ktor CIO) that phones and browsers on the same network can join. */
class KtorLiveHost(parentScope: CoroutineScope, private val port: Int = SessionCodec.DEFAULT_PORT) : LiveHost {

    private val scope = CoroutineScope(parentScope.coroutineContext + SupervisorJob(parentScope.coroutineContext[Job]) + Dispatchers.IO)
    private val sessions = ConcurrentHashMap.newKeySet<DefaultWebSocketSession>()
    private var server: EmbeddedServer<*, *>? = null

    private val _connectedClients = MutableStateFlow(0)
    override val connectedClients: StateFlow<Int> = _connectedClients.asStateFlow()

    private val _incoming = MutableSharedFlow<SessionMessage>(extraBufferCapacity = 128)
    override val incoming: Flow<SessionMessage> = _incoming.asSharedFlow()

    override val addresses: List<String> by lazy {
        localIpv4Addresses().map { "$it:$port" }.ifEmpty { listOf("localhost:$port") }
    }

    override fun start(welcomeMessage: () -> SessionMessage) {
        if (server != null) return
        server = embeddedServer(CIO, port = port, host = "0.0.0.0") {
            install(WebSockets)
            routing {
                webSocket(SessionCodec.PATH) {
                    sessions += this
                    _connectedClients.value = sessions.size
                    try {
                        send(Frame.Text(SessionCodec.encode(welcomeMessage())))
                        for (frame in this.incoming) {
                            if (frame !is Frame.Text) continue
                            SessionCodec.decode(frame.readText())?.let { _incoming.emit(it) }
                        }
                    } finally {
                        sessions -= this
                        _connectedClients.value = sessions.size
                    }
                }
            }
        }.start(wait = false)
    }

    override fun broadcast(message: SessionMessage) {
        if (sessions.isEmpty()) return
        val text = SessionCodec.encode(message)
        sessions.forEach { session ->
            scope.launch { runCatching { session.send(Frame.Text(text)) } }
        }
    }

    override fun stop() {
        server?.stop(gracePeriodMillis = 200, timeoutMillis = 1_000)
        server = null
        sessions.clear()
        _connectedClients.value = 0
        scope.cancel()
    }

    /** Wi-Fi/Ethernet IPv4 addresses of this computer, e.g. 192.168.1.5. */
    private fun localIpv4Addresses(): List<String> = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback && !it.isVirtual }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .map { it.hostAddress }
            .sortedBy { if (it.startsWith("192.168.")) 0 else 1 }
    }.getOrDefault(emptyList())
}
