package com.example.data.model

data class RamInfo(
    val totalBytes: Long = 0L,
    val availableBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val thresholdBytes: Long = 0L,
    val isLowMemory: Boolean = false,
    val cachedBytes: Long? = null,
    val swapTotalBytes: Long? = null,
    val swapFreeBytes: Long? = null
) {
    val usedPercent: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class StorageInfo(
    val totalBytes: Long = 0L,
    val availableBytes: Long = 0L,
    val usedBytes: Long = 0L
) {
    val usedPercent: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class CpuCoreInfo(
    val coreIndex: Int,
    val currentFreqKhz: Long?,
    val maxFreqKhz: Long?
) {
    val utilizationRatio: Float
        get() {
            val cur = currentFreqKhz ?: return 0f
            val max = maxFreqKhz ?: return 0f
            return if (max > 0L) (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f) else 0f
        }
}

data class CpuInfo(
    val coreCount: Int = 1,
    val hardwareName: String = "",
    val socModel: String = "",
    val primaryAbi: String = "",
    val cores: List<CpuCoreInfo> = emptyList()
) {
    val averageLoadPercent: Float?
        get() {
            val readable = cores.filter { it.currentFreqKhz != null && (it.maxFreqKhz ?: 0L) > 0L }
            if (readable.isEmpty()) return null
            return readable.map { it.utilizationRatio }.average().toFloat().coerceIn(0f, 1f)
        }
}

data class BatteryInfo(
    val levelPercent: Int = 0,
    val isCharging: Boolean = false,
    val statusLabel: String = "نامشخص",
    val pluggedLabel: String = "باتری",
    val healthLabel: String = "سالم",
    val technology: String = "Li-ion",
    val temperatureCelsius: Float = 0f,
    val voltageMv: Int = 0,
    val currentNowMa: Float? = null,
    val currentAvgMa: Float? = null,
    val chargeCounterMah: Int? = null,
    val isPowerSaveMode: Boolean = false,
    val thermalStatusLabel: String = "عادی",
    val thermalSeverity: Int = 0
)

data class NetworkInfo(
    val isConnected: Boolean = false,
    val connectionTypeLabel: String = "قطع",
    val isWifi: Boolean = false,
    val isCellular: Boolean = false,
    val isVpn: Boolean = false,
    val isMetered: Boolean = false,
    val linkDownstreamKbps: Int = 0,
    val linkUpstreamKbps: Int = 0,
    val downloadBytesPerSec: Long = 0L,
    val uploadBytesPerSec: Long = 0L,
    val totalRxBytesSinceBoot: Long = 0L,
    val totalTxBytesSinceBoot: Long = 0L,
    val mobileRxBytesSinceBoot: Long = 0L,
    val mobileTxBytesSinceBoot: Long = 0L
) {
    val wifiRxBytesSinceBoot: Long
        get() = (totalRxBytesSinceBoot - mobileRxBytesSinceBoot).coerceAtLeast(0L)
    val wifiTxBytesSinceBoot: Long
        get() = (totalTxBytesSinceBoot - mobileTxBytesSinceBoot).coerceAtLeast(0L)
}

data class TelemetrySamplePoint(
    val timestampMs: Long,
    val ramPercent: Float,
    val downloadKbps: Float,
    val uploadKbps: Float,
    val batteryTempC: Float
)

data class SystemSnapshot(
    val timestampMs: Long = System.currentTimeMillis(),
    val ram: RamInfo = RamInfo(),
    val storage: StorageInfo = StorageInfo(),
    val cpu: CpuInfo = CpuInfo(),
    val battery: BatteryInfo = BatteryInfo(),
    val network: NetworkInfo = NetworkInfo(),
    val healthScore: Int = 100
)

data class AppResourceUsage(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val uid: Int,
    val targetSdk: Int,
    val isSystemApp: Boolean,
    val foregroundTimeMs: Long,
    val lastTimeUsedMs: Long,
    val mobileRxBytes: Long,
    val mobileTxBytes: Long,
    val wifiRxBytes: Long,
    val wifiTxBytes: Long,
    val appBytes: Long,
    val dataBytes: Long,
    val cacheBytes: Long,
    val estimatedBatteryImpactPercent: Float,
    val resourceScore: Float,
    val hasDetailedStats: Boolean
) {
    val totalNetworkBytes: Long
        get() = mobileRxBytes + mobileTxBytes + wifiRxBytes + wifiTxBytes

    val totalRxBytes: Long
        get() = mobileRxBytes + wifiRxBytes

    val totalTxBytes: Long
        get() = mobileTxBytes + wifiTxBytes

    val totalStorageBytes: Long
        get() = appBytes + dataBytes + cacheBytes
}

enum class TimeWindow(val hours: Int) {
    LAST_24H(24),
    LAST_7D(24 * 7),
    LAST_30D(24 * 30)
}

enum class AppSortOption {
    IMPACT,
    NETWORK,
    STORAGE,
    SCREEN_TIME,
    BATTERY
}

enum class SamplingRate(val intervalMs: Long) {
    FAST_1S(1000L),
    BALANCED_2S(2000L),
    ECO_5S(5000L)
}

data class PermissionStatus(
    val isBatteryOptimizationIgnored: Boolean = false,
    val hasUsageStatsPermission: Boolean = false,
    val isMonitorServiceRunning: Boolean = false
)
