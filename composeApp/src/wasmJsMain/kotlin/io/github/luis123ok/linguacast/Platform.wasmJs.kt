package io.github.luis123ok.linguacast

import io.ktor.client.HttpClient
import io.ktor.client.engine.js.Js
import io.ktor.client.plugins.websocket.WebSockets

actual val platformName: String = "Web"

actual fun createHttpClient(): HttpClient = HttpClient(Js) {
    install(WebSockets)
}

actual fun currentTimeMillis(): Long = dateNow().toLong()

actual fun utcOffsetMinutes(epochMillis: Long): Int = -timezoneOffset(epochMillis.toDouble())

private fun dateNow(): Double = js("Date.now()")

/** JavaScript's offset has the opposite sign: minutes to add to local time to get UTC. */
private fun timezoneOffset(epochMillis: Double): Int = js("new Date(epochMillis).getTimezoneOffset()")
