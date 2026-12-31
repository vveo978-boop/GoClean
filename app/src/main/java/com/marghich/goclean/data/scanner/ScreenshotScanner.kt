package com.marghich.goclean.data.scanner

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.marghich.goclean.domain.model.MediaIssueType
import com.marghich.goclean.domain.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class ScreenshotScanner(private val context: Context) {

    suspend fun scanScreenshots(olderThanDays: Int = 7): List<MediaItem> =
        withContext(Dispatchers.IO) {
            val cutoffSec = (System.currentTimeMillis() - TimeUnit.DAYS.toMillis(olderThanDays.toLong())) / 1000L
            val results = mutableListOf<MediaItem>()

            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.DATE_MODIFIED,
                MediaStore.Images.Media.WIDTH,
                MediaStore.Images.Media.HEIGHT,
                MediaStore.Images.Media.MIME_TYPE,
                MediaStore.Images.Media.DATA,
                MediaStore.Images.Media.RELATIVE_PATH
            )

            try {
                context.contentResolver.query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${MediaStore.Images.Media.DATE_MODIFIED} ASC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                    val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_MODIFIED)
                    val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                    val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
                    val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                    val dataCol = cursor.getColumnIndex(MediaStore.Images.Media.DATA)
                    val relCol = cursor.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH)

                    while (cursor.moveToNext()) {
                        val name = cursor.getString(nameCol) ?: ""
                        val data = if (dataCol >= 0) cursor.getString(dataCol) ?: "" else ""
                        val rel = if (relCol >= 0) cursor.getString(relCol) ?: "" else ""
                        val dateSec = cursor.getLong(dateCol)

                        val isScreenshot = name.contains("screenshot", ignoreCase = true) ||
                            data.contains("Screenshots", ignoreCase = true) ||
                            rel.contains("Screenshots", ignoreCase = true) ||
                            name.startsWith("Screenshot", ignoreCase = true) ||
                            name.startsWith("لقطة", ignoreCase = true)

                        if (!isScreenshot) continue
                        if (olderThanDays > 0 && dateSec > cutoffSec) continue

                        val id = cursor.getLong(idCol)
                        val size = cursor.getLong(sizeCol)
                        if (size <= 0L) continue
                        val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)

                        results.add(
                            MediaItem(
                                id = id,
                                uri = uri,
                                path = data,
                                displayName = name,
                                sizeBytes = size,
                                dateModifiedSec = dateSec,
                                width = cursor.getInt(widthCol),
                                height = cursor.getInt(heightCol),
                                mimeType = cursor.getString(mimeCol) ?: "image/png",
                                issueType = MediaIssueType.SCREENSHOT,
                                isSelected = dateSec <= cutoffSec
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                // Permission not granted yet
            }
            results.sortedBy { it.dateModifiedSec }
        }
}
