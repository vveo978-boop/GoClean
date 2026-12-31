package com.marghich.goclean.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.marghich.goclean.ui.theme.GoldLight
import com.marghich.goclean.ui.theme.GoldPrimary
import com.marghich.goclean.ui.theme.GoldRadiant
import com.marghich.goclean.ui.theme.StatusSafeGreen
import com.marghich.goclean.ui.theme.StatusWarningAmber

/**
 * Animated Security Radar with concentric rings, crosshair grid, phone silhouette,
 * and rotating glowing sweep wedge matching Screen 2 of the mockup.
 */
@Composable
fun SecurityRadar(
    isScanning: Boolean,
    hasThreats: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 205.dp
) {
    val accent = when {
        isScanning -> GoldRadiant
        hasThreats -> StatusWarningAmber
        else -> StatusSafeGreen
    }

    val infinite = rememberInfiniteTransition(label = "radar")
    val sweepAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isScanning) 1900 else 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )

    val pulseScale by infinite.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxR = this.size.minDimension * 0.48f

            // Ambient background glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR * 1.15f
                ),
                radius = maxR * 1.15f,
                center = center
            )

            // Concentric radar circles
            val ringFractions = listOf(0.28f, 0.50f, 0.72f, 0.94f)
            ringFractions.forEachIndexed { idx, frac ->
                drawCircle(
                    color = GoldPrimary.copy(alpha = 0.34f - idx * 0.06f),
                    radius = maxR * frac,
                    center = center,
                    style = Stroke(width = 1.4f)
                )
            }

            // Crosshair grid lines
            drawLine(
                color = GoldPrimary.copy(alpha = 0.18f),
                start = Offset(center.x - maxR, center.y),
                end = Offset(center.x + maxR, center.y),
                strokeWidth = 1.2f
            )
            drawLine(
                color = GoldPrimary.copy(alpha = 0.18f),
                start = Offset(center.x, center.y - maxR),
                end = Offset(center.x, center.y + maxR),
                strokeWidth = 1.2f
            )

            // Expanding pulse ring
            drawCircle(
                color = accent.copy(alpha = (1f - pulseScale) * 0.48f),
                radius = maxR * pulseScale,
                center = center,
                style = Stroke(width = 2.2f)
            )

            // Rotating radar sweep wedge
            rotate(degrees = sweepAngle, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.80f to Color.Transparent,
                            0.93f to accent.copy(alpha = 0.18f),
                            1.0f to accent.copy(alpha = 0.55f)
                        ),
                        center = center
                    ),
                    startAngle = -55f,
                    sweepAngle = 55f,
                    useCenter = true,
                    topLeft = Offset(center.x - maxR, center.y - maxR),
                    size = Size(maxR * 2f, maxR * 2f)
                )
                drawLine(
                    color = GoldLight.copy(alpha = 0.9f),
                    start = center,
                    end = Offset(center.x + maxR, center.y),
                    strokeWidth = 2.5f
                )
            }

            // Center Smartphone Silhouette matching mockup
            val phoneW = maxR * 0.66f
            val phoneH = maxR * 1.16f
            val phoneTopLeft = Offset(center.x - phoneW / 2f, center.y - phoneH / 2f)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1F1B12), Color(0xFF10121A))
                ),
                topLeft = phoneTopLeft,
                size = Size(phoneW, phoneH),
                cornerRadius = CornerRadius(18f, 18f)
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(GoldLight, GoldPrimary, accent)
                ),
                topLeft = phoneTopLeft,
                size = Size(phoneW, phoneH),
                cornerRadius = CornerRadius(18f, 18f),
                style = Stroke(width = 3.2f)
            )
            // Phone speaker notch
            drawRoundRect(
                color = GoldPrimary.copy(alpha = 0.7f),
                topLeft = Offset(center.x - phoneW * 0.18f, phoneTopLeft.y + 10f),
                size = Size(phoneW * 0.36f, 5f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            // Inner golden center pulse dot
            drawCircle(
                color = accent.copy(alpha = 0.8f),
                radius = 5f,
                center = center
            )
        }
    }
}
