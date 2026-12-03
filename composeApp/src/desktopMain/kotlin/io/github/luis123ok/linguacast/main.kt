package io.github.luis123ok.linguacast

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.luis123ok.linguacast.speech.DesktopSpeechInput

fun main() {
    val services = PlatformServices(
        speechInputFactory = { scope -> DesktopSpeechInput(scope) },
        defaultApiKey = System.getenv("GEMINI_API_KEY"),
    )
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "LinguaCast",
            state = rememberWindowState(width = 1100.dp, height = 780.dp),
        ) {
            App(services)
        }
    }
}
