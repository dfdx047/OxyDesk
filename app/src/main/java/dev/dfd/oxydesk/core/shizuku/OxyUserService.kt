// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.core.shizuku

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.ComponentName
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import androidx.annotation.Keep
import dev.dfd.oxydesk.IOxyUserService
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.lang.reflect.Method
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.system.exitProcess

/**
 * Serviço privilegiado executado via Shizuku em UID 2000 (shell).
 * Usa Binder direto (IActivityTaskManager / IActivityManager) para controle de janelas
 * e PersistentShell único (sem fork/exec por ação) apenas para comandos CLI.
 */
@Keep
class OxyUserService() : IOxyUserService.Stub() {

    private var prevCpuTotal: Long = 0L
    private var prevCpuIdle: Long = 0L
    private var timestatsEnabled: Boolean = false
    private var lastFpsTimestampMs: Long = 0L

    private var cachedGpuModel: String? = null
    private var cachedPolicyDirs: List<File>? = null
    private var cpuThermalFiles: List<File>? = null
    private var gpuThermalFiles: List<File>? = null

    private var binderResolved = false
    private var activityTaskManager: Any? = null
    private var activityManager: Any? = null
    private var atmGetTasksMethod: Method? = null
    private var atmResizeTaskMethod: Method? = null
    private var atmSetFocusedTaskMethod: Method? = null
    private var atmRemoveTaskMethod: Method? = null
    private var atmMoveTaskToBackMethod: Method? = null
    private var amMoveTaskToFrontMethod: Method? = null
    private var amMoveTaskToBackMethod: Method? = null
    private var winConfigGetModeMethod: Method? = null
    private var winConfigGetBoundsMethod: Method? = null

    override fun destroy() {
        if (timestatsEnabled) {
            PersistentShell.exec("dumpsys SurfaceFlinger --timestats -disable")
        }
        PersistentShell.close()
        exitProcess(0)
    }

    override fun execCommand(command: String?): String {
        if (command.isNullOrBlank()) return ""
        return PersistentShell.exec(command)
    }

    override fun launchFreeform(
        componentName: String?,
        displayId: Int,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
    ): Boolean {
        if (componentName.isNullOrBlank()) return false
        val target = componentName.trim()
        val pkg = target.substringBefore('/')
        val safeDisplay = displayId.coerceAtLeast(0)
        val cmd = if (target.contains('/')) {
            "am start --display $safeDisplay --windowingMode 5 -n ${shellQuote(target)}"
        } else {
            "am start --display $safeDisplay --windowingMode 5 -a android.intent.action.MAIN -c android.intent.category.LAUNCHER ${shellQuote(pkg)}"
        }
        val output = PersistentShell.exec(cmd)
        if (output.contains("Error:") && !output.contains("Warning: Activity not started")) {
            return false
        }

        if (right > left && bottom > top) {
            val rect = Rect(left, top, right, bottom)
            for (attempt in 0 until 4) {
                Thread.sleep(if (attempt == 0) 90L else 120L)
                val task = queryRunningTasksFast().firstOrNull { it.packageName == pkg }
                if (task != null && resizeTaskInternal(task.taskId, rect)) {
                    return true
                }
            }
        }
        return true
    }

    override fun resizeTask(taskId: Int, left: Int, top: Int, right: Int, bottom: Int): Boolean {
        if (taskId <= 0 || right <= left || bottom <= top) return false
        return resizeTaskInternal(taskId, Rect(left, top, right, bottom))
    }

    override fun focusTask(taskId: Int, componentName: String?): Boolean {
        ensureBinderApis()
        if (taskId > 0) {
            val focused = runCatching {
                val atm = activityTaskManager
                val m = atmSetFocusedTaskMethod
                if (atm != null && m != null) {
                    m.invoke(atm, taskId)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
            if (focused) return true

            val moved = runCatching {
                val am = activityManager
                val m = amMoveTaskToFrontMethod
                if (am != null && m != null) {
                    when (m.parameterTypes.size) {
                        2 -> m.invoke(am, taskId, 0)
                        3 -> m.invoke(am, taskId, 0, null as Bundle?)
                    }
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
            if (moved) return true
        }

        if (!componentName.isNullOrBlank()) {
            val target = componentName.trim()
            val cmd = if (target.contains('/')) {
                "am start --display 0 --windowingMode 5 -n ${shellQuote(target)}"
            } else {
                "am start --display 0 --windowingMode 5 -a android.intent.action.MAIN -c android.intent.category.LAUNCHER ${shellQuote(target)}"
            }
            val out = PersistentShell.exec(cmd)
            return !out.contains("Error:")
        }
        return false
    }

    override fun minimizeTask(taskId: Int): Boolean {
        if (taskId <= 0) return false
        ensureBinderApis()
        val atmOk = runCatching {
            val atm = activityTaskManager ?: return@runCatching false
            val m = atmMoveTaskToBackMethod ?: return@runCatching false
            when (m.parameterTypes.size) {
                1 -> (m.invoke(atm, taskId) as? Boolean) ?: true
                2 -> (m.invoke(atm, taskId, true) as? Boolean) ?: true
                else -> false
            }
        }.getOrDefault(false)
        if (atmOk) return true

        return runCatching {
            val am = activityManager ?: return@runCatching false
            val m = amMoveTaskToBackMethod ?: return@runCatching false
            when (m.parameterTypes.size) {
                1 -> (m.invoke(am, taskId) as? Boolean) ?: true
                2 -> (m.invoke(am, taskId, true) as? Boolean) ?: true
                else -> false
            }
        }.getOrDefault(false)
    }

    override fun removeTask(taskId: Int): Boolean {
        if (taskId <= 0) return false
        ensureBinderApis()
        val removed = runCatching {
            val atm = activityTaskManager
            val m = atmRemoveTaskMethod
            if (atm != null && m != null) {
                (m.invoke(atm, taskId) as? Boolean) ?: true
            } else {
                false
            }
        }.getOrDefault(false)
        if (removed) return true

        val out = PersistentShell.exec("am task remove $taskId")
        return !out.contains("Error", ignoreCase = true)
    }

    override fun getRunningTasksJson(): String {
        val tasks = queryRunningTasksFast()
        val arr = JSONArray()
        var topVisibleMarked = false
        for (t in tasks) {
            val isFocused = !topVisibleMarked && t.visible
            if (isFocused) topVisibleMarked = true
            val obj = JSONObject()
            obj.put("taskId", t.taskId)
            obj.put("displayId", t.displayId)
            obj.put("packageName", t.packageName)
            obj.put("componentName", t.componentName)
            obj.put("windowingMode", t.windowingMode)
            obj.put("visible", t.visible)
            obj.put("focused", isFocused)
            obj.put("left", t.left)
            obj.put("top", t.top)
            obj.put("right", t.right)
            obj.put("bottom", t.bottom)
            arr.put(obj)
        }
        return arr.toString()
    }

    override fun setTimestatsEnabled(enabled: Boolean) {
        if (enabled == timestatsEnabled) return
        timestatsEnabled = enabled
        if (enabled) {
            PersistentShell.exec("dumpsys SurfaceFlinger --timestats -enable && dumpsys SurfaceFlinger --timestats -clear")
            lastFpsTimestampMs = SystemClock.elapsedRealtime()
        } else {
            PersistentShell.exec("dumpsys SurfaceFlinger --timestats -disable")
            lastFpsTimestampMs = 0L
        }
    }

    override fun readFastHardwareTelemetryJson(): String {
        val root = JSONObject()

        root.put("cpuPercent", readCpuUsagePercent())
        val clusterJson = JSONArray()
        var maxCurCpuMhz = 0
        val policyDirs = cachedPolicyDirs ?: File("/sys/devices/system/cpu/cpufreq")
            .listFiles { file -> file.isDirectory && file.name.startsWith("policy") }
            ?.sortedBy { it.name.removePrefix("policy").toIntOrNull() ?: 99 }
            .orEmpty()
            .also { cachedPolicyDirs = it }

        for (dir in policyDirs) {
            val curMhz = (readLongFile(File(dir, "scaling_cur_freq")) ?: 0L) / 1000L
            val maxMhz = (readLongFile(File(dir, "cpuinfo_max_freq")) ?: 0L) / 1000L
            val cpus = readTextFile(File(dir, "related_cpus")).orEmpty().trim()
            if (curMhz > maxCurCpuMhz) maxCurCpuMhz = curMhz.toInt()
            val cObj = JSONObject()
            cObj.put("policy", dir.name)
            cObj.put("cpus", cpus)
            cObj.put("curMhz", curMhz)
            cObj.put("maxMhz", maxMhz)
            clusterJson.put(cObj)
        }
        root.put("cpuPeakMhz", maxCurCpuMhz)
        root.put("cpuClusters", clusterJson)

        if (cachedGpuModel == null) {
            cachedGpuModel = readTextFile(File("/sys/class/kgsl/kgsl-3d0/gpu_model"))?.trim().orEmpty()
        }
        root.put("gpuModel", cachedGpuModel ?: "")
        root.put("gpuPercent", readGpuBusyPercent())
        root.put("gpuClockMhz", -1)

        val (ramTotalMb, ramUsedMb) = readMemInfoMb()
        root.put("ramTotalMb", ramTotalMb)
        root.put("ramUsedMb", ramUsedMb)

        ensureThermalZonesCached()
        root.put("cpuTempC", readMaxThermalCelsius(cpuThermalFiles.orEmpty()) ?: -1.0)
        root.put("gpuTempC", readMaxThermalCelsius(gpuThermalFiles.orEmpty()) ?: -1.0)

        return root.toString()
    }

    override fun readFpsTimestatsJson(foregroundPackage: String?): String {
        if (!timestatsEnabled) return "{}"
        val nowMs = SystemClock.elapsedRealtime()
        val elapsedMs = if (lastFpsTimestampMs > 0L) nowMs - lastFpsTimestampMs else 0L
        val dump = PersistentShell.exec("dumpsys SurfaceFlinger --timestats -dump && dumpsys SurfaceFlinger --timestats -clear")
        lastFpsTimestampMs = nowMs

        if (dump.isBlank()) return "{}"

        var globalFrames = -1L
        var displayHz = -1
        var globalRenderHz = -1
        var currentLayer: String? = null
        var layerFrames = -1L
        var layerRenderHz = -1
        var bestLayerFrames = -1L
        var bestLayerRenderHz = -1

        fun flushLayer() {
            val ln = currentLayer ?: return
            if (!foregroundPackage.isNullOrBlank() && ln.contains(foregroundPackage) && layerFrames > 0L) {
                if (layerFrames > bestLayerFrames) {
                    bestLayerFrames = layerFrames
                    bestLayerRenderHz = layerRenderHz
                }
            }
        }

        for (rawLine in dump.lineSequence()) {
            val line = rawLine.trim()
            when {
                line.startsWith("layerName = ") -> {
                    flushLayer()
                    currentLayer = line.removePrefix("layerName = ").trim()
                    layerFrames = -1L
                    layerRenderHz = -1
                }
                line.startsWith("totalFrames = ") -> {
                    val frames = line.removePrefix("totalFrames = ").trim().toLongOrNull() ?: -1L
                    if (currentLayer == null && globalFrames < 0L) {
                        globalFrames = frames
                    } else if (currentLayer != null) {
                        layerFrames = frames
                    }
                }
                line.startsWith("displayRefreshRate = ") -> {
                    val hz = line.removePrefix("displayRefreshRate = ").substringBefore(" ").trim().toIntOrNull() ?: -1
                    if (displayHz < 0 && hz > 0) displayHz = hz
                }
                line.startsWith("renderRate = ") -> {
                    val hz = line.removePrefix("renderRate = ").substringBefore(" ").trim().toIntOrNull() ?: -1
                    if (currentLayer == null && globalRenderHz < 0) {
                        globalRenderHz = hz
                    } else if (currentLayer != null) {
                        layerRenderHz = hz
                    }
                }
            }
        }
        flushLayer()

        val framesToUse = when {
            bestLayerFrames > 0L -> bestLayerFrames
            globalFrames >= 0L -> globalFrames
            else -> -1L
        }
        val fps = if (framesToUse >= 0L && elapsedMs in 200L..12_000L) {
            val rawFps = (framesToUse.toDouble() * 1000.0) / elapsedMs.toDouble()
            val cap = if (displayHz > 0) displayHz.toDouble() else 144.0
            rawFps.coerceIn(0.0, cap)
        } else {
            -1.0
        }
        val chosenRenderHz = if (bestLayerRenderHz > 0) bestLayerRenderHz else globalRenderHz

        return JSONObject().apply {
            put("fps", fps)
            put("displayRefreshHz", displayHz)
            put("renderRateHz", chosenRenderHz)
        }.toString()
    }

    override fun setRefreshRate(displayId: Int, width: Int, height: Int, hz: Int): Boolean {
        val safeDisplay = displayId.coerceAtLeast(0)
        val w = if (width > 0) width else 2120
        val h = if (height > 0) height else 3000
        if (hz <= 0) {
            val out = PersistentShell.exec(
                "cmd display clear-user-preferred-display-mode $safeDisplay && cmd display reset-user-preferred-display-mode $safeDisplay",
            )
            if (safeDisplay == 0) {
                PersistentShell.exec("settings delete system min_refresh_rate; settings put system peak_refresh_rate 120.00001")
            }
            return !out.contains("Error", ignoreCase = true)
        }

        var out = PersistentShell.exec("cmd display set-user-preferred-display-mode $w $h $hz $safeDisplay true")
        val verify = PersistentShell.exec("cmd display get-user-preferred-display-mode $safeDisplay")
        if (verify.contains("null", ignoreCase = true)) {
            val preciseHz = when (hz) {
                144 -> "144.00002"
                120 -> "120.00001"
                60 -> "60.000004"
                else -> hz.toString()
            }
            out = PersistentShell.exec("cmd display set-user-preferred-display-mode $w $h $preciseHz $safeDisplay true")
        }
        if (safeDisplay == 0) {
            PersistentShell.exec("settings put system peak_refresh_rate ${hz}.0")
        }
        return !out.contains("Error", ignoreCase = true)
    }

    override fun getBrightnessPercent(displayId: Int): Int {
        val safeDisplay = displayId.coerceAtLeast(0)
        val out = PersistentShell.exec("cmd display get-brightness --id $safeDisplay --unit percentage").trim()
        val parsed = out.toFloatOrNull()
        if (parsed != null) return parsed.roundToInt().coerceIn(1, 100)

        val sysRaw = PersistentShell.exec("settings get system screen_brightness").trim().toFloatOrNull()
        return if (sysRaw != null) {
            ((sysRaw / 2047f) * 100f).roundToInt().coerceIn(1, 100)
        } else {
            50
        }
    }

    override fun setBrightnessPercent(displayId: Int, percent: Int): Boolean {
        val safeDisplay = displayId.coerceAtLeast(0)
        val p = percent.coerceIn(5, 100)
        val out = PersistentShell.exec("cmd display set-brightness $p --id $safeDisplay --unit percentage")
        if (!out.contains("Error", ignoreCase = true) && !out.contains("Exception", ignoreCase = true)) {
            return true
        }
        val norm = (p / 100f).coerceIn(0.05f, 1f)
        val fb = PersistentShell.exec("cmd display set-brightness $norm --id $safeDisplay")
        return !fb.contains("Error", ignoreCase = true)
    }

    override fun setGameMode(packageName: String?, mode: String?): Boolean {
        if (packageName.isNullOrBlank() || mode.isNullOrBlank()) return false
        val safeMode = when (mode.lowercase()) {
            "performance", "battery", "standard" -> mode.lowercase()
            else -> "standard"
        }
        val out = PersistentShell.exec("cmd game mode $safeMode ${shellQuote(packageName.trim())}")
        return !out.contains("Error", ignoreCase = true)
    }

    @SuppressLint("PrivateApi")
    private fun ensureBinderApis() {
        if (binderResolved) return
        binderResolved = true
        runCatching {
            val smClass = Class.forName("android.os.ServiceManager")
            val getService = smClass.getMethod("getService", String::class.java)

            val atmBinder = getService.invoke(null, "activity_task") as? IBinder
            if (atmBinder != null) {
                val atmStub = Class.forName("android.app.IActivityTaskManager\$Stub")
                val asInterface = atmStub.getMethod("asInterface", IBinder::class.java)
                val atm = asInterface.invoke(null, atmBinder)
                activityTaskManager = atm
                if (atm != null) {
                    val methods = atm.javaClass.methods
                    atmGetTasksMethod = methods
                        .filter { it.name == "getTasks" && it.parameterTypes.size in 1..4 }
                        .minByOrNull { it.parameterTypes.size }
                    atmResizeTaskMethod = methods.firstOrNull {
                        it.name == "resizeTask" && it.parameterTypes.size in 2..3
                    }
                    atmSetFocusedTaskMethod = methods.firstOrNull {
                        it.name == "setFocusedTask" && it.parameterTypes.size == 1
                    }
                    atmRemoveTaskMethod = methods.firstOrNull {
                        it.name == "removeTask" && it.parameterTypes.size == 1
                    }
                    atmMoveTaskToBackMethod = methods.firstOrNull {
                        it.name == "moveTaskToBack" && it.parameterTypes.size in 1..2
                    }
                }
            }

            val amBinder = getService.invoke(null, "activity") as? IBinder
            if (amBinder != null) {
                val amStub = Class.forName("android.app.IActivityManager\$Stub")
                val asInterface = amStub.getMethod("asInterface", IBinder::class.java)
                val am = asInterface.invoke(null, amBinder)
                activityManager = am
                if (am != null) {
                    val amMethods = am.javaClass.methods
                    amMoveTaskToFrontMethod = amMethods.firstOrNull {
                        it.name == "moveTaskToFront" && it.parameterTypes.size in 2..3
                    }
                    amMoveTaskToBackMethod = amMethods.firstOrNull {
                        it.name == "moveTaskToBack" && it.parameterTypes.size in 1..2
                    }
                }
            }

            val wcClass = Class.forName("android.app.WindowConfiguration")
            winConfigGetModeMethod = wcClass.getMethod("getWindowingMode")
            winConfigGetBoundsMethod = wcClass.getMethod("getBounds")
        }
    }

    private fun resizeTaskInternal(taskId: Int, rect: Rect): Boolean {
        ensureBinderApis()
        val binderOk = runCatching {
            val atm = activityTaskManager ?: return@runCatching false
            val m = atmResizeTaskMethod ?: return@runCatching false
            when (m.parameterTypes.size) {
                2 -> m.invoke(atm, taskId, rect)
                3 -> m.invoke(atm, taskId, rect, 0)
                else -> return@runCatching false
            }
            true
        }.getOrDefault(false)
        if (binderOk) return true

        val out = PersistentShell.exec("am task resizeable $taskId 2 && am task resize $taskId ${rect.left} ${rect.top} ${rect.right} ${rect.bottom}")
        return !out.contains("Error", ignoreCase = true)
    }

    private data class ParsedTask(
        val taskId: Int,
        val displayId: Int,
        val packageName: String,
        val componentName: String,
        val windowingMode: String,
        val visible: Boolean,
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
    )

    private fun queryRunningTasksFast(): List<ParsedTask> {
        ensureBinderApis()
        val atm = activityTaskManager
        val method = atmGetTasksMethod
        if (atm != null && method != null) {
            val list = runCatching {
                val rawList = when (method.parameterTypes.size) {
                    1 -> method.invoke(atm, 20)
                    2 -> method.invoke(atm, 20, false)
                    3 -> method.invoke(atm, 20, false, false)
                    4 -> method.invoke(atm, 20, false, false, 0)
                    else -> null
                } as? List<*>
                rawList.orEmpty().mapNotNull { item ->
                    extractRunningTaskInfo(item as? ActivityManager.RunningTaskInfo)
                }
            }.getOrNull()
            if (list != null) return list
        }
        return parseRecentsFallback()
    }

    private fun extractRunningTaskInfo(info: ActivityManager.RunningTaskInfo?): ParsedTask? {
        if (info == null) return null
        val comp: ComponentName = info.topActivity ?: info.baseActivity ?: return null
        val pkg = comp.packageName
        if (pkg.isBlank() || pkg == "dev.dfd.oxydesk" || pkg == "com.android.launcher") return null

        val taskId = info.taskId
        if (taskId <= 0) return null

        val visible = runCatching {
            val field = info.javaClass.getField("isVisible")
            field.getBoolean(info)
        }.getOrElse { true }

        val displayId = runCatching {
            val field = info.javaClass.getField("displayId")
            field.getInt(info)
        }.getOrElse { 0 }

        var modeCode = 1
        var bounds = Rect()
        runCatching {
            val cfgField = info.javaClass.getField("configuration")
            val cfg = cfgField.get(info) as? Configuration
            if (cfg != null) {
                val wcField = cfg.javaClass.getField("windowConfiguration")
                val wc = wcField.get(cfg)
                if (wc != null) {
                    modeCode = (winConfigGetModeMethod?.invoke(wc) as? Int) ?: 1
                    bounds = (winConfigGetBoundsMethod?.invoke(wc) as? Rect) ?: Rect()
                }
            }
        }

        val modeLabel = when (modeCode) {
            5 -> "freeform"
            6 -> "multi-window"
            else -> "fullscreen"
        }

        return ParsedTask(
            taskId = taskId,
            displayId = displayId,
            packageName = pkg,
            componentName = comp.flattenToShortString(),
            windowingMode = modeLabel,
            visible = visible,
            left = bounds.left,
            top = bounds.top,
            right = bounds.right,
            bottom = bounds.bottom,
        )
    }

    private fun parseRecentsFallback(): List<ParsedTask> {
        val dump = PersistentShell.exec("dumpsys activity recents")
        val tasks = mutableListOf<ParsedTask>()
        val taskRegex = Regex("""\* Recent #\d+: Task\{[0-9a-fA-F]+ #(\d+)\s+type=(\S+)\s+(?:A=\d+:(\S+)|I=(\S+))""")
        for (line in dump.lineSequence()) {
            val m = taskRegex.find(line) ?: continue
            val id = m.groupValues[1].toIntOrNull() ?: continue
            val type = m.groupValues[2]
            if (type != "standard") continue
            val affinity = m.groupValues[3].ifBlank { m.groupValues[4].substringBefore('/') }
            val pkg = affinity.substringBefore(':')
            if (pkg.isBlank() || pkg == "dev.dfd.oxydesk" || pkg == "com.android.launcher") continue
            if (tasks.any { it.taskId == id }) continue
            tasks.add(ParsedTask(id, 0, pkg, pkg, "fullscreen", true, 0, 0, 0, 0))
            if (tasks.size >= 12) break
        }
        return tasks
    }

    private fun readCpuUsagePercent(): Double {
        val firstLine = File("/proc/stat").bufferedReader().use { it.readLine() } ?: return -1.0
        val parts = firstLine.trim().split(Regex("\\s+"))
        if (parts.size < 8 || parts[0] != "cpu") return -1.0
        val user = parts[1].toLongOrNull() ?: 0L
        val nice = parts[2].toLongOrNull() ?: 0L
        val sys = parts[3].toLongOrNull() ?: 0L
        val idle = parts[4].toLongOrNull() ?: 0L
        val iowait = parts[5].toLongOrNull() ?: 0L
        val irq = parts[6].toLongOrNull() ?: 0L
        val softirq = parts[7].toLongOrNull() ?: 0L
        val steal = parts.getOrNull(8)?.toLongOrNull() ?: 0L

        val idleAll = idle + iowait
        val total = user + nice + sys + idleAll + irq + softirq + steal

        if (prevCpuTotal == 0L) {
            prevCpuTotal = total
            prevCpuIdle = idleAll
            return 0.0
        }
        val dTotal = total - prevCpuTotal
        val dIdle = idleAll - prevCpuIdle
        prevCpuTotal = total
        prevCpuIdle = idleAll
        if (dTotal <= 0L) return 0.0
        return (((dTotal - dIdle).toDouble() / dTotal.toDouble()) * 100.0).coerceIn(0.0, 100.0)
    }

    private fun readGpuBusyPercent(): Double {
        val raw = readTextFile(File("/sys/class/kgsl/kgsl-3d0/gpubusy"))?.trim() ?: return -1.0
        val parts = raw.split(Regex("\\s+"))
        if (parts.size < 2) return -1.0
        val busy = parts[0].toDoubleOrNull() ?: return -1.0
        val total = parts[1].toDoubleOrNull() ?: return -1.0
        if (total <= 0.0) return 0.0
        return ((busy / total) * 100.0).coerceIn(0.0, 100.0)
    }

    private fun readMemInfoMb(): Pair<Int, Int> {
        var totalKb = 0L
        var availKb = 0L
        runCatching {
            File("/proc/meminfo").forEachLine { line ->
                when {
                    line.startsWith("MemTotal:") -> totalKb = extractKb(line)
                    line.startsWith("MemAvailable:") -> availKb = extractKb(line)
                }
            }
        }
        val totalMb = (totalKb / 1024L).toInt()
        val usedMb = ((totalKb - availKb).coerceAtLeast(0L) / 1024L).toInt()
        return totalMb to usedMb
    }

    private fun extractKb(line: String): Long {
        val match = Regex("(\\d+)").find(line) ?: return 0L
        return match.groupValues[1].toLongOrNull() ?: 0L
    }

    private fun ensureThermalZonesCached() {
        if (cpuThermalFiles != null && gpuThermalFiles != null) return
        val cpuList = mutableListOf<File>()
        val gpuList = mutableListOf<File>()
        val zones = File("/sys/class/thermal")
            .listFiles { f -> f.isDirectory && f.name.startsWith("thermal_zone") }
            .orEmpty()
        for (zone in zones) {
            val type = readTextFile(File(zone, "type"))?.trim()?.lowercase() ?: continue
            val tempFile = File(zone, "temp")
            if (!tempFile.canRead()) continue
            when {
                type.startsWith("cpuss-") || type.startsWith("cpu-") -> cpuList.add(tempFile)
                type.startsWith("gpuss-") -> gpuList.add(tempFile)
            }
        }
        cpuThermalFiles = cpuList
        gpuThermalFiles = gpuList
    }

    private fun readMaxThermalCelsius(files: List<File>): Double? {
        var maxTemp: Double? = null
        for (file in files) {
            val raw = readLongFile(file) ?: continue
            if (raw <= 0L) continue
            val celsius = if (raw > 1000L) raw / 1000.0 else raw.toDouble()
            if (celsius in 5.0..125.0) {
                maxTemp = if (maxTemp == null) celsius else max(maxTemp, celsius)
            }
        }
        return maxTemp
    }

    private fun readTextFile(file: File): String? =
        runCatching { if (file.canRead()) file.readText() else null }.getOrNull()

    private fun readLongFile(file: File): Long? =
        readTextFile(file)?.trim()?.toLongOrNull()

    private fun shellQuote(value: String): String =
        "'" + value.replace("'", "'\\''") + "'"
}
