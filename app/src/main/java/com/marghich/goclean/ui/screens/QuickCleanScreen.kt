package com.marghich.goclean.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.marghich.goclean.domain.model.MediaItem
import com.marghich.goclean.domain.model.SwipeDecision
import com.marghich.goclean.domain.model.formatBytes
import com.marghich.goclean.ui.components.GoCleanTopBar
import com.marghich.goclean.ui.components.GoldPrimaryButton
import com.marghich.goclean.ui.components.GoldToggleSwitch
import com.marghich.goclean.ui.components.LuxuryCard
import com.marghich.goclean.ui.navigation.NavRoutes
import com.marghich.goclean.ui.theme.ChampagneSubtle
import com.marghich.goclean.ui.theme.ChampagneText
import com.marghich.goclean.ui.theme.GoldBorder
import com.marghich.goclean.ui.theme.GoldLight
import com.marghich.goclean.ui.theme.GoldPrimary
import com.marghich.goclean.ui.theme.ObsidianBlack
import com.marghich.goclean.ui.theme.ObsidianRadialBg
import com.marghich.goclean.ui.theme.PureWhite
import com.marghich.goclean.ui.theme.StatusDangerRed
import com.marghich.goclean.ui.theme.StatusSafeGreen
import com.marghich.goclean.ui.theme.TextSecondary
import com.marghich.goclean.ui.viewmodel.GoCleanUiState
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun QuickCleanScreen(
    uiState: GoCleanUiState,
    onBack: () -> Unit,
    onScanPhotos: () -> Unit,
    onSwipe: (SwipeDecision) -> Unit,
    onUndo: () -> Unit,
    onConfirmSwipeDeletes: () -> Unit,
    onToggleWhatsApp: (Boolean) -> Unit,
    onToggleScreenshots: (Boolean) -> Unit,
    onToggleEmptyFolders: (Boolean) -> Unit,
    onToggleRamBoost: (Boolean) -> Unit,
    onNavigate: (String) -> Unit
) {
    LaunchedEffect(uiState.permissions.hasMediaAccess) {
        if (uiState.permissions.hasMediaAccess && uiState.swipeQueue.isEmpty() && uiState.swipeHistory.isEmpty()) {
            onScanPhotos()
        }
    }

    val waTotalBytes = uiState.messagingMedia.sumOf { it.sizeBytes }
    val emptyCount = uiState.emptyFolders.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianRadialBg)
            .statusBarsPadding()
    ) {
        GoCleanTopBar(
            title = "التصفية السريعة والخيارات المتقدمة",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Swipe-to-Clean Deck Card matching Screen 3
            LuxuryCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "التصفية السريعة (Swipe-to-Clean)",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                            color = GoldLight
                        )
                        if (uiState.swipeHistory.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(GoldPrimary.copy(alpha = 0.14f))
                                    .clickable { onUndo() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "تراجع", tint = GoldLight, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تراجع", fontSize = 11.sp, color = GoldLight, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val currentItem = uiState.swipeQueue.firstOrNull()
                    if (currentItem != null) {
                        InteractiveSwipeDeck(
                            items = uiState.swipeQueue.take(3),
                            onSwipe = onSwipe
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${currentItem.issueType.labelAr} • ${formatBytes(currentItem.sizeBytes)}",
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.5.sp),
                            color = ChampagneText
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        // Accessible tap actions alongside drag gesture
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(StatusDangerRed.copy(alpha = 0.18f))
                                    .border(1.dp, StatusDangerRed, CircleShape)
                                    .clickable { onSwipe(SwipeDecision.DELETE) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = StatusDangerRed)
                            }
                            Text(
                                text = "متبقٍ: ${uiState.swipeQueue.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(StatusSafeGreen.copy(alpha = 0.18f))
                                    .border(1.dp, StatusSafeGreen, CircleShape)
                                    .clickable { onSwipe(SwipeDecision.KEEP) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = "احتفاظ", tint = StatusSafeGreen)
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = GoldPrimary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (uiState.isScanningPhotos) {
                                    "جارٍ تحميل الصور للفرز السريع..."
                                } else if (!uiState.permissions.hasMediaAccess) {
                                    "اسمح بالوصول إلى الصور لبدء التصفية السريعة بالسحب"
                                } else {
                                    "جاهز لبدء فرز الصور المكررة والمموهة"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChampagneSubtle,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            GoldPrimaryButton(
                                text = if (uiState.swipePendingDelete.isNotEmpty()) {
                                    "حذف الصور المحددة (${uiState.swipePendingDelete.size})"
                                } else {
                                    "فحص الصور الآن"
                                },
                                onClick = {
                                    if (uiState.swipePendingDelete.isNotEmpty()) onConfirmSwipeDeletes()
                                    else onScanPhotos()
                                }
                            )
                        }
                    }

                    if (uiState.swipePendingDelete.isNotEmpty() && currentItem != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(StatusDangerRed.copy(alpha = 0.2f))
                                .border(1.dp, StatusDangerRed.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .clickable { onConfirmSwipeDeletes() }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "حذف ${uiState.swipePendingDelete.size} صورة محددة (${formatBytes(uiState.swipeSummary.pendingDeleteBytes)})",
                                color = PureWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Section Title matching Screen 3
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "أدوات وميزات متقدمة",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = GoldLight
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            AdvancedToolToggleRow(
                icon = Icons.Rounded.ChatBubbleOutline,
                title = if (waTotalBytes > 0L) "تنظيف فوري لصور الواتساب (${formatBytes(waTotalBytes)})" else "تنظيف فوري لصور الواتساب",
                checked = uiState.autoCleanWhatsAppEnabled,
                onCheckedChange = onToggleWhatsApp,
                onClick = { onNavigate(NavRoutes.MESSAGING_MEDIA) }
            )
            Spacer(modifier = Modifier.height(8.dp))
            AdvancedToolToggleRow(
                icon = Icons.Rounded.Screenshot,
                title = "حذف لقطات الشاشة القديمة (+30 يوماً)",
                checked = uiState.autoCleanScreenshotsEnabled,
                onCheckedChange = onToggleScreenshots,
                onClick = { onNavigate(NavRoutes.SCREENSHOTS) }
            )
            Spacer(modifier = Modifier.height(8.dp))
            AdvancedToolToggleRow(
                icon = Icons.Rounded.FolderOpen,
                title = if (emptyCount > 0) "إزالة مجلدات النظام الفارغة ($emptyCount مجلد)" else "إزالة مجلدات النظام الفارغة",
                checked = uiState.autoCleanEmptyFoldersEnabled,
                onCheckedChange = onToggleEmptyFolders,
                onClick = { onNavigate(NavRoutes.EMPTY_FOLDERS) }
            )
            Spacer(modifier = Modifier.height(8.dp))
            AdvancedToolToggleRow(
                icon = Icons.Rounded.RocketLaunch,
                title = "مسرّع الرام وتحسين الأداء (${uiState.ramOverview.usedPercent}%)",
                checked = uiState.ramBoostToggleEnabled,
                onCheckedChange = onToggleRamBoost,
                onClick = { onNavigate(NavRoutes.RAM_VIDEO) }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun InteractiveSwipeDeck(
    items: List<MediaItem>,
    onSwipe: (SwipeDecision) -> Unit
) {
    var dragOffsetX by remember(items.firstOrNull()?.id) { mutableFloatStateOf(0f) }
    val animOffsetX by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "swipeOffset"
    )
    val rotation = (animOffsetX / 24f).coerceIn(-16f, 16f)
    val swipeThreshold = 140f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(215.dp),
        contentAlignment = Alignment.Center
    ) {
        // Peeking Left Card (Delete Preview)
        if (items.size >= 2) {
            Box(
                modifier = Modifier
                    .width(138.dp)
                    .height(166.dp)
                    .offset(x = (-78).dp)
                    .rotate(-8f)
                    .scale(0.9f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, StatusDangerRed.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
            ) {
                AsyncImage(
                    model = items[1].uri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(0.45f)
                )
            }
        }

        // Peeking Right Card (Keep Preview)
        if (items.size >= 3) {
            Box(
                modifier = Modifier
                    .width(138.dp)
                    .height(166.dp)
                    .offset(x = 78.dp)
                    .rotate(8f)
                    .scale(0.9f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, StatusSafeGreen.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
            ) {
                AsyncImage(
                    model = items[2].uri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(0.45f)
                )
            }
        }

        // Active Top Card
        val active = items.first()
        Box(
            modifier = Modifier
                .width(168.dp)
                .height(202.dp)
                .offset { IntOffset(animOffsetX.roundToInt(), (abs(animOffsetX) * 0.08f).roundToInt()) }
                .rotate(rotation)
                .clip(RoundedCornerShape(18.dp))
                .background(ObsidianBlack)
                .border(
                    width = 1.6.dp,
                    brush = Brush.linearGradient(listOf(GoldLight, GoldBorder)),
                    shape = RoundedCornerShape(18.dp)
                )
                .pointerInput(active.id) {
                    detectDragGestures(
                        onDragEnd = {
                            when {
                                dragOffsetX < -swipeThreshold -> onSwipe(SwipeDecision.DELETE)
                                dragOffsetX > swipeThreshold -> onSwipe(SwipeDecision.KEEP)
                                else -> dragOffsetX = 0f
                            }
                        },
                        onDragCancel = { dragOffsetX = 0f },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragOffsetX += dragAmount.x
                        }
                    )
                }
        ) {
            AsyncImage(
                model = active.uri,
                contentDescription = active.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Drag Delete badge (Left)
            val deleteAlpha = ((-animOffsetX) / swipeThreshold).coerceIn(0f, 1f)
            if (deleteAlpha > 0.05f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(8.dp)
                        .alpha(deleteAlpha)
                        .clip(RoundedCornerShape(10.dp))
                        .background(StatusDangerRed.copy(alpha = 0.85f))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text("حذف", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
            // Drag Keep badge (Right)
            val keepAlpha = (animOffsetX / swipeThreshold).coerceIn(0f, 1f)
            if (keepAlpha > 0.05f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(8.dp)
                        .alpha(keepAlpha)
                        .clip(RoundedCornerShape(10.dp))
                        .background(StatusSafeGreen.copy(alpha = 0.85f))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text("احتفاظ", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // Static side hint badges matching mockup visual style
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 6.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xBB3A1416))
                .border(1.dp, StatusDangerRed, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = StatusDangerRed, modifier = Modifier.size(16.dp))
                Text("حذف", color = PureWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xBB10301E))
                .border(1.dp, StatusSafeGreen, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = StatusSafeGreen, modifier = Modifier.size(16.dp))
                Text("احتفاظ", color = PureWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AdvancedToolToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    LuxuryCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 14.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = ChampagneText
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            GoldToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
