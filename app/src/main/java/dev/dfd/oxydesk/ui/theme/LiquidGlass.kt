// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Superfície Liquid Glass com gradiente translúcido e borda especular de 1dp.
 * Zero Modifier.blur() em Compose — o blur de fundo fica a cargo do compositor GPU (WindowManager).
 */
fun Modifier.liquidGlassSurface(
    shape: Shape,
    elevated: Boolean = false,
    activeAccent: Color? = null,
    borderWidth: Dp = 1.dp,
): Modifier = composed {
    val tokens = LocalOxyTokens.current
    val topColor = if (elevated) tokens.glassElevatedTop else tokens.glassTop
    val bottomColor = if (elevated) tokens.glassElevatedBottom else tokens.glassBottom

    val bgBrush = if (activeAccent != null) {
        Brush.verticalGradient(
            listOf(
                activeAccent.copy(alpha = 0.30f.coerceIn(0f, 1f)),
                bottomColor,
            ),
        )
    } else {
        Brush.verticalGradient(listOf(topColor, bottomColor))
    }

    val borderBrush = if (activeAccent != null) {
        Brush.linearGradient(
            listOf(
                activeAccent.copy(alpha = 0.72f.coerceIn(0f, 1f)),
                tokens.specularMid,
                activeAccent.copy(alpha = 0.45f.coerceIn(0f, 1f)),
            ),
        )
    } else {
        Brush.linearGradient(
            listOf(
                tokens.specularStart,
                tokens.specularMid,
                tokens.specularEnd,
            ),
        )
    }

    this
        .clip(shape)
        .background(bgBrush)
        .border(borderWidth, borderBrush, shape)
}

/**
 * Efeito sutil de hover para ponteiro de mouse calibrado para telas de 120/144 Hz.
 */
@Composable
fun Modifier.mouseHoverGlass(
    shape: Shape,
    hoverScale: Float = 1.04f,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = if (hovered) hoverScale else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
        label = "mouseHoverScale",
    )
    val highlightAlpha by animateFloatAsState(
        targetValue = if (hovered) 0.14f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "mouseHoverAlpha",
    )
    return this
        .hoverable(interactionSource)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .background(Color.White.copy(alpha = highlightAlpha.coerceIn(0f, 1f)), shape)
}
