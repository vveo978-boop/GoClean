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
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.marghich.goclean.domain.model.VideoCompressionPreset
import com.marghich.goclean.domain.model.VideoItem
import com.marghich.goclean.domain.model.formatBytes
import com.marghich.goclean.ui.components.GoCleanTopBar
import com.marghich.goclean.ui.components.GoldPrimaryButton
import com.marghich.goclean.ui.components.LuxuryCard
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
import com.marghich.goclean.ui.theme.TextSecondary
import com.marghich.goclean.ui.viewmodel.GoCleanUiState

@Composable
fun RamAndVideoScreen(
    uiState: GoCleanUiState,
    onBack: () -> Unit,
    onBoostRam: () -> Unit,
    onScanVideos: () -> Unit,
    onCompressVideo: (VideoItem, VideoCompressionPreset) -> Unit
) {
    var selectedPreset by remember { mutableStateOf(VideoCompressionPreset.BALANCED) }

    LaunchedEffect(Unit) {
        if (uiState.videos.isEmpty() && !uiState.isScanningVideos) onScanVideos()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianRadialBg)
            .statusBarsPadding()
    ) {
        GoCleanTopBar(
            title = "ضغط الفيديو ومسرّع الرام",
            icon = Icons.Rounded.VideoLibrary,
            onBack = onBack,
            trailingAction = {
                IconButton(onClick = onScanVideos) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "فحص", tint = GoldPrimary)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // RAM Boost Card
            item {
                LuxuryCard(modifier = Modifier.fillMaxWidth(), highlighted = true, cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = GoldRadiant, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("مسرّع الذاكرة (RAM)", style = MaterialTheme.typography.titleMedium, color = GoldLight)
                            }
                            Text(
                                "${uiState.ramOverview.usedPercent}%",
                                style = MaterialTheme.typography.headlineMedium,
                                color = GoldRadiant
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { uiState.ramOverview.usedPercent / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                            color = GoldRadiant,
                            trackColor = ObsidianBlack
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "المتاح: ${formatBytes(uiState.ramOverview.availableBytes)} من ${formatBytes(uiState.ramOverview.totalBytes)}",
                            color = ChampagneSubtle,
                            fontSize = 12.sp
                        )
                        if (uiState.lastRamBoostMessageAr != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(uiState.lastRamBoostMessageAr, color = StatusSafeGreen, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        GoldPrimaryButton(
                            text = if (uiState.isBoostingRam) "جارٍ التحسين..." else "تسريع الرام الآن",
                            icon = Icons.Rounded.RocketLaunch,
                            enabled = !uiState.isBoostingRam,
                            onClick = onBoostRam
                        )
                    }
                }
            }

            // Video Compression Preset Selector
            item {
                Column {
                    Text(
                        "ضغط الفيديو والملفات الضخمة",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldLight
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VideoCompressionPreset.entries.forEach { preset ->
                            val selected = selectedPreset == preset
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) GoldPrimary.copy(alpha = 0.25f) else GraphiteCard)
                                    .border(1.dp, if (selected) GoldRadiant else GoldBorder.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                    .clickable { selectedPreset = preset }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    preset.labelAr,
                                    color = if (selected) GoldLight else ChampagneSubtle,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.isCompressingVideo) {
                item {
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("جارٍ ضغط الفيديو على الجهاز...", color = GoldLight, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { uiState.videoCompressionProgress },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                                color = GoldRadiant,
                                trackColor = ObsidianBlack
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("${(uiState.videoCompressionProgress * 100).toInt()}%", color = ChampagneSubtle, fontSize = 12.sp)
                        }
                    }
                }
            }

            if (uiState.isScanningVideos) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GoldRadiant)
                    }
                }
            } else if (uiState.videos.isEmpty()) {
                item {
                    Text(
                        if (!uiState.permissions.hasMediaAccess) "يرجى منح صلاحية الوصول إلى الفيديو لعرض الملفات الضخمة."
                        else "لا توجد فيديوهات كبيرة في المعرض حالياً.",
                        color = ChampagneSubtle,
                        fontSize = 13.sp
                    )
                }
            } else {
                items(uiState.videos, key = { it.id }) { video ->
                    val estOutput = (video.sizeBytes * selectedPreset.estimatedRatio).toLong()
                    LuxuryCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = video.uri,
                                contentDescription = video.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, GoldBorder.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(video.displayName, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("الأصلي: ${formatBytes(video.sizeBytes)}", color = TextSecondary, fontSize = 11.5.sp)
                                Text("التقدير بعد الضغط: ~${formatBytes(estOutput)}", color = StatusSafeGreen, fontSize = 11.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GoldPrimary.copy(alpha = 0.22f))
                                    .border(1.dp, GoldBorder, RoundedCornerShape(10.dp))
                                    .clickable(enabled = !uiState.isCompressingVideo) {
                                        onCompressVideo(video, selectedPreset)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Compress, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ضغط", color = GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
