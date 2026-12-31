// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.desktop

import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewQuilt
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.core.state.TaskbarAlignment
import dev.dfd.oxydesk.core.state.TaskbarConfig
import dev.dfd.oxydesk.core.state.TaskbarDensity
import dev.dfd.oxydesk.core.state.TaskbarStyle
import dev.dfd.oxydesk.core.telemetry.BatteryBadgeState
import dev.dfd.oxydesk.core.telemetry.TelemetryCollector
import dev.dfd.oxydesk.core.windowing.InstalledApp
import dev.dfd.oxydesk.core.windowing.RunningWindow
import dev.dfd.oxydesk.core.windowing.WindowLayoutPreset
import dev.dfd.oxydesk.core.windowing.WindowPreset
import dev.dfd.oxydesk.ui.theme.LocalOxyTokens
import dev.dfd.oxydesk.ui.theme.liquidGlassSurface
import dev.dfd.oxydesk.ui.theme.mouseHoverGlass
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TaskbarUi(
    onToggleStartMenu: () -> Unit,
    onLaunchPinned: (InstalledApp) -> Unit,
    onFocusWindow: (RunningWindow) -> Unit,
    onMinimizeWindow: (RunningWindow) -> Unit,
    onSnapWindow: (RunningWindow, WindowPreset) -> Unit,
    onTogglePin: (String) -> Unit,
    onCloseWindow: (RunningWindow) -> Unit,
    onApplyLayout: (WindowLayoutPreset) -> Unit,
    onToggleControlCenter: () -> Unit,
    onToggleGamePanel: () -> Unit,
    onOpenAltTab: () -> Unit,
    onOpenSettings: () -> Unit,
    onShowDesktop: () -> Unit,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onRecents: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    val config by OxyDeskState.taskbarConfig.collectAsState()
    val isStartOpen by OxyDeskState.isStartMenuOpen.collectAsState()
    val isControlCenterOpen by OxyDeskState.isControlCenterOpen.collectAsState()
    val installedApps by OxyDeskState.installedApps.collectAsState()
    val pinnedPkgs by OxyDeskState.pinnedPackages.collectAsState()
    val openWindows by OxyDeskState.openWindows.collectAsState()
    val fgPkg by OxyDeskState.foregroundPackage.collectAsState()

    val appsByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }
    val pinnedApps = remember(pinnedPkgs, appsByPkg) { pinnedPkgs.mapNotNull { appsByPkg[it] } }
    val windowsByPkg = remember(openWindows) { openWindows.associateBy { it.packageName } }
    val dynamicWindows = remember(openWindows, pinnedPkgs) {
        val pinnedSet = pinnedPkgs.toSet()
        openWindows.filter { it.packageName !in pinnedSet }
    }

    var layoutMenuOpen by remember { mutableStateOf(false) }

    val barHeightDp = config.density.heightDp.dp
    val isCompact = config.density == TaskbarDensity.COMPACT
    val controlHeightDp = when (config.density) {
        TaskbarDensity.COMPACT -> 30.dp
        TaskbarDensity.STANDARD -> 34.dp
        TaskbarDensity.LARGE -> 38.dp
    }
    val iconSlotSizeDp = when (config.density) {
        TaskbarDensity.COMPACT -> 34.dp
        TaskbarDensity.STANDARD -> 38.dp
        TaskbarDensity.LARGE -> 42.dp
    }
    val appIconDp = when (config.density) {
        TaskbarDensity.COMPACT -> 19
        TaskbarDensity.STANDARD -> 22
        TaskbarDensity.LARGE -> 24
    }
    val isFixedBar = config.style == TaskbarStyle.FIXED_BAR

    val barContainerModifier = if (isFixedBar) {
        Modifier
            .fillMaxWidth()
            .height(barHeightDp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(tokens.glassElevatedTop, tokens.glassElevatedBottom),
                ),
            )
    } else {
        Modifier
            .fillMaxWidth()
            .height(barHeightDp)
            .liquidGlassSurface(RoundedCornerShape(22.dp), elevated = true)
    }

    Box(
        modifier = barContainerModifier,
        contentAlignment = Alignment.Center,
    ) {
        if (isFixedBar) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(tokens.specularStart),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = if (isFixedBar) 14.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
        ) {
            // Botão Iniciar
            Row(
                modifier = Modifier
                    .height(controlHeightDp)
                    .mouseHoverGlass(RoundedCornerShape(14.dp))
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(14.dp),
                        activeAccent = if (isStartOpen) tokens.accentCyan else tokens.accentRed,
                    )
                    .clickable(onClick = onToggleStartMenu)
                    .padding(horizontal = if (isCompact) 9.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(Icons.Rounded.Apps, "Menu Iniciar", tint = Color.White, modifier = Modifier.size(if (isCompact) 15.dp else 18.dp))
                Text(
                    text = "Iniciar",
                    color = Color.White,
                    fontSize = if (isCompact) 11.sp else 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Navegação compacta
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                val navSize = if (isCompact) 26.dp else 30.dp
                val navIconSize = if (isCompact) 14.dp else 16.dp
                IconButton(onClick = onBack, modifier = Modifier.size(navSize)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar", tint = tokens.textSecondary, modifier = Modifier.size(navIconSize))
                }
                IconButton(onClick = onHome, modifier = Modifier.size(navSize)) {
                    Icon(Icons.Rounded.Home, "Área de Trabalho", tint = tokens.textSecondary, modifier = Modifier.size(navIconSize))
                }
                IconButton(onClick = onRecents, modifier = Modifier.size(navSize)) {
                    Icon(Icons.Rounded.ViewCarousel, "Recentes", tint = tokens.textSecondary, modifier = Modifier.size(navIconSize))
                }
            }

            GlassDivider(heightDp = if (isCompact) 18 else 24)

            // Apps fixados + Janelas dinâmicas (Alinhamento Centralizado ou À Esquerda)
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = if (config.alignment == TaskbarAlignment.CENTER) {
                    Alignment.Center
                } else {
                    Alignment.CenterStart
                },
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (app in pinnedApps) {
                        val runningWin = windowsByPkg[app.packageName]
                        val isFocused = runningWin != null && (runningWin.isFocused || runningWin.packageName == fgPkg)
                        TaskbarPinnedSlot(
                            app = app,
                            runningWindow = runningWin,
                            isFocused = isFocused,
                            slotSizeDp = iconSlotSizeDp.value.toInt(),
                            iconSizeDp = appIconDp,
                            onPrimaryClick = {
                                if (runningWin == null) {
                                    onLaunchPinned(app)
                                } else if (isFocused) {
                                    onMinimizeWindow(runningWin)
                                } else {
                                    onFocusWindow(runningWin)
                                }
                            },
                            onSnap = { preset -> runningWin?.let { onSnapWindow(it, preset) } },
                            onTogglePin = { onTogglePin(app.packageName) },
                            onClose = { runningWin?.let(onCloseWindow) },
                        )
                    }

                    if (dynamicWindows.isNotEmpty() && pinnedApps.isNotEmpty()) {
                        GlassDivider(heightDp = if (isCompact) 18 else 22)
                    }

                    for (window in dynamicWindows) {
                        val isFocused = window.isFocused || window.packageName == fgPkg
                        TaskbarWindowChip(
                            window = window,
                            isFocused = isFocused,
                            isPinned = false,
                            compact = isCompact,
                            chipHeightDp = controlHeightDp.value.toInt(),
                            onPrimaryClick = {
                                if (isFocused) onMinimizeWindow(window) else onFocusWindow(window)
                            },
                            onSnap = { preset -> onSnapWindow(window, preset) },
                            onTogglePin = { onTogglePin(window.packageName) },
                            onClose = { onCloseWindow(window) },
                        )
                    }
                }
            }

            GlassDivider(heightDp = if (isCompact) 18 else 24)

            // Direita: Layout (opcional) + Gamer + System Tray personalizável + Settings + Mostrar Desktop (opcional)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (config.showLayoutButton) {
                    Box {
                        Box(
                            modifier = Modifier
                                .size(controlHeightDp)
                                .mouseHoverGlass(RoundedCornerShape(11.dp))
                                .liquidGlassSurface(RoundedCornerShape(11.dp))
                                .clickable { layoutMenuOpen = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.ViewQuilt,
                                "Organizar janelas",
                                tint = tokens.accentCyan,
                                modifier = Modifier.size(if (isCompact) 15.dp else 17.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = layoutMenuOpen,
                            onDismissRequest = { layoutMenuOpen = false },
                            containerColor = tokens.glassElevatedBottom,
                        ) {
                            for (layout in WindowLayoutPreset.entries) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Layout: ${layout.labelPtBr}",
                                            color = tokens.textPrimary,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    },
                                    onClick = {
                                        layoutMenuOpen = false
                                        onApplyLayout(layout)
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Alternar janelas (Alt+Tab)",
                                        color = tokens.accentCyan,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                },
                                onClick = {
                                    layoutMenuOpen = false
                                    onOpenAltTab()
                                },
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .height(controlHeightDp)
                        .mouseHoverGlass(RoundedCornerShape(13.dp))
                        .liquidGlassSurface(RoundedCornerShape(13.dp))
                        .clickable(onClick = onToggleGamePanel)
                        .padding(horizontal = if (isCompact) 7.dp else 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        Icons.Rounded.SportsEsports,
                        "Painel Gamer",
                        tint = tokens.accentCyan,
                        modifier = Modifier.size(if (isCompact) 14.dp else 16.dp),
                    )
                    Text(
                        text = "Gamer",
                        color = tokens.textPrimary,
                        fontSize = if (isCompact) 10.sp else 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                TaskbarSystemTray(
                    config = config,
                    isOpen = isControlCenterOpen,
                    heightDp = controlHeightDp.value.toInt(),
                    compact = isCompact,
                    onClick = onToggleControlCenter,
                )

                Box(
                    modifier = Modifier
                        .size(controlHeightDp)
                        .mouseHoverGlass(RoundedCornerShape(11.dp))
                        .liquidGlassSurface(RoundedCornerShape(11.dp))
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Settings,
                        "Configurações do OxyDesk",
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(if (isCompact) 14.dp else 16.dp),
                    )
                }

                if (config.showDesktopButton) {
                    Box(
                        modifier = Modifier
                            .height(controlHeightDp)
                            .width(if (isCompact) 24.dp else 28.dp)
                            .mouseHoverGlass(RoundedCornerShape(10.dp))
                            .liquidGlassSurface(RoundedCornerShape(10.dp))
                            .clickable(onClick = onShowDesktop),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.DesktopWindows,
                            "Mostrar Área de Trabalho",
                            tint = tokens.accentCyan,
                            modifier = Modifier.size(if (isCompact) 13.dp else 15.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskbarSystemTray(
    config: TaskbarConfig,
    isOpen: Boolean,
    heightDp: Int,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    val hasAnyTrayContent = config.showWifi ||
        config.showBattery ||
        config.showClock ||
        config.showDate ||
        config.showMiniTelemetry

    Row(
        modifier = Modifier
            .height(heightDp.dp)
            .mouseHoverGlass(RoundedCornerShape(13.dp))
            .liquidGlassSurface(
                shape = RoundedCornerShape(13.dp),
                activeAccent = if (isOpen) tokens.accentCyan else null,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 7.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (!hasAnyTrayContent) {
            Icon(
                Icons.Rounded.Tune,
                "Central de Controle",
                tint = tokens.accentCyan,
                modifier = Modifier.size(15.dp),
            )
            return@Row
        }

        if (config.showMiniTelemetry) {
            TaskbarMiniTelemetryLeaf()
        }
        if (config.showWifi) {
            Icon(Icons.Rounded.Wifi, "Wi-Fi", tint = tokens.textSecondary, modifier = Modifier.size(if (compact) 13.dp else 14.dp))
        }
        if (config.showBattery) {
            TaskbarBatteryLeaf(compact)
        }
        if (config.showClock || config.showDate) {
            TaskbarClockLeaf(showClock = config.showClock, showDate = config.showDate, compact = compact)
        }
    }
}

@Composable
private fun TaskbarMiniTelemetryLeaf() {
    val tokens = LocalOxyTokens.current
    val snap by TelemetryCollector.telemetry.collectAsState()
    val fpsTxt = if (snap.fps >= 0f) "${snap.fps.roundToInt()}fps" else "--fps"
    val tempTxt = if (snap.cpuTempC > 0f) " ${snap.cpuTempC.roundToInt()}°" else ""
    Text(
        text = "$fpsTxt$tempTxt",
        color = tokens.accentCyan,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun GlassDivider(heightDp: Int = 22) {
    val tokens = LocalOxyTokens.current
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(heightDp.dp)
            .background(tokens.specularMid),
    )
}

@Composable
private fun TaskbarClockLeaf(showClock: Boolean, showDate: Boolean, compact: Boolean) {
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
        if (showClock) {
            Text(
                text = nowText,
                color = tokens.textPrimary,
                fontSize = if (compact) 10.sp else 11.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
            )
        }
        if (showDate) {
            Text(
                text = dateText,
                color = tokens.textSecondary,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun TaskbarBatteryLeaf(compact: Boolean) {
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
            modifier = Modifier.size(if (compact) 13.dp else 14.dp),
        )
        Text(
            text = "${badge.level}%",
            color = tokens.textPrimary,
            fontSize = if (compact) 10.sp else 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TaskbarPinnedSlot(
    app: InstalledApp,
    runningWindow: RunningWindow?,
    isFocused: Boolean,
    slotSizeDp: Int,
    iconSizeDp: Int,
    onPrimaryClick: () -> Unit,
    onSnap: (WindowPreset) -> Unit,
    onTogglePin: () -> Unit,
    onClose: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    var menuOpen by remember { mutableStateOf(false) }

    Box {
        Column(
            modifier = Modifier
                .size(width = slotSizeDp.dp, height = slotSizeDp.dp)
                .mouseHoverGlass(RoundedCornerShape(12.dp))
                .liquidGlassSurface(
                    shape = RoundedCornerShape(12.dp),
                    elevated = isFocused,
                    activeAccent = if (isFocused) tokens.accentCyan else null,
                )
                .combinedClickable(
                    onClick = onPrimaryClick,
                    onLongClick = { menuOpen = true },
                )
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                menuOpen = true
                            }
                        }
                    }
                }
                .padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AppBitmapIcon(bitmap = app.iconBitmap, label = app.label, sizeDp = iconSizeDp)
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .size(
                        width = when {
                            isFocused -> 16.dp
                            runningWindow != null -> 9.dp
                            else -> 4.dp
                        },
                        height = 2.5.dp,
                    )
                    .clip(CircleShape)
                    .background(
                        when {
                            isFocused -> tokens.accentCyan
                            runningWindow != null -> Color.White.copy(alpha = 0.7f)
                            else -> Color.Transparent
                        },
                    ),
            )
        }

        WindowContextMenu(
            expanded = menuOpen,
            isRunning = runningWindow != null,
            isPinned = true,
            onDismiss = { menuOpen = false },
            onSnap = onSnap,
            onTogglePin = onTogglePin,
            onClose = onClose,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TaskbarWindowChip(
    window: RunningWindow,
    isFocused: Boolean,
    isPinned: Boolean,
    compact: Boolean,
    chipHeightDp: Int,
    onPrimaryClick: () -> Unit,
    onSnap: (WindowPreset) -> Unit,
    onTogglePin: () -> Unit,
    onClose: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    var menuOpen by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .height(chipHeightDp.dp)
                .widthIn(min = 90.dp, max = 152.dp)
                .mouseHoverGlass(RoundedCornerShape(12.dp))
                .liquidGlassSurface(
                    shape = RoundedCornerShape(12.dp),
                    elevated = isFocused,
                    activeAccent = if (isFocused) tokens.accentCyan else null,
                )
                .combinedClickable(
                    onClick = onPrimaryClick,
                    onLongClick = { menuOpen = true },
                )
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                menuOpen = true
                            }
                        }
                    }
                }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppBitmapIcon(bitmap = window.iconBitmap, label = window.label, sizeDp = if (compact) 18 else 20)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = window.label,
                    color = tokens.textPrimary,
                    fontSize = if (compact) 10.sp else 11.sp,
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!compact) {
                    Text(
                        text = if (window.isFreeform) "Livre" else "Tela cheia",
                        color = if (isFocused || window.isFreeform) tokens.accentCyan else tokens.textSecondary,
                        fontSize = 9.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        WindowContextMenu(
            expanded = menuOpen,
            isRunning = true,
            isPinned = isPinned,
            onDismiss = { menuOpen = false },
            onSnap = onSnap,
            onTogglePin = onTogglePin,
            onClose = onClose,
        )
    }
}

@Composable
private fun WindowContextMenu(
    expanded: Boolean,
    isRunning: Boolean,
    isPinned: Boolean,
    onDismiss: () -> Unit,
    onSnap: (WindowPreset) -> Unit,
    onTogglePin: () -> Unit,
    onClose: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = tokens.glassElevatedBottom,
    ) {
        if (isRunning) {
            val snapOrder = listOf(
                WindowPreset.METADE_ESQUERDA,
                WindowPreset.METADE_DIREITA,
                WindowPreset.CANTO_SUP_ESQ,
                WindowPreset.CANTO_SUP_DIR,
                WindowPreset.CANTO_INF_ESQ,
                WindowPreset.CANTO_INF_DIR,
                WindowPreset.FLUTUANTE_CENTRAL,
                WindowPreset.MAXIMIZADO,
            )
            for (preset in snapOrder) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = preset.labelPtBr,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    },
                    onClick = {
                        onDismiss()
                        onSnap(preset)
                    },
                )
            }
            HorizontalDivider(color = tokens.specularMid)
        }
        DropdownMenuItem(
            text = {
                Text(
                    text = if (isPinned) "Desafixar da Taskbar" else "Fixar na Taskbar",
                    color = tokens.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                )
            },
            leadingIcon = { Icon(Icons.Rounded.PushPin, null, tint = tokens.accentCyan) },
            onClick = {
                onDismiss()
                onTogglePin()
            },
        )
        if (isRunning) {
            DropdownMenuItem(
                text = { Text("Fechar Janela", color = Color(0xFFFDA4AF), maxLines = 1, softWrap = false) },
                leadingIcon = { Icon(Icons.Rounded.Close, null, tint = Color(0xFFFDA4AF)) },
                onClick = {
                    onDismiss()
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
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

private fun formatClock(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun formatDate(): String =
    SimpleDateFormat("dd/MM", Locale.getDefault()).format(Date())
