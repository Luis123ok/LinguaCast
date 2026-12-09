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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
data class MeetingEntry(
    val code: String,
    val title: String,
    val name: String,
    val language: Language,
    /** Enter with the microphone on (off by default, like video-call apps). */
    val micOn: Boolean = false,
    /** Read the translations of what others say aloud. */
    val readAloud: Boolean = false,
)

/**
 * The "green room" before a meeting, like in video-call apps: preview of how others will see you with
 * microphone and camera switches, meeting name (host) or code (guest), your name and your language.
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
    initialReadAloud: Boolean,
    hasMicrophone: () -> Boolean,
    requestMicrophone: ((Boolean) -> Unit) -> Unit,
    onBack: () -> Unit,
    onEnter: (MeetingEntry) -> Unit,
) {
    var title by remember { mutableStateOf(initialTitle) }
    var codeInput by remember { mutableStateOf(initialCode) }
    var name by remember { mutableStateOf(initialName) }
    var language by remember { mutableStateOf(initialLanguage) }
    var micOn by remember { mutableStateOf(false) }
    var micDenied by remember { mutableStateOf(false) }
    var cameraNotice by remember { mutableStateOf(false) }
    var readAloud by remember { mutableStateOf(initialReadAloud) }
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
    val missing = when {
        code == null -> if (codeInput.isBlank()) "Enter the meeting code or link" else "Check the meeting code"
        name.isBlank() -> "Enter your name"
        waiting -> "The room isn't open yet"
        else -> null
    }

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
                // Preview of my tile, as the others will see it, with the microphone and camera switches.
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MeetingColors.Background).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ParticipantTile(
                        name = name.ifBlank { "?" },
                        language = language,
                        isHost = isHost,
                        isMe = true,
                        speaking = false,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        LobbyToggle(
                            on = micOn,
                            onIcon = Icons.Filled.Mic,
                            offIcon = Icons.Filled.MicOff,
                            description = if (micOn) "Microphone on" else "Microphone off",
                        ) {
                            if (micOn) {
                                micOn = false
                            } else if (hasMicrophone()) {
                                micOn = true
                            } else {
                                requestMicrophone { granted ->
                                    micOn = granted
                                    micDenied = !granted
                                }
                            }
                        }
                        LobbyToggle(
                            on = false,
                            onIcon = Icons.Filled.Videocam,
                            offIcon = Icons.Filled.VideocamOff,
                            description = "Camera off",
                        ) { cameraNotice = true }
                    }
                    Text(
                        when {
                            micDenied -> "Microphone permission was denied. Allow it in the system settings to speak."
                            cameraNotice -> "Video is coming in the next update. For now people see your name and initial."
                            micOn -> "You will join with your microphone on."
                            else -> "You will join muted. You can turn the microphone on inside the meeting."
                        },
                        color = MeetingColors.Muted,
                        style = MaterialTheme.typography.bodySmall,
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

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Read translations aloud", fontWeight = FontWeight.SemiBold)
                        Text(
                            "A voice reads what others say, in your language.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                    Switch(checked = readAloud, onCheckedChange = { readAloud = it })
                }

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
                    onClick = { onEnter(MeetingEntry(code!!, title.trim(), name.trim(), language, micOn, readAloud)) },
                    enabled = missing == null,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text(if (isHost) "Start meeting" else "Join now", style = MaterialTheme.typography.titleMedium)
                }
                missing?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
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
private fun LobbyToggle(on: Boolean, onIcon: ImageVector, offIcon: ImageVector, description: String, onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick,
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (on) MeetingColors.Control else MeetingColors.Danger,
            contentColor = Color.White,
        ),
        modifier = Modifier.size(56.dp),
    ) {
        Icon(if (on) onIcon else offIcon, contentDescription = description)
    }
}

private const val MAX_NAME = 30
