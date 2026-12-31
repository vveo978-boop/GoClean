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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.marghich.goclean.domain.model.formatBytes
import com.marghich.goclean.ui.components.GoCleanTopBar
import com.marghich.goclean.ui.components.GoldPrimaryButton
import com.marghich.goclean.ui.components.LuxuryCard
import com.marghich.goclean.ui.theme.ChampagneSubtle
import com.marghich.goclean.ui.theme.GoldLight
import com.marghich.goclean.ui.theme.GoldPrimary
import com.marghich.goclean.ui.theme.GoldRadiant
import com.marghich.goclean.ui.theme.ObsidianBlack
import com.marghich.goclean.ui.theme.ObsidianRadialBg
import com.marghich.goclean.ui.theme.PureWhite
import com.marghich.goclean.ui.theme.TextSecondary
import com.marghich.goclean.ui.viewmodel.GoCleanUiState

@Composable
fun DuplicatePhotosScreen(
    uiState: GoCleanUiState,
    onBack: () -> Unit,
    onScan: () -> Unit,
    onToggleItem: (String, Long) -> Unit,
    onDeleteSelected: () -> Unit
) {
    LaunchedEffect(Unit) {
        if (uiState.duplicateGroups.isEmpty() && !uiState.isScanningPhotos) onScan()
    }

    val selectedCount = uiState.duplicateGroups.sumOf { g -> g.items.count { it.isSelected } }
    val selectedBytes = uiState.duplicateGroups.sumOf { g -> g.items.filter { it.isSelected }.sumOf { it.sizeBytes } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianRadialBg)
            .statusBarsPadding()
    ) {
        GoCleanTopBar(
            title = "الصور المكررة والمموهة",
            icon = Icons.Rounded.Collections,
            onBack = onBack,
            trailingAction = {
                IconButton(onClick = onScan) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "فحص", tint = GoldPrimary)
                }
            }
        )

        if (uiState.isScanningPhotos) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = GoldRadiant)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("جارٍ تحليل الصور واكتشاف التكرار والضبابية...", color = ChampagneSubtle)
                }
            }
        } else if (uiState.duplicateGroups.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Collections, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(52.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (!uiState.permissions.hasMediaAccess) {
                            "يرجى منح صلاحية الوصول للصور لبدء الفحص."
                        } else {
                            "رائع! لم يتم العثور على صور مكررة أو مموهة."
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.duplicateGroups, key = { it.groupId }) { group ->
                    LuxuryCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(group.titleAr, color = GoldLight, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    "توفير ${formatBytes(group.reclaimableBytes)}",
                                    color = ChampagneSubtle,
                                    fontSize = 12.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(group.items, key = { it.id }) { item ->
                                    Box(
                                        modifier = Modifier
                                            .size(106.dp)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(
                                                width = if (item.isSelected) 2.dp else 1.dp,
                                                color = if (item.isSelected) GoldRadiant else GoldPrimary.copy(alpha = 0.25f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable { onToggleItem(group.groupId, item.id) }
                                    ) {
                                        AsyncImage(
                                            model = item.uri,
                                            contentDescription = item.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (item.isSelected) GoldRadiant
                                                    else ObsidianBlack.copy(alpha = 0.65f)
                                                )
                                                .border(1.dp, GoldLight, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (item.isSelected) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, tint = ObsidianBlack, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .fillMaxWidth()
                                                .background(ObsidianBlack.copy(alpha = 0.72f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(formatBytes(item.sizeBytes), color = PureWhite, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                GoldPrimaryButton(
                    text = "حذف المحدد ($selectedCount) • ${formatBytes(selectedBytes)}",
                    icon = Icons.Rounded.DeleteOutline,
                    enabled = selectedCount > 0,
                    onClick = onDeleteSelected
                )
            }
        }
    }
}
