package io.github.luis123ok.linguacast.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import io.github.luis123ok.linguacast.ui.meeting.Avatar

/*
 * Small pictures drawn with Compose itself (no image files): they look sharp on every screen,
 * follow the app's colors and are shared by Android, Desktop and Web.
 */

private val Night = Color(0xFF14161F)
private val TileGray = Color(0xFF2B2F3D)
private val Mint = Color(0xFF64FFDA)
private val Indigo = Color(0xFF3949AB)

/** A meeting: four people, each in their own language, with translated subtitles. */
@Composable
fun MeetingIllustration(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().aspectRatio(1.6f).clip(RoundedCornerShape(18.dp)).background(Night).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MiniTile("Ana", "ES", speaking = true, Modifier.weight(1f))
            MiniTile("Kenji", "JA", speaking = false, Modifier.weight(1f))
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MiniTile("Sofia", "PT", speaking = false, Modifier.weight(1f))
            MiniTile("Tom", "EN", speaking = false, Modifier.weight(1f))
        }
        Text(
            "Ana: Hello everyone, shall we start?",
            color = Color.White,
            fontSize = 12.sp,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xCC000000)).padding(6.dp),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            MiniControl(Icons.Filled.Mic, Color(0xFF3A3F50))
            MiniControl(Icons.Filled.ClosedCaption, Indigo)
            MiniControl(Icons.AutoMirrored.Filled.Chat, Color(0xFF3A3F50))
            MiniControl(Icons.Filled.CallEnd, Color(0xFFE5484D))
        }
    }
}

/** Turn by turn: a phone on the table, one half for each person, the top half upside down. */
@Composable
fun ConversationIllustration(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().aspectRatio(1.6f).clip(RoundedCornerShape(18.dp)).background(Night), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .fillMaxHeight()
                .padding(vertical = 10.dp)
                .aspectRatio(0.56f, matchHeightConstraintsFirst = true)
                .clip(RoundedCornerShape(16.dp))
                .border(3.dp, Color(0xFF5A6075), RoundedCornerShape(16.dp)),
        ) {
            PhoneHalf("¿Dónde está la estación?", Color(0xFF00504A), Modifier.weight(1f).rotate(180f))
            Box(Modifier.fillMaxWidth().height(2.dp).background(Color(0xFF5A6075)))
            PhoneHalf("Where is the station?", Color(0xFF26368F), Modifier.weight(1f))
        }
    }
}

/** Real-time translation: captions with the original and the translation, as people talk. */
@Composable
fun LiveCaptionsIllustration(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().aspectRatio(1.6f).clip(RoundedCornerShape(18.dp)).background(Night).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Caption("Ana · ES › EN", "Mañana tenemos la reunión", "We have the meeting tomorrow", Modifier.weight(1f))
        Caption("Tom · EN › ES", "Perfect, at what time?", "Perfecto, ¿a qué hora?", Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(Color(0xFFE5484D)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun MiniTile(name: String, badge: String, speaking: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier
            .fillMaxHeight()
            .clip(shape)
            .background(TileGray)
            .border(if (speaking) 2.dp else 0.dp, Mint, shape),
    ) {
        Avatar(name, 30.dp, Modifier.align(Alignment.Center))
        Text(name, color = Color.White, fontSize = 10.sp, modifier = Modifier.align(Alignment.BottomStart).padding(5.dp))
        Text(
            badge,
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).clip(RoundedCornerShape(4.dp))
                .background(Color(0x66000000)).padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun MiniControl(icon: ImageVector, color: Color) {
    Box(Modifier.size(24.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun PhoneHalf(text: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().background(color).padding(8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, lineHeight = 13.sp)
        Box(Modifier.size(22.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
        }
    }
}

@Composable
private fun Caption(label: String, original: String, translation: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(TileGray).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Mint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(original, color = Color(0xFFB4B9C9), fontSize = 10.sp)
            Text(translation, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Box(Modifier.width(6.dp))
        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
    }
}
