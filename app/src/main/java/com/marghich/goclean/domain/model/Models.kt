package com.marghich.goclean.domain.model

import android.net.Uri
import java.util.Locale

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> String.format(Locale.US, "%.1f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}

enum class RiskLevel(val labelAr: String) {
    HIGH("مشبوه"),
    MEDIUM("منخفض المخاطر"),
    SAFE("آمن")
}

data class StorageOverview(
    val totalBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val cleanableBytes: Long = 0L,
    val usedPercent: Int = 0
)

data class RamOverview(
    val totalBytes: Long = 0L,
    val availableBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val usedPercent: Int = 0,
    val runningProcessCount: Int = 0
)

data class RogueLauncherItem(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean,
    val isDefaultLauncher: Boolean,
    val hasHiddenIcon: Boolean,
    val installerPackage: String?,
    val riskyPermissions: List<String>,
    val riskLevel: RiskLevel,
    val reasonAr: String
)

data class AppPermissionAuditItem(
    val packageName: String,
    val appName: String,
    val installerSource: String,
    val isSideloaded: Boolean,
    val dangerousPermissions: List<String>,
    val permissionLabelsAr: List<String>,
    val riskLevel: RiskLevel,
    val sizeBytes: Long
)

data class SuspiciousFileItem(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val lastModified: Long,
    val reasonAr: String,
    val riskLevel: RiskLevel,
    val isSelected: Boolean = true
)

data class BackgroundAppItem(
    val packageName: String,
    val appName: String,
    val estimatedRamMb: Long,
    val isSelected: Boolean = true
)

data class SecurityScanReport(
    val isScanning: Boolean = false,
    val lastScanTimestamp: Long = 0L,
    val rogueLaunchers: List<RogueLauncherItem> = emptyList(),
    val riskyPermissionApps: List<AppPermissionAuditItem> = emptyList(),
    val suspiciousFiles: List<SuspiciousFileItem> = emptyList(),
    val backgroundApps: List<BackgroundAppItem> = emptyList(),
    val scannedPackagesCount: Int = 0,
    val scannedFilesCount: Int = 0
) {
    val totalThreatCount: Int
        get() = rogueLaunchers.count { it.riskLevel == RiskLevel.HIGH } +
            suspiciousFiles.count { it.riskLevel == RiskLevel.HIGH }

    val hasWarnings: Boolean
        get() = totalThreatCount > 0 || riskyPermissionApps.any { it.riskLevel == RiskLevel.HIGH }
}

enum class MediaIssueType(val labelAr: String) {
    DUPLICATE("صورة مكررة"),
    BURST("صورة متتابعة"),
    BLURRY("صورة مموهة"),
    SCREENSHOT("لقطة شاشة"),
    WHATSAPP("وسائط واتساب"),
    TELEGRAM("وسائط تيليغرام"),
    GENERAL("صورة للمراجعة")
}

data class MediaItem(
    val id: Long,
    val uri: Uri,
    val path: String,
    val displayName: String,
    val sizeBytes: Long,
    val dateModifiedSec: Long,
    val width: Int = 0,
    val height: Int = 0,
    val mimeType: String = "image/jpeg",
    val issueType: MediaIssueType = MediaIssueType.GENERAL,
    val blurScore: Double = 0.0,
    val contentHash: String = "",
    val isSelected: Boolean = false
)

data class DuplicateGroup(
    val groupId: String,
    val titleAr: String,
    val issueType: MediaIssueType,
    val items: List<MediaItem>
) {
    val reclaimableBytes: Long
        get() = items.drop(1).sumOf { it.sizeBytes }
}

data class UnusedAppItem(
    val packageName: String,
    val appName: String,
    val sizeBytes: Long,
    val lastUsedMillis: Long,
    val daysUnused: Int,
    val isSelected: Boolean = false
)

enum class MessagingSource(val labelAr: String) {
    WHATSAPP("واتساب"),
    TELEGRAM("تيليغرام")
}

enum class MessagingCategory(val labelAr: String) {
    IMAGES("صور"),
    VIDEOS("فيديوهات"),
    VOICE_NOTES("رسائل صوتية"),
    STICKERS("ملصقات"),
    DOCUMENTS("ملفات"),
    CACHE("ذاكرة مؤقتة")
}

data class MessagingMediaItem(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val lastModified: Long,
    val source: MessagingSource,
    val category: MessagingCategory,
    val isDuplicate: Boolean = false,
    val isSelected: Boolean = true
)

data class ApkGhostItem(
    val path: String,
    val name: String,
    val packageName: String?,
    val versionName: String?,
    val sizeBytes: Long,
    val lastModified: Long,
    val isInstalled: Boolean,
    val isSelected: Boolean = true
)

data class EmptyFolderItem(
    val path: String,
    val name: String,
    val isSelected: Boolean = true
)

enum class VideoCompressionPreset(
    val labelAr: String,
    val maxDimension: Int,
    val bitrateBps: Int,
    val estimatedRatio: Float
) {
    HIGH("جودة عالية (720p)", 1280, 2_200_000, 0.58f),
    BALANCED("متوازنة (480p)", 854, 1_100_000, 0.36f),
    MAX("أقصى ضغط (360p)", 640, 650_000, 0.22f)
}

data class VideoItem(
    val id: Long,
    val uri: Uri,
    val path: String,
    val displayName: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val dateModifiedSec: Long
)

data class VideoCompressionResult(
    val sourceVideo: VideoItem,
    val outputPath: String,
    val originalBytes: Long,
    val compressedBytes: Long,
    val preset: VideoCompressionPreset
) {
    val savedBytes: Long get() = (originalBytes - compressedBytes).coerceAtLeast(0L)
    val savedPercent: Int
        get() = if (originalBytes > 0L) ((savedBytes * 100L) / originalBytes).toInt() else 0
}

data class SafeDeleteRequest(
    val titleAr: String,
    val descriptionAr: String,
    val filePaths: List<String> = emptyList(),
    val mediaUris: List<Uri> = emptyList(),
    val totalBytes: Long = 0L,
    val itemCount: Int = 0,
    val tag: String = "generic"
)

data class PermissionStatus(
    val hasAllFilesAccess: Boolean = false,
    val hasMediaAccess: Boolean = false,
    val hasUsageStatsAccess: Boolean = false
)

enum class SwipeDecision {
    KEEP,
    DELETE
}

data class SwipeHistoryEntry(
    val item: MediaItem,
    val decision: SwipeDecision
)

data class SwipeSessionSummary(
    val keptCount: Int,
    val deletedCount: Int,
    val pendingDeleteBytes: Long
)
