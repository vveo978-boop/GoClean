package com.marghich.goclean.data.scanner

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.storage.StorageManager
import com.marghich.goclean.domain.model.UnusedAppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

class UnusedAppsScanner(private val context: Context) {

    fun hasUsageStatsPermission(): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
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
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    suspend fun scanUnusedApps(minDays: Int = 30): List<UnusedAppItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val now = System.currentTimeMillis()
        val usageMap = mutableMapOf<String, Long>()

        if (hasUsageStatsPermission()) {
            try {
                val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
                val startTime = now - TimeUnit.DAYS.toMillis(365)
                val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_YEARLY, startTime, now)
                stats?.forEach { s ->
                    val prev = usageMap[s.packageName] ?: 0L
                    if (s.lastTimeUsed > prev) {
                        usageMap[s.packageName] = s.lastTimeUsed
                    }
                }
            } catch (_: Exception) {
                // Ignore query errors
            }
        }

        val packages = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(0)
            }
        } catch (_: Exception) {
            emptyList()
        }

        val storageStatsManager = try {
            context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
        } catch (_: Exception) {
            null
        }

        val results = mutableListOf<UnusedAppItem>()
        for (pkgInfo in packages) {
            val appInfo = pkgInfo.applicationInfo ?: continue
            val pkg = pkgInfo.packageName
            if (pkg == context.packageName) continue
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (isSystem) continue

            val lastUsed = usageMap[pkg] ?: pkgInfo.lastUpdateTime.takeIf { it > 0L } ?: pkgInfo.firstInstallTime
            val daysUnused = if (lastUsed > 0L && lastUsed < now) {
                TimeUnit.MILLISECONDS.toDays(now - lastUsed).toInt()
            } else {
                0
            }

            if (daysUnused >= minDays || !hasUsageStatsPermission()) {
                val sizeBytes = queryAppSize(storageStatsManager, appInfo)
                results.add(
                    UnusedAppItem(
                        packageName = pkg,
                        appName = pm.getApplicationLabel(appInfo).toString(),
                        sizeBytes = sizeBytes,
                        lastUsedMillis = lastUsed,
                        daysUnused = daysUnused
                    )
                )
            }
        }

        results.sortedWith(
            compareByDescending<UnusedAppItem> { it.daysUnused }
                .thenByDescending { it.sizeBytes }
        )
    }

    private fun queryAppSize(manager: StorageStatsManager?, appInfo: ApplicationInfo): Long {
        if (manager != null && hasUsageStatsPermission()) {
            try {
                val stats = manager.queryStatsForUid(StorageManager.UUID_DEFAULT, appInfo.uid)
                val total = stats.appBytes + stats.dataBytes + stats.cacheBytes
                if (total > 0L) return total
            } catch (_: Exception) {
                // Fallback below
            }
        }
        return try {
            File(appInfo.sourceDir).length()
        } catch (_: Exception) {
            0L
        }
    }
}
