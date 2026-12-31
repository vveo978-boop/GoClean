package com.marghich.goclean.data.scanner

import android.os.Environment
import com.marghich.goclean.domain.model.MessagingCategory
import com.marghich.goclean.domain.model.MessagingMediaItem
import com.marghich.goclean.domain.model.MessagingSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Scans ONLY WhatsApp and Telegram media/cache directories.
 * Personal text chat databases (msgstore*.db, *.sqlite, Backups, Databases) are strictly excluded.
 */
class MessagingMediaScanner {

    private val protectedFolderNames = setOf("databases", "backups", "shared_prefs", "files")

    suspend fun scanMessagingMedia(maxItems: Int = 500): List<MessagingMediaItem> =
        withContext(Dispatchers.IO) {
            val root = Environment.getExternalStorageDirectory()
            if (!root.exists() || !root.canRead()) return@withContext emptyList()

            val results = mutableListOf<MessagingMediaItem>()
            val seenSizes = mutableMapOf<String, Int>()

            val waDirs = listOf(
                File(root, "Android/media/com.whatsapp/WhatsApp/Media"),
                File(root, "Android/media/com.whatsapp.w4b/WhatsApp Business/Media"),
                File(root, "WhatsApp/Media")
            )
            val tgDirs = listOf(
                File(root, "Android/media/org.telegram.messenger/Telegram"),
                File(root, "Android/data/org.telegram.messenger/files/Telegram"),
                File(root, "Telegram")
            )

            waDirs.filter { it.exists() && it.canRead() }.forEach { dir ->
                walkMediaDir(dir, MessagingSource.WHATSAPP, results, seenSizes, maxItems)
            }
            tgDirs.filter { it.exists() && it.canRead() }.forEach { dir ->
                walkMediaDir(dir, MessagingSource.TELEGRAM, results, seenSizes, maxItems)
            }

            results.sortedByDescending { it.sizeBytes }
        }

    private fun walkMediaDir(
        root: File,
        source: MessagingSource,
        out: MutableList<MessagingMediaItem>,
        seenSizes: MutableMap<String, Int>,
        maxItems: Int
    ) {
        val stack = ArrayDeque<File>()
        stack.add(root)
        while (stack.isNotEmpty() && out.size < maxItems) {
            val dir = stack.removeLast()
            val dirLower = dir.name.lowercase()
            if (dirLower in protectedFolderNames) continue

            val children = try {
                dir.listFiles() ?: continue
            } catch (_: Exception) {
                continue
            }

            for (child in children) {
                if (out.size >= maxItems) break
                if (child.isDirectory) {
                    val lower = child.name.lowercase()
                    if (lower !in protectedFolderNames) {
                        stack.add(child)
                    }
                } else {
                    val lowerName = child.name.lowercase()
                    if (lowerName == ".nomedia" || lowerName.endsWith(".db") ||
                        lowerName.endsWith(".crypt14") || lowerName.endsWith(".crypt15")
                    ) {
                        continue
                    }
                    val size = child.length()
                    if (size <= 0L) continue
                    val category = classifyCategory(child.parent ?: "", lowerName)
                    val dupKey = "${source.name}_${category.name}_$size"
                    val seenCount = (seenSizes[dupKey] ?: 0) + 1
                    seenSizes[dupKey] = seenCount

                    out.add(
                        MessagingMediaItem(
                            path = child.absolutePath,
                            name = child.name,
                            sizeBytes = size,
                            lastModified = child.lastModified(),
                            source = source,
                            category = category,
                            isDuplicate = seenCount > 1,
                            isSelected = category == MessagingCategory.CACHE || seenCount > 1
                        )
                    )
                }
            }
        }
    }

    private fun classifyCategory(parentPath: String, fileName: String): MessagingCategory {
        val p = parentPath.lowercase()
        return when {
            p.contains("cache") || p.contains(".statuses") || fileName.endsWith(".tmp") ->
                MessagingCategory.CACHE
            p.contains("sticker") || fileName.endsWith(".webp") ->
                MessagingCategory.STICKERS
            p.contains("voice") || p.contains("audio") || fileName.endsWith(".opus") ||
                fileName.endsWith(".ogg") || fileName.endsWith(".m4a") || fileName.endsWith(".mp3") ->
                MessagingCategory.VOICE_NOTES
            p.contains("video") || fileName.endsWith(".mp4") || fileName.endsWith(".mkv") ->
                MessagingCategory.VIDEOS
            p.contains("image") || fileName.endsWith(".jpg") || fileName.endsWith(".jpeg") ||
                fileName.endsWith(".png") ->
                MessagingCategory.IMAGES
            else -> MessagingCategory.DOCUMENTS
        }
    }
}
