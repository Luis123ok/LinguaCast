package io.github.luis123ok.linguacast.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Indigo = Color(0xFF3D5AFE)
private val Teal = Color(0xFF00BFA5)

private val LightColors = lightColorScheme(
    primary = Indigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E5FF),
    onPrimaryContainer = Color(0xFF0A1A66),
    secondary = Teal,
    secondaryContainer = Color(0xFFC8FFF4),
    background = Color(0xFFF7F8FC),
    surface = Color(0xFFFFFFFF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFAAB8FF),
    onPrimary = Color(0xFF0A1A66),
    primaryContainer = Color(0xFF26368F),
    onPrimaryContainer = Color(0xFFE0E5FF),
    secondary = Color(0xFF64FFDA),
    secondaryContainer = Color(0xFF00504A),
    background = Color(0xFF0E1018),
    surface = Color(0xFF171A24),
)

@Composable
fun LinguaCastTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content)
}
