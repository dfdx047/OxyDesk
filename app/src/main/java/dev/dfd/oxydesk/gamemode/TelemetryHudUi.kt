// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.gamemode

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.oxydesk.core.gamemode.HudLayoutStyle
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.core.telemetry.TelemetryCollector
import dev.dfd.oxydesk.ui.theme.LocalOxyTokens
import dev.dfd.oxydesk.ui.theme.liquidGlassSurface
import java.util.Locale

@Composable
fun TelemetryHudUi(
    locked: Boolean,
    onDrag: (Float, Float) -> Unit,
) {
    val tokens = LocalOxyTokens.current
    val layoutStyle by OxyDeskState.hudLayoutStyle.collectAsState()

    val dragModifier = if (locked) {
        Modifier
    } else {
        Modifier.pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                onDrag(dragAmount.x, dragAmount.y)
            }
        }
    }

    val (hPad, vPad, radius) = when (layoutStyle) {
        HudLayoutStyle.BAR_COMPACT -> Triple(10.dp, 4.dp, 12.dp)
        HudLayoutStyle.CARD_COMPACT -> Triple(10.dp, 6.dp, 14.dp)
        HudLayoutStyle.CARD_FULL -> Triple(12.dp, 8.dp, 16.dp)
    }

    Column(
        modifier = dragModifier
            .liquidGlassSurface(RoundedCornerShape(radius), elevated = true)
            .padding(horizontal = hPad, vertical = vPad),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        TelemetryHudMetricsLeaf(layoutStyle)
        TelemetryShizukuHintLeaf(tokens.accentAmber)
    }
}

@Composable
private fun TelemetryShizukuHintLeaf(warnColor: Color) {
    val t by TelemetryCollector.telemetry.collectAsState()
    if (!t.shizukuConnected) {
        Text(
            text = "Shizuku offline — FPS/CPU/GPU requerem UID 2000",
            color = warnColor,
            fontSize = 9.sp,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun TelemetryHudMetricsLeaf(style: HudLayoutStyle) {
    val tokens = LocalOxyTokens.current
    val t by TelemetryCollector.telemetry.collectAsState()

    val fpsText = if (t.fps >= 0) "${t.fps.toInt()}" else "—"
    val hzText = if (t.displayRefreshHz > 0) "${t.displayRefreshHz}Hz" else ""
    val cpuPctText = if (t.cpuPercent >= 0) "${t.cpuPercent.toInt()}%" else "—"
    val cpuFullText = if (t.cpuPercent >= 0) {
        val mhz = if (t.cpuPeakMhz > 0) " ${t.cpuPeakMhz}MHz" else ""
        "${t.cpuPercent.toInt()}%$mhz"
    } else {
        "—"
    }
    val gpuText = if (t.gpuPercent >= 0) "${t.gpuPercent.toInt()}%" else "—"
    val ramText = if (t.ramTotalMb > 0) {
        String.format(Locale.US, "%.1f/%.0fG", t.ramUsedMb / 1024.0, t.ramTotalMb / 1024.0)
    } else {
        "—"
    }
    val tempText = if (t.peakTempC > 0) String.format(Locale.US, "%.0f°C", t.peakTempC) else "—"
    val powerText = if (t.powerWatts >= 0) {
        val sign = if (t.isCharging) "+" else ""
        String.format(Locale.US, "%s%.1fW", sign, t.powerWatts)
    } else {
        "—"
    }

    when (style) {
        // 1. Barra Fina: 1 única linha horizontal ultra-discreta (FPS • CPU% • GPU% • Temp)
        HudLayoutStyle.BAR_COMPACT -> {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HudMetric("FPS", fpsText, tokens.accentGreen, fontSize = 10)
                HudDot(tokens.textSecondary)
                HudMetric("CPU", cpuPctText, tokens.accentCyan, fontSize = 10)
                HudDot(tokens.textSecondary)
                HudMetric("GPU", gpuText, tokens.accentRed, fontSize = 10)
                HudDot(tokens.textSecondary)
                HudMetric("T", tempText, tokens.accentAmber, fontSize = 10)
            }
        }

        // 2. Card Compacto: bloco enxuto em 2 linhas curtas (FPS em destaque + Temp; CPU% • GPU%)
        HudLayoutStyle.CARD_COMPACT -> {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$fpsText FPS",
                        color = tokens.accentGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        text = tempText,
                        color = tokens.accentAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HudMetric("CPU", cpuPctText, tokens.accentCyan, fontSize = 10)
                    HudDot(tokens.textSecondary)
                    HudMetric("GPU", gpuText, tokens.accentRed, fontSize = 10)
                }
            }
        }

        // 3. Card Completo: visualização expandida detalhada (FPS/Hz, CPU+MHz, GPU+modelo, RAM, Temp, Bat+W)
        HudLayoutStyle.CARD_FULL -> {
            val gpuModelShort = t.gpuModel.ifBlank { "Adreno" }
            val batFull = if (t.batteryLevel >= 0) "${t.batteryLevel}% $powerText" else powerText
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HudMetric("FPS", "$fpsText $hzText".trim(), tokens.accentGreen)
                    HudMetric("CPU", cpuFullText, tokens.accentCyan)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HudMetric("GPU", "$gpuText ($gpuModelShort)", tokens.accentRed)
                    HudMetric("RAM", ramText, tokens.textPrimary)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HudMetric("TEMP", tempText, tokens.accentAmber)
                    HudMetric("BAT", batFull, tokens.accentGreen)
                }
            }
        }
    }
}

@Composable
private fun HudDot(color: Color) {
    Text(
        text = "•",
        color = color.copy(alpha = 0.55f),
        fontSize = 9.sp,
        maxLines = 1,
        softWrap = false,
    )
}

@Composable
private fun HudMetric(label: String, value: String, valueColor: Color, fontSize: Int = 11) {
    val tokens = LocalOxyTokens.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = tokens.textSecondary,
            fontSize = (fontSize - 1).sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
    }
}
