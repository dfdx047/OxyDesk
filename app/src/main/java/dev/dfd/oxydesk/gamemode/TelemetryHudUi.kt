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

    Column(
        modifier = dragModifier
            .liquidGlassSurface(RoundedCornerShape(16.dp), elevated = true)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        TelemetryHudMetricsLeaf()
        val connected by rememberShizukuFlag()
        if (!connected) {
            Text(
                text = "Shizuku offline — FPS/CPU/GPU requerem UID 2000",
                color = tokens.accentAmber,
                fontSize = 9.sp,
            )
        }
    }
}

@Composable
private fun rememberShizukuFlag() =
    androidx.compose.runtime.remember {
        kotlinx.coroutines.flow.MutableStateFlow(false)
    }.let {
        val t by TelemetryCollector.telemetry.collectAsState()
        androidx.compose.runtime.rememberUpdatedState(t.shizukuConnected)
    }

@Composable
private fun TelemetryHudMetricsLeaf() {
    val tokens = LocalOxyTokens.current
    val t by TelemetryCollector.telemetry.collectAsState()

    val fpsText = if (t.fps >= 0) "${t.fps.toInt()}" else "—"
    val hzText = if (t.displayRefreshHz > 0) "${t.displayRefreshHz}Hz" else ""
    val cpuText = if (t.cpuPercent >= 0) {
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

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HudMetric("FPS", "$fpsText $hzText".trim(), tokens.accentGreen)
        HudMetric("CPU", cpuText, tokens.accentCyan)
        HudMetric("GPU", gpuText, tokens.accentRed)
        HudMetric("RAM", ramText, tokens.textPrimary)
        HudMetric("TEMP", tempText, tokens.accentAmber)
        HudMetric("PWR", powerText, tokens.textSecondary)
    }
}

@Composable
private fun HudMetric(label: String, value: String, valueColor: Color) {
    val tokens = LocalOxyTokens.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = tokens.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
