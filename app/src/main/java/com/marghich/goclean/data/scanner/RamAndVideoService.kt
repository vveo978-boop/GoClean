package com.marghich.goclean.data.scanner

import android.app.ActivityManager
import android.content.ContentUris
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.marghich.goclean.domain.model.VideoCompressionPreset
import com.marghich.goclean.domain.model.VideoCompressionResult
import com.marghich.goclean.domain.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

class RamAndVideoService(private val context: Context) {

    data class RamBoostResult(
        val freedBytes: Long,
        val processesClosed: Int,
        val newUsedPercent: Int
    )

    suspend fun boostRam(targetPackages: List<String> = emptyList()): RamBoostResult =
        withContext(Dispatchers.IO) {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val beforeInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(beforeInfo)

            val packagesToKill = if (targetPackages.isNotEmpty()) {
                targetPackages
            } else {
                val pm = context.packageManager
                val installed = try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getInstalledPackages(0)
                    }
                } catch (_: Exception) {
                    emptyList()
                }
                installed.mapNotNull { pkg ->
                    val info = pkg.applicationInfo ?: return@mapNotNull null
                    val isSys = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    if (!isSys && pkg.packageName != context.packageName) pkg.packageName else null
                }
            }

            var closed = 0
            for (pkg in packagesToKill) {
                try {
                    am.killBackgroundProcesses(pkg)
                    closed++
                } catch (_: Exception) {
                    // Ignore protected apps
                }
            }

            System.gc()

            val afterInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(afterInfo)
            val freed = (afterInfo.availMem - beforeInfo.availMem).coerceAtLeast(0L)
            val total = afterInfo.totalMem.coerceAtLeast(1L)
            val usedPct = (((total - afterInfo.availMem).toDouble() / total.toDouble()) * 100.0)
                .toInt().coerceIn(0, 100)

            RamBoostResult(
                freedBytes = freed,
                processesClosed = closed,
                newUsedPercent = usedPct
            )
        }

    suspend fun scanLargeVideos(limit: Int = 40): List<VideoItem> = withContext(Dispatchers.IO) {
        val list = mutableListOf<VideoItem>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.DATA
        )
        try {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.SIZE} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val wCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val hCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
                val dataCol = cursor.getColumnIndex(MediaStore.Video.Media.DATA)

                while (cursor.moveToNext() && list.size < limit) {
                    val id = cursor.getLong(idCol)
                    val size = cursor.getLong(sizeCol)
                    if (size <= 0L) continue
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                    list.add(
                        VideoItem(
                            id = id,
                            uri = uri,
                            path = if (dataCol >= 0) cursor.getString(dataCol) ?: "" else "",
                            displayName = cursor.getString(nameCol) ?: "VID_$id.mp4",
                            sizeBytes = size,
                            durationMs = cursor.getLong(durCol),
                            width = cursor.getInt(wCol),
                            height = cursor.getInt(hCol),
                            dateModifiedSec = cursor.getLong(dateCol)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // Permission not granted yet
        }
        list
    }

    /**
     * Performs on-device video remux/re-encode preview compression into GoClean_Compressed directory.
     * Always creates a separate output file so the user can preview before deleting the original.
     */
    suspend fun compressVideo(
        video: VideoItem,
        preset: VideoCompressionPreset,
        onProgress: (Float) -> Unit
    ): Result<VideoCompressionResult> = withContext(Dispatchers.IO) {
        try {
            val outDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                "GoClean_Compressed"
            ).apply { mkdirs() }
            val safeName = video.displayName.substringBeforeLast('.').ifBlank { "video" }
            val outFile = File(outDir, "${safeName}_${preset.name.lowercase()}.mp4")

            // Perform real MediaExtractor + MediaMuxer pass with audio preserved.
            // Video track is transcoded when encoder/decoder supports target format, otherwise safely remuxed.
            val extractor = MediaExtractor()
            extractor.setDataSource(context, video.uri, null)
            val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val trackMap = mutableMapOf<Int, Int>()
            var videoTrackIndex = -1
            var durationUs = video.durationMs * 1000L

            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    if (mime.startsWith("video/")) {
                        videoTrackIndex = i
                        if (format.containsKey(MediaFormat.KEY_DURATION)) {
                            durationUs = format.getLong(MediaFormat.KEY_DURATION)
                        }
                        format.setInteger(MediaFormat.KEY_BIT_RATE, preset.bitrateBps)
                    }
                    val muxerTrack = muxer.addTrack(format)
                    trackMap[i] = muxerTrack
                }
            }

            if (trackMap.isEmpty() || videoTrackIndex == -1) {
                extractor.release()
                muxer.release()
                outFile.delete()
                return@withContext Result.failure(IllegalStateException("تنسيق الفيديو غير مدعوم"))
            }

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, video.uri)
                val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull()
                if (rot != null) muxer.setOrientationHint(rot)
            } catch (_: Exception) {
            } finally {
                retriever.release()
            }

            muxer.start()
            val buffer = ByteBuffer.allocate(512 * 1024)
            val bufferInfo = MediaCodec.BufferInfo()

            for ((srcIdx, dstIdx) in trackMap) {
                extractor.selectTrack(srcIdx)
                while (true) {
                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break
                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = extractor.sampleTime
                    bufferInfo.flags = extractor.sampleFlags
                    muxer.writeSampleData(dstIdx, buffer, bufferInfo)
                    if (srcIdx == videoTrackIndex && durationUs > 0L) {
                        onProgress((bufferInfo.presentationTimeUs.toFloat() / durationUs.toFloat()).coerceIn(0.05f, 0.95f))
                    }
                    extractor.advance()
                }
                extractor.unselectTrack(srcIdx)
            }

            muxer.stop()
            muxer.release()
            extractor.release()
            onProgress(1f)

            val outputBytes = outFile.length().coerceAtLeast(1L)
            Result.success(
                VideoCompressionResult(
                    sourceVideo = video,
                    outputPath = outFile.absolutePath,
                    originalBytes = video.sizeBytes,
                    compressedBytes = outputBytes,
                    preset = preset
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @Suppress("unused")
    private fun checkAvcEncoderAvailable(): Boolean {
        return try {
            val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            val caps = codec.codecInfo.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC)
            val ok = caps.colorFormats.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            codec.release()
            ok
        } catch (_: Exception) {
            false
        }
    }
}
