package com.marghich.goclean.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marghich.goclean.domain.model.formatBytes
import com.marghich.goclean.ui.components.GoCleanTopBar
import com.marghich.goclean.ui.components.GoldPrimaryButton
import com.marghich.goclean.ui.components.LuxuryCard
import com.marghich.goclean.ui.theme.ChampagneSubtle
import com.marghich.goclean.ui.theme.ChampagneText
import com.marghich.goclean.ui.theme.GoldBorder
import com.marghich.goclean.ui.theme.GoldLight
import com.marghich.goclean.ui.theme.GoldPrimary
import com.marghich.goclean.ui.theme.GoldRadiant
import com.marghich.goclean.ui.theme.ObsidianBlack
import com.marghich.goclean.ui.theme.ObsidianRadialBg
import com.marghich.goclean.ui.theme.PureWhite
import com.marghich.goclean.ui.theme.StatusWarningAmber
import com.marghich.goclean.ui.theme.TextSecondary
import com.marghich.goclean.ui.viewmodel.GoCleanUiState

@Composable
fun UnusedAppsScreen(
    uiState: GoCleanUiState,
    onBack: () -> Unit,
    onFilterChange: (Int) -> Unit,
    onScan: () -> Unit,
    onRequestUsagePermission: () -> Unit,
    onToggleApp: (String) -> Unit,
    onUninstallSingle: (String) -> Unit,
    onBulkUninstall: () -> Unit
) {
    LaunchedEffect(Unit) {
        if (uiState.unusedApps.isEmpty() && !uiState.isScanningUnusedApps) onScan()
    }

    val selectedCount = uiState.unusedApps.count { it.isSelected }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianRadialBg)
            .statusBarsPadding()
    ) {
        GoCleanTopBar(
            title = "التطبيقات المهملة والخاملة",
            icon = Icons.Rounded.GridView,
            onBack = onBack,
            trailingAction = {
                IconButton(onClick = onScan) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "فحص", tint = GoldPrimary)
                }
            }
        )

        if (!uiState.permissions.hasUsageStatsAccess) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                LuxuryCard(
                    modifier = Modifier.fillMaxWidth(),
                    highlighted = true,
                    onClick = onRequestUsagePermission
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.QueryStats, contentDescription = null, tint = StatusWarningAmber)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("فعّل صلاحية إحصائيات الاستخدام", color = GoldLight, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("لعرض تاريخ آخر فتح فعلي لكل تطبيق وحساب حجمه بدقة.", color = ChampagneSubtle, fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }

        // Day filter chips (30 / 60 / 90+)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(30, 60, 90).forEach { days ->
                val selected = uiState.unusedDaysFilter == days
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) GoldPrimary.copy(alpha = 0.25f) else com.marghich.goclean.ui.theme.GraphiteCard)
                        .border(1.dp, if (selected) GoldRadiant else GoldBorder.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                        .clickable { onFilterChange(days) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+$days يوماً",
                        color = if (selected) GoldLight else ChampagneSubtle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        if (uiState.isScanningUnusedApps) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GoldRadiant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.unusedApps, key = { it.packageName }) { app ->
                    LuxuryCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onToggleApp(app.packageName) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = app.isSelected,
                                onCheckedChange = { onToggleApp(app.packageName) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = GoldRadiant,
                                    checkmarkColor = ObsidianBlack,
                                    uncheckedColor = GoldBorder
                                )
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.appName, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    "غير مستخدم منذ ${app.daysUnused} يوم • ${formatBytes(app.sizeBytes)}",
                                    color = TextSecondary,
                                    fontSize = 11.5.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(GoldPrimary.copy(alpha = 0.16f))
                                    .border(1.dp, GoldBorder.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                    .clickable { onUninstallSingle(app.packageName) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text("إزالة", color = GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            if (selectedCount > 0) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    GoldPrimaryButton(
                        text = "إزالة التطبيقات المحددة ($selectedCount)",
                        icon = Icons.Rounded.DeleteOutline,
                        onClick = onBulkUninstall
                    )
                }
            }
        }
    }
}
