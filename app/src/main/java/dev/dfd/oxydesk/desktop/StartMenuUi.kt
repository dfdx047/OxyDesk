// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.desktop

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.core.windowing.InstalledApp
import dev.dfd.oxydesk.core.windowing.WindowPreset
import dev.dfd.oxydesk.ui.theme.LocalOxyTokens
import dev.dfd.oxydesk.ui.theme.liquidGlassSurface
import dev.dfd.oxydesk.ui.theme.mouseHoverGlass

private enum class AppFilterTab(val label: String) {
    TODOS("Todos"),
    JOGOS("Jogos"),
    FIXADOS("Fixados"),
}

@Composable
fun StartMenuUi(
    onLaunchApp: (InstalledApp, WindowPreset) -> Unit,
    onTogglePin: (String) -> Unit,
    onClose: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    val apps by OxyDeskState.installedApps.collectAsState()
    val pinned by OxyDeskState.pinnedPackages.collectAsState()
    val preferredPreset by OxyDeskState.preferredPreset.collectAsState()

    var query by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf(AppFilterTab.TODOS) }

    val filtered = remember(apps, pinned, query, activeTab) {
        apps.filter { app ->
            val tabOk = when (activeTab) {
                AppFilterTab.TODOS -> true
                AppFilterTab.JOGOS -> app.isGame
                AppFilterTab.FIXADOS -> app.packageName in pinned
            }
            val queryOk = query.isBlank() ||
                app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            tabOk && queryOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .liquidGlassSurface(RoundedCornerShape(24.dp), elevated = true)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "OxyDesk Iniciar",
                    color = tokens.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Abrir em ${preferredPreset.labelPtBr}",
                    color = tokens.accentCyan,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, "Fechar menu", tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = {
                Text(
                    text = "Buscar aplicativo ou jogo...",
                    color = tokens.textSecondary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = tokens.accentCyan) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = tokens.accentCyan,
                unfocusedBorderColor = tokens.specularMid,
                focusedTextColor = tokens.textPrimary,
                unfocusedTextColor = tokens.textPrimary,
                focusedContainerColor = Color(0x280B1220),
                unfocusedContainerColor = Color(0x220B1220),
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        // Linha 1: Filtros sem quebra de linha
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (tab in AppFilterTab.entries) {
                val selected = activeTab == tab
                Box(
                    modifier = Modifier
                        .mouseHoverGlass(RoundedCornerShape(12.dp))
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(12.dp),
                            activeAccent = if (selected) tokens.accentCyan else null,
                        )
                        .clickable { activeTab = tab }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.label,
                        color = if (selected) Color.White else tokens.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Linha 2: Presets de abertura de janela sem quebra de linha
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Janela:",
                color = tokens.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            for (preset in WindowPreset.entries) {
                val selected = preferredPreset == preset
                Box(
                    modifier = Modifier
                        .mouseHoverGlass(RoundedCornerShape(10.dp))
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(10.dp),
                            activeAccent = if (selected) tokens.accentRed else null,
                        )
                        .clickable { OxyDeskState.setPreferredPreset(preset) }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = preset.shortLabel,
                        color = if (selected) Color.White else tokens.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 96.dp),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filtered, key = { it.packageName }) { app ->
                val isPinned = app.packageName in pinned
                Column(
                    modifier = Modifier
                        .mouseHoverGlass(RoundedCornerShape(16.dp))
                        .liquidGlassSurface(RoundedCornerShape(16.dp))
                        .clickable { onLaunchApp(app, preferredPreset) }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (app.isGame) "JOGO" else "",
                            color = tokens.accentAmber,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Fixar na barra",
                            tint = if (isPinned) tokens.accentCyan else tokens.textSecondary.copy(alpha = 0.45f),
                            modifier = Modifier
                                .size(15.dp)
                                .clickable { onTogglePin(app.packageName) },
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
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
