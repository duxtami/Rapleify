package com.duxtami.rapleify.ui.components

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duxtami.rapleify.data.model.IconStyle
import com.duxtami.rapleify.data.model.LiveNetworkStatus
import com.duxtami.rapleify.data.model.NetworkMode
import com.duxtami.rapleify.ui.theme.AppIcon
import com.duxtami.rapleify.ui.theme.AppSymbol
import com.duxtami.rapleify.ui.theme.LocalIconStyle
import com.duxtami.rapleify.ui.theme.LocalSemanticColors
import java.util.Date

/**
 * Displays the REAL live telephony state and currently applied CarrierConfig mode in a crisp
 * status bar frame. Never mutated by fake client-only switches.
 */
@Composable
fun StatusBarPreviewCard(
    liveNetwork: LiveNetworkStatus,
    appliedMode: NetworkMode,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clockLabel = remember(System.currentTimeMillis() / 60_000L) {
        DateFormat.getTimeFormat(context).format(Date())
    }
    val semantics = LocalSemanticColors.current

    val displayedBadge = when {
        liveNetwork.hasPhoneStatePermission && liveNetwork.effectiveBadge != "Unknown" && liveNetwork.effectiveBadge != "—" ->
            liveNetwork.effectiveBadge
        appliedMode == NetworkMode.HIDE_PLUS || appliedMode == NetworkMode.STRICT_NR -> "5G"
        else -> "5G+"
    }

    val badgeLabelSource = if (liveNetwork.hasPhoneStatePermission && liveNetwork.isConnectedCellular) {
        "Live readout"
    } else if (appliedMode != NetworkMode.ORIGINAL) {
        appliedMode.title
    } else {
        "Allow Phone for live RAT"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "STATUS BAR READOUT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Surface(
                    shape = CircleShape,
                    color = if (appliedMode != NetworkMode.ORIGINAL) {
                        semantics.successContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Text(
                        text = if (appliedMode != NetworkMode.ORIGINAL) "Active" else "Default",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (appliedMode != NetworkMode.ORIGINAL) {
                            semantics.success
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Crisp monochrome Android status bar capsule
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF000000)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = clockLabel,
                        color = Color(0xFFF0F0F0),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp
                        )
                    )

                    // Subtle camera cutout dot
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1A1A1A))
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        AnimatedContent(
                            targetState = displayedBadge,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "ratBadge"
                        ) { badge ->
                            Text(
                                text = badge,
                                color = if (appliedMode != NetworkMode.ORIGINAL) {
                                    Color(0xFF9CC596)
                                } else {
                                    Color(0xFFF0F0F0)
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp
                                )
                            )
                        }

                        SignalBarsGlyph(
                            level = liveNetwork.signalLevel.takeIf { liveNetwork.hasPhoneStatePermission },
                            activeColor = Color(0xFFF0F0F0),
                            inactiveColor = Color(0xFF3E3E3E)
                        )

                        if (liveNetwork.isOnWifi) {
                            AppIcon(
                                symbol = AppSymbol.Wifi,
                                contentDescription = "Wi-Fi active",
                                tint = Color(0xFFF0F0F0),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        AppIcon(
                            symbol = AppSymbol.BatteryFull,
                            contentDescription = "Battery",
                            tint = Color(0xFFF0F0F0),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = badgeLabelSource,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Bars preserved",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantics.success
                )
            }
        }
    }
}

@Composable
fun SignalBarsGlyph(
    level: Int?,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    val cupertino = LocalIconStyle.current == IconStyle.CUPERTINO
    val bars = 4
    val activeBars = level?.coerceIn(0, bars) ?: 3
    Canvas(
        modifier = modifier.size(width = 18.dp, height = 13.dp),
        contentDescription = if (level == null) {
            "Cellular signal preview"
        } else {
            "Cellular signal, $activeBars of $bars bars"
        }
    ) {
        // Fit the 20.6 × 14.4 visible bounds of ic_cupertino_signal to the preview.
        val gap = if (cupertino) size.width * (1.8f / 20.6f) else 2.dp.toPx()
        val barWidth = (size.width - gap * (bars - 1)) / bars
        val radius = CornerRadius(if (cupertino) barWidth / 2f else 1.2.dp.toPx())
        for (i in 0 until bars) {
            val frac = if (cupertino) (5.4f + i * 3f) / 14.4f else 0.32f + i * 0.22f
            val h = size.height * frac
            val x = i * (barWidth + gap)
            val y = size.height - h
            drawRoundRect(
                color = if (i < activeBars) activeColor else inactiveColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = radius
            )
        }
    }
}
