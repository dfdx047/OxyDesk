// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.core.windowing

import android.content.Context
import android.graphics.Point
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.os.Build
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.core.state.TaskbarStyle

enum class WindowPreset(val labelPtBr: String, val shortLabel: String) {
    FLUTUANTE_CENTRAL("Centralizar", "Centro"),
    METADE_ESQUERDA("Metade Esquerda", "Esquerda"),
    METADE_DIREITA("Metade Direita", "Direita"),
    MAXIMIZADO("Maximizar", "Max"),
    CANTO_SUP_ESQ("Canto Sup. Esquerdo", "Sup. Esq"),
    CANTO_SUP_DIR("Canto Sup. Direito", "Sup. Dir"),
    CANTO_INF_ESQ("Canto Inf. Esquerdo", "Inf. Esq"),
    CANTO_INF_DIR("Canto Inf. Direito", "Inf. Dir"),
    TELA_CHEIA("Tela Cheia", "Tela Cheia"),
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

    fun readStatusBarHeightPx(context: Context): Int {
        val res = context.resources
        val id = res.getIdentifier("status_bar_height", "dimen", "android")
        val raw = if (id > 0) res.getDimensionPixelSize(id) else 0
        val minFallback = (28f * res.displayMetrics.density).toInt()
        return raw.coerceAtLeast(minFallback)
    }

    fun getDesktopWorkArea(
        displayMetrics: DisplayMetrics,
        displayWidthPx: Int,
        displayHeightPx: Int,
        taskbarHeightPx: Int,
        isFixedBar: Boolean,
        isAutoHide: Boolean,
        statusBarHeightPx: Int,
    ): Rect {
        val density = displayMetrics.density
        val topReserve = (statusBarHeightPx + (4f * density).toInt()).coerceAtLeast((32f * density).toInt())
        val bottomReserve = when {
            isAutoHide -> (8f * density).toInt()
            isFixedBar -> taskbarHeightPx + (2f * density).toInt()
            else -> taskbarHeightPx + (14f * density).toInt()
        }
        val safeBottom = (displayHeightPx - bottomReserve).coerceAtLeast(topReserve + 400)
        return Rect(0, topReserve, displayWidthPx.coerceAtLeast(800), safeBottom)
    }

    private fun resolveWorkArea(context: Context, displayId: Int): Pair<Rect, Int> {
        val (width, height) = resolveDisplayBounds(context, displayId)
        val dm = context.resources.displayMetrics
        val density = dm.density
        val config = OxyDeskState.taskbarConfig.value
        val taskbarPx = (config.density.heightDp * density).toInt()
        val isAutoHide = OxyDeskState.isTaskbarAutoHideEnabled.value ||
            (config.autoHideInFullscreen && OxyDeskState.isFullscreenAppActive.value)
        val isFixedBar = config.style == TaskbarStyle.FIXED_BAR
        val statusBarPx = if (displayId == Display.DEFAULT_DISPLAY) readStatusBarHeightPx(context) else (12f * density).toInt()
        val workArea = getDesktopWorkArea(
            displayMetrics = dm,
            displayWidthPx = width,
            displayHeightPx = height,
            taskbarHeightPx = taskbarPx,
            isFixedBar = isFixedBar,
            isAutoHide = isAutoHide,
            statusBarHeightPx = statusBarPx,
        )
        val gapPx = (10f * density).toInt()
        return workArea to gapPx
    }

    fun calculateBounds(context: Context, preset: WindowPreset, displayId: Int = 0): Rect {
        val (work, gapPx) = resolveWorkArea(context, displayId)
        val width = work.width()
        val usableTop = work.top
        val usableBottom = work.bottom
        val usableHeight = work.height()
        val midX = work.left + width / 2
        val midY = usableTop + usableHeight / 2

        return when (preset) {
            WindowPreset.FLUTUANTE_CENTRAL -> {
                val winW = (width * 0.56f).toInt().coerceIn(700, width - gapPx * 4)
                val winH = (usableHeight * 0.80f).toInt().coerceIn(500, usableHeight - gapPx * 2)
                val left = work.left + (width - winW) / 2
                val top = usableTop + (usableHeight - winH) / 2
                Rect(left, top, left + winW, top + winH)
            }
            WindowPreset.METADE_ESQUERDA -> {
                Rect(work.left + gapPx, usableTop + gapPx, midX - (gapPx / 2), usableBottom - gapPx)
            }
            WindowPreset.METADE_DIREITA -> {
                Rect(midX + (gapPx / 2), usableTop + gapPx, work.right - gapPx, usableBottom - gapPx)
            }
            WindowPreset.MAXIMIZADO -> {
                Rect(work.left + gapPx, usableTop + gapPx, work.right - gapPx, usableBottom - gapPx)
            }
            WindowPreset.CANTO_SUP_ESQ -> {
                Rect(work.left + gapPx, usableTop + gapPx, midX - (gapPx / 2), midY - (gapPx / 2))
            }
            WindowPreset.CANTO_SUP_DIR -> {
                Rect(midX + (gapPx / 2), usableTop + gapPx, work.right - gapPx, midY - (gapPx / 2))
            }
            WindowPreset.CANTO_INF_ESQ -> {
                Rect(work.left + gapPx, midY + (gapPx / 2), midX - (gapPx / 2), usableBottom - gapPx)
            }
            WindowPreset.CANTO_INF_DIR -> {
                Rect(midX + (gapPx / 2), midY + (gapPx / 2), work.right - gapPx, usableBottom - gapPx)
            }
            WindowPreset.TELA_CHEIA -> {
                val (fullW, fullH) = resolveDisplayBounds(context, displayId)
                Rect(0, 0, fullW, fullH)
            }
        }
    }

    fun calculateLayoutBounds(
        context: Context,
        layout: WindowLayoutPreset,
        count: Int,
        displayId: Int = 0,
    ): List<Rect> {
        val (work, gapPx) = resolveWorkArea(context, displayId)
        val width = work.width()
        val usableTop = work.top
        val usableBottom = work.bottom
        val usableHeight = work.height()
        val density = context.resources.displayMetrics.density

        return when (layout) {
            WindowLayoutPreset.SPLIT_50_50 -> listOf(
                calculateBounds(context, WindowPreset.METADE_ESQUERDA, displayId),
                calculateBounds(context, WindowPreset.METADE_DIREITA, displayId),
            )
            WindowLayoutPreset.SPLIT_60_40 -> {
                val splitX = work.left + (width * 0.60f).toInt()
                listOf(
                    Rect(work.left + gapPx, usableTop + gapPx, splitX - (gapPx / 2), usableBottom - gapPx),
                    Rect(splitX + (gapPx / 2), usableTop + gapPx, work.right - gapPx, usableBottom - gapPx),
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
                val stepX = (40f * density).toInt()
                val stepY = (30f * density).toInt()
                val winW = (width * 0.52f).toInt().coerceIn(640, width - gapPx * 4)
                val winH = (usableHeight * 0.74f).toInt().coerceIn(460, usableHeight - gapPx * 2)
                (0 until n).map { idx ->
                    val left = (work.left + gapPx * 2 + idx * stepX).coerceAtMost(work.right - winW - gapPx)
                    val top = (usableTop + gapPx * 2 + idx * stepY).coerceAtMost(usableBottom - winH - gapPx)
                    Rect(left, top, left + winW, top + winH)
                }
            }
        }
    }
}
