// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.desktop

import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.oxydesk.core.display.DisplayMonitor
import dev.dfd.oxydesk.core.shizuku.ShizukuManager
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.ui.theme.LocalOxyTokens
import dev.dfd.oxydesk.ui.theme.liquidGlassSurface
import dev.dfd.oxydesk.ui.theme.mouseHoverGlass
import kotlin.math.roundToInt

@Composable
fun ControlCenterUi(
    onSetRefreshRate: (Int) -> Unit,
    onSetBrightness: (Int) -> Unit,
    onSelectDisplay: (Int) -> Unit,
    onToggleGameHub: (Boolean) -> Unit,
    onToggleHud: (Boolean) -> Unit,
    onToggleAutoHideInFullscreen: (Boolean) -> Unit,
    onToggleLaunchFullscreen: (Boolean) -> Unit,
    onOpenOpenCanvas: () -> Unit,
    onOpenWirelessCast: () -> Unit,
    onOpenDashboard: () -> Unit,
    onSwitchLauncher: () -> Unit,
    onClose: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    val maxVol = remember(audioManager) { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var volumeLevel by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol.toFloat())
    }
    var brightnessPercent by remember { mutableFloatStateOf(65f) }

    val selectedHz by OxyDeskState.selectedRefreshRateHz.collectAsState()
    val gameHubEnabled by OxyDeskState.isGameHubEnabled.collectAsState()
    val hudVisible by OxyDeskState.isTelemetryHudVisible.collectAsState()
    val tbConfig by OxyDeskState.taskbarConfig.collectAsState()
    val targetDisplayId by OxyDeskState.targetDisplayId.collectAsState()
    val displays by DisplayMonitor.displays.collectAsState()

    LaunchedEffect(targetDisplayId) {
        val current = ShizukuManager.getBrightnessPercent(targetDisplayId)
        brightnessPercent = current.toFloat()
    }

    Column(
        modifier = Modifier
            .width(366.dp)
            .liquidGlassSurface(RoundedCornerShape(26.dp), elevated = true)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "Central de Controle",
                    color = tokens.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "OnePlus Pad 2 • Liquid Glass",
                    color = tokens.accentCyan,
                    fontSize = 11.sp,
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, "Fechar central", tint = tokens.textSecondary)
            }
        }

        // Volume de Mídia + Brilho da Tela
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ControlSliderRow(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                label = "Mídia ${(volumeLevel * 100).roundToInt()}%",
                value = volumeLevel,
                onValueChange = { next ->
                    volumeLevel = next
                    val volIndex = (next * maxVol).roundToInt().coerceIn(0, maxVol)
                    runCatching { audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, volIndex, 0) }
                },
            )
            ControlSliderRow(
                icon = Icons.Rounded.Brightness6,
                label = "Brilho ${brightnessPercent.roundToInt()}%",
                value = (brightnessPercent / 100f).coerceIn(0.05f, 1f),
                onValueChange = { next ->
                    val pct = (next * 100f).roundToInt().coerceIn(5, 100)
                    brightnessPercent = pct.toFloat()
                },
                onValueChangeFinished = {
                    onSetBrightness(brightnessPercent.roundToInt())
                },
            )
        }

        // Taxa de atualização (60 / 90 / 120 / 144 Hz)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Taxa de atualização",
                color = tokens.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val rates = listOf(0 to "Auto", 60 to "60", 90 to "90", 120 to "120", 144 to "144")
                for ((hz, label) in rates) {
                    val active = selectedHz == hz
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .mouseHoverGlass(RoundedCornerShape(10.dp))
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(10.dp),
                                activeAccent = if (active) tokens.accentCyan else null,
                            )
                            .clickable { onSetRefreshRate(hz) }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (hz == 0) label else "${label}Hz",
                            color = if (active) Color.White else tokens.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        // Tela / Monitor Externo
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Tela / Monitor Externo",
                color = tokens.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (displays.isEmpty()) {
                Text(
                    text = "Tela do Tablet (0) ativa • Nenhum monitor USB-C/HDMI conectado",
                    color = tokens.textSecondary,
                    fontSize = 11.sp,
                )
            } else {
                for (disp in displays) {
                    val selected = disp.displayId == targetDisplayId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .mouseHoverGlass(RoundedCornerShape(12.dp))
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(12.dp),
                                activeAccent = if (selected) tokens.accentCyan else null,
                            )
                            .clickable { onSelectDisplay(disp.displayId) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Monitor, null, tint = tokens.accentCyan, modifier = Modifier.size(16.dp))
                            Text(
                                text = disp.summaryPtBr,
                                color = tokens.textPrimary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (selected) {
                            Text("Alvo", color = tokens.accentGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Toggles rápidos
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            CenterToggleRow("Modo Gamer (Puxador)", Icons.Rounded.SportsEsports, gameHubEnabled, onToggleGameHub)
            CenterToggleRow("HUD de Telemetria", Icons.Rounded.Speed, hudVisible, onToggleHud)
            CenterToggleRow(
                label = "Ocultar Taskbar em tela cheia",
                icon = Icons.Rounded.Dock,
                checked = tbConfig.autoHideInFullscreen,
                onCheckedChange = onToggleAutoHideInFullscreen,
            )
            CenterToggleRow(
                label = "Abrir apps em Tela Cheia",
                icon = Icons.Rounded.Fullscreen,
                checked = tbConfig.launchAppsInFullscreen,
                onCheckedChange = onToggleLaunchFullscreen,
            )
        }

        HorizontalDivider(color = tokens.specularMid)

        // Atalhos nativos OnePlus Pad 2 + OxyDesk
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CenterActionChip(Icons.Rounded.Monitor, "Open Canvas", Modifier.weight(1f), onOpenOpenCanvas)
            CenterActionChip(Icons.Rounded.Cast, "HeyCast", Modifier.weight(1f), onOpenWirelessCast)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CenterActionChip(Icons.Rounded.Settings, "Dashboard", Modifier.weight(1f), onOpenDashboard)
            CenterActionChip(Icons.Rounded.Home, "Launcher", Modifier.weight(1f), onSwitchLauncher)
        }
    }
}

@Composable
private fun ControlSliderRow(
    icon: ImageVector,
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val tokens = LocalOxyTokens.current
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, null, tint = tokens.accentCyan, modifier = Modifier.size(16.dp))
            Text(label, color = tokens.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            colors = SliderDefaults.colors(
                thumbColor = tokens.accentCyan,
                activeTrackColor = tokens.accentCyan,
                inactiveTrackColor = tokens.specularMid,
            ),
        )
    }
}

@Composable
private fun CenterToggleRow(
    label: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val tokens = LocalOxyTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, null, tint = tokens.accentCyan, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                color = tokens.textPrimary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF04131D),
                checkedTrackColor = tokens.accentCyan,
            ),
        )
    }
}

@Composable
private fun CenterActionChip(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    Row(
        modifier = modifier
            .mouseHoverGlass(RoundedCornerShape(12.dp))
            .liquidGlassSurface(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, null, tint = tokens.accentCyan, modifier = Modifier.size(16.dp))
        Text(label, color = tokens.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}
