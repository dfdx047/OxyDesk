// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.desktop

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.lifecycleScope
import dev.dfd.oxydesk.MainActivity
import dev.dfd.oxydesk.core.shizuku.ShizukuManager
import dev.dfd.oxydesk.core.state.HomeLauncherHelper
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.core.windowing.FreeformWindowManager
import dev.dfd.oxydesk.ui.theme.OxyDeskTheme
import kotlinx.coroutines.launch

/**
 * Área de Trabalho oficial do OxyDesk (Home Launcher selecionável no sistema).
 * Mantém o papel de parede do sistema sem a launcher da OnePlus por baixo.
 */
class DesktopLauncherActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        OxyDeskState.init(this)
        ShizukuManager.init(this)

        // Home launcher nunca fecha no botão Voltar
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (OxyDeskState.isStartMenuOpen.value) {
                        OxyDeskState.setStartMenuOpen(false)
                    }
                }
            },
        )

        lifecycleScope.launch {
            OxyDeskState.ensureAppsLoaded(this@DesktopLauncherActivity)
        }

        setContent {
            val visualTheme by OxyDeskState.visualTheme.collectAsState()
            OxyDeskTheme(visualTheme = visualTheme) {
                DesktopHomeUi(
                    onLaunchApp = { app, preset, allowFullscreenOverride ->
                        lifecycleScope.launch {
                            FreeformWindowManager.launchApp(
                                context = this@DesktopLauncherActivity,
                                app = app,
                                preset = preset,
                                allowFullscreenOverride = allowFullscreenOverride,
                            )
                        }
                    },
                    onArrangeWindows = {
                        lifecycleScope.launch {
                            FreeformWindowManager.arrangeWindowsSideBySide(this@DesktopLauncherActivity)
                        }
                    },
                    onOpenSettings = {
                        startActivity(
                            Intent(this@DesktopLauncherActivity, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    },
                    onSwitchDefaultHome = {
                        startActivity(HomeLauncherHelper.homeSettingsIntent())
                    },
                    onAddShortcut = { pkg -> OxyDeskState.addDesktopShortcut(pkg) },
                    onRemoveShortcut = { pkg -> OxyDeskState.removeDesktopShortcut(pkg) },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        OxyDeskState.setForegroundPackage(packageName)
        OxyDeskState.setFullscreenAppActive(false)
        ShizukuManager.refreshStatus()
        if (Settings.canDrawOverlays(this) && !OxyDeskState.isDesktopModeActive.value) {
            DesktopOverlayService.sendAction(this, DesktopOverlayService.ACTION_SET_DESKTOP, true)
        }
    }
}
