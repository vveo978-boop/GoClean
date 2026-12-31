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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marghich.goclean.domain.model.MessagingSource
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
import com.marghich.goclean.ui.theme.TextSecondary
import com.marghich.goclean.ui.viewmodel.GoCleanUiState

@Composable
fun MessagingMediaScreen(
    uiState: GoCleanUiState,
    onBack: () -> Unit,
    onSourceChange: (MessagingSource) -> Unit,
    onScan: () -> Unit,
    onToggleItem: (String) -> Unit,
    onDeleteSelected: () -> Unit
) {
    LaunchedEffect(Unit) {
        if (uiState.messagingMedia.isEmpty() && !uiState.isScanningMessaging) onScan()
    }

    val filtered = uiState.messagingMedia.filter { it.source == uiState.messagingSourceFilter }
    val selectedCount = filtered.count { it.isSelected }
    val selectedBytes = filtered.filter { it.isSelected }.sumOf { it.sizeBytes }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianRadialBg)
            .statusBarsPadding()
    ) {
        GoCleanTopBar(
            title = "تنظيف واتساب وتيليغرام",
            icon = Icons.Rounded.ChatBubbleOutline,
            onBack = onBack,
            trailingAction = {
                IconButton(onClick = onScan) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "فحص", tint = GoldPrimary)
                }
            }
        )

        // Safety reassurance banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(StatusSafeGreenBg)
                .border(0.8.dp, StatusSafeGreen.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = StatusSafeGreen, modifier = Modifier.size(18.dp))
            Text(
                "المحادثات النصية ونسخ الاحتياطي محمية تماماً — الفحص للوسائط والذاكرة المؤقتة فقط.",
                color = StatusSafeGreen,
                fontSize = 11.5.sp
            )
        }

        // Source Tabs (WhatsApp / Telegram)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MessagingSource.entries.forEach { src ->
                val selected = uiState.messagingSourceFilter == src
                val srcCount = uiState.messagingMedia.count { it.source == src }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) GoldPrimary.copy(alpha = 0.25f) else GraphiteCard)
                        .border(1.dp, if (selected) GoldRadiant else GoldBorder.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .clickable { onSourceChange(src) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "${src.labelAr} ($srcCount)",
                        color = if (selected) GoldLight else ChampagneSubtle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    )
                }
            }
        }

        if (uiState.isScanningMessaging) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GoldRadiant)
            }
        } else if (filtered.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (!uiState.permissions.hasAllFilesAccess) {
                            "يرجى منح صلاحية الوصول إلى الملفات لفحص وسائط ${uiState.messagingSourceFilter.labelAr}."
                        } else {
                            "لا توجد وسائط مؤقتة أو مكررة في ${uiState.messagingSourceFilter.labelAr} حالياً."
                        },
                        color = ChampagneSubtle,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    GoldPrimaryButton(text = "إعادة الفحص", onClick = onScan)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.path }) { item ->
                    LuxuryCard(modifier = Modifier.fillMaxWidth(), onClick = { onToggleItem(item.path) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.isSelected,
                                onCheckedChange = { onToggleItem(item.path) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = GoldRadiant,
                                    checkmarkColor = ObsidianBlack,
                                    uncheckedColor = GoldBorder
                                )
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.name,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.category.labelAr, color = TextSecondary, fontSize = 11.5.sp)
                                    Text("• ${formatBytes(item.sizeBytes)}", color = GoldLight, fontSize = 11.5.sp)
                                    if (item.isDuplicate) {
                                        StatusPillBadge("مكرر", GoldLight, GoldPrimary.copy(alpha = 0.2f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                GoldPrimaryButton(
                    text = "تنظيف المحدد ($selectedCount) • ${formatBytes(selectedBytes)}",
                    icon = Icons.Rounded.DeleteOutline,
                    enabled = selectedCount > 0,
                    onClick = onDeleteSelected
                )
            }
        }
    }
}
