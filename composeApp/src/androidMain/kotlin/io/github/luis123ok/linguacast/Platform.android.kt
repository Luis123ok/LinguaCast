package io.github.luis123ok.linguacast

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.websocket.WebSockets
import java.util.TimeZone

actual val platformName: String = "Android"

actual fun createHttpClient(): HttpClient = HttpClient(OkHttp) {
    install(WebSockets)
    install(HttpTimeout) {
        requestTimeoutMillis = 30_000
        connectTimeoutMillis = 10_000
    }
}

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun utcOffsetMinutes(epochMillis: Long): Int = TimeZone.getDefault().getOffset(epochMillis) / 60_000
