// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.ui.dashboard

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.oxydesk.core.display.DisplayMonitor
import dev.dfd.oxydesk.core.gamemode.HudLayoutStyle
import dev.dfd.oxydesk.core.shizuku.ShizukuStatus
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.core.state.PermissionsSnapshot
import dev.dfd.oxydesk.core.state.TaskbarAlignment
import dev.dfd.oxydesk.core.state.TaskbarDensity
import dev.dfd.oxydesk.core.state.TaskbarStyle
import dev.dfd.oxydesk.core.telemetry.TelemetryCollector
import dev.dfd.oxydesk.ui.theme.LocalOxyTokens
import dev.dfd.oxydesk.ui.theme.OxyVisualTheme
import dev.dfd.oxydesk.ui.theme.liquidGlassSurface
import dev.dfd.oxydesk.ui.theme.mouseHoverGlass
import java.util.Locale

@Composable
fun DashboardScreen(
    permissions: PermissionsSnapshot,
    isOxyDeskDefaultHome: Boolean,
    currentHomeLabel: String,
    onRefreshPermissions: () -> Unit,
    onRequestShizuku: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onRequestNotifications: () -> Unit,
    onChooseDefaultHome: () -> Unit,
    onOpenDesktopHome: () -> Unit,
    onSelectVisualTheme: (OxyVisualTheme) -> Unit,
    onToggleDesktopMode: (Boolean) -> Unit,
    onToggleAutoHide: (Boolean) -> Unit,
    onToggleGameHub: (Boolean) -> Unit,
    onToggleHud: (Boolean) -> Unit,
    onSelectHudLayout: (HudLayoutStyle) -> Unit,
    onSelectDisplay: (Int) -> Unit,
    onRemoveGameProfile: (String) -> Unit,
    onTestFreeformSettings: () -> Unit,
    onTestSideBySide: () -> Unit,
    onOpenStartMenu: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    val desktopActive by OxyDeskState.isDesktopModeActive.collectAsState()
    val autoHideEnabled by OxyDeskState.isTaskbarAutoHideEnabled.collectAsState()
    val gameHubEnabled by OxyDeskState.isGameHubEnabled.collectAsState()
    val hudVisible by OxyDeskState.isTelemetryHudVisible.collectAsState()
    val hudLayout by OxyDeskState.hudLayoutStyle.collectAsState()
    val visualTheme by OxyDeskState.visualTheme.collectAsState()
    val lastMsg by OxyDeskState.lastActionMessage.collectAsState()

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val rootBg = if (visualTheme == OxyVisualTheme.LIQUID_GLASS) {
        Brush.radialGradient(colors = listOf(Color(0xFF10203A), tokens.bgRoot))
    } else {
        Brush.verticalGradient(listOf(tokens.bgRoot, tokens.bgRoot))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(rootBg)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .liquidGlassSurface(RoundedCornerShape(15.dp), activeAccent = tokens.accentRed),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.DesktopWindows, null, tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Column {
                    Text("OxyDesk", color = tokens.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Modo Desktop DeX • Launcher Home • Hub Gamer (${visualTheme.labelPtBr})",
                        color = tokens.textSecondary,
                        fontSize = 13.sp,
                    )
                }
            }

            IconButton(onClick = onRefreshPermissions) {
                Icon(Icons.Rounded.Refresh, "Atualizar status", tint = tokens.accentCyan)
            }
        }

        if (lastMsg.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(RoundedCornerShape(14.dp), activeAccent = tokens.accentCyan)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                Text(text = lastMsg, color = tokens.textPrimary, fontSize = 12.sp)
            }
        }

        if (isLandscape) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1.1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    HomeLauncherCard(isOxyDeskDefaultHome, currentHomeLabel, onChooseDefaultHome, onOpenDesktopHome)
                    ControlsCard(
                        desktopActive = desktopActive,
                        autoHideEnabled = autoHideEnabled,
                        gameHubEnabled = gameHubEnabled,
                        hudVisible = hudVisible,
                        hudLayout = hudLayout,
                        onToggleDesktopMode = onToggleDesktopMode,
                        onToggleAutoHide = onToggleAutoHide,
                        onToggleGameHub = onToggleGameHub,
                        onToggleHud = onToggleHud,
                        onSelectHudLayout = onSelectHudLayout,
                        onTestFreeformSettings = onTestFreeformSettings,
                        onTestSideBySide = onTestSideBySide,
                        onOpenStartMenu = onOpenStartMenu,
                    )
                    TelemetryPreviewCard()
                }

                Column(
                    modifier = Modifier.weight(0.9f),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    DisplayTargetCard(onSelectDisplay)
                    TaskbarCustomizeCard()
                    ThemeSelectorCard(visualTheme, onSelectVisualTheme)
                    GameProfilesCard(onRemoveGameProfile)
                    PermissionsCard(
                        permissions = permissions,
                        onRequestShizuku = onRequestShizuku,
                        onOpenShizukuApp = onOpenShizukuApp,
                        onOpenOverlaySettings = onOpenOverlaySettings,
                        onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                        onOpenUsageSettings = onOpenUsageSettings,
                        onRequestNotifications = onRequestNotifications,
                    )
                    ShortcutsSummaryCard()
                }
            }
        } else {
            HomeLauncherCard(isOxyDeskDefaultHome, currentHomeLabel, onChooseDefaultHome, onOpenDesktopHome)
            ControlsCard(
                desktopActive = desktopActive,
                autoHideEnabled = autoHideEnabled,
                gameHubEnabled = gameHubEnabled,
                hudVisible = hudVisible,
                hudLayout = hudLayout,
                onToggleDesktopMode = onToggleDesktopMode,
                onToggleAutoHide = onToggleAutoHide,
                onToggleGameHub = onToggleGameHub,
                onToggleHud = onToggleHud,
                onSelectHudLayout = onSelectHudLayout,
                onTestFreeformSettings = onTestFreeformSettings,
                onTestSideBySide = onTestSideBySide,
                onOpenStartMenu = onOpenStartMenu,
            )
            DisplayTargetCard(onSelectDisplay)
            TaskbarCustomizeCard()
            ThemeSelectorCard(visualTheme, onSelectVisualTheme)
            GameProfilesCard(onRemoveGameProfile)
            PermissionsCard(
                permissions = permissions,
                onRequestShizuku = onRequestShizuku,
                onOpenShizukuApp = onOpenShizukuApp,
                onOpenOverlaySettings = onOpenOverlaySettings,
                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                onOpenUsageSettings = onOpenUsageSettings,
                onRequestNotifications = onRequestNotifications,
            )
            TelemetryPreviewCard()
            ShortcutsSummaryCard()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeLauncherCard(
    isOxyDeskDefaultHome: Boolean,
    currentHomeLabel: String,
    onChooseDefaultHome: () -> Unit,
    onOpenDesktopHome: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    DashboardCard(
        title = "Launcher Padrão do Tablet",
        icon = Icons.Rounded.Home,
        accent = if (isOxyDeskDefaultHome) tokens.accentGreen else tokens.accentCyan,
    ) {
        Text(
            text = if (isOxyDeskDefaultHome) {
                "OxyDesk está definido como Home padrão — o botão Início abre sua Área de Trabalho com Taskbar Liquid Glass."
            } else {
                "Home atual: $currentHomeLabel. Você pode alternar para o OxyDesk quando quiser nas configurações de início."
            },
            color = tokens.textSecondary,
            fontSize = 12.sp,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onChooseDefaultHome,
                colors = ButtonDefaults.buttonColors(containerColor = tokens.accentCyan),
            ) {
                Text("Escolher Launcher Padrão", color = Color(0xFF04131D), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(onClick = onOpenDesktopHome) {
                Text("Abrir Área de Trabalho", color = tokens.textPrimary, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun DisplayTargetCard(onSelectDisplay: (Int) -> Unit) {
    val tokens = LocalOxyTokens.current
    val displays by DisplayMonitor.displays.collectAsState()
    val targetDisplayId by OxyDeskState.targetDisplayId.collectAsState()

    DashboardCard(title = "Tela / Monitor Externo (USB-C / HDMI)", icon = Icons.Rounded.Monitor) {
        if (displays.isEmpty()) {
            Text("Detectando telas disponíveis...", color = tokens.textSecondary, fontSize = 12.sp)
        } else {
            val hasExternal = displays.any { it.isExternal }
            Text(
                text = if (hasExternal) {
                    "Monitor externo detectado! Escolha em qual display o OxyDesk abrirá as janelas."
                } else {
                    "Nenhum monitor externo conectado no momento. Conecte via USB-C/HDMI para habilitar o alvo externo automaticamente."
                },
                color = tokens.textSecondary,
                fontSize = 12.sp,
            )
            for (disp in displays) {
                val active = disp.displayId == targetDisplayId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .mouseHoverGlass(RoundedCornerShape(14.dp))
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            activeAccent = if (active) tokens.accentCyan else null,
                        )
                        .clickable { onSelectDisplay(disp.displayId) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(disp.summaryPtBr, color = tokens.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text(
                        text = if (active) "Ativo" else "Selecionar",
                        color = if (active) tokens.accentGreen else tokens.accentCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeSelectorCard(
    currentTheme: OxyVisualTheme,
    onSelectTheme: (OxyVisualTheme) -> Unit,
) {
    val tokens = LocalOxyTokens.current
    DashboardCard(title = "Aparência e Vidro", icon = Icons.Rounded.Palette) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (theme in OxyVisualTheme.entries) {
                val active = theme == currentTheme
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .mouseHoverGlass(RoundedCornerShape(14.dp))
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            activeAccent = if (active) tokens.accentCyan else null,
                        )
                        .clickable { onSelectTheme(theme) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = theme.labelPtBr,
                        color = if (active) Color.White else tokens.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskbarCustomizeCard() {
    val tokens = LocalOxyTokens.current
    val config by OxyDeskState.taskbarConfig.collectAsState()

    DashboardCard(
        title = "Personalizar Taskbar",
        icon = Icons.Rounded.Tune,
        accent = tokens.accentCyan,
    ) {
        Text("Estilo Visual", color = tokens.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (style in TaskbarStyle.entries) {
                val active = config.style == style
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .mouseHoverGlass(RoundedCornerShape(12.dp))
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(12.dp),
                            activeAccent = if (active) tokens.accentCyan else null,
                        )
                        .clickable { OxyDeskState.updateTaskbarConfig { it.copy(style = style) } }
                        .padding(horizontal = 8.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = style.labelPtBr,
                        color = if (active) Color.White else tokens.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Text("Alinhamento dos Ícones", color = tokens.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (alignment in TaskbarAlignment.entries) {
                val active = config.alignment == alignment
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .mouseHoverGlass(RoundedCornerShape(12.dp))
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(12.dp),
                            activeAccent = if (active) tokens.accentCyan else null,
                        )
                        .clickable { OxyDeskState.updateTaskbarConfig { it.copy(alignment = alignment) } }
                        .padding(horizontal = 8.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = alignment.labelPtBr,
                        color = if (active) Color.White else tokens.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Text("Tamanho / Densidade", color = tokens.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (density in TaskbarDensity.entries) {
                val active = config.density == density
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .mouseHoverGlass(RoundedCornerShape(12.dp))
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(12.dp),
                            activeAccent = if (active) tokens.accentCyan else null,
                        )
                        .clickable { OxyDeskState.updateTaskbarConfig { it.copy(density = density) } }
                        .padding(horizontal = 6.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${density.labelPtBr} (${density.heightDp}dp)",
                        color = if (active) Color.White else tokens.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        HorizontalDivider(color = tokens.specularMid)
        Text("Itens Visíveis na Taskbar", color = tokens.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)

        CompactToggleRow(
            label = "Botão de Layouts / Tiling",
            checked = config.showLayoutButton,
            onCheckedChange = { v -> OxyDeskState.updateTaskbarConfig { it.copy(showLayoutButton = v) } },
        )
        CompactToggleRow(
            label = "Botão Mostrar Área de Trabalho",
            checked = config.showDesktopButton,
            onCheckedChange = { v -> OxyDeskState.updateTaskbarConfig { it.copy(showDesktopButton = v) } },
        )
        CompactToggleRow(
            label = "Relógio no System Tray",
            checked = config.showClock,
            onCheckedChange = { v -> OxyDeskState.updateTaskbarConfig { it.copy(showClock = v) } },
        )
        CompactToggleRow(
            label = "Data abaixo do Relógio",
            checked = config.showDate,
            onCheckedChange = { v -> OxyDeskState.updateTaskbarConfig { it.copy(showDate = v) } },
        )
        CompactToggleRow(
            label = "Porcentagem de Bateria",
            checked = config.showBattery,
            onCheckedChange = { v -> OxyDeskState.updateTaskbarConfig { it.copy(showBattery = v) } },
        )
        CompactToggleRow(
            label = "Indicador de Wi-Fi / Rede",
            checked = config.showWifi,
            onCheckedChange = { v -> OxyDeskState.updateTaskbarConfig { it.copy(showWifi = v) } },
        )
        CompactToggleRow(
            label = "Mini-Telemetria (FPS / Temp) no Tray",
            checked = config.showMiniTelemetry,
            onCheckedChange = { v -> OxyDeskState.updateTaskbarConfig { it.copy(showMiniTelemetry = v) } },
        )

        HorizontalDivider(color = tokens.specularMid)
        Text("Comportamento e Abertura de Apps", color = tokens.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)

        CompactToggleRow(
            label = "Ocultar Taskbar em tela cheia (Auto-Hide)",
            checked = config.autoHideInFullscreen,
            onCheckedChange = { v -> OxyDeskState.updateTaskbarConfig { it.copy(autoHideInFullscreen = v) } },
        )
        CompactToggleRow(
            label = "Abrir apps em Tela Cheia",
            checked = config.launchAppsInFullscreen,
            onCheckedChange = { v -> OxyDeskState.updateTaskbarConfig { it.copy(launchAppsInFullscreen = v) } },
        )
    }
}

@Composable
private fun CompactToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val tokens = LocalOxyTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            color = tokens.textPrimary,
            fontSize = 12.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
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
private fun GameProfilesCard(onRemoveGameProfile: (String) -> Unit) {
    val tokens = LocalOxyTokens.current
    val profiles by OxyDeskState.gameProfiles.collectAsState()
    val installedApps by OxyDeskState.installedApps.collectAsState()
    val appsByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }

    DashboardCard(title = "Perfis por Jogo (${profiles.size})", icon = Icons.Rounded.SportsEsports) {
        if (profiles.isEmpty()) {
            Text(
                text = "Nenhum perfil salvo ainda. Abra o Painel Gamer sobre qualquer jogo para salvar Hz, Modo de Desempenho e HUD automático.",
                color = tokens.textSecondary,
                fontSize = 12.sp,
            )
        } else {
            for (profile in profiles.values) {
                val label = appsByPkg[profile.packageName]?.label ?: profile.packageName
                val hzLabel = if (profile.refreshRateHz == 0) "Auto" else "${profile.refreshRateHz}Hz"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(RoundedCornerShape(14.dp), elevated = true)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, color = tokens.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(
                            text = "$hzLabel • ${profile.gameMode} • HUD: ${if (profile.autoShowHud) profile.hudLayout.labelPtBr else "Manual"}",
                            color = tokens.accentCyan,
                            fontSize = 11.sp,
                        )
                    }
                    IconButton(onClick = { onRemoveGameProfile(profile.packageName) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, "Remover perfil", tint = Color(0xFFFDA4AF), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControlsCard(
    desktopActive: Boolean,
    autoHideEnabled: Boolean,
    gameHubEnabled: Boolean,
    hudVisible: Boolean,
    hudLayout: HudLayoutStyle,
    onToggleDesktopMode: (Boolean) -> Unit,
    onToggleAutoHide: (Boolean) -> Unit,
    onToggleGameHub: (Boolean) -> Unit,
    onToggleHud: (Boolean) -> Unit,
    onSelectHudLayout: (HudLayoutStyle) -> Unit,
    onTestFreeformSettings: () -> Unit,
    onTestSideBySide: () -> Unit,
    onOpenStartMenu: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    DashboardCard(title = "Controles Principais", icon = Icons.Rounded.DesktopWindows) {
        ModeSwitchRow(
            title = "Modo Desktop",
            subtitle = "Floating Liquid Glass Dock, Menu Iniciar e Central de Controle",
            checked = desktopActive,
            icon = Icons.Rounded.DesktopWindows,
            onCheckedChange = onToggleDesktopMode,
        )
        HorizontalDivider(color = tokens.specularMid)
        ModeSwitchRow(
            title = "Ocultar Taskbar sempre (Auto-Hide global)",
            subtitle = "Recolhe na borda inferior em qualquer tela e revela ao encostar o mouse ou deslizar",
            checked = autoHideEnabled,
            icon = Icons.Rounded.Dock,
            onCheckedChange = onToggleAutoHide,
        )
        HorizontalDivider(color = tokens.specularMid)
        ModeSwitchRow(
            title = "Modo Gamer (Puxador Lateral)",
            subtitle = "Perfis por jogo, favoritos flutuantes e troca rápida de Hz",
            checked = gameHubEnabled,
            icon = Icons.Rounded.SportsEsports,
            onCheckedChange = onToggleGameHub,
        )
        HorizontalDivider(color = tokens.specularMid)
        ModeSwitchRow(
            title = "HUD de Telemetria ao Vivo",
            subtitle = "Exibe FPS, CPU, GPU, RAM, temperatura e consumo em W",
            checked = hudVisible,
            icon = Icons.Rounded.Speed,
            onCheckedChange = onToggleHud,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Estilo HUD:", color = tokens.textSecondary, fontSize = 12.sp, maxLines = 1, softWrap = false)
            for (style in HudLayoutStyle.entries) {
                val active = hudLayout == style
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(10.dp),
                            activeAccent = if (active) tokens.accentCyan else null,
                        )
                        .clickable { onSelectHudLayout(style) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = style.labelPtBr,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Ações rápidas e testes de janela",
            color = tokens.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onTestFreeformSettings,
                colors = ButtonDefaults.buttonColors(containerColor = tokens.accentCyan),
            ) {
                Text("Abrir Configs Flutuante", color = Color(0xFF04131D), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(onClick = onTestSideBySide) {
                Text("Lado a Lado (2 janelas)", color = tokens.textPrimary, fontSize = 12.sp)
            }
            OutlinedButton(onClick = onOpenStartMenu) {
                Text("Abrir Menu Iniciar", color = tokens.accentCyan, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun TelemetryPreviewCard() {
    val tokens = LocalOxyTokens.current
    val t by TelemetryCollector.telemetry.collectAsState()

    DashboardCard(title = "Telemetria Real do Hardware", icon = Icons.Rounded.Memory) {
        if (!t.shizukuConnected) {
            Text(
                text = "Shizuku desconectado: exibindo apenas RAM/Bateria locais. Inicie o Shizuku para leitura real de FPS, CPU MHz, GPU Adreno e térmicos em UID 2000.",
                color = tokens.accentAmber,
                fontSize = 12.sp,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatTile(
                label = "FPS / Tela",
                value = if (t.fps >= 0) "${t.fps.toInt()} fps" else "—",
                sub = if (t.displayRefreshHz > 0) "${t.displayRefreshHz} Hz" else "",
                color = tokens.accentGreen,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = "CPU SD8G3",
                value = if (t.cpuPercent >= 0) "${t.cpuPercent.toInt()}%" else "—",
                sub = if (t.cpuPeakMhz > 0) "Pico ${t.cpuPeakMhz} MHz" else "",
                color = tokens.accentCyan,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = t.gpuModel,
                value = if (t.gpuPercent >= 0) "${t.gpuPercent.toInt()}%" else "—",
                sub = if (t.gpuTempC > 0) "${t.gpuTempC.toInt()}°C • Clock SELinux" else "Clock SELinux",
                color = tokens.accentRed,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatTile(
                label = "Memória RAM",
                value = if (t.ramTotalMb > 0) String.format(Locale.US, "%.1f GB", t.ramUsedMb / 1024.0) else "—",
                sub = if (t.ramTotalMb > 0) String.format(Locale.US, "de %.1f GB", t.ramTotalMb / 1024.0) else "",
                color = tokens.textPrimary,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = "Temp CPU / Bat",
                value = if (t.cpuTempC > 0) String.format(Locale.US, "%.1f°C", t.cpuTempC) else "—",
                sub = if (t.batteryTempC > 0) String.format(Locale.US, "Bat %.1f°C", t.batteryTempC) else "",
                color = tokens.accentAmber,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = "Bateria / Energia",
                value = if (t.batteryLevel >= 0) "${t.batteryLevel}%" else "—",
                sub = if (t.powerWatts >= 0) String.format(Locale.US, "%.1f W %s", t.powerWatts, if (t.isCharging) "(carga)" else "") else "",
                color = tokens.accentGreen,
                modifier = Modifier.weight(1f),
            )
        }

        if (t.cpuClusters.isNotEmpty()) {
            Text(
                text = t.cpuClusters.joinToString("  •  ") { "${it.policy}: ${it.curMhz}/${it.maxMhz} MHz" },
                color = tokens.textSecondary,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun PermissionsCard(
    permissions: PermissionsSnapshot,
    onRequestShizuku: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onRequestNotifications: () -> Unit,
) {
    DashboardCard(title = "Permissões e Privilégios (Zero Root)", icon = Icons.Rounded.Security) {
        val shizukuOk = permissions.shizukuStatus == ShizukuStatus.CONNECTED
        val shizukuActionLabel = when (permissions.shizukuStatus) {
            ShizukuStatus.CONNECTED -> "Conectado"
            ShizukuStatus.PERMISSION_REQUIRED -> "Autorizar"
            ShizukuStatus.NOT_RUNNING -> "Abrir Shizuku"
            ShizukuStatus.NOT_INSTALLED -> "Instalar"
            ShizukuStatus.CONNECTING -> "Conectando"
        }
        PermissionRow(
            title = "Shizuku (UID 2000)",
            status = permissions.shizukuStatus.labelPtBr,
            granted = shizukuOk,
            actionLabel = shizukuActionLabel,
            onAction = {
                when (permissions.shizukuStatus) {
                    ShizukuStatus.PERMISSION_REQUIRED -> onRequestShizuku()
                    ShizukuStatus.NOT_RUNNING -> onOpenShizukuApp()
                    else -> onRequestShizuku()
                }
            },
        )
        PermissionRow(
            title = "Sobreposição (Overlay)",
            status = if (permissions.hasOverlay) "Concedida" else "Pendente",
            granted = permissions.hasOverlay,
            actionLabel = "Configurar",
            onAction = onOpenOverlaySettings,
        )
        PermissionRow(
            title = "Serviço de Acessibilidade",
            status = if (permissions.hasAccessibility) "Ativo" else "Inativo",
            granted = permissions.hasAccessibility,
            actionLabel = "Ativar",
            onAction = onOpenAccessibilitySettings,
        )
        PermissionRow(
            title = "Acesso de Uso de Apps",
            status = if (permissions.hasUsageStats) "Concedido" else "Pendente",
            granted = permissions.hasUsageStats,
            actionLabel = "Permitir",
            onAction = onOpenUsageSettings,
        )
        PermissionRow(
            title = "Notificações",
            status = if (permissions.hasNotifications) "Permitidas" else "Pendente",
            granted = permissions.hasNotifications,
            actionLabel = "Permitir",
            onAction = onRequestNotifications,
        )
    }
}

@Composable
private fun ShortcutsSummaryCard() {
    val tokens = LocalOxyTokens.current
    DashboardCard(title = "Atalhos de Teclado Físico (DeX)", icon = Icons.Rounded.Keyboard) {
        val items = listOf(
            "Win / Meta (toque único) ou Alt+Espaço → Abrir/Fechar Menu Iniciar",
            "Alt + Tab → Alternador visual Liquid Glass entre janelas",
            "Meta + Setas (Esq / Dir / Cima / Baixo) → Tiling / Maximizar / Centralizar",
            "Meta + D → Mostrar Área de Trabalho  •  Alt + F4 → Fechar janela ativa",
        )
        for (line in items) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(tokens.accentCyan),
                )
                Text(text = line, color = tokens.textSecondary, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun DashboardCard(
    title: String,
    icon: ImageVector,
    accent: Color? = null,
    content: @Composable () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(RoundedCornerShape(22.dp), activeAccent = accent)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, null, tint = accent ?: tokens.accentCyan, modifier = Modifier.size(18.dp))
            Text(
                text = title,
                color = tokens.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        content()
    }
}

@Composable
private fun ModeSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    icon: ImageVector,
    onCheckedChange: (Boolean) -> Unit,
) {
    val tokens = LocalOxyTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, null, tint = tokens.accentCyan, modifier = Modifier.size(20.dp))
            Column {
                Text(title, color = tokens.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(subtitle, color = tokens.textSecondary, fontSize = 11.sp)
            }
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
private fun PermissionRow(
    title: String,
    status: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(RoundedCornerShape(14.dp), elevated = true)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = null,
                tint = if (granted) tokens.accentGreen else tokens.accentAmber,
                modifier = Modifier.size(18.dp),
            )
            Column {
                Text(title, color = tokens.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(
                    text = status,
                    color = if (granted) tokens.accentGreen else tokens.accentAmber,
                    fontSize = 11.sp,
                )
            }
        }
        if (!granted) {
            OutlinedButton(onClick = onAction) {
                Text(actionLabel, color = tokens.accentCyan, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    sub: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOxyTokens.current
    Column(
        modifier = modifier
            .liquidGlassSurface(RoundedCornerShape(14.dp), elevated = true)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, color = tokens.textSecondary, fontSize = 10.sp)
        Text(value, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        if (sub.isNotBlank()) {
            Text(sub, color = tokens.textSecondary, fontSize = 10.sp)
        }
    }
}
