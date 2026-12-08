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
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// The look follows the game's menus: near-black panels framed in thin bronze lines, cream text, gold for what
// matters and blood red for danger, with serif titles. None of it is the game's artwork, logo or lettering; every
// colour, shape and drawing here is original. The names are shared with the other guides' code, so they keep their
// old "sunset" wording.
val SunsetOrange = Color(0xFFE8505A)   // light crimson
val SunsetPink = Color(0xFFB3262E)     // crimson
val SunsetViolet = Color(0xFF6E1A22)   // dried blood
val SunsetTeal = Color(0xFFC9C0B0)     // bone

/** Gold, light to dark, left to right: titles, progress bars. */
fun sunsetBrush(): Brush = Brush.horizontalGradient(listOf(Color(0xFFF0A0A0), SunsetOrange, SunsetPink))

/** The thin bronze line the game frames its panels with. */
val FrameLine = Color(0xFF4A2A30)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE0434D),
    onPrimary = Color(0xFF1E0608),
    primaryContainer = Color(0xFF4A1218),
    onPrimaryContainer = Color(0xFFF6D3D3),
    secondary = Color(0xFFC9B48A),
    onSecondary = Color(0xFF1E1C18),
    secondaryContainer = Color(0xFF2E2A23),
    onSecondaryContainer = Color(0xFFE3DCCB),
    tertiary = Color(0xFFB98AD0),
    onTertiary = Color(0xFF2A0603),
    error = Color(0xFFD4574A),
    errorContainer = Color(0xFF4A1612),
    onErrorContainer = Color(0xFFF3D3CC),
    background = Color(0xFF100B0E),
    onBackground = Color(0xFFEDE2CD),
    surface = Color(0xFF100B0E),
    onSurface = Color(0xFFEDE2CD),
    surfaceVariant = Color(0xFF2C2026),
    onSurfaceVariant = Color(0xFFB8A99C),
    surfaceContainerLowest = Color(0xFF0A0709),
    surfaceContainerLow = Color(0xFF171015),
    surfaceContainer = Color(0xFF1D1419),
    surfaceContainerHigh = Color(0xFF251A20),
    surfaceContainerHighest = Color(0xFF30222A),
    outline = Color(0xFF7A5560),
    outlineVariant = FrameLine,
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF9C1F28),
    secondary = Color(0xFF5B5448),
    tertiary = Color(0xFF6B3F80),
    background = Color(0xFFF1E8D8),
    surface = Color(0xFFF1E8D8),
    outlineVariant = Color(0xFFC9A8A0),
)

private val GuideShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(3.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(8.dp),
)

/** The system's serif face, bold, for titles. A stock Android font, not the game's lettering. */
private val Display = FontFamily(
    Font(DeviceFontFamilyName("serif"), weight = FontWeight.Bold),
    Font(DeviceFontFamilyName("serif"), weight = FontWeight.Black),
)

private val GuideTypography = Typography().let { base ->
    fun display(style: androidx.compose.ui.text.TextStyle) =
        style.copy(fontFamily = Display, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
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
