// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.gamemode

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.oxydesk.core.gamemode.GameProfile
import dev.dfd.oxydesk.core.gamemode.HudLayoutStyle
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
    onSaveGameProfile: (GameProfile) -> Unit,
    onRemoveGameProfile: (String) -> Unit,
    onToggleFavoriteApp: (String) -> Unit,
    onOpenOpenCanvas: () -> Unit,
    onOpenSmartSidebar: () -> Unit,
    onOpenWirelessCast: () -> Unit,
    onClosePanel: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    val hudVisible by OxyDeskState.isTelemetryHudVisible.collectAsState()
    val hudLocked by OxyDeskState.isTelemetryHudLocked.collectAsState()
    val hudLayout by OxyDeskState.hudLayoutStyle.collectAsState()
    val taskbarForced by OxyDeskState.isTaskbarForcedInGame.collectAsState()
    val desktopActive by OxyDeskState.isDesktopModeActive.collectAsState()
    val fgPkg by OxyDeskState.foregroundPackage.collectAsState()
    val installedApps by OxyDeskState.installedApps.collectAsState()
    val favoritePkgs by OxyDeskState.favoriteGameFloatingApps.collectAsState()
    val selectedHz by OxyDeskState.selectedRefreshRateHz.collectAsState()
    val profiles by OxyDeskState.gameProfiles.collectAsState()
    val activeProfile by OxyDeskState.activeGameProfile.collectAsState()

    val appsByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }
    val favoriteApps = remember(favoritePkgs, appsByPkg, installedApps) {
        val favs = favoritePkgs.mapNotNull { appsByPkg[it] }
        if (favs.isNotEmpty()) favs.take(6) else installedApps.take(6)
    }
    val targetPkg = fgPkg.ifBlank { "com.android.settings" }
    val activeAppName = remember(targetPkg, appsByPkg) {
        appsByPkg[targetPkg]?.label ?: targetPkg
    }

    val existingProfile = profiles[targetPkg]
    var profileHz by remember(targetPkg, existingProfile) {
        mutableIntStateOf(existingProfile?.refreshRateHz ?: selectedHz)
    }
    var profileMode by remember(targetPkg, existingProfile) {
        mutableStateOf(existingProfile?.gameMode ?: "performance")
    }
    var profileAutoHud by remember(targetPkg, existingProfile) {
        mutableStateOf(existingProfile?.autoShowHud ?: true)
    }
    var profileHudLayout by remember(targetPkg, existingProfile) {
        mutableStateOf(existingProfile?.hudLayout ?: hudLayout)
    }
    var editingFavorites by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .width(366.dp)
            .heightIn(max = 780.dp)
            .liquidGlassSurface(RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp), elevated = true)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(11.dp),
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
                    text = if (activeProfile != null) {
                        "Perfil ativo: $activeAppName"
                    } else {
                        "Em foco: $activeAppName"
                    },
                    color = if (activeProfile != null) tokens.accentGreen else tokens.accentCyan,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onClosePanel, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Close, "Fechar painel", tint = tokens.textSecondary)
            }
        }

        GameHubStatsLeaf()

        // Controles de HUD e Taskbar in-game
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
                    label = "Mostrar Taskbar no jogo",
                    checked = taskbarForced,
                    icon = Icons.Rounded.Dock,
                    onCheckedChange = onToggleTaskbarInGame,
                )
            }
        }

        // Apps Flutuantes Favoritos (até 6)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Apps flutuantes favoritos (${favoriteApps.size}/6)",
                    color = tokens.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier
                        .liquidGlassSurface(RoundedCornerShape(8.dp))
                        .clickable { editingFavorites = !editingFavorites }
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (editingFavorites) Icons.Rounded.Check else Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = tokens.accentCyan,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = if (editingFavorites) "Concluir" else "Editar",
                        color = tokens.accentCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            if (editingFavorites) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp)
                        .liquidGlassSurface(RoundedCornerShape(14.dp))
                        .padding(8.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (app in installedApps.take(40)) {
                        val isFav = app.packageName in favoritePkgs
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleFavoriteApp(app.packageName) }
                                .padding(vertical = 4.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AppBitmapIcon(bitmap = app.iconBitmap, label = app.label, sizeDp = 18)
                                Text(app.label, color = tokens.textPrimary, fontSize = 11.sp, maxLines = 1)
                            }
                            if (isFav) {
                                Icon(Icons.Rounded.Check, null, tint = tokens.accentGreen, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (app in favoriteApps) {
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
        }

        HorizontalDivider(color = tokens.specularMid)

        // Perfil por Jogo persistido (Hz, Game Mode, HUD automático e layout)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Perfil por Jogo ($activeAppName)",
                color = tokens.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                val rates = listOf(0 to "Auto", 60 to "60", 90 to "90", 120 to "120", 144 to "144")
                for ((hz, label) in rates) {
                    val active = profileHz == hz
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(9.dp),
                                activeAccent = if (active) tokens.accentCyan else null,
                            )
                            .clickable {
                                profileHz = hz
                                onSetRefreshRate(hz)
                            }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (hz == 0) label else "${label}Hz",
                            color = if (active) Color.White else tokens.textPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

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
                    val active = profileMode == modeKey
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(9.dp),
                                activeAccent = if (active) tokens.accentRed else null,
                            )
                            .clickable {
                                profileMode = modeKey
                                onSetGameMode(targetPkg, modeKey)
                            }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = modeLabel,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (style in HudLayoutStyle.entries) {
                    val active = profileHudLayout == style
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(9.dp),
                                activeAccent = if (active) tokens.accentCyan else null,
                            )
                            .clickable {
                                profileHudLayout = style
                                OxyDeskState.setHudLayoutStyle(style)
                            }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = style.labelPtBr,
                            color = Color.White,
                            fontSize = 9.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            PanelSwitchRow(
                label = "Ligar HUD automático ao abrir",
                checked = profileAutoHud,
                onCheckedChange = { profileAutoHud = it },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .liquidGlassSurface(RoundedCornerShape(10.dp), activeAccent = tokens.accentGreen)
                        .clickable {
                            onSaveGameProfile(
                                GameProfile(
                                    packageName = targetPkg,
                                    refreshRateHz = profileHz,
                                    gameMode = profileMode,
                                    autoShowHud = profileAutoHud,
                                    hudLayout = profileHudLayout,
                                ),
                            )
                        }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text(" Salvar Perfil", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                if (existingProfile != null) {
                    Row(
                        modifier = Modifier
                            .liquidGlassSurface(RoundedCornerShape(10.dp), activeAccent = tokens.accentRed)
                            .clickable { onRemoveGameProfile(targetPkg) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, "Remover perfil", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // Atalhos nativos OxygenOS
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
