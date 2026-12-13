package dev.dfd.oxydesk.core.windowing

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.util.Log
import dev.dfd.oxydesk.core.shizuku.ShizukuManager
import dev.dfd.oxydesk.core.shizuku.ShizukuStatus
import dev.dfd.oxydesk.core.state.OxyDeskState
import org.json.JSONArray

object FreeformWindowManager {

    private const val TAG = "OxyDeskWindowing"
    private const val WINDOWING_MODE_FREEFORM = 5

    suspend fun launchApp(
        context: Context,
        app: InstalledApp,
        preset: WindowPreset = OxyDeskState.preferredPreset.value,
    ): Boolean {
        val bounds = WindowBoundsCalculator.calculateBounds(context, preset)
        val hasShizuku = ShizukuManager.status.value == ShizukuStatus.CONNECTED
        val success = if (hasShizuku) {
            val ok = ShizukuManager.launchFreeform(app.componentName, bounds)
            if (ok) {
                OxyDeskState.setStatusMessage("${app.label} aberto em ${preset.labelPtBr}")
            } else {
                launchWithActivityOptions(context, app, bounds)
            }
            ok
        } else {
            launchWithActivityOptions(context, app, bounds)
        }
        refreshRunningWindows(context)
        return success
    }

    suspend fun launchPackageFreeform(
        context: Context,
        packageName: String,
        preset: WindowPreset = WindowPreset.FLUTUANTE_CENTRAL,
    ): Boolean {
        val app = OxyDeskState.installedApps.value.firstOrNull { it.packageName == packageName }
        if (app != null) {
            return launchApp(context, app, preset)
        }
        val bounds = WindowBoundsCalculator.calculateBounds(context, preset)
        if (ShizukuManager.status.value == ShizukuStatus.CONNECTED) {
            val ok = ShizukuManager.launchFreeform(packageName, bounds)
            refreshRunningWindows(context)
            return ok
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        return runCatching {
            context.startActivity(launchIntent, buildFreeformOptions(bounds).toBundle())
            true
        }.getOrDefault(false)
    }

    suspend fun snapTask(context: Context, taskId: Int, preset: WindowPreset): Boolean {
        val bounds = WindowBoundsCalculator.calculateBounds(context, preset)
        val ok = ShizukuManager.resizeTask(taskId, bounds)
        if (ok) {
            OxyDeskState.setStatusMessage("Janela ajustada: ${preset.labelPtBr}")
            refreshRunningWindows(context)
        } else {
            OxyDeskState.setStatusMessage("Conecte o Shizuku para redimensionar janelas")
        }
        return ok
    }

    suspend fun focusWindow(context: Context, window: RunningWindow) {
        if (ShizukuManager.status.value == ShizukuStatus.CONNECTED) {
            ShizukuManager.focusTask(window.taskId, window.componentName)
            refreshRunningWindows(context)
        } else {
            val intent = context.packageManager.getLaunchIntentForPackage(window.packageName) ?: return
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }

    suspend fun closeWindow(context: Context, window: RunningWindow) {
        if (ShizukuManager.status.value == ShizukuStatus.CONNECTED) {
            ShizukuManager.closePackage(window.packageName)
            OxyDeskState.setStatusMessage("${window.label} encerrado")
            refreshRunningWindows(context)
        } else {
            OxyDeskState.setStatusMessage("Conecte o Shizuku para encerrar aplicativos")
        }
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
                        packageName = pkg,
                        componentName = obj.optString("componentName", pkg),
                        label = label,
                        windowingMode = obj.optString("windowingMode", "fullscreen"),
                        visible = obj.optBoolean("visible", false),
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

    private fun launchWithActivityOptions(
        context: Context,
        app: InstalledApp,
        bounds: Rect,
    ): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        }
        return runCatching {
            val options = buildFreeformOptions(bounds)
            context.startActivity(intent, options.toBundle())
            OxyDeskState.setStatusMessage("${app.label} iniciado (modo básico sem Shizuku)")
            true
        }.getOrElse {
            Log.w(TAG, "Falha ao abrir ${app.componentName}: ${it.message}")
            OxyDeskState.setStatusMessage("Não foi possível abrir ${app.label}")
            false
        }
    }

    private fun buildFreeformOptions(bounds: Rect): ActivityOptions {
        val options = ActivityOptions.makeBasic()
        options.setLaunchBounds(bounds)
        runCatching {
            val method = ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
            method.invoke(options, WINDOWING_MODE_FREEFORM)
        }
        return options
    }
}
