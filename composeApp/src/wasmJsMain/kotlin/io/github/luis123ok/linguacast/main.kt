package io.github.luis123ok.linguacast

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import io.github.luis123ok.linguacast.speech.WebSpeechInput
import kotlinx.browser.document
import kotlinx.browser.window

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val services = PlatformServices(
        speechInputFactory = { WebSpeechInput() },
        liveHostFactory = null, // a browser tab joins a Desktop host
        // The host is usually LinguaCast Desktop on this same computer.
        defaultHostAddress = "localhost",
        // Opening https://…/LinguaCast/?room=K7QM2X joins that meeting directly.
        initialRoomCode = window.location.search.takeIf { "room=" in it },
    )
    ComposeViewport(document.body!!) {
        App(services)
    }
}
