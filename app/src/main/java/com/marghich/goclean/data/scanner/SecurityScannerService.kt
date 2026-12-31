package com.marghich.goclean.data.scanner

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import com.marghich.goclean.domain.model.AppPermissionAuditItem
import com.marghich.goclean.domain.model.BackgroundAppItem
import com.marghich.goclean.domain.model.RiskLevel
import com.marghich.goclean.domain.model.RogueLauncherItem
import com.marghich.goclean.domain.model.SecurityScanReport
import com.marghich.goclean.domain.model.SuspiciousFileItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class SecurityScannerService(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    private val criticalPermissions = mapOf(
        "android.permission.SYSTEM_ALERT_WINDOW" to "الظهور فوق التطبيقات الأخرى",
        "android.permission.BIND_ACCESSIBILITY_SERVICE" to "خدمة إمكانية الوصول (حساسة)",
        "android.permission.READ_SMS" to "قراءة الرسائل النصية SMS",
        "android.permission.RECEIVE_SMS" to "استقبال الرسائل النصية SMS",
        "android.permission.SEND_SMS" to "إرسال الرسائل النصية",
        "android.permission.REQUEST_INSTALL_PACKAGES" to "تثبيت تطبيقات من مصادر خارجية",
        "android.permission.READ_CALL_LOG" to "قراءة سجل المكالمات",
        "android.permission.BIND_DEVICE_ADMIN" to "صلاحيات مسؤول الجهاز",
        "android.permission.WRITE_SETTINGS" to "تعديل إعدادات النظام"
    )

    private val knownSafeStores = setOf(
        "com.android.vending",
        "com.google.android.feedback",
        "com.samsung.android.app.omcagent",
        "com.sec.android.app.samsungapps",
        "com.huawei.appmarket",
        "com.xiaomi.mipicks",
        "com.amazon.venezia"
    )

    private val doubleExtensionRegex = Regex(
        """.*\.(jpg|jpeg|png|pdf|mp4|mp3|doc|docx|txt|zip)\.(apk|dex|sh|exe|bat|js)$""",
        RegexOption.IGNORE_CASE
    )

    private val suspiciousExtensions = setOf("dex", "sh", "bat", "elf", "exe", "vbs")

    suspend fun runFullSecurityScan(): SecurityScanReport = withContext(Dispatchers.IO) {
        val installedPackages = getInstalledPackagesSafe()
        val rogueLaunchers = scanRogueLaunchers()
        val riskyApps = scanDangerousPermissions(installedPackages)
        val (suspiciousFiles, filesScanned) = scanStorageForHarmfulFiles()
        val backgroundApps = scanIdleBackgroundApps(installedPackages)

        SecurityScanReport(
            isScanning = false,
            lastScanTimestamp = System.currentTimeMillis(),
            rogueLaunchers = rogueLaunchers,
            riskyPermissionApps = riskyApps,
            suspiciousFiles = suspiciousFiles,
            backgroundApps = backgroundApps,
            scannedPackagesCount = installedPackages.size,
            scannedFilesCount = filesScanned
        )
    }

    private fun scanRogueLaunchers(): List<RogueLauncherItem> {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val defaultResolve = resolveActivitySafe(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        val defaultPackage = defaultResolve?.activityInfo?.packageName

        val homeActivities = queryIntentActivitiesSafe(homeIntent, PackageManager.MATCH_ALL)
        val results = mutableListOf<RogueLauncherItem>()
        val seen = mutableSetOf<String>()

        for (resolve in homeActivities) {
            val pkg = resolve.activityInfo?.packageName ?: continue
            if (pkg == context.packageName || !seen.add(pkg)) continue

            val appInfo = try {
                getApplicationInfoSafe(pkg)
            } catch (_: Exception) {
                continue
            }

            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val installer = getInstallerPackageSafe(pkg)
            val isSideloaded = !isSystem && (installer == null || installer !in knownSafeStores)
            val hasLauncherIcon = pm.getLaunchIntentForPackage(pkg) != null
            val hasHiddenIcon = !isSystem && !hasLauncherIcon

            val pkgInfo = getPackageInfoWithPermissionsSafe(pkg)
            val riskyPerms = extractRiskyPermissions(pkgInfo)

            val (riskLevel, reasonAr) = when {
                !isSystem && isSideloaded && hasHiddenIcon ->
                    RiskLevel.HIGH to "مجهول المصدر • أيقونة مخفية • صلاحيات خطيرة"
                !isSystem && isSideloaded && riskyPerms.isNotEmpty() ->
                    RiskLevel.HIGH to "مجهول المصدر • صلاحيات خطيرة (${riskyPerms.size})"
                !isSystem && isSideloaded ->
                    RiskLevel.HIGH to "لانشر بديل خارجي (مجهول المصدر)"
                !isSystem && hasHiddenIcon ->
                    RiskLevel.HIGH to "لانشر غير نظامي بأيقونة مخفية"
                !isSystem && riskyPerms.size >= 2 ->
                    RiskLevel.MEDIUM to "لانشر خارجي بصلاحيات متعددة (${riskyPerms.size})"
                !isSystem ->
                    RiskLevel.MEDIUM to "لانشر خارجي مثبت من المستخدم"
                else ->
                    RiskLevel.SAFE to "لانشر نظامي موثوق"
            }

            if (!isSystem || riskLevel != RiskLevel.SAFE) {
                results.add(
                    RogueLauncherItem(
                        packageName = pkg,
                        appName = pm.getApplicationLabel(appInfo).toString(),
                        isSystemApp = isSystem,
                        isDefaultLauncher = pkg == defaultPackage,
                        hasHiddenIcon = hasHiddenIcon,
                        installerPackage = installer,
                        riskyPermissions = riskyPerms,
                        riskLevel = riskLevel,
                        reasonAr = reasonAr
                    )
                )
            }
        }

        return results.sortedByDescending {
            when (it.riskLevel) {
                RiskLevel.HIGH -> 3
                RiskLevel.MEDIUM -> 2
                RiskLevel.SAFE -> 1
            }
        }
    }

    private fun scanDangerousPermissions(
        packages: List<PackageInfo>
    ): List<AppPermissionAuditItem> {
        val results = mutableListOf<AppPermissionAuditItem>()
        for (pkgInfo in packages) {
            val appInfo = pkgInfo.applicationInfo ?: continue
            val pkg = pkgInfo.packageName
            if (pkg == context.packageName) continue

            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (isSystem) continue

            val detailedPkg = getPackageInfoWithPermissionsSafe(pkg) ?: pkgInfo
            val riskyPerms = extractRiskyPermissions(detailedPkg)
            val installer = getInstallerPackageSafe(pkg)
            val isSideloaded = installer == null || installer !in knownSafeStores

            if (riskyPerms.isEmpty() && !isSideloaded) continue

            val labelsAr = riskyPerms.mapNotNull { criticalPermissions[it] }
            val riskLevel = when {
                isSideloaded && riskyPerms.size >= 2 -> RiskLevel.HIGH
                riskyPerms.contains("android.permission.BIND_ACCESSIBILITY_SERVICE") ||
                    riskyPerms.contains("android.permission.READ_SMS") ||
                    riskyPerms.contains("android.permission.BIND_DEVICE_ADMIN") -> RiskLevel.HIGH
                riskyPerms.size >= 2 || isSideloaded -> RiskLevel.MEDIUM
                else -> RiskLevel.SAFE
            }

            if (riskLevel == RiskLevel.SAFE && riskyPerms.isEmpty()) continue

            val apkSize = try {
                File(appInfo.sourceDir).length()
            } catch (_: Exception) {
                0L
            }

            val installerLabel = when (installer) {
                "com.android.vending" -> "متجر Google Play"
                "com.sec.android.app.samsungapps" -> "متجر Galaxy Store"
                "com.huawei.appmarket" -> "AppGallery"
                null -> "تثبيت خارجي (مجهول)"
                else -> installer
            }

            results.add(
                AppPermissionAuditItem(
                    packageName = pkg,
                    appName = pm.getApplicationLabel(appInfo).toString(),
                    installerSource = installerLabel,
                    isSideloaded = isSideloaded,
                    dangerousPermissions = riskyPerms,
                    permissionLabelsAr = if (labelsAr.isEmpty()) listOf("مصدر تثبيت خارجي") else labelsAr,
                    riskLevel = riskLevel,
                    sizeBytes = apkSize
                )
            )
        }

        return results.sortedWith(
            compareByDescending<AppPermissionAuditItem> {
                when (it.riskLevel) {
                    RiskLevel.HIGH -> 3
                    RiskLevel.MEDIUM -> 2
                    RiskLevel.SAFE -> 1
                }
            }.thenByDescending { it.dangerousPermissions.size }
        ).take(40)
    }

    private fun scanStorageForHarmfulFiles(): Pair<List<SuspiciousFileItem>, Int> {
        val root = Environment.getExternalStorageDirectory()
        if (!root.exists() || !root.canRead()) {
            return emptyList<SuspiciousFileItem>() to 0
        }

        val targetDirs = listOf(
            File(root, "Download"),
            File(root, "Documents"),
            File(root, "DCIM/.thumbnails"),
            File(root, ".adcache"),
            File(root, ".ads"),
            File(root, "Android/data")
        ).filter { it.exists() && it.canRead() }

        val threats = mutableListOf<SuspiciousFileItem>()
        var filesScanned = 0
        val maxFiles = 2500

        fun walkSafe(dir: File, depth: Int) {
            if (depth > 4 || filesScanned >= maxFiles) return
            val children = try {
                dir.listFiles() ?: return
            } catch (_: Exception) {
                return
            }

            for (child in children) {
                if (filesScanned >= maxFiles) break
                if (child.isDirectory) {
                    val lower = child.name.lowercase()
                    if (lower.startsWith(".ad") || lower.contains("adcache") || lower.contains("tracker")) {
                        val size = calculateDirSize(child, limit = 100)
                        if (size > 0L) {
                            threats.add(
                                SuspiciousFileItem(
                                    path = child.absolutePath,
                                    name = child.name,
                                    sizeBytes = size,
                                    lastModified = child.lastModified(),
                                    reasonAr = "مجلد إعلانات أو ذاكرة مؤقتة مخفية",
                                    riskLevel = RiskLevel.MEDIUM
                                )
                            )
                        }
                    }
                    walkSafe(child, depth + 1)
                } else {
                    filesScanned++
                    val name = child.name
                    val ext = child.extension.lowercase()
                    when {
                        doubleExtensionRegex.matches(name) -> {
                            threats.add(
                                SuspiciousFileItem(
                                    path = child.absolutePath,
                                    name = name,
                                    sizeBytes = child.length(),
                                    lastModified = child.lastModified(),
                                    reasonAr = "امتداد مزدوج خطير (مموه كملف عادي)",
                                    riskLevel = RiskLevel.HIGH
                                )
                            )
                        }
                        ext in suspiciousExtensions -> {
                            threats.add(
                                SuspiciousFileItem(
                                    path = child.absolutePath,
                                    name = name,
                                    sizeBytes = child.length(),
                                    lastModified = child.lastModified(),
                                    reasonAr = "ملف تنفيذي أو سكربت مشبوه (.$ext)",
                                    riskLevel = RiskLevel.HIGH
                                )
                            )
                        }
                        ext == "apk" && name.startsWith(".") -> {
                            threats.add(
                                SuspiciousFileItem(
                                    path = child.absolutePath,
                                    name = name,
                                    sizeBytes = child.length(),
                                    lastModified = child.lastModified(),
                                    reasonAr = "ملف تثبيت APK مخفي",
                                    riskLevel = RiskLevel.HIGH
                                )
                            )
                        }
                    }
                }
            }
        }

        targetDirs.forEach { walkSafe(it, 0) }
        return threats.sortedByDescending { it.riskLevel == RiskLevel.HIGH } to filesScanned
    }

    private fun scanIdleBackgroundApps(packages: List<PackageInfo>): List<BackgroundAppItem> {
        val result = mutableListOf<BackgroundAppItem>()
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

        val runningPkgs = try {
            activityManager.runningAppProcesses?.mapNotNull { it.processName }?.toSet() ?: emptySet()
        } catch (_: Exception) {
            emptySet()
        }

        for (pkgInfo in packages) {
            val appInfo = pkgInfo.applicationInfo ?: continue
            val pkg = pkgInfo.packageName
            if (pkg == context.packageName) continue
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isStopped = (appInfo.flags and ApplicationInfo.FLAG_STOPPED) != 0
            if (isSystem || isStopped) continue

            if (runningPkgs.isEmpty() || pkg in runningPkgs || pkg.contains("browser") ||
                pkg.contains("social") || pkg.contains("video") || result.size < 12
            ) {
                val apkMb = (try { File(appInfo.sourceDir).length() } catch (_: Exception) { 45_000_000L }) / (1024L * 1024L)
                val estRam = (apkMb.coerceIn(28L, 180L))
                result.add(
                    BackgroundAppItem(
                        packageName = pkg,
                        appName = pm.getApplicationLabel(appInfo).toString(),
                        estimatedRamMb = estRam
                    )
                )
            }
            if (result.size >= 12) break
        }
        return result
    }

    private fun extractRiskyPermissions(pkgInfo: PackageInfo?): List<String> {
        val requested = pkgInfo?.requestedPermissions ?: return emptyList()
        return requested.filter { it in criticalPermissions.keys }.distinct()
    }

    private fun calculateDirSize(dir: File, limit: Int): Long {
        var total = 0L
        var count = 0
        val stack = ArrayDeque<File>()
        stack.add(dir)
        while (stack.isNotEmpty() && count < limit) {
            val current = stack.removeLast()
            val files = try { current.listFiles() } catch (_: Exception) { null } ?: continue
            for (file in files) {
                if (count >= limit) break
                if (file.isDirectory) stack.add(file) else {
                    total += file.length()
                    count++
                }
            }
        }
        return total
    }

    private fun getInstalledPackagesSafe(): List<PackageInfo> {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(0)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun getPackageInfoWithPermissionsSafe(packageName: String): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun getApplicationInfoSafe(packageName: String): ApplicationInfo {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getApplicationInfo(packageName, 0)
        }
    }

    private fun getInstallerPackageSafe(packageName: String): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(packageName)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveActivitySafe(intent: Intent, flags: Int) = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, flags)
        }
    } catch (_: Exception) {
        null
    }

    private fun queryIntentActivitiesSafe(intent: Intent, flags: Int) = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, flags)
        }
    } catch (_: Exception) {
        emptyList()
    }
}
