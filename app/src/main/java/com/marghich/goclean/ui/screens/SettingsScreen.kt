package com.marghich.goclean.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marghich.goclean.BuildConfig
import com.marghich.goclean.ui.components.GoCleanShieldLogo
import com.marghich.goclean.ui.components.GoCleanTopBar
import com.marghich.goclean.ui.components.LuxuryCard
import com.marghich.goclean.ui.components.PersistentSignatureFooter
import com.marghich.goclean.ui.components.StatusPillBadge
import com.marghich.goclean.ui.theme.ChampagneSubtle
import com.marghich.goclean.ui.theme.ChampagneText
import com.marghich.goclean.ui.theme.DividerGold
import com.marghich.goclean.ui.theme.GoldLight
import com.marghich.goclean.ui.theme.GoldPrimary
import com.marghich.goclean.ui.theme.ObsidianRadialBg
import com.marghich.goclean.ui.theme.PureWhite
import com.marghich.goclean.ui.theme.StatusSafeGreen
import com.marghich.goclean.ui.theme.StatusSafeGreenBg
import com.marghich.goclean.ui.theme.StatusWarningAmber
import com.marghich.goclean.ui.theme.StatusWarningAmberBg
import com.marghich.goclean.ui.theme.TextSecondary
import com.marghich.goclean.ui.viewmodel.GoCleanUiState
import com.marghich.goclean.ui.viewmodel.PermissionRationaleType

@Composable
fun SettingsScreen(
    uiState: GoCleanUiState,
    onBack: () -> Unit,
    onRequestPermission: (PermissionRationaleType) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianRadialBg)
            .statusBarsPadding()
    ) {
        GoCleanTopBar(
            title = "الإعدادات وحول التطبيق",
            icon = Icons.Rounded.Settings,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            Text("الصلاحيات والوصول", style = MaterialTheme.typography.titleMedium, color = GoldLight)

            PermissionStatusRow(
                icon = Icons.Rounded.FolderOpen,
                title = "إدارة جميع الملفات",
                subtitle = "فحص ملفات APK، المجلدات الفارغة، وسائط واتساب وتيليغرام",
                granted = uiState.permissions.hasAllFilesAccess,
                onClick = { onRequestPermission(PermissionRationaleType.ALL_FILES) }
            )
            PermissionStatusRow(
                icon = Icons.Rounded.PhotoLibrary,
                title = "الوصول إلى الصور والفيديو",
                subtitle = "اكتشاف الصور المكررة والمموهة ولقطات الشاشة وضغط الفيديو",
                granted = uiState.permissions.hasMediaAccess,
                onClick = { onRequestPermission(PermissionRationaleType.MEDIA) }
            )
            PermissionStatusRow(
                icon = Icons.Rounded.QueryStats,
                title = "إحصائيات استخدام التطبيقات",
                subtitle = "تحديد التطبيقات المهملة منذ 30/60/90 يوماً",
                granted = uiState.permissions.hasUsageStatsAccess,
                onClick = { onRequestPermission(PermissionRationaleType.USAGE_STATS) }
            )

            Spacer(modifier = Modifier.height(4.dp))
            Text("حول التطبيق", style = MaterialTheme.typography.titleMedium, color = GoldLight)

            // Prominent Signature & About Card
            LuxuryCard(modifier = Modifier.fillMaxWidth(), highlighted = true, cornerRadius = 20.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GoCleanShieldLogo(size = 62.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Go Clean",
                        style = MaterialTheme.typography.headlineMedium,
                        color = GoldLight
                    )
                    Text(
                        "تنظيف وحماية ذكية • الإصدار ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneSubtle
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = DividerGold)
                    Spacer(modifier = Modifier.height(14.dp))
                    PersistentSignatureFooter(prominent = true)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "تطبيق أندرويد أصلي يعمل محلياً بالكامل دون إرسال أي بيانات أو صور خارج جهازك.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            LuxuryCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 14.dp) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        "الحذف الآمن مفعّل دائماً: يعرض Go Clean عدد العناصر والحجم الفعلي قبل تنفيذ أي حذف.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = ChampagneText
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    LuxuryCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 14.dp, onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                Text(subtitle, color = TextSecondary, fontSize = 11.sp)
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPillBadge(
                text = if (granted) "مفعّلة" else "مطلوبة",
                textColor = if (granted) StatusSafeGreen else StatusWarningAmber,
                backgroundColor = if (granted) StatusSafeGreenBg else StatusWarningAmberBg
            )
        }
    }
}
