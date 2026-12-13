package dev.dfd.oxydesk.core.shizuku

import android.os.SystemClock
import androidx.annotation.Keep
import dev.dfd.oxydesk.IOxyUserService
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.system.exitProcess

/**
 * Serviço privilegiado executado via Shizuku em UID 2000 (shell).
 * Usa exclusivamente os caminhos sysfs/proc e comandos CLI validados em DEVICE_AUDIT_OP_PAD2.md.
 */
@Keep
class OxyUserService() : IOxyUserService.Stub() {

    private var prevCpuTotal: Long = 0L
    private var prevCpuIdle: Long = 0L
    private var timestatsEnabled: Boolean = false
    private var lastFpsTimestampMs: Long = 0L

    private var cachedGpuModel: String? = null
    private var cpuThermalFiles: List<File>? = null
    private var gpuThermalFiles: List<File>? = null

    override fun destroy() {
        if (timestatsEnabled) {
            runShell("dumpsys SurfaceFlinger --timestats -disable")
        }
        exitProcess(0)
    }

    override fun execCommand(command: String?): String {
        if (command.isNullOrBlank()) return ""
        return runShell(command)
    }

    override fun launchFreeform(
        componentName: String?,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
    ): Boolean {
        if (componentName.isNullOrBlank()) return false
        val target = componentName.trim()
        val pkg = target.substringBefore('/')
        val cmd = if (target.contains('/')) {
            "am start --display 0 --windowingMode 5 -n ${shellQuote(target)}"
        } else {
            "am start --display 0 --windowingMode 5 -a android.intent.action.MAIN -c android.intent.category.LAUNCHER ${shellQuote(pkg)}"
        }
        val output = runShell(cmd)
        if (output.contains("Error:") && !output.contains("Warning: Activity not started")) {
            return false
        }

        if (right > left && bottom > top) {
            for (attempt in 0 until 4) {
                Thread.sleep(170)
                val task = parseRunningTasks().firstOrNull { it.packageName == pkg }
                if (task != null) {
                    runShell("am task resizeable ${task.taskId} 2")
                    val resizeOut = runShell("am task resize ${task.taskId} $left $top $right $bottom")
                    if (!resizeOut.contains("Error", ignoreCase = true)) {
                        return true
                    }
                }
            }
        }
        return true
    }

    override fun resizeTask(taskId: Int, left: Int, top: Int, right: Int, bottom: Int): Boolean {
        if (taskId <= 0 || right <= left || bottom <= top) return false
        runShell("am task resizeable $taskId 2")
        val out = runShell("am task resize $taskId $left $top $right $bottom")
        return !out.contains("Error", ignoreCase = true)
    }

    override fun focusTask(taskId: Int, componentName: String?): Boolean {
        if (!componentName.isNullOrBlank()) {
            val target = componentName.trim()
            val cmd = if (target.contains('/')) {
                "am start --display 0 --windowingMode 5 -n ${shellQuote(target)}"
            } else {
                "am start --display 0 --windowingMode 5 -a android.intent.action.MAIN -c android.intent.category.LAUNCHER ${shellQuote(target)}"
            }
            val out = runShell(cmd)
            return !out.contains("Error:")
        }
        return false
    }

    override fun closePackage(packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        runShell("am force-stop ${shellQuote(packageName.trim())}")
        return true
    }

    override fun getRunningTasksJson(): String {
        val tasks = parseRunningTasks()
        val arr = JSONArray()
        for (t in tasks) {
            val obj = JSONObject()
            obj.put("taskId", t.taskId)
            obj.put("packageName", t.packageName)
            obj.put("componentName", t.componentName)
            obj.put("windowingMode", t.windowingMode)
            obj.put("visible", t.visible)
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
            runShell("dumpsys SurfaceFlinger --timestats -enable")
            runShell("dumpsys SurfaceFlinger --timestats -clear")
            lastFpsTimestampMs = SystemClock.elapsedRealtime()
        } else {
            runShell("dumpsys SurfaceFlinger --timestats -disable")
            lastFpsTimestampMs = 0L
        }
    }

    override fun readHardwareTelemetryJson(foregroundPackage: String?): String {
        val root = JSONObject()

        // 1. CPU uso (/proc/stat) e clocks por cluster (/sys/devices/system/cpu/cpufreq/policy*)
        root.put("cpuPercent", readCpuUsagePercent())
        val clusterJson = JSONArray()
        var maxCurCpuMhz = 0
        val policyDirs = File("/sys/devices/system/cpu/cpufreq")
            .listFiles { file -> file.isDirectory && file.name.startsWith("policy") }
            ?.sortedBy { it.name.removePrefix("policy").toIntOrNull() ?: 99 }
            .orEmpty()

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

        // 2. GPU Adreno (/sys/class/kgsl/kgsl-3d0/gpubusy e gpu_model; clock bloqueado por SELinux)
        if (cachedGpuModel == null) {
            cachedGpuModel = readTextFile(File("/sys/class/kgsl/kgsl-3d0/gpu_model"))?.trim().orEmpty()
        }
        root.put("gpuModel", cachedGpuModel ?: "")
        root.put("gpuPercent", readGpuBusyPercent())
        root.put("gpuClockMhz", -1) // Bloqueado pelo SELinux em UID 2000 conforme auditoria

        // 3. RAM (/proc/meminfo)
        val (ramTotalMb, ramUsedMb) = readMemInfoMb()
        root.put("ramTotalMb", ramTotalMb)
        root.put("ramUsedMb", ramUsedMb)

        // 4. Temperaturas (/sys/class/thermal/thermal_zone*)
        ensureThermalZonesCached()
        val cpuTemp = readMaxThermalCelsius(cpuThermalFiles.orEmpty())
        val gpuTemp = readMaxThermalCelsius(gpuThermalFiles.orEmpty())
        root.put("cpuTempC", cpuTemp ?: -1.0)
        root.put("gpuTempC", gpuTemp ?: -1.0)

        // 5. Bateria e Consumo (dumpsys battery)
        val bat = readBatteryDumpsys()
        root.put("batteryLevel", bat.level)
        root.put("batteryTempC", bat.tempC)
        root.put("batteryVoltageMv", bat.voltageMv)
        root.put("batteryCurrentMa", bat.currentMa)
        root.put("isCharging", bat.isCharging)
        root.put("powerWatts", bat.powerWatts)

        // 6. FPS em tempo real (dumpsys SurfaceFlinger --timestats)
        val fpsInfo = if (timestatsEnabled) readTimestatsFps(foregroundPackage) else FpsSample(-1.0, -1, -1)
        root.put("fps", fpsInfo.fps)
        root.put("displayRefreshHz", fpsInfo.displayRefreshHz)
        root.put("renderRateHz", fpsInfo.renderRateHz)

        return root.toString()
    }

    override fun setRefreshRate(hz: Int): Boolean {
        val out = if (hz <= 0) {
            runShell("cmd display reset-user-preferred-display-mode 0")
        } else {
            runShell("cmd display set-user-preferred-display-mode 2120 3000 $hz 0 false")
        }
        return !out.contains("Error", ignoreCase = true)
    }

    override fun setGameMode(packageName: String?, mode: String?): Boolean {
        if (packageName.isNullOrBlank() || mode.isNullOrBlank()) return false
        val safeMode = when (mode.lowercase()) {
            "performance", "battery", "standard" -> mode.lowercase()
            else -> "standard"
        }
        val out = runShell("cmd game mode $safeMode ${shellQuote(packageName.trim())}")
        return !out.contains("Error", ignoreCase = true)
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
        val usage = ((dTotal - dIdle).toDouble() / dTotal.toDouble()) * 100.0
        return usage.coerceIn(0.0, 100.0)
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

    private data class BatterySnapshot(
        val level: Int,
        val tempC: Double,
        val voltageMv: Int,
        val currentMa: Int,
        val isCharging: Boolean,
        val powerWatts: Double,
    )

    private fun readBatteryDumpsys(): BatterySnapshot {
        val out = runShell("dumpsys battery")
        var level = -1
        var tempDeciC = -1
        var voltageMv = 0
        var currentMa = 0
        var status = 0
        for (line in out.lineSequence()) {
            val t = line.trim()
            when {
                t.startsWith("level:") -> level = t.substringAfter(':').trim().toIntOrNull() ?: -1
                t.startsWith("temperature:") -> tempDeciC = t.substringAfter(':').trim().toIntOrNull() ?: -1
                t.startsWith("voltage:") -> voltageMv = t.substringAfter(':').trim().toIntOrNull() ?: 0
                t.startsWith("Battery current") -> currentMa = t.substringAfter(':').trim().toIntOrNull() ?: 0
                t.startsWith("status:") -> status = t.substringAfter(':').trim().toIntOrNull() ?: 0
            }
        }
        val tempC = if (tempDeciC > 0) tempDeciC / 10.0 else -1.0
        val watts = (abs(currentMa) / 1000.0) * (voltageMv / 1000.0)
        return BatterySnapshot(
            level = level,
            tempC = tempC,
            voltageMv = voltageMv,
            currentMa = currentMa,
            isCharging = status == 2 || status == 5,
            powerWatts = (watts * 10.0).roundToInt() / 10.0,
        )
    }

    private data class FpsSample(
        val fps: Double,
        val displayRefreshHz: Int,
        val renderRateHz: Int,
    )

    private fun readTimestatsFps(foregroundPackage: String?): FpsSample {
        val nowMs = SystemClock.elapsedRealtime()
        val elapsedMs = if (lastFpsTimestampMs > 0L) nowMs - lastFpsTimestampMs else 0L
        val dump = runShell("dumpsys SurfaceFlinger --timestats -dump")
        runShell("dumpsys SurfaceFlinger --timestats -clear")
        lastFpsTimestampMs = nowMs

        if (dump.isBlank()) return FpsSample(-1.0, -1, -1)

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
        val fps = if (framesToUse >= 0L && elapsedMs in 200L..10_000L) {
            val rawFps = (framesToUse.toDouble() * 1000.0) / elapsedMs.toDouble()
            val cap = if (displayHz > 0) displayHz.toDouble() else 144.0
            rawFps.coerceIn(0.0, cap)
        } else {
            -1.0
        }
        val chosenRenderHz = if (bestLayerRenderHz > 0) bestLayerRenderHz else globalRenderHz
        return FpsSample(
            fps = fps,
            displayRefreshHz = displayHz,
            renderRateHz = chosenRenderHz,
        )
    }

    private data class ParsedTask(
        val taskId: Int,
        val packageName: String,
        val componentName: String,
        val windowingMode: String,
        val visible: Boolean,
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
    )

    private fun parseRunningTasks(): List<ParsedTask> {
        val dump = runShell("dumpsys activity activities")
        val tasks = mutableListOf<ParsedTask>()

        val taskHeaderRegex = Regex("""\* Task\{[0-9a-fA-F]+ #(\d+)\s+type=(\S+)\s+A=\d+:(\S+).*?visible=(true|false).*?mode=(\S+)""")
        val boundsRegex = Regex("""^\s*mBounds=Rect\((-?\d+),\s*(-?\d+)\s*-\s*(-?\d+),\s*(-?\d+)\)""")
        val topCompRegex = Regex("""mActivityComponent=([^\s]+)""")
        val topActivityRegex = Regex("""topResumedActivity=ActivityRecord\{[^\s]+\s+u\d+\s+([^\s]+)""")

        var curId = -1
        var curType = ""
        var curAffinityPkg = ""
        var curVisible = false
        var curMode = "fullscreen"
        var curBounds: IntArray? = null
        var curComp = ""

        fun commitCurrent() {
            if (curId <= 0 || curType != "standard") return
            val pkg = curComp.substringBefore('/').ifBlank { curAffinityPkg.substringBefore(':') }
            if (pkg.isBlank() || pkg == "dev.dfd.oxydesk" || pkg == "com.android.launcher") return
            if (tasks.any { it.taskId == curId }) return
            val b = curBounds
            tasks.add(
                ParsedTask(
                    taskId = curId,
                    packageName = pkg,
                    componentName = curComp.ifBlank { pkg },
                    windowingMode = curMode,
                    visible = curVisible,
                    left = b?.get(0) ?: 0,
                    top = b?.get(1) ?: 0,
                    right = b?.get(2) ?: 0,
                    bottom = b?.get(3) ?: 0,
                ),
            )
        }

        for (line in dump.lineSequence()) {
            val headerMatch = taskHeaderRegex.find(line)
            if (headerMatch != null) {
                commitCurrent()
                curId = headerMatch.groupValues[1].toIntOrNull() ?: -1
                curType = headerMatch.groupValues[2]
                curAffinityPkg = headerMatch.groupValues[3]
                curVisible = headerMatch.groupValues[4] == "true"
                curMode = headerMatch.groupValues[5]
                curBounds = null
                curComp = ""
                continue
            }
            if (curId <= 0) continue

            if (curBounds == null) {
                val bm = boundsRegex.find(line)
                if (bm != null) {
                    curBounds = intArrayOf(
                        bm.groupValues[1].toIntOrNull() ?: 0,
                        bm.groupValues[2].toIntOrNull() ?: 0,
                        bm.groupValues[3].toIntOrNull() ?: 0,
                        bm.groupValues[4].toIntOrNull() ?: 0,
                    )
                }
            }
            if (curComp.isBlank()) {
                val tm = topActivityRegex.find(line) ?: topCompRegex.find(line)
                if (tm != null) {
                    curComp = tm.groupValues[1]
                }
            }
        }
        commitCurrent()
        return tasks
    }

    private fun readTextFile(file: File): String? =
        runCatching { if (file.canRead()) file.readText() else null }.getOrNull()

    private fun readLongFile(file: File): Long? =
        readTextFile(file)?.trim()?.toLongOrNull()

    private fun shellQuote(value: String): String =
        "'" + value.replace("'", "'\\''") + "'"

    private fun runShell(command: String): String {
        return runCatching {
            val process = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(4, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return@runCatching "Timeout"
            }
            process.inputStream.bufferedReader().use { it.readText() }
        }.getOrElse { it.message.orEmpty() }
    }
}
