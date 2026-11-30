package io.github.luis123ok.linguacast

import io.ktor.client.HttpClient
import io.ktor.client.engine.js.Js
import io.ktor.client.plugins.websocket.WebSockets

actual val platformName: String = "Web"

actual fun createHttpClient(): HttpClient = HttpClient(Js) {
    install(WebSockets)
}
