// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.core.gamemode

import android.util.Log
import dev.dfd.oxydesk.core.display.DisplayMonitor
import dev.dfd.oxydesk.core.shizuku.ShizukuManager
import dev.dfd.oxydesk.core.shizuku.ShizukuStatus
import dev.dfd.oxydesk.core.state.OxyDeskState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Aplica automaticamente perfis por jogo quando o aplicativo em primeiro plano muda
 * (100% orientado a eventos de acessibilidade, sem polling).
 */
object GameProfileManager {

    private const val TAG = "OxyDeskGameProfile"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var watchJob: Job? = null
    private var prevRefreshHz: Int? = null
    private var prevHudVisible: Boolean? = null
    private var prevHudLayout: HudLayoutStyle? = null
    private var appliedPackage: String? = null

    @Synchronized
    fun start() {
        if (watchJob != null) return
        watchJob = scope.launch {
            OxyDeskState.foregroundPackage.collect { pkg ->
                handleForegroundChanged(pkg)
            }
        }
    }

    @Synchronized
    fun stop() {
        watchJob?.cancel()
        watchJob = null
        appliedPackage = null
    }

    suspend fun applyNow(profile: GameProfile) {
        val display = DisplayMonitor.getTargetDisplayOrDefault(OxyDeskState.targetDisplayId.value)
        val dId = display?.displayId ?: 0
        val w = display?.width ?: 2120
        val h = display?.height ?: 3000

        if (ShizukuManager.status.value == ShizukuStatus.CONNECTED) {
            ShizukuManager.setRefreshRate(dId, w, h, profile.refreshRateHz)
            ShizukuManager.setGameMode(profile.packageName, profile.gameMode)
        }
        OxyDeskState.setSelectedRefreshRateHz(profile.refreshRateHz)
        OxyDeskState.setHudLayoutStyle(profile.hudLayout)
        if (profile.autoShowHud) {
            OxyDeskState.setTelemetryHudVisible(true)
        }
        OxyDeskState.setActiveGameProfile(profile)
        appliedPackage = profile.packageName
        Log.i(TAG, "Perfil aplicado para ${profile.packageName}: ${profile.refreshRateHz}Hz, mode=${profile.gameMode}")
    }

    private suspend fun handleForegroundChanged(pkg: String) {
        if (pkg.isBlank()) return
        val profiles = OxyDeskState.gameProfiles.value
        val match = profiles[pkg]

        if (match != null) {
            if (appliedPackage == null) {
                prevRefreshHz = OxyDeskState.selectedRefreshRateHz.value
                prevHudVisible = OxyDeskState.isTelemetryHudVisible.value
                prevHudLayout = OxyDeskState.hudLayoutStyle.value
            }
            if (appliedPackage != pkg) {
                applyNow(match)
            }
        } else if (appliedPackage != null) {
            restorePreviousState()
        }
    }

    private suspend fun restorePreviousState() {
        val restoreHz = prevRefreshHz ?: 0
        val restoreHud = prevHudVisible ?: false
        val restoreLayout = prevHudLayout ?: HudLayoutStyle.BAR_COMPACT
        val display = DisplayMonitor.getTargetDisplayOrDefault(OxyDeskState.targetDisplayId.value)
        if (ShizukuManager.status.value == ShizukuStatus.CONNECTED) {
            ShizukuManager.setRefreshRate(
                display?.displayId ?: 0,
                display?.width ?: 2120,
                display?.height ?: 3000,
                restoreHz,
            )
        }
        OxyDeskState.setSelectedRefreshRateHz(restoreHz)
        OxyDeskState.setTelemetryHudVisible(restoreHud)
        OxyDeskState.setHudLayoutStyle(restoreLayout)
        OxyDeskState.setActiveGameProfile(null)
        Log.i(TAG, "Perfil restaurado ao sair de $appliedPackage -> ${restoreHz}Hz")
        appliedPackage = null
        prevRefreshHz = null
        prevHudVisible = null
        prevHudLayout = null
    }
}
