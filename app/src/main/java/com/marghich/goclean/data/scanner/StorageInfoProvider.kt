package com.marghich.goclean.data.scanner

import android.app.ActivityManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import com.marghich.goclean.domain.model.RamOverview
import com.marghich.goclean.domain.model.StorageOverview

class StorageInfoProvider(private val context: Context) {

    fun getStorageOverview(cleanableBytes: Long = 0L): StorageOverview {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes.coerceAtLeast(1L)
            val free = stat.availableBytes.coerceIn(0L, total)
            val used = (total - free).coerceAtLeast(0L)
            val percent = ((used.toDouble() / total.toDouble()) * 100.0).toInt().coerceIn(0, 100)
            StorageOverview(
                totalBytes = total,
                usedBytes = used,
                freeBytes = free,
                cleanableBytes = cleanableBytes,
                usedPercent = percent
            )
        } catch (_: Exception) {
            StorageOverview()
        }
    }

    fun getRamOverview(): RamOverview {
        return try {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memoryInfo = ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(memoryInfo)
            val total = memoryInfo.totalMem.coerceAtLeast(1L)
            val avail = memoryInfo.availMem.coerceIn(0L, total)
            val used = (total - avail).coerceAtLeast(0L)
            val percent = ((used.toDouble() / total.toDouble()) * 100.0).toInt().coerceIn(0, 100)
            val runningCount = try {
                activityManager.runningAppProcesses?.size ?: 0
            } catch (_: Exception) {
                0
            }
            RamOverview(
                totalBytes = total,
                availableBytes = avail,
                usedBytes = used,
                usedPercent = percent,
                runningProcessCount = runningCount
            )
        } catch (_: Exception) {
            RamOverview()
        }
    }
}
