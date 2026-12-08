package com.sovereignedge.shepherdspath.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// The look follows the game's mood: night-black panels with thick ink outlines, glowing scarlet for what matters,
// bone-cream text, deep teal and sage as the cool counterweights, and a spiky gothic display face (New Rocker, SIL
// Open Font Licence). None of it is the game's artwork, logo or lettering; every colour, shape and drawing here is
// original. The names are shared with the other guides' code, so they keep their old "sunset" wording.
val SunsetOrange = Color(0xFFFF5A5F)   // ember
val SunsetPink = Color(0xFFE8293A)     // scarlet
val SunsetViolet = Color(0xFF7A1424)   // dried blood
val SunsetTeal = Color(0xFF3FA39A)     // deep-sea teal

/** The thick black ink every panel and sigil is outlined in. */
val Ink = Color(0xFF050304)

/** Gold, light to dark, left to right: titles, progress bars. */
fun sunsetBrush(): Brush = Brush.horizontalGradient(listOf(Color(0xFFFF8A80), SunsetOrange, SunsetPink))

/** The thin scarlet line just inside a panel's ink outline. */
val FrameLine = Color(0xFF5A1C26)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE8293A),
    onPrimary = Color(0xFFFFF1E0),
    primaryContainer = Color(0xFF5A1220),
    onPrimaryContainer = Color(0xFFFFD9D6),
    secondary = Color(0xFF9DB58A),
    onSecondary = Color(0xFF15200F),
    secondaryContainer = Color(0xFF4A1420),
    onSecondaryContainer = Color(0xFFFFE3DC),
    tertiary = Color(0xFF3FA39A),
    onTertiary = Color(0xFF031A18),
    tertiaryContainer = Color(0xFF123A37),
    onTertiaryContainer = Color(0xFFC6EEE8),
    error = Color(0xFFFFB347),
    errorContainer = Color(0xFF4A2A08),
    onErrorContainer = Color(0xFFFFE2B8),
    background = Color(0xFF120C10),
    onBackground = Color(0xFFF2E6CF),
    surface = Color(0xFF120C10),
    onSurface = Color(0xFFF2E6CF),
    surfaceVariant = Color(0xFF2A1E25),
    onSurfaceVariant = Color(0xFFC4B3A4),
    surfaceContainerLowest = Color(0xFF0A0609),
    surfaceContainerLow = Color(0xFF1A1117),
    surfaceContainer = Color(0xFF21161D),
    surfaceContainerHigh = Color(0xFF2A1C24),
    surfaceContainerHighest = Color(0xFF36232E),
    outline = Color(0xFF8A5A66),
    outlineVariant = FrameLine,
)

private val LightColors = lightColorScheme(
    primary = Color(0xFFB3132A),
    secondary = Color(0xFF4E6B3E),
    tertiary = Color(0xFF1F6F69),
    background = Color(0xFFF2E6CF),
    surface = Color(0xFFF2E6CF),
    surfaceContainerLow = Color(0xFFEADBC0),
    outlineVariant = Color(0xFFB98F86),
)

private val GuideShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(3.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(8.dp),
)

/** New Rocker (SIL OFL, bundled in res/font): a spiky gothic face in the spirit of the game's titles, not its lettering. */
private val Display = FontFamily(Font(com.sovereignedge.shepherdspath.R.font.new_rocker, FontWeight.Normal))

private val GuideTypography = Typography().let { base ->
    fun display(style: androidx.compose.ui.text.TextStyle) =
        style.copy(fontFamily = Display, fontWeight = FontWeight.Normal, letterSpacing = 0.6.sp)
    base.copy(
        displayLarge = display(base.displayLarge),
        displayMedium = display(base.displayMedium),
        displaySmall = display(base.displaySmall),
        headlineLarge = display(base.headlineLarge),
        headlineMedium = display(base.headlineMedium),
        headlineSmall = display(base.headlineSmall),
        titleLarge = display(base.titleLarge),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
    )
}

/** Whether the app should draw dark for [themeMode] ("system", "light" or "dark"). */
@Composable
fun isDarkTheme(themeMode: String): Boolean = when (themeMode) {
    "dark" -> true
    "light" -> false
    else -> isSystemInDarkTheme()
}

@Composable
fun ShepherdsPathTheme(themeMode: String = "dark", content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isDarkTheme(themeMode)) DarkColors else LightColors,
        shapes = GuideShapes,
        typography = GuideTypography,
        content = content,
    )
}

/** A progress bar filled with the sunset gradient. */
@Composable
fun SunsetBar(fraction: Float, modifier: Modifier = Modifier) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Canvas(modifier.fillMaxWidth().height(8.dp)) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = radius)
        val filled = size.width * fraction.coerceIn(0f, 1f)
        if (filled > 0f) drawRoundRect(sunsetBrush(), size = Size(filled.coerceAtLeast(size.height), size.height), cornerRadius = radius)
    }
}
