package io.github.luis123ok.linguacast.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val MockScreen = Color(0xFF14161F)
private val Panel = Color(0xFF2B2F3D)
private val Marker = Color(0xFFFFC857)

/**
 * "How do both modes work?": a picture of each screen with every control circled and numbered,
 * and a short comment for each number.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModeGuideScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("How both modes work") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                GuideSection(
                    title = "Real-time translation",
                    summary = "For a quick conversation: one tap and both people just talk. Each pause becomes a translated caption.",
                    picture = { RealTimeMockup() },
                    notes = listOf(
                        "Microphone: tap once and talk. Tap again to stop.",
                        "Languages: choose A and B, or leave Auto-detect so anyone can speak.",
                        "Captions: what was said (small) and the translation (big). The speaker icon reads one aloud.",
                        "Presentation: full-screen subtitles to show on a big screen.",
                    ),
                )
                GuideSection(
                    title = "Turn-by-turn conversation",
                    summary = "Phone flat on the table between two people. They take turns, and every translation is read aloud.",
                    picture = { TurnsMockup() },
                    notes = listOf(
                        "Your microphone: tap it and speak in your language.",
                        "The other half shows your words translated, facing the other person.",
                        "Their microphone: they tap it to answer in their language.",
                        "Voice: turns the spoken translation on or off.",
                        "Flip: if you sit side by side, turn the top half the right way up.",
                    ),
                )
            }
        }
    }
}

@Composable
private fun GuideSection(title: String, summary: String, picture: @Composable () -> Unit, notes: List<String>) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(summary, style = MaterialTheme.typography.bodyMedium)
            picture()
            notes.forEachIndexed { index, note ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    NumberBadge(index + 1)
                    Text(note, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** A drawing of the real-time screen with its controls circled. */
@Composable
private fun RealTimeMockup() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MockScreen).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Real-time translation", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Marked(4) { MockIcon(Icons.Filled.Fullscreen) }
        }
        Marked(3, Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MockCaption("Ana · ES › EN", "¿Dónde queda el museo?", "Where is the museum?")
                MockCaption("Tom · EN › ES", "Two blocks from here", "A dos cuadras de aquí")
            }
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Panel).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Listening — just talk", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Box(Modifier.fillMaxWidth(0.7f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF8C9EFF)))
                Marked(2) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
                        Icon(Icons.Filled.Translate, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text(" Spanish – English · Auto", color = Color.White, fontSize = 12.sp)
                    }
                }
            }
            Marked(1) { MockMic(44) }
        }
    }
}

/** A drawing of the split screen with its controls circled. */
@Composable
private fun TurnsMockup() {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MockScreen).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Turn-by-turn", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Marked(4) { MockIcon(Icons.AutoMirrored.Filled.VolumeUp) }
            Marked(5) { MockIcon(Icons.Filled.ScreenRotation) }
        }
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1.1f).clip(RoundedCornerShape(12.dp))) {
            Marked(2, Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    Modifier.fillMaxSize().background(Color(0xFF00504A)).rotate(180f).padding(10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Where is the station?", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Marked(3) { MockMic(36) }
                }
            }
            Box(Modifier.fillMaxWidth().height(2.dp).background(Color(0xFF5A6075)))
            Column(
                Modifier.weight(1f).fillMaxWidth().background(Color(0xFF26368F)).padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("You: ¿Dónde está la estación?", color = Color(0xFFCFD5FF), fontSize = 13.sp)
                Marked(1) { MockMic(36) }
            }
        }
    }
}

/** Circles [content] and puts a numbered badge on its corner. */
@Composable
private fun Marked(number: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier) {
        Box(Modifier.border(2.dp, Marker, RoundedCornerShape(50)).padding(4.dp)) { content() }
        NumberBadge(number, Modifier.align(Alignment.TopStart).offset(x = (-6).dp, y = (-6).dp), small = true)
    }
}

@Composable
private fun NumberBadge(number: Int, modifier: Modifier = Modifier, small: Boolean = false) {
    Box(
        modifier.size(if (small) 20.dp else 26.dp).clip(CircleShape).background(Marker),
        contentAlignment = Alignment.Center,
    ) {
        Text("$number", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = if (small) 11.sp else 14.sp)
    }
}

@Composable
private fun MockIcon(icon: ImageVector) {
    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
}

@Composable
private fun MockMic(size: Int) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(Color(0xFF3D5AFE)), contentAlignment = Alignment.Center) {
        Icon(Icons.Filled.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size((size / 2).dp))
    }
}

@Composable
private fun MockCaption(label: String, original: String, translation: String) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Panel).padding(8.dp)) {
        Text(label, color = Color(0xFF64FFDA), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(original, color = Color(0xFFB4B9C9), fontSize = 12.sp)
        Text(translation, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}
