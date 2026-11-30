package io.github.luis123ok.linguacast

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.websocket.WebSockets

actual val platformName: String = "Desktop"

actual fun createHttpClient(): HttpClient = HttpClient(CIO) {
    install(WebSockets)
    install(HttpTimeout) {
        requestTimeoutMillis = 45_000
        connectTimeoutMillis = 10_000
    }
}
