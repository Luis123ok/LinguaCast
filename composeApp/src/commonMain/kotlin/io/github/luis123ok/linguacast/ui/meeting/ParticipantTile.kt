package io.github.luis123ok.linguacast.ui.meeting

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.luis123ok.linguacast.model.Language

/** Colors of the meeting room, close to a video-call app at night. */
internal object MeetingColors {
    val Background = Color(0xFF14161F)
    val Tile = Color(0xFF2B2F3D)
    val Control = Color(0xFF3A3F50)
    val Speaking = Color(0xFF64FFDA)
    val Danger = Color(0xFFE5484D)
    val OnDark = Color.White
    val Muted = Color(0xFFB4B9C9)
    private val avatarPalette = listOf(
        Color(0xFF5C6BC0),
        Color(0xFF26A69A),
        Color(0xFFEF6C00),
        Color(0xFFAB47BC),
        Color(0xFF42A5F5),
        Color(0xFFD81B60),
        Color(0xFF7CB342),
        Color(0xFF8D6E63),
    )

    /** Each name always gets the same avatar color on every device. */
    fun avatarFor(name: String): Color = avatarPalette[(name.hashCode() and Int.MAX_VALUE) % avatarPalette.size]
}

/** Round profile picture with the person's initial. */
@Composable
fun Avatar(name: String, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).clip(CircleShape).background(MeetingColors.avatarFor(name)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            name.trim().firstOrNull()?.uppercase() ?: "?",
            color = Color.White,
            fontSize = (size.value * 0.42f).sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** One person in the meeting grid: avatar, name, language and a glowing border while they talk. */
@Composable
fun ParticipantTile(name: String, language: Language?, isHost: Boolean, isMe: Boolean, speaking: Boolean, modifier: Modifier = Modifier) {
    val border by animateDpAsState(if (speaking) 3.dp else 0.dp, label = "speaking")
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(TILE_RATIO)
            .clip(shape)
            .background(MeetingColors.Tile)
            .border(border, MeetingColors.Speaking, shape),
    ) {
        Avatar(name, 72.dp, Modifier.align(Alignment.Center))
        Row(
            Modifier.align(Alignment.BottomStart).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (speaking) Icon(Icons.Filled.GraphicEq, contentDescription = "Speaking", tint = MeetingColors.Speaking)
            val label = buildString {
                append(name)
                if (isMe) append(" (you)")
                if (isHost) append(" · host")
            }
            Text(label, color = MeetingColors.OnDark, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
        }
        language?.let {
            Text(
                it.badge,
                color = MeetingColors.OnDark,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x66000000))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

private const val TILE_RATIO = 4f / 3f
