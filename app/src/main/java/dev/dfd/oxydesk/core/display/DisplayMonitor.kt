// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.core.display

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Display
import dev.dfd.oxydesk.core.state.OxyDeskState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

data class DisplayTargetInfo(
    val displayId: Int,
    val name: String,
    val width: Int,
    val height: Int,
    val refreshRateHz: Int,
    val isExternal: Boolean,
) {
    val summaryPtBr: String
        get() = "$name (${width}×${height} • ${refreshRateHz} Hz)"
}

/**
 * Monitora displays internos e externos (USB-C / HDMI / WFD) via DisplayListener,
 * sem polling.
 */
object DisplayMonitor {

    private const val TAG = "OxyDeskDisplay"

    private val _displays = MutableStateFlow<List<DisplayTargetInfo>>(emptyList())
    val displays: StateFlow<List<DisplayTargetInfo>> = _displays.asStateFlow()

    private var displayManager: DisplayManager? = null
    private var registered = false

    private val listener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {
            refreshDisplays("Display adicionado: id=$displayId")
        }

        override fun onDisplayRemoved(displayId: Int) {
            refreshDisplays("Display removido: id=$displayId")
            if (OxyDeskState.targetDisplayId.value == displayId) {
                OxyDeskState.setTargetDisplayId(Display.DEFAULT_DISPLAY)
                OxyDeskState.setStatusMessage("Monitor externo desconectado; voltando para Tela do Tablet")
            }
        }

        override fun onDisplayChanged(displayId: Int) {
            refreshDisplays(null)
        }
    }

    @Synchronized
    fun start(context: Context) {
        val dm = displayManager ?: context.applicationContext.getSystemService(DisplayManager::class.java).also {
            displayManager = it
        }
        if (dm == null) return
        if (!registered) {
            registered = true
            dm.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
            refreshDisplays("DisplayMonitor iniciado")
        }
    }

    @Synchronized
    fun stop() {
        if (!registered) return
        registered = false
        runCatching { displayManager?.unregisterDisplayListener(listener) }
    }

    fun getTargetDisplayOrDefault(displayId: Int): DisplayTargetInfo? {
        val list = _displays.value
        return list.firstOrNull { it.displayId == displayId } ?: list.firstOrNull()
    }

    private fun refreshDisplays(reason: String?) {
        val dm = displayManager ?: return
        val raw = dm.displays ?: return
        val parsed = raw.mapNotNull { display ->
            val mode = display.mode ?: return@mapNotNull null
            val isExternal = display.displayId != Display.DEFAULT_DISPLAY
            val label = if (!isExternal) {
                "Tela do Tablet (0)"
            } else {
                val rawName = display.name?.takeIf { it.isNotBlank() } ?: "Monitor Externo"
                "$rawName (${display.displayId})"
            }
            DisplayTargetInfo(
                displayId = display.displayId,
                name = label,
                width = mode.physicalWidth,
                height = mode.physicalHeight,
                refreshRateHz = mode.refreshRate.roundToInt(),
                isExternal = isExternal,
            )
        }
        _displays.value = parsed
        if (reason != null) {
            Log.i(TAG, "$reason -> ${parsed.joinToString { it.summaryPtBr }}")
        }
    }
}
