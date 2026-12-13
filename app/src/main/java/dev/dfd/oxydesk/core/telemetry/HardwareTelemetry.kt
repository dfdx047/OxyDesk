package dev.dfd.oxydesk.core.telemetry

data class CpuClusterStat(
    val policy: String,
    val cpus: String,
    val curMhz: Int,
    val maxMhz: Int,
)

data class HardwareTelemetry(
    val shizukuConnected: Boolean = false,
    val fps: Double = -1.0,
    val displayRefreshHz: Int = -1,
    val renderRateHz: Int = -1,
    val cpuPercent: Double = -1.0,
    val cpuPeakMhz: Int = -1,
    val cpuClusters: List<CpuClusterStat> = emptyList(),
    val gpuModel: String = "Adreno 750",
    val gpuPercent: Double = -1.0,
    val gpuClockMhz: Int = -1, // Bloqueado pelo SELinux em UID 2000 (auditado)
    val ramUsedMb: Int = 0,
    val ramTotalMb: Int = 0,
    val cpuTempC: Double = -1.0,
    val gpuTempC: Double = -1.0,
    val batteryLevel: Int = -1,
    val batteryTempC: Double = -1.0,
    val powerWatts: Double = -1.0,
    val isCharging: Boolean = false,
) {
    val peakTempC: Double
        get() = listOf(cpuTempC, gpuTempC, batteryTempC).filter { it > 0.0 }.maxOrNull() ?: -1.0
}
