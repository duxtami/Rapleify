package com.duxtami.rapleify.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCell
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiCalling3
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duxtami.rapleify.carrier.CarrierConfigKeys
import com.duxtami.rapleify.data.model.NetworkMode
import com.duxtami.rapleify.data.model.ShizukuState
import com.duxtami.rapleify.status.FontScalePreset
import com.duxtami.rapleify.status.FontWeightPreset
import com.duxtami.rapleify.status.StatusBarIconSlot
import com.duxtami.rapleify.ui.components.ExpressiveActionRow
import com.duxtami.rapleify.ui.components.ExpressiveCard
import com.duxtami.rapleify.ui.components.ExpressiveToggleRow
import com.duxtami.rapleify.ui.components.SectionHeader
import com.duxtami.rapleify.ui.components.StepsySegmentedPillRow
import com.duxtami.rapleify.ui.components.groupItemShape
import com.duxtami.rapleify.ui.components.shareLogText
import com.duxtami.rapleify.ui.theme.LocalSemanticColors
import com.duxtami.rapleify.viewmodel.ALL_SIMS_SENTINEL
import com.duxtami.rapleify.viewmodel.RapleifyUiState

@Composable
fun CustomizeScreen(
    state: RapleifyUiState,
    onOpenSettings: () -> Unit,
    onSelectSubId: (Int) -> Unit,
    onApplyMode: (NetworkMode) -> Unit,
    onToggleHideLtePlus: (Boolean) -> Unit,
    onToggleHideDataRatWhenOff: (Boolean) -> Unit,
    onApplyCarrierName: (String) -> Unit,
    onResetCarrierName: () -> Unit,
    onToggleStatusBarIcon: (StatusBarIconSlot, Boolean) -> Unit,
    onShowAllIcons: () -> Unit,
    onToggleBatteryPercent: (Boolean) -> Unit,
    onToggleClockSeconds: (Boolean) -> Unit,
    onSetFontWeight: (FontWeightPreset) -> Unit,
    onSetFontScale: (FontScalePreset) -> Unit,
    onResetTextStyle: () -> Unit,
    onRestoreDefaults: () -> Unit,
    onOpenLimitationSheet: () -> Unit
) {
    val context = LocalContext.current
    val ready = state.shizukuState is ShizukuState.Ready && !state.isBusy
    val shizukuConnected = state.shizukuState is ShizukuState.Ready
    val activeMode = state.appliedModeForCurrentBoot
    val sb = state.statusBar
    var carrierNameInput by rememberSaveable(state.prefs.customCarrierName) {
        mutableStateOf(state.prefs.customCarrierName)
    }

    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isGlassNav = state.prefs.navBarStyle == com.duxtami.rapleify.data.model.NavBarStyle.LIQUID_GLASS

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = if (isGlassNav) navBarInset + 116.dp else 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Clean single-line header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Customize",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                FilledTonalIconButton(
                    onClick = onOpenSettings,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                }
            }
        }

        // Per-SIM selector for CarrierConfig rules
        if (state.simSlots.size > 1) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Target SIM")
                    val simOptions = state.simSlots.map { it.subscriptionId } + ALL_SIMS_SENTINEL
                    val selectedKey = if (state.isAllSimsSelected) ALL_SIMS_SENTINEL else state.activeSubId
                    StepsySegmentedPillRow(
                        options = simOptions,
                        selectedOption = selectedKey,
                        labelProvider = { id ->
                            if (id == ALL_SIMS_SENTINEL) {
                                "Both"
                            } else {
                                val slot = state.simSlots.firstOrNull { it.subscriptionId == id }
                                if (slot != null) "SIM ${slot.slotIndex + 1} · ${slot.carrierName.take(6)}" else "SIM"
                            }
                        },
                        onSelect = onSelectSubId,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                }
            }
        }

        // Per-SIM network badge mode
        item {
            SectionHeader(
                title = "Network badge (per-SIM)",
                trailing = {
                    if (state.isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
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

        // Per-SIM CarrierConfig toggles & custom carrier name
        item { SectionHeader(title = "Carrier rules (per-SIM)") }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ExpressiveToggleRow(
                    title = "Hide 4G+ / LTE+",
                    subtitle = "Keeps 4G/LTE label clean",
                    checked = state.prefs.hideLtePlus,
                    enabled = ready,
                    icon = Icons.Rounded.NetworkCell,
                    shape = groupItemShape(0, 3),
                    onCheckedChange = onToggleHideLtePlus
                )
                ExpressiveToggleRow(
                    title = "Hide RAT when data off",
                    subtitle = "Active only with data off",
                    checked = state.prefs.hideDataRatWhenOff,
                    enabled = ready,
                    icon = Icons.Rounded.DataUsage,
                    shape = groupItemShape(1, 3),
                    onCheckedChange = onToggleHideDataRatWhenOff
                )
                ExpressiveCard(shape = groupItemShape(2, 3)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Carrier name",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (state.prefs.customCarrierName.isNotEmpty()) {
                                    "Active: ${state.prefs.customCarrierName}"
                                } else {
                                    "Lock screen & shade label"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (state.prefs.customCarrierName.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    carrierNameInput = ""
                                    onResetCarrierName()
                                },
                                enabled = ready,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(
                                    text = "Reset",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                if (carrierNameInput.isEmpty()) {
                                    Text(
                                        text = "e.g. Rapleify 5G",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = carrierNameInput,
                                    onValueChange = {
                                        carrierNameInput = it
                                            .replace('\n', ' ')
                                            .take(CarrierConfigKeys.MAX_CARRIER_NAME_LENGTH)
                                    },
                                    enabled = ready,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Done
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = { onApplyCarrierName(carrierNameInput) },
                            enabled = ready && carrierNameInput.isNotBlank() &&
                                carrierNameInput.trim() != state.prefs.customCarrierName,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                            modifier = Modifier.height(44.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Text(
                                text = "Apply",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Text size & weight (real system-wide Settings APIs that affect status bar instantly)
        item {
            SectionHeader(
                title = "Text size & bold",
                trailing = {
                    if (shizukuConnected && (sb.fontWeightAdjustment != 0 || kotlin.math.abs(sb.fontScale - 1.0f) > 0.02f)) {
                        TextButton(
                            onClick = onResetTextStyle,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(24.dp)
                        ) {
                            Text("Reset", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ExpressiveCard(shape = groupItemShape(0, 4)) {
                    Text(
                        text = "Font weight",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "System-wide (incl. status bar)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    StepsySegmentedPillRow(
                        options = FontWeightPreset.entries.toList(),
                        selectedOption = FontWeightPreset.fromAdjustment(sb.fontWeightAdjustment),
                        labelProvider = { it.label },
                        enabled = shizukuConnected,
                        onSelect = onSetFontWeight
                    )
                }

                ExpressiveCard(shape = groupItemShape(1, 4)) {
                    Text(
                        text = "Text scale",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "System-wide (incl. status bar)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    StepsySegmentedPillRow(
                        options = FontScalePreset.entries.toList(),
                        selectedOption = FontScalePreset.fromScale(sb.fontScale),
                        labelProvider = { it.label },
                        enabled = shizukuConnected,
                        onSelect = onSetFontScale
                    )
                }

                ExpressiveToggleRow(
                    title = "Battery percentage",
                    subtitle = "Show % next to battery icon",
                    checked = sb.showBatteryPercent,
                    enabled = shizukuConnected,
                    icon = Icons.Rounded.BatteryChargingFull,
                    shape = groupItemShape(2, 4),
                    onCheckedChange = onToggleBatteryPercent
                )

                ExpressiveToggleRow(
                    title = "Clock seconds",
                    subtitle = "If ROM SystemUI supports",
                    checked = sb.showClockSeconds,
                    enabled = shizukuConnected,
                    icon = Icons.Rounded.Schedule,
                    shape = groupItemShape(3, 4),
                    onCheckedChange = onToggleClockSeconds
                )
            }
        }

        // Network & call icons (icon_blacklist)
        item {
            SectionHeader(
                title = "Network icons",
                trailing = {
                    if (shizukuConnected && sb.hiddenSlots.isNotEmpty()) {
                        TextButton(
                            onClick = onShowAllIcons,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(24.dp)
                        ) {
                            Text("Show all", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            )
        }

        item {
            val slots = StatusBarIconSlot.networkSlots
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                slots.forEachIndexed { index, slot ->
                    ExpressiveToggleRow(
                        title = slot.title,
                        subtitle = slot.subtitle,
                        checked = sb.isHidden(slot),
                        enabled = shizukuConnected,
                        icon = slotIcon(slot),
                        shape = groupItemShape(index, slots.size),
                        onCheckedChange = { hidden -> onToggleStatusBarIcon(slot, hidden) }
                    )
                }
            }
        }

        // System status bar icons (icon_blacklist)
        item { SectionHeader(title = "System icons") }

        item {
            val slots = StatusBarIconSlot.systemSlots
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                slots.forEachIndexed { index, slot ->
                    ExpressiveToggleRow(
                        title = slot.title,
                        subtitle = slot.subtitle,
                        checked = sb.isHidden(slot),
                        enabled = shizukuConnected,
                        icon = slotIcon(slot),
                        shape = groupItemShape(index, slots.size),
                        onCheckedChange = { hidden -> onToggleStatusBarIcon(slot, hidden) }
                    )
                }
            }
        }

        // Honest Shizuku boundary link (single clean row)
        item {
            ExpressiveActionRow(
                title = "Status-bar-only & per-SIM limits",
                subtitle = "Why some SystemUI tweaks need root",
                icon = Icons.Rounded.Lock,
                shape = groupItemShape(0, 1),
                onClick = onOpenLimitationSheet
            )
        }

        // Read-back verification box (shown only after an apply)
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
                    shareLogText(context, "Rapleify Read-Back Log", fullLog)
                }
                ExpressiveCard(
                    modifier = Modifier.clickable(onClick = openShareSheet),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Last read-back",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = openShareSheet, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share log", modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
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

        // Restore CarrierConfig defaults
        item {
            FilledTonalButton(
                onClick = onRestoreDefaults,
                enabled = ready,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = CircleShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Restore carrier defaults",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
            }
        }
    }
}

private fun slotIcon(slot: StatusBarIconSlot): ImageVector = when (slot) {
    StatusBarIconSlot.VOLTE -> Icons.Rounded.Hd
    StatusBarIconSlot.VOWIFI -> Icons.Rounded.WifiCalling3
    StatusBarIconSlot.VONR -> Icons.Rounded.NetworkCell
    StatusBarIconSlot.WIFI -> Icons.Rounded.Wifi
    StatusBarIconSlot.MOBILE -> Icons.Rounded.SignalCellularAlt
    StatusBarIconSlot.CLOCK -> Icons.Rounded.Schedule
    StatusBarIconSlot.BATTERY -> Icons.Rounded.BatteryChargingFull
    StatusBarIconSlot.BLUETOOTH -> Icons.Rounded.Bluetooth
    StatusBarIconSlot.ALARM -> Icons.Rounded.Alarm
    StatusBarIconSlot.NFC -> Icons.Rounded.Nfc
    StatusBarIconSlot.VPN -> Icons.Rounded.VpnKey
    StatusBarIconSlot.ROTATE -> Icons.Rounded.ScreenRotation
    StatusBarIconSlot.HOTSPOT -> Icons.Rounded.WifiTethering
    StatusBarIconSlot.DATA_SAVER -> Icons.Rounded.DataSaverOn
    StatusBarIconSlot.HEADSET -> Icons.Rounded.Headset
    StatusBarIconSlot.CAST -> Icons.Rounded.Cast
    StatusBarIconSlot.ZEN -> Icons.Rounded.DoNotDisturbOn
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
    val semantics = LocalSemanticColors.current
    val bg by animateColorAsState(
        targetValue = when {
            !mode.isSupportedViaShizuku -> MaterialTheme.colorScheme.surfaceContainerLow
            selected -> MaterialTheme.colorScheme.surfaceContainerHigh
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
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (mode.isSupportedViaShizuku) Color.Black else semantics.warningContainer,
                modifier = Modifier.width(62.dp)
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (mode.isSupportedViaShizuku) {
                        Text(
                            text = "${mode.previewBadge} ▮▮",
                            color = if (selected) Color(0xFF9CC596) else Color(0xFFF0F0F0),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked",
                            tint = semantics.warning,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mode.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (enabled || !mode.isSupportedViaShizuku) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = mode.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (mode.isSupportedViaShizuku) {
                Icon(
                    imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (selected) "Active" else "Select",
                    tint = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    }
                )
            } else {
                Text(
                    text = "Root",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantics.warning,
                    maxLines = 1
                )
            }
        }
    }
}
