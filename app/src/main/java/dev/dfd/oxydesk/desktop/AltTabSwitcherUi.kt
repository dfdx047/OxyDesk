// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.desktop

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.core.windowing.RunningWindow
import dev.dfd.oxydesk.ui.theme.LocalOxyTokens
import dev.dfd.oxydesk.ui.theme.liquidGlassSurface
import dev.dfd.oxydesk.ui.theme.mouseHoverGlass

@Composable
fun AltTabSwitcherUi(
    onSelectWindow: (RunningWindow) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    val windows by OxyDeskState.openWindows.collectAsState()
    val selectedIndex by OxyDeskState.altTabSelectedIndex.collectAsState()

    Column(
        modifier = Modifier
            .widthIn(min = 380.dp, max = 920.dp)
            .liquidGlassSurface(RoundedCornerShape(26.dp), elevated = true)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.widthIn(min = 340.dp),
        ) {
            Text(
                text = "Alternador de Janelas (Alt + Tab)",
                color = tokens.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Close, "Fechar alternador", tint = tokens.textSecondary)
            }
        }

        if (windows.isEmpty()) {
            Text(
                text = "Nenhuma janela aberta no momento",
                color = tokens.textSecondary,
                fontSize = 12.sp,
            )
        } else {
            val safeIndex = selectedIndex.coerceIn(0, windows.lastIndex)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                windows.forEachIndexed { idx, win ->
                    val selected = idx == safeIndex
                    Column(
                        modifier = Modifier
                            .width(136.dp)
                            .mouseHoverGlass(RoundedCornerShape(18.dp))
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(18.dp),
                                elevated = selected,
                                activeAccent = if (selected) tokens.accentCyan else null,
                            )
                            .clickable { onSelectWindow(win) }
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AppBitmapIcon(bitmap = win.iconBitmap, label = win.label, sizeDp = 42)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = win.label,
                            color = tokens.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (win.isFreeform) "Janela Livre" else "Tela Cheia",
                            color = if (win.isFreeform) tokens.accentCyan else tokens.textSecondary,
                            fontSize = 10.sp,
                        )
                    }
                }
            }
        }
    }
}
