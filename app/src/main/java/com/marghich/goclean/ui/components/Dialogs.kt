package com.marghich.goclean.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.marghich.goclean.domain.model.SafeDeleteRequest
import com.marghich.goclean.domain.model.SwipeSessionSummary
import com.marghich.goclean.domain.model.VideoCompressionResult
import com.marghich.goclean.domain.model.formatBytes
import com.marghich.goclean.ui.theme.ChampagneText
import com.marghich.goclean.ui.theme.GoldBorder
import com.marghich.goclean.ui.theme.GoldLight
import com.marghich.goclean.ui.theme.GoldPrimary
import com.marghich.goclean.ui.theme.GoldRadiant
import com.marghich.goclean.ui.theme.GraphiteCard
import com.marghich.goclean.ui.theme.ObsidianBlack
import com.marghich.goclean.ui.theme.PureWhite
import com.marghich.goclean.ui.theme.StatusDangerRed
import com.marghich.goclean.ui.theme.StatusDangerRedBg
import com.marghich.goclean.ui.theme.StatusSafeGreen
import com.marghich.goclean.ui.theme.StatusSafeGreenBg
import com.marghich.goclean.ui.theme.TextSecondary
import com.marghich.goclean.ui.viewmodel.PermissionRationaleType

@Composable
private fun LuxuryDialogContainer(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(GraphiteCard)
                .border(1.2.dp, GoldBorder.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                .padding(20.dp)
        ) {
            content()
        }
    }
}

/**
 * Strictly Safe-Delete Confirmation Modal showing exact item count and MB/GB freed.
 */
@Composable
fun SafeDeleteConfirmationDialog(
    request: SafeDeleteRequest,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    LuxuryDialogContainer(onDismiss = onDismiss) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(StatusDangerRedBg)
                    .border(1.dp, StatusDangerRed.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = StatusDangerRed,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = request.titleAr,
                style = MaterialTheme.typography.titleLarge,
                color = ChampagneText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = request.descriptionAr,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            LuxuryCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("عدد العناصر", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            "${request.itemCount}",
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldLight
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("المساحة المحررة", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            if (request.totalBytes > 0L) formatBytes(request.totalBytes) else "تنظيم مجلدات",
                            style = MaterialTheme.typography.titleLarge,
                            color = StatusSafeGreen
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = ButtonDefaults.outlinedButtonBorder.copy(
                        brush = SolidColor(GoldBorder.copy(alpha = 0.6f))
                    )
                ) {
                    Text("إلغاء", color = ChampagneText, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusDangerRed,
                        contentColor = PureWhite
                    )
                ) {
                    Text("تأكيد الحذف", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Arabic Permission Rationale Dialog for All Files, Media, and Usage Stats permissions.
 */
@Composable
fun PermissionRationaleDialog(
    type: PermissionRationaleType,
    onGrant: () -> Unit,
    onDismiss: () -> Unit
) {
    val icon: ImageVector
    val title: String
    val desc: String

    when (type) {
        PermissionRationaleType.ALL_FILES -> {
            icon = Icons.Rounded.FolderOpen
            title = "صلاحية الوصول إلى الملفات"
            desc = "يحتاج Go Clean إلى صلاحية إدارة الملفات لفحص ملفات APK المتبقية، المجلدات الفارغة، وسائط واتساب وتيليغرام، والملفات المشبوهة. لا يتم حذف أي ملف دون موافقتك المباشرة."
        }
        PermissionRationaleType.USAGE_STATS -> {
            icon = Icons.Rounded.QueryStats
            title = "صلاحية إحصائيات الاستخدام"
            desc = "لتحديد التطبيقات المهملة وغير المستخدمة منذ 30 أو 60 أو 90 يوماً بدقة وحساب حجمها الفعلي، يرجى تفعيل صلاحية الوصول إلى بيانات الاستخدام من إعدادات الجهاز."
        }
        PermissionRationaleType.MEDIA -> {
            icon = Icons.Rounded.PhotoLibrary
            title = "صلاحية الوصول إلى الصور والفيديو"
            desc = "يحتاج Go Clean إلى قراءة معرض الوسائط لاكتشاف الصور المكررة والمموهة، لقطات الشاشة القديمة، وفرز الصور عبر ميزة التصفية السريعة (Swipe-to-Clean)."
        }
    }

    LuxuryDialogContainer(onDismiss = onDismiss) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(GoldPrimary.copy(alpha = 0.14f))
                    .border(1.dp, GoldPrimary.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = GoldRadiant, modifier = Modifier.size(28.dp))
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, color = ChampagneText, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(8.dp))
            Text(desc, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(18.dp))
            GoldPrimaryButton(text = "منح الصلاحية الآن", icon = Icons.Rounded.Security, onClick = onGrant)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().height(42.dp),
                shape = RoundedCornerShape(12.dp),
                border = ButtonDefaults.outlinedButtonBorder.copy(
                    brush = SolidColor(GoldBorder.copy(alpha = 0.45f))
                )
            ) {
                Text("لاحقاً", color = ChampagneText)
            }
        }
    }
}

/**
 * Smart cleaning live progress modal.
 */
@Composable
fun SmartCleanProgressDialog(
    progress: Float,
    statusText: String
) {
    Dialog(onDismissRequest = {}) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(GraphiteCard)
                .border(1.2.dp, GoldBorder, RoundedCornerShape(22.dp))
                .padding(24.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                GoCleanShieldLogo(size = 54.dp)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "التنظيف الذكي جارٍ...",
                    style = MaterialTheme.typography.titleLarge,
                    color = GoldLight
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ChampagneText,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = GoldRadiant,
                    trackColor = ObsidianBlack
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldLight
                )
            }
        }
    }
}

/**
 * Summary modal displayed when Swipe-to-Clean stack finishes.
 */
@Composable
fun SwipeSummaryDialog(
    summary: SwipeSessionSummary,
    onConfirmDelete: () -> Unit,
    onUndo: () -> Unit,
    onDismiss: () -> Unit
) {
    LuxuryDialogContainer(onDismiss = onDismiss) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(StatusSafeGreenBg)
                    .border(1.dp, StatusSafeGreen.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusSafeGreen, modifier = Modifier.size(30.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("اكتمل الفرز السريع!", style = MaterialTheme.typography.titleLarge, color = ChampagneText)
            Spacer(modifier = Modifier.height(12.dp))
            LuxuryCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("تم الاحتفاظ", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("${summary.keptCount}", style = MaterialTheme.typography.headlineMedium, color = StatusSafeGreen)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("للحذف", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("${summary.deletedCount}", style = MaterialTheme.typography.headlineMedium, color = StatusDangerRed)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("ستوفر", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(formatBytes(summary.pendingDeleteBytes), style = MaterialTheme.typography.titleLarge, color = GoldLight)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            if (summary.deletedCount > 0) {
                GoldPrimaryButton(text = "مراجعة وحذف (${summary.deletedCount})", onClick = onConfirmDelete)
                Spacer(modifier = Modifier.height(8.dp))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onUndo,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = ButtonDefaults.outlinedButtonBorder.copy(brush = SolidColor(GoldBorder.copy(alpha = 0.5f)))
                ) {
                    Text("تراجع", color = GoldLight)
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = ButtonDefaults.outlinedButtonBorder.copy(brush = SolidColor(GoldBorder.copy(alpha = 0.5f)))
                ) {
                    Text("إغلاق", color = ChampagneText)
                }
            }
        }
    }
}

/**
 * Preview result modal after compressing a video, offering safe deletion of the original.
 */
@Composable
fun VideoCompressionResultDialog(
    result: VideoCompressionResult,
    onDeleteOriginal: () -> Unit,
    onKeepBoth: () -> Unit
) {
    LuxuryDialogContainer(onDismiss = onKeepBoth) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusSafeGreen, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text("تم ضغط الفيديو بنجاح", style = MaterialTheme.typography.titleLarge, color = ChampagneText)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                result.sourceVideo.displayName,
                style = MaterialTheme.typography.bodyMedium,
                color = GoldLight,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            LuxuryCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الحجم الأصلي:", color = TextSecondary, fontSize = 13.sp)
                        Text(formatBytes(result.originalBytes), color = PureWhite, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الحجم المضغوط:", color = TextSecondary, fontSize = 13.sp)
                        Text(formatBytes(result.compressedBytes), color = StatusSafeGreen, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("المساحة الموفرة:", color = TextSecondary, fontSize = 13.sp)
                        Text("${formatBytes(result.savedBytes)} (${result.savedPercent}%)", color = GoldRadiant, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                "تم حفظ النسخة الجديدة في Movies/GoClean_Compressed. يمكنك الآن حذف الفيديو الأصلي بأمان أو الاحتفاظ بالنسختين.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            GoldPrimaryButton(text = "حذف النسخة الأصلية", icon = Icons.Rounded.DeleteForever, onClick = onDeleteOriginal)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onKeepBoth,
                modifier = Modifier.fillMaxWidth().height(42.dp),
                shape = RoundedCornerShape(12.dp),
                border = ButtonDefaults.outlinedButtonBorder.copy(brush = SolidColor(GoldBorder.copy(alpha = 0.5f)))
            ) {
                Text("الاحتفاظ بالنسختين", color = ChampagneText)
            }
        }
    }
}
