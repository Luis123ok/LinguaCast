package io.github.luis123ok.linguacast.ui.meeting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import io.github.luis123ok.linguacast.session.RoomCode
import io.github.luis123ok.linguacast.util.TimeFormat

/**
 * Plans a meeting for later: title, date, time and length. The code is created now, so the link can be
 * shared and added to a calendar right away; the room opens a few minutes before the start time.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScheduleMeetingScreen(onBack: () -> Unit, onScheduled: (ScheduledMeeting) -> Unit) {
    val initial = remember { TimeFormat.toLocal(nextHalfHour(currentTimeMillis())) }
    var title by remember { mutableStateOf("") }
    var year by remember { mutableIntStateOf(initial.year) }
    var month by remember { mutableIntStateOf(initial.month) }
    var day by remember { mutableIntStateOf(initial.day) }
    var hour by remember { mutableIntStateOf(initial.hour) }
    var minute by remember { mutableIntStateOf(initial.minute) }
    var duration by remember { mutableIntStateOf(60) }
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }
    var created by remember { mutableStateOf<ScheduledMeeting?>(null) }

    val start = TimeFormat.fromLocal(year, month, day, hour, minute)
    val inPast = start < currentTimeMillis()
    val startParts = TimeFormat.toLocal(start)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Schedule a meeting") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val meeting = created
                if (meeting != null) {
                    ScheduledConfirmation(meeting, onDone = { onScheduled(meeting) })
                    return@Column
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Meeting name") },
                    placeholder = { Text("Weekly sync with the Lima team") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("When", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { pickingDate = true }) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                        Text(" ${TimeFormat.date(startParts)}")
                    }
                    OutlinedButton(onClick = { pickingTime = true }) {
                        Icon(Icons.Filled.AccessTime, contentDescription = null)
                        Text(" ${TimeFormat.time(startParts)}")
                    }
                }
                if (inPast) Text("Pick a time in the future.", color = MaterialTheme.colorScheme.error)

                Text("Duration", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 60, 90, 120).forEach { minutes ->
                        FilterChip(
                            selected = duration == minutes,
                            onClick = { duration = minutes },
                            label = { Text(if (minutes < 60) "$minutes min" else "${minutes / 60.0} h".replace(".0", "")) },
                        )
                    }
                }

                Button(
                    onClick = {
                        created = ScheduledMeeting(
                            code = RoomCode.generate(),
                            title = title.trim().ifBlank { "LinguaCast meeting" },
                            startMillis = start,
                            durationMinutes = duration,
                        )
                    },
                    enabled = !inPast,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text("Create link", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "The meeting gets its code now. Share the link: whoever opens it sees a countdown, and the room " +
                        "opens 5 minutes before the start. As the organizer, start it from the Meetings tab.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }

    if (pickingDate) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = TimeFormat.utcDateMillis(year, month, day))
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let {
                        val picked = TimeFormat.toUtc(it)
                        year = picked.year
                        month = picked.month
                        day = picked.day
                    }
                    pickingDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingDate = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = dateState)
        }
    }

    if (pickingTime) {
        val timeState = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            title = { Text("Start time") },
            text = { TimeInput(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    hour = timeState.hour
                    minute = timeState.minute
                    pickingTime = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingTime = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ScheduledConfirmation(meeting: ScheduledMeeting, onDone: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    var copied by remember { mutableStateOf(false) }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.EventAvailable, contentDescription = null)
                Text("  Meeting scheduled", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Text(meeting.title, fontWeight = FontWeight.SemiBold)
            Text("${TimeFormat.dateTime(meeting.startMillis)} · ${meeting.durationMinutes} min")
            Text("Code: ${meeting.formattedCode}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            SelectionContainer { Text(meeting.link, style = MaterialTheme.typography.bodySmall) }
        }
    }
    FilledTonalButton(
        onClick = {
            clipboard.setText(AnnotatedString(meeting.link))
            copied = true
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Filled.ContentCopy, contentDescription = null)
        Text(if (copied) "  Link copied" else "  Copy invitation link")
    }
    OutlinedButton(onClick = { uriHandler.openUri(meeting.googleCalendarUrl) }, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.CalendarMonth, contentDescription = null)
        Text("  Add to Google Calendar")
    }
    Button(onClick = onDone, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Done") }
}

/** Next round half hour, at least 30 minutes from now. */
private fun nextHalfHour(now: Long): Long {
    val halfHour = 30 * 60_000L
    return (now / halfHour + 2) * halfHour
}
