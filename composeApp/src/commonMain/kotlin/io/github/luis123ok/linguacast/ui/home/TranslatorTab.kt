package io.github.luis123ok.linguacast.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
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
 * Translator tab: choose language A (mine) and B (the other person's), then one of two modes —
 * real-time translation, or a turn-by-turn conversation on a split screen.
 */
@Composable
fun TranslatorTab(
    pair: LanguagePair,
    hasApiKey: Boolean,
    onPairChange: (LanguagePair) -> Unit,
    onRealTime: () -> Unit,
    onTurnByTurn: () -> Unit,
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

    SectionTitle("Choose a mode")
    ModeCard(
        Icons.Filled.RecordVoiceOver,
        "Real-time translation",
        "For a quick conversation: tap once, talk, and the other person answers right away. Captions and live analysis.",
        onRealTime,
        enabled = hasApiKey,
        container = MaterialTheme.colorScheme.primaryContainer,
    )
    ModeCard(
        Icons.Filled.Forum,
        "Turn-by-turn conversation",
        "Phone on the table, one half per person. Each one speaks in turn and every translation is read aloud.",
        onTurnByTurn,
        enabled = hasApiKey,
    )
    Text(
        "Inside each mode, the ? button shows a guided tour of every control.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.outline,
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
