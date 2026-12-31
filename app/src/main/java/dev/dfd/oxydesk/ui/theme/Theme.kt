// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class OxyVisualTheme(val labelPtBr: String) {
    LIQUID_GLASS("Liquid Glass"),
    DARK_FROST("Escuro Fosco"),
    AMOLED("AMOLED"),
}

@Immutable
data class OxyThemeTokens(
    val theme: OxyVisualTheme,
    val bgRoot: Color,
    val glassTop: Color,
    val glassBottom: Color,
    val glassElevatedTop: Color,
    val glassElevatedBottom: Color,
    val specularStart: Color,
    val specularMid: Color,
    val specularEnd: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentCyan: Color,
    val accentRed: Color,
    val accentGreen: Color,
    val accentAmber: Color,
)

object OxyColors {
    val BgRoot = Color(0xFF070B12)
    val SurfaceCard = Color(0xBF121A2A)
    val SurfaceElevated = Color(0xD91A253A)
    val GlassDark = Color(0xB80E1626)
    val GlassBorder = Color(0x44FFFFFF)
    val AccentRed = Color(0xFFE11D48)
    val AccentCyan = Color(0xFF38BDF8)
    val AccentGreen = Color(0xFF22C55E)
    val AccentAmber = Color(0xFFF59E0B)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFCBD5E1)
}

private val LiquidGlassTokens = OxyThemeTokens(
    theme = OxyVisualTheme.LIQUID_GLASS,
    bgRoot = Color(0xFF060A12),
    glassTop = Color(0x9E1C2840),
    glassBottom = Color(0x8A0D1424),
    glassElevatedTop = Color(0xB8243452),
    glassElevatedBottom = Color(0xA6111B2E),
    specularStart = Color(0x8CFFFFFF),
    specularMid = Color(0x28FFFFFF),
    specularEnd = Color(0x4738BDF8),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFCBD5E1),
    accentCyan = Color(0xFF38BDF8),
    accentRed = Color(0xFFF43F5E),
    accentGreen = Color(0xFF34D399),
    accentAmber = Color(0xFFFBBF24),
)

private val DarkFrostTokens = OxyThemeTokens(
    theme = OxyVisualTheme.DARK_FROST,
    bgRoot = Color(0xFF0B0E14),
    glassTop = Color(0xE8171E2C),
    glassBottom = Color(0xE8101622),
    glassElevatedTop = Color(0xF21F293B),
    glassElevatedBottom = Color(0xF2161E2E),
    specularStart = Color(0x3DFFFFFF),
    specularMid = Color(0x18FFFFFF),
    specularEnd = Color(0x29FFFFFF),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    accentCyan = Color(0xFF38BDF8),
    accentRed = Color(0xFFE11D48),
    accentGreen = Color(0xFF22C55E),
    accentAmber = Color(0xFFF59E0B),
)

private val AmoledTokens = OxyThemeTokens(
    theme = OxyVisualTheme.AMOLED,
    bgRoot = Color(0xFF000000),
    glassTop = Color(0xF0080A0F),
    glassBottom = Color(0xF5030407),
    glassElevatedTop = Color(0xF511151E),
    glassElevatedBottom = Color(0xFA07090D),
    specularStart = Color(0x38FFFFFF),
    specularMid = Color(0x12FFFFFF),
    specularEnd = Color(0x2438BDF8),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF94A3B8),
    accentCyan = Color(0xFF38BDF8),
    accentRed = Color(0xFFF43F5E),
    accentGreen = Color(0xFF22C55E),
    accentAmber = Color(0xFFF59E0B),
)

val LocalOxyTokens = staticCompositionLocalOf { LiquidGlassTokens }

fun tokensFor(theme: OxyVisualTheme): OxyThemeTokens = when (theme) {
    OxyVisualTheme.LIQUID_GLASS -> LiquidGlassTokens
    OxyVisualTheme.DARK_FROST -> DarkFrostTokens
    OxyVisualTheme.AMOLED -> AmoledTokens
}

@Composable
fun OxyDeskTheme(
    visualTheme: OxyVisualTheme = OxyVisualTheme.LIQUID_GLASS,
    content: @Composable () -> Unit,
) {
    val tokens = tokensFor(visualTheme)
    val colorScheme = darkColorScheme(
        primary = tokens.accentCyan,
        onPrimary = Color(0xFF04131D),
        secondary = tokens.accentRed,
        onSecondary = Color.White,
        tertiary = tokens.accentGreen,
        background = tokens.bgRoot,
        onBackground = tokens.textPrimary,
        surface = tokens.glassBottom,
        onSurface = tokens.textPrimary,
        surfaceVariant = tokens.glassElevatedBottom,
        onSurfaceVariant = tokens.textSecondary,
        outline = tokens.specularMid,
    )

    CompositionLocalProvider(LocalOxyTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
