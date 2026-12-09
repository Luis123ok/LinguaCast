package io.github.luis123ok.linguacast.ui.meeting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.luis123ok.linguacast.currentTimeMillis
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.ScheduledMeeting
import io.github.luis123ok.linguacast.session.MeetingLink
import io.github.luis123ok.linguacast.session.RoomCode
import io.github.luis123ok.linguacast.ui.components.LanguageDropdown
import io.github.luis123ok.linguacast.util.TimeFormat
import kotlinx.coroutines.delay

/** What the user filled in before entering a meeting. */
data class MeetingEntry(val code: String, val title: String, val name: String, val language: Language)

/**
 * The "green room" before a meeting, like in video-call apps: preview of how others will see you,
 * meeting name (host) or code (guest), your name, your language and the microphone permission.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeetingSetupScreen(
    isHost: Boolean,
    initialCode: String,
    initialTitle: String,
    /** Start time of a scheduled meeting: the room opens a few minutes before it. */
    scheduledStart: Long?,
    initialName: String,
    initialLanguage: Language,
    hasMicrophone: () -> Boolean,
    requestMicrophone: ((Boolean) -> Unit) -> Unit,
    onBack: () -> Unit,
    onEnter: (MeetingEntry) -> Unit,
) {
    var title by remember { mutableStateOf(initialTitle) }
    var codeInput by remember { mutableStateOf(initialCode) }
    var name by remember { mutableStateOf(initialName) }
    var language by remember { mutableStateOf(initialLanguage) }
    var micGranted by remember { mutableStateOf(hasMicrophone()) }
    var micDenied by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(currentTimeMillis()) }

    // Ticks once a second, for the countdown of scheduled meetings.
    LaunchedEffect(Unit) {
        while (true) {
            now = currentTimeMillis()
            delay(1_000)
        }
    }

    val link = if (isHost) null else MeetingLink.parse(codeInput)
    val opensAt = scheduledStart ?: link?.startMillis
    val waiting = opensAt != null && now < opensAt - ScheduledMeeting.EARLY_ENTRY_MILLIS
    val code = if (isHost) initialCode else link?.code
    val canEnter = name.isNotBlank() && code != null && micGranted && !waiting

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isHost) "New meeting" else "Join a meeting") },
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
                // Preview of my tile, as the others will see it.
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MeetingColors.Background).padding(16.dp)) {
                    ParticipantTile(
                        name = name.ifBlank { "?" },
                        language = language,
                        isHost = isHost,
                        isMe = true,
                        speaking = false,
                    )
                }

                if (isHost) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Meeting name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Meeting code: ${RoomCode.format(initialCode)}", style = MaterialTheme.typography.labelLarge)
                } else {
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it },
                        label = { Text("Meeting code or link") },
                        placeholder = { Text("K7Q-M2X") },
                        singleLine = true,
                        isError = codeInput.isNotBlank() && link == null,
                        supportingText = { if (codeInput.isNotBlank() && link == null) Text("That doesn't look like a meeting code") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    link?.title?.takeIf { it.isNotBlank() }?.let { Text("Meeting: $it", fontWeight = FontWeight.SemiBold) }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(MAX_NAME) },
                    label = { Text("Your name") },
                    supportingText = { Text("This is how others will see you in the meeting") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Your language", style = MaterialTheme.typography.labelLarge)
                LanguageDropdown(selected = language, onSelect = { language = it })
                Text(
                    "You speak in this language and everything said or written in the meeting is translated into it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )

                MicrophoneCard(
                    granted = micGranted,
                    denied = micDenied,
                    onAllow = {
                        requestMicrophone { granted ->
                            micGranted = granted
                            micDenied = !granted
                        }
                    },
                )

                if (waiting && opensAt != null) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Schedule, contentDescription = null)
                            Column(Modifier.padding(start = 12.dp)) {
                                Text(TimeFormat.countdown(opensAt, now), fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Scheduled for ${TimeFormat.dateTime(opensAt)}. The room opens 5 minutes before.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { onEnter(MeetingEntry(code!!, title.trim(), name.trim(), language)) },
                    enabled = canEnter,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text(if (isHost) "Start meeting" else "Join now", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "Anyone with the code can join. Translation runs on the host's device, so guests don't need an API key.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

@Composable
private fun MicrophoneCard(granted: Boolean, denied: Boolean, onAllow: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (granted) Icons.Filled.CheckCircle else Icons.Filled.Mic,
                contentDescription = null,
                tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(if (granted) "Microphone ready" else "Microphone access needed", fontWeight = FontWeight.SemiBold)
                Text(
                    when {
                        granted -> "You can start muted and turn it on inside the meeting."
                        denied -> "Permission was denied. Allow the microphone in the system settings and try again."
                        else -> "LinguaCast needs your microphone to translate what you say."
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (!granted) FilledTonalButton(onClick = onAllow) { Text("Allow") }
        }
    }
}

private const val MAX_NAME = 30
