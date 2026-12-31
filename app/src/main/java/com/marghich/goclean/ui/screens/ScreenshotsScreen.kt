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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.marghich.goclean.ui.theme.ChampagneSubtle
import com.marghich.goclean.ui.theme.GoldBorder
import com.marghich.goclean.ui.theme.GoldLight
import com.marghich.goclean.ui.theme.GoldPrimary
import com.marghich.goclean.ui.theme.GoldRadiant
import com.marghich.goclean.ui.theme.GraphiteCard
import com.marghich.goclean.ui.theme.ObsidianBlack
import com.marghich.goclean.ui.theme.ObsidianRadialBg
import com.marghich.goclean.ui.theme.PureWhite
import com.marghich.goclean.ui.viewmodel.GoCleanUiState

@Composable
fun ScreenshotsScreen(
    uiState: GoCleanUiState,
    onBack: () -> Unit,
    onFilterChange: (Int) -> Unit,
    onScan: () -> Unit,
    onToggle: (Long) -> Unit,
    onDeleteSelected: () -> Unit
) {
    LaunchedEffect(Unit) {
        if (uiState.screenshots.isEmpty() && !uiState.isScanningScreenshots) onScan()
    }

    val selectedCount = uiState.screenshots.count { it.isSelected }
    val selectedBytes = uiState.screenshots.filter { it.isSelected }.sumOf { it.sizeBytes }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianRadialBg)
            .statusBarsPadding()
    ) {
        GoCleanTopBar(
            title = "لقطات الشاشة المؤقتة والقديمة",
            icon = Icons.Rounded.Screenshot,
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
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(7, 14, 30).forEach { days ->
                val selected = uiState.screenshotDaysFilter == days
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) GoldPrimary.copy(alpha = 0.25f) else GraphiteCard)
                        .border(1.dp, if (selected) GoldRadiant else GoldBorder.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                        .clickable { onFilterChange(days) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "أقدم من $days يوم",
                        color = if (selected) GoldLight else ChampagneSubtle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (uiState.isScanningScreenshots) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GoldRadiant)
            }
        } else if (uiState.screenshots.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Screenshot, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(50.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (!uiState.permissions.hasMediaAccess) {
                            "يرجى منح صلاحية الصور للبحث عن لقطات الشاشة القديمة."
                        } else {
                            "لا توجد لقطات شاشة أقدم من ${uiState.screenshotDaysFilter} يوم."
                        },
                        color = ChampagneSubtle,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    GoldPrimaryButton(text = "إعادة الفحص", onClick = onScan)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.screenshots, key = { it.id }) { shot ->
                    Box(
                        modifier = Modifier
                            .aspectRatio(0.78f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (shot.isSelected) 2.dp else 1.dp,
                                color = if (shot.isSelected) GoldRadiant else GoldBorder.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onToggle(shot.id) }
                    ) {
                        AsyncImage(
                            model = shot.uri,
                            contentDescription = shot.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (shot.isSelected) GoldRadiant else ObsidianBlack.copy(alpha = 0.65f))
                                .border(1.dp, GoldLight, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (shot.isSelected) {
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
                            Text(formatBytes(shot.sizeBytes), color = PureWhite, fontSize = 10.sp)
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
