package dev.dfd.oxydesk.desktop

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.core.telemetry.TelemetryCollector
import dev.dfd.oxydesk.core.windowing.InstalledApp
import dev.dfd.oxydesk.core.windowing.RunningWindow
import dev.dfd.oxydesk.core.windowing.WindowPreset
import dev.dfd.oxydesk.ui.theme.OxyColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TaskbarUi(
    onToggleStartMenu: () -> Unit,
    onLaunchPinned: (InstalledApp) -> Unit,
    onFocusWindow: (RunningWindow) -> Unit,
    onSnapWindow: (RunningWindow, WindowPreset) -> Unit,
    onCloseWindow: (RunningWindow) -> Unit,
    onToggleGamePanel: () -> Unit,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onRecents: () -> Unit,
    onExitDesktop: () -> Unit,
) {
    val isStartOpen by OxyDeskState.isStartMenuOpen.collectAsState()
    val installedApps by OxyDeskState.installedApps.collectAsState()
    val pinnedPkgs by OxyDeskState.pinnedPackages.collectAsState()
    val openWindows by OxyDeskState.openWindows.collectAsState()
    val telemetry by TelemetryCollector.telemetry.collectAsState()

    val appsByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }
    val pinnedApps = remember(pinnedPkgs, appsByPkg) { pinnedPkgs.mapNotNull { appsByPkg[it] } }

    var nowText by remember { mutableStateOf(formatClock()) }
    var dateText by remember { mutableStateOf(formatDate()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowText = formatClock()
            dateText = formatDate()
            delay(15_000L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(OxyColors.GlassDark)
            .border(1.dp, OxyColors.GlassBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Botão Iniciar
            Row(
                modifier = Modifier
                    .height(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isStartOpen) OxyColors.AccentCyan else OxyColors.AccentRed.copy(alpha = 0.9f))
                    .clickable(onClick = onToggleStartMenu)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = "Menu Iniciar",
                    tint = if (isStartOpen) Color(0xFF06131D) else Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Iniciar",
                    color = if (isStartOpen) Color(0xFF06131D) else Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            // Controles rápidos de navegação
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar", tint = OxyColors.TextSecondary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onHome, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Home, "Início", tint = OxyColors.TextSecondary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onRecents, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.ViewCarousel, "Recentes", tint = OxyColors.TextSecondary, modifier = Modifier.size(18.dp))
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(26.dp)
                    .background(OxyColors.GlassBorder),
            )

            // Apps fixados + Janelas abertas
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (app in pinnedApps) {
                    val isOpen = openWindows.any { it.packageName == app.packageName }
                    TaskbarPinnedButton(
                        app = app,
                        isRunning = isOpen,
                        onClick = { onLaunchPinned(app) },
                    )
                }

                if (openWindows.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .width(1.dp)
                            .height(22.dp)
                            .background(OxyColors.GlassBorder),
                    )
                }

                for (window in openWindows) {
                    TaskbarWindowChip(
                        window = window,
                        onFocus = { onFocusWindow(window) },
                        onSnap = { preset -> onSnapWindow(window, preset) },
                        onClose = { onCloseWindow(window) },
                    )
                }
            }

            // System Tray + Gamer + Sair
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(OxyColors.SurfaceElevated)
                        .border(1.dp, OxyColors.GlassBorder, RoundedCornerShape(10.dp))
                        .clickable(onClick = onToggleGamePanel)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = "Painel Gamer",
                            tint = OxyColors.AccentCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Gamer",
                            color = OxyColors.TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x331E293B))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.DesktopWindows, null, tint = OxyColors.AccentGreen, modifier = Modifier.size(14.dp))
                    Icon(Icons.Rounded.Wifi, null, tint = OxyColors.TextSecondary, modifier = Modifier.size(14.dp))
                    if (telemetry.batteryLevel >= 0) {
                        Icon(
                            imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                            contentDescription = "Bateria",
                            tint = if (telemetry.batteryLevel <= 20) OxyColors.AccentAmber else OxyColors.AccentGreen,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "${telemetry.batteryLevel}%",
                            color = OxyColors.TextPrimary,
                            fontSize = 11.sp,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(nowText, color = OxyColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text(dateText, color = OxyColors.TextSecondary, fontSize = 9.sp)
                    }
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x33E11D48))
                        .clickable(onClick = onExitDesktop),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = "Sair do Modo Desktop",
                        tint = Color(0xFFFDA4AF),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskbarPinnedButton(
    app: InstalledApp,
    isRunning: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .size(width = 40.dp, height = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isRunning) Color(0x2838BDF8) else Color(0x18FFFFFF))
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AppBitmapIcon(bitmap = app.iconBitmap, label = app.label, sizeDp = 24)
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .size(width = if (isRunning) 12.dp else 4.dp, height = 2.5.dp)
                .clip(CircleShape)
                .background(if (isRunning) OxyColors.AccentCyan else Color.Transparent),
        )
    }
}

@Composable
private fun TaskbarWindowChip(
    window: RunningWindow,
    onFocus: () -> Unit,
    onSnap: (WindowPreset) -> Unit,
    onClose: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .height(36.dp)
                .widthIn(min = 96.dp, max = 165.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (window.visible) Color(0x3038BDF8) else Color(0x1EFFFFFF))
                .border(
                    width = 1.dp,
                    color = if (window.visible) OxyColors.AccentCyan.copy(alpha = 0.55f) else OxyColors.GlassBorder,
                    shape = RoundedCornerShape(10.dp),
                )
                .clickable { menuExpanded = true }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppBitmapIcon(bitmap = window.iconBitmap, label = window.label, sizeDp = 20)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = window.label,
                    color = OxyColors.TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (window.isFreeform) "Livre" else "Tela cheia",
                    color = if (window.isFreeform) OxyColors.AccentCyan else OxyColors.TextSecondary,
                    fontSize = 9.sp,
                    maxLines = 1,
                )
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = OxyColors.SurfaceElevated,
        ) {
            DropdownMenuItem(
                text = { Text("Trazer para frente", color = OxyColors.TextPrimary) },
                onClick = {
                    menuExpanded = false
                    onFocus()
                },
            )
            HorizontalDivider(color = OxyColors.GlassBorder)
            for (preset in WindowPreset.entries) {
                DropdownMenuItem(
                    text = { Text("Ajustar: ${preset.labelPtBr}", color = OxyColors.TextPrimary) },
                    onClick = {
                        menuExpanded = false
                        onSnap(preset)
                    },
                )
            }
            HorizontalDivider(color = OxyColors.GlassBorder)
            DropdownMenuItem(
                text = { Text("Fechar aplicativo", color = Color(0xFFFDA4AF)) },
                leadingIcon = { Icon(Icons.Rounded.Close, null, tint = Color(0xFFFDA4AF)) },
                onClick = {
                    menuExpanded = false
                    onClose()
                },
            )
        }
    }
}

@Composable
fun AppBitmapIcon(bitmap: Bitmap?, label: String, sizeDp: Int) {
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = label,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(6.dp)),
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(OxyColors.SurfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label.take(1).uppercase(),
                color = OxyColors.AccentCyan,
                fontSize = (sizeDp * 0.45f).sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

private fun formatClock(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun formatDate(): String =
    SimpleDateFormat("dd/MM", Locale.getDefault()).format(Date())
