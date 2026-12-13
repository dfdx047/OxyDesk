package dev.dfd.oxydesk.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.core.windowing.InstalledApp
import dev.dfd.oxydesk.core.windowing.WindowPreset
import dev.dfd.oxydesk.ui.theme.OxyColors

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
            .clip(RoundedCornerShape(20.dp))
            .background(OxyColors.GlassDark)
            .border(1.dp, OxyColors.GlassBorder, RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "OxyDesk Iniciar",
                    color = OxyColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Toque em um app para abrir em ${preferredPreset.labelPtBr}",
                    color = OxyColors.TextSecondary,
                    fontSize = 12.sp,
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, "Fechar menu", tint = OxyColors.TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Buscar aplicativo ou jogo...", color = OxyColors.TextSecondary, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = OxyColors.AccentCyan) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = OxyColors.AccentCyan,
                unfocusedBorderColor = OxyColors.GlassBorder,
                focusedTextColor = OxyColors.TextPrimary,
                unfocusedTextColor = OxyColors.TextPrimary,
                focusedContainerColor = Color(0x331E293B),
                unfocusedContainerColor = Color(0x331E293B),
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Filtros + Modo de abertura
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (tab in AppFilterTab.entries) {
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OxyColors.AccentCyan,
                            selectedLabelColor = Color(0xFF04131D),
                            labelColor = OxyColors.TextSecondary,
                        ),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (preset in WindowPreset.entries) {
                    val selected = preferredPreset == preset
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) OxyColors.AccentRed else OxyColors.SurfaceElevated)
                            .clickable { OxyDeskState.setPreferredPreset(preset) }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = preset.shortLabel,
                            color = if (selected) Color.White else OxyColors.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 108.dp),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filtered, key = { it.packageName }) { app ->
                val isPinned = app.packageName in pinned
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x1EFFFFFF))
                        .border(1.dp, Color(0x18FFFFFF), RoundedCornerShape(14.dp))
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
                            color = OxyColors.AccentAmber,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Fixar na barra",
                            tint = if (isPinned) OxyColors.AccentCyan else OxyColors.TextSecondary.copy(alpha = 0.45f),
                            modifier = Modifier
                                .size(15.dp)
                                .clickable { onTogglePin(app.packageName) },
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    AppBitmapIcon(bitmap = app.iconBitmap, label = app.label, sizeDp = 40)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = app.label,
                        color = OxyColors.TextPrimary,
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
