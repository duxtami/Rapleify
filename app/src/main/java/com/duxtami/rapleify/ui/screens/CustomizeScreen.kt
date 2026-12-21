package com.duxtami.rapleify.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCell
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duxtami.rapleify.data.model.NetworkMode
import com.duxtami.rapleify.data.model.ShizukuState
import com.duxtami.rapleify.ui.components.ExpressiveCard
import com.duxtami.rapleify.ui.components.ExpressiveToggleRow
import com.duxtami.rapleify.ui.components.SectionHeader
import com.duxtami.rapleify.ui.components.StatusBarPreviewCard
import com.duxtami.rapleify.ui.components.StatusPill
import com.duxtami.rapleify.ui.components.groupItemShape
import com.duxtami.rapleify.ui.components.shareLogText
import com.duxtami.rapleify.ui.theme.LocalSemanticColors
import com.duxtami.rapleify.viewmodel.RapleifyUiState

@Composable
fun CustomizeScreen(
    state: RapleifyUiState,
    onSelectSubId: (Int) -> Unit,
    onApplyMode: (NetworkMode) -> Unit,
    onToggleHideLtePlus: (Boolean) -> Unit,
    onToggleHideDataRatWhenOff: (Boolean) -> Unit,
    onRestoreDefaults: () -> Unit,
    onOpenLimitationSheet: () -> Unit
) {
    val context = LocalContext.current
    val semantics = LocalSemanticColors.current
    val ready = state.shizukuState is ShizukuState.Ready && !state.isBusy
    val activeMode = state.appliedModeForCurrentBoot

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                    text = "Customize",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Granular network badge rules without touching signal bars.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            StatusBarPreviewCard(
                liveNetwork = state.liveNetwork,
                appliedMode = activeMode
            )
        }

        // Dual-SIM slot selector when multiple SIMs are detected
        if (state.simSlots.size > 1) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Target SIM")
                    val totalOptions = state.simSlots.size + 1
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        state.simSlots.forEachIndexed { index, slot ->
                            SegmentedButton(
                                selected = !state.isAllSimsSelected && state.activeSubId == slot.subscriptionId,
                                onClick = { onSelectSubId(slot.subscriptionId) },
                                shape = SegmentedButtonDefaults.itemShape(index, totalOptions),
                                label = {
                                    Text(
                                        text = "SIM ${slot.slotIndex + 1} · ${slot.carrierName.take(8)}",
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                        SegmentedButton(
                            selected = state.isAllSimsSelected,
                            onClick = { onSelectSubId(com.duxtami.rapleify.viewmodel.ALL_SIMS_SENTINEL) },
                            shape = SegmentedButtonDefaults.itemShape(state.simSlots.size, totalOptions),
                            label = {
                                Text(text = "Both SIMs", maxLines = 1)
                            }
                        )
                    }
                }
            }
        }

        // Primary network technology modes
        item {
            SectionHeader(
                title = "Network technology",
                trailing = {
                    if (state.isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
            )
        }

        item {
            val modes = listOf(
                NetworkMode.ORIGINAL,
                NetworkMode.HIDE_PLUS,
                NetworkMode.STRICT_NR,
                NetworkMode.HIDE_ALL_TEXT
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                modes.forEachIndexed { index, mode ->
                    ModeOptionRow(
                        mode = mode,
                        selected = activeMode == mode,
                        enabled = ready || !mode.isSupportedViaShizuku,
                        shape = groupItemShape(index, modes.size),
                        onClick = {
                            if (mode.isSupportedViaShizuku) {
                                onApplyMode(mode)
                            } else {
                                onOpenLimitationSheet()
                            }
                        }
                    )
                }
            }
        }

        // Extra real CarrierConfig flags
        item { SectionHeader(title = "Additional indicator rules") }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ExpressiveToggleRow(
                    title = "Hide \"+\" on 4G+ / LTE+",
                    subtitle = "Sets hide_lte_plus_data_icon_bool = true for cleaner LTE labels",
                    checked = state.prefs.hideLtePlus,
                    enabled = ready,
                    icon = Icons.Rounded.NetworkCell,
                    shape = groupItemShape(0, 2),
                    onCheckedChange = onToggleHideLtePlus
                )
                ExpressiveToggleRow(
                    title = "Hide RAT badge when data is off",
                    subtitle = "Sets always_show_data_rat_icon_bool = false (no effect while data is ON)",
                    checked = state.prefs.hideDataRatWhenOff,
                    enabled = ready,
                    icon = Icons.Rounded.DataUsage,
                    shape = groupItemShape(1, 2),
                    onCheckedChange = onToggleHideDataRatWhenOff
                )
            }
        }

        // Signal & system indicator guarantees
        item { SectionHeader(title = "Always preserved") }

        item {
            ExpressiveCard(shape = RoundedCornerShape(24.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = semantics.success
                    )
                    Text(
                        text = "Protected status bar indicators",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Rapleify never writes icon_blacklist \"mobile\" or signal-strength threshold arrays (ssrsrp/rsrp). These indicators stay untouched in every mode:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(
                        label = "Signal bars",
                        containerColor = semantics.successContainer,
                        contentColor = semantics.success,
                        leadingIcon = Icons.Rounded.SignalCellularAlt
                    )
                    StatusPill(
                        label = "SIM",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        leadingIcon = Icons.Rounded.SimCard
                    )
                    StatusPill(
                        label = "Wi-Fi",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        leadingIcon = Icons.Rounded.Wifi
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                StatusPill(
                    label = "Battery & system icons",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    leadingIcon = Icons.Rounded.BatteryFull
                )
            }
        }

        // Read-back verification box
        val lastResult = state.lastApplyResult
        val readBack = lastResult?.readBackSummary
        if (lastResult != null && readBack != null) {
            item {
                val fullLog = buildString {
                    appendLine("Rapleify Apply Log")
                    appendLine("Mode: ${lastResult.appliedMode.key} | Method: ${lastResult.methodUsed.name} | OK: ${lastResult.success} | Verified: ${lastResult.verifiedSuppression}")
                    appendLine("Message: ${lastResult.message}")
                    appendLine()
                    append(readBack)
                }
                val openShareSheet = {
                    shareLogText(
                        context = context,
                        subject = "Rapleify Read-Back Log",
                        body = fullLog
                    )
                }
                ExpressiveCard(
                    modifier = Modifier.clickable(onClick = openShareSheet),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Last Telephony read-back",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap log to share",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = openShareSheet, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share read-back log",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = readBack,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Restore defaults CTA
        item {
            FilledTonalButton(
                onClick = onRestoreDefaults,
                enabled = ready,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = CircleShape
            ) {
                Icon(imageVector = Icons.Rounded.Restore, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Restore original carrier indicator",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun ModeOptionRow(
    mode: NetworkMode,
    selected: Boolean,
    enabled: Boolean,
    shape: Shape,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val semantics = LocalSemanticColors.current
    val bg by animateColorAsState(
        targetValue = when {
            !mode.isSupportedViaShizuku -> MaterialTheme.colorScheme.surfaceContainerLow
            selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        label = "modeRowBg"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(enabled = enabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        shape = shape,
        color = bg
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Live miniature badge example: e.g. "5G+" / "5G" / "Hidden"
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (mode.isSupportedViaShizuku) Color(0xFF0A0D10) else semantics.warningContainer,
                modifier = Modifier.width(66.dp)
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (mode.isSupportedViaShizuku) {
                        Text(
                            text = "${mode.previewBadge} ▮▮",
                            color = if (selected) Color(0xFF6EE7D5) else Color(0xFFF3F6F9),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked",
                            tint = semantics.warning,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = mode.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (mode.isSupportedViaShizuku && enabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else if (!mode.isSupportedViaShizuku) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        }
                    )
                    if (!mode.isSupportedViaShizuku) {
                        Surface(
                            shape = CircleShape,
                            color = semantics.warningContainer
                        ) {
                            Text(
                                text = "Root only",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantics.warning,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = mode.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (mode.isSupportedViaShizuku) {
                Icon(
                    imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (selected) "Active" else "Select",
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            } else {
                Text(
                    text = "Why?",
                    style = MaterialTheme.typography.labelMedium,
                    color = semantics.warning
                )
            }
        }
    }
}
