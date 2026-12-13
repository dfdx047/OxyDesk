package dev.dfd.oxydesk.core.windowing

import android.content.Context
import android.graphics.Point
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.WindowManager

enum class WindowPreset(val labelPtBr: String, val shortLabel: String) {
    FLUTUANTE_CENTRAL("Centralizar", "Centro"),
    METADE_ESQUERDA("Metade Esquerda", "Esquerda"),
    METADE_DIREITA("Metade Direita", "Direita"),
    MAXIMIZADO("Maximizar", "Max"),
    CANTO_SUP_ESQ("Canto Sup. Esquerdo", "Sup. Esq"),
    CANTO_SUP_DIR("Canto Sup. Direito", "Sup. Dir"),
    CANTO_INF_ESQ("Canto Inf. Esquerdo", "Inf. Esq"),
    CANTO_INF_DIR("Canto Inf. Direito", "Inf. Dir"),
}

enum class WindowLayoutPreset(val labelPtBr: String) {
    SPLIT_50_50("50 / 50"),
    SPLIT_60_40("60 / 40"),
    GRID_2X2("Grade 2×2"),
    CASCADE("Cascata"),
}

object WindowBoundsCalculator {

    private fun resolveDisplayBounds(context: Context, displayId: Int): Pair<Int, Int> {
        val dm = context.getSystemService(DisplayManager::class.java)
        val target = dm?.getDisplay(displayId)
        if (target != null && displayId != Display.DEFAULT_DISPLAY) {
            val size = Point()
            @Suppress("DEPRECATION")
            target.getRealSize(size)
            if (size.x > 0 && size.y > 0) return size.x to size.y
        }

        val wm = context.getSystemService(WindowManager::class.java)
        val screenRect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            wm.currentWindowMetrics.bounds
        } else {
            val metrics = context.resources.displayMetrics
            Rect(0, 0, metrics.widthPixels, metrics.heightPixels)
        }
        return screenRect.width().coerceAtLeast(800) to screenRect.height().coerceAtLeast(600)
    }

    fun calculateBounds(context: Context, preset: WindowPreset, displayId: Int = 0): Rect {
        val (width, height) = resolveDisplayBounds(context, displayId)
        val density = context.resources.displayMetrics.density
        val taskbarReservePx = (68f * density).toInt()
        val topMarginPx = (36f * density).toInt()
        val gapPx = (12f * density).toInt()

        val usableTop = topMarginPx
        val usableBottom = (height - taskbarReservePx).coerceAtLeast(usableTop + 400)
        val usableHeight = usableBottom - usableTop
        val midX = width / 2
        val midY = usableTop + usableHeight / 2

        return when (preset) {
            WindowPreset.FLUTUANTE_CENTRAL -> {
                val winW = (width * 0.56f).toInt().coerceIn(700, width - gapPx * 4)
                val winH = (usableHeight * 0.80f).toInt().coerceIn(520, usableHeight - gapPx * 2)
                val left = (width - winW) / 2
                val top = usableTop + (usableHeight - winH) / 2
                Rect(left, top, left + winW, top + winH)
            }
            WindowPreset.METADE_ESQUERDA -> {
                Rect(gapPx, usableTop + gapPx, midX - (gapPx / 2), usableBottom - gapPx)
            }
            WindowPreset.METADE_DIREITA -> {
                Rect(midX + (gapPx / 2), usableTop + gapPx, width - gapPx, usableBottom - gapPx)
            }
            WindowPreset.MAXIMIZADO -> {
                Rect(gapPx, usableTop + gapPx, width - gapPx, usableBottom - gapPx)
            }
            WindowPreset.CANTO_SUP_ESQ -> {
                Rect(gapPx, usableTop + gapPx, midX - (gapPx / 2), midY - (gapPx / 2))
            }
            WindowPreset.CANTO_SUP_DIR -> {
                Rect(midX + (gapPx / 2), usableTop + gapPx, width - gapPx, midY - (gapPx / 2))
            }
            WindowPreset.CANTO_INF_ESQ -> {
                Rect(gapPx, midY + (gapPx / 2), midX - (gapPx / 2), usableBottom - gapPx)
            }
            WindowPreset.CANTO_INF_DIR -> {
                Rect(midX + (gapPx / 2), midY + (gapPx / 2), width - gapPx, usableBottom - gapPx)
            }
        }
    }

    fun calculateLayoutBounds(
        context: Context,
        layout: WindowLayoutPreset,
        count: Int,
        displayId: Int = 0,
    ): List<Rect> {
        val (width, height) = resolveDisplayBounds(context, displayId)
        val density = context.resources.displayMetrics.density
        val taskbarReservePx = (68f * density).toInt()
        val topMarginPx = (36f * density).toInt()
        val gapPx = (12f * density).toInt()
        val usableTop = topMarginPx
        val usableBottom = (height - taskbarReservePx).coerceAtLeast(usableTop + 400)
        val usableHeight = usableBottom - usableTop

        return when (layout) {
            WindowLayoutPreset.SPLIT_50_50 -> listOf(
                calculateBounds(context, WindowPreset.METADE_ESQUERDA, displayId),
                calculateBounds(context, WindowPreset.METADE_DIREITA, displayId),
            )
            WindowLayoutPreset.SPLIT_60_40 -> {
                val splitX = (width * 0.60f).toInt()
                listOf(
                    Rect(gapPx, usableTop + gapPx, splitX - (gapPx / 2), usableBottom - gapPx),
                    Rect(splitX + (gapPx / 2), usableTop + gapPx, width - gapPx, usableBottom - gapPx),
                )
            }
            WindowLayoutPreset.GRID_2X2 -> listOf(
                calculateBounds(context, WindowPreset.CANTO_SUP_ESQ, displayId),
                calculateBounds(context, WindowPreset.CANTO_SUP_DIR, displayId),
                calculateBounds(context, WindowPreset.CANTO_INF_ESQ, displayId),
                calculateBounds(context, WindowPreset.CANTO_INF_DIR, displayId),
            )
            WindowLayoutPreset.CASCADE -> {
                val n = count.coerceIn(1, 4)
                val stepX = (42f * density).toInt()
                val stepY = (32f * density).toInt()
                val winW = (width * 0.52f).toInt().coerceIn(640, width - gapPx * 4)
                val winH = (usableHeight * 0.74f).toInt().coerceIn(480, usableHeight - gapPx * 2)
                (0 until n).map { idx ->
                    val left = (gapPx * 3 + idx * stepX).coerceAtMost(width - winW - gapPx)
                    val top = (usableTop + gapPx * 2 + idx * stepY).coerceAtMost(usableBottom - winH - gapPx)
                    Rect(left, top, left + winW, top + winH)
                }
            }
        }
    }
}
