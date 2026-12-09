package io.github.luis123ok.linguacast.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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

/** Welcome tab: only what LinguaCast is, with pictures of what it does. No buttons: the tabs below are the way in. */
@Composable
fun HomeTab(hasApiKey: Boolean, onSettings: () -> Unit) {
    Hero()
    if (!hasApiKey) ApiKeyCard(onSettings)

    Showcase(
        title = "Multilingual meetings",
        description = "Everyone speaks their own language and reads the others translated, with subtitles, chat and a voice " +
            "that reads the translation aloud.",
    ) { MeetingIllustration() }

    Showcase(
        title = "Real-time translation",
        description = "For a quick conversation: talk and the other person reads the translation right away, with a live AI " +
            "summary of what is being said.",
    ) { LiveCaptionsIllustration() }

    Showcase(
        title = "Turn-by-turn conversations",
        description = "One phone on the table, one half for each person: each speaks in turn and hears the other's words " +
            "translated aloud.",
    ) { ConversationIllustration() }

    Text(
        "Android · Desktop · Web — one Kotlin Multiplatform codebase",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.outline,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    )
}

@Composable
private fun Hero() {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF3949AB), Color(0xFF00897B))))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Image(painterResource(Res.drawable.app_icon), contentDescription = "LinguaCast logo", modifier = Modifier.size(96.dp))
        Text("LinguaCast", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "Speak your language. Be understood in theirs.",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            "Real-time voice translation between 10 languages, powered by AI: subtitles, a voice that reads every translation " +
                "and a live summary of what is being said.",
            color = Color.White.copy(alpha = 0.9f),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Showcase(title: String, description: String, picture: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            picture()
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
