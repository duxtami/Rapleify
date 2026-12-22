package com.duxtami.rapleify.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Monochrome Stepsy-inspired Rapleify emblem:
 * three crisp signal bars paired with the suppressed "+" badge — zero outlines or loud gradients.
 */
@Composable
fun RapleifyBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Flat obsidian rounded squircle plate
        drawRoundRect(
            color = Color(0xFF141414),
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.28f, h * 0.28f)
        )

        // Rising monochrome untouched signal bars
        val barW = w * 0.12f
        val barBottom = h * 0.76f
        val barRadii = CornerRadius(barW / 2f, barW / 2f)

        val bars = listOf(
            Triple(0.40f, 0.54f, Color(0xFF8E8E8E)),
            Triple(0.56f, 0.40f, Color(0xFFC8C8C8)),
            Triple(0.72f, 0.26f, Color(0xFFF2F2F2))
        )
        for ((cxFrac, topFrac, color) in bars) {
            val top = h * topFrac
            val left = w * cxFrac - barW / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(barW, barBottom - top),
                cornerRadius = barRadii
            )
        }

        // Detached borderless suppressed "+" control dot
        val badgeCenter = Offset(w * 0.26f, h * 0.34f)
        val badgeRadius = w * 0.11f
        drawCircle(
            color = Color(0xFF262626),
            radius = badgeRadius,
            center = badgeCenter
        )
        // Minus cut (dominant)
        drawLine(
            color = Color(0xFFF2F2F2),
            start = Offset(badgeCenter.x - badgeRadius * 0.48f, badgeCenter.y),
            end = Offset(badgeCenter.x + badgeRadius * 0.48f, badgeCenter.y),
            strokeWidth = w * 0.036f,
            cap = StrokeCap.Round
        )
        // Vertical stroke faded (suppressed "+")
        drawLine(
            color = Color(0xFF666666),
            start = Offset(badgeCenter.x, badgeCenter.y - badgeRadius * 0.48f),
            end = Offset(badgeCenter.x, badgeCenter.y + badgeRadius * 0.48f),
            strokeWidth = w * 0.026f,
            cap = StrokeCap.Round
        )
    }
}
