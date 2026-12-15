package com.example.data.telemetry

import android.app.AppOpsManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.ConnectivityManager
import android.net.TrafficStats
import android.os.Build
import android.os.Process
import android.os.storage.StorageManager
import androidx.collection.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.model.AppResourceUsage
import com.example.data.model.TimeWindow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class AppResourceAnalyzer(private val context: Context) {

    private val iconCache = LruCache<String, ImageBitmap>(120)

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun getAppIcon(packageName: String): ImageBitmap? {
        iconCache[packageName]?.let { return it }
        return runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bitmap = drawableToBitmap(drawable, 96)
            val imageBitmap = bitmap.asImageBitmap()
            iconCache.put(packageName, imageBitmap)
            imageBitmap
        }.getOrNull()
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    suspend fun analyzeInstalledApps(timeWindow: TimeWindow): List<AppResourceUsage> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val hasUsageAccess = hasUsageStatsPermission()
            val endTime = System.currentTimeMillis()
            val startTime = endTime - (timeWindow.hours.toLong() * 3600_000L)

            val launchIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launchIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launchIntent, 0)
            }

            val uniquePackages = LinkedHashMap<String, ApplicationInfo>()
            resolveInfos.forEach { info ->
                val appInfo = info.activityInfo?.applicationInfo
                if (appInfo != null && !uniquePackages.containsKey(appInfo.packageName)) {
                    uniquePackages[appInfo.packageName] = appInfo
                }
            }

            // Ensure our own app is always included in the analysis
            if (!uniquePackages.containsKey(context.packageName)) {
                runCatching {
                    val selfInfo = pm.getApplicationInfo(context.packageName, 0)
                    uniquePackages[context.packageName] = selfInfo
                }
            }

            // 1. Query foreground screen usage via UsageStatsManager
            val usageByPackage = mutableMapOf<String, Pair<Long, Long>>() // pkg -> (fgMs, lastUsedMs)
            if (hasUsageAccess) {
                runCatching {
                    val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    val stats = usm?.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, endTime)
                        .orEmpty()
                    stats.forEach { stat ->
                        val prev = usageByPackage[stat.packageName]
                        val totalFg = (prev?.first ?: 0L) + stat.totalTimeInForeground
                        val lastUsed = maxOf(prev?.second ?: 0L, stat.lastTimeUsed)
                        usageByPackage[stat.packageName] = totalFg to lastUsed
                    }
                }
            }

            // 2. Query per-UID Wi-Fi and Mobile traffic via NetworkStatsManager
            val wifiTrafficByUid = mutableMapOf<Int, Pair<Long, Long>>() // uid -> (rx, tx)
            val mobileTrafficByUid = mutableMapOf<Int, Pair<Long, Long>>()
            if (hasUsageAccess) {
                queryNetworkByUid(ConnectivityManager.TYPE_WIFI, startTime, endTime, wifiTrafficByUid)
                queryNetworkByUid(ConnectivityManager.TYPE_MOBILE, startTime, endTime, mobileTrafficByUid)
            }

            val storageStatsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && hasUsageAccess) {
                context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
            } else {
                null
            }

            // First pass: collect raw real metrics per app
            data class RawAppMetrics(
                val packageName: String,
                val appName: String,
                val versionName: String,
                val uid: Int,
                val targetSdk: Int,
                val isSystemApp: Boolean,
                val foregroundTimeMs: Long,
                val lastTimeUsedMs: Long,
                val mobileRx: Long,
                val mobileTx: Long,
                val wifiRx: Long,
                val wifiTx: Long,
                val appBytes: Long,
                val dataBytes: Long,
                val cacheBytes: Long,
                val energyWeight: Double
            )

            val rawList = uniquePackages.values.map { appInfo ->
                val pkg = appInfo.packageName
                val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                    .getOrDefault(pkg)
                val versionName = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L)).versionName
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageInfo(pkg, 0).versionName
                    }
                }.getOrNull().orEmpty().ifBlank { "1.0" }

                val usagePair = usageByPackage[pkg]
                val fgMs = usagePair?.first ?: 0L
                val lastUsed = usagePair?.second ?: 0L

                val uid = appInfo.uid
                val wifiPair = wifiTrafficByUid[uid]
                val mobilePair = mobileTrafficByUid[uid]

                val wifiRx: Long
                val wifiTx: Long
                val mobileRx: Long
                val mobileTx: Long

                if (hasUsageAccess && (wifiPair != null || mobilePair != null)) {
                    wifiRx = wifiPair?.first ?: 0L
                    wifiTx = wifiPair?.second ?: 0L
                    mobileRx = mobilePair?.first ?: 0L
                    mobileTx = mobilePair?.second ?: 0L
                } else {
                    // Real OS fallback via TrafficStats since boot when Usage Access is not yet enabled
                    val uidRx = TrafficStats.getUidRxBytes(uid).takeIf { it > 0L } ?: 0L
                    val uidTx = TrafficStats.getUidTxBytes(uid).takeIf { it > 0L } ?: 0L
                    wifiRx = uidRx
                    wifiTx = uidTx
                    mobileRx = 0L
                    mobileTx = 0L
                }

                var appBytes = runCatching { File(appInfo.sourceDir).length() }.getOrDefault(0L)
                var dataBytes = 0L
                var cacheBytes = 0L

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && storageStatsManager != null) {
                    runCatching {
                        val sStats = storageStatsManager.queryStatsForPackage(
                            StorageManager.UUID_DEFAULT,
                            pkg,
                            Process.myUserHandle()
                        )
                        appBytes = sStats.appBytes
                        dataBytes = sStats.dataBytes
                        cacheBytes = sStats.cacheBytes
                    }
                }

                val totalNetMb = (wifiRx + wifiTx + mobileRx + mobileTx) / (1024.0 * 1024.0)
                val fgMinutes = fgMs / 60_000.0
                val storageGb = (appBytes + dataBytes + cacheBytes) / (1024.0 * 1024.0 * 1024.0)

                // Transparent deterministic energy weight: foreground screen/CPU activity + cellular/wifi radio + data weight
                val mobileMb = (mobileRx + mobileTx) / (1024.0 * 1024.0)
                val wifiMb = (wifiRx + wifiTx) / (1024.0 * 1024.0)
                val energyWeight = (fgMinutes * 2.2) + (mobileMb * 0.45) + (wifiMb * 0.22) + (storageGb * 0.5)

                RawAppMetrics(
                    packageName = pkg,
                    appName = label,
                    versionName = versionName,
                    uid = uid,
                    targetSdk = appInfo.targetSdkVersion,
                    isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                    foregroundTimeMs = fgMs,
                    lastTimeUsedMs = lastUsed,
                    mobileRx = mobileRx,
                    mobileTx = mobileTx,
                    wifiRx = wifiRx,
                    wifiTx = wifiTx,
                    appBytes = appBytes,
                    dataBytes = dataBytes,
                    cacheBytes = cacheBytes,
                    energyWeight = energyWeight.coerceAtLeast(0.0)
                )
            }

            val totalEnergyWeight = rawList.sumOf { it.energyWeight }.coerceAtLeast(1.0)
            val maxNet = rawList.maxOfOrNull { it.wifiRx + it.wifiTx + it.mobileRx + it.mobileTx }?.coerceAtLeast(1L) ?: 1L
            val maxFg = rawList.maxOfOrNull { it.foregroundTimeMs }?.coerceAtLeast(1L) ?: 1L
            val maxStorage = rawList.maxOfOrNull { it.appBytes + it.dataBytes + it.cacheBytes }?.coerceAtLeast(1L) ?: 1L

            rawList.map { raw ->
                val batteryShare = ((raw.energyWeight / totalEnergyWeight) * 100.0).toFloat().coerceIn(0f, 100f)
                val netNorm = (raw.wifiRx + raw.wifiTx + raw.mobileRx + raw.mobileTx).toFloat() / maxNet.toFloat()
                val fgNorm = raw.foregroundTimeMs.toFloat() / maxFg.toFloat()
                val storageNorm = (raw.appBytes + raw.dataBytes + raw.cacheBytes).toFloat() / maxStorage.toFloat()

                val compositeScore = if (hasUsageAccess) {
                    ((fgNorm * 45f) + (netNorm * 35f) + (storageNorm * 20f)).coerceIn(0f, 100f)
                } else {
                    ((netNorm * 55f) + (storageNorm * 45f)).coerceIn(0f, 100f)
                }

                AppResourceUsage(
                    packageName = raw.packageName,
                    appName = raw.appName,
                    versionName = raw.versionName,
                    uid = raw.uid,
                    targetSdk = raw.targetSdk,
                    isSystemApp = raw.isSystemApp,
                    foregroundTimeMs = raw.foregroundTimeMs,
                    lastTimeUsedMs = raw.lastTimeUsedMs,
                    mobileRxBytes = raw.mobileRx,
                    mobileTxBytes = raw.mobileTx,
                    wifiRxBytes = raw.wifiRx,
                    wifiTxBytes = raw.wifiTx,
                    appBytes = raw.appBytes,
                    dataBytes = raw.dataBytes,
                    cacheBytes = raw.cacheBytes,
                    estimatedBatteryImpactPercent = batteryShare,
                    resourceScore = compositeScore,
                    hasDetailedStats = hasUsageAccess
                )
            }.sortedByDescending { it.resourceScore }
        }

    @Suppress("DEPRECATION")
    private fun queryNetworkByUid(
        networkType: Int,
        startTime: Long,
        endTime: Long,
        targetMap: MutableMap<Int, Pair<Long, Long>>
    ) {
        runCatching {
            val nsm = context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager
                ?: return
            val stats = nsm.querySummary(networkType, null, startTime, endTime)
            val bucket = NetworkStats.Bucket()
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                val prev = targetMap[bucket.uid]
                val rx = (prev?.first ?: 0L) + bucket.rxBytes.coerceAtLeast(0L)
                val tx = (prev?.second ?: 0L) + bucket.txBytes.coerceAtLeast(0L)
                targetMap[bucket.uid] = rx to tx
            }
            stats.close()
        }
    }
}
