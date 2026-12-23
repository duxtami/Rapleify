package com.duxtami.rapleify.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.duxtami.rapleify.data.model.NetworkMode
import com.duxtami.rapleify.data.model.OverridePath
import com.duxtami.rapleify.data.model.ShizukuState
import com.duxtami.rapleify.ui.components.ExpressiveCard
import com.duxtami.rapleify.ui.components.StatusBarPreviewCard
import com.duxtami.rapleify.ui.components.StatusPill
import com.duxtami.rapleify.ui.components.StepsySegmentedPillRow
import com.duxtami.rapleify.ui.components.shareLogText
import com.duxtami.rapleify.ui.theme.LocalSemanticColors
import com.duxtami.rapleify.viewmodel.RapleifyUiState

@Composable
fun HomeScreen(
    state: RapleifyUiState,
    onOpenSettings: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onRequestPhonePermission: () -> Unit,
    onApplyMode: (NetworkMode) -> Unit,
    onNavigateToCustomize: () -> Unit,
    onNavigateToShizuku: () -> Unit
) {
    val context = LocalContext.current
    val semantics = LocalSemanticColors.current
    val supportedModes = listOf(NetworkMode.ORIGINAL, NetworkMode.HIDE_PLUS, NetworkMode.STRICT_NR)
    val appliedMode = state.appliedModeForCurrentBoot

    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isGlassNav = state.prefs.navBarStyle == com.duxtami.rapleify.data.model.NavBarStyle.LIQUID_GLASS

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = if (isGlassNav) navBarInset + 116.dp else 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Minimal top header: "Home" + Settings button (no logo, no app name, no refresh)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Home",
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
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings"
                    )
                }
            }
        }

        // Reboot reminder (only shown when non-persistent override needs re-applying)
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
                                text = "Re-apply needed",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = semantics.warning,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Reset after reboot.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = { onApplyMode(state.prefs.desiredMode) },
                            enabled = state.shizukuState is ShizukuState.Ready && !state.isBusy,
                            shape = CircleShape
                        ) {
                            Text("Apply", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Live status bar readout
        item {
            StatusBarPreviewCard(
                liveNetwork = state.liveNetwork,
                appliedMode = appliedMode
            )
        }

        // Equal-height Shizuku & Network summary tiles
        item {
            val shizukuColor = when (state.shizukuState) {
                is ShizukuState.Ready -> semantics.success to semantics.successContainer
                is ShizukuState.NeedsPermission, ShizukuState.Stopped -> semantics.warning to semantics.warningContainer
                is ShizukuState.NotInstalled, is ShizukuState.PermissionDenied, is ShizukuState.Error ->
                    semantics.danger to semantics.dangerContainer
                ShizukuState.Checking ->
                    MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceContainerHigh
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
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
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusPill(
                            label = "Shizuku",
                            containerColor = shizukuColor.second,
                            contentColor = shizukuColor.first,
                            leadingIcon = Icons.Rounded.Security
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Column {
                            Text(
                                text = when (state.shizukuState) {
                                    is ShizukuState.Ready -> "Connected"
                                    is ShizukuState.NeedsPermission -> "Authorize"
                                    ShizukuState.Stopped -> "Stopped"
                                    ShizukuState.NotInstalled -> "Missing"
                                    is ShizukuState.PermissionDenied -> "Denied"
                                    is ShizukuState.Error -> "Error"
                                    ShizukuState.Checking -> "Checking"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when (val s = state.shizukuState) {
                                    is ShizukuState.Ready -> if (s.isRootServer) "UID 0 · Root" else "UID ${s.serverUid} · Shell"
                                    ShizukuState.Stopped -> "Open setup"
                                    ShizukuState.NotInstalled -> "Install Shizuku"
                                    is ShizukuState.NeedsPermission -> "Tap to allow"
                                    else -> "View status"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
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
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusPill(
                            label = "Network",
                            containerColor = semantics.infoContainer,
                            contentColor = semantics.info,
                            leadingIcon = Icons.Rounded.CellTower
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Column {
                            Text(
                                text = if (state.liveNetwork.hasPhoneStatePermission) {
                                    state.liveNetwork.effectiveBadge
                                } else {
                                    "Allow Phone"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (state.liveNetwork.hasPhoneStatePermission) {
                                    state.liveNetwork.overrideNetworkTypeLabel
                                } else {
                                    "Live RAT read"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Primary quick mode switcher
        item {
            ExpressiveCard(
                modifier = Modifier.animateContentSize(),
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Network badge",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (state.isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                StepsySegmentedPillRow(
                    options = supportedModes,
                    selectedOption = appliedMode,
                    labelProvider = { it.shortLabel },
                    enabled = !state.isBusy && state.shizukuState is ShizukuState.Ready,
                    onSelect = onApplyMode
                )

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
                                "Connect Shizuku"
                            },
                            maxLines = 1
                        )
                    }
                } else {
                    Text(
                        text = appliedMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Last apply result (only when present, tap to share log)
        state.lastApplyResult?.let { res ->
            item {
                val icon = when {
                    res.isPending -> Icons.Rounded.RestartAlt
                    res.success -> Icons.Rounded.CheckCircle
                    else -> Icons.Rounded.ErrorOutline
                }
                val tint = when {
                    res.isPending -> semantics.warning
                    res.success -> semantics.success
                    else -> semantics.danger
                }
                val bg = when {
                    res.isPending -> semantics.warningContainer
                    res.success -> semantics.successContainer
                    else -> semantics.dangerContainer
                }
                val canShare = !res.isPending
                val fullLog = buildString {
                    appendLine("Rapleify Apply Log")
                    appendLine("Mode: ${res.appliedMode.key} | Method: ${res.methodUsed.name} | OK: ${res.success} | Verified: ${res.verifiedSuppression}")
                    appendLine("Message: ${res.message}")
                    res.readBackSummary?.takeIf { it.isNotBlank() }?.let {
                        appendLine()
                        append(it)
                    }
                }
                ExpressiveCard(
                    modifier = if (canShare) {
                        Modifier.clickable {
                            shareLogText(context, "Rapleify Apply Log", fullLog)
                        }
                    } else {
                        Modifier
                    },
                    containerColor = bg,
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(imageVector = icon, contentDescription = null, tint = tint)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    res.isPending -> "Applying…"
                                    res.methodUsed == OverridePath.BROKER_UIAUTOMATION -> "Applied via Broker"
                                    res.methodUsed == OverridePath.DIRECT_SHELL_BINDER -> "Applied via Binder"
                                    else -> "Action blocked"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = res.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (canShare) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share log",
                                tint = tint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
