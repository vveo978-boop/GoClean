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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marghich.goclean.domain.model.formatBytes
import com.marghich.goclean.ui.components.GoCleanTopBar
import com.marghich.goclean.ui.components.GoldPrimaryButton
import com.marghich.goclean.ui.components.LuxuryCard
import com.marghich.goclean.ui.components.StatusPillBadge
import com.marghich.goclean.ui.theme.ChampagneSubtle
import com.marghich.goclean.ui.theme.GoldBorder
import com.marghich.goclean.ui.theme.GoldLight
import com.marghich.goclean.ui.theme.GoldPrimary
import com.marghich.goclean.ui.theme.GoldRadiant
import com.marghich.goclean.ui.theme.GraphiteCard
import com.marghich.goclean.ui.theme.ObsidianBlack
import com.marghich.goclean.ui.theme.ObsidianRadialBg
import com.marghich.goclean.ui.theme.PureWhite
import com.marghich.goclean.ui.theme.StatusSafeGreen
import com.marghich.goclean.ui.theme.StatusSafeGreenBg
import com.marghich.goclean.ui.theme.StatusWarningAmber
import com.marghich.goclean.ui.theme.StatusWarningAmberBg
import com.marghich.goclean.ui.theme.TextSecondary
import com.marghich.goclean.ui.viewmodel.GoCleanUiState

@Composable
fun ApkAndFoldersScreen(
    initialTab: Int = 0, // 0 = APKs, 1 = Empty Folders
    uiState: GoCleanUiState,
    onBack: () -> Unit,
    onScan: () -> Unit,
    onToggleApk: (String) -> Unit,
    onToggleFolder: (String) -> Unit,
    onDeleteApks: () -> Unit,
    onDeleteFolders: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }

    LaunchedEffect(Unit) {
        if (uiState.apkGhosts.isEmpty() && uiState.emptyFolders.isEmpty() && !uiState.isScanningApks) {
            onScan()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianRadialBg)
            .statusBarsPadding()
    ) {
        GoCleanTopBar(
            title = if (selectedTab == 0) "صائد ملفات APK" else "المجلدات الفارغة",
            icon = if (selectedTab == 0) Icons.Rounded.Memory else Icons.Rounded.FolderOpen,
            onBack = onBack,
            trailingAction = {
                IconButton(onClick = onScan) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "فحص", tint = GoldPrimary)
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf("ملفات APK (${uiState.apkGhosts.size})", "مجلدات فارغة (${uiState.emptyFolders.size})")
                .forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) GoldPrimary.copy(alpha = 0.25f) else GraphiteCard)
                            .border(1.dp, if (active) GoldRadiant else GoldBorder.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .clickable { selectedTab = idx }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = if (active) GoldLight else ChampagneSubtle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
        }

        if (uiState.isScanningApks || uiState.isScanningEmptyFolders) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GoldRadiant)
            }
        } else if (selectedTab == 0) {
            if (uiState.apkGhosts.isEmpty()) {
                EmptyStateMessage(
                    text = if (!uiState.permissions.hasAllFilesAccess) "يرجى منح صلاحية إدارة الملفات للبحث عن ملفات APK."
                    else "لا توجد ملفات APK متبقية على الجهاز.",
                    onScan = onScan,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.apkGhosts, key = { it.path }) { apk ->
                        LuxuryCard(modifier = Modifier.fillMaxWidth(), onClick = { onToggleApk(apk.path) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = apk.isSelected,
                                    onCheckedChange = { onToggleApk(apk.path) },
                                    colors = CheckboxDefaults.colors(checkedColor = GoldRadiant, checkmarkColor = ObsidianBlack, uncheckedColor = GoldBorder)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(apk.name, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(formatBytes(apk.sizeBytes), color = GoldLight, fontSize = 11.5.sp)
                                        StatusPillBadge(
                                            text = if (apk.isInstalled) "مثبّت" else "متبقي غير مثبّت",
                                            textColor = if (apk.isInstalled) StatusSafeGreen else StatusWarningAmber,
                                            backgroundColor = if (apk.isInstalled) StatusSafeGreenBg else StatusWarningAmberBg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                val sel = uiState.apkGhosts.filter { it.isSelected }
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    GoldPrimaryButton(
                        text = "حذف APK المحدد (${sel.size}) • ${formatBytes(sel.sumOf { it.sizeBytes })}",
                        icon = Icons.Rounded.DeleteOutline,
                        enabled = sel.isNotEmpty(),
                        onClick = onDeleteApks
                    )
                }
            }
        } else {
            if (uiState.emptyFolders.isEmpty()) {
                EmptyStateMessage(
                    text = if (!uiState.permissions.hasAllFilesAccess) "يرجى منح صلاحية إدارة الملفات للبحث عن المجلدات الفارغة."
                    else "رائع! لا توجد مجلدات فارغة مهملة.",
                    onScan = onScan,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.emptyFolders, key = { it.path }) { folder ->
                        LuxuryCard(modifier = Modifier.fillMaxWidth(), onClick = { onToggleFolder(folder.path) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = folder.isSelected,
                                    onCheckedChange = { onToggleFolder(folder.path) },
                                    colors = CheckboxDefaults.colors(checkedColor = GoldRadiant, checkmarkColor = ObsidianBlack, uncheckedColor = GoldBorder)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folder.name, color = PureWhite, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("مجلد فارغ", color = TextSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
                val selCount = uiState.emptyFolders.count { it.isSelected }
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    GoldPrimaryButton(
                        text = "إزالة المجلدات الفارغة ($selCount)",
                        icon = Icons.Rounded.DeleteOutline,
                        enabled = selCount > 0,
                        onClick = onDeleteFolders
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyStateMessage(
    text: String,
    onScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text, color = ChampagneSubtle, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(14.dp))
            GoldPrimaryButton(text = "فحص الآن", onClick = onScan)
        }
    }
}
