package com.marghich.goclean.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marghich.goclean.domain.model.formatBytes
import com.marghich.goclean.ui.components.GoCleanShieldLogo
import com.marghich.goclean.ui.components.GoldPrimaryButton
import com.marghich.goclean.ui.components.LuxuryCard
import com.marghich.goclean.ui.components.StorageGoldRing
import com.marghich.goclean.ui.navigation.NavRoutes
import com.marghich.goclean.ui.theme.ChampagneSubtle
import com.marghich.goclean.ui.theme.GoldLight
import com.marghich.goclean.ui.theme.GoldPrimary
import com.marghich.goclean.ui.theme.GoldRadiant
import com.marghich.goclean.ui.theme.ObsidianRadialBg
import com.marghich.goclean.ui.theme.PureWhite
import com.marghich.goclean.ui.theme.StatusWarningAmber
import com.marghich.goclean.ui.viewmodel.GoCleanUiState

private data class DashboardFeatureCard(
    val title: String,
    val subtitle: String? = null,
    val icon: ImageVector,
    val route: String,
    val highlighted: Boolean = false,
    val badgeCount: Int = 0
)

@Composable
fun DashboardScreen(
    uiState: GoCleanUiState,
    onSmartClean: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val threatsCount = uiState.securityReport.totalThreatCount
    val featureCards = listOf(
        // Row 1
        DashboardFeatureCard(
            title = "التطبيقات المهملة والخاملة",
            icon = Icons.Rounded.GridView,
            route = NavRoutes.UNUSED_APPS
        ),
        DashboardFeatureCard(
            title = "الصور المكررة والمموهة",
            icon = Icons.Rounded.Collections,
            route = NavRoutes.DUPLICATES
        ),
        // Row 2
        DashboardFeatureCard(
            title = "تنظيف واتساب وتيليغرام",
            icon = Icons.Rounded.ChatBubbleOutline,
            route = NavRoutes.MESSAGING_MEDIA
        ),
        DashboardFeatureCard(
            title = "فاحص الفيروسات واللانشرات",
            icon = Icons.Rounded.Shield,
            route = NavRoutes.SECURITY,
            highlighted = true,
            badgeCount = threatsCount
        ),
        // Row 3
        DashboardFeatureCard(
            title = "لقطات الشاشة المؤقتة والقديمة",
            icon = Icons.Rounded.Screenshot,
            route = NavRoutes.SCREENSHOTS
        ),
        DashboardFeatureCard(
            title = "صائد ملفات APK والملفات المؤقتة",
            icon = Icons.Rounded.Memory,
            route = NavRoutes.APK_GHOSTS
        ),
        // Row 4
        DashboardFeatureCard(
            title = "تنظيف المجلدات الفارغة والمهملة",
            icon = Icons.Rounded.FolderOpen,
            route = NavRoutes.EMPTY_FOLDERS
        ),
        DashboardFeatureCard(
            title = "ضغط الفيديو والملفات الضخمة",
            icon = Icons.Rounded.VideoLibrary,
            route = NavRoutes.RAM_VIDEO
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianRadialBg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Top Header: Gold Shield + Go Clean + Settings Gear
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GoCleanShieldLogo(size = 44.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Go Clean",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = GoldLight
                    )
                    Text(
                        text = "تنظيف وحماية ذكية",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        color = ChampagneSubtle
                    )
                }
            }

            IconButton(onClick = { onNavigate(NavRoutes.SETTINGS) }) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "الإعدادات",
                    tint = GoldPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Glowing Multi-Layer Storage Gold Ring
        StorageGoldRing(
            usedPercent = uiState.storageOverview.usedPercent,
            cleanableBytes = uiState.storageOverview.cleanableBytes,
            isScanning = uiState.isSmartCleaning,
            scanProgress = uiState.smartCleanProgress,
            ringSize = 228.dp,
            modifier = Modifier.clickable { onSmartClean() }
        )

        // Subtle live free/total line
        if (uiState.storageOverview.totalBytes > 0L) {
            Text(
                text = "المتاح: ${formatBytes(uiState.storageOverview.freeBytes)} من ${formatBytes(uiState.storageOverview.totalBytes)}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                color = ChampagneSubtle.copy(alpha = 0.85f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Primary One-Tap Smart Clean Glowing Gold Button
        GoldPrimaryButton(
            text = if (uiState.isSmartCleaning) "جارٍ التنظيف الذكي..." else "تنظيف ذكي بنقرة واحدة",
            icon = Icons.Rounded.CleaningServices,
            enabled = !uiState.isSmartCleaning,
            onClick = onSmartClean
        )

        // Subtle Swipe-to-Clean quick banner if user wants direct jump
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(GoldPrimary.copy(alpha = 0.14f), GoldPrimary.copy(alpha = 0.04f))
                    )
                )
                .clickable { onNavigate(NavRoutes.QUICK_CLEAN) }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = GoldRadiant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "التصفية السريعة (Swipe-to-Clean)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = GoldLight
                )
            }
            Text(
                text = "ابدأ الفرز ‹",
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneSubtle
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2x4 Feature Cards Grid matching mockup
        featureCards.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { card ->
                    FeatureGridTile(
                        card = card,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(card.route) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun FeatureGridTile(
    card: DashboardFeatureCard,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    LuxuryCard(
        modifier = modifier.height(74.dp),
        highlighted = card.highlighted,
        cornerRadius = 14.dp,
        onClick = onClick
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = card.icon,
                    contentDescription = null,
                    tint = if (card.highlighted) GoldRadiant else GoldPrimary,
                    modifier = Modifier.size(25.dp)
                )
                Text(
                    text = card.title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = if (card.highlighted) FontWeight.Bold else FontWeight.Medium,
                        lineHeight = 16.sp
                    ),
                    color = if (card.highlighted) PureWhite else ChampagneSubtle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            if (card.badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(50))
                        .background(StatusWarningAmber)
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "${card.badgeCount}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = com.marghich.goclean.ui.theme.ObsidianBlack
                    )
                }
            }
        }
    }
}
