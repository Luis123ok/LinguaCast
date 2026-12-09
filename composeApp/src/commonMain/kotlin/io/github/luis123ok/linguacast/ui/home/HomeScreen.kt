package io.github.luis123ok.linguacast.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.resources.Res
import io.github.luis123ok.linguacast.resources.app_icon
import org.jetbrains.compose.resources.painterResource

/** The three tabs of the bottom navigation bar. */
enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    TRANSLATOR("Translator", Icons.Filled.Translate),
    MEETINGS("Meetings", Icons.Filled.Groups),
}

/** App shell: top bar with settings, the selected tab, and the bottom navigation bar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    tab: MainTab,
    onTabChange: (MainTab) -> Unit,
    onSettings: () -> Unit,
    translatorTab: @Composable () -> Unit,
    meetingsTab: @Composable () -> Unit,
    homeTab: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (tab == MainTab.HOME) "LinguaCast" else tab.label, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, contentDescription = "Settings") }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = item == tab,
                        onClick = { onTabChange(item) },
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 760.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (tab) {
                    MainTab.HOME -> homeTab()
                    MainTab.TRANSLATOR -> translatorTab()
                    MainTab.MEETINGS -> meetingsTab()
                }
            }
        }
    }
}

/** Welcome tab: what LinguaCast is, how it works and where to start. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeTab(
    platformName: String,
    hasApiKey: Boolean,
    onTranslator: () -> Unit,
    onMeetings: () -> Unit,
    onDemo: () -> Unit,
    onSettings: () -> Unit,
) {
    Hero(onTranslator, onMeetings)

    if (!hasApiKey) ApiKeyCard(onSettings)

    SectionTitle("How it works")
    Step(1, "Pick your languages", "Say which language you speak and which one the other person speaks — 10 to choose from.")
    Step(2, "Just talk", "Tap the microphone. LinguaCast hears when you stop and figures out the language by itself.")
    Step(3, "Read or listen", "The translation appears as a subtitle and can be read aloud, while an AI summarizes the conversation.")

    SectionTitle("What you can do")
    ModeCard(
        Icons.Filled.Translate,
        "Translator",
        "Two people, one device: talk at the same time on a split screen, or take turns.",
        onTranslator,
    )
    ModeCard(
        Icons.Filled.Groups,
        "Meetings",
        "Start, join or schedule a call where everyone reads the others in their own language.",
        onMeetings,
    )
    ModeCard(Icons.Filled.PlayCircle, "Try the demo", "A scripted conversation — no API key or microphone needed.", onDemo)

    SectionTitle("Good to know")
    Feature(Icons.Filled.Insights, "Live analysis", "Summary, key ideas, sentiment and formality update as you talk.")
    Feature(
        Icons.Filled.Devices,
        "One app, three platforms",
        "Android, Desktop and Web share the same Kotlin code — you're on $platformName.",
    )
    Feature(Icons.Filled.Lock, "Your key stays with you", "Your Gemini key is stored only on this device. Guests never need one.")

    Text("Languages", style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Language.entries.forEach { AssistChip(onClick = {}, label = { Text("${it.badge} ${it.displayName}") }) }
    }
    Text(
        "Built with Kotlin Multiplatform and Compose Multiplatform",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.outline,
        modifier = Modifier.padding(vertical = 8.dp),
    )
}

@Composable
private fun Hero(onTranslator: () -> Unit, onMeetings: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF3949AB), Color(0xFF00897B))))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Image(painterResource(Res.drawable.app_icon), contentDescription = null, modifier = Modifier.size(64.dp))
            Column {
                Text("LinguaCast", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Speak your language. Be understood in theirs.", color = Color.White.copy(alpha = 0.9f))
            }
        }
        Text(
            "Real-time voice translation with AI subtitles, a voice that reads them aloud and multilingual meetings.",
            color = Color.White,
            style = MaterialTheme.typography.bodyLarge,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onTranslator,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF283593)),
            ) { Text("Start translating") }
            OutlinedButton(
                onClick = onMeetings,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            ) { Text("Meetings") }
        }
    }
}

@Composable
private fun Step(number: Int, title: String, description: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text("$number", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, title: String, description: String) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
