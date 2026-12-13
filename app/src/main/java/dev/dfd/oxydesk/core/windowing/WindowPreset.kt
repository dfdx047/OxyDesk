package dev.dfd.oxydesk.core.windowing

import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.view.WindowManager

enum class WindowPreset(val labelPtBr: String, val shortLabel: String) {
    FLUTUANTE_CENTRAL("Janela Flutuante", "Flutuante"),
    METADE_ESQUERDA("Metade Esquerda", "Esquerda"),
    METADE_DIREITA("Metade Direita", "Direita"),
    MAXIMIZADO("Maximizada", "Max"),
}

object WindowBoundsCalculator {

    fun calculateBounds(context: Context, preset: WindowPreset): Rect {
        val wm = context.getSystemService(WindowManager::class.java)
        val density = context.resources.displayMetrics.density
        val taskbarReservePx = (64f * density).toInt()
        val topMarginPx = (36f * density).toInt()
        val gapPx = (14f * density).toInt()

        val screenRect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            wm.currentWindowMetrics.bounds
        } else {
            val dm = context.resources.displayMetrics
            Rect(0, 0, dm.widthPixels, dm.heightPixels)
        }

        val width = screenRect.width().coerceAtLeast(800)
        val height = screenRect.height().coerceAtLeast(600)
        val usableTop = topMarginPx
        val usableBottom = (height - taskbarReservePx).coerceAtLeast(usableTop + 400)
        val usableHeight = usableBottom - usableTop

        return when (preset) {
            WindowPreset.FLUTUANTE_CENTRAL -> {
                val winW = (width * 0.56f).toInt().coerceIn(720, width - gapPx * 4)
                val winH = (usableHeight * 0.80f).toInt().coerceIn(540, usableHeight - gapPx * 2)
                val left = (width - winW) / 2
                val top = usableTop + (usableHeight - winH) / 2
                Rect(left, top, left + winW, top + winH)
            }
            WindowPreset.METADE_ESQUERDA -> {
                Rect(gapPx, usableTop + gapPx, (width / 2) - (gapPx / 2), usableBottom - gapPx)
            }
            WindowPreset.METADE_DIREITA -> {
                Rect((width / 2) + (gapPx / 2), usableTop + gapPx, width - gapPx, usableBottom - gapPx)
            }
            WindowPreset.MAXIMIZADO -> {
                Rect(gapPx, usableTop + gapPx, width - gapPx, usableBottom - gapPx)
            }
        }
    }
}
