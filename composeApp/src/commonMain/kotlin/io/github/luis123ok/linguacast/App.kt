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
import io.github.luis123ok.linguacast.model.LanguagePair
import io.github.luis123ok.linguacast.session.HostBackend
import io.github.luis123ok.linguacast.session.ProcessingBackend
import io.github.luis123ok.linguacast.session.RelayConfig
import io.github.luis123ok.linguacast.session.RelayLiveHost
import io.github.luis123ok.linguacast.session.RoomCode
import io.github.luis123ok.linguacast.session.RoomRemoteBackend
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
import kotlin.random.Random

private sealed interface Screen {
    data object Home : Screen
    data object Settings : Screen
    data object Conversation : Screen
    data class Live(val mode: LiveMode, val roomCode: String = "") : Screen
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
            // A short random suffix tells apart several phones or browsers in the same meeting.
            defaultDeviceName = "$platformName ${Random.nextInt(100, 1000)}",
            defaultApiKey = services.defaultApiKey ?: BuildSecrets.GEMINI_API_KEY.ifBlank { null },
        )
    }
    val preferences by settings.preferences.collectAsState()
    val gemini = remember {
        GeminiEngine(httpClient, apiKey = { settings.current.apiKey }, model = { settings.current.model })
    }
    // A shared meeting link opens the meeting directly; otherwise the app starts on the home screen.
    var screen by remember {
        val initialRoom = services.initialRoomCode?.let(RoomCode::parse)
        mutableStateOf(if (initialRoom != null) Screen.Live(LiveMode.MEETING_JOIN, roomCode = initialRoom) else Screen.Home)
    }
    val goHome = { screen = Screen.Home }

    backHandler(screen != Screen.Home, goHome)

    LinguaCastTheme(preloadScriptFonts = platformName == "Web") {
        when (val current = screen) {
            Screen.Home -> HomeScreen(
                platformName = platformName,
                hasApiKey = preferences.apiKey.isNotBlank(),
                meetingsAvailable = RelayConfig.isConfigured,
                onStartMeeting = { screen = Screen.Live(LiveMode.MEETING_HOST, roomCode = RoomCode.generate()) },
                onJoinMeeting = { code -> screen = Screen.Live(LiveMode.MEETING_JOIN, roomCode = code) },
                onSolo = { screen = Screen.Live(LiveMode.SOLO) },
                onConversation = { screen = Screen.Conversation },
                onDemo = { screen = Screen.Live(LiveMode.DEMO) },
                onSettings = { screen = Screen.Settings },
            )

            Screen.Settings -> SettingsScreen(settings, onBack = goHome)

            Screen.Conversation -> {
                val scope = rememberCoroutineScope()
                val controller = remember {
                    ConversationController(
                        scope = scope,
                        speech = services.speechInputFactory(scope),
                        initialPair = settings.current.languagePair,
                    ) { languagePair ->
                        ProcessingBackend(scope, gemini, languagePair) { settings.current.analysisLanguage }
                    }
                }
                DisposableEffect(controller) { onDispose { controller.dispose() } }
                ConversationScreen(controller, flipByDefault = platformName == "Android", onBack = goHome)
            }

            is Screen.Live -> {
                val scope = rememberCoroutineScope()
                val controller = remember(current) {
                    val analysisLanguage = { settings.current.analysisLanguage }
                    val languagePair = { settings.current.languagePair }
                    val backend = when (current.mode) {
                        LiveMode.SOLO -> ProcessingBackend(scope, gemini, languagePair, analysisLanguage)
                        LiveMode.DEMO -> ProcessingBackend(scope, DemoEngine(), analysisLanguage = analysisLanguage)
                        LiveMode.MEETING_HOST -> HostBackend(
                            parentScope = scope,
                            processing = ProcessingBackend(scope, gemini, languagePair, analysisLanguage),
                            host = RelayLiveHost(scope, httpClient, current.roomCode),
                            hostName = settings.current.deviceName,
                        )
                        LiveMode.MEETING_JOIN -> RoomRemoteBackend(
                            parentScope = scope,
                            httpClient = httpClient,
                            code = current.roomCode,
                            deviceName = settings.current.deviceName,
                            // Desktop records audio: with an API key it transcribes locally and sends text.
                            transcriber = gemini.takeIf { settings.current.apiKey.isNotBlank() },
                        )
                    }
                    val speech = if (current.mode == LiveMode.DEMO) DemoSpeechInput(scope) else services.speechInputFactory(scope)
                    LiveController(
                        scope = scope,
                        mode = current.mode,
                        backend = backend,
                        speech = speech,
                        speakerName = { settings.current.deviceName },
                        initialPair = if (current.mode == LiveMode.DEMO) LanguagePair.DEFAULT else settings.current.languagePair,
                        onPairChanged = { pair -> settings.update { it.copy(languagePair = pair) } },
                        voice = services.textToSpeakerFactory(),
                        readAloudInitially = settings.current.readAloud,
                        onReadAloudChanged = { enabled -> settings.update { it.copy(readAloud = enabled) } },
                    )
                }
                DisposableEffect(controller) { onDispose { controller.dispose() } }
                LiveScreen(controller, onBack = goHome)
            }
        }
    }
}
