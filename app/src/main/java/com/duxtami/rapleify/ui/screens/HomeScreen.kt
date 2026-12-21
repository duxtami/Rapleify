package com.duxtami.rapleify.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.duxtami.rapleify.data.model.NetworkMode
import com.duxtami.rapleify.data.model.OverridePath
import com.duxtami.rapleify.data.model.ShizukuState
import com.duxtami.rapleify.ui.components.ExpressiveActionRow
import com.duxtami.rapleify.ui.components.ExpressiveCard
import com.duxtami.rapleify.ui.components.RapleifyBrandMark
import com.duxtami.rapleify.ui.components.SectionHeader
import com.duxtami.rapleify.ui.components.StatusBarPreviewCard
import com.duxtami.rapleify.ui.components.StatusPill
import com.duxtami.rapleify.ui.components.groupItemShape
import com.duxtami.rapleify.ui.components.shareLogText
import com.duxtami.rapleify.ui.theme.LocalSemanticColors
import com.duxtami.rapleify.viewmodel.RapleifyUiState

@Composable
fun HomeScreen(
    state: RapleifyUiState,
    onRefresh: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onRequestPhonePermission: () -> Unit,
    onApplyMode: (NetworkMode) -> Unit,
    onOpenLimitationSheet: () -> Unit,
    onNavigateToCustomize: () -> Unit,
    onNavigateToShizuku: () -> Unit
) {
    val context = LocalContext.current
    val semantics = LocalSemanticColors.current
    val haptics = LocalHapticFeedback.current
    val supportedModes = listOf(NetworkMode.ORIGINAL, NetworkMode.HIDE_PLUS, NetworkMode.STRICT_NR)
    val appliedMode = state.appliedModeForCurrentBoot

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RapleifyBrandMark(size = 46.dp)
                    Column {
                        Text(
                            text = "Rapleify",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (state.compatibility.isNothingPhone2aPlus) {
                                "Nothing Phone (2a) Plus · by Duxtami"
                            } else if (state.compatibility.isNothingDevice) {
                                "Nothing OS Ready · by Duxtami"
                            } else {
                                "Status Bar Control · by Duxtami"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FilledTonalIconButton(onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRefresh()
                }) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh status"
                    )
                }
            }
        }

        // Reboot re-apply reminder (overrides are non-persistent by design)
        item {
            AnimatedVisibility(visible = state.needsRebootReapply) {
                ExpressiveCard(
                    containerColor = semantics.warningContainer,
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = semantics.warning
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Device rebooted",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = semantics.warning
                            )
                            Text(
                                text = "In-memory overrides reset after reboot. Re-apply \"${state.prefs.desiredMode.title}\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        FilledTonalButton(
                            onClick = { onApplyMode(state.prefs.desiredMode) },
                            enabled = state.shizukuState is ShizukuState.Ready && !state.isBusy
                        ) {
                            Text("Re-apply")
                        }
                    }
                }
            }
        }

        // Live status bar readout card (strictly real state)
        item {
            StatusBarPreviewCard(
                liveNetwork = state.liveNetwork,
                appliedMode = appliedMode
            )
        }

        // Shizuku & Network summary grid
        item {
            val shizukuColor = when (state.shizukuState) {
                is ShizukuState.Ready -> semantics.success to semantics.successContainer
                is ShizukuState.NeedsPermission, ShizukuState.Stopped -> semantics.warning to semantics.warningContainer
                is ShizukuState.NotInstalled, is ShizukuState.PermissionDenied, is ShizukuState.Error ->
                    semantics.danger to semantics.dangerContainer
                ShizukuState.Checking ->
                    MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceContainerHighest
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    onClick = {
                        if (state.shizukuState is ShizukuState.NeedsPermission) {
                            onRequestShizukuPermission()
                        } else {
                            onNavigateToShizuku()
                        }
                    }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        StatusPill(
                            label = "Shizuku",
                            containerColor = shizukuColor.second,
                            contentColor = shizukuColor.first,
                            leadingIcon = Icons.Rounded.Security
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = state.shizukuState.shortTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when (val s = state.shizukuState) {
                                is ShizukuState.Ready -> s.identityLabel
                                ShizukuState.Stopped -> "Tap to open guide"
                                ShizukuState.NotInstalled -> "Tap to install"
                                is ShizukuState.NeedsPermission -> "Tap to authorize"
                                else -> "Tap for details"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    onClick = {
                        if (!state.liveNetwork.hasPhoneStatePermission) {
                            onRequestPhonePermission()
                        } else {
                            onNavigateToCustomize()
                        }
                    }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        StatusPill(
                            label = "Network",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            leadingIcon = Icons.Rounded.CellTower
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (state.liveNetwork.hasPhoneStatePermission) {
                                state.liveNetwork.effectiveBadge
                            } else {
                                "Permission off"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (state.liveNetwork.hasPhoneStatePermission) {
                                state.liveNetwork.overrideNetworkTypeLabel
                            } else {
                                "Tap to read live RAT"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Quick Network Indicator Control
        item {
            ExpressiveCard(
                modifier = Modifier.animateContentSize(),
                shape = RoundedCornerShape(28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Network indicator mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Applies non-persistent CarrierConfig override via Shizuku.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (state.isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.4.dp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    supportedModes.forEachIndexed { index, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = supportedModes.size
                            ),
                            selected = appliedMode == mode,
                            enabled = !state.isBusy && state.shizukuState is ShizukuState.Ready,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onApplyMode(mode)
                            },
                            label = {
                                Text(
                                    text = mode.shortLabel,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (state.shizukuState !is ShizukuState.Ready) {
                    Button(
                        onClick = {
                            if (state.shizukuState is ShizukuState.NeedsPermission) {
                                onRequestShizukuPermission()
                            } else {
                                onNavigateToShizuku()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape
                    ) {
                        Text(
                            text = if (state.shizukuState is ShizukuState.NeedsPermission) {
                                "Authorize Shizuku"
                            } else {
                                "Connect Shizuku to Apply"
                            }
                        )
                    }
                } else {
                    Text(
                        text = appliedMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    onClick = onOpenLimitationSheet,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Why hiding full 5G+ text requires root / SystemUI hook",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        // Last apply verification result
        state.lastApplyResult?.let { res ->
            item {
                val ok = res.success
                val icon = when {
                    res.isPending -> Icons.Rounded.RestartAlt
                    ok -> Icons.Rounded.CheckCircle
                    else -> Icons.Rounded.ErrorOutline
                }
                val tint = when {
                    res.isPending -> semantics.warning
                    ok -> semantics.success
                    else -> semantics.danger
                }
                val bg = when {
                    res.isPending -> semantics.warningContainer
                    ok -> semantics.successContainer
                    else -> semantics.dangerContainer
                }
                val fullLog = buildString {
                    appendLine("Rapleify Apply Log")
                    appendLine("Mode: ${res.appliedMode.key} | Method: ${res.methodUsed.name} | OK: ${res.success} | Verified: ${res.verifiedSuppression}")
                    appendLine("Message: ${res.message}")
                    res.readBackSummary?.takeIf { it.isNotBlank() }?.let {
                        appendLine()
                        append(it)
                    }
                }
                val canShare = !res.isPending
                val openShareSheet = {
                    if (canShare) {
                        shareLogText(
                            context = context,
                            subject = "Rapleify Apply Log",
                            body = fullLog
                        )
                    }
                }
                ExpressiveCard(
                    modifier = if (canShare) Modifier.clickable(onClick = openShareSheet) else Modifier,
                    containerColor = bg,
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(imageVector = icon, contentDescription = null, tint = tint)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when {
                                        res.isPending -> "Applying via UiAutomation Broker…"
                                        res.methodUsed == OverridePath.BROKER_UIAUTOMATION -> "Applied via UiAutomation Broker"
                                        res.methodUsed == OverridePath.DIRECT_SHELL_BINDER -> "Applied via Direct Shell Binder"
                                        else -> "Action blocked"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tint,
                                    modifier = Modifier.weight(1f)
                                )
                                if (canShare) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Share log",
                                        tint = tint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = res.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            res.verifiedSuppression?.let { verified ->
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (verified) {
                                        "Read-back verified: NR Advanced suppression keys active. Tap to share log."
                                    } else {
                                        "Warning: Read-back did not confirm all suppression keys. Tap to share log."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (verified) semantics.success else semantics.warning
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions
        item { SectionHeader(title = "Quick access") }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ExpressiveActionRow(
                    title = "Granular customization",
                    subtitle = "Per-SIM controls, 4G+ / LTE+ toggle, strict NR mode, and defaults",
                    icon = Icons.Rounded.Tune,
                    shape = groupItemShape(0, 3),
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onNavigateToCustomize
                )
                ExpressiveActionRow(
                    title = "Shizuku & diagnostics",
                    subtitle = "Wireless Debugging guide, ADB setup, and read-only overlay check",
                    icon = Icons.Rounded.VerifiedUser,
                    shape = groupItemShape(1, 3),
                    onClick = onNavigateToShizuku
                )
                ExpressiveActionRow(
                    title = "SystemUI limitations",
                    subtitle = "Why signal bars stay safe & why full text hiding is blocked",
                    icon = Icons.Rounded.WarningAmber,
                    shape = groupItemShape(2, 3),
                    iconContainerColor = semantics.warningContainer,
                    iconTint = semantics.warning,
                    trailingBadge = "Read",
                    onClick = onOpenLimitationSheet
                )
            }
        }
    }
}
