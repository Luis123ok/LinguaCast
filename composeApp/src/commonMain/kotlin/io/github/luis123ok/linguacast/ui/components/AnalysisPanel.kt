package io.github.luis123ok.linguacast.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.SentimentNeutral
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.luis123ok.linguacast.model.Analysis
import io.github.luis123ok.linguacast.model.Sentiment

/** "What is this conversation about, and how does it feel?" — refreshed every few lines. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalysisPanel(
    analysis: Analysis?,
    isAnalyzing: Boolean,
    modifier: Modifier = Modifier,
) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Live analysis", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            AnimatedVisibility(isAnalyzing) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            if (analysis == null) {
                Text(
                    "A summary, the key ideas and the tone of the conversation will appear here as people talk.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = {},
                    label = { Text(analysis.sentiment.label) },
                    leadingIcon = { Icon(analysis.sentiment.icon(), contentDescription = null) },
                )
                AssistChip(onClick = {}, label = { Text(if (analysis.formal) "Formal" else "Informal") })
            }
            Text("Summary", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(analysis.summary, style = MaterialTheme.typography.bodyLarge)
            if (analysis.keyPoints.isNotEmpty()) {
                Text("Key ideas", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    analysis.keyPoints.forEach { SuggestionChip(onClick = {}, label = { Text(it) }) }
                }
            }
        }
    }
}

private fun Sentiment.icon(): ImageVector = when (this) {
    Sentiment.POSITIVE -> Icons.Filled.SentimentSatisfied
    Sentiment.NEUTRAL -> Icons.Filled.SentimentNeutral
    Sentiment.NEGATIVE -> Icons.Filled.SentimentDissatisfied
}
