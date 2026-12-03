package io.github.luis123ok.linguacast.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.luis123ok.linguacast.resources.Res
import io.github.luis123ok.linguacast.resources.noto_sans_arabic_regular
import io.github.luis123ok.linguacast.resources.noto_sans_bold
import io.github.luis123ok.linguacast.resources.noto_sans_cjk_regular
import io.github.luis123ok.linguacast.resources.noto_sans_devanagari_regular
import io.github.luis123ok.linguacast.resources.noto_sans_regular
import org.jetbrains.compose.resources.Font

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

/** Material 3 type scale using the bundled Noto Sans, so Cyrillic (Russian) renders on every platform. */
@Composable
private fun linguaCastTypography(): Typography {
    val noto = FontFamily(
        Font(Res.font.noto_sans_regular, FontWeight.Normal),
        Font(Res.font.noto_sans_bold, FontWeight.Bold),
    )
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = noto),
        displayMedium = base.displayMedium.copy(fontFamily = noto),
        displaySmall = base.displaySmall.copy(fontFamily = noto),
        headlineLarge = base.headlineLarge.copy(fontFamily = noto),
        headlineMedium = base.headlineMedium.copy(fontFamily = noto),
        headlineSmall = base.headlineSmall.copy(fontFamily = noto),
        titleLarge = base.titleLarge.copy(fontFamily = noto),
        titleMedium = base.titleMedium.copy(fontFamily = noto),
        titleSmall = base.titleSmall.copy(fontFamily = noto),
        bodyLarge = base.bodyLarge.copy(fontFamily = noto),
        bodyMedium = base.bodyMedium.copy(fontFamily = noto),
        bodySmall = base.bodySmall.copy(fontFamily = noto),
        labelLarge = base.labelLarge.copy(fontFamily = noto),
        labelMedium = base.labelMedium.copy(fontFamily = noto),
        labelSmall = base.labelSmall.copy(fontFamily = noto),
    )
}

/**
 * @param preloadScriptFonts On the Web there are no system fonts, so Chinese/Japanese, Hindi and Arabic glyphs
 * come from bundled Noto fonts that Compose uses as fallbacks once preloaded. Android and Desktop use system fonts.
 */
@Composable
fun LinguaCastTheme(preloadScriptFonts: Boolean = false, content: @Composable () -> Unit) {
    if (preloadScriptFonts) {
        val fallbacks = listOf(
            FontFamily(Font(Res.font.noto_sans_cjk_regular)),
            FontFamily(Font(Res.font.noto_sans_devanagari_regular)),
            FontFamily(Font(Res.font.noto_sans_arabic_regular)),
        )
        val resolver = LocalFontFamilyResolver.current
        LaunchedEffect(resolver) {
            fallbacks.forEach { family -> runCatching { resolver.preload(family) } }
        }
    }
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = linguaCastTypography(),
        content = content,
    )
}
