package io.github.luis123ok.linguacast

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.russhwolf.settings.Settings
import io.github.luis123ok.linguacast.ai.DemoEngine
import io.github.luis123ok.linguacast.ai.GeminiEngine
import io.github.luis123ok.linguacast.session.HostBackend
import io.github.luis123ok.linguacast.session.ProcessingBackend
import io.github.luis123ok.linguacast.session.RemoteBackend
import io.github.luis123ok.linguacast.settings.AppSettings
import io.github.luis123ok.linguacast.speech.DemoSpeechInput
import io.github.luis123ok.linguacast.ui.conversation.ConversationController
import io.github.luis123ok.linguacast.ui.conversation.ConversationScreen
import io.github.luis123ok.linguacast.ui.home.HomeScreen
import io.github.luis123ok.linguacast.ui.live.LiveController
import io.github.luis123ok.linguacast.ui.live.LiveMode
import io.github.luis123ok.linguacast.ui.live.LiveScreen
import io.github.luis123ok.linguacast.ui.settings.SettingsScreen
import io.github.luis123ok.linguacast.ui.theme.LinguaCastTheme

private sealed interface Screen {
    data object Home : Screen
    data object Settings : Screen
    data object Conversation : Screen
    data class Live(val mode: LiveMode, val hostAddress: String = "") : Screen
}

/**
 * Root of the app, shared by Android, Desktop and Web.
 *
 * @param backHandler lets Android plug in its system back button; other platforms ignore it.
 */
@Composable
fun App(services: PlatformServices, backHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit = { _, _ -> }) {
    val httpClient = remember { createHttpClient() }
    val settings = remember {
        AppSettings(
            settings = Settings(),
            defaultDeviceName = platformName,
            defaultApiKey = services.defaultApiKey ?: BuildSecrets.GEMINI_API_KEY.ifBlank { null },
            defaultHostAddress = services.defaultHostAddress,
        )
    }
    val preferences by settings.preferences.collectAsState()
    val gemini = remember {
        GeminiEngine(httpClient, apiKey = { settings.current.apiKey }, model = { settings.current.model })
    }
    // With an API key already configured, open straight into the translator.
    var screen by remember {
        mutableStateOf(if (settings.current.apiKey.isNotBlank()) Screen.Live(LiveMode.SOLO) else Screen.Home)
    }
    val goHome = { screen = Screen.Home }

    backHandler(screen != Screen.Home, goHome)

    LinguaCastTheme {
        when (val current = screen) {
            Screen.Home -> HomeScreen(
                platformName = platformName,
                hasApiKey = preferences.apiKey.isNotBlank(),
                canHost = services.liveHostFactory != null,
                lastHostAddress = preferences.lastHostAddress,
                onSolo = { screen = Screen.Live(LiveMode.SOLO) },
                onConversation = { screen = Screen.Conversation },
                onHost = { screen = Screen.Live(LiveMode.HOST) },
                onJoin = { address ->
                    settings.update { it.copy(lastHostAddress = address) }
                    screen = Screen.Live(LiveMode.JOIN, address)
                },
                onDemo = { screen = Screen.Live(LiveMode.DEMO) },
                onSettings = { screen = Screen.Settings },
            )

            Screen.Settings -> SettingsScreen(settings, onBack = goHome)

            Screen.Conversation -> {
                val scope = rememberCoroutineScope()
                val controller = remember {
                    ConversationController(
                        scope = scope,
                        backend = ProcessingBackend(scope, gemini) { settings.current.analysisLanguage },
                        speech = services.speechInputFactory(scope),
                    )
                }
                DisposableEffect(controller) { onDispose { controller.dispose() } }
                ConversationScreen(controller, flipByDefault = platformName == "Android", onBack = goHome)
            }

            is Screen.Live -> {
                val scope = rememberCoroutineScope()
                val controller = remember(current) {
                    val analysisLanguage = { settings.current.analysisLanguage }
                    val backend = when (current.mode) {
                        LiveMode.SOLO -> ProcessingBackend(scope, gemini, analysisLanguage)
                        LiveMode.DEMO -> ProcessingBackend(scope, DemoEngine(), analysisLanguage)
                        LiveMode.JOIN -> RemoteBackend(scope, httpClient, current.hostAddress, settings.current.deviceName)
                        LiveMode.HOST -> HostBackend(
                            parentScope = scope,
                            processing = ProcessingBackend(scope, gemini, analysisLanguage),
                            host = requireNotNull(services.liveHostFactory) { "Hosting is not supported here" }(scope),
                            hostName = settings.current.deviceName,
                        )
                    }
                    val speech = if (current.mode == LiveMode.DEMO) DemoSpeechInput(scope) else services.speechInputFactory(scope)
                    LiveController(scope, current.mode, backend, speech, speakerName = { settings.current.deviceName })
                }
                DisposableEffect(controller) { onDispose { controller.dispose() } }
                LiveScreen(controller, onBack = goHome)
            }
        }
    }
}
