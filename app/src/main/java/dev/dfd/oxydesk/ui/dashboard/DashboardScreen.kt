package dev.dfd.oxydesk.ui.dashboard

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.oxydesk.core.shizuku.ShizukuStatus
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.core.state.PermissionsSnapshot
import dev.dfd.oxydesk.core.telemetry.HardwareTelemetry
import dev.dfd.oxydesk.core.telemetry.TelemetryCollector
import dev.dfd.oxydesk.ui.theme.OxyColors
import java.util.Locale

@Composable
fun DashboardScreen(
    permissions: PermissionsSnapshot,
    onRefreshPermissions: () -> Unit,
    onRequestShizuku: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onRequestNotifications: () -> Unit,
    onToggleDesktopMode: (Boolean) -> Unit,
    onToggleGameHub: (Boolean) -> Unit,
    onToggleHud: (Boolean) -> Unit,
    onTestFreeformSettings: () -> Unit,
    onTestSideBySide: () -> Unit,
    onOpenStartMenu: () -> Unit,
) {
    val desktopActive by OxyDeskState.isDesktopModeActive.collectAsState()
    val gameHubEnabled by OxyDeskState.isGameHubEnabled.collectAsState()
    val hudVisible by OxyDeskState.isTelemetryHudVisible.collectAsState()
    val lastMsg by OxyDeskState.lastActionMessage.collectAsState()
    val telemetry by TelemetryCollector.telemetry.collectAsState()

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OxyColors.BgRoot)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Cabeçalho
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
                        .clip(RoundedCornerShape(14.dp))
                        .background(OxyColors.AccentRed),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.DesktopWindows, null, tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Column {
                    Text(
                        text = "OxyDesk",
                        color = OxyColors.TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Modo Desktop • Multijanela Freeform • Hub Gamer (OnePlus Pad 2)",
                        color = OxyColors.TextSecondary,
                        fontSize = 13.sp,
                    )
                }
            }

            IconButton(onClick = onRefreshPermissions) {
                Icon(Icons.Rounded.Refresh, "Atualizar status", tint = OxyColors.AccentCyan)
            }
        }

        if (lastMsg.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x2638BDF8))
                    .border(1.dp, OxyColors.AccentCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(text = lastMsg, color = OxyColors.AccentCyan, fontSize = 12.sp)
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
                    ControlsCard(
                        desktopActive = desktopActive,
                        gameHubEnabled = gameHubEnabled,
                        hudVisible = hudVisible,
                        onToggleDesktopMode = onToggleDesktopMode,
                        onToggleGameHub = onToggleGameHub,
                        onToggleHud = onToggleHud,
                        onTestFreeformSettings = onTestFreeformSettings,
                        onTestSideBySide = onTestSideBySide,
                        onOpenStartMenu = onOpenStartMenu,
                    )
                    TelemetryPreviewCard(telemetry)
                }

                Column(
                    modifier = Modifier.weight(0.9f),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    PermissionsCard(
                        permissions = permissions,
                        onRequestShizuku = onRequestShizuku,
                        onOpenShizukuApp = onOpenShizukuApp,
                        onOpenOverlaySettings = onOpenOverlaySettings,
                        onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                        onOpenUsageSettings = onOpenUsageSettings,
                        onRequestNotifications = onRequestNotifications,
                    )
                    DeviceAuditSummaryCard()
                }
            }
        } else {
            ControlsCard(
                desktopActive = desktopActive,
                gameHubEnabled = gameHubEnabled,
                hudVisible = hudVisible,
                onToggleDesktopMode = onToggleDesktopMode,
                onToggleGameHub = onToggleGameHub,
                onToggleHud = onToggleHud,
                onTestFreeformSettings = onTestFreeformSettings,
                onTestSideBySide = onTestSideBySide,
                onOpenStartMenu = onOpenStartMenu,
            )
            PermissionsCard(
                permissions = permissions,
                onRequestShizuku = onRequestShizuku,
                onOpenShizukuApp = onOpenShizukuApp,
                onOpenOverlaySettings = onOpenOverlaySettings,
                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                onOpenUsageSettings = onOpenUsageSettings,
                onRequestNotifications = onRequestNotifications,
            )
            TelemetryPreviewCard(telemetry)
            DeviceAuditSummaryCard()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControlsCard(
    desktopActive: Boolean,
    gameHubEnabled: Boolean,
    hudVisible: Boolean,
    onToggleDesktopMode: (Boolean) -> Unit,
    onToggleGameHub: (Boolean) -> Unit,
    onToggleHud: (Boolean) -> Unit,
    onTestFreeformSettings: () -> Unit,
    onTestSideBySide: () -> Unit,
    onOpenStartMenu: () -> Unit,
) {
    DashboardCard(title = "Controles Principais", icon = Icons.Rounded.DesktopWindows) {
        ModeSwitchRow(
            title = "Modo Desktop",
            subtitle = "Barra de tarefas persistente, Menu Iniciar e janelas livres",
            checked = desktopActive,
            icon = Icons.Rounded.DesktopWindows,
            onCheckedChange = onToggleDesktopMode,
        )
        HorizontalDivider(color = OxyColors.GlassBorder)
        ModeSwitchRow(
            title = "Modo Gamer (Puxador Lateral)",
            subtitle = "Aba discreta para abrir apps flutuantes, Hz e perfis de jogo",
            checked = gameHubEnabled,
            icon = Icons.Rounded.SportsEsports,
            onCheckedChange = onToggleGameHub,
        )
        HorizontalDivider(color = OxyColors.GlassBorder)
        ModeSwitchRow(
            title = "HUD de Telemetria ao Vivo",
            subtitle = "Exibe FPS, CPU, GPU, RAM, temperatura e consumo em W",
            checked = hudVisible,
            icon = Icons.Rounded.Speed,
            onCheckedChange = onToggleHud,
        )

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Ações rápidas e testes de janela",
            color = OxyColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onTestFreeformSettings,
                colors = ButtonDefaults.buttonColors(containerColor = OxyColors.AccentCyan),
            ) {
                Text("Abrir Configs Flutuante", color = Color(0xFF04131D), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(onClick = onTestSideBySide) {
                Text("Lado a Lado (2 janelas)", color = OxyColors.TextPrimary, fontSize = 12.sp)
            }
            OutlinedButton(onClick = onOpenStartMenu) {
                Text("Abrir Menu Iniciar", color = OxyColors.AccentCyan, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun TelemetryPreviewCard(t: HardwareTelemetry) {
    DashboardCard(title = "Telemetria Real do Hardware", icon = Icons.Rounded.Memory) {
        if (!t.shizukuConnected) {
            Text(
                text = "Shizuku desconectado: exibindo apenas RAM/Bateria básicos. Inicie o Shizuku para leitura real de FPS, CPU MHz, GPU Adreno e térmicos em UID 2000.",
                color = OxyColors.AccentAmber,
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
                color = OxyColors.AccentGreen,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = "CPU SD8G3",
                value = if (t.cpuPercent >= 0) "${t.cpuPercent.toInt()}%" else "—",
                sub = if (t.cpuPeakMhz > 0) "Pico ${t.cpuPeakMhz} MHz" else "",
                color = OxyColors.AccentCyan,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = t.gpuModel,
                value = if (t.gpuPercent >= 0) "${t.gpuPercent.toInt()}%" else "—",
                sub = if (t.gpuTempC > 0) "${t.gpuTempC.toInt()}°C • Clock SELinux" else "Clock SELinux",
                color = OxyColors.AccentRed,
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
                color = OxyColors.TextPrimary,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = "Temp CPU / Bat",
                value = if (t.cpuTempC > 0) String.format(Locale.US, "%.1f°C", t.cpuTempC) else "—",
                sub = if (t.batteryTempC > 0) String.format(Locale.US, "Bat %.1f°C", t.batteryTempC) else "",
                color = OxyColors.AccentAmber,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = "Bateria / Energia",
                value = if (t.batteryLevel >= 0) "${t.batteryLevel}%" else "—",
                sub = if (t.powerWatts >= 0) String.format(Locale.US, "%.1f W %s", t.powerWatts, if (t.isCharging) "(carga)" else "") else "",
                color = OxyColors.AccentGreen,
                modifier = Modifier.weight(1f),
            )
        }

        if (t.cpuClusters.isNotEmpty()) {
            Text(
                text = t.cpuClusters.joinToString("  •  ") { "${it.policy}: ${it.curMhz}/${it.maxMhz} MHz" },
                color = OxyColors.TextSecondary,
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
private fun DeviceAuditSummaryCard() {
    DashboardCard(title = "Capacidades Auditadas — OnePlus Pad 2", icon = Icons.Rounded.CheckCircle) {
        val items = listOf(
            "Sistema: Android 17 (SDK 37) • OxygenOS OPD2403 • SM8650 (SD 8 Gen 3)",
            "Tela: 3000×2120 (paisagem) • 30 / 48 / 50 / 60 / 90 / 120 / 144 Hz",
            "Janelas: Freeform (--windowingMode 5) e redimensionamento (am task resize) validados",
            "Telemetria UID 2000: cpufreq, /proc/stat, gpubusy, thermal_zone*, timestats FPS e battery",
            "Limitação SELinux real: clock GPU (kgsl-3d0/gpuclk) e power_supply/battery bloqueados",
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
                        .background(OxyColors.AccentCyan),
                )
                Text(text = line, color = OxyColors.TextSecondary, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun DashboardCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(OxyColors.SurfaceCard)
            .border(1.dp, OxyColors.GlassBorder, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, null, tint = OxyColors.AccentCyan, modifier = Modifier.size(18.dp))
            Text(
                text = title,
                color = OxyColors.TextPrimary,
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
            Icon(icon, null, tint = OxyColors.AccentCyan, modifier = Modifier.size(20.dp))
            Column {
                Text(title, color = OxyColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(subtitle, color = OxyColors.TextSecondary, fontSize = 11.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF04131D),
                checkedTrackColor = OxyColors.AccentCyan,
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(OxyColors.SurfaceElevated)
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
                tint = if (granted) OxyColors.AccentGreen else OxyColors.AccentAmber,
                modifier = Modifier.size(18.dp),
            )
            Column {
                Text(title, color = OxyColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(
                    text = status,
                    color = if (granted) OxyColors.AccentGreen else OxyColors.AccentAmber,
                    fontSize = 11.sp,
                )
            }
        }
        if (!granted) {
            OutlinedButton(onClick = onAction) {
                Text(actionLabel, color = OxyColors.AccentCyan, fontSize = 11.sp)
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
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(OxyColors.SurfaceElevated)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, color = OxyColors.TextSecondary, fontSize = 10.sp)
        Text(value, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        if (sub.isNotBlank()) {
            Text(sub, color = OxyColors.TextSecondary, fontSize = 10.sp)
        }
    }
}
