package com.marghich.goclean.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marghich.goclean.domain.model.RiskLevel
import com.marghich.goclean.domain.model.formatBytes
import com.marghich.goclean.ui.components.GoCleanTopBar
import com.marghich.goclean.ui.components.GoldPrimaryButton
import com.marghich.goclean.ui.components.LuxuryCard
import com.marghich.goclean.ui.components.SecurityRadar
import com.marghich.goclean.ui.components.StatusPillBadge
import com.marghich.goclean.ui.theme.ChampagneSubtle
import com.marghich.goclean.ui.theme.ChampagneText
import com.marghich.goclean.ui.theme.DividerGold
import com.marghich.goclean.ui.theme.GoldBorder
import com.marghich.goclean.ui.theme.GoldLight
import com.marghich.goclean.ui.theme.GoldPrimary
import com.marghich.goclean.ui.theme.ObsidianRadialBg
import com.marghich.goclean.ui.theme.PureWhite
import com.marghich.goclean.ui.theme.StatusDangerRed
import com.marghich.goclean.ui.theme.StatusDangerRedBg
import com.marghich.goclean.ui.theme.StatusSafeGreen
import com.marghich.goclean.ui.theme.StatusSafeGreenBg
import com.marghich.goclean.ui.theme.StatusWarningAmber
import com.marghich.goclean.ui.theme.StatusWarningAmberBg
import com.marghich.goclean.ui.theme.TextSecondary
import com.marghich.goclean.ui.theme.WarningCardBg
import com.marghich.goclean.ui.theme.WarningCardBgEnd
import com.marghich.goclean.ui.viewmodel.GoCleanUiState

@Composable
fun SecurityScannerScreen(
    uiState: GoCleanUiState,
    onBack: () -> Unit,
    onRescan: () -> Unit,
    onUninstallApp: (String) -> Unit,
    onOpenAppSettings: (String) -> Unit,
    onCleanAllThreats: () -> Unit
) {
    val report = uiState.securityReport
    var expandPerms by remember { mutableStateOf(false) }
    var expandFiles by remember { mutableStateOf(false) }
    var expandBackground by remember { mutableStateOf(false) }

    val rogueNonSystem = report.rogueLaunchers.filter { !it.isSystemApp }
    val riskyHighCount = report.riskyPermissionApps.count { it.riskLevel != RiskLevel.SAFE }
    val harmfulFilesCount = report.suspiciousFiles.size
    val idleAppsCount = report.backgroundApps.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianRadialBg)
            .statusBarsPadding()
    ) {
        GoCleanTopBar(
            title = "فاحص الفيروسات واللانشرات",
            icon = Icons.Rounded.Shield,
            onBack = onBack,
            trailingAction = {
                IconButton(onClick = onRescan) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "إعادة الفحص",
                        tint = GoldPrimary
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // Animated Gold Security Radar matching Screen 2
            SecurityRadar(
                isScanning = report.isScanning,
                hasThreats = report.hasWarnings,
                size = 198.dp
            )

            Spacer(modifier = Modifier.height(10.dp))

            val headlineText = when {
                report.isScanning -> "جارٍ الفحص الأمني الشامل للجهاز..."
                report.totalThreatCount > 0 -> "فحص أمني شامل - تم العثور على تهديدات"
                report.hasWarnings -> "فحص أمني شامل - توجد ملاحظات تستدعي المراجعة"
                else -> "فحص أمني شامل - جهازك محمي وآمن"
            }
            Text(
                text = headlineText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (report.totalThreatCount > 0 || report.hasWarnings) GoldLight else StatusSafeGreen
            )
            Text(
                text = "تم فحص ${report.scannedPackagesCount} تطبيق و${report.scannedFilesCount} ملف",
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneSubtle.copy(alpha = 0.78f)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 1. Rogue Launcher Auditor Card (amber highlighted card matching mockup!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            if (rogueNonSystem.isNotEmpty()) listOf(WarningCardBg, WarningCardBgEnd)
                            else listOf(StatusSafeGreenBg, com.marghich.goclean.ui.theme.GraphiteCard)
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        color = if (rogueNonSystem.isNotEmpty()) GoldBorder else StatusSafeGreen.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (rogueNonSystem.isNotEmpty()) Icons.Rounded.WarningAmber else Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = if (rogueNonSystem.isNotEmpty()) StatusWarningAmber else StatusSafeGreen,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "لانشرات بديلة ومشبوهة (${rogueNonSystem.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                                color = ChampagneText
                            )
                            Text(
                                text = if (rogueNonSystem.isEmpty()) {
                                    "لم يتم رصد أي لانشر خارجي أو مخفي"
                                } else {
                                    val first = rogueNonSystem.first()
                                    "${first.appName} (${first.reasonAr})"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneSubtle.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    rogueNonSystem.forEach { launcher ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(com.marghich.goclean.ui.theme.ObsidianBlack.copy(alpha = 0.55f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(launcher.appName, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(launcher.riskLevel.labelAr, color = if (launcher.riskLevel == RiskLevel.HIGH) StatusDangerRed else StatusWarningAmber, fontSize = 11.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(GoldPrimary.copy(alpha = 0.22f))
                                    .border(1.dp, GoldBorder, RoundedCornerShape(8.dp))
                                    .clickable { onUninstallApp(launcher.packageName) }
                                    .padding(horizontal = 14.dp, vertical = 5.dp)
                            ) {
                                Text("إزالة", color = GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Excessive Permissions Card
            LuxuryCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 15.dp,
                onClick = { expandPerms = !expandPerms }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = StatusWarningAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "تطبيقات بصلاحيات مفرطة ($riskyHighCount)",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = PureWhite,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            tint = TextSecondary
                        )
                    }
                    AnimatedVisibility(visible = expandPerms) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = DividerGold)
                            if (report.riskyPermissionApps.isEmpty()) {
                                Text("لا توجد تطبيقات خارجية بصلاحيات خطيرة.", color = TextSecondary, fontSize = 12.sp)
                            } else {
                                report.riskyPermissionApps.take(12).forEach { app ->
                                    val (badgeColor, badgeBg) = when (app.riskLevel) {
                                        RiskLevel.HIGH -> StatusDangerRed to StatusDangerRedBg
                                        RiskLevel.MEDIUM -> StatusWarningAmber to StatusWarningAmberBg
                                        RiskLevel.SAFE -> StatusSafeGreen to StatusSafeGreenBg
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenAppSettings(app.packageName) }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(app.appName, color = ChampagneText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text(
                                                app.permissionLabelsAr.take(2).joinToString(" • "),
                                                color = TextSecondary,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        StatusPillBadge(
                                            text = app.riskLevel.labelAr,
                                            textColor = badgeColor,
                                            backgroundColor = badgeBg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Malware & Harmful Double-Extension Files Card
            LuxuryCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 15.dp,
                onClick = { expandFiles = !expandFiles }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (harmfulFilesCount == 0) StatusSafeGreen else StatusDangerRed,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "فحص الملفات الخبيثة والبرمجيات",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            StatusPillBadge(
                                text = "$harmfulFilesCount ملفات ضارة",
                                textColor = if (harmfulFilesCount == 0) StatusSafeGreen else StatusDangerRed,
                                backgroundColor = if (harmfulFilesCount == 0) StatusSafeGreenBg else StatusDangerRedBg
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            tint = TextSecondary
                        )
                    }
                    AnimatedVisibility(visible = expandFiles) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HorizontalDivider(color = DividerGold)
                            if (report.suspiciousFiles.isEmpty()) {
                                Text("لم يتم العثور على ملفات بامتداد مزدوج (.jpg.apk) أو برمجيات مشبوهة.", color = StatusSafeGreen, fontSize = 12.sp)
                            } else {
                                report.suspiciousFiles.forEach { file ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(file.name, color = ChampagneText, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                            Text(file.reasonAr, color = StatusDangerRed, fontSize = 11.sp)
                                        }
                                        Text(formatBytes(file.sizeBytes), color = TextSecondary, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 4. Background Apps Monitor Card
            LuxuryCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 15.dp,
                onClick = { expandBackground = !expandBackground }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مراقبة التطبيقات في الخلفية",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            StatusPillBadge(
                                text = "تم تحديد $idleAppsCount عمليات خاملة",
                                textColor = GoldLight,
                                backgroundColor = StatusWarningAmberBg
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            tint = TextSecondary
                        )
                    }
                    AnimatedVisibility(visible = expandBackground) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HorizontalDivider(color = DividerGold)
                            report.backgroundApps.forEach { bg ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(bg.appName, color = ChampagneText, fontSize = 12.5.sp)
                                    Text("~${bg.estimatedRamMb} MB", color = GoldLight, fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            GoldPrimaryButton(
                text = "تطهير وإزالة التهديدات",
                icon = Icons.Rounded.Shield,
                enabled = !report.isScanning,
                onClick = onCleanAllThreats
            )

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
