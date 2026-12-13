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
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import dev.dfd.oxydesk.MainActivity
import dev.dfd.oxydesk.R
import dev.dfd.oxydesk.core.shizuku.ShizukuManager
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.core.telemetry.BatteryBadgeState
import dev.dfd.oxydesk.core.telemetry.TelemetryCollector
import dev.dfd.oxydesk.core.windowing.FreeformWindowManager
import dev.dfd.oxydesk.core.windowing.WindowPreset
import dev.dfd.oxydesk.gamemode.GameHubHandleUi
import dev.dfd.oxydesk.gamemode.GameHubPanelUi
import dev.dfd.oxydesk.gamemode.TelemetryHudUi
import dev.dfd.oxydesk.ui.theme.OxyVisualTheme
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
        const val ACTION_OPEN_GAME_PANEL = "dev.dfd.oxydesk.action.OPEN_GAME_PANEL"
        const val ACTION_STOP_ALL = "dev.dfd.oxydesk.action.STOP_ALL"
        const val EXTRA_ENABLED = "extra_enabled"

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
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager

    private var taskbarHost: OverlayHost? = null
    private var startMenuHost: OverlayHost? = null
    private var gameHandleHost: OverlayHost? = null
    private var gamePanelHost: OverlayHost? = null
    private var hudHost: OverlayHost? = null

    private var taskbarParams: WindowManager.LayoutParams? = null
    private var startMenuParams: WindowManager.LayoutParams? = null
    private var gameHandleParams: WindowManager.LayoutParams? = null
    private var gamePanelParams: WindowManager.LayoutParams? = null
    private var hudParams: WindowManager.LayoutParams? = null

    private var hudLockedApplied: Boolean? = null
    private var windowsRefreshJob: Job? = null
    private var hasProcessedCommand = false

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WindowManager::class.java)
        OxyDeskState.init(this)
        ShizukuManager.init(this)
        BatteryBadgeState.register(this)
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
                OxyDeskState.toggleStartMenu()
            }
            ACTION_OPEN_GAME_PANEL -> {
                OxyDeskState.setGameHubEnabled(true)
                OxyDeskState.setGamePanelOpen(true)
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
        TelemetryCollector.release("hud_overlay")
        TelemetryCollector.release("game_panel")
        BatteryBadgeState.unregister(this)
        removeAllOverlays()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun observeOverlayState() {
        serviceScope.launch {
            combine(
                OxyDeskState.isDesktopModeActive,
                OxyDeskState.isTaskbarForcedInGame,
                OxyDeskState.isStartMenuOpen,
                OxyDeskState.isGameHubEnabled,
                OxyDeskState.isGamePanelOpen,
            ) { desktop, forcedTaskbar, startOpen, gameHub, gamePanel ->
                OverlayVisibilitySnapshot(
                    showTaskbar = desktop || forcedTaskbar,
                    showStartMenu = (desktop || forcedTaskbar) && startOpen,
                    showGameHandle = gameHub,
                    showGamePanel = gameHub && gamePanel,
                )
            }.collect { snap ->
                if (!Settings.canDrawOverlays(this@DesktopOverlayService)) return@collect
                syncTaskbar(snap.showTaskbar)
                syncStartMenu(snap.showStartMenu)
                syncGameHandle(snap.showGameHandle)
                syncGamePanel(snap.showGamePanel)
                checkStopIfIdle()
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

        // Atualiza blur nativo GPU dos overlays quando o tema visual muda
        serviceScope.launch {
            OxyDeskState.visualTheme.drop(1).collect { theme ->
                refreshAllOverlayBlur(theme)
            }
        }

        // Refresh orientado a eventos quando o app em foco muda
        serviceScope.launch {
            OxyDeskState.foregroundPackage.drop(1).collect {
                if (taskbarHost != null) {
                    FreeformWindowManager.refreshRunningWindows(this@DesktopOverlayService)
                }
            }
        }
    }

    private data class OverlayVisibilitySnapshot(
        val showTaskbar: Boolean,
        val showStartMenu: Boolean,
        val showGameHandle: Boolean,
        val showGamePanel: Boolean,
    )

    private fun checkStopIfIdle() {
        if (!hasProcessedCommand) return
        val anyActive = OxyDeskState.isDesktopModeActive.value ||
            OxyDeskState.isTaskbarForcedInGame.value ||
            OxyDeskState.isGameHubEnabled.value ||
            OxyDeskState.isTelemetryHudVisible.value
        if (!anyActive) {
            stopSelfCleanly()
        }
    }

    private fun syncTaskbar(show: Boolean) {
        if (show && taskbarHost == null) {
            val dm = resources.displayMetrics
            val host = createOverlayComposeView(this) {
                TaskbarUi(
                    onToggleStartMenu = { OxyDeskState.toggleStartMenu() },
                    onLaunchPinned = { app ->
                        OxyDeskState.setStartMenuOpen(false)
                        serviceScope.launch {
                            FreeformWindowManager.launchApp(this@DesktopOverlayService, app)
                        }
                    },
                    onFocusWindow = { win ->
                        serviceScope.launch {
                            FreeformWindowManager.focusWindow(this@DesktopOverlayService, win)
                        }
                    },
                    onSnapWindow = { win, preset ->
                        serviceScope.launch {
                            FreeformWindowManager.snapTask(this@DesktopOverlayService, win.taskId, preset)
                        }
                    },
                    onCloseWindow = { win ->
                        serviceScope.launch {
                            FreeformWindowManager.closeWindow(this@DesktopOverlayService, win)
                        }
                    },
                    onToggleGamePanel = {
                        OxyDeskState.setGameHubEnabled(true)
                        OxyDeskState.toggleGamePanel()
                    },
                    onOpenSettings = {
                        startActivity(
                            Intent(this@DesktopOverlayService, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    },
                    onBack = { OxyAccessibilityService.performBackAction() },
                    onHome = {
                        startActivity(
                            Intent(this@DesktopOverlayService, DesktopLauncherActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    },
                    onRecents = { OxyAccessibilityService.performRecentsAction() },
                    onExitDesktop = {
                        OxyDeskState.setDesktopModeActive(false)
                        OxyDeskState.setTaskbarForcedInGame(false)
                    },
                )
            }
            // Estreito ao componente (WRAP_CONTENT) + NOT_FOCUSABLE + NOT_TOUCH_MODAL para zero interferência no mouse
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
                y = (10 * dm.density).roundToInt()
                applyNativeBlur(this, 34, OxyDeskState.visualTheme.value)
            }
            if (safeAddView(host, params)) {
                taskbarHost = host
                taskbarParams = params
                startWindowsRefreshLoop()
            }
        } else if (!show && taskbarHost != null) {
            windowsRefreshJob?.cancel()
            windowsRefreshJob = null
            safeRemoveView(taskbarHost)
            taskbarHost = null
            taskbarParams = null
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

    private fun syncStartMenu(show: Boolean) {
        if (show && startMenuHost == null) {
            val dm = resources.displayMetrics
            val menuW = (dm.widthPixels * 0.46f).roundToInt().coerceIn((420 * dm.density).roundToInt(), (700 * dm.density).roundToInt())
            val menuH = (dm.heightPixels * 0.66f).roundToInt().coerceIn((380 * dm.density).roundToInt(), (560 * dm.density).roundToInt())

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
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                x = -(menuW / 4)
                y = (74 * dm.density).roundToInt()
                applyNativeBlur(this, 36, OxyDeskState.visualTheme.value)
            }
            if (safeAddView(host, params)) {
                startMenuHost = host
                startMenuParams = params
            }
        } else if (!show && startMenuHost != null) {
            safeRemoveView(startMenuHost)
            startMenuHost = null
            startMenuParams = null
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
                applyNativeBlur(this, 24, OxyDeskState.visualTheme.value)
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
                        serviceScope.launch {
                            ShizukuManager.setRefreshRate(hz)
                        }
                    },
                    onSetGameMode = { pkg, mode ->
                        serviceScope.launch {
                            ShizukuManager.setGameMode(pkg, mode)
                        }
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
                applyNativeBlur(this, 36, OxyDeskState.visualTheme.value)
            }
            if (safeAddView(host, params)) {
                gamePanelHost = host
                gamePanelParams = params
            }
        } else if (!show && gamePanelHost != null) {
            TelemetryCollector.release("game_panel")
            safeRemoveView(gamePanelHost)
            gamePanelHost = null
            gamePanelParams = null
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
                    applyNativeBlur(this, 22, OxyDeskState.visualTheme.value)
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

    private fun applyNativeBlur(
        params: WindowManager.LayoutParams,
        @Suppress("UNUSED_PARAMETER") radiusPx: Int,
        @Suppress("UNUSED_PARAMETER") theme: OxyVisualTheme,
    ) {
        // FLAG_BLUR_BEHIND borra a tela inteira atrás da janela no OxygenOS Android 17.
        // Mantemos apenas o vidro Liquid Glass nítido (gradiente translúcido + borda especular).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
            params.blurBehindRadius = 0
        }
    }

    private fun refreshAllOverlayBlur(theme: OxyVisualTheme) {
        val pairs = listOf(
            taskbarHost to (taskbarParams to 34),
            startMenuHost to (startMenuParams to 36),
            gameHandleHost to (gameHandleParams to 24),
            gamePanelHost to (gamePanelParams to 36),
            hudHost to (hudParams to 22),
        )
        for ((host, pPair) in pairs) {
            val view = host?.view ?: continue
            val params = pPair.first ?: continue
            val radius = pPair.second
            applyNativeBlur(params, radius, theme)
            runCatching { windowManager.updateViewLayout(view, params) }
        }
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
        safeRemoveView(startMenuHost)
        safeRemoveView(taskbarHost)
        safeRemoveView(gamePanelHost)
        safeRemoveView(gameHandleHost)
        safeRemoveView(hudHost)
        startMenuHost = null
        taskbarHost = null
        gamePanelHost = null
        gameHandleHost = null
        hudHost = null
        taskbarParams = null
        startMenuParams = null
        gameHandleParams = null
        gamePanelParams = null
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
            .setContentTitle("OxyDesk ativo")
            .setContentText("Barra de tarefas Liquid Glass e painel gamer prontos")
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
