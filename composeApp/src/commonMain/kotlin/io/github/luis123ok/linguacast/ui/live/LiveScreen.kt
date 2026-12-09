package io.github.luis123ok.linguacast.ui.live

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.LanguagePair
import io.github.luis123ok.linguacast.model.Segment
import io.github.luis123ok.linguacast.session.ConnectionInfo
import io.github.luis123ok.linguacast.ui.components.AnalysisPanel
import io.github.luis123ok.linguacast.ui.components.CaptionList
import io.github.luis123ok.linguacast.ui.components.LanguageDropdown
import io.github.luis123ok.linguacast.ui.components.LanguageRecognitionPanel
import io.github.luis123ok.linguacast.ui.components.MicButton
import io.github.luis123ok.linguacast.ui.components.TutorialOverlay
import io.github.luis123ok.linguacast.ui.components.TutorialState
import io.github.luis123ok.linguacast.ui.components.TutorialStep
import io.github.luis123ok.linguacast.ui.components.rememberTutorialState
import io.github.luis123ok.linguacast.ui.components.tutorialTarget

/** Captions + live analysis. Used for Solo, Demo, Host and Join modes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveScreen(controller: LiveController, onBack: () -> Unit, showTutorial: Boolean = false, onTutorialSeen: () -> Unit = {}) {
    val state by controller.backend.state.collectAsState()
    val connection by controller.backend.connectionInfo.collectAsState()
    val isListening by controller.speech.isListening.collectAsState()
    val level by controller.speech.level.collectAsState()
    val spokenLanguage by controller.spokenLanguage.collectAsState()
    val languagePair by controller.languagePair.collectAsState()
    val speechError by controller.speechError.collectAsState()
    val isSpeaking by controller.isSpeaking.collectAsState()
    var presentation by remember { mutableStateOf(false) }
    val tutorial = rememberTutorialState(LiveTutorial, showAtStart = showTutorial)

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(controller.mode.title) },
                    navigationIcon = {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    },
                    actions = {
                        IconButton(onClick = tutorial::start) {
                            Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "How to use this screen")
                        }
                        IconButton(
                            onClick = { presentation = !presentation },
                            modifier = Modifier.tutorialTarget(tutorial, "presentation"),
                        ) {
                            Icon(
                                if (presentation) Icons.Filled.FitScreen else Icons.Filled.Fullscreen,
                                contentDescription = "Presentation mode",
                            )
                        }
                        IconButton(onClick = controller::clear) { Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear") }
                    },
                )
            },
        ) { padding ->
            BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
                val wide = maxWidth > 840.dp
                val speakCaption: (Segment) -> Unit = { segment ->
                    segment.translation?.let { controller.speak(it, segment.target ?: languagePair.second) }
                }
                Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    connection?.let { ConnectionBanner(it) }
                    if (!presentation) LanguageRecognitionPanel(state)

                    if (wide) {
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            CaptionList(
                                state,
                                presentation,
                                emptyHint(controller),
                                Modifier.weight(1.7f).tutorialTarget(tutorial, "captions"),
                                speakCaption,
                            )
                            if (!presentation) {
                                Column(
                                    Modifier.weight(1f).verticalScroll(rememberScrollState()).tutorialTarget(tutorial, "analysis"),
                                ) {
                                    AnalysisPanel(state.analysis, state.isAnalyzing)
                                }
                            }
                        }
                    } else {
                        CaptionList(
                            state,
                            presentation,
                            emptyHint(controller),
                            Modifier.weight(1f).tutorialTarget(tutorial, "captions"),
                            speakCaption,
                        )
                        if (!presentation) {
                            Column(
                                Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()).tutorialTarget(tutorial, "analysis"),
                            ) {
                                AnalysisPanel(state.analysis, state.isAnalyzing)
                            }
                        }
                    }

                    (speechError ?: state.error)?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }

                    ControlPanel(
                        controller = controller,
                        status = listeningStatus(
                            isListening = isListening,
                            isSpeaking = isSpeaking,
                            isTranslating = state.segments.any { it.isPending },
                            spokenLanguage = spokenLanguage,
                        ),
                        level = if (isListening) level else 0f,
                        isListening = isListening || isSpeaking,
                        spokenLanguage = spokenLanguage,
                        languagePair = languagePair,
                        tutorial = tutorial,
                    )
                }
            }
        }
        TutorialOverlay(tutorial, onFinished = onTutorialSeen)
    }
}

/** Guided tour of the real-time translator: each step circles one control. */
private val LiveTutorial = listOf(
    TutorialStep(
        "mic",
        "Microphone",
        "Tap once and just talk. LinguaCast notices each pause and translates right away; tap again to stop.",
    ),
    TutorialStep(
        "languages",
        "Languages",
        "Choose the two languages here. Leave Auto-detect on so either person can speak without changing anything.",
    ),
    TutorialStep(
        "captions",
        "Live captions",
        "Each line shows what was said (small) and its translation (big). The speaker icon reads a line aloud.",
    ),
    TutorialStep("analysis", "Live analysis", "A running summary, the key ideas, the tone and how formal the conversation is."),
    TutorialStep("presentation", "Presentation mode", "Big full-screen subtitles, handy for projecting or showing on a screen."),
)

/** What the app is doing right now, in plain words. */
private fun listeningStatus(isListening: Boolean, isSpeaking: Boolean, isTranslating: Boolean, spokenLanguage: Language?): String = when {
    isSpeaking -> "Speaking the translation…"
    isListening && isTranslating -> "Translating… keep talking"
    isListening && spokenLanguage == null -> "Listening — just talk, the language is detected"
    isListening -> "Listening in ${spokenLanguage?.englishName}"
    isTranslating -> "Translating…"
    else -> "Tap the microphone to start"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControlPanel(
    controller: LiveController,
    status: String,
    level: Float,
    isListening: Boolean,
    spokenLanguage: Language?,
    languagePair: LanguagePair,
    tutorial: TutorialState,
) {
    var showLanguages by remember { mutableStateOf(false) }
    val animatedLevel by animateFloatAsState(level.coerceIn(0f, 1f), label = "level")

    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(status, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    LinearProgressIndicator(
                        progress = { animatedLevel },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                    )
                    TextButton(onClick = { showLanguages = !showLanguages }, modifier = Modifier.tutorialTarget(tutorial, "languages")) {
                        Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            " " + languageSummary(controller, spokenLanguage, languagePair),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Icon(
                            if (showLanguages) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (showLanguages) "Hide languages" else "Show languages",
                        )
                    }
                }
                MicButton(
                    isListening = isListening,
                    onClick = controller::toggleMic,
                    size = 72.dp,
                    modifier = Modifier.tutorialTarget(tutorial, "mic"),
                )
            }
            AnimatedVisibility(showLanguages) {
                LanguageOptions(controller, spokenLanguage, languagePair)
            }
        }
    }
}

private fun languageSummary(controller: LiveController, spokenLanguage: Language?, languagePair: LanguagePair): String {
    val speaking = spokenLanguage?.englishName ?: "Auto-detect"
    return if (controller.canChoosePair) {
        "${languagePair.first.englishName} – ${languagePair.second.englishName} · $speaking"
    } else {
        "I speak: $speaking"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanguageOptions(controller: LiveController, spokenLanguage: Language?, languagePair: LanguagePair) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (controller.canChoosePair) {
            Text("Translate between", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                LanguageDropdown(
                    selected = languagePair.first,
                    onSelect = { controller.selectPair(LanguagePair(it, languagePair.second).fixed(languagePair)) },
                )
                IconButton(onClick = { controller.selectPair(LanguagePair(languagePair.second, languagePair.first)) }) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = "Swap languages")
                }
                LanguageDropdown(
                    selected = languagePair.second,
                    onSelect = { controller.selectPair(LanguagePair(languagePair.first, it).fixed(languagePair)) },
                )
            }
        }
        Text("I speak", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (controller.speech.supportsAutoLanguage) {
                FilterChip(
                    selected = spokenLanguage == null,
                    onClick = { controller.selectLanguage(null) },
                    label = { Text("Auto-detect") },
                )
            }
            controller.speakableLanguages().forEach { language ->
                FilterChip(
                    selected = spokenLanguage == language,
                    onClick = { controller.selectLanguage(language) },
                    label = { Text(language.displayName) },
                )
            }
        }
        Text(
            "Speech: ${controller.speech.engineName}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@Composable
private fun ConnectionBanner(info: ConnectionInfo) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (info.connected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.errorContainer
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(if (info.connected) Icons.Filled.CastConnected else Icons.Filled.WifiOff, contentDescription = null)
            val clipboard = LocalClipboardManager.current
            var copied by remember { mutableStateOf(false) }
            Column(Modifier.weight(1f)) {
                Text(info.title, fontWeight = FontWeight.SemiBold)
                Text(info.detail, style = MaterialTheme.typography.bodySmall)
                info.roomCode?.let { code ->
                    Text("Meeting code", style = MaterialTheme.typography.labelMedium)
                    SelectionContainer {
                        Text(code, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    }
                }
                info.shareLink?.let { link ->
                    SelectionContainer { Text(link, style = MaterialTheme.typography.bodySmall) }
                }
            }
            info.shareLink?.let { link ->
                FilledTonalButton(onClick = {
                    clipboard.setText(AnnotatedString(link))
                    copied = true
                }) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null)
                    Text(if (copied) " Copied" else " Copy link")
                }
            }
        }
    }
}

private fun emptyHint(controller: LiveController): String = when (controller.mode) {
    LiveMode.DEMO -> "Tap the microphone to play a scripted Spanish – English conversation."
    LiveMode.MEETING_HOST -> "Share the meeting code or link above. Everyone's speech is translated here and sent to all."
    LiveMode.MEETING_JOIN -> "Captions from the meeting will appear here. Tap the mic to speak too."
    LiveMode.SOLO -> "Choose your languages, tap the microphone and start speaking."
}

/** Picking the same language on both sides swaps the pair instead of creating an invalid one. */
private fun LanguagePair.fixed(previous: LanguagePair): LanguagePair =
    if (first == second) LanguagePair(previous.second, previous.first) else this
