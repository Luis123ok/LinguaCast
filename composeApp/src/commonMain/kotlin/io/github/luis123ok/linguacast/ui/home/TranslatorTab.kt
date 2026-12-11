package io.github.luis123ok.linguacast.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.LanguagePair
import io.github.luis123ok.linguacast.speech.LanguageIdentifier
import io.github.luis123ok.linguacast.ui.components.LanguageDropdown
import kotlinx.coroutines.CoroutineScope

/**
 * Translator tab: languages A (mine) and B (the other person's), with a button that identifies B by
 * listening; then the two modes as plain action buttons, and a third button that explains how both work.
 */
@Composable
fun TranslatorTab(
    pair: LanguagePair,
    hasApiKey: Boolean,
    onPairChange: (LanguagePair) -> Unit,
    createIdentifier: (CoroutineScope) -> LanguageIdentifier,
    onRealTime: () -> Unit,
    onTurnByTurn: () -> Unit,
    onHowItWorks: () -> Unit,
    onSaveApiKey: (String) -> Unit,
) {
    var identifying by remember { mutableStateOf(false) }

    if (!hasApiKey) ApiKeyCard(onSaveApiKey)

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LanguageRow("A · The language you speak", pair.first) { onPairChange(fixed(LanguagePair(it, pair.second), pair)) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { identifying = true }, enabled = hasApiKey, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Hearing, contentDescription = null)
                    Text("  Identify the other person's language")
                }
                IconButton(onClick = { onPairChange(LanguagePair(pair.second, pair.first)) }) {
                    Icon(Icons.Filled.SwapVert, contentDescription = "Swap languages")
                }
            }
            LanguageRow("B · The other person's language", pair.second) { onPairChange(fixed(LanguagePair(pair.first, it), pair)) }
        }
    }

    ModeButton(Icons.Filled.RecordVoiceOver, "Real-time translation", primary = true, enabled = hasApiKey, onClick = onRealTime)
    ModeButton(Icons.Filled.Forum, "Turn-by-turn conversation", primary = false, enabled = hasApiKey, onClick = onTurnByTurn)
    OutlinedButton(onClick = onHowItWorks, modifier = Modifier.fillMaxWidth().height(56.dp)) {
        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null)
        Text("  How do both modes work?")
    }

    if (identifying) {
        IdentifyLanguageDialog(
            pair = pair,
            createIdentifier = createIdentifier,
            onUse = { language ->
                identifying = false
                onPairChange(fixed(LanguagePair(pair.first, language), pair))
            },
            onDismiss = { identifying = false },
        )
    }
}

@Composable
private fun ModeButton(icon: ImageVector, label: String, primary: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val modifier = Modifier.fillMaxWidth().height(64.dp)
    val content: @Composable () -> Unit = {
        Icon(icon, contentDescription = null, modifier = Modifier.size(26.dp))
        Text("  $label", style = MaterialTheme.typography.titleMedium)
    }
    if (primary) {
        Button(onClick = onClick, enabled = enabled, modifier = modifier) { content() }
    } else {
        FilledTonalButton(onClick = onClick, enabled = enabled, modifier = modifier) { content() }
    }
}

/** Listens to one sentence from the other person and proposes its language for B. */
@Composable
private fun IdentifyLanguageDialog(
    pair: LanguagePair,
    createIdentifier: (CoroutineScope) -> LanguageIdentifier,
    onUse: (Language) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val identifier = remember { createIdentifier(scope) }
    DisposableEffect(identifier) { onDispose { identifier.release() } }
    val level by identifier.level.collectAsState()
    var attempt by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<LanguageIdentifier.Result?>(null) }

    LaunchedEffect(attempt) {
        result = null
        result = identifier.identify(pair)
    }

    val detected = (result as? LanguageIdentifier.Result.Detected)?.language
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Identify language") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (val current = result) {
                    null -> {
                        Text("Ask the other person to say a sentence in their language…")
                        LinearProgressIndicator(progress = { level.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    }
                    is LanguageIdentifier.Result.Detected -> {
                        Text("It sounds like:")
                        Text(
                            "${current.language.badge} · ${current.language.displayName} (${current.language.englishName})",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        if (current.language == pair.first) {
                            Text(
                                "That's your language (A). Using it as B will swap A and B.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    is LanguageIdentifier.Result.Failed -> Text(current.message, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            if (detected != null) {
                Button(onClick = { onUse(detected) }) { Text("Use as language B") }
            } else if (result != null) {
                Button(onClick = { attempt++ }) { Text("Try again") }
            }
        },
        dismissButton = {
            Row {
                if (detected != null) TextButton(onClick = { attempt++ }) { Text("Try again") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@Composable
private fun LanguageRow(label: String, selected: Language, onSelect: (Language) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        LanguageDropdown(selected = selected, onSelect = onSelect)
    }
}

/** Picking the same language on both sides swaps the pair instead of creating an invalid one. */
private fun fixed(pair: LanguagePair, previous: LanguagePair): LanguagePair =
    if (pair.first == pair.second) LanguagePair(previous.second, previous.first) else pair
