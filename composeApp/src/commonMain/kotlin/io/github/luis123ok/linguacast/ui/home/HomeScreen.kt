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
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    platformName: String,
    hasApiKey: Boolean,
    canHost: Boolean,
    lastHostAddress: String,
    onSolo: () -> Unit,
    onConversation: () -> Unit,
    onHost: () -> Unit,
    onJoin: (address: String) -> Unit,
    onDemo: () -> Unit,
    onSettings: () -> Unit,
) {
    var address by remember { mutableStateOf(lastHostAddress) }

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
                    "Real-time Spanish ↔ English voice translation with live AI analysis.",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "Running on $platformName · built with Kotlin Multiplatform",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )

                if (!hasApiKey) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                        Row(
                            Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null)
                            Column(Modifier.weight(1f)) {
                                Text("Add your free Gemini API key", fontWeight = FontWeight.SemiBold)
                                Text("Needed for real translation. Demo mode works without it.", style = MaterialTheme.typography.bodySmall)
                            }
                            Button(onClick = onSettings) { Text("Add key") }
                        }
                    }
                }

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
                if (canHost) {
                    ModeCard(
                        Icons.Filled.Cast,
                        "Host Live Captions",
                        "Show subtitles on this screen while phones and browsers in the room join and speak.",
                        onHost,
                    )
                }

                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Join Live Captions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            "Connect to LinguaCast Desktop on the same Wi-Fi. Use the address shown on the host screen.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = address,
                                onValueChange = { address = it },
                                label = { Text("Host address") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(onClick = { onJoin(address) }, enabled = address.isNotBlank()) { Text("Join") }
                        }
                    }
                }

                ModeCard(Icons.Filled.PlayCircle, "Try the Demo", "A scripted conversation — no API key or microphone needed.", onDemo)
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
