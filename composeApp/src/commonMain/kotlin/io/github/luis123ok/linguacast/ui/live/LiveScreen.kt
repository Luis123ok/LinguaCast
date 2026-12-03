package io.github.luis123ok.linguacast.ui.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import io.github.luis123ok.linguacast.session.ConnectionInfo
import io.github.luis123ok.linguacast.ui.components.AnalysisPanel
import io.github.luis123ok.linguacast.ui.components.CaptionList
import io.github.luis123ok.linguacast.ui.components.LanguageDropdown
import io.github.luis123ok.linguacast.ui.components.LanguageRecognitionPanel
import io.github.luis123ok.linguacast.ui.components.MicButton

/** Captions + live analysis. Used for Solo, Demo, Host and Join modes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveScreen(controller: LiveController, onBack: () -> Unit) {
    val state by controller.backend.state.collectAsState()
    val connection by controller.backend.connectionInfo.collectAsState()
    val isListening by controller.speech.isListening.collectAsState()
    val spokenLanguage by controller.spokenLanguage.collectAsState()
    val languagePair by controller.languagePair.collectAsState()
    val speechError by controller.speechError.collectAsState()
    var presentation by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(controller.mode.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { presentation = !presentation }) {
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
            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                connection?.let { ConnectionBanner(it) }
                LanguageRecognitionPanel(state)

                if (wide) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        CaptionList(state, presentation, emptyHint(controller), Modifier.weight(1.7f))
                        if (!presentation) {
                            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                                AnalysisPanel(state.analysis, state.isAnalyzing)
                            }
                        }
                    }
                } else {
                    CaptionList(state, presentation, emptyHint(controller), Modifier.weight(1f))
                    if (!presentation) {
                        Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                            AnalysisPanel(state.analysis, state.isAnalyzing)
                        }
                    }
                }

                (speechError ?: state.error)?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }

                MicBar(
                    controller = controller,
                    isListening = isListening,
                    spokenLanguage = spokenLanguage,
                    languagePair = languagePair,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MicBar(controller: LiveController, isListening: Boolean, spokenLanguage: Language?, languagePair: LanguagePair) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                        label = { Text("Auto") },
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
        MicButton(isListening = isListening, onClick = controller::toggleMic)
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
                if (info.addresses.isNotEmpty()) {
                    SelectionContainer {
                        Text(
                            "Join from another device: " + info.addresses.joinToString("  ·  "),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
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
    LiveMode.HOST -> "Waiting for speech… Other devices can join with the address above."
    LiveMode.JOIN -> "Captions from the session will appear here. Tap the mic to speak too."
    LiveMode.MEETING_HOST -> "Share the meeting code or link above. Everyone's speech is translated here and sent to all."
    LiveMode.MEETING_JOIN -> "Captions from the meeting will appear here. Tap the mic to speak too."
    LiveMode.SOLO -> "Choose your languages, tap the microphone and start speaking."
}

/** Picking the same language on both sides swaps the pair instead of creating an invalid one. */
private fun LanguagePair.fixed(previous: LanguagePair): LanguagePair =
    if (first == second) LanguagePair(previous.second, previous.first) else this
