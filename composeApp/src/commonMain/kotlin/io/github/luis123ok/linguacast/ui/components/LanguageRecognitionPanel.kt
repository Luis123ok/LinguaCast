package io.github.luis123ok.linguacast.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.TranscriptState

/**
 * "Language recognition" field: which language the AI detected in the last sentence,
 * which language it is being translated into, and how many sentences were heard in each language.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanguageRecognitionPanel(state: TranscriptState, modifier: Modifier = Modifier) {
    val recognized = state.segments.filter { it.language != null && it.translation != null }
    val last = recognized.lastOrNull()
    val isSpeaking = state.partials.values.any { it.isNotBlank() }
    val counts = recognized.groupingBy { it.language!! }.eachCount()

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Translate, contentDescription = null)
                Text("Language recognition", style = MaterialTheme.typography.labelLarge)
                if (isSpeaking) {
                    Text("· listening…", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                }
            }
            if (last == null) {
                Text(
                    "Start speaking: the detected language will appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                Text(
                    buildString {
                        append("Detected: ${last.language!!.label()}")
                        last.target?.let { append("   →   Translating into: ${it.label()}") }
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (counts.size > 1) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    counts.forEach { (language, count) ->
                        SuggestionChip(onClick = {}, label = { Text("${language.badge}: $count") })
                    }
                }
            }
        }
    }
}

private fun Language.label() = "$displayName ($badge)"
