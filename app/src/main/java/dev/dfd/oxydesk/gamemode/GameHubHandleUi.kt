package dev.dfd.oxydesk.gamemode

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import dev.dfd.oxydesk.ui.theme.OxyColors

@Composable
fun GameHubHandleUi(
    isPanelOpen: Boolean,
    onTap: () -> Unit,
    onDragY: (Float) -> Unit,
) {
    Box(
        modifier = Modifier
            .width(34.dp)
            .height(92.dp)
            .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
            .background(if (isPanelOpen) OxyColors.AccentRed.copy(alpha = 0.9f) else Color(0xBB111827))
            .border(
                width = 1.dp,
                color = if (isPanelOpen) Color.White.copy(alpha = 0.4f) else OxyColors.GlassBorder,
                shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp),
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
                    .background(Color.White.copy(alpha = 0.55f)),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = "Abrir Painel Gamer",
                tint = if (isPanelOpen) Color.White else OxyColors.AccentCyan,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
