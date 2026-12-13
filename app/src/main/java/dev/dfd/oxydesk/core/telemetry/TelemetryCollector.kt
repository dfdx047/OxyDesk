package dev.dfd.oxydesk.core.telemetry

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.util.Log
import android.view.Display
import dev.dfd.oxydesk.core.shizuku.ShizukuManager
import dev.dfd.oxydesk.core.shizuku.ShizukuStatus
import dev.dfd.oxydesk.core.state.OxyDeskState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.roundToInt

object TelemetryCollector {

    private const val TAG = "OxyDeskTelemetry"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _telemetry = MutableStateFlow(HardwareTelemetry())
    val telemetry: StateFlow<HardwareTelemetry> = _telemetry.asStateFlow()

    private val activeConsumers = LinkedHashSet<String>()
    private var pollingJob: Job? = null
    private var timestatsActive = false

    @Synchronized
    fun acquire(context: Context, tag: String) {
        val added = activeConsumers.add(tag)
        if (added && activeConsumers.size == 1) {
            startPolling(context.applicationContext)
        }
    }

    @Synchronized
    fun release(tag: String) {
        activeConsumers.remove(tag)
        if (activeConsumers.isEmpty()) {
            stopPolling()
        }
    }

    private fun startPolling(appContext: Context) {
        pollingJob?.cancel()
        pollingJob = scope.launch {
            while (isActive) {
                val sample = collectOnce(appContext)
                _telemetry.value = sample
                delay(1000L)
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
        if (timestatsActive) {
            timestatsActive = false
            scope.launch {
                ShizukuManager.setTimestatsEnabled(false)
            }
        }
    }

    private suspend fun collectOnce(context: Context): HardwareTelemetry {
        val isConnected = ShizukuManager.status.value == ShizukuStatus.CONNECTED
        if (isConnected) {
            if (!timestatsActive) {
                ShizukuManager.setTimestatsEnabled(true)
                timestatsActive = true
            }
            val fgPkg = OxyDeskState.foregroundPackage.value
            val jsonStr = ShizukuManager.readHardwareTelemetryJson(fgPkg)
            if (jsonStr.isNotBlank()) {
                return parseShizukuTelemetry(jsonStr, context)
            }
        } else if (timestatsActive) {
            timestatsActive = false
        }
        return collectBasicFallback(context)
    }

    private fun parseShizukuTelemetry(raw: String, context: Context): HardwareTelemetry {
        return runCatching {
            val obj = JSONObject(raw)
            val clustersArr = obj.optJSONArray("cpuClusters")
            val clusters = mutableListOf<CpuClusterStat>()
            if (clustersArr != null) {
                for (i in 0 until clustersArr.length()) {
                    val c = clustersArr.getJSONObject(i)
                    clusters.add(
                        CpuClusterStat(
                            policy = c.optString("policy"),
                            cpus = c.optString("cpus"),
                            curMhz = c.optInt("curMhz", -1),
                            maxMhz = c.optInt("maxMhz", -1),
                        ),
                    )
                }
            }
            HardwareTelemetry(
                shizukuConnected = true,
                fps = obj.optDouble("fps", -1.0),
                displayRefreshHz = obj.optInt("displayRefreshHz", readDisplayHz(context)),
                renderRateHz = obj.optInt("renderRateHz", -1),
                cpuPercent = obj.optDouble("cpuPercent", -1.0),
                cpuPeakMhz = obj.optInt("cpuPeakMhz", -1),
                cpuClusters = clusters,
                gpuModel = obj.optString("gpuModel", "Adreno 750").ifBlank { "Adreno 750" },
                gpuPercent = obj.optDouble("gpuPercent", -1.0),
                gpuClockMhz = obj.optInt("gpuClockMhz", -1),
                ramUsedMb = obj.optInt("ramUsedMb", 0),
                ramTotalMb = obj.optInt("ramTotalMb", 0),
                cpuTempC = obj.optDouble("cpuTempC", -1.0),
                gpuTempC = obj.optDouble("gpuTempC", -1.0),
                batteryLevel = obj.optInt("batteryLevel", -1),
                batteryTempC = obj.optDouble("batteryTempC", -1.0),
                powerWatts = obj.optDouble("powerWatts", -1.0),
                isCharging = obj.optBoolean("isCharging", false),
            )
        }.getOrElse {
            Log.w(TAG, "Falha ao parsear telemetria JSON: ${it.message}")
            collectBasicFallback(context)
        }
    }

    private fun collectBasicFallback(context: Context): HardwareTelemetry {
        val am = context.getSystemService(ActivityManager::class.java)
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalMb = (memInfo.totalMem / (1024L * 1024L)).toInt()
        val availMb = (memInfo.availMem / (1024L * 1024L)).toInt()

        val batIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val tempRaw = batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val status = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val tempC = if (tempRaw > 0) tempRaw / 10.0 else -1.0

        return HardwareTelemetry(
            shizukuConnected = false,
            displayRefreshHz = readDisplayHz(context),
            ramUsedMb = (totalMb - availMb).coerceAtLeast(0),
            ramTotalMb = totalMb,
            batteryLevel = level,
            batteryTempC = tempC,
            isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL,
        )
    }

    private fun readDisplayHz(context: Context): Int {
        val dm = context.getSystemService(DisplayManager::class.java)
        val hz = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate ?: 0f
        return if (hz > 0f) hz.roundToInt() else -1
    }
}
