package io.github.luis123ok.linguacast.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.luis123ok.linguacast.session.RoomCode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    platformName: String,
    hasApiKey: Boolean,
    meetingsAvailable: Boolean,
    canHostLocally: Boolean,
    lastHostAddress: String,
    onStartMeeting: () -> Unit,
    onJoinMeeting: (code: String) -> Unit,
    onSolo: () -> Unit,
    onConversation: () -> Unit,
    onHostLocally: () -> Unit,
    onJoinLocally: (address: String) -> Unit,
    onDemo: () -> Unit,
    onSettings: () -> Unit,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("LinguaCast", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, contentDescription = "Settings") }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 720.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Real-time voice translation between 10 languages, with live AI analysis.",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "Running on $platformName · built with Kotlin Multiplatform",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )

                if (!hasApiKey) ApiKeyCard(onSettings)

                MeetingCard(meetingsAvailable, hasApiKey, onStartMeeting, onJoinMeeting)

                ModeCard(
                    Icons.Filled.RecordVoiceOver,
                    "Live Translator",
                    "Speak and watch captions, translation and live analysis appear.",
                    onSolo,
                )
                ModeCard(
                    Icons.Filled.Forum,
                    "Face-to-Face",
                    "Split screen for two people at a table, each in their own language.",
                    onConversation,
                )
                ModeCard(Icons.Filled.PlayCircle, "Try the Demo", "A scripted conversation — no API key or microphone needed.", onDemo)

                LocalNetworkCard(canHostLocally, lastHostAddress, onHostLocally, onJoinLocally)
            }
        }
    }
}

@Composable
private fun ApiKeyCard(onSettings: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Filled.Key, contentDescription = null)
            Column(Modifier.weight(1f)) {
                Text("Add your free Gemini API key", fontWeight = FontWeight.SemiBold)
                Text(
                    "Needed to translate or host a meeting. Joining a meeting and the demo work without it.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            OutlinedButton(onClick = onSettings) { Text("Add key") }
        }
    }
}

/** Google-Meet-like online meetings: start one and share the code/link, or join with a code. */
@Composable
private fun MeetingCard(available: Boolean, hasApiKey: Boolean, onStart: () -> Unit, onJoin: (String) -> Unit) {
    var code by remember { mutableStateOf("") }
    val parsed = RoomCode.parse(code)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(32.dp))
                Column {
                    Text("Meeting", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Translated captions for everyone, from any network — like a video call, but for languages.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            if (!available) {
                Text(
                    "Online meetings are not configured in this build.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                return@Column
            }
            Button(onClick = onStart, enabled = hasApiKey, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.VideoCall, contentDescription = null)
                Text("  Start a new meeting")
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Meeting code or link") },
                    placeholder = { Text("K7Q-M2X") },
                    singleLine = true,
                    isError = code.isNotBlank() && parsed == null,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = { parsed?.let(onJoin) }, enabled = parsed != null) { Text("Join") }
            }
        }
    }
}

/** Advanced: the original same-Wi-Fi mode (Desktop hosts a WebSocket server, no internet relay). */
@Composable
private fun LocalNetworkCard(canHost: Boolean, lastHostAddress: String, onHost: () -> Unit, onJoin: (String) -> Unit) {
    var address by remember { mutableStateOf(lastHostAddress) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Filled.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Same Wi-Fi, no internet (advanced)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            if (canHost) {
                OutlinedButton(onClick = onHost) {
                    Icon(Icons.Filled.Cast, contentDescription = null)
                    Text("  Host on this computer")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Desktop host address") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(onClick = { onJoin(address) }, enabled = address.isNotBlank()) { Text("Join") }
            }
        }
    }
}

@Composable
private fun ModeCard(icon: ImageVector, title: String, description: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
