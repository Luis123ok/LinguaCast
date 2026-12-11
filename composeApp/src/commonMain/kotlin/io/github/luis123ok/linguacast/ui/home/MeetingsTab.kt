package io.github.luis123ok.linguacast.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.luis123ok.linguacast.currentTimeMillis
import io.github.luis123ok.linguacast.model.ScheduledMeeting
import io.github.luis123ok.linguacast.util.TimeFormat
import kotlinx.coroutines.delay

/** Meetings tab: start a meeting now, join one, schedule one, and see the upcoming ones. */
@Composable
fun MeetingsTab(
    available: Boolean,
    hasApiKey: Boolean,
    scheduled: List<ScheduledMeeting>,
    onStart: () -> Unit,
    onJoin: () -> Unit,
    onSchedule: () -> Unit,
    onStartScheduled: (ScheduledMeeting) -> Unit,
    onRemoveScheduled: (ScheduledMeeting) -> Unit,
    onSaveApiKey: (String) -> Unit,
) {
    Text(
        "Calls where everyone speaks their own language and reads the others translated, with subtitles and chat.",
        style = MaterialTheme.typography.titleMedium,
    )
    if (!available) {
        Text("Online meetings are not configured in this build.", color = MaterialTheme.colorScheme.error)
        return
    }

    ModeCard(
        Icons.Filled.VideoCall,
        "Start a meeting",
        if (hasApiKey) "Name it, choose how you appear, and invite people with a code or a link." else "Hosting needs a Gemini API key.",
        onStart,
        enabled = hasApiKey,
        container = MaterialTheme.colorScheme.primaryContainer,
    )
    ModeCard(Icons.AutoMirrored.Filled.Login, "Join a meeting", "Enter a code or paste a link, then your name. No API key needed.", onJoin)
    ModeCard(
        Icons.Filled.EditCalendar,
        "Schedule a meeting",
        "Pick a date and time, share the link and add it to your calendar.",
        onSchedule,
        enabled = hasApiKey,
    )
    if (!hasApiKey) ApiKeyCard(onSaveApiKey)

    var now by remember { mutableLongStateOf(currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = currentTimeMillis()
        }
    }
    val upcoming = scheduled.filterNot { it.isOver(now) }
    if (upcoming.isNotEmpty()) {
        SectionTitle("Upcoming")
        upcoming.forEach { meeting ->
            ScheduledCard(
                meeting = meeting,
                now = now,
                canHost = hasApiKey,
                onStart = { onStartScheduled(meeting) },
                onRemove = { onRemoveScheduled(meeting) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduledCard(meeting: ScheduledMeeting, now: Long, canHost: Boolean, onStart: () -> Unit, onRemove: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    var copied by remember { mutableStateOf(false) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(meeting.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("${TimeFormat.dateTime(meeting.startMillis)} · ${meeting.durationMinutes} min · ${meeting.formattedCode}")
                    Text(
                        if (meeting.isOpen(now)) "Open now" else TimeFormat.countdown(meeting.startMillis, now),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                IconButton(onClick = onRemove) { Icon(Icons.Filled.Close, contentDescription = "Remove from this list") }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onStart, enabled = canHost && meeting.isOpen(now)) { Text("Start") }
                OutlinedButton(onClick = {
                    clipboard.setText(AnnotatedString(meeting.link))
                    copied = true
                }) { Text(if (copied) "Copied" else "Copy link") }
                TextButton(onClick = { uriHandler.openUri(meeting.googleCalendarUrl) }) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                    Text(" Calendar")
                }
            }
        }
    }
}
