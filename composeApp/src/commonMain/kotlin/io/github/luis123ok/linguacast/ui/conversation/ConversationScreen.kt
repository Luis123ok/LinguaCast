package io.github.luis123ok.linguacast.ui.conversation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.TranscriptState
import io.github.luis123ok.linguacast.ui.components.LanguageDropdown
import io.github.luis123ok.linguacast.ui.components.MicButton
import io.github.luis123ok.linguacast.ui.components.TutorialOverlay
import io.github.luis123ok.linguacast.ui.components.TutorialStep
import io.github.luis123ok.linguacast.ui.components.rememberTutorialState
import io.github.luis123ok.linguacast.ui.components.tutorialTarget

/**
 * Face-to-face mode. Put the phone flat on a table between two people:
 * the top half is rotated 180° so the person across the table can read it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationScreen(
    controller: ConversationController,
    flipByDefault: Boolean,
    onBack: () -> Unit,
    showTutorial: Boolean = false,
    onTutorialSeen: () -> Unit = {},
) {
    val state by controller.backend.state.collectAsState()
    val languages by controller.languages.collectAsState()
    val activeSide by controller.activeSide.collectAsState()
    val isListening by controller.speech.isListening.collectAsState()
    val speechError by controller.speechError.collectAsState()
    val readAloud by controller.readAloud.collectAsState()
    var flipped by remember { mutableStateOf(flipByDefault) }
    val tutorial = rememberTutorialState(TurnsTutorial, showAtStart = showTutorial)

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Turn-by-turn conversation") },
                    navigationIcon = {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    },
                    actions = {
                        IconButton(onClick = tutorial::start) {
                            Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "How to use this screen")
                        }
                        IconToggleButton(
                            checked = readAloud,
                            onCheckedChange = { controller.toggleReadAloud() },
                            modifier = Modifier.tutorialTarget(tutorial, "voice"),
                        ) {
                            Icon(
                                if (readAloud) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = if (readAloud) "Read aloud is on" else "Read aloud is off",
                            )
                        }
                        IconButton(onClick = { flipped = !flipped }, modifier = Modifier.tutorialTarget(tutorial, "flip")) {
                            Icon(Icons.Filled.ScreenRotation, contentDescription = "Flip top half")
                        }
                        IconButton(onClick = controller::swapLanguages) {
                            Icon(Icons.Filled.SwapVert, contentDescription = "Swap languages")
                        }
                        IconButton(onClick = controller::clear) { Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear") }
                    },
                )
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                HalfPanel(
                    side = Side.FAR,
                    language = languages.getValue(Side.FAR),
                    state = state,
                    listening = isListening && activeSide == Side.FAR,
                    onMic = { controller.toggleMic(Side.FAR) },
                    onChangeLanguage = { controller.setLanguage(Side.FAR, it) },
                    background = MaterialTheme.colorScheme.secondaryContainer,
                    micModifier = Modifier.tutorialTarget(tutorial, "farMic"),
                    modifier = Modifier
                        .weight(1f)
                        .then(if (flipped) Modifier.rotate(180f) else Modifier)
                        .tutorialTarget(tutorial, "farText"),
                )
                HorizontalDivider(thickness = 2.dp)
                HalfPanel(
                    side = Side.NEAR,
                    language = languages.getValue(Side.NEAR),
                    state = state,
                    listening = isListening && activeSide == Side.NEAR,
                    onMic = { controller.toggleMic(Side.NEAR) },
                    onChangeLanguage = { controller.setLanguage(Side.NEAR, it) },
                    background = MaterialTheme.colorScheme.primaryContainer,
                    micModifier = Modifier.tutorialTarget(tutorial, "nearMic"),
                    modifier = Modifier.weight(1f),
                )
                (speechError ?: state.error)?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(8.dp))
                }
            }
        }
        TutorialOverlay(tutorial, onFinished = onTutorialSeen)
    }
}

/** Guided tour of the turn-by-turn conversation: each step circles one control. */
private val TurnsTutorial = listOf(
    TutorialStep("nearMic", "Your turn", "Tap your microphone and speak in your language. Tap again (or just pause) when you finish."),
    TutorialStep(
        "farText",
        "The other person reads it",
        "Your words appear translated on this half, facing the person across the table — and the voice reads them aloud.",
    ),
    TutorialStep("farMic", "Their turn", "Now the other person taps this microphone and answers in their own language."),
    TutorialStep("voice", "Voice", "Turn the spoken translation on or off."),
    TutorialStep("flip", "Side by side?", "If you sit next to each other, flip the top half so it isn't upside down."),
)

/** One person's half: shows what the OTHER person said, translated into this person's language. */
@Composable
private fun HalfPanel(
    side: Side,
    language: Language,
    state: TranscriptState,
    listening: Boolean,
    onMic: () -> Unit,
    onChangeLanguage: (Language) -> Unit,
    background: Color,
    modifier: Modifier = Modifier,
    micModifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val lines = state.segments.takeLast(MAX_LINES)
    val partial = state.partials[side.name]

    LaunchedEffect(lines.size, lines.lastOrNull()?.translation) {
        if (lines.isNotEmpty()) listState.animateScrollToItem(lines.size - 1)
    }

    Box(modifier.fillMaxWidth().background(background).padding(16.dp)) {
        Column(Modifier.fillMaxSize()) {
            // Each person picks their own language.
            LanguageDropdown(selected = language, onSelect = onChangeLanguage)
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(lines, key = { it.id }) { segment ->
                    val mine = segment.speaker == side.name
                    if (mine) {
                        // What I said, small: so I can check it was understood.
                        Text(
                            "${language.youLabel}: ${segment.original}",
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            segment.translation ?: "…",
                            fontSize = 26.sp,
                            lineHeight = 31.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            partial?.let {
                Text(it, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.outline)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                MicButton(isListening = listening, onClick = onMic, size = 64.dp, modifier = micModifier)
                Text(
                    if (listening) language.listeningLabel else language.tapToSpeakLabel,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

private const val MAX_LINES = 30
