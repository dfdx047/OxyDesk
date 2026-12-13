package dev.dfd.oxydesk.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.oxydesk.core.windowing.RunningWindow
import dev.dfd.oxydesk.core.windowing.WindowPreset
import dev.dfd.oxydesk.ui.theme.LocalOxyTokens
import dev.dfd.oxydesk.ui.theme.liquidGlassSurface
import dev.dfd.oxydesk.ui.theme.mouseHoverGlass

@Composable
fun WindowTitleBarUi(
    window: RunningWindow,
    onMinimize: () -> Unit,
    onSnap: (WindowPreset) -> Unit,
    onMaximize: () -> Unit,
    onClose: () -> Unit,
) {
    val tokens = LocalOxyTokens.current
    var snapMenuOpen by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 6.dp, bottomEnd = 6.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .liquidGlassSurface(shape = shape, elevated = true)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        tokens.accentCyan.copy(alpha = 0.14f),
                        Color.Transparent,
                        tokens.accentRed.copy(alpha = 0.10f),
                    ),
                ),
            )
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppBitmapIcon(bitmap = window.iconBitmap, label = window.label, sizeDp = 16)
            Text(
                text = window.label,
                color = tokens.textPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            TitleBarActionButton(
                icon = Icons.Rounded.Minimize,
                description = "Minimizar",
                tint = tokens.textSecondary,
                onClick = onMinimize,
            )

            Box {
                TitleBarActionButton(
                    icon = Icons.Rounded.Dashboard,
                    description = "Encaixar janela",
                    tint = tokens.accentCyan,
                    onClick = { snapMenuOpen = true },
                )
                DropdownMenu(
                    expanded = snapMenuOpen,
                    onDismissRequest = { snapMenuOpen = false },
                    containerColor = tokens.glassElevatedBottom,
                ) {
                    val quickPresets = listOf(
                        WindowPreset.METADE_ESQUERDA,
                        WindowPreset.METADE_DIREITA,
                        WindowPreset.FLUTUANTE_CENTRAL,
                        WindowPreset.CANTO_SUP_ESQ,
                        WindowPreset.CANTO_SUP_DIR,
                        WindowPreset.CANTO_INF_ESQ,
                        WindowPreset.CANTO_INF_DIR,
                    )
                    for (preset in quickPresets) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = preset.labelPtBr,
                                    color = tokens.textPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            },
                            onClick = {
                                snapMenuOpen = false
                                onSnap(preset)
                            },
                        )
                    }
                }
            }

            TitleBarActionButton(
                icon = Icons.Rounded.CropSquare,
                description = "Maximizar Desktop",
                tint = tokens.textPrimary,
                onClick = onMaximize,
            )

            Spacer(modifier = Modifier.width(2.dp))

            TitleBarActionButton(
                icon = Icons.Rounded.Close,
                description = "Fechar janela",
                tint = tokens.accentRed,
                onClick = onClose,
            )
        }
    }
}

@Composable
private fun TitleBarActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .mouseHoverGlass(RoundedCornerShape(7.dp))
            .liquidGlassSurface(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = tint, modifier = Modifier.size(13.dp))
    }
}
