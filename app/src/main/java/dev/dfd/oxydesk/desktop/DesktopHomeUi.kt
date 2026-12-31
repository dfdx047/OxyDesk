// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.desktop

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.core.windowing.InstalledApp
import dev.dfd.oxydesk.core.windowing.WindowPreset
import dev.dfd.oxydesk.ui.theme.LocalOxyTokens
import dev.dfd.oxydesk.ui.theme.liquidGlassSurface
import dev.dfd.oxydesk.ui.theme.mouseHoverGlass
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DesktopHomeUi(
    onLaunchApp: (InstalledApp, WindowPreset, Boolean) -> Unit,
    onArrangeWindows: () -> Unit,
    onOpenSettings: () -> Unit,
    onSwitchDefaultHome: () -> Unit,
    onAddShortcut: (String) -> Unit,
    onRemoveShortcut: (String) -> Unit,
) {
    val tokens = LocalOxyTokens.current
    val installedApps by OxyDeskState.installedApps.collectAsState()
    val shortcutPkgs by OxyDeskState.desktopShortcuts.collectAsState()

    val appsByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }
    val shortcutApps = remember(shortcutPkgs, appsByPkg) {
        shortcutPkgs.mapNotNull { appsByPkg[it] }
    }

    var contextMenuOpen by remember { mutableStateOf(false) }
    var addDialogOpen by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            contextMenuOpen = true
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = { contextMenuOpen = true },
                )
            }
            .safeDrawingPadding()
            .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 78.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Cabeçalho discreto estilo Liquid Glass
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DesktopClockWidget()

                Row(
                    modifier = Modifier
                        .liquidGlassSurface(RoundedCornerShape(16.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DesktopWindows,
                        contentDescription = null,
                        tint = tokens.accentCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Área de Trabalho",
                        color = tokens.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    IconButton(onClick = { addDialogOpen = true }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Add, "Adicionar atalho", tint = tokens.accentCyan, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Settings, "Configurações do OxyDesk", tint = tokens.textSecondary, modifier = Modifier.size(17.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(shortcutApps, key = { it.packageName }) { app ->
                    DesktopShortcutTile(
                        app = app,
                        onLaunch = { preset, allowOverride -> onLaunchApp(app, preset, allowOverride) },
                        onRemove = { onRemoveShortcut(app.packageName) },
                    )
                }
            }
        }

        // Menu contextual Liquid Glass do fundo (toque longo / clique direito)
        Box(modifier = Modifier.align(Alignment.Center)) {
            DropdownMenu(
                expanded = contextMenuOpen,
                onDismissRequest = { contextMenuOpen = false },
                containerColor = tokens.glassElevatedBottom,
            ) {
                DropdownMenuItem(
                    text = { Text("Adicionar atalho", color = tokens.textPrimary) },
                    leadingIcon = { Icon(Icons.Rounded.Add, null, tint = tokens.accentCyan) },
                    onClick = {
                        contextMenuOpen = false
                        addDialogOpen = true
                    },
                )
                DropdownMenuItem(
                    text = { Text("Organizar janelas", color = tokens.textPrimary) },
                    leadingIcon = { Icon(Icons.Rounded.ViewColumn, null, tint = tokens.accentCyan) },
                    onClick = {
                        contextMenuOpen = false
                        onArrangeWindows()
                    },
                )
                HorizontalDivider(color = tokens.specularMid)
                DropdownMenuItem(
                    text = { Text("Configurações do OxyDesk", color = tokens.textPrimary) },
                    leadingIcon = { Icon(Icons.Rounded.Settings, null, tint = tokens.textSecondary) },
                    onClick = {
                        contextMenuOpen = false
                        onOpenSettings()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Trocar Launcher Padrão", color = tokens.accentAmber) },
                    leadingIcon = { Icon(Icons.Rounded.Home, null, tint = tokens.accentAmber) },
                    onClick = {
                        contextMenuOpen = false
                        onSwitchDefaultHome()
                    },
                )
            }
        }
    }

    if (addDialogOpen) {
        AddShortcutDialog(
            apps = installedApps,
            existingPackages = shortcutPkgs,
            onPick = { pkg ->
                onAddShortcut(pkg)
                addDialogOpen = false
            },
            onDismiss = { addDialogOpen = false },
        )
    }
}

@Composable
private fun DesktopClockWidget() {
    val tokens = LocalOxyTokens.current
    var clock by remember { mutableStateOf(formatDesktopTime()) }
    var date by remember { mutableStateOf(formatDesktopDate()) }

    LaunchedEffect(Unit) {
        while (true) {
            clock = formatDesktopTime()
            date = formatDesktopDate()
            delay(15_000L)
        }
    }

    Column(
        modifier = Modifier
            .liquidGlassSurface(RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(
            text = clock,
            color = tokens.textPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = date,
            color = tokens.textSecondary,
            fontSize = 11.sp,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DesktopShortcutTile(
    app: InstalledApp,
    onLaunch: (WindowPreset, Boolean) -> Unit,
    onRemove: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    var menuOpen by remember { mutableStateOf(false) }

    Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .mouseHoverGlass(RoundedCornerShape(18.dp))
                .liquidGlassSurface(RoundedCornerShape(18.dp), elevated = false)
                .combinedClickable(
                    onClick = {
                        val targetPreset = if (OxyDeskState.taskbarConfig.value.launchAppsInFullscreen) {
                            WindowPreset.TELA_CHEIA
                        } else {
                            OxyDeskState.preferredPreset.value
                        }
                        onLaunch(targetPreset, true)
                    },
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
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppBitmapIcon(bitmap = app.iconBitmap, label = app.label, sizeDp = 46)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = app.label,
                color = tokens.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.7f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f,
                    ),
                ),
            )
        }

        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            containerColor = tokens.glassElevatedBottom,
        ) {
            for (preset in WindowPreset.entries) {
                DropdownMenuItem(
                    text = { Text("Abrir: ${preset.labelPtBr}", color = tokens.textPrimary) },
                    leadingIcon = { Icon(Icons.Rounded.Apps, null, tint = tokens.accentCyan) },
                    onClick = {
                        menuOpen = false
                        onLaunch(preset, false)
                    },
                )
            }
            HorizontalDivider(color = tokens.specularMid)
            DropdownMenuItem(
                text = { Text("Remover atalho", color = Color(0xFFFDA4AF)) },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFFDA4AF)) },
                onClick = {
                    menuOpen = false
                    onRemove()
                },
            )
        }
    }
}

@Composable
private fun AddShortcutDialog(
    apps: List<InstalledApp>,
    existingPackages: List<String>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    var query by remember { mutableStateOf("") }
    val candidates = remember(apps, existingPackages, query) {
        apps.filter {
            it.packageName !in existingPackages &&
                (query.isBlank() || it.label.contains(query, ignoreCase = true))
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(520.dp)
                .height(460.dp)
                .liquidGlassSurface(RoundedCornerShape(24.dp), elevated = true)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Adicionar atalho à Área de Trabalho",
                color = tokens.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar aplicativo...", color = tokens.textSecondary, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = tokens.accentCyan) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.accentCyan,
                    unfocusedBorderColor = tokens.specularMid,
                    focusedTextColor = tokens.textPrimary,
                    unfocusedTextColor = tokens.textPrimary,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 104.dp),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(candidates, key = { it.packageName }) { app ->
                    Column(
                        modifier = Modifier
                            .liquidGlassSurface(RoundedCornerShape(14.dp))
                            .combinedClickable(onClick = { onPick(app.packageName) })
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AppBitmapIcon(bitmap = app.iconBitmap, label = app.label, sizeDp = 38)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = app.label,
                            color = tokens.textPrimary,
                            fontSize = 11.sp,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private fun formatDesktopTime(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun formatDesktopDate(): String =
    SimpleDateFormat("EEEE, dd 'de' MMMM", Locale("pt", "BR")).format(Date())
