// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.gamemode

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import dev.dfd.oxydesk.ui.theme.LocalOxyTokens
import dev.dfd.oxydesk.ui.theme.liquidGlassSurface

@Composable
fun GameHubHandleUi(
    isPanelOpen: Boolean,
    onTap: () -> Unit,
    onDragY: (Float) -> Unit,
) {
    val tokens = LocalOxyTokens.current
    val shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp)

    Box(
        modifier = Modifier
            .width(34.dp)
            .height(92.dp)
            .liquidGlassSurface(
                shape = shape,
                elevated = true,
                activeAccent = if (isPanelOpen) tokens.accentRed else null,
            )
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDragY(dragAmount.y)
                }
            }
            .clickable(onClick = onTap)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .let {
                        it
                    },
            )
            Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = "Abrir Painel Gamer",
                tint = if (isPanelOpen) Color.White else tokens.accentCyan,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}
