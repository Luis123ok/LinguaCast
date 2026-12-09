package io.github.luis123ok.linguacast.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.LanguagePair
import io.github.luis123ok.linguacast.ui.components.LanguageDropdown

/**
 * Translator tab: choose language A (mine) and B (the other person's), then one of two ways to talk —
 * both at the same time on a split screen, or taking turns with captions and live analysis.
 */
@Composable
fun TranslatorTab(
    pair: LanguagePair,
    hasApiKey: Boolean,
    onPairChange: (LanguagePair) -> Unit,
    onRealTime: () -> Unit,
    onTurnByTurn: () -> Unit,
    onDemo: () -> Unit,
    onSettings: () -> Unit,
) {
    Text(
        "Translate a conversation between two people on this device.",
        style = MaterialTheme.typography.titleMedium,
    )
    if (!hasApiKey) ApiKeyCard(onSettings)

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LanguageRow("A · The language you speak", pair.first) { onPairChange(fixed(LanguagePair(it, pair.second), pair)) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Translating ${pair.first.englishName} – ${pair.second.englishName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onPairChange(LanguagePair(pair.second, pair.first)) }) {
                    Icon(Icons.Filled.SwapVert, contentDescription = "Swap languages")
                }
            }
            LanguageRow("B · The other person's language", pair.second) { onPairChange(fixed(LanguagePair(pair.first, it), pair)) }
        }
    }

    SectionTitle("How do you want to talk?")
    ModeCard(
        Icons.Filled.Forum,
        "Real-time conversation",
        "Both people talk freely at the same time. The screen splits in two, each half facing one person in their language.",
        onRealTime,
        enabled = hasApiKey,
        container = MaterialTheme.colorScheme.primaryContainer,
    )
    ModeCard(
        Icons.Filled.RecordVoiceOver,
        "Turn-by-turn translation",
        "Take turns speaking. Captions, the voice reading each translation and the live analysis follow along.",
        onTurnByTurn,
        enabled = hasApiKey,
    )
    ModeCard(Icons.Filled.PlayCircle, "Try the demo", "See a Spanish – English conversation without a key or microphone.", onDemo)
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
