package com.marghich.goclean.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marghich.goclean.domain.model.formatBytes
import com.marghich.goclean.ui.theme.ChampagneSubtle
import com.marghich.goclean.ui.theme.DividerGold
import com.marghich.goclean.ui.theme.GoldDark
import com.marghich.goclean.ui.theme.GoldLight
import com.marghich.goclean.ui.theme.GoldPrimary
import com.marghich.goclean.ui.theme.GoldRadiant
import com.marghich.goclean.ui.theme.PureWhite
import kotlin.math.cos
import kotlin.math.sin

/**
 * Multi-layer animated glowing gold storage ring matching Dashboard Screen 1 in the mockup.
 */
@Composable
fun StorageGoldRing(
    usedPercent: Int,
    cleanableBytes: Long,
    isScanning: Boolean,
    scanProgress: Float,
    modifier: Modifier = Modifier,
    ringSize: Dp = 236.dp
) {
    val targetSweep = if (isScanning) {
        (scanProgress.coerceIn(0f, 1f) * 360f)
    } else {
        (usedPercent.coerceIn(0, 100) / 100f) * 360f
    }

    val animatedSweep by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "sweep"
    )

    val infinite = rememberInfiniteTransition(label = "ringGlow")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.58f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    val particlePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particlePhase"
    )

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerStroke = size.minDimension * 0.068f
            val innerStroke = size.minDimension * 0.018f
            val radius = (size.minDimension / 2f) - outerStroke * 1.45f
            val innerRadius = radius - outerStroke * 1.02f

            // Ambient golden radial bloom behind the ring
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GoldRadiant.copy(alpha = pulseAlpha * 0.32f),
                        GoldPrimary.copy(alpha = pulseAlpha * 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.58f
                ),
                radius = size.minDimension * 0.58f,
                center = center
            )

            // Deep obsidian inner disc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1D1A12), Color(0xFF0E1017), Color(0xFF0B0C10)),
                    center = center,
                    radius = innerRadius
                ),
                radius = innerRadius,
                center = center
            )

            // Outer hairline metallic track
            drawCircle(
                color = GoldPrimary.copy(alpha = 0.22f),
                radius = radius + outerStroke * 0.72f,
                center = center,
                style = Stroke(width = 1.5f)
            )

            // Main background ring track
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            drawArc(
                color = Color(0xFF27241B),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )

            // Outer soft glow behind progress arc
            drawArc(
                color = GoldRadiant.copy(alpha = pulseAlpha * 0.6f),
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = outerStroke * 1.65f, cap = StrokeCap.Round)
            )

            // Primary metallic gold gradient progress arc
            drawArc(
                brush = Brush.sweepGradient(
                    colorStops = arrayOf(
                        0.0f to GoldDark,
                        0.28f to GoldPrimary,
                        0.60f to GoldLight,
                        0.82f to Color(0xFFFFF5BF),
                        1.0f to GoldRadiant
                    ),
                    center = center
                ),
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )

            // Secondary subtle inner arc ring
            val innerTopLeft = Offset(center.x - innerRadius, center.y - innerRadius)
            val innerSize = Size(innerRadius * 2f, innerRadius * 2f)
            drawArc(
                color = GoldPrimary.copy(alpha = 0.16f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = innerTopLeft,
                size = innerSize,
                style = Stroke(width = innerStroke)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(GoldMutedColor, GoldLight, GoldPrimary)),
                startAngle = 90f,
                sweepAngle = (animatedSweep * 0.85f).coerceAtLeast(35f),
                useCenter = false,
                topLeft = innerTopLeft,
                size = innerSize,
                style = Stroke(width = innerStroke, cap = StrokeCap.Round)
            )

            // Glowing head orb on the active progress tip
            val tipRad = Math.toRadians((-90f + animatedSweep).toDouble())
            val tipOffset = Offset(
                x = center.x + (radius * cos(tipRad)).toFloat(),
                y = center.y + (radius * sin(tipRad)).toFloat()
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFCE0), GoldRadiant, Color.Transparent),
                    center = tipOffset,
                    radius = outerStroke * 1.45f
                ),
                radius = outerStroke * 1.45f,
                center = tipOffset
            )

            // Subtle floating golden dust particles around ring (like mockup)
            val particles = listOf(
                Triple(0.12f, 0.25f, 2.2f),
                Triple(0.86f, 0.18f, 3.0f),
                Triple(0.92f, 0.56f, 2.0f),
                Triple(0.08f, 0.68f, 2.6f),
                Triple(0.76f, 0.88f, 2.1f),
                Triple(0.24f, 0.85f, 1.9f),
                Triple(0.54f, 0.06f, 2.4f),
                Triple(0.45f, 0.94f, 2.0f)
            )
            particles.forEachIndexed { idx, (fx, fy, r) ->
                val twinkle = 0.25f + 0.65f * ((sin(particlePhase + idx * 1.1f) + 1f) / 2f)
                val driftY = sin(particlePhase + idx) * 4f
                drawCircle(
                    color = GoldLight.copy(alpha = twinkle),
                    radius = r,
                    center = Offset(size.width * fx, size.height * fy + driftY)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val headlineValue = if (isScanning) "${(scanProgress * 100).toInt()}%" else "$usedPercent%"
            Text(
                text = headlineValue,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 46.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = GoldLight
            )
            Text(
                text = if (isScanning) "جارٍ الفحص" else "مستخدم",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = ChampagneSubtle
            )
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(
                modifier = Modifier.width(68.dp),
                thickness = 0.8.dp,
                color = DividerGold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (cleanableBytes > 0L) formatBytes(cleanableBytes) else "جاهز",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = PureWhite
            )
            Text(
                text = if (cleanableBytes > 0L) "جاهزة للتنظيف" else "انقر للفحص الذكي",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                color = ChampagneSubtle
            )
        }
    }
}

private val GoldMutedColor = Color(0xFF7B6329)
