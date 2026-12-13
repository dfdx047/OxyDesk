package dev.dfd.oxydesk.desktop

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import dev.dfd.oxydesk.MainActivity
import dev.dfd.oxydesk.R
import dev.dfd.oxydesk.core.display.DisplayMonitor
import dev.dfd.oxydesk.core.gamemode.GameProfileManager
import dev.dfd.oxydesk.core.shizuku.ShizukuManager
import dev.dfd.oxydesk.core.state.HomeLauncherHelper
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.core.state.TaskbarAlignment
import dev.dfd.oxydesk.core.state.TaskbarConfig
import dev.dfd.oxydesk.core.state.TaskbarStyle
import dev.dfd.oxydesk.core.telemetry.BatteryBadgeState
import dev.dfd.oxydesk.core.telemetry.TelemetryCollector
import dev.dfd.oxydesk.core.windowing.FreeformWindowManager
import dev.dfd.oxydesk.core.windowing.RunningWindow
import dev.dfd.oxydesk.core.windowing.WindowBoundsCalculator
import dev.dfd.oxydesk.core.windowing.WindowPreset
import dev.dfd.oxydesk.gamemode.GameHubHandleUi
import dev.dfd.oxydesk.gamemode.GameHubPanelUi
import dev.dfd.oxydesk.gamemode.TelemetryHudUi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class DesktopOverlayService : Service() {

    companion object {
        private const val TAG = "OxyDeskOverlaySvc"
        private const val CHANNEL_ID = "oxydesk_overlay_channel"
        private const val NOTIFICATION_ID = 2042

        const val ACTION_TOGGLE_DESKTOP = "dev.dfd.oxydesk.action.TOGGLE_DESKTOP"
        const val ACTION_SET_DESKTOP = "dev.dfd.oxydesk.action.SET_DESKTOP"
        const val ACTION_SET_GAME_HUB = "dev.dfd.oxydesk.action.SET_GAME_HUB"
        const val ACTION_SET_HUD = "dev.dfd.oxydesk.action.SET_HUD"
        const val ACTION_TOGGLE_START_MENU = "dev.dfd.oxydesk.action.TOGGLE_START_MENU"
        const val ACTION_TOGGLE_CONTROL_CENTER = "dev.dfd.oxydesk.action.TOGGLE_CONTROL_CENTER"
        const val ACTION_OPEN_GAME_PANEL = "dev.dfd.oxydesk.action.OPEN_GAME_PANEL"
        const val ACTION_ALT_TAB_NEXT = "dev.dfd.oxydesk.action.ALT_TAB_NEXT"
        const val ACTION_ALT_TAB_COMMIT = "dev.dfd.oxydesk.action.ALT_TAB_COMMIT"
        const val ACTION_SHOW_DESKTOP = "dev.dfd.oxydesk.action.SHOW_DESKTOP"
        const val ACTION_SNAP_FOCUSED = "dev.dfd.oxydesk.action.SNAP_FOCUSED"
        const val ACTION_CLOSE_FOCUSED = "dev.dfd.oxydesk.action.CLOSE_FOCUSED"
        const val ACTION_STOP_ALL = "dev.dfd.oxydesk.action.STOP_ALL"
        const val EXTRA_ENABLED = "extra_enabled"
        const val EXTRA_PRESET = "extra_preset"

        fun sendAction(context: Context, action: String, enabled: Boolean? = null) {
            val intent = Intent(context, DesktopOverlayService::class.java).apply {
                this.action = action
                if (enabled != null) {
                    putExtra(EXTRA_ENABLED, enabled)
                }
            }
            if (action == ACTION_STOP_ALL) {
                context.startService(intent)
            } else {
                context.startForegroundService(intent)
            }
        }

        fun sendSnapFocused(context: Context, preset: WindowPreset) {
            val intent = Intent(context, DesktopOverlayService::class.java).apply {
                action = ACTION_SNAP_FOCUSED
                putExtra(EXTRA_PRESET, preset.name)
            }
            context.startForegroundService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager

    private var taskbarHost: OverlayHost? = null
    private var autoHideTriggerHost: OverlayHost? = null
    private var startMenuHost: OverlayHost? = null
    private var controlCenterHost: OverlayHost? = null
    private var altTabHost: OverlayHost? = null
    private var gameHandleHost: OverlayHost? = null
    private var gamePanelHost: OverlayHost? = null
    private var hudHost: OverlayHost? = null
    private var titleBarHost: OverlayHost? = null

    private var taskbarParams: WindowManager.LayoutParams? = null
    private var gameHandleParams: WindowManager.LayoutParams? = null
    private var hudParams: WindowManager.LayoutParams? = null
    private var hudLockedApplied: Boolean? = null
    private var titleBarParams: WindowManager.LayoutParams? = null
    private var titleBarTaskId: Int = -1
    private var lastTitleBarBounds: Rect? = null
    private var titleBarRepositionJob: Job? = null
    private var windowsRefreshJob: Job? = null
    private var autoHideTimerJob: Job? = null
    private var hasProcessedCommand = false

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WindowManager::class.java)
        OxyDeskState.init(this)
        ShizukuManager.init(this)
        BatteryBadgeState.register(this)
        DisplayMonitor.start(this)
        GameProfileManager.start()
        ensureNotificationChannel()
        startForegroundCompat()

        serviceScope.launch {
            OxyDeskState.ensureAppsLoaded(this@DesktopOverlayService)
        }

        observeOverlayState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundCompat()

        if (!Settings.canDrawOverlays(this)) {
            OxyDeskState.setStatusMessage("Permissão de sobreposição (Overlay) necessária")
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_TOGGLE_DESKTOP -> {
                val next = !OxyDeskState.isDesktopModeActive.value
                OxyDeskState.setDesktopModeActive(next)
            }
            ACTION_SET_DESKTOP -> {
                OxyDeskState.setDesktopModeActive(intent.getBooleanExtra(EXTRA_ENABLED, true))
            }
            ACTION_SET_GAME_HUB -> {
                OxyDeskState.setGameHubEnabled(intent.getBooleanExtra(EXTRA_ENABLED, true))
            }
            ACTION_SET_HUD -> {
                OxyDeskState.setTelemetryHudVisible(intent.getBooleanExtra(EXTRA_ENABLED, true))
            }
            ACTION_TOGGLE_START_MENU -> {
                if (!OxyDeskState.isDesktopModeActive.value && !OxyDeskState.isTaskbarForcedInGame.value) {
                    OxyDeskState.setDesktopModeActive(true)
                }
                OxyDeskState.setTaskbarRevealedFromAutoHide(true)
                OxyDeskState.toggleStartMenu()
            }
            ACTION_TOGGLE_CONTROL_CENTER -> {
                OxyDeskState.setTaskbarRevealedFromAutoHide(true)
                OxyDeskState.toggleControlCenter()
            }
            ACTION_OPEN_GAME_PANEL -> {
                OxyDeskState.setGameHubEnabled(true)
                OxyDeskState.setGamePanelOpen(true)
            }
            ACTION_ALT_TAB_NEXT -> {
                serviceScope.launch {
                    FreeformWindowManager.refreshRunningWindows(this@DesktopOverlayService)
                    val count = OxyDeskState.openWindows.value.size
                    OxyDeskState.openOrStepAltTab(count)
                }
            }
            ACTION_ALT_TAB_COMMIT -> {
                val windows = OxyDeskState.openWindows.value
                val idx = OxyDeskState.altTabSelectedIndex.value
                OxyDeskState.closeAltTab()
                if (windows.isNotEmpty()) {
                    val chosen = windows[idx.coerceIn(0, windows.lastIndex)]
                    serviceScope.launch {
                        FreeformWindowManager.focusWindow(this@DesktopOverlayService, chosen)
                    }
                }
            }
            ACTION_SHOW_DESKTOP -> {
                OxyDeskState.setStartMenuOpen(false)
                OxyDeskState.setControlCenterOpen(false)
                FreeformWindowManager.showDesktop(this)
            }
            ACTION_SNAP_FOCUSED -> {
                val presetName = intent.getStringExtra(EXTRA_PRESET)
                val preset = runCatching {
                    if (presetName != null) WindowPreset.valueOf(presetName) else WindowPreset.FLUTUANTE_CENTRAL
                }.getOrDefault(WindowPreset.FLUTUANTE_CENTRAL)
                serviceScope.launch {
                    FreeformWindowManager.snapFocusedWindow(this@DesktopOverlayService, preset)
                }
            }
            ACTION_CLOSE_FOCUSED -> {
                serviceScope.launch {
                    FreeformWindowManager.closeFocusedWindow(this@DesktopOverlayService)
                }
            }
            ACTION_STOP_ALL -> {
                OxyDeskState.setDesktopModeActive(false)
                OxyDeskState.setGameHubEnabled(false)
                OxyDeskState.setTelemetryHudVisible(false)
                stopSelfCleanly()
                return START_NOT_STICKY
            }
        }
        hasProcessedCommand = true
        checkStopIfIdle()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        windowsRefreshJob?.cancel()
        autoHideTimerJob?.cancel()
        TelemetryCollector.release("hud_overlay")
        TelemetryCollector.release("game_panel")
        BatteryBadgeState.unregister(this)
        DisplayMonitor.stop()
        GameProfileManager.stop()
        removeAllOverlays()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun observeOverlayState() {
        serviceScope.launch {
            combine(
                OxyDeskState.isDesktopModeActive,
                OxyDeskState.isTaskbarForcedInGame,
                OxyDeskState.isTaskbarAutoHideEnabled,
                OxyDeskState.isFullscreenAppActive,
                OxyDeskState.isTaskbarRevealedFromAutoHide,
                OxyDeskState.isStartMenuOpen,
                OxyDeskState.isControlCenterOpen,
                OxyDeskState.isAltTabOpen,
                OxyDeskState.isGameHubEnabled,
                OxyDeskState.isGamePanelOpen,
                OxyDeskState.taskbarConfig,
            ) { values ->
                val desktop = values[0] as Boolean
                val forced = values[1] as Boolean
                val autoHide = values[2] as Boolean
                val fullscreenActive = values[3] as Boolean
                val revealed = values[4] as Boolean
                val startOpen = values[5] as Boolean
                val centerOpen = values[6] as Boolean
                val altTabOpen = values[7] as Boolean
                val gameHub = values[8] as Boolean
                val gamePanel = values[9] as Boolean
                val tbConfig = values[10] as TaskbarConfig

                val desktopBarRequested = desktop || forced
                val autoHideTriggered = (autoHide || fullscreenActive) && !forced
                val hideCollapsed = desktop && autoHideTriggered && !revealed && !startOpen && !centerOpen
                OverlayVisibilitySnapshot(
                    showTaskbar = desktopBarRequested && !hideCollapsed,
                    showAutoHideTrigger = desktopBarRequested && hideCollapsed,
                    showStartMenu = desktopBarRequested && startOpen,
                    showControlCenter = desktopBarRequested && centerOpen,
                    showAltTab = altTabOpen,
                    showGameHandle = gameHub,
                    showGamePanel = gameHub && gamePanel,
                    taskbarConfig = tbConfig,
                )
            }.collect { snap ->
                if (!Settings.canDrawOverlays(this@DesktopOverlayService)) return@collect
                syncTaskbar(snap.showTaskbar, snap.taskbarConfig)
                syncAutoHideTrigger(snap.showAutoHideTrigger)
                syncStartMenu(snap.showStartMenu, snap.taskbarConfig)
                syncControlCenter(snap.showControlCenter)
                syncAltTab(snap.showAltTab)
                syncGameHandle(snap.showGameHandle)
                syncGamePanel(snap.showGamePanel)
                if (snap.showTaskbar && snap.taskbarConfig.showMiniTelemetry) {
                    TelemetryCollector.acquire(this@DesktopOverlayService, "taskbar_mini")
                } else {
                    TelemetryCollector.release("taskbar_mini")
                }
                checkStopIfIdle()
            }
        }

        // Barra de título Liquid Glass flutuante acoplada apenas à janela freeform em foco
        serviceScope.launch {
            combine(
                OxyDeskState.isDesktopModeActive,
                OxyDeskState.isFloatingTitleBarEnabled,
                OxyDeskState.isStartMenuOpen,
                OxyDeskState.isControlCenterOpen,
                OxyDeskState.isAltTabOpen,
                OxyDeskState.isGamePanelOpen,
                OxyDeskState.openWindows,
                OxyDeskState.foregroundPackage,
            ) { values ->
                val desktop = values[0] as Boolean
                val enabled = values[1] as Boolean
                val startOpen = values[2] as Boolean
                val centerOpen = values[3] as Boolean
                val altTab = values[4] as Boolean
                val gamePanel = values[5] as Boolean
                @Suppress("UNCHECKED_CAST")
                val windows = values[6] as List<RunningWindow>
                val fgPkg = values[7] as String

                if (!desktop || !enabled || startOpen || centerOpen || altTab || gamePanel) {
                    null
                } else {
                    val focused = windows.firstOrNull { it.isFocused && it.visible && it.isFreeform }
                        ?: windows.firstOrNull { it.packageName == fgPkg && it.visible && it.isFreeform }
                    if (focused != null && focused.bounds.width() > 240 && focused.bounds.height() > 200) {
                        focused
                    } else {
                        null
                    }
                }
            }.collect { focusedWindow ->
                if (!Settings.canDrawOverlays(this@DesktopOverlayService)) return@collect
                syncFloatingTitleBar(focusedWindow)
            }
        }

        serviceScope.launch {
            combine(
                OxyDeskState.isTelemetryHudVisible,
                OxyDeskState.isTelemetryHudLocked,
            ) { visible, locked -> visible to locked }
                .collect { (visible, locked) ->
                    if (!Settings.canDrawOverlays(this@DesktopOverlayService)) return@collect
                    syncHud(visible, locked)
                    checkStopIfIdle()
                }
        }

        // Refresh orientado a eventos quando o app em foco muda
        serviceScope.launch {
            OxyDeskState.foregroundPackage.drop(1).collect { pkg ->
                if (taskbarHost != null || OxyDeskState.isFullscreenAppActive.value) {
                    FreeformWindowManager.refreshRunningWindows(this@DesktopOverlayService)
                }
                if ((OxyDeskState.isTaskbarAutoHideEnabled.value || OxyDeskState.isFullscreenAppActive.value) && pkg.isNotBlank()) {
                    OxyDeskState.setTaskbarRevealedFromAutoHide(false)
                }
            }
        }
    }

    private data class OverlayVisibilitySnapshot(
        val showTaskbar: Boolean,
        val showAutoHideTrigger: Boolean,
        val showStartMenu: Boolean,
        val showControlCenter: Boolean,
        val showAltTab: Boolean,
        val showGameHandle: Boolean,
        val showGamePanel: Boolean,
        val taskbarConfig: TaskbarConfig,
    )

    private fun checkStopIfIdle() {
        if (!hasProcessedCommand) return
        val anyActive = OxyDeskState.isDesktopModeActive.value ||
            OxyDeskState.isTaskbarForcedInGame.value ||
            OxyDeskState.isGameHubEnabled.value ||
            OxyDeskState.isTelemetryHudVisible.value ||
            OxyDeskState.isAltTabOpen.value
        if (!anyActive) {
            stopSelfCleanly()
        }
    }

    private fun bumpAutoHideCountdown() {
        autoHideTimerJob?.cancel()
        if (!OxyDeskState.isTaskbarAutoHideEnabled.value) return
        autoHideTimerJob = serviceScope.launch {
            delay(4500L)
            if (!OxyDeskState.isStartMenuOpen.value && !OxyDeskState.isControlCenterOpen.value) {
                OxyDeskState.setTaskbarRevealedFromAutoHide(false)
            }
        }
    }

    private fun buildTaskbarParams(config: TaskbarConfig): WindowManager.LayoutParams {
        val dm = resources.displayMetrics
        val displayWidthPx = windowManager.currentWindowMetrics.bounds.width().coerceAtLeast(dm.widthPixels)
        val isFixed = config.style == TaskbarStyle.FIXED_BAR
        val widthPx = if (isFixed) {
            displayWidthPx
        } else {
            (displayWidthPx * 0.92f).roundToInt().coerceAtMost((1160 * dm.density).roundToInt())
        }
        return WindowManager.LayoutParams(
            widthPx,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = if (isFixed) 0 else (10 * dm.density).roundToInt()
        }
    }

    private fun syncTaskbar(show: Boolean, config: TaskbarConfig) {
        if (show && taskbarHost == null) {
            val host = createOverlayComposeView(this) {
                TaskbarUi(
                    onToggleStartMenu = { OxyDeskState.toggleStartMenu() },
                    onLaunchPinned = { app ->
                        OxyDeskState.setStartMenuOpen(false)
                        OxyDeskState.setControlCenterOpen(false)
                        serviceScope.launch {
                            FreeformWindowManager.launchApp(this@DesktopOverlayService, app)
                        }
                    },
                    onFocusWindow = { win ->
                        serviceScope.launch {
                            FreeformWindowManager.focusWindow(this@DesktopOverlayService, win)
                        }
                    },
                    onMinimizeWindow = { win ->
                        serviceScope.launch {
                            FreeformWindowManager.minimizeWindow(this@DesktopOverlayService, win)
                        }
                    },
                    onSnapWindow = { win, preset ->
                        serviceScope.launch {
                            FreeformWindowManager.snapTask(this@DesktopOverlayService, win.taskId, preset)
                        }
                    },
                    onTogglePin = { pkg -> OxyDeskState.togglePinPackage(pkg) },
                    onCloseWindow = { win ->
                        serviceScope.launch {
                            FreeformWindowManager.closeWindow(this@DesktopOverlayService, win)
                        }
                    },
                    onApplyLayout = { layout ->
                        serviceScope.launch {
                            FreeformWindowManager.applyLayout(this@DesktopOverlayService, layout)
                        }
                    },
                    onToggleControlCenter = { OxyDeskState.toggleControlCenter() },
                    onToggleGamePanel = {
                        OxyDeskState.setGameHubEnabled(true)
                        OxyDeskState.toggleGamePanel()
                    },
                    onOpenAltTab = {
                        OxyDeskState.setStartMenuOpen(false)
                        OxyDeskState.setControlCenterOpen(false)
                        serviceScope.launch {
                            FreeformWindowManager.refreshRunningWindows(this@DesktopOverlayService)
                            OxyDeskState.openOrStepAltTab(OxyDeskState.openWindows.value.size)
                        }
                    },
                    onOpenSettings = {
                        OxyDeskState.setStartMenuOpen(false)
                        OxyDeskState.setControlCenterOpen(false)
                        startActivity(
                            Intent(this@DesktopOverlayService, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    },
                    onShowDesktop = {
                        OxyDeskState.setStartMenuOpen(false)
                        OxyDeskState.setControlCenterOpen(false)
                        FreeformWindowManager.showDesktop(this@DesktopOverlayService)
                    },
                    onBack = { OxyAccessibilityService.performBackAction() },
                    onHome = { FreeformWindowManager.showDesktop(this@DesktopOverlayService) },
                    onRecents = { OxyAccessibilityService.performRecentsAction() },
                )
            }
            val params = buildTaskbarParams(config)
            if (safeAddView(host, params)) {
                taskbarHost = host
                taskbarParams = params
                startWindowsRefreshLoop()
                if (OxyDeskState.isTaskbarAutoHideEnabled.value || OxyDeskState.isFullscreenAppActive.value) {
                    bumpAutoHideCountdown()
                }
            }
        } else if (show && taskbarHost != null) {
            val next = buildTaskbarParams(config)
            val prev = taskbarParams
            if (prev == null || prev.width != next.width || prev.y != next.y) {
                taskbarParams = next
                runCatching { windowManager.updateViewLayout(taskbarHost?.view, next) }
            }
        } else if (!show && taskbarHost != null) {
            windowsRefreshJob?.cancel()
            windowsRefreshJob = null
            autoHideTimerJob?.cancel()
            safeRemoveView(taskbarHost)
            taskbarHost = null
            taskbarParams = null
        }
    }

    private fun syncAutoHideTrigger(show: Boolean) {
        if (show && autoHideTriggerHost == null) {
            val host = createOverlayComposeView(this) {
                Box(
                    modifier = Modifier
                        .width(360.dp)
                        .height(14.dp)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    if (ev.type == PointerEventType.Enter || ev.type == PointerEventType.Move) {
                                        OxyDeskState.setTaskbarRevealedFromAutoHide(true)
                                        bumpAutoHideCountdown()
                                    }
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectVerticalDragGestures { _, dragAmount ->
                                if (dragAmount < -6f) {
                                    OxyDeskState.setTaskbarRevealedFromAutoHide(true)
                                    bumpAutoHideCountdown()
                                }
                            }
                        }
                        .clickable {
                            OxyDeskState.setTaskbarRevealedFromAutoHide(true)
                            bumpAutoHideCountdown()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(110.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.45f)),
                    )
                }
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                y = 0
            }
            if (safeAddView(host, params)) {
                autoHideTriggerHost = host
            }
        } else if (!show && autoHideTriggerHost != null) {
            safeRemoveView(autoHideTriggerHost)
            autoHideTriggerHost = null
        }
    }

    private fun startWindowsRefreshLoop() {
        windowsRefreshJob?.cancel()
        windowsRefreshJob = serviceScope.launch {
            while (isActive) {
                FreeformWindowManager.refreshRunningWindows(this@DesktopOverlayService)
                delay(4000L)
            }
        }
    }

    private fun syncStartMenu(show: Boolean, config: TaskbarConfig) {
        if (show && startMenuHost == null) {
            val dm = resources.displayMetrics
            val bounds = windowManager.currentWindowMetrics.bounds
            val screenW = bounds.width().coerceAtLeast(dm.widthPixels)
            val screenH = bounds.height().coerceAtLeast(dm.heightPixels)
            val taskbarHeightPx = (config.density.heightDp * dm.density).roundToInt()
            val taskbarBottomMargin = if (config.style == TaskbarStyle.FIXED_BAR) 0 else (10 * dm.density).roundToInt()
            val taskbarReservePx = taskbarHeightPx + taskbarBottomMargin

            val menuW = (screenW * 0.56f).roundToInt()
                .coerceIn((420 * dm.density).roundToInt(), (740 * dm.density).roundToInt())
                .coerceAtMost(screenW - (24 * dm.density).roundToInt())
            val maxMenuH = (screenH - taskbarReservePx - (44 * dm.density).roundToInt())
                .coerceAtLeast((300 * dm.density).roundToInt())
            val menuH = (screenH * 0.66f).roundToInt()
                .coerceIn((340 * dm.density).roundToInt(), (580 * dm.density).roundToInt())
                .coerceAtMost(maxMenuH)

            val host = createOverlayComposeView(this) {
                StartMenuUi(
                    onLaunchApp = { app, preset ->
                        OxyDeskState.setStartMenuOpen(false)
                        serviceScope.launch {
                            FreeformWindowManager.launchApp(this@DesktopOverlayService, app, preset)
                        }
                    },
                    onTogglePin = { pkg -> OxyDeskState.togglePinPackage(pkg) },
                    onClose = { OxyDeskState.setStartMenuOpen(false) },
                )
            }
            val params = WindowManager.LayoutParams(
                menuW,
                menuH,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = if (config.alignment == TaskbarAlignment.LEFT) {
                    Gravity.BOTTOM or Gravity.START
                } else {
                    Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                }
                x = if (config.alignment == TaskbarAlignment.LEFT) (12 * dm.density).roundToInt() else 0
                y = taskbarReservePx + (8 * dm.density).roundToInt()
            }
            if (safeAddView(host, params)) {
                startMenuHost = host
            }
        } else if (!show && startMenuHost != null) {
            safeRemoveView(startMenuHost)
            startMenuHost = null
        }
    }

    private fun syncFloatingTitleBar(window: RunningWindow?) {
        if (window == null) {
            titleBarRepositionJob?.cancel()
            titleBarRepositionJob = null
            if (titleBarHost != null) {
                safeRemoveView(titleBarHost)
                titleBarHost = null
                titleBarParams = null
                titleBarTaskId = -1
                lastTitleBarBounds = null
            }
            return
        }

        val dm = resources.displayMetrics
        val barH = (28 * dm.density).roundToInt()
        val statusBarPx = WindowBoundsCalculator.readStatusBarHeightPx(this)
        val targetX = window.bounds.left.coerceAtLeast(0)
        val targetY = (window.bounds.top - barH).coerceAtLeast(statusBarPx)
        val targetW = window.bounds.width().coerceAtLeast((220 * dm.density).roundToInt())

        if (titleBarHost == null || titleBarTaskId != window.taskId) {
            titleBarRepositionJob?.cancel()
            safeRemoveView(titleBarHost)
            titleBarHost = null

            val host = createOverlayComposeView(this) {
                val activeWindows by OxyDeskState.openWindows.collectAsState()
                val liveWin = activeWindows.firstOrNull { it.taskId == window.taskId } ?: window
                WindowTitleBarUi(
                    window = liveWin,
                    onMinimize = {
                        serviceScope.launch { FreeformWindowManager.minimizeWindow(this@DesktopOverlayService, liveWin) }
                    },
                    onSnap = { preset ->
                        serviceScope.launch { FreeformWindowManager.snapTask(this@DesktopOverlayService, liveWin.taskId, preset) }
                    },
                    onMaximize = {
                        serviceScope.launch {
                            FreeformWindowManager.snapTask(this@DesktopOverlayService, liveWin.taskId, WindowPreset.MAXIMIZADO)
                        }
                    },
                    onClose = {
                        serviceScope.launch { FreeformWindowManager.closeWindow(this@DesktopOverlayService, liveWin) }
                    },
                )
            }
            val params = WindowManager.LayoutParams(
                targetW,
                barH,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = targetX
                y = targetY
            }
            if (safeAddView(host, params)) {
                titleBarHost = host
                titleBarParams = params
                titleBarTaskId = window.taskId
                lastTitleBarBounds = Rect(window.bounds)
            }
        } else if (lastTitleBarBounds != window.bounds) {
            lastTitleBarBounds = Rect(window.bounds)
            // Oculta temporariamente durante movimentação/redimensionamento para manter 0 lag no mouse
            titleBarHost?.view?.visibility = View.GONE
            titleBarRepositionJob?.cancel()
            titleBarRepositionJob = serviceScope.launch {
                delay(320L)
                val p = titleBarParams ?: return@launch
                p.x = targetX
                p.y = targetY
                p.width = targetW
                runCatching {
                    windowManager.updateViewLayout(titleBarHost?.view, p)
                    titleBarHost?.view?.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun syncControlCenter(show: Boolean) {
        if (show && controlCenterHost == null) {
            val dm = resources.displayMetrics
            val host = createOverlayComposeView(this) {
                ControlCenterUi(
                    onSetRefreshRate = { hz ->
                        OxyDeskState.setSelectedRefreshRateHz(hz)
                        val disp = DisplayMonitor.getTargetDisplayOrDefault(OxyDeskState.targetDisplayId.value)
                        serviceScope.launch {
                            ShizukuManager.setRefreshRate(
                                disp?.displayId ?: 0,
                                disp?.width ?: 2120,
                                disp?.height ?: 3000,
                                hz,
                            )
                        }
                    },
                    onSetBrightness = { pct ->
                        val dId = OxyDeskState.targetDisplayId.value
                        serviceScope.launch {
                            ShizukuManager.setBrightnessPercent(dId, pct)
                        }
                    },
                    onSelectDisplay = { id -> OxyDeskState.setTargetDisplayId(id) },
                    onToggleGameHub = { OxyDeskState.setGameHubEnabled(it) },
                    onToggleHud = { OxyDeskState.setTelemetryHudVisible(it) },
                    onToggleAutoHide = { OxyDeskState.setTaskbarAutoHideEnabled(it) },
                    onOpenOpenCanvas = {
                        OxyDeskState.setControlCenterOpen(false)
                        FreeformWindowManager.openOpenCanvas(this@DesktopOverlayService)
                    },
                    onOpenWirelessCast = {
                        OxyDeskState.setControlCenterOpen(false)
                        FreeformWindowManager.openWirelessCast(this@DesktopOverlayService)
                    },
                    onOpenDashboard = {
                        OxyDeskState.setControlCenterOpen(false)
                        startActivity(
                            Intent(this@DesktopOverlayService, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    },
                    onSwitchLauncher = {
                        OxyDeskState.setControlCenterOpen(false)
                        startActivity(HomeLauncherHelper.homeSettingsIntent())
                    },
                    onClose = { OxyDeskState.setControlCenterOpen(false) },
                )
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.END
                x = (70 * dm.density).roundToInt()
                y = (76 * dm.density).roundToInt()
            }
            if (safeAddView(host, params)) {
                controlCenterHost = host
            }
        } else if (!show && controlCenterHost != null) {
            safeRemoveView(controlCenterHost)
            controlCenterHost = null
        }
    }

    private fun syncAltTab(show: Boolean) {
        if (show && altTabHost == null) {
            val host = createOverlayComposeView(this) {
                AltTabSwitcherUi(
                    onSelectWindow = { win ->
                        OxyDeskState.closeAltTab()
                        serviceScope.launch {
                            FreeformWindowManager.focusWindow(this@DesktopOverlayService, win)
                        }
                    },
                    onDismiss = { OxyDeskState.closeAltTab() },
                )
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.CENTER
            }
            if (safeAddView(host, params)) {
                altTabHost = host
            }
        } else if (!show && altTabHost != null) {
            safeRemoveView(altTabHost)
            altTabHost = null
        }
    }

    private fun syncGameHandle(show: Boolean) {
        if (show && gameHandleHost == null) {
            val dm = resources.displayMetrics
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.END or Gravity.TOP
                x = 0
                y = (dm.heightPixels * 0.28f).roundToInt()
            }
            val host = createOverlayComposeView(this) {
                val panelOpen = OxyDeskState.isGamePanelOpen.value
                GameHubHandleUi(
                    isPanelOpen = panelOpen,
                    onTap = { OxyDeskState.toggleGamePanel() },
                    onDragY = { dy ->
                        val p = gameHandleParams ?: return@GameHubHandleUi
                        p.y = (p.y + dy.roundToInt()).coerceIn(60, dm.heightPixels - 240)
                        runCatching { windowManager.updateViewLayout(gameHandleHost?.view, p) }
                    },
                )
            }
            if (safeAddView(host, params)) {
                gameHandleHost = host
                gameHandleParams = params
            }
        } else if (!show && gameHandleHost != null) {
            safeRemoveView(gameHandleHost)
            gameHandleHost = null
            gameHandleParams = null
        }
    }

    private fun syncGamePanel(show: Boolean) {
        if (show && gamePanelHost == null) {
            TelemetryCollector.acquire(this, "game_panel")
            val dm = resources.displayMetrics
            val host = createOverlayComposeView(this) {
                GameHubPanelUi(
                    onToggleHud = { OxyDeskState.setTelemetryHudVisible(it) },
                    onToggleHudLock = { OxyDeskState.setTelemetryHudLocked(it) },
                    onToggleTaskbarInGame = { OxyDeskState.setTaskbarForcedInGame(it) },
                    onLaunchFloatingApp = { app ->
                        OxyDeskState.setGamePanelOpen(false)
                        serviceScope.launch {
                            FreeformWindowManager.launchApp(
                                this@DesktopOverlayService,
                                app,
                                WindowPreset.FLUTUANTE_CENTRAL,
                            )
                        }
                    },
                    onSetRefreshRate = { hz ->
                        OxyDeskState.setSelectedRefreshRateHz(hz)
                        val disp = DisplayMonitor.getTargetDisplayOrDefault(OxyDeskState.targetDisplayId.value)
                        serviceScope.launch {
                            ShizukuManager.setRefreshRate(
                                disp?.displayId ?: 0,
                                disp?.width ?: 2120,
                                disp?.height ?: 3000,
                                hz,
                            )
                        }
                    },
                    onSetGameMode = { pkg, mode ->
                        serviceScope.launch {
                            ShizukuManager.setGameMode(pkg, mode)
                        }
                    },
                    onSaveGameProfile = { profile ->
                        OxyDeskState.saveGameProfile(profile)
                        serviceScope.launch {
                            GameProfileManager.applyNow(profile)
                        }
                    },
                    onRemoveGameProfile = { pkg ->
                        OxyDeskState.removeGameProfile(pkg)
                    },
                    onToggleFavoriteApp = { pkg ->
                        OxyDeskState.toggleFavoriteGameApp(pkg)
                    },
                    onOpenOpenCanvas = {
                        OxyDeskState.setGamePanelOpen(false)
                        FreeformWindowManager.openOpenCanvas(this@DesktopOverlayService)
                    },
                    onOpenSmartSidebar = {
                        OxyDeskState.setGamePanelOpen(false)
                        FreeformWindowManager.openSmartSidebarSettings(this@DesktopOverlayService)
                    },
                    onOpenWirelessCast = {
                        OxyDeskState.setGamePanelOpen(false)
                        FreeformWindowManager.openWirelessCast(this@DesktopOverlayService)
                    },
                    onClosePanel = { OxyDeskState.setGamePanelOpen(false) },
                )
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
                x = (36 * dm.density).roundToInt()
                y = 0
            }
            if (safeAddView(host, params)) {
                gamePanelHost = host
            }
        } else if (!show && gamePanelHost != null) {
            TelemetryCollector.release("game_panel")
            safeRemoveView(gamePanelHost)
            gamePanelHost = null
        }
    }

    private fun syncHud(show: Boolean, locked: Boolean) {
        if (show) {
            TelemetryCollector.acquire(this, "hud_overlay")
            val dm = resources.displayMetrics
            if (hudHost == null) {
                val flags = buildHudFlags(locked)
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    flags,
                    PixelFormat.TRANSLUCENT,
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = (24 * dm.density).roundToInt()
                    y = (36 * dm.density).roundToInt()
                }
                val host = createOverlayComposeView(this) {
                    val isLocked = OxyDeskState.isTelemetryHudLocked.value
                    TelemetryHudUi(
                        locked = isLocked,
                        onDrag = { dx, dy ->
                            val p = hudParams ?: return@TelemetryHudUi
                            p.x = (p.x + dx.roundToInt()).coerceIn(0, dm.widthPixels - 220)
                            p.y = (p.y + dy.roundToInt()).coerceIn(0, dm.heightPixels - 120)
                            runCatching { windowManager.updateViewLayout(hudHost?.view, p) }
                        },
                    )
                }
                if (safeAddView(host, params)) {
                    hudHost = host
                    hudParams = params
                    hudLockedApplied = locked
                }
            } else if (hudLockedApplied != locked) {
                val p = hudParams ?: return
                p.flags = buildHudFlags(locked)
                hudLockedApplied = locked
                runCatching { windowManager.updateViewLayout(hudHost?.view, p) }
            }
        } else {
            TelemetryCollector.release("hud_overlay")
            if (hudHost != null) {
                safeRemoveView(hudHost)
                hudHost = null
                hudParams = null
                hudLockedApplied = null
            }
        }
    }

    private fun buildHudFlags(locked: Boolean): Int {
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        if (locked) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        return flags
    }

    private fun safeAddView(host: OverlayHost, params: WindowManager.LayoutParams): Boolean =
        runCatching {
            windowManager.addView(host.view, params)
            true
        }.getOrElse { err ->
            Log.e(TAG, "Erro ao adicionar overlay: ${err.message}", err)
            host.owner.onDestroy()
            false
        }

    private fun safeRemoveView(host: OverlayHost?) {
        if (host == null) return
        runCatching {
            if (host.view.isAttachedToWindow) {
                windowManager.removeViewImmediate(host.view)
            }
        }.onFailure {
            runCatching { windowManager.removeView(host.view) }
        }
        host.owner.onDestroy()
    }

    private fun removeAllOverlays() {
        titleBarRepositionJob?.cancel()
        titleBarRepositionJob = null
        TelemetryCollector.release("taskbar_mini")
        safeRemoveView(titleBarHost)
        safeRemoveView(startMenuHost)
        safeRemoveView(controlCenterHost)
        safeRemoveView(altTabHost)
        safeRemoveView(taskbarHost)
        safeRemoveView(autoHideTriggerHost)
        safeRemoveView(gamePanelHost)
        safeRemoveView(gameHandleHost)
        safeRemoveView(hudHost)
        titleBarHost = null
        startMenuHost = null
        controlCenterHost = null
        altTabHost = null
        taskbarHost = null
        autoHideTriggerHost = null
        gamePanelHost = null
        gameHandleHost = null
        hudHost = null
        taskbarParams = null
        titleBarParams = null
        titleBarTaskId = -1
        lastTitleBarBounds = null
        gameHandleParams = null
        hudParams = null
    }

    private fun stopSelfCleanly() {
        removeAllOverlays()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureNotificationChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "OxyDesk — Modo Desktop e Gamer",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Mantém a barra de tarefas, o painel gamer e o HUD ativos em sobreposição."
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun startForegroundCompat() {
        val openDashboardPi = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopAllPi = PendingIntent.getService(
            this,
            2,
            Intent(this, DesktopOverlayService::class.java).apply { action = ACTION_STOP_ALL },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_oxydesk_tile)
            .setContentTitle("OxyDesk DeX ativo")
            .setContentText("Floating Liquid Glass Dock, atalhos e Modo Gamer prontos")
            .setOngoing(true)
            .setContentIntent(openDashboardPi)
            .addAction(0, "Desativar tudo", stopAllPi)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }
}
