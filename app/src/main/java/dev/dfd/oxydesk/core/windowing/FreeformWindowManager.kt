// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.core.windowing

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.util.DisplayMetrics
import android.util.Log
import dev.dfd.oxydesk.core.shizuku.ShizukuManager
import dev.dfd.oxydesk.core.shizuku.ShizukuStatus
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.desktop.DesktopLauncherActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

object FreeformWindowManager {

    private const val TAG = "OxyDeskWindowing"
    private const val WINDOWING_MODE_FREEFORM = 5

    fun getDesktopWorkArea(
        displayMetrics: DisplayMetrics,
        displayWidthPx: Int,
        displayHeightPx: Int,
        taskbarHeightPx: Int,
        isFixedBar: Boolean,
        isAutoHide: Boolean,
        statusBarHeightPx: Int,
    ): Rect = WindowBoundsCalculator.getDesktopWorkArea(
        displayMetrics = displayMetrics,
        displayWidthPx = displayWidthPx,
        displayHeightPx = displayHeightPx,
        taskbarHeightPx = taskbarHeightPx,
        isFixedBar = isFixedBar,
        isAutoHide = isAutoHide,
        statusBarHeightPx = statusBarHeightPx,
    )

    suspend fun launchApp(
        context: Context,
        app: InstalledApp,
        preset: WindowPreset = OxyDeskState.preferredPreset.value,
        displayId: Int = OxyDeskState.targetDisplayId.value,
        allowFullscreenOverride: Boolean = true,
    ): Boolean = withContext(Dispatchers.IO) {
        val openFullscreen = preset == WindowPreset.TELA_CHEIA ||
            (allowFullscreenOverride && OxyDeskState.taskbarConfig.value.launchAppsInFullscreen)
        val hasShizuku = ShizukuManager.status.value == ShizukuStatus.CONNECTED
        val success = if (openFullscreen) {
            val ok = if (hasShizuku) {
                ShizukuManager.launchFullscreen(app.componentName, displayId)
            } else {
                launchFullscreenWithActivityOptions(context, app, displayId)
            }
            if (ok) {
                OxyDeskState.setStatusMessage("${app.label} aberto em Tela Cheia")
                true
            } else {
                launchFullscreenWithActivityOptions(context, app, displayId)
            }
        } else {
            val bounds = WindowBoundsCalculator.calculateBounds(context, preset, displayId)
            if (hasShizuku) {
                val ok = ShizukuManager.launchFreeform(app.componentName, displayId, bounds)
                if (ok) {
                    OxyDeskState.setStatusMessage("${app.label} aberto em ${preset.labelPtBr}")
                    true
                } else {
                    launchWithActivityOptions(context, app, bounds, displayId)
                }
            } else {
                launchWithActivityOptions(context, app, bounds, displayId)
            }
        }
        refreshRunningWindows(context)
        success
    }

    suspend fun launchPackageFreeform(
        context: Context,
        packageName: String,
        preset: WindowPreset = WindowPreset.FLUTUANTE_CENTRAL,
        displayId: Int = OxyDeskState.targetDisplayId.value,
    ): Boolean = withContext(Dispatchers.IO) {
        val app = OxyDeskState.installedApps.value.firstOrNull { it.packageName == packageName }
        if (app != null) {
            return@withContext launchApp(context, app, preset, displayId)
        }
        val bounds = WindowBoundsCalculator.calculateBounds(context, preset, displayId)
        if (ShizukuManager.status.value == ShizukuStatus.CONNECTED) {
            val ok = ShizukuManager.launchFreeform(packageName, displayId, bounds)
            refreshRunningWindows(context)
            return@withContext ok
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return@withContext false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        runCatching {
            context.startActivity(launchIntent, buildFreeformOptions(bounds, displayId).toBundle())
            true
        }.getOrDefault(false)
    }

    suspend fun snapTask(context: Context, taskId: Int, preset: WindowPreset): Boolean = withContext(Dispatchers.IO) {
        val win = OxyDeskState.openWindows.value.firstOrNull { it.taskId == taskId }
        val displayId = win?.displayId ?: OxyDeskState.targetDisplayId.value
        val bounds = WindowBoundsCalculator.calculateBounds(context, preset, displayId)
        val ok = ShizukuManager.resizeTask(taskId, bounds)
        if (ok) {
            OxyDeskState.setStatusMessage("Janela ajustada: ${preset.labelPtBr}")
            refreshRunningWindows(context)
        } else {
            OxyDeskState.setStatusMessage("Conecte o Shizuku para redimensionar janelas")
        }
        ok
    }

    suspend fun snapFocusedWindow(context: Context, preset: WindowPreset): Boolean = withContext(Dispatchers.IO) {
        refreshRunningWindows(context)
        val target = findFocusedWindow() ?: return@withContext false
        snapTask(context, target.taskId, preset)
    }

    suspend fun closeFocusedWindow(context: Context): Boolean = withContext(Dispatchers.IO) {
        refreshRunningWindows(context)
        val target = findFocusedWindow() ?: return@withContext false
        closeWindow(context, target)
        true
    }

    suspend fun applyLayout(context: Context, layout: WindowLayoutPreset): Boolean = withContext(Dispatchers.IO) {
        refreshRunningWindows(context)
        val displayId = OxyDeskState.targetDisplayId.value
        val windows = OxyDeskState.openWindows.value
        if (windows.isEmpty()) {
            OxyDeskState.setStatusMessage("Nenhuma janela aberta para organizar")
            return@withContext false
        }
        val targets = WindowBoundsCalculator.calculateLayoutBounds(context, layout, windows.size, displayId)
        val maxItems = minOf(windows.size, targets.size)
        for (i in 0 until maxItems) {
            val w = windows[i]
            ShizukuManager.resizeTask(w.taskId, targets[i])
            ShizukuManager.focusTask(w.taskId, w.componentName)
        }
        OxyDeskState.setStatusMessage("Layout aplicado: ${layout.labelPtBr}")
        refreshRunningWindows(context)
        true
    }

    suspend fun arrangeWindowsSideBySide(context: Context): Boolean =
        applyLayout(context, WindowLayoutPreset.SPLIT_50_50)

    suspend fun focusWindow(context: Context, window: RunningWindow) = withContext(Dispatchers.IO) {
        if (ShizukuManager.status.value == ShizukuStatus.CONNECTED) {
            ShizukuManager.focusTask(window.taskId, window.componentName)
            refreshRunningWindows(context)
        } else {
            val intent = context.packageManager.getLaunchIntentForPackage(window.packageName) ?: return@withContext
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }

    suspend fun minimizeWindow(context: Context, window: RunningWindow) = withContext(Dispatchers.IO) {
        val ok = if (ShizukuManager.status.value == ShizukuStatus.CONNECTED) {
            ShizukuManager.minimizeTask(window.taskId)
        } else {
            false
        }
        if (!ok) {
            showDesktop(context)
        } else {
            OxyDeskState.setStatusMessage("${window.label} minimizado")
            refreshRunningWindows(context)
        }
    }

    suspend fun closeWindow(context: Context, window: RunningWindow) = withContext(Dispatchers.IO) {
        if (ShizukuManager.status.value == ShizukuStatus.CONNECTED) {
            val ok = ShizukuManager.removeTask(window.taskId)
            OxyDeskState.setStatusMessage(
                if (ok) "${window.label} fechado" else "Não foi possível fechar ${window.label}",
            )
            refreshRunningWindows(context)
        } else {
            OxyDeskState.setStatusMessage("Conecte o Shizuku para fechar janelas")
        }
    }

    fun showDesktop(context: Context) {
        val intent = Intent(context, DesktopLauncherActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        }
        runCatching { context.startActivity(intent) }
        OxyDeskState.setStatusMessage("Exibindo Área de Trabalho")
    }

    suspend fun refreshRunningWindows(context: Context) {
        if (ShizukuManager.status.value != ShizukuStatus.CONNECTED) {
            OxyDeskState.updateOpenWindows(emptyList())
            return
        }
        val raw = ShizukuManager.getRunningTasksJson()
        val appsByPkg = OxyDeskState.installedApps.value.associateBy { it.packageName }
        val pm = context.packageManager
        val list = mutableListOf<RunningWindow>()

        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val pkg = obj.optString("packageName")
                if (pkg.isBlank()) continue
                val appMeta = appsByPkg[pkg]
                val label = appMeta?.label ?: runCatching {
                    val ai = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(ai).toString()
                }.getOrDefault(pkg)

                list.add(
                    RunningWindow(
                        taskId = obj.optInt("taskId"),
                        displayId = obj.optInt("displayId", 0),
                        packageName = pkg,
                        componentName = obj.optString("componentName", pkg),
                        label = label,
                        windowingMode = obj.optString("windowingMode", "fullscreen"),
                        visible = obj.optBoolean("visible", false),
                        isFocused = obj.optBoolean("focused", false),
                        bounds = Rect(
                            obj.optInt("left"),
                            obj.optInt("top"),
                            obj.optInt("right"),
                            obj.optInt("bottom"),
                        ),
                        iconBitmap = appMeta?.iconBitmap,
                    ),
                )
            }
        }.onFailure {
            Log.w(TAG, "Erro ao ler tasks abertas: ${it.message}")
        }

        OxyDeskState.updateOpenWindows(list)
        val fgPkg = OxyDeskState.foregroundPackage.value
        val fullscreenActive = if (fgPkg.isBlank() || fgPkg == context.packageName) {
            false
        } else {
            val match = list.firstOrNull { it.packageName == fgPkg && it.visible }
            match != null && match.windowingMode == "fullscreen"
        }
        OxyDeskState.setFullscreenAppActive(fullscreenActive)
    }

    private fun findFocusedWindow(): RunningWindow? {
        val windows = OxyDeskState.openWindows.value
        val fg = OxyDeskState.foregroundPackage.value
        return windows.firstOrNull { it.isFocused }
            ?: windows.firstOrNull { it.packageName == fg }
            ?: windows.firstOrNull { it.visible }
            ?: windows.firstOrNull()
    }

    fun openOpenCanvas(context: Context): Boolean =
        startExternalIntent(
            context,
            Intent("oplus.intent.action.pocket.studio.canvas"),
            "Open Canvas não pôde ser aberto diretamente neste app",
        )

    fun openSmartSidebarSettings(context: Context): Boolean =
        startExternalIntent(
            context,
            Intent("oplus.intent.action.EDGEPANEL"),
            "Configurações da Barra Lateral Inteligente indisponíveis",
        )

    fun openWirelessCast(context: Context): Boolean =
        startExternalIntent(
            context,
            Intent("oplus.intent.action.cast.device.display"),
            "Transmissão de tela não encontrada",
        )

    private fun startExternalIntent(context: Context, intent: Intent, fallbackMsg: String): Boolean {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            OxyDeskState.setStatusMessage(fallbackMsg)
            false
        } catch (_: SecurityException) {
            OxyDeskState.setStatusMessage(fallbackMsg)
            false
        }
    }

    private fun launchFullscreenWithActivityOptions(
        context: Context,
        app: InstalledApp,
        displayId: Int,
    ): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            val options = ActivityOptions.makeBasic()
            if (displayId > 0) {
                options.setLaunchDisplayId(displayId)
            }
            context.startActivity(intent, options.toBundle())
            OxyDeskState.setStatusMessage("${app.label} aberto em Tela Cheia")
            true
        }.getOrElse {
            Log.w(TAG, "Falha ao abrir ${app.componentName} em tela cheia: ${it.message}")
            false
        }
    }

    private fun launchWithActivityOptions(
        context: Context,
        app: InstalledApp,
        bounds: Rect,
        displayId: Int,
    ): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        }
        return runCatching {
            val options = buildFreeformOptions(bounds, displayId)
            context.startActivity(intent, options.toBundle())
            OxyDeskState.setStatusMessage("${app.label} iniciado (modo básico sem Shizuku)")
            true
        }.getOrElse {
            Log.w(TAG, "Falha ao abrir ${app.componentName}: ${it.message}")
            OxyDeskState.setStatusMessage("Não foi possível abrir ${app.label}")
            false
        }
    }

    private fun buildFreeformOptions(bounds: Rect, displayId: Int): ActivityOptions {
        val options = ActivityOptions.makeBasic()
        options.setLaunchBounds(bounds)
        if (displayId > 0) {
            options.setLaunchDisplayId(displayId)
        }
        runCatching {
            val method = ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
            method.invoke(options, WINDOWING_MODE_FREEFORM)
        }
        return options
    }
}
