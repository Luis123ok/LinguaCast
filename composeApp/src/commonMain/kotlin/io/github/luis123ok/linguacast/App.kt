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
import io.github.luis123ok.linguacast.session.MeetingLink
import io.github.luis123ok.linguacast.session.ProcessingBackend
import io.github.luis123ok.linguacast.session.RelayConfig
import io.github.luis123ok.linguacast.session.RelayLiveHost
import io.github.luis123ok.linguacast.session.RoomCode
import io.github.luis123ok.linguacast.session.RoomRemoteBackend
import io.github.luis123ok.linguacast.settings.AppSettings
import io.github.luis123ok.linguacast.speech.DemoSpeechInput
import io.github.luis123ok.linguacast.speech.LanguageIdentifier
import io.github.luis123ok.linguacast.ui.conversation.ConversationController
import io.github.luis123ok.linguacast.ui.conversation.ConversationScreen
import io.github.luis123ok.linguacast.ui.home.HomeTab
import io.github.luis123ok.linguacast.ui.home.MainScreen
import io.github.luis123ok.linguacast.ui.home.MainTab
import io.github.luis123ok.linguacast.ui.home.MeetingsTab
import io.github.luis123ok.linguacast.ui.home.ModeGuideScreen
import io.github.luis123ok.linguacast.ui.home.TranslatorTab
import io.github.luis123ok.linguacast.ui.live.LiveController
import io.github.luis123ok.linguacast.ui.live.LiveMode
import io.github.luis123ok.linguacast.ui.live.LiveScreen
import io.github.luis123ok.linguacast.ui.meeting.MeetingController
import io.github.luis123ok.linguacast.ui.meeting.MeetingEntry
import io.github.luis123ok.linguacast.ui.meeting.MeetingRoomScreen
import io.github.luis123ok.linguacast.ui.meeting.MeetingSetupScreen
import io.github.luis123ok.linguacast.ui.meeting.ScheduleMeetingScreen
import io.github.luis123ok.linguacast.ui.settings.SettingsScreen
import io.github.luis123ok.linguacast.ui.theme.LinguaCastTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.random.Random

private sealed interface Screen {
    data class Main(val tab: MainTab = MainTab.HOME) : Screen
    data object Settings : Screen
    data object Conversation : Screen
    data class Live(val mode: LiveMode) : Screen
    data object Schedule : Screen
    data object ModeGuide : Screen

    /** Lobby before a meeting: host (new code) or guest (code from a link or typed). */
    data class MeetingSetup(val isHost: Boolean, val code: String = "", val title: String = "", val scheduledStart: Long? = null) : Screen

    data class MeetingRoom(val isHost: Boolean, val entry: MeetingEntry) : Screen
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
    // A shared meeting link opens the meeting lobby directly; otherwise the app starts on the home tab.
    var screen by remember {
        val link = services.initialRoomCode?.let(MeetingLink::parse)
        mutableStateOf<Screen>(
            if (link != null) {
                Screen.MeetingSetup(isHost = false, code = link.code, title = link.title, scheduledStart = link.startMillis)
            } else {
                Screen.Main()
            },
        )
    }
    var lastTab by remember { mutableStateOf(MainTab.HOME) }
    val goMain = { screen = Screen.Main(lastTab) }

    backHandler(screen !is Screen.Main, goMain)

    LinguaCastTheme(preloadScriptFonts = platformName == "Web") {
        when (val current = screen) {
            is Screen.Main -> MainScreen(
                tab = current.tab,
                onTabChange = {
                    lastTab = it
                    screen = Screen.Main(it)
                },
                onSettings = { screen = Screen.Settings },
                homeTab = {
                    HomeTab(hasApiKey = preferences.apiKey.isNotBlank(), onSettings = { screen = Screen.Settings })
                },
                translatorTab = {
                    TranslatorTab(
                        pair = preferences.languagePair,
                        hasApiKey = preferences.apiKey.isNotBlank(),
                        onPairChange = { pair -> settings.update { it.copy(languagePair = pair) } },
                        createIdentifier = { scope -> LanguageIdentifier(services.speechInputFactory(scope), gemini) },
                        onRealTime = { screen = Screen.Live(LiveMode.SOLO) },
                        onTurnByTurn = { screen = Screen.Conversation },
                        onHowItWorks = { screen = Screen.ModeGuide },
                        onSettings = { screen = Screen.Settings },
                    )
                },
                meetingsTab = {
                    MeetingsTab(
                        available = RelayConfig.isConfigured,
                        hasApiKey = preferences.apiKey.isNotBlank(),
                        scheduled = preferences.scheduledMeetings,
                        onStart = { screen = Screen.MeetingSetup(isHost = true, code = RoomCode.generate(), title = "My meeting") },
                        onJoin = { screen = Screen.MeetingSetup(isHost = false) },
                        onSchedule = { screen = Screen.Schedule },
                        onStartScheduled = { meeting ->
                            screen = Screen.MeetingSetup(isHost = true, code = meeting.code, title = meeting.title)
                        },
                        onRemoveScheduled = { meeting ->
                            settings.update { prefs -> prefs.copy(scheduledMeetings = prefs.scheduledMeetings - meeting) }
                        },
                        onSettings = { screen = Screen.Settings },
                    )
                },
            )

            Screen.Settings -> SettingsScreen(settings, onBack = goMain)

            Screen.ModeGuide -> ModeGuideScreen(onBack = goMain)

            Screen.Schedule -> ScheduleMeetingScreen(
                onBack = goMain,
                onScheduled = { meeting ->
                    settings.update { it.copy(scheduledMeetings = it.scheduledMeetings + meeting) }
                    lastTab = MainTab.MEETINGS
                    screen = Screen.Main(MainTab.MEETINGS)
                },
            )

            is Screen.MeetingSetup -> MeetingSetupScreen(
                isHost = current.isHost,
                initialCode = current.code,
                initialTitle = current.title,
                scheduledStart = current.scheduledStart,
                initialName = preferences.deviceName,
                initialLanguage = preferences.myLanguage,
                initialReadAloud = preferences.readAloud,
                hasMicrophone = services.hasMicrophonePermission,
                requestMicrophone = services.requestMicrophonePermission,
                onBack = goMain,
                onEnter = { entry ->
                    settings.update { it.copy(deviceName = entry.name, myLanguage = entry.language, readAloud = entry.readAloud) }
                    screen = Screen.MeetingRoom(current.isHost, entry)
                },
            )

            is Screen.MeetingRoom -> {
                val scope = rememberCoroutineScope()
                val controller = remember(current) {
                    val entry = current.entry
                    val language = MutableStateFlow(entry.language)
                    val backend = if (current.isHost) {
                        HostBackend(
                            parentScope = scope,
                            processing = ProcessingBackend(scope, gemini) { settings.current.analysisLanguage },
                            host = RelayLiveHost(scope, httpClient, entry.code),
                            hostName = entry.name,
                            hostLanguage = language,
                            meetingTitle = entry.title.ifBlank { "LinguaCast meeting" },
                        )
                    } else {
                        RoomRemoteBackend(
                            parentScope = scope,
                            httpClient = httpClient,
                            code = entry.code,
                            deviceName = entry.name,
                            // Desktop records audio: with an API key it transcribes locally and sends text.
                            transcriber = gemini.takeIf { settings.current.apiKey.isNotBlank() },
                            language = language,
                        )
                    }
                    MeetingController(
                        scope = scope,
                        backend = backend,
                        speech = services.speechInputFactory(scope),
                        myName = entry.name,
                        language = language,
                        isHost = current.isHost,
                        code = entry.code,
                        voice = services.textToSpeakerFactory(),
                        readAloudInitially = entry.readAloud,
                        startWithMic = entry.micOn,
                        onLanguageChanged = { lang -> settings.update { it.copy(myLanguage = lang) } },
                    )
                }
                DisposableEffect(controller) { onDispose { controller.dispose() } }
                MeetingRoomScreen(controller, onLeave = goMain)
            }

            Screen.Conversation -> {
                val scope = rememberCoroutineScope()
                val controller = remember {
                    ConversationController(
                        scope = scope,
                        speech = services.speechInputFactory(scope),
                        initialPair = settings.current.languagePair,
                        voice = services.textToSpeakerFactory(),
                        readAloudInitially = settings.current.readAloud,
                        onReadAloudChanged = { enabled -> settings.update { it.copy(readAloud = enabled) } },
                    ) { languagePair ->
                        ProcessingBackend(scope, gemini, languagePair) { settings.current.analysisLanguage }
                    }
                }
                DisposableEffect(controller) { onDispose { controller.dispose() } }
                ConversationScreen(
                    controller,
                    flipByDefault = platformName == "Android",
                    onBack = goMain,
                    showTutorial = TOUR_TURNS !in preferences.tutorialsSeen,
                    onTutorialSeen = { settings.update { it.copy(tutorialsSeen = it.tutorialsSeen + TOUR_TURNS) } },
                )
            }

            is Screen.Live -> {
                val scope = rememberCoroutineScope()
                val controller = remember(current) {
                    val analysisLanguage = { settings.current.analysisLanguage }
                    val languagePair = { settings.current.languagePair }
                    val demo = current.mode == LiveMode.DEMO
                    val backend = if (demo) {
                        ProcessingBackend(scope, DemoEngine(), analysisLanguage = analysisLanguage)
                    } else {
                        ProcessingBackend(scope, gemini, languagePair, analysisLanguage)
                    }
                    LiveController(
                        scope = scope,
                        mode = current.mode,
                        backend = backend,
                        speech = if (demo) DemoSpeechInput(scope) else services.speechInputFactory(scope),
                        speakerName = { settings.current.deviceName },
                        initialPair = if (demo) LanguagePair.DEFAULT else settings.current.languagePair,
                        onPairChanged = { pair -> settings.update { it.copy(languagePair = pair) } },
                        // Real-time mode stays fluid: nothing is read aloud unless a caption's speaker button is tapped.
                        voice = services.textToSpeakerFactory(),
                        readAloudInitially = false,
                    )
                }
                DisposableEffect(controller) { onDispose { controller.dispose() } }
                LiveScreen(
                    controller,
                    onBack = goMain,
                    showTutorial = current.mode == LiveMode.SOLO && TOUR_LIVE !in preferences.tutorialsSeen,
                    onTutorialSeen = { settings.update { it.copy(tutorialsSeen = it.tutorialsSeen + TOUR_LIVE) } },
                )
            }
        }
    }
}

private const val TOUR_LIVE = "live"
private const val TOUR_TURNS = "turns"
