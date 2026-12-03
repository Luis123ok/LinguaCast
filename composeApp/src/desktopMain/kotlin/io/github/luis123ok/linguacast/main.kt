package io.github.luis123ok.linguacast

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.luis123ok.linguacast.resources.Res
import io.github.luis123ok.linguacast.resources.app_icon
import io.github.luis123ok.linguacast.speech.DesktopSpeechInput
import io.github.luis123ok.linguacast.speech.DesktopTextToSpeaker
import org.jetbrains.compose.resources.painterResource

fun main() {
    val services = PlatformServices(
        speechInputFactory = { scope -> DesktopSpeechInput(scope) },
        textToSpeakerFactory = { DesktopTextToSpeaker() },
        defaultApiKey = System.getenv("GEMINI_API_KEY"),
    )
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "LinguaCast",
            icon = painterResource(Res.drawable.app_icon),
            state = rememberWindowState(width = 1100.dp, height = 780.dp),
        ) {
            App(services)
        }
    }
}
