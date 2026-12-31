// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import dev.dfd.oxydesk.core.display.DisplayMonitor
import dev.dfd.oxydesk.core.shizuku.ShizukuManager
import dev.dfd.oxydesk.core.state.HomeLauncherHelper
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.core.state.PermissionsHelper
import dev.dfd.oxydesk.core.state.PermissionsSnapshot
import dev.dfd.oxydesk.core.telemetry.TelemetryCollector
import dev.dfd.oxydesk.core.windowing.FreeformWindowManager
import dev.dfd.oxydesk.core.windowing.WindowPreset
import dev.dfd.oxydesk.desktop.DesktopLauncherActivity
import dev.dfd.oxydesk.desktop.DesktopOverlayService
import dev.dfd.oxydesk.ui.dashboard.DashboardScreen
import dev.dfd.oxydesk.ui.theme.OxyDeskTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var permissionsState by mutableStateOf<PermissionsSnapshot?>(null)
    private var isDefaultHome by mutableStateOf(false)
    private var currentHomeLabel by mutableStateOf("")

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        refreshPermissions()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        OxyDeskState.init(this)
        ShizukuManager.init(this)
        DisplayMonitor.start(this)

        lifecycleScope.launch {
            OxyDeskState.ensureAppsLoaded(this@MainActivity)
        }
        lifecycleScope.launch {
            ShizukuManager.status.collect {
                refreshPermissions()
            }
        }

        refreshPermissions()

        setContent {
            val visualTheme by OxyDeskState.visualTheme.collectAsState()
            OxyDeskTheme(visualTheme = visualTheme) {
                val snap = permissionsState ?: PermissionsHelper.checkAll(this)
                val shizukuStatus by ShizukuManager.status.collectAsState()
                val syncedSnap = snap.copy(shizukuStatus = shizukuStatus)

                DashboardScreen(
                    permissions = syncedSnap,
                    isOxyDeskDefaultHome = isDefaultHome,
                    currentHomeLabel = currentHomeLabel,
                    onRefreshPermissions = {
                        ShizukuManager.refreshStatus()
                        refreshPermissions()
                    },
                    onRequestShizuku = { ShizukuManager.requestPermission() },
                    onOpenShizukuApp = {
                        val intent = PermissionsHelper.shizukuLaunchIntent(this)
                        if (intent != null) {
                            startActivity(intent)
                        } else {
                            OxyDeskState.setStatusMessage("Aplicativo Shizuku não encontrado neste tablet")
                        }
                    },
                    onOpenOverlaySettings = {
                        startActivity(PermissionsHelper.overlaySettingsIntent(this))
                    },
                    onOpenAccessibilitySettings = {
                        startActivity(PermissionsHelper.accessibilitySettingsIntent())
                    },
                    onOpenUsageSettings = {
                        startActivity(PermissionsHelper.usageAccessSettingsIntent())
                    },
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onChooseDefaultHome = {
                        startActivity(HomeLauncherHelper.homeSettingsIntent())
                    },
                    onOpenDesktopHome = {
                        startActivity(
                            Intent(this, DesktopLauncherActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    },
                    onSelectVisualTheme = { theme ->
                        OxyDeskState.setVisualTheme(theme)
                    },
                    onToggleDesktopMode = { enabled ->
                        if (ensureOverlayReady()) {
                            DesktopOverlayService.sendAction(this, DesktopOverlayService.ACTION_SET_DESKTOP, enabled)
                        }
                    },
                    onToggleAutoHide = { enabled ->
                        OxyDeskState.setTaskbarAutoHideEnabled(enabled)
                    },
                    onToggleGameHub = { enabled ->
                        if (ensureOverlayReady()) {
                            DesktopOverlayService.sendAction(this, DesktopOverlayService.ACTION_SET_GAME_HUB, enabled)
                        }
                    },
                    onToggleHud = { enabled ->
                        if (ensureOverlayReady()) {
                            DesktopOverlayService.sendAction(this, DesktopOverlayService.ACTION_SET_HUD, enabled)
                        }
                    },
                    onSelectHudLayout = { style ->
                        OxyDeskState.setHudLayoutStyle(style)
                    },
                    onSelectDisplay = { id ->
                        OxyDeskState.setTargetDisplayId(id)
                    },
                    onRemoveGameProfile = { pkg ->
                        OxyDeskState.removeGameProfile(pkg)
                    },
                    onTestFreeformSettings = {
                        lifecycleScope.launch {
                            FreeformWindowManager.launchPackageFreeform(
                                this@MainActivity,
                                "com.android.settings",
                                WindowPreset.FLUTUANTE_CENTRAL,
                            )
                        }
                    },
                    onTestSideBySide = {
                        lifecycleScope.launch {
                            FreeformWindowManager.launchPackageFreeform(
                                this@MainActivity,
                                "com.oneplus.calculator",
                                WindowPreset.METADE_ESQUERDA,
                            )
                            FreeformWindowManager.launchPackageFreeform(
                                this@MainActivity,
                                "com.android.settings",
                                WindowPreset.METADE_DIREITA,
                            )
                        }
                    },
                    onOpenStartMenu = {
                        if (ensureOverlayReady()) {
                            DesktopOverlayService.sendAction(this, DesktopOverlayService.ACTION_TOGGLE_START_MENU)
                        }
                    },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        TelemetryCollector.acquire(this, "dashboard")
    }

    override fun onResume() {
        super.onResume()
        OxyDeskState.setForegroundPackage(packageName)
        OxyDeskState.setFullscreenAppActive(false)
        ShizukuManager.refreshStatus()
        refreshPermissions()
    }

    override fun onStop() {
        TelemetryCollector.release("dashboard")
        super.onStop()
    }

    private fun refreshPermissions() {
        permissionsState = PermissionsHelper.checkAll(this)
        isDefaultHome = HomeLauncherHelper.isOxyDeskDefaultHome(this)
        currentHomeLabel = HomeLauncherHelper.getCurrentDefaultHomeLabel(this)
    }

    private fun ensureOverlayReady(): Boolean {
        if (Settings.canDrawOverlays(this)) return true
        OxyDeskState.setStatusMessage("Conceda a permissão de sobreposição (Overlay) primeiro")
        startActivity(PermissionsHelper.overlaySettingsIntent(this))
        return false
    }
}
