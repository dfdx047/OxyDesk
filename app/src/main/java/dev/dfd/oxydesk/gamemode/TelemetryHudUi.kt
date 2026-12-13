package dev.dfd.oxydesk.gamemode

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.oxydesk.core.telemetry.TelemetryCollector
import dev.dfd.oxydesk.ui.theme.OxyColors
import java.util.Locale

@Composable
fun TelemetryHudUi(
    locked: Boolean,
    onDrag: (Float, Float) -> Unit,
) {
    val t by TelemetryCollector.telemetry.collectAsState()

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

    Column(
        modifier = dragModifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xC8090D16))
            .border(1.dp, OxyColors.GlassBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HudMetric("FPS", "$fpsText $hzText".trim(), OxyColors.AccentGreen)
            HudMetric("CPU", cpuText, OxyColors.AccentCyan)
            HudMetric("GPU", gpuText, OxyColors.AccentRed)
            HudMetric("RAM", ramText, OxyColors.TextPrimary)
            HudMetric("TEMP", tempText, OxyColors.AccentAmber)
            HudMetric("PWR", powerText, OxyColors.TextSecondary)
        }
        if (!t.shizukuConnected) {
            Text(
                text = "Shizuku offline — FPS/CPU/GPU completos requerem UID 2000",
                color = OxyColors.AccentAmber,
                fontSize = 9.sp,
            )
        }
    }
}

@Composable
private fun HudMetric(label: String, value: String, valueColor: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = OxyColors.TextSecondary,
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
