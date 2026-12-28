package com.duxtami.rapleify.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
import com.duxtami.rapleify.ui.components.GroupedRows
import com.duxtami.rapleify.ui.components.LiquidButton
import com.duxtami.rapleify.ui.components.ScreenHeader
import com.duxtami.rapleify.ui.components.ExpressiveToggleRow
import com.duxtami.rapleify.ui.components.SectionHeader
import com.duxtami.rapleify.ui.components.IosSegmentedControl
import com.duxtami.rapleify.ui.components.groupItemShape
import com.duxtami.rapleify.ui.components.pressScale
import com.duxtami.rapleify.ui.components.shareLogText
import com.duxtami.rapleify.ui.theme.AppIcon
import com.duxtami.rapleify.ui.theme.AppSymbol
import com.duxtami.rapleify.ui.theme.LocalSemanticColors
import com.duxtami.rapleify.viewmodel.ALL_SIMS_SENTINEL
import com.duxtami.rapleify.viewmodel.RapleifyUiState
import kotlin.math.roundToInt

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
        item { ScreenHeader("Customize", onOpenSettings) }

        // Per-SIM selector for CarrierConfig rules
        if (state.simSlots.size > 1) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Target SIM")
                    val simOptions = state.simSlots.map { it.subscriptionId } + ALL_SIMS_SENTINEL
                    val selectedKey = if (state.isAllSimsSelected) ALL_SIMS_SENTINEL else state.activeSubId
                    IosSegmentedControl(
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
                        onSelect = onSelectSubId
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
            GroupedRows {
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
            GroupedRows {
                ExpressiveToggleRow(
                    title = "Hide 4G+ / LTE+",
                    subtitle = "Keeps 4G/LTE label clean",
                    checked = state.prefs.hideLtePlus,
                    enabled = ready,
                    icon = AppSymbol.NetworkCell,
                    shape = groupItemShape(0, 3),
                    onCheckedChange = onToggleHideLtePlus
                )
                ExpressiveToggleRow(
                    title = "Hide RAT when data off",
                    subtitle = "Active only with data off",
                    checked = state.prefs.hideDataRatWhenOff,
                    enabled = ready,
                    icon = AppSymbol.DataUsage,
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
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Done
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        LiquidButton(
                            onClick = { onApplyCarrierName(carrierNameInput) },
                            enabled = ready && carrierNameInput.isNotBlank() &&
                                carrierNameInput.trim() != state.prefs.customCarrierName,
                            modifier = Modifier.height(44.dp)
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
            GroupedRows {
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
                    IosSegmentedControl(
                        options = FontWeightPreset.entries.toList(),
                        selectedOption = FontWeightPreset.fromAdjustment(sb.fontWeightAdjustment),
                        labelProvider = { it.label },
                        enabled = shizukuConnected,
                        onSelect = onSetFontWeight
                    )
                }

                ExpressiveCard(shape = groupItemShape(1, 4)) {
                    FontScaleControl(
                        selected = FontScalePreset.fromScale(sb.fontScale),
                        enabled = shizukuConnected,
                        onSelect = onSetFontScale
                    )
                }

                ExpressiveToggleRow(
                    title = "Battery percentage",
                    subtitle = "Show % next to battery icon",
                    checked = sb.showBatteryPercent,
                    enabled = shizukuConnected,
                    icon = AppSymbol.BatteryChargingFull,
                    shape = groupItemShape(2, 4),
                    onCheckedChange = onToggleBatteryPercent
                )

                ExpressiveToggleRow(
                    title = "Clock seconds",
                    subtitle = "If ROM SystemUI supports",
                    checked = sb.showClockSeconds,
                    enabled = shizukuConnected,
                    icon = AppSymbol.Schedule,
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
            GroupedRows {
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
            GroupedRows {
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
                icon = AppSymbol.Lock,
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
                            AppIcon(AppSymbol.Share, contentDescription = "Share log", modifier = Modifier.size(16.dp))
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
            LiquidButton(
                onClick = onRestoreDefaults,
                enabled = ready,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                tonal = true
            ) {
                AppIcon(AppSymbol.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FontScaleControl(
    selected: FontScalePreset,
    enabled: Boolean,
    onSelect: (FontScalePreset) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val options = FontScalePreset.entries
    val source = remember { MutableInteractionSource() }
    val dragging by source.collectIsDraggedAsState()
    var preview by remember(selected, enabled) { mutableStateOf(selected) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Text scale", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Text(preview.label, style = MaterialTheme.typography.labelLarge, color = colors.primary)
    }
    Text(
        "System-wide (incl. status bar)",
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant
    )
    Slider(
        modifier = Modifier.fillMaxWidth().semantics {
            contentDescription = "Text scale"
            stateDescription = preview.label
        },
        value = preview.ordinal.toFloat(),
        valueRange = 0f..options.lastIndex.toFloat(),
        steps = options.size - 2,
        enabled = enabled,
        interactionSource = source,
        onValueChange = { value ->
            val next = options[value.roundToInt().coerceIn(options.indices)]
            if (next != preview) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            preview = next
        },
        onValueChangeFinished = {
            if (enabled && preview != selected) onSelect(preview)
            preview = selected
        },
        thumb = {
            Box(
                Modifier.size(32.dp, 25.dp)
                    .shadow(if (dragging) 5.dp else 2.dp, CircleShape)
                    .background(if (enabled) Color.White else colors.surfaceContainerHighest, CircleShape)
            )
        },
        track = {
            Box(Modifier.fillMaxWidth().height(6.dp).background(colors.surfaceContainerHighest, CircleShape)) {
                Box(
                    Modifier.fillMaxWidth(preview.ordinal.toFloat() / options.lastIndex).height(6.dp)
                        .background(colors.primary.copy(alpha = if (enabled) 1f else 0.4f), CircleShape)
                )
            }
        }
    )
}

private fun slotIcon(slot: StatusBarIconSlot): AppSymbol = when (slot) {
    StatusBarIconSlot.VOLTE -> AppSymbol.Hd
    StatusBarIconSlot.VOWIFI -> AppSymbol.WifiCalling3
    StatusBarIconSlot.VONR -> AppSymbol.NetworkCell
    StatusBarIconSlot.WIFI -> AppSymbol.Wifi
    StatusBarIconSlot.MOBILE -> AppSymbol.SignalCellularAlt
    StatusBarIconSlot.CLOCK -> AppSymbol.Schedule
    StatusBarIconSlot.BATTERY -> AppSymbol.BatteryChargingFull
    StatusBarIconSlot.BLUETOOTH -> AppSymbol.Bluetooth
    StatusBarIconSlot.ALARM -> AppSymbol.Alarm
    StatusBarIconSlot.NFC -> AppSymbol.Nfc
    StatusBarIconSlot.VPN -> AppSymbol.VpnKey
    StatusBarIconSlot.ROTATE -> AppSymbol.ScreenRotation
    StatusBarIconSlot.HOTSPOT -> AppSymbol.WifiTethering
    StatusBarIconSlot.DATA_SAVER -> AppSymbol.DataSaverOn
    StatusBarIconSlot.HEADSET -> AppSymbol.Headset
    StatusBarIconSlot.CAST -> AppSymbol.Cast
    StatusBarIconSlot.ZEN -> AppSymbol.DoNotDisturbOn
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
    val source = remember { MutableInteractionSource() }
    val activate = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
    }
    val interaction = if (mode.isSupportedViaShizuku) {
        Modifier.selectable(selected, source, null, enabled, Role.RadioButton, activate)
    } else {
        Modifier.clickable(source, null, enabled, role = Role.Button, onClick = activate)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(source, 0.985f)
            .clip(shape)
            .then(interaction),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = when {
                    !mode.isSupportedViaShizuku -> semantics.warningContainer
                    selected -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier.width(68.dp)
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (mode.isSupportedViaShizuku) {
                        val ink = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(mode.previewBadge, color = ink, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            AppIcon(AppSymbol.SignalCellularAlt, null, Modifier.size(16.dp), ink)
                        }
                    } else {
                        AppIcon(
                            symbol = AppSymbol.Lock,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (mode.isSupportedViaShizuku) {
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    AnimatedVisibility(
                        visible = selected,
                        enter = fadeIn(tween(100, 50)) + scaleIn(tween(200, 50), initialScale = 0.5f),
                        exit = fadeOut(tween(100)) + scaleOut(tween(180), targetScale = 0.6f)
                    ) {
                        AppIcon(AppSymbol.Check, null, Modifier.size(22.dp), MaterialTheme.colorScheme.primary)
                    }
                }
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
