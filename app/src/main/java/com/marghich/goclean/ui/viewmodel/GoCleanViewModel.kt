package com.marghich.goclean.ui.viewmodel

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.marghich.goclean.data.scanner.ApkGhostAndEmptyFolderScanner
import com.marghich.goclean.data.scanner.DuplicatePhotoScanner
import com.marghich.goclean.data.scanner.MessagingMediaScanner
import com.marghich.goclean.data.scanner.RamAndVideoService
import com.marghich.goclean.data.scanner.SafeDeleteExecutor
import com.marghich.goclean.data.scanner.ScreenshotScanner
import com.marghich.goclean.data.scanner.SecurityScannerService
import com.marghich.goclean.data.scanner.StorageInfoProvider
import com.marghich.goclean.data.scanner.UnusedAppsScanner
import com.marghich.goclean.domain.model.ApkGhostItem
import com.marghich.goclean.domain.model.DuplicateGroup
import com.marghich.goclean.domain.model.EmptyFolderItem
import com.marghich.goclean.domain.model.MediaItem
import com.marghich.goclean.domain.model.MessagingMediaItem
import com.marghich.goclean.domain.model.MessagingSource
import com.marghich.goclean.domain.model.PermissionStatus
import com.marghich.goclean.domain.model.RamOverview
import com.marghich.goclean.domain.model.SafeDeleteRequest
import com.marghich.goclean.domain.model.SecurityScanReport
import com.marghich.goclean.domain.model.StorageOverview
import com.marghich.goclean.domain.model.SwipeDecision
import com.marghich.goclean.domain.model.SwipeHistoryEntry
import com.marghich.goclean.domain.model.SwipeSessionSummary
import com.marghich.goclean.domain.model.UnusedAppItem
import com.marghich.goclean.domain.model.VideoCompressionPreset
import com.marghich.goclean.domain.model.VideoCompressionResult
import com.marghich.goclean.domain.model.VideoItem
import com.marghich.goclean.domain.model.formatBytes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PermissionRationaleType {
    ALL_FILES,
    USAGE_STATS,
    MEDIA
}

data class GoCleanUiState(
    val storageOverview: StorageOverview = StorageOverview(),
    val ramOverview: RamOverview = RamOverview(),
    val permissions: PermissionStatus = PermissionStatus(),
    val isSmartCleaning: Boolean = false,
    val smartCleanProgress: Float = 0f,
    val smartCleanStatusAr: String = "",
    val lastFreedMessageAr: String? = null,

    // Security Scanner
    val securityReport: SecurityScanReport = SecurityScanReport(),

    // Duplicate & Blurry Photos
    val isScanningPhotos: Boolean = false,
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val blurryPhotos: List<MediaItem> = emptyList(),

    // Swipe-to-Clean
    val swipeQueue: List<MediaItem> = emptyList(),
    val swipeHistory: List<SwipeHistoryEntry> = emptyList(),
    val swipePendingDelete: List<MediaItem> = emptyList(),
    val showSwipeSummary: Boolean = false,

    // Advanced Quick Toggles (Screen 3)
    val autoCleanWhatsAppEnabled: Boolean = true,
    val autoCleanScreenshotsEnabled: Boolean = true,
    val autoCleanEmptyFoldersEnabled: Boolean = false,
    val ramBoostToggleEnabled: Boolean = false,

    // Unused Apps
    val isScanningUnusedApps: Boolean = false,
    val unusedDaysFilter: Int = 30,
    val unusedApps: List<UnusedAppItem> = emptyList(),

    // Messaging Media
    val isScanningMessaging: Boolean = false,
    val messagingSourceFilter: MessagingSource = MessagingSource.WHATSAPP,
    val messagingMedia: List<MessagingMediaItem> = emptyList(),

    // Screenshots
    val isScanningScreenshots: Boolean = false,
    val screenshotDaysFilter: Int = 30,
    val screenshots: List<MediaItem> = emptyList(),

    // APK Ghost & Empty Folders
    val isScanningApks: Boolean = false,
    val apkGhosts: List<ApkGhostItem> = emptyList(),
    val isScanningEmptyFolders: Boolean = false,
    val emptyFolders: List<EmptyFolderItem> = emptyList(),

    // RAM & Video Compressor
    val isBoostingRam: Boolean = false,
    val lastRamBoostMessageAr: String? = null,
    val isScanningVideos: Boolean = false,
    val videos: List<VideoItem> = emptyList(),
    val isCompressingVideo: Boolean = false,
    val videoCompressionProgress: Float = 0f,
    val videoCompressionResult: VideoCompressionResult? = null,

    // Safety confirmation & rationale dialogs
    val pendingSafeDelete: SafeDeleteRequest? = null,
    val pendingPermissionRationale: PermissionRationaleType? = null
) {
    val swipeSummary: SwipeSessionSummary
        get() = SwipeSessionSummary(
            keptCount = swipeHistory.count { it.decision == SwipeDecision.KEEP },
            deletedCount = swipePendingDelete.size,
            pendingDeleteBytes = swipePendingDelete.sumOf { it.sizeBytes }
        )

    val totalCleanableBytes: Long
        get() = duplicateGroups.sumOf { g -> g.items.filter { it.isSelected }.sumOf { it.sizeBytes } } +
            messagingMedia.filter { it.isSelected }.sumOf { it.sizeBytes } +
            screenshots.filter { it.isSelected }.sumOf { it.sizeBytes } +
            apkGhosts.filter { it.isSelected }.sumOf { it.sizeBytes } +
            securityReport.suspiciousFiles.filter { it.isSelected }.sumOf { it.sizeBytes }
}

sealed interface UiEvent {
    data class ShowMessage(val text: String) : UiEvent
    data class LaunchUninstall(val packageName: String) : UiEvent
    data class LaunchMediaDeleteConsent(val uris: List<Uri>, val requestTag: String) : UiEvent
}

class GoCleanViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val storageInfoProvider = StorageInfoProvider(context)
    private val securityScanner = SecurityScannerService(context)
    private val duplicateScanner = DuplicatePhotoScanner(context)
    private val unusedAppsScanner = UnusedAppsScanner(context)
    private val messagingScanner = MessagingMediaScanner()
    private val screenshotScanner = ScreenshotScanner(context)
    private val apkEmptyScanner = ApkGhostAndEmptyFolderScanner(context)
    private val ramVideoService = RamAndVideoService(context)
    private val safeDeleteExecutor = SafeDeleteExecutor(context)

    private val _uiState = MutableStateFlow(GoCleanUiState())
    val uiState: StateFlow<GoCleanUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events = _events.asSharedFlow()

    init {
        refreshPermissionsAndMetrics()
        runSecurityScan()
    }

    fun refreshPermissionsAndMetrics() {
        val allFiles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }

        val mediaAccess = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }

        val usageStats = unusedAppsScanner.hasUsageStatsPermission()
        val status = PermissionStatus(
            hasAllFilesAccess = allFiles,
            hasMediaAccess = mediaAccess || allFiles,
            hasUsageStatsAccess = usageStats
        )

        _uiState.update { state ->
            val storage = storageInfoProvider.getStorageOverview(state.totalCleanableBytes)
            val ram = storageInfoProvider.getRamOverview()
            state.copy(
                permissions = status,
                storageOverview = storage,
                ramOverview = ram
            )
        }
    }

    fun syncCleanableEstimate() {
        _uiState.update { state ->
            val storage = storageInfoProvider.getStorageOverview(state.totalCleanableBytes)
            state.copy(storageOverview = storage)
        }
    }

    fun showPermissionRationale(type: PermissionRationaleType?) {
        _uiState.update { it.copy(pendingPermissionRationale = type) }
    }

    fun buildAllFilesSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun buildUsageStatsSettingsIntent(): Intent {
        return Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildAppDetailsIntent(packageName: String): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    // ---- One-Tap Smart Clean ----
    fun runSmartClean() {
        if (_uiState.value.isSmartCleaning) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSmartCleaning = true,
                    smartCleanProgress = 0.08f,
                    smartCleanStatusAr = "جارٍ فحص المساحة والذاكرة..."
                )
            }
            refreshPermissionsAndMetrics()
            delay(250)

            _uiState.update {
                it.copy(
                    smartCleanProgress = 0.30f,
                    smartCleanStatusAr = "جارٍ فحص الملفات المشبوهة واللانشرات..."
                )
            }
            val sec = securityScanner.runFullSecurityScan()
            _uiState.update { it.copy(securityReport = sec) }

            _uiState.update {
                it.copy(
                    smartCleanProgress = 0.56f,
                    smartCleanStatusAr = "جارٍ البحث عن الصور المكررة ولقطات الشاشة..."
                )
            }
            if (_uiState.value.permissions.hasMediaAccess) {
                val photoRes = duplicateScanner.scanPhotos()
                val screens = screenshotScanner.scanScreenshots(_uiState.value.screenshotDaysFilter)
                _uiState.update {
                    it.copy(
                        duplicateGroups = photoRes.duplicateGroups,
                        blurryPhotos = photoRes.blurryPhotos,
                        swipeQueue = if (it.swipeQueue.isEmpty()) photoRes.swipeDeckItems else it.swipeQueue,
                        screenshots = screens
                    )
                }
            }

            _uiState.update {
                it.copy(
                    smartCleanProgress = 0.78f,
                    smartCleanStatusAr = "جارٍ فحص ملفات APK ومجلدات واتساب وتيليغرام..."
                )
            }
            if (_uiState.value.permissions.hasAllFilesAccess) {
                val msg = messagingScanner.scanMessagingMedia()
                val apks = apkEmptyScanner.scanApkGhosts()
                val empties = apkEmptyScanner.scanEmptyFolders()
                _uiState.update {
                    it.copy(
                        messagingMedia = msg,
                        apkGhosts = apks,
                        emptyFolders = empties
                    )
                }
            }

            _uiState.update {
                it.copy(
                    smartCleanProgress = 0.94f,
                    smartCleanStatusAr = "جارٍ تحسين الذاكرة العشوائية (RAM)..."
                )
            }
            val boost = ramVideoService.boostRam(sec.backgroundApps.map { it.packageName })
            syncCleanableEstimate()

            val cleanable = _uiState.value.totalCleanableBytes
            val summary = if (cleanable > 0L) {
                "اكتمل الفحص الذكي! تم تحرير ${formatBytes(boost.freedBytes)} من الرام ورصد ${formatBytes(cleanable)} جاهزة للتنظيف الآمن."
            } else {
                "اكتمل الفحص الذكي! تم تحرير ${formatBytes(boost.freedBytes)} وإيقاف ${boost.processesClosed} عملية في الخلفية."
            }

            _uiState.update {
                it.copy(
                    isSmartCleaning = false,
                    smartCleanProgress = 1f,
                    smartCleanStatusAr = summary,
                    lastFreedMessageAr = summary,
                    ramOverview = storageInfoProvider.getRamOverview()
                )
            }
            _events.emit(UiEvent.ShowMessage(summary))
        }
    }

    // ---- Security Scanner ----
    fun runSecurityScan() {
        if (_uiState.value.securityReport.isScanning) return
        viewModelScope.launch {
            _uiState.update { it.copy(securityReport = it.securityReport.copy(isScanning = true)) }
            val report = securityScanner.runFullSecurityScan()
            _uiState.update { it.copy(securityReport = report) }
            syncCleanableEstimate()
        }
    }

    fun requestUninstall(packageName: String) {
        viewModelScope.launch {
            _events.emit(UiEvent.LaunchUninstall(packageName))
        }
    }

    fun cleanAllSecurityThreats() {
        val report = _uiState.value.securityReport
        val selectedFiles = report.suspiciousFiles.filter { it.isSelected }
        val idlePkgs = report.backgroundApps.filter { it.isSelected }.map { it.packageName }

        if (selectedFiles.isNotEmpty()) {
            requestSafeDelete(
                SafeDeleteRequest(
                    titleAr = "تطهير الملفات المشبوهة",
                    descriptionAr = "سيتم حذف ${selectedFiles.size} ملفات ضارة أو مجلدات إعلانات مخفية بشكل نهائي وآمن.",
                    filePaths = selectedFiles.map { it.path },
                    totalBytes = selectedFiles.sumOf { it.sizeBytes },
                    itemCount = selectedFiles.size,
                    tag = "security_files"
                )
            )
        } else if (report.rogueLaunchers.any { !it.isSystemApp }) {
            val target = report.rogueLaunchers.first { !it.isSystemApp }
            requestUninstall(target.packageName)
        } else {
            viewModelScope.launch {
                val res = ramVideoService.boostRam(idlePkgs)
                _uiState.update { it.copy(ramOverview = storageInfoProvider.getRamOverview()) }
                _events.emit(UiEvent.ShowMessage("تم إيقاف ${res.processesClosed} عمليات خاملة وتحرير ${formatBytes(res.freedBytes)} من الرام"))
            }
        }
    }

    // ---- Duplicate & Blurry Photos ----
    fun scanDuplicatePhotos() {
        if (!_uiState.value.permissions.hasMediaAccess) {
            showPermissionRationale(PermissionRationaleType.MEDIA)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningPhotos = true) }
            val result = duplicateScanner.scanPhotos()
            _uiState.update {
                it.copy(
                    isScanningPhotos = false,
                    duplicateGroups = result.duplicateGroups,
                    blurryPhotos = result.blurryPhotos,
                    swipeQueue = result.swipeDeckItems,
                    swipeHistory = emptyList(),
                    swipePendingDelete = emptyList(),
                    showSwipeSummary = false
                )
            }
            syncCleanableEstimate()
        }
    }

    fun toggleDuplicateItem(groupId: String, mediaId: Long) {
        _uiState.update { state ->
            val updated = state.duplicateGroups.map { group ->
                if (group.groupId == groupId) {
                    group.copy(
                        items = group.items.map { item ->
                            if (item.id == mediaId) item.copy(isSelected = !item.isSelected) else item
                        }
                    )
                } else group
            }
            state.copy(duplicateGroups = updated)
        }
        syncCleanableEstimate()
    }

    fun requestDeleteSelectedDuplicates() {
        val selected = _uiState.value.duplicateGroups.flatMap { it.items }.filter { it.isSelected }
        if (selected.isEmpty()) return
        requestSafeDelete(
            SafeDeleteRequest(
                titleAr = "حذف الصور المكررة والمموهة",
                descriptionAr = "سيتم حذف ${selected.size} صورة محددة مع الاحتفاظ بأفضل نسخة في كل مجموعة.",
                filePaths = selected.mapNotNull { it.path.takeIf(String::isNotBlank) },
                mediaUris = selected.map { it.uri },
                totalBytes = selected.sumOf { it.sizeBytes },
                itemCount = selected.size,
                tag = "duplicates"
            )
        )
    }

    // ---- Swipe-to-Clean ----
    fun performSwipe(decision: SwipeDecision) {
        _uiState.update { state ->
            val head = state.swipeQueue.firstOrNull() ?: return@update state
            val rest = state.swipeQueue.drop(1)
            val newHistory = state.swipeHistory + SwipeHistoryEntry(head, decision)
            val newPending = if (decision == SwipeDecision.DELETE) {
                state.swipePendingDelete + head
            } else {
                state.swipePendingDelete
            }
            state.copy(
                swipeQueue = rest,
                swipeHistory = newHistory,
                swipePendingDelete = newPending,
                showSwipeSummary = rest.isEmpty() && newHistory.isNotEmpty()
            )
        }
    }

    fun undoLastSwipe() {
        _uiState.update { state ->
            val last = state.swipeHistory.lastOrNull() ?: return@update state
            state.copy(
                swipeQueue = listOf(last.item) + state.swipeQueue,
                swipeHistory = state.swipeHistory.dropLast(1),
                swipePendingDelete = if (last.decision == SwipeDecision.DELETE) {
                    state.swipePendingDelete.filterNot { it.id == last.item.id }
                } else {
                    state.swipePendingDelete
                },
                showSwipeSummary = false
            )
        }
    }

    fun dismissSwipeSummary() {
        _uiState.update { it.copy(showSwipeSummary = false) }
    }

    fun requestConfirmSwipeDeletes() {
        val list = _uiState.value.swipePendingDelete
        if (list.isEmpty()) {
            _uiState.update { it.copy(showSwipeSummary = false) }
            return
        }
        requestSafeDelete(
            SafeDeleteRequest(
                titleAr = "تأكيد حذف الصور المختارة",
                descriptionAr = "قمت بفرز ${list.size} صورة للحذف السريع. هل تريد الحذف الآن؟",
                filePaths = list.mapNotNull { it.path.takeIf(String::isNotBlank) },
                mediaUris = list.map { it.uri },
                totalBytes = list.sumOf { it.sizeBytes },
                itemCount = list.size,
                tag = "swipe_delete"
            )
        )
    }

    // ---- Quick Advanced Toggles (Screen 3) ----
    fun toggleWhatsAppQuick(enabled: Boolean) {
        _uiState.update { it.copy(autoCleanWhatsAppEnabled = enabled) }
        if (enabled && _uiState.value.messagingMedia.isEmpty()) scanMessagingMedia()
    }

    fun toggleScreenshotsQuick(enabled: Boolean) {
        _uiState.update { it.copy(autoCleanScreenshotsEnabled = enabled) }
        if (enabled && _uiState.value.screenshots.isEmpty()) scanScreenshots()
    }

    fun toggleEmptyFoldersQuick(enabled: Boolean) {
        _uiState.update { it.copy(autoCleanEmptyFoldersEnabled = enabled) }
        if (enabled && _uiState.value.emptyFolders.isEmpty()) scanApkAndEmptyFolders()
    }

    fun toggleRamBoostQuick(enabled: Boolean) {
        _uiState.update { it.copy(ramBoostToggleEnabled = enabled) }
        if (enabled) boostRamNow()
    }

    // ---- Unused Apps ----
    fun setUnusedFilter(days: Int) {
        _uiState.update { it.copy(unusedDaysFilter = days) }
        scanUnusedApps(days)
    }

    fun scanUnusedApps(days: Int = _uiState.value.unusedDaysFilter) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningUnusedApps = true) }
            val apps = unusedAppsScanner.scanUnusedApps(days)
            _uiState.update { it.copy(isScanningUnusedApps = false, unusedApps = apps) }
        }
    }

    fun toggleUnusedAppSelection(packageName: String) {
        _uiState.update { state ->
            state.copy(
                unusedApps = state.unusedApps.map {
                    if (it.packageName == packageName) it.copy(isSelected = !it.isSelected) else it
                }
            )
        }
    }

    fun bulkUninstallSelectedApps() {
        val selected = _uiState.value.unusedApps.filter { it.isSelected }
        viewModelScope.launch {
            selected.forEach { app ->
                _events.emit(UiEvent.LaunchUninstall(app.packageName))
            }
        }
    }

    // ---- Messaging Media ----
    fun setMessagingSource(source: MessagingSource) {
        _uiState.update { it.copy(messagingSourceFilter = source) }
    }

    fun scanMessagingMedia() {
        if (!_uiState.value.permissions.hasAllFilesAccess) {
            showPermissionRationale(PermissionRationaleType.ALL_FILES)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningMessaging = true) }
            val items = messagingScanner.scanMessagingMedia()
            _uiState.update { it.copy(isScanningMessaging = false, messagingMedia = items) }
            syncCleanableEstimate()
        }
    }

    fun toggleMessagingItem(path: String) {
        _uiState.update { state ->
            state.copy(
                messagingMedia = state.messagingMedia.map {
                    if (it.path == path) it.copy(isSelected = !it.isSelected) else it
                }
            )
        }
        syncCleanableEstimate()
    }

    fun requestDeleteSelectedMessaging() {
        val source = _uiState.value.messagingSourceFilter
        val selected = _uiState.value.messagingMedia.filter { it.source == source && it.isSelected }
        if (selected.isEmpty()) return
        requestSafeDelete(
            SafeDeleteRequest(
                titleAr = "تنظيف وسائط ${source.labelAr}",
                descriptionAr = "سيتم حذف ${selected.size} ملف وسائط فقط ولن تُمس المحادثات النصية إطلاقاً.",
                filePaths = selected.map { it.path },
                totalBytes = selected.sumOf { it.sizeBytes },
                itemCount = selected.size,
                tag = "messaging"
            )
        )
    }

    // ---- Screenshots ----
    fun setScreenshotFilter(days: Int) {
        _uiState.update { it.copy(screenshotDaysFilter = days) }
        scanScreenshots(days)
    }

    fun scanScreenshots(days: Int = _uiState.value.screenshotDaysFilter) {
        if (!_uiState.value.permissions.hasMediaAccess) {
            showPermissionRationale(PermissionRationaleType.MEDIA)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningScreenshots = true) }
            val list = screenshotScanner.scanScreenshots(days)
            _uiState.update { it.copy(isScanningScreenshots = false, screenshots = list) }
            syncCleanableEstimate()
        }
    }

    fun toggleScreenshot(id: Long) {
        _uiState.update { state ->
            state.copy(
                screenshots = state.screenshots.map {
                    if (it.id == id) it.copy(isSelected = !it.isSelected) else it
                }
            )
        }
        syncCleanableEstimate()
    }

    fun requestDeleteSelectedScreenshots() {
        val selected = _uiState.value.screenshots.filter { it.isSelected }
        if (selected.isEmpty()) return
        requestSafeDelete(
            SafeDeleteRequest(
                titleAr = "حذف لقطات الشاشة القديمة",
                descriptionAr = "سيتم حذف ${selected.size} لقطة شاشة مؤقتة/قديمة بأمان.",
                filePaths = selected.mapNotNull { it.path.takeIf(String::isNotBlank) },
                mediaUris = selected.map { it.uri },
                totalBytes = selected.sumOf { it.sizeBytes },
                itemCount = selected.size,
                tag = "screenshots"
            )
        )
    }

    // ---- APK Ghost & Empty Folders ----
    fun scanApkAndEmptyFolders() {
        if (!_uiState.value.permissions.hasAllFilesAccess) {
            showPermissionRationale(PermissionRationaleType.ALL_FILES)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningApks = true, isScanningEmptyFolders = true) }
            val apks = apkEmptyScanner.scanApkGhosts()
            val folders = apkEmptyScanner.scanEmptyFolders()
            _uiState.update {
                it.copy(
                    isScanningApks = false,
                    apkGhosts = apks,
                    isScanningEmptyFolders = false,
                    emptyFolders = folders
                )
            }
            syncCleanableEstimate()
        }
    }

    fun toggleApkItem(path: String) {
        _uiState.update { state ->
            state.copy(
                apkGhosts = state.apkGhosts.map {
                    if (it.path == path) it.copy(isSelected = !it.isSelected) else it
                }
            )
        }
        syncCleanableEstimate()
    }

    fun toggleEmptyFolder(path: String) {
        _uiState.update { state ->
            state.copy(
                emptyFolders = state.emptyFolders.map {
                    if (it.path == path) it.copy(isSelected = !it.isSelected) else it
                }
            )
        }
    }

    fun requestDeleteSelectedApks() {
        val selected = _uiState.value.apkGhosts.filter { it.isSelected }
        if (selected.isEmpty()) return
        requestSafeDelete(
            SafeDeleteRequest(
                titleAr = "حذف ملفات APK المتبقية",
                descriptionAr = "سيتم حذف ${selected.size} ملف تثبيت APK من التخزين بأمان.",
                filePaths = selected.map { it.path },
                totalBytes = selected.sumOf { it.sizeBytes },
                itemCount = selected.size,
                tag = "apks"
            )
        )
    }

    fun requestDeleteSelectedEmptyFolders() {
        val selected = _uiState.value.emptyFolders.filter { it.isSelected }
        if (selected.isEmpty()) return
        requestSafeDelete(
            SafeDeleteRequest(
                titleAr = "إزالة المجلدات الفارغة",
                descriptionAr = "سيتم حذف ${selected.size} مجلد فارغ وغير تابع للنظام لتنظيم التخزين.",
                filePaths = selected.map { it.path },
                totalBytes = 0L,
                itemCount = selected.size,
                tag = "empty_folders"
            )
        )
    }

    // ---- RAM & Video Compressor ----
    fun boostRamNow() {
        if (_uiState.value.isBoostingRam) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBoostingRam = true) }
            val result = ramVideoService.boostRam()
            val msg = "تم تحسين الذاكرة! حُررت ${formatBytes(result.freedBytes)} وأُوقفت ${result.processesClosed} عملية."
            _uiState.update {
                it.copy(
                    isBoostingRam = false,
                    lastRamBoostMessageAr = msg,
                    ramOverview = storageInfoProvider.getRamOverview()
                )
            }
            _events.emit(UiEvent.ShowMessage(msg))
        }
    }

    fun scanVideos() {
        if (!_uiState.value.permissions.hasMediaAccess) {
            showPermissionRationale(PermissionRationaleType.MEDIA)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningVideos = true) }
            val list = ramVideoService.scanLargeVideos()
            _uiState.update { it.copy(isScanningVideos = false, videos = list) }
        }
    }

    fun compressVideo(video: VideoItem, preset: VideoCompressionPreset) {
        if (_uiState.value.isCompressingVideo) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCompressingVideo = true,
                    videoCompressionProgress = 0.05f,
                    videoCompressionResult = null
                )
            }
            val result = ramVideoService.compressVideo(video, preset) { progress ->
                _uiState.update { it.copy(videoCompressionProgress = progress) }
            }
            result.onSuccess { compressed ->
                _uiState.update {
                    it.copy(
                        isCompressingVideo = false,
                        videoCompressionProgress = 1f,
                        videoCompressionResult = compressed
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isCompressingVideo = false) }
                _events.emit(UiEvent.ShowMessage("تعذّر ضغط الفيديو: ${err.localizedMessage ?: "تنسيق غير مدعوم"}"))
            }
        }
    }

    fun dismissCompressionResult() {
        _uiState.update { it.copy(videoCompressionResult = null) }
    }

    fun requestDeleteOriginalVideo(video: VideoItem) {
        requestSafeDelete(
            SafeDeleteRequest(
                titleAr = "حذف الفيديو الأصلي بعد الضغط",
                descriptionAr = "سيتم حذف النسخة الأصلية من «${video.displayName}» مع الاحتفاظ بالنسخة المضغوطة.",
                filePaths = listOfNotNull(video.path.takeIf(String::isNotBlank)),
                mediaUris = listOf(video.uri),
                totalBytes = video.sizeBytes,
                itemCount = 1,
                tag = "video_original"
            )
        )
    }

    // ---- Safe Delete Modal ----
    fun requestSafeDelete(request: SafeDeleteRequest) {
        _uiState.update { it.copy(pendingSafeDelete = request) }
    }

    fun cancelSafeDelete() {
        _uiState.update { it.copy(pendingSafeDelete = null) }
    }

    fun confirmSafeDelete() {
        val req = _uiState.value.pendingSafeDelete ?: return
        _uiState.update { it.copy(pendingSafeDelete = null) }
        viewModelScope.launch {
            val outcome = if (req.mediaUris.isNotEmpty()) {
                val res = safeDeleteExecutor.deleteMediaUris(req.mediaUris, req.filePaths)
                if (res.failedCount > 0 && safeDeleteExecutor.needsMediaDeleteConsent(req.mediaUris)) {
                    _events.emit(UiEvent.LaunchMediaDeleteConsent(req.mediaUris, req.tag))
                }
                res
            } else {
                safeDeleteExecutor.deleteFiles(req.filePaths)
            }

            applyDeletedState(req)
            if (outcome.deletedCount > 0) {
                _events.emit(
                    UiEvent.ShowMessage("تم تنظيف ${outcome.deletedCount} عنصر وتوفير ${formatBytes(outcome.freedBytes)}")
                )
            } else if (outcome.failedCount == 0) {
                _events.emit(UiEvent.ShowMessage("تم تحديث القائمة بنجاح"))
            }
            refreshPermissionsAndMetrics()
        }
    }

    fun onMediaDeleteConsentResult(granted: Boolean, tag: String) {
        if (granted) {
            viewModelScope.launch {
                _events.emit(UiEvent.ShowMessage("تم حذف الوسائط بنجاح"))
                when (tag) {
                    "duplicates" -> scanDuplicatePhotos()
                    "screenshots" -> scanScreenshots()
                    "video_original" -> scanVideos()
                    "swipe_delete" -> {
                        _uiState.update { it.copy(swipePendingDelete = emptyList(), showSwipeSummary = false) }
                    }
                }
                refreshPermissionsAndMetrics()
            }
        }
    }

    private fun applyDeletedState(req: SafeDeleteRequest) {
        val removedPaths = req.filePaths.toSet()
        val removedUris = req.mediaUris.toSet()
        _uiState.update { state ->
            when (req.tag) {
                "security_files" -> state.copy(
                    securityReport = state.securityReport.copy(
                        suspiciousFiles = state.securityReport.suspiciousFiles.filterNot { it.path in removedPaths }
                    )
                )
                "duplicates" -> state.copy(
                    duplicateGroups = state.duplicateGroups.mapNotNull { g ->
                        val remaining = g.items.filterNot { it.uri in removedUris }
                        if (remaining.size <= 1) null else g.copy(items = remaining)
                    }
                )
                "swipe_delete" -> state.copy(
                    swipePendingDelete = emptyList(),
                    showSwipeSummary = false
                )
                "messaging" -> state.copy(
                    messagingMedia = state.messagingMedia.filterNot { it.path in removedPaths }
                )
                "screenshots" -> state.copy(
                    screenshots = state.screenshots.filterNot { it.uri in removedUris }
                )
                "apks" -> state.copy(
                    apkGhosts = state.apkGhosts.filterNot { it.path in removedPaths }
                )
                "empty_folders" -> state.copy(
                    emptyFolders = state.emptyFolders.filterNot { it.path in removedPaths }
                )
                "video_original" -> state.copy(
                    videos = state.videos.filterNot { it.uri in removedUris },
                    videoCompressionResult = null
                )
                else -> state
            }
        }
        syncCleanableEstimate()
    }
}
