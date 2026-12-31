// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Coletor de telemetria desacoplado e sob demanda:
 * - 0% CPU quando não há consumidor ativo (HUD, Painel Gamer ou Dashboard).
 * - Loop rápido (1000ms): leitura direta de sysfs/proc via Binder + BatteryManager local (sem dumpsys battery).
 * - Loop FPS (1500ms): SurfaceFlinger --timestats apenas quando Shizuku conectado.
 */
object TelemetryCollector {

    private const val TAG = "OxyDeskTelemetry"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _telemetry = MutableStateFlow(HardwareTelemetry())
    val telemetry: StateFlow<HardwareTelemetry> = _telemetry.asStateFlow()

    private val activeConsumers = LinkedHashSet<String>()
    private var fastJob: Job? = null
    private var fpsJob: Job? = null
    private var timestatsActive = false

    @Synchronized
    fun acquire(context: Context, tag: String) {
        val added = activeConsumers.add(tag)
        if (added && activeConsumers.size == 1) {
            startLoops(context.applicationContext)
        }
    }

    @Synchronized
    fun release(tag: String) {
        activeConsumers.remove(tag)
        if (activeConsumers.isEmpty()) {
            stopLoops()
        }
    }

    private fun startLoops(appContext: Context) {
        fastJob?.cancel()
        fpsJob?.cancel()

        fastJob = scope.launch {
            while (isActive) {
                val sample = collectFastOnce(appContext)
                _telemetry.update { prev ->
                    sample.copy(
                        fps = if (sample.shizukuConnected) prev.fps else -1.0,
                        renderRateHz = if (sample.shizukuConnected) prev.renderRateHz else -1,
                        displayRefreshHz = if (prev.displayRefreshHz > 0 && sample.shizukuConnected) {
                            prev.displayRefreshHz
                        } else {
                            sample.displayRefreshHz
                        },
                    )
                }
                delay(1000L)
            }
        }

        fpsJob = scope.launch {
            while (isActive) {
                val connected = ShizukuManager.status.value == ShizukuStatus.CONNECTED
                if (connected) {
                    if (!timestatsActive) {
                        ShizukuManager.setTimestatsEnabled(true)
                        timestatsActive = true
                    } else {
                        val fgPkg = OxyDeskState.foregroundPackage.value
                        val jsonStr = ShizukuManager.readFpsTimestatsJson(fgPkg)
                        if (jsonStr.isNotBlank() && jsonStr != "{}") {
                            runCatching {
                                val obj = JSONObject(jsonStr)
                                val fps = obj.optDouble("fps", -1.0)
                                val dispHz = obj.optInt("displayRefreshHz", -1)
                                val renderHz = obj.optInt("renderRateHz", -1)
                                _telemetry.update { prev ->
                                    prev.copy(
                                        fps = fps,
                                        displayRefreshHz = if (dispHz > 0) dispHz else prev.displayRefreshHz,
                                        renderRateHz = renderHz,
                                    )
                                }
                            }
                        }
                    }
                } else if (timestatsActive) {
                    timestatsActive = false
                }
                delay(1500L)
            }
        }
    }

    private fun stopLoops() {
        fastJob?.cancel()
        fpsJob?.cancel()
        fastJob = null
        fpsJob = null
        if (timestatsActive) {
            timestatsActive = false
            scope.launch {
                ShizukuManager.setTimestatsEnabled(false)
            }
        }
    }

    private suspend fun collectFastOnce(context: Context): HardwareTelemetry {
        val localBattery = readLocalBatteryAndDisplay(context)
        val isConnected = ShizukuManager.status.value == ShizukuStatus.CONNECTED
        if (isConnected) {
            val jsonStr = ShizukuManager.readFastHardwareTelemetryJson()
            if (jsonStr.isNotBlank()) {
                return parseFastTelemetry(jsonStr, localBattery, context)
            }
        }
        return collectBasicFallback(localBattery, context)
    }

    private fun parseFastTelemetry(
        raw: String,
        bat: LocalBatterySnapshot,
        context: Context,
    ): HardwareTelemetry {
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
                displayRefreshHz = bat.displayRefreshHz,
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
                batteryLevel = bat.level,
                batteryTempC = bat.tempC,
                powerWatts = bat.powerWatts,
                isCharging = bat.isCharging,
            )
        }.getOrElse {
            Log.w(TAG, "Falha ao parsear telemetria JSON: ${it.message}")
            collectBasicFallback(bat, context)
        }
    }

    private fun collectBasicFallback(
        bat: LocalBatterySnapshot,
        context: Context,
    ): HardwareTelemetry {
        val am = context.getSystemService(ActivityManager::class.java)
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalMb = (memInfo.totalMem / (1024L * 1024L)).toInt()
        val availMb = (memInfo.availMem / (1024L * 1024L)).toInt()

        return HardwareTelemetry(
            shizukuConnected = false,
            displayRefreshHz = bat.displayRefreshHz,
            ramUsedMb = (totalMb - availMb).coerceAtLeast(0),
            ramTotalMb = totalMb,
            batteryLevel = bat.level,
            batteryTempC = bat.tempC,
            powerWatts = bat.powerWatts,
            isCharging = bat.isCharging,
        )
    }

    private data class LocalBatterySnapshot(
        val level: Int,
        val tempC: Double,
        val powerWatts: Double,
        val isCharging: Boolean,
        val displayRefreshHz: Int,
    )

    private fun readLocalBatteryAndDisplay(context: Context): LocalBatterySnapshot {
        val batIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val tempRaw = batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val voltageMv = batIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val status = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val tempC = if (tempRaw > 0) tempRaw / 10.0 else -1.0

        val bm = context.getSystemService(BatteryManager::class.java)
        val currentUa = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: Int.MIN_VALUE
        val watts = if (currentUa != Int.MIN_VALUE && voltageMv > 0) {
            val currentMa = abs(currentUa) / 1000.0
            val w = (currentMa / 1000.0) * (voltageMv / 1000.0)
            (w * 10.0).roundToInt() / 10.0
        } else {
            -1.0
        }

        val dm = context.getSystemService(DisplayManager::class.java)
        val hz = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate ?: 0f

        return LocalBatterySnapshot(
            level = level,
            tempC = tempC,
            powerWatts = watts,
            isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL,
            displayRefreshHz = if (hz > 0f) hz.roundToInt() else -1,
        )
    }
}
