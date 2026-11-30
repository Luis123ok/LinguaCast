package io.github.luis123ok.linguacast

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import io.github.luis123ok.linguacast.speech.WebSpeechInput
import kotlinx.browser.document

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val services = PlatformServices(
        speechInputFactory = { WebSpeechInput() },
        liveHostFactory = null, // a browser tab joins a Desktop host
        // The host is usually LinguaCast Desktop on this same computer.
        defaultHostAddress = "localhost",
    )
    ComposeViewport(document.body!!) {
        App(services)
    }
}
