package com.marghich.goclean.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marghich.goclean.R
import com.marghich.goclean.ui.navigation.NavRoutes
import com.marghich.goclean.ui.theme.BorderSubtle
import com.marghich.goclean.ui.theme.ChampagneSubtle
import com.marghich.goclean.ui.theme.ChampagneText
import com.marghich.goclean.ui.theme.DeepObsidian
import com.marghich.goclean.ui.theme.DividerGold
import com.marghich.goclean.ui.theme.GoldBorder
import com.marghich.goclean.ui.theme.GoldBorderBrush
import com.marghich.goclean.ui.theme.GoldButtonBrush
import com.marghich.goclean.ui.theme.GoldCardHighlightBg
import com.marghich.goclean.ui.theme.GoldLight
import com.marghich.goclean.ui.theme.GoldMuted
import com.marghich.goclean.ui.theme.GoldPrimary
import com.marghich.goclean.ui.theme.GoldRadiant
import com.marghich.goclean.ui.theme.GraphiteCard
import com.marghich.goclean.ui.theme.ObsidianBlack
import com.marghich.goclean.ui.theme.TextSecondary

/**
 * Gold Shield + Broom Brand Emblem matching the top-left logo in the mockup.
 */
@Composable
fun GoCleanShieldLogo(modifier: Modifier = Modifier, size: Dp = 42.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val shieldPath = Path().apply {
            moveTo(w * 0.50f, h * 0.06f)
            lineTo(w * 0.90f, h * 0.22f)
            lineTo(w * 0.90f, h * 0.56f)
            cubicTo(w * 0.90f, h * 0.78f, w * 0.72f, h * 0.91f, w * 0.50f, h * 0.96f)
            cubicTo(w * 0.28f, h * 0.91f, w * 0.10f, h * 0.78f, w * 0.10f, h * 0.56f)
            lineTo(w * 0.10f, h * 0.22f)
            close()
        }

        // Glow behind shield
        drawPath(
            path = shieldPath,
            color = GoldPrimary.copy(alpha = 0.22f),
            style = Stroke(width = w * 0.14f, join = StrokeJoin.Round)
        )

        // Shield fill
        drawPath(
            path = shieldPath,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF282214), Color(0xFF0E1017))
            )
        )

        // Metallic gold stroke
        drawPath(
            path = shieldPath,
            brush = Brush.linearGradient(
                colors = listOf(GoldLight, GoldPrimary, GoldMuted),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            style = Stroke(width = w * 0.075f, join = StrokeJoin.Round)
        )

        // Broom handle
        drawLine(
            color = GoldRadiant,
            start = Offset(w * 0.68f, h * 0.28f),
            end = Offset(w * 0.48f, h * 0.54f),
            strokeWidth = w * 0.07f,
            cap = StrokeCap.Round
        )

        // Broom bristles
        val bristlePath = Path().apply {
            moveTo(w * 0.44f, h * 0.50f)
            lineTo(w * 0.56f, h * 0.60f)
            lineTo(w * 0.37f, h * 0.79f)
            cubicTo(w * 0.31f, h * 0.75f, w * 0.26f, h * 0.69f, w * 0.24f, h * 0.64f)
            close()
        }
        drawPath(
            path = bristlePath,
            brush = Brush.linearGradient(listOf(GoldLight, GoldPrimary))
        )

        // Small gold sparkle star
        drawCircle(color = GoldLight, radius = w * 0.045f, center = Offset(w * 0.31f, h * 0.36f))
        drawCircle(color = GoldRadiant.copy(alpha = 0.7f), radius = w * 0.03f, center = Offset(w * 0.70f, h * 0.62f))
    }
}

/**
 * Full-width glowing metallic gold pill CTA button matching mockup screens 1 & 2.
 */
@Composable
fun GoldPrimaryButton(
    text: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(
                elevation = if (enabled) 16.dp else 0.dp,
                shape = shape,
                ambientColor = GoldRadiant.copy(alpha = 0.45f),
                spotColor = GoldPrimary.copy(alpha = 0.55f)
            )
            .clip(shape)
            .background(
                brush = if (enabled) GoldButtonBrush else Brush.horizontalGradient(
                    listOf(Color(0xFF4A4433), Color(0xFF3A3529))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFFFF4C2), Color(0xFF9C7A1F))
                ),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) ObsidianBlack else TextSecondary,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                ),
                color = if (enabled) ObsidianBlack else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Dark graphite card with subtle gold glassmorphism border.
 */
@Composable
fun LuxuryCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    cornerRadius: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .clip(shape)
        .background(
            brush = if (highlighted) GoldCardHighlightBg else Brush.verticalGradient(
                listOf(GraphiteCard, Color(0xFF11131B))
            )
        )
        .border(
            width = if (highlighted) 1.3.dp else 1.dp,
            brush = if (highlighted) GoldBorderBrush else Brush.linearGradient(
                listOf(GoldBorder.copy(alpha = 0.42f), BorderSubtle)
            ),
            shape = shape
        )

    val finalModifier = if (onClick != null) {
        baseModifier.clickable(onClick = onClick)
    } else {
        baseModifier
    }

    Box(modifier = finalModifier) {
        content()
    }
}

/**
 * Luxury gold pill toggle switch matching Screen 3 of the mockup.
 */
@Composable
fun GoldToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) Color(0xFF3A311A) else Color(0xFF262A36),
        label = "trackColor"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) GoldPrimary else BorderSubtle,
        label = "borderColor"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "thumbOffset"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) GoldLight else Color(0xFF7B8194),
        label = "thumbColor"
    )

    Box(
        modifier = modifier
            .width(48.dp)
            .height(26.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .shadow(if (checked) 6.dp else 0.dp, CircleShape, ambientColor = GoldRadiant)
                .clip(CircleShape)
                .background(
                    if (checked) Brush.radialGradient(listOf(Color(0xFFFFF7CC), GoldPrimary))
                    else Brush.radialGradient(listOf(thumbColor, thumbColor))
                )
        )
    }
}

/**
 * Top bar for inner & secondary screens matching Screen 2 & Screen 3.
 */
@Composable
fun GoCleanTopBar(
    title: String,
    icon: ImageVector? = null,
    onBack: (() -> Unit)? = null,
    trailingAction: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "رجوع",
                    tint = GoldPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.width(8.dp))
        }

        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = GoldPrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            ),
            color = ChampagneText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (trailingAction != null) {
            trailingAction()
        }
    }
}

/**
 * Persistent Signature Footer required on ALL main screens.
 * Exact text: "دعواتكم ودعوات الوالدية عبد الله المرغيش"
 */
@Composable
fun PersistentSignatureFooter(
    modifier: Modifier = Modifier,
    prominent: Boolean = false
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = 12.dp,
                vertical = if (prominent) 10.dp else 6.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(id = R.string.persistent_signature),
            style = if (prominent) {
                MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = GoldLight,
                    fontSize = 15.sp
                )
            } else {
                MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    color = ChampagneSubtle.copy(alpha = 0.85f),
                    letterSpacing = 0.1.sp
                )
            },
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

private data class NavTabItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Luxury Bottom Navigation Bar (4 tabs + persistent signature footer underneath).
 */
@Composable
fun GoCleanBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    val tabs = listOf(
        NavTabItem(NavRoutes.DASHBOARD, "الرئيسية", Icons.Rounded.Home),
        NavTabItem(NavRoutes.SECURITY, "الحماية", Icons.Rounded.Shield),
        NavTabItem(NavRoutes.QUICK_CLEAN, "التصفية", Icons.Rounded.FilterAlt),
        NavTabItem(NavRoutes.SETTINGS, "الإعدادات", Icons.Rounded.Settings)
    )

    Surface(
        color = DeepObsidian,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(thickness = 0.75.dp, color = DividerGold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onNavigate(tab.route) }
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) GoldRadiant else TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 11.sp
                            ),
                            color = if (selected) GoldRadiant else TextSecondary
                        )
                    }
                }
            }
            PersistentSignatureFooter()
        }
    }
}

/**
 * Compact footer-only bar for detail screens.
 */
@Composable
fun GoCleanFooterBar() {
    Surface(
        color = DeepObsidian,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(thickness = 0.75.dp, color = DividerGold)
            PersistentSignatureFooter()
        }
    }
}

/**
 * Small semantic badge chip (e.g. "0 ملفات ضارة", "تم تحديد 4 عمليات خاملة").
 */
@Composable
fun StatusPillBadge(
    text: String,
    textColor: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(backgroundColor)
            .border(0.75.dp, textColor.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            ),
            color = textColor,
            maxLines = 1
        )
    }
}
