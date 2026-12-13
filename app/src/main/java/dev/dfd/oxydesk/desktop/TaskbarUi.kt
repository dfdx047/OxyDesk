package dev.dfd.oxydesk.desktop

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.core.telemetry.BatteryBadgeState
import dev.dfd.oxydesk.core.windowing.InstalledApp
import dev.dfd.oxydesk.core.windowing.RunningWindow
import dev.dfd.oxydesk.core.windowing.WindowPreset
import dev.dfd.oxydesk.ui.theme.LocalOxyTokens
import dev.dfd.oxydesk.ui.theme.liquidGlassSurface
import dev.dfd.oxydesk.ui.theme.mouseHoverGlass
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
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onRecents: () -> Unit,
    onExitDesktop: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    val isStartOpen by OxyDeskState.isStartMenuOpen.collectAsState()
    val installedApps by OxyDeskState.installedApps.collectAsState()
    val pinnedPkgs by OxyDeskState.pinnedPackages.collectAsState()
    val openWindows by OxyDeskState.openWindows.collectAsState()

    val appsByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }
    val pinnedApps = remember(pinnedPkgs, appsByPkg) { pinnedPkgs.mapNotNull { appsByPkg[it] } }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val dockWidthDp = (screenWidthDp * 0.84f).dp.coerceIn(560.dp, 1180.dp)

    Box(
        modifier = Modifier
            .width(dockWidthDp)
            .height(60.dp)
            .liquidGlassSurface(RoundedCornerShape(24.dp), elevated = true)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Botão Iniciar cápsula
            Row(
                modifier = Modifier
                    .height(38.dp)
                    .mouseHoverGlass(RoundedCornerShape(16.dp))
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        activeAccent = if (isStartOpen) tokens.accentCyan else tokens.accentRed,
                    )
                    .clickable(onClick = onToggleStartMenu)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = "Menu Iniciar",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Iniciar",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            // Navegação compacta
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar", tint = tokens.textSecondary, modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = onHome, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Home, "Área de Trabalho", tint = tokens.textSecondary, modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = onRecents, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.ViewCarousel, "Recentes", tint = tokens.textSecondary, modifier = Modifier.size(17.dp))
                }
            }

            GlassDivider()

            // Apps fixados + Janelas abertas (ocupa exatamente o espaço livre sem esmagar o tray)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (app in pinnedApps) {
                    val isRunning = openWindows.any { it.packageName == app.packageName }
                    TaskbarPinnedButton(
                        app = app,
                        isRunning = isRunning,
                        onClick = { onLaunchPinned(app) },
                    )
                }

                if (openWindows.isNotEmpty()) {
                    GlassDivider()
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

            GlassDivider()

            // System Tray + Gamer + Configs + Sair
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .mouseHoverGlass(RoundedCornerShape(14.dp))
                        .liquidGlassSurface(RoundedCornerShape(14.dp))
                        .clickable(onClick = onToggleGamePanel)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.SportsEsports, "Painel Gamer", tint = tokens.accentCyan, modifier = Modifier.size(16.dp))
                    Text("Gamer", color = tokens.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }

                Row(
                    modifier = Modifier
                        .height(38.dp)
                        .liquidGlassSurface(RoundedCornerShape(14.dp))
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Wifi, null, tint = tokens.textSecondary, modifier = Modifier.size(14.dp))
                    TaskbarBatteryLeaf()
                    TaskbarClockLeaf()
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .mouseHoverGlass(RoundedCornerShape(12.dp))
                        .liquidGlassSurface(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Settings, "Configurações do OxyDesk", tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .mouseHoverGlass(RoundedCornerShape(12.dp))
                        .liquidGlassSurface(RoundedCornerShape(12.dp), activeAccent = tokens.accentRed)
                        .clickable(onClick = onExitDesktop),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, "Ocultar Barra", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun GlassDivider() {
    val tokens = LocalOxyTokens.current
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(24.dp)
            .background(tokens.specularMid),
    )
}

/**
 * Composable folha isolado para o relógio: evita recompor a Taskbar inteira.
 */
@Composable
private fun TaskbarClockLeaf() {
    val tokens = LocalOxyTokens.current
    var nowText by remember { mutableStateOf(formatClock()) }
    var dateText by remember { mutableStateOf(formatDate()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowText = formatClock()
            dateText = formatDate()
            delay(15_000L)
        }
    }

    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.Center) {
        Text(nowText, color = tokens.textPrimary, fontSize = 11.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(dateText, color = tokens.textSecondary, fontSize = 9.sp, lineHeight = 10.sp)
    }
}

/**
 * Composable folha isolado para bateria passiva (zero polling).
 */
@Composable
private fun TaskbarBatteryLeaf() {
    val tokens = LocalOxyTokens.current
    val badge by BatteryBadgeState.badge.collectAsState()
    if (badge.level < 0) return

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = if (badge.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
            contentDescription = "Bateria",
            tint = if (badge.level <= 20) tokens.accentAmber else tokens.accentGreen,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = "${badge.level}%",
            color = tokens.textPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun TaskbarPinnedButton(
    app: InstalledApp,
    isRunning: Boolean,
    onClick: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    Column(
        modifier = Modifier
            .size(width = 40.dp, height = 40.dp)
            .mouseHoverGlass(RoundedCornerShape(13.dp))
            .liquidGlassSurface(
                shape = RoundedCornerShape(13.dp),
                activeAccent = if (isRunning) tokens.accentCyan else null,
            )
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
                .background(if (isRunning) tokens.accentCyan else Color.Transparent),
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
    val tokens = LocalOxyTokens.current
    var menuExpanded by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .height(38.dp)
                .widthIn(min = 96.dp, max = 160.dp)
                .mouseHoverGlass(RoundedCornerShape(14.dp))
                .liquidGlassSurface(
                    shape = RoundedCornerShape(14.dp),
                    activeAccent = if (window.visible) tokens.accentCyan else null,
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
                    color = tokens.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (window.isFreeform) "Livre" else "Tela cheia",
                    color = if (window.isFreeform) tokens.accentCyan else tokens.textSecondary,
                    fontSize = 9.sp,
                    maxLines = 1,
                )
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = tokens.glassElevatedBottom,
        ) {
            DropdownMenuItem(
                text = { Text("Trazer para frente", color = tokens.textPrimary) },
                onClick = {
                    menuExpanded = false
                    onFocus()
                },
            )
            HorizontalDivider(color = tokens.specularMid)
            for (preset in WindowPreset.entries) {
                DropdownMenuItem(
                    text = { Text("Ajustar: ${preset.labelPtBr}", color = tokens.textPrimary) },
                    onClick = {
                        menuExpanded = false
                        onSnap(preset)
                    },
                )
            }
            HorizontalDivider(color = tokens.specularMid)
            DropdownMenuItem(
                text = { Text("Fechar janela", color = Color(0xFFFDA4AF)) },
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
    val tokens = LocalOxyTokens.current
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = label,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(8.dp)),
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(tokens.glassElevatedTop),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label.take(1).uppercase(),
                color = tokens.accentCyan,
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
