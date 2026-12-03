package io.github.luis123ok.linguacast.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.luis123ok.linguacast.model.Segment
import io.github.luis123ok.linguacast.model.TranscriptState

/** Scrolling list of captions: original speech (small) + translation (big), like live subtitles. */
@Composable
fun CaptionList(
    state: TranscriptState,
    presentation: Boolean,
    emptyHint: String,
    modifier: Modifier = Modifier,
    onSpeak: ((Segment) -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    val itemCount = state.segments.size + state.partials.size

    LaunchedEffect(itemCount, state.segments.lastOrNull()?.translation) {
        if (itemCount > 0) listState.animateScrollToItem(itemCount - 1)
    }

    if (itemCount == 0) {
        Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(emptyHint, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(state.segments, key = { it.id }) { segment ->
            CaptionCard(segment, presentation, onSpeak)
        }
        items(state.partials.entries.toList(), key = { "partial-${it.key}" }) { (speaker, text) ->
            PartialCaption(speaker, text, presentation)
        }
    }
}

@Composable
private fun CaptionCard(segment: Segment, presentation: Boolean, onSpeak: ((Segment) -> Unit)?) {
    val originalSize: TextUnit = if (presentation) 22.sp else 15.sp
    val translationSize: TextUnit = if (presentation) 38.sp else 21.sp

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    segment.speaker,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                segment.language?.let { source ->
                    val arrow = segment.target?.let { " › ${it.badge}" }.orEmpty()
                    Text(source.badge + arrow, style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.weight(1f))
                if (onSpeak != null && segment.translation != null) {
                    IconButton(onClick = { onSpeak(segment) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Read translation aloud")
                    }
                }
            }
            Text(segment.original, fontSize = originalSize, color = MaterialTheme.colorScheme.onSurfaceVariant)
            when {
                segment.isPending -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text("Translating…", color = MaterialTheme.colorScheme.outline)
                }
                segment.failed -> Text("Translation failed", color = MaterialTheme.colorScheme.error)
                else -> Text(
                    segment.translation.orEmpty(),
                    fontSize = translationSize,
                    lineHeight = translationSize * 1.2f,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun PartialCaption(speaker: String, text: String, presentation: Boolean) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
        Text("$speaker · speaking…", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
        Text(
            text,
            fontSize = if (presentation) 26.sp else 17.sp,
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}
