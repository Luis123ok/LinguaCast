package io.github.luis123ok.linguacast.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.LanguagePair
import io.github.luis123ok.linguacast.ui.components.LanguageDropdown

/**
 * Translator tab: choose language A (mine) and B (the other person's), then one of two ways to talk,
 * each with a short illustrated tutorial: face to face on a split screen, or taking turns.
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

    SectionTitle("1 · Real-time conversation")
    Tutorial(
        picture = { ConversationIllustration() },
        steps = listOf(
            "Put the phone flat on the table, between both people.",
            "Each person taps the microphone on their own half and speaks in their language.",
            "The translation appears on the other half, facing the other person, and is read aloud.",
        ),
        action = "Start conversation",
        enabled = hasApiKey,
        onStart = onRealTime,
    )

    SectionTitle("2 · Turn-by-turn translation")
    Tutorial(
        picture = { TurnsIllustration() },
        steps = listOf(
            "Tap the microphone and speak. LinguaCast notices when you stop talking.",
            "The other person answers in their language: it is detected automatically.",
            "Read the captions, listen to the voice and follow the live summary.",
        ),
        action = "Start turn-by-turn",
        enabled = hasApiKey,
        onStart = onTurnByTurn,
    )
}

@Composable
private fun Tutorial(picture: @Composable () -> Unit, steps: List<String>, action: String, enabled: Boolean, onStart: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            picture()
            steps.forEachIndexed { index, step ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier.size(26.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${index + 1}", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                    }
                    Text(step, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
            }
            Button(onClick = onStart, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(action) }
        }
    }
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
