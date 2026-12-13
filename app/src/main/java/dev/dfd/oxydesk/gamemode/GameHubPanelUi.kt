package dev.dfd.oxydesk.gamemode

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.core.telemetry.TelemetryCollector
import dev.dfd.oxydesk.core.windowing.InstalledApp
import dev.dfd.oxydesk.desktop.AppBitmapIcon
import dev.dfd.oxydesk.ui.theme.LocalOxyTokens
import dev.dfd.oxydesk.ui.theme.liquidGlassSurface
import dev.dfd.oxydesk.ui.theme.mouseHoverGlass
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameHubPanelUi(
    onToggleHud: (Boolean) -> Unit,
    onToggleHudLock: (Boolean) -> Unit,
    onToggleTaskbarInGame: (Boolean) -> Unit,
    onLaunchFloatingApp: (InstalledApp) -> Unit,
    onSetRefreshRate: (Int) -> Unit,
    onSetGameMode: (String, String) -> Unit,
    onOpenOpenCanvas: () -> Unit,
    onOpenSmartSidebar: () -> Unit,
    onOpenWirelessCast: () -> Unit,
    onClosePanel: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    val hudVisible by OxyDeskState.isTelemetryHudVisible.collectAsState()
    val hudLocked by OxyDeskState.isTelemetryHudLocked.collectAsState()
    val taskbarForced by OxyDeskState.isTaskbarForcedInGame.collectAsState()
    val desktopActive by OxyDeskState.isDesktopModeActive.collectAsState()
    val fgPkg by OxyDeskState.foregroundPackage.collectAsState()
    val installedApps by OxyDeskState.installedApps.collectAsState()
    val pinnedPkgs by OxyDeskState.pinnedPackages.collectAsState()
    val selectedHz by OxyDeskState.selectedRefreshRateHz.collectAsState()

    val appsByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }
    val quickApps = remember(pinnedPkgs, appsByPkg, installedApps) {
        val pinned = pinnedPkgs.mapNotNull { appsByPkg[it] }
        if (pinned.isNotEmpty()) pinned.take(6) else installedApps.take(6)
    }
    val activeAppName = remember(fgPkg, appsByPkg) {
        appsByPkg[fgPkg]?.label ?: fgPkg.ifBlank { "Nenhum app detectado" }
    }

    Column(
        modifier = Modifier
            .width(344.dp)
            .liquidGlassSurface(RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp), elevated = true)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "OxyDesk Painel Gamer",
                    color = tokens.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Em foco: $activeAppName",
                    color = tokens.accentCyan,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onClosePanel) {
                Icon(Icons.Rounded.Close, "Fechar painel", tint = tokens.textSecondary)
            }
        }

        // Folha isolada de resumo ao vivo
        GameHubStatsLeaf()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PanelSwitchRow(
                label = "HUD de Telemetria ao vivo",
                checked = hudVisible,
                onCheckedChange = onToggleHud,
            )
            if (hudVisible) {
                PanelSwitchRow(
                    label = if (hudLocked) "HUD travado ao toque" else "HUD destravado (arrastável)",
                    checked = hudLocked,
                    icon = if (hudLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    onCheckedChange = onToggleHudLock,
                )
            }
            if (!desktopActive) {
                PanelSwitchRow(
                    label = "Mostrar Taskbar durante o jogo",
                    checked = taskbarForced,
                    icon = Icons.Rounded.Dock,
                    onCheckedChange = onToggleTaskbarInGame,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Abrir em janela flutuante sobre o jogo",
                color = tokens.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (app in quickApps) {
                    Row(
                        modifier = Modifier
                            .mouseHoverGlass(RoundedCornerShape(12.dp))
                            .liquidGlassSurface(RoundedCornerShape(12.dp))
                            .clickable { onLaunchFloatingApp(app) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AppBitmapIcon(bitmap = app.iconBitmap, label = app.label, sizeDp = 18)
                        Text(
                            text = app.label,
                            color = tokens.textPrimary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = tokens.specularMid)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Taxa de atualização (OnePlus Pad 2)",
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

        if (fgPkg.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Perfil de desempenho ($activeAppName)",
                    color = tokens.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val modes = listOf(
                        "battery" to "Economia",
                        "standard" to "Padrão",
                        "performance" to "Desempenho",
                    )
                    for ((modeKey, modeLabel) in modes) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .liquidGlassSurface(RoundedCornerShape(10.dp))
                                .clickable { onSetGameMode(fgPkg, modeKey) }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = modeLabel,
                                color = tokens.textPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = tokens.specularMid)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Recursos nativos OxygenOS",
                color = tokens.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                NativeActionPill(Icons.Rounded.Monitor, "Open Canvas", Modifier.weight(1f), onOpenOpenCanvas)
                NativeActionPill(Icons.Rounded.ViewSidebar, "Sidebar", Modifier.weight(1f), onOpenSmartSidebar)
                NativeActionPill(Icons.Rounded.Cast, "Transmitir", Modifier.weight(1f), onOpenWirelessCast)
            }
        }
    }
}

@Composable
private fun GameHubStatsLeaf() {
    val tokens = LocalOxyTokens.current
    val telemetry by TelemetryCollector.telemetry.collectAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(RoundedCornerShape(16.dp))
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        MiniStat("FPS", if (telemetry.fps >= 0) String.format(Locale.US, "%.0f", telemetry.fps) else "—", tokens.accentGreen)
        MiniStat("CPU", if (telemetry.cpuPercent >= 0) "${telemetry.cpuPercent.toInt()}%" else "—", tokens.accentCyan)
        MiniStat("GPU", if (telemetry.gpuPercent >= 0) "${telemetry.gpuPercent.toInt()}%" else "—", tokens.accentRed)
        MiniStat("TEMP", if (telemetry.peakTempC > 0) "${telemetry.peakTempC.toInt()}°C" else "—", tokens.accentAmber)
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color) {
    val tokens = LocalOxyTokens.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(label, color = tokens.textSecondary, fontSize = 10.sp)
    }
}

@Composable
private fun PanelSwitchRow(
    label: String,
    checked: Boolean,
    icon: ImageVector = Icons.Rounded.Speed,
    onCheckedChange: (Boolean) -> Unit,
) {
    val tokens = LocalOxyTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, null, tint = tokens.accentCyan, modifier = Modifier.size(16.dp))
            Text(label, color = tokens.textPrimary, fontSize = 12.sp)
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
private fun NativeActionPill(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    Column(
        modifier = modifier
            .mouseHoverGlass(RoundedCornerShape(12.dp))
            .liquidGlassSurface(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, null, tint = tokens.accentCyan, modifier = Modifier.size(16.dp))
        Text(label, color = tokens.textPrimary, fontSize = 10.sp, maxLines = 1)
    }
}
