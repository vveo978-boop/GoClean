package com.marghich.goclean.data.scanner

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import com.marghich.goclean.domain.model.DuplicateGroup
import com.marghich.goclean.domain.model.MediaIssueType
import com.marghich.goclean.domain.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import kotlin.math.abs

class DuplicatePhotoScanner(private val context: Context) {

    data class PhotoScanResult(
        val duplicateGroups: List<DuplicateGroup>,
        val blurryPhotos: List<MediaItem>,
        val swipeDeckItems: List<MediaItem>
    )

    suspend fun scanPhotos(maxItems: Int = 220): PhotoScanResult = withContext(Dispatchers.IO) {
        val allPhotos = queryMediaImages(maxItems)
        if (allPhotos.isEmpty()) {
            return@withContext PhotoScanResult(emptyList(), emptyList(), emptyList())
        }

        val groups = mutableListOf<DuplicateGroup>()

        // 1. Exact duplicate detection via fast size bucket + SHA-256 content hash
        val sizeBuckets = allPhotos.groupBy { it.sizeBytes }.filter { it.value.size >= 2 && it.key > 0L }
        val hashMap = mutableMapOf<String, MutableList<MediaItem>>()
        for ((_, candidates) in sizeBuckets) {
            for (item in candidates) {
                val hash = computeFastHash(item.uri) ?: continue
                hashMap.getOrPut(hash) { mutableListOf() }.add(
                    item.copy(issueType = MediaIssueType.DUPLICATE, contentHash = hash)
                )
            }
        }
        val duplicateIds = mutableSetOf<Long>()
        hashMap.filter { it.value.size >= 2 }.forEach { (hash, list) ->
            val marked = list.mapIndexed { idx, media ->
                if (idx > 0) duplicateIds.add(media.id)
                media.copy(isSelected = idx > 0)
            }
            groups.add(
                DuplicateGroup(
                    groupId = "dup_${hash.take(10)}",
                    titleAr = "صور متطابقة (${marked.size})",
                    issueType = MediaIssueType.DUPLICATE,
                    items = marked
                )
            )
        }

        // 2. Burst photo detection (taken within 2 seconds with similar aspect ratio)
        val nonDup = allPhotos.filter { it.id !in duplicateIds }.sortedBy { it.dateModifiedSec }
        val burstCluster = mutableListOf<MediaItem>()
        var burstIndex = 0
        for (item in nonDup) {
            if (burstCluster.isEmpty()) {
                burstCluster.add(item)
            } else {
                val prev = burstCluster.last()
                val closeInTime = abs(item.dateModifiedSec - prev.dateModifiedSec) <= 2L
                val sameDimensions = item.width > 0 && item.width == prev.width && item.height == prev.height
                if (closeInTime && sameDimensions) {
                    burstCluster.add(item)
                } else {
                    if (burstCluster.size >= 3) {
                        val marked = burstCluster.mapIndexed { idx, m ->
                            m.copy(issueType = MediaIssueType.BURST, isSelected = idx > 0)
                        }
                        groups.add(
                            DuplicateGroup(
                                groupId = "burst_${burstIndex++}",
                                titleAr = "لقطات متتابعة (${marked.size})",
                                issueType = MediaIssueType.BURST,
                                items = marked
                            )
                        )
                    }
                    burstCluster.clear()
                    burstCluster.add(item)
                }
            }
        }
        if (burstCluster.size >= 3) {
            val marked = burstCluster.mapIndexed { idx, m ->
                m.copy(issueType = MediaIssueType.BURST, isSelected = idx > 0)
            }
            groups.add(
                DuplicateGroup(
                    groupId = "burst_${burstIndex}",
                    titleAr = "لقطات متتابعة (${marked.size})",
                    issueType = MediaIssueType.BURST,
                    items = marked
                )
            )
        }

        // 3. Blurry image detection using Laplacian variance on downsampled grayscale bitmap
        val blurry = mutableListOf<MediaItem>()
        for (item in allPhotos.take(80)) {
            if (item.id in duplicateIds) continue
            val variance = computeBlurVariance(item.uri) ?: continue
            if (variance < 65.0) {
                blurry.add(
                    item.copy(
                        issueType = MediaIssueType.BLURRY,
                        blurScore = variance,
                        isSelected = true
                    )
                )
            }
        }

        if (blurry.isNotEmpty()) {
            groups.add(
                DuplicateGroup(
                    groupId = "blurry_all",
                    titleAr = "صور مموهة أو غير واضحة (${blurry.size})",
                    issueType = MediaIssueType.BLURRY,
                    items = blurry
                )
            )
        }

        // Build swipe deck prioritizing flagged items, then recent photos for quick sorting
        val prioritized = mutableListOf<MediaItem>()
        val usedIds = mutableSetOf<Long>()
        groups.flatMap { it.items.drop(if (it.issueType == MediaIssueType.BLURRY) 0 else 1) }
            .forEach {
                if (usedIds.add(it.id)) prioritized.add(it)
            }
        allPhotos.take(40).forEach {
            if (usedIds.add(it.id)) prioritized.add(it.copy(issueType = MediaIssueType.GENERAL))
        }

        PhotoScanResult(
            duplicateGroups = groups,
            blurryPhotos = blurry,
            swipeDeckItems = prioritized.take(50)
        )
    }

    private fun queryMediaImages(limit: Int): List<MediaItem> {
        val list = mutableListOf<MediaItem>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.DATE_MODIFIED,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.DATA
        )
        try {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_MODIFIED)
                val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                val dataCol = cursor.getColumnIndex(MediaStore.Images.Media.DATA)

                while (cursor.moveToNext() && list.size < limit) {
                    val id = cursor.getLong(idCol)
                    val size = cursor.getLong(sizeCol)
                    if (size <= 0L) continue
                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    list.add(
                        MediaItem(
                            id = id,
                            uri = uri,
                            path = if (dataCol >= 0) cursor.getString(dataCol) ?: "" else "",
                            displayName = cursor.getString(nameCol) ?: "IMG_$id.jpg",
                            sizeBytes = size,
                            dateModifiedSec = cursor.getLong(dateCol),
                            width = cursor.getInt(widthCol),
                            height = cursor.getInt(heightCol),
                            mimeType = cursor.getString(mimeCol) ?: "image/jpeg"
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // Permission not granted yet
        }
        return list
    }

    private fun computeFastHash(uri: Uri): String? {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArray(16 * 1024)
                var totalRead = 0
                val maxSample = 128 * 1024
                while (totalRead < maxSample) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                    totalRead += read
                }
            } ?: return null
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            null
        }
    }

    private fun computeBlurVariance(uri: Uri): Double? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            if (maxDim <= 0) return null
            var sample = 1
            while (maxDim / sample > 160) sample *= 2

            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null

            val w = bitmap.width
            val h = bitmap.height
            if (w < 8 || h < 8) {
                bitmap.recycle()
                return null
            }
            val gray = IntArray(w * h)
            val pixels = IntArray(w * h)
            bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
            bitmap.recycle()

            for (i in pixels.indices) {
                val p = pixels[i]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                gray[i] = (0.299 * r + 0.587 * g + 0.114 * b).toInt()
            }

            var sum = 0.0
            var sumSq = 0.0
            var count = 0
            for (y in 1 until h - 1) {
                val row = y * w
                for (x in 1 until w - 1) {
                    val lap = (
                        gray[row + x - 1] +
                            gray[row + x + 1] +
                            gray[row - w + x] +
                            gray[row + w + x] -
                            4 * gray[row + x]
                        ).toDouble()
                    sum += lap
                    sumSq += lap * lap
                    count++
                }
            }
            if (count == 0) return null
            val mean = sum / count
            (sumSq / count) - (mean * mean)
        } catch (_: Exception) {
            null
        }
    }
}
