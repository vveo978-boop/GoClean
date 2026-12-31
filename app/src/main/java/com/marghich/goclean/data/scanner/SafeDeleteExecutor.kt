package com.marghich.goclean.data.scanner

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class DeleteOutcome(
    val deletedCount: Int,
    val freedBytes: Long,
    val failedCount: Int
)

class SafeDeleteExecutor(private val context: Context) {

    suspend fun deleteFiles(paths: List<String>): DeleteOutcome = withContext(Dispatchers.IO) {
        var deleted = 0
        var failed = 0
        var freed = 0L

        for (path in paths.distinct()) {
            val file = File(path)
            if (!file.exists()) continue
            val size = if (file.isDirectory) computeSize(file) else file.length()
            val ok = try {
                if (file.isDirectory) file.deleteRecursively() else file.delete()
            } catch (_: Exception) {
                false
            }
            if (ok) {
                deleted++
                freed += size
            } else {
                failed++
            }
        }
        DeleteOutcome(deleted, freed, failed)
    }

    suspend fun deleteMediaUris(uris: List<Uri>, fallbackPaths: List<String> = emptyList()): DeleteOutcome =
        withContext(Dispatchers.IO) {
            var deleted = 0
            var failed = 0
            var freed = 0L

            for (uri in uris.distinct()) {
                val size = queryUriSize(uri)
                val ok = try {
                    context.contentResolver.delete(uri, null, null) > 0
                } catch (_: SecurityException) {
                    false
                } catch (_: Exception) {
                    false
                }
                if (ok) {
                    deleted++
                    freed += size
                } else {
                    failed++
                }
            }

            if (failed > 0 && fallbackPaths.isNotEmpty()) {
                val fileRes = deleteFiles(fallbackPaths)
                deleted += fileRes.deletedCount
                freed += fileRes.freedBytes
                failed = (failed - fileRes.deletedCount).coerceAtLeast(0)
            }

            DeleteOutcome(deleted, freed, failed)
        }

    fun needsMediaDeleteConsent(uris: List<Uri>): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && uris.isNotEmpty()
    }

    fun createMediaDeletePendingIntent(uris: List<Uri>) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && uris.isNotEmpty()) {
            MediaStore.createDeleteRequest(context.contentResolver, uris)
        } else {
            null
        }

    private fun queryUriSize(uri: Uri): Long {
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else 0L
            } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    private fun computeSize(dir: File): Long {
        var total = 0L
        dir.walkTopDown().maxDepth(5).forEach { if (it.isFile) total += it.length() }
        return total
    }
}
