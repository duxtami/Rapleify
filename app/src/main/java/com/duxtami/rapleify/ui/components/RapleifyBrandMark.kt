package com.duxtami.rapleify.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Vector emblem echoing Rapleify's adaptive launcher icon:
 * three untouched signal bars paired with the precision-cut "+" control ring.
 */
@Composable
fun RapleifyBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val container = MaterialTheme.colorScheme.primaryContainer
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Rounded squircle plate
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF0E1520), Color(0xFF0D2229))
            ),
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.28f, h * 0.28f)
        )

        // Subtle aura ring
        drawCircle(
            color = primary.copy(alpha = 0.26f),
            radius = w * 0.30f,
            center = Offset(w * 0.50f, h * 0.50f),
            style = Stroke(width = w * 0.018f)
        )

        // Rising untouched signal bars
        val barW = w * 0.115f
        val barBottom = h * 0.77f
        val barRadii = CornerRadius(barW / 2f, barW / 2f)

        val bars = listOf(
            Triple(0.39f, 0.53f, tertiary),
            Triple(0.55f, 0.40f, primary),
            Triple(0.71f, 0.27f, Color(0xFF9DF5E5))
        )
        for ((cxFrac, topFrac, topColor) in bars) {
            val top = h * topFrac
            val left = w * cxFrac - barW / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(topColor, primary.copy(alpha = 0.92f)),
                    startY = top,
                    endY = barBottom
                ),
                topLeft = Offset(left, top),
                size = Size(barW, barBottom - top),
                cornerRadius = barRadii
            )
        }

        // Detached "+" control ring
        val badgeCenter = Offset(w * 0.27f, h * 0.34f)
        val badgeRadius = w * 0.115f
        drawCircle(
            color = Color(0xFF152933),
            radius = badgeRadius,
            center = badgeCenter
        )
        drawCircle(
            color = primary.copy(alpha = 0.85f),
            radius = badgeRadius,
            center = badgeCenter,
            style = Stroke(width = w * 0.022f)
        )
        // Minus cut (dominant)
        drawLine(
            color = Color(0xFFF4FFFC),
            start = Offset(badgeCenter.x - badgeRadius * 0.48f, badgeCenter.y),
            end = Offset(badgeCenter.x + badgeRadius * 0.48f, badgeCenter.y),
            strokeWidth = w * 0.036f,
            cap = StrokeCap.Round
        )
        // Vertical stroke faded (suppressed "+")
        drawLine(
            color = primary.copy(alpha = 0.40f),
            start = Offset(badgeCenter.x, badgeCenter.y - badgeRadius * 0.48f),
            end = Offset(badgeCenter.x, badgeCenter.y + badgeRadius * 0.48f),
            strokeWidth = w * 0.028f,
            cap = StrokeCap.Round
        )

        // Tiny accent specular dot using theme tint to subtly tie into Material You
        drawCircle(
            color = container.copy(alpha = 0.4f),
            radius = w * 0.01f,
            center = Offset(w * 0.82f, h * 0.18f)
        )
        if (onPrimary == Color.Transparent) {
            // unreachable guard for lint cleanliness
        }
    }
}
