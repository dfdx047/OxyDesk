package dev.dfd.oxydesk.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object OxyColors {
    val BgRoot = Color(0xFF0A0D14)
    val SurfaceCard = Color(0xFF121824)
    val SurfaceElevated = Color(0xFF1A2232)
    val GlassDark = Color(0xE0111622)
    val GlassBorder = Color(0x33FFFFFF)
    val AccentRed = Color(0xFFE11D48)
    val AccentCyan = Color(0xFF38BDF8)
    val AccentGreen = Color(0xFF22C55E)
    val AccentAmber = Color(0xFFF59E0B)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
}

private val OxyDarkScheme = darkColorScheme(
    primary = OxyColors.AccentCyan,
    onPrimary = Color(0xFF04131D),
    secondary = OxyColors.AccentRed,
    onSecondary = Color.White,
    tertiary = OxyColors.AccentGreen,
    background = OxyColors.BgRoot,
    onBackground = OxyColors.TextPrimary,
    surface = OxyColors.SurfaceCard,
    onSurface = OxyColors.TextPrimary,
    surfaceVariant = OxyColors.SurfaceElevated,
    onSurfaceVariant = OxyColors.TextSecondary,
    outline = OxyColors.GlassBorder,
)

@Composable
fun OxyDeskTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OxyDarkScheme,
        content = content,
    )
}
