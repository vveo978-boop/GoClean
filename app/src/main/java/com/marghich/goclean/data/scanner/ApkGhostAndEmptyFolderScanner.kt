package com.marghich.goclean.data.scanner

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import com.marghich.goclean.domain.model.ApkGhostItem
import com.marghich.goclean.domain.model.EmptyFolderItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class ApkGhostAndEmptyFolderScanner(private val context: Context) {

    private val protectedDirs = setOf(
        "dcim", "pictures", "music", "movies", "documents", "download",
        "alarms", "notifications", "ringtones", "podcasts", "audiobooks",
        "android", "data", "obb", "media"
    )

    suspend fun scanApkGhosts(): List<ApkGhostItem> = withContext(Dispatchers.IO) {
        val root = Environment.getExternalStorageDirectory()
        if (!root.exists() || !root.canRead()) return@withContext emptyList()

        val pm = context.packageManager
        val installedPkgs = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(0)
            }.map { it.packageName }.toSet()
        } catch (_: Exception) {
            emptySet()
        }

        val results = mutableListOf<ApkGhostItem>()
        val scanRoots = listOf(
            File(root, "Download"),
            File(root, "Documents"),
            File(root, "Bluetooth"),
            File(root, "Android/media")
        ).filter { it.exists() && it.canRead() }

        val stack = ArrayDeque<Pair<File, Int>>()
        scanRoots.forEach { stack.add(it to 0) }
        var visited = 0

        while (stack.isNotEmpty() && visited < 1500) {
            val (dir, depth) = stack.removeLast()
            if (depth > 4) continue
            val children = try {
                dir.listFiles() ?: continue
            } catch (_: Exception) {
                continue
            }
            for (child in children) {
                if (visited++ > 1500) break
                if (child.isDirectory) {
                    stack.add(child to depth + 1)
                } else if (child.extension.equals("apk", ignoreCase = true)) {
                    val archiveInfo = try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pm.getPackageArchiveInfo(
                                child.absolutePath,
                                PackageManager.PackageInfoFlags.of(0)
                            )
                        } else {
                            @Suppress("DEPRECATION")
                            pm.getPackageArchiveInfo(child.absolutePath, 0)
                        }
                    } catch (_: Exception) {
                        null
                    }
                    val pkgName = archiveInfo?.packageName
                    val isInstalled = pkgName != null && pkgName in installedPkgs
                    results.add(
                        ApkGhostItem(
                            path = child.absolutePath,
                            name = child.name,
                            packageName = pkgName,
                            versionName = archiveInfo?.versionName,
                            sizeBytes = child.length(),
                            lastModified = child.lastModified(),
                            isInstalled = isInstalled,
                            isSelected = true
                        )
                    )
                }
            }
        }
        results.sortedByDescending { it.sizeBytes }
    }

    suspend fun scanEmptyFolders(): List<EmptyFolderItem> = withContext(Dispatchers.IO) {
        val root = Environment.getExternalStorageDirectory()
        if (!root.exists() || !root.canRead()) return@withContext emptyList()

        val emptyFolders = mutableListOf<EmptyFolderItem>()
        var visited = 0

        fun walk(dir: File, depth: Int) {
            if (depth > 4 || visited >= 1200) return
            val children = try {
                dir.listFiles() ?: return
            } catch (_: Exception) {
                return
            }
            visited++
            val nameLower = dir.name.lowercase()
            if (children.isEmpty() && depth >= 1 && nameLower !in protectedDirs && dir != root) {
                emptyFolders.add(
                    EmptyFolderItem(
                        path = dir.absolutePath,
                        name = dir.relativeToOrSelf(root).path
                    )
                )
                return
            }
            for (child in children) {
                if (child.isDirectory && !child.name.equals("Android", ignoreCase = true)) {
                    walk(child, depth + 1)
                }
            }
        }

        walk(root, 0)
        emptyFolders.sortedBy { it.name }.take(250)
    }
}
