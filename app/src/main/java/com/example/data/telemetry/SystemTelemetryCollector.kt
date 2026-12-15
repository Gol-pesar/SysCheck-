package com.example.data.telemetry

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import com.example.data.model.BatteryInfo
import com.example.data.model.CpuCoreInfo
import com.example.data.model.CpuInfo
import com.example.data.model.NetworkInfo
import com.example.data.model.RamInfo
import com.example.data.model.StorageInfo
import com.example.data.model.SystemSnapshot
import java.io.File
import kotlin.math.abs

class SystemTelemetryCollector(private val context: Context) {

    private var lastSampleElapsedMs: Long = 0L
    private var lastTotalRxBytes: Long = TrafficStats.UNSUPPORTED.toLong()
    private var lastTotalTxBytes: Long = TrafficStats.UNSUPPORTED.toLong()

    fun collectSnapshot(): SystemSnapshot {
        val ram = collectRamInfo()
        val storage = collectStorageInfo()
        val cpu = collectCpuInfo()
        val battery = collectBatteryInfo()
        val network = collectNetworkInfo()
        val health = computeHealthScore(ram, storage, battery)

        return SystemSnapshot(
            timestampMs = System.currentTimeMillis(),
            ram = ram,
            storage = storage,
            cpu = cpu,
            battery = battery,
            network = network,
            healthScore = health
        )
    }

    private fun collectRamInfo(): RamInfo {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)

        val total = memInfo.totalMem.coerceAtLeast(0L)
        val avail = memInfo.availMem.coerceAtLeast(0L)
        val used = (total - avail).coerceAtLeast(0L)

        var cachedBytes: Long? = null
        var swapTotalBytes: Long? = null
        var swapFreeBytes: Long? = null

        runCatching {
            val file = File("/proc/meminfo")
            if (file.canRead()) {
                file.useLines { lines ->
                    lines.forEach { line ->
                        when {
                            line.startsWith("Cached:") -> cachedBytes = parseMemInfoKb(line)
                            line.startsWith("SwapTotal:") -> swapTotalBytes = parseMemInfoKb(line)
                            line.startsWith("SwapFree:") -> swapFreeBytes = parseMemInfoKb(line)
                        }
                    }
                }
            }
        }

        return RamInfo(
            totalBytes = total,
            availableBytes = avail,
            usedBytes = used,
            thresholdBytes = memInfo.threshold,
            isLowMemory = memInfo.lowMemory,
            cachedBytes = cachedBytes,
            swapTotalBytes = swapTotalBytes,
            swapFreeBytes = swapFreeBytes
        )
    }

    private fun parseMemInfoKb(line: String): Long? {
        val parts = line.trim().split(Regex("\\s+"))
        val kb = parts.getOrNull(1)?.toLongOrNull() ?: return null
        return kb * 1024L
    }

    private fun collectStorageInfo(): StorageInfo {
        return runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes.coerceAtLeast(0L)
            val avail = stat.availableBytes.coerceAtLeast(0L)
            val used = (total - avail).coerceAtLeast(0L)
            StorageInfo(
                totalBytes = total,
                availableBytes = avail,
                usedBytes = used
            )
        }.getOrDefault(StorageInfo())
    }

    private fun collectCpuInfo(): CpuInfo {
        val coreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val cores = (0 until coreCount).map { index ->
            val curFreq = readLongFile("/sys/devices/system/cpu/cpu$index/cpufreq/scaling_cur_freq")
            val maxFreq = readLongFile("/sys/devices/system/cpu/cpu$index/cpufreq/cpuinfo_max_freq")
            CpuCoreInfo(
                coreIndex = index,
                currentFreqKhz = curFreq,
                maxFreqKhz = maxFreq
            )
        }

        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.takeIf { it.isNotBlank() && it != Build.UNKNOWN } ?: Build.HARDWARE
        } else {
            Build.HARDWARE
        }

        return CpuInfo(
            coreCount = coreCount,
            hardwareName = Build.HARDWARE.ifBlank { Build.BOARD },
            socModel = socModel,
            primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "ARM64",
            cores = cores
        )
    }

    private fun readLongFile(path: String): Long? {
        return runCatching {
            val file = File(path)
            if (file.canRead()) file.readText().trim().toLongOrNull() else null
        }.getOrNull()
    }

    private fun collectBatteryInfo(): BatteryInfo {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val percent = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 0

        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val statusLabel = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "در حال شارژ"
            BatteryManager.BATTERY_STATUS_FULL -> "شارژ کامل"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "در حال تخلیه"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "متوقف"
            else -> "نامشخص"
        }

        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val pluggedLabel = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "شارژر برق (AC)"
            BatteryManager.BATTERY_PLUGGED_USB -> "کابل USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "شارژ بی‌سیم"
            else -> "باتری داخلی"
        }

        val health = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)
            ?: BatteryManager.BATTERY_HEALTH_GOOD
        val healthLabel = when (health) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "سالم"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "داغ شدن بیش‌ازحد"
            BatteryManager.BATTERY_HEALTH_DEAD -> "فرسوده"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "ولتاژ بالا"
            BatteryManager.BATTERY_HEALTH_COLD -> "دمای خیلی پایین"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "خطای سخت‌افزاری"
            else -> "نامشخص"
        }

        val tempRaw = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = tempRaw / 10f
        val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val technology = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.ifBlank { "Li-ion" } ?: "Li-ion"

        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val currentNowRaw = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val currentAvgRaw = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE)
        val chargeCounterRaw = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)

        val currentNowMa = normalizeCurrentToMa(currentNowRaw)
        val currentAvgMa = normalizeCurrentToMa(currentAvgRaw)
        val chargeCounterMah = chargeCounterRaw?.takeIf { it > 0 }?.div(1000)

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSave = powerManager?.isPowerSaveMode == true

        var thermalLabel = "عادی"
        var thermalSeverity = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && powerManager != null) {
            thermalSeverity = powerManager.currentThermalStatus
            thermalLabel = when (thermalSeverity) {
                PowerManager.THERMAL_STATUS_NONE -> "عادی"
                PowerManager.THERMAL_STATUS_LIGHT -> "کمی گرم"
                PowerManager.THERMAL_STATUS_MODERATE -> "گرم (متوسط)"
                PowerManager.THERMAL_STATUS_SEVERE -> "داغ (شدید)"
                PowerManager.THERMAL_STATUS_CRITICAL -> "بحرانی"
                PowerManager.THERMAL_STATUS_EMERGENCY,
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "اضطراری"
                else -> "عادی"
            }
        }

        return BatteryInfo(
            levelPercent = percent,
            isCharging = isCharging,
            statusLabel = statusLabel,
            pluggedLabel = pluggedLabel,
            healthLabel = healthLabel,
            technology = technology,
            temperatureCelsius = tempC,
            voltageMv = voltageMv,
            currentNowMa = currentNowMa,
            currentAvgMa = currentAvgMa,
            chargeCounterMah = chargeCounterMah,
            isPowerSaveMode = isPowerSave,
            thermalStatusLabel = thermalLabel,
            thermalSeverity = thermalSeverity
        )
    }

    private fun normalizeCurrentToMa(raw: Int?): Float? {
        if (raw == null || raw == Int.MIN_VALUE || raw == 0) return null
        // Android standard reports microamperes; some OEM kernels report milliamperes directly.
        return if (abs(raw) > 10_000) raw / 1000f else raw.toFloat()
    }

    private fun collectNetworkInfo(): NetworkInfo {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = if (activeNetwork != null) cm.getNetworkCapabilities(activeNetwork) else null

        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isCellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val isEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        val isVpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val isConnected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val isMetered = cm?.isActiveNetworkMetered == true

        val typeLabel = when {
            !isConnected -> "آفلاین"
            isWifi && isVpn -> "وای‌فای + VPN"
            isCellular && isVpn -> "داده همراه + VPN"
            isWifi -> "وای‌فای (Wi-Fi)"
            isCellular -> "داده همراه (Mobile)"
            isEthernet -> "اترنت"
            isVpn -> "VPN"
            else -> "متصل"
        }

        val totalRx = TrafficStats.getTotalRxBytes().takeIf { it >= 0L } ?: 0L
        val totalTx = TrafficStats.getTotalTxBytes().takeIf { it >= 0L } ?: 0L
        val mobileRx = TrafficStats.getMobileRxBytes().takeIf { it >= 0L } ?: 0L
        val mobileTx = TrafficStats.getMobileTxBytes().takeIf { it >= 0L } ?: 0L

        val nowElapsed = SystemClock.elapsedRealtime()
        var downloadBps = 0L
        var uploadBps = 0L

        if (lastSampleElapsedMs > 0L && lastTotalRxBytes >= 0L && lastTotalTxBytes >= 0L) {
            val deltaMs = (nowElapsed - lastSampleElapsedMs).coerceAtLeast(100L)
            val deltaRx = (totalRx - lastTotalRxBytes).coerceAtLeast(0L)
            val deltaTx = (totalTx - lastTotalTxBytes).coerceAtLeast(0L)
            downloadBps = (deltaRx * 1000L) / deltaMs
            uploadBps = (deltaTx * 1000L) / deltaMs
        }

        lastSampleElapsedMs = nowElapsed
        lastTotalRxBytes = totalRx
        lastTotalTxBytes = totalTx

        return NetworkInfo(
            isConnected = isConnected,
            connectionTypeLabel = typeLabel,
            isWifi = isWifi,
            isCellular = isCellular,
            isVpn = isVpn,
            isMetered = isMetered,
            linkDownstreamKbps = caps?.linkDownstreamBandwidthKbps ?: 0,
            linkUpstreamKbps = caps?.linkUpstreamBandwidthKbps ?: 0,
            downloadBytesPerSec = downloadBps,
            uploadBytesPerSec = uploadBps,
            totalRxBytesSinceBoot = totalRx,
            totalTxBytesSinceBoot = totalTx,
            mobileRxBytesSinceBoot = mobileRx,
            mobileTxBytesSinceBoot = mobileTx
        )
    }

    private fun computeHealthScore(ram: RamInfo, storage: StorageInfo, battery: BatteryInfo): Int {
        var score = 100
        if (ram.usedPercent > 0.85f) score -= 22
        else if (ram.usedPercent > 0.72f) score -= 10

        if (ram.isLowMemory) score -= 15

        if (storage.usedPercent > 0.90f) score -= 18
        else if (storage.usedPercent > 0.80f) score -= 8

        if (battery.temperatureCelsius >= 43f) score -= 22
        else if (battery.temperatureCelsius >= 38f) score -= 10

        if (battery.thermalSeverity >= 3) score -= 15
        else if (battery.thermalSeverity == 2) score -= 7

        if (battery.levelPercent in 1..15 && !battery.isCharging) score -= 10

        return score.coerceIn(15, 100)
    }
}
