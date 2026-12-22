package com.duxtami.rapleify.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duxtami.rapleify.R
import com.duxtami.rapleify.data.model.ShizukuState
import com.duxtami.rapleify.shizuku.ShizukuManager
import com.duxtami.rapleify.ui.components.ExpressiveCard
import com.duxtami.rapleify.ui.components.SectionHeader
import com.duxtami.rapleify.ui.components.StatusPill
import com.duxtami.rapleify.ui.components.groupItemShape
import com.duxtami.rapleify.ui.components.shareLogText
import com.duxtami.rapleify.ui.theme.LocalSemanticColors
import com.duxtami.rapleify.viewmodel.RapleifyUiState

@Composable
fun ShizukuScreen(
    state: RapleifyUiState,
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    onReconnect: () -> Unit,
    onOpenShizuku: () -> Unit,
    onCollectDiagnostics: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val semantics = LocalSemanticColors.current
    val adbCommand = stringResource(R.string.shizuku_setup_adb_command)

    val statusStyle = when (state.shizukuState) {
        is ShizukuState.Ready -> Triple(Icons.Rounded.CheckCircle, semantics.success, semantics.successContainer)
        is ShizukuState.NeedsPermission, ShizukuState.Stopped ->
            Triple(Icons.Rounded.Info, semantics.warning, semantics.warningContainer)
        is ShizukuState.NotInstalled, is ShizukuState.PermissionDenied, is ShizukuState.Error ->
            Triple(Icons.Rounded.ErrorOutline, semantics.danger, semantics.dangerContainer)
        ShizukuState.Checking -> Triple(
            Icons.Rounded.Security,
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.surfaceContainerHighest
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                    text = "Shizuku",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Privilege bridge for non-root CarrierConfig overrides.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Status hero
        item {
            ExpressiveCard(shape = RoundedCornerShape(28.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = statusStyle.third,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = statusStyle.first,
                            contentDescription = null,
                            tint = statusStyle.second,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.shizukuState.shortTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when (val s = state.shizukuState) {
                                ShizukuState.Checking -> "Checking binder availability…"
                                ShizukuState.NotInstalled -> "Shizuku app is not installed on this device."
                                ShizukuState.Stopped -> "Installed, but the Shizuku service is not running."
                                is ShizukuState.NeedsPermission -> "Running (v${s.serverVersion}). Grant permission to Rapleify."
                                is ShizukuState.PermissionDenied -> "Authorization denied. Grant it in Shizuku manager."
                                is ShizukuState.Ready -> "${s.identityLabel} · Shizuku v${s.serverVersion}"
                                is ShizukuState.Error -> s.message
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Checklist matrix
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CheckRow("Shizuku installed", state.shizukuState.isInstalled)
                    CheckRow("Service running", state.shizukuState.isRunning)
                    CheckRow("Rapleify authorized", state.shizukuState.hasPermission)
                    val readyState = state.shizukuState as? ShizukuState.Ready
                    CheckRow(
                        "Shell Bridge (newProcess)",
                        readyState?.shellBridgeReady == true
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "UserService (optional)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = when {
                                readyState?.userServiceBound == true -> "Bound"
                                readyState?.shellBridgeReady == true -> "Bypassed"
                                else -> "No"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = when {
                                readyState?.userServiceBound == true || readyState?.shellBridgeReady == true ->
                                    semantics.success
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Contextual action buttons
                when (state.shizukuState) {
                    ShizukuState.NotInstalled -> {
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(ShizukuManager.SHIZUKU_DOWNLOAD_URL))
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Download Official Shizuku")
                        }
                    }

                    is ShizukuState.NeedsPermission -> {
                        Button(
                            onClick = onRequestPermission,
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape
                        ) {
                            Text("Authorize Rapleify")
                        }
                    }

                    is ShizukuState.Ready -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onReconnect,
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reconnect")
                            }
                            FilledTonalButton(
                                onClick = onOpenShizuku,
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Text("Open Shizuku")
                            }
                        }
                    }

                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onOpenShizuku,
                                modifier = Modifier.weight(1f),
                                shape = CircleShape
                            ) {
                                Text("Open Shizuku")
                            }
                            FilledTonalButton(
                                onClick = onRefresh,
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Text("Refresh")
                            }
                        }
                    }
                }
            }
        }

        // Honest shell privilege disclaimer
        item {
            ExpressiveCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(22.dp)
            ) {
                Text(
                    text = "About Shizuku privileges",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Shizuku runs under the ADB shell identity (com.android.shell, UID 2000). It does NOT grant root access or unrestricted SystemUI modification. Rapleify uses it strictly for non-persistent CarrierConfig overrides and read-only diagnostics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Compatibility & Routing Card
        item { SectionHeader(title = "Device compatibility") }

        item {
            val compat = state.compatibility
            ExpressiveCard(shape = RoundedCornerShape(24.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.PhoneAndroid, null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = "${compat.manufacturer} ${compat.model}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Android ${compat.androidVersion} (API ${compat.apiLevel}) · Patch ${compat.securityPatch}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                StatusPill(
                    label = if (compat.prefersBrokerPath) {
                        "Strategy: UiAutomation Broker (Oct 2025+ safe)"
                    } else {
                        "Strategy: Direct Shell Binder (zero restart)"
                    },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = compat.recommendedPathNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                compat.romCaveat?.let { caveat ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = caveat,
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.warning
                    )
                }
            }
        }

        // Diagnostics runner
        item { SectionHeader(title = "Read-only diagnostics") }

        item {
            ExpressiveCard(shape = RoundedCornerShape(24.dp)) {
                Text(
                    text = "Inspect CarrierConfig keys, Nothing OS properties, and active SystemUI overlays without modifying anything.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = onCollectDiagnostics,
                    enabled = state.shizukuState is ShizukuState.Ready && !state.isCollectingDiagnostics,
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    if (state.isCollectingDiagnostics) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Inspecting…")
                    } else {
                        Icon(Icons.Rounded.BugReport, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Run read-only diagnostics")
                    }
                }

                state.diagnostics?.let { report ->
                    val sharePayload = report.rawDetails.trim().ifBlank {
                        buildString {
                            report.currentConfigReadback.forEach { (k, v) ->
                                appendLine("$k = $v")
                            }
                        }.trim().ifBlank { "(No CarrierConfig keys returned for subId ${state.activeSubId})" }
                    }
                    val openShareSheet = {
                        shareLogText(
                            context = context,
                            subject = "Rapleify Diagnostics (${report.deviceSummary})",
                            body = sharePayload
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = openShareSheet),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "UID: ${report.serviceUid ?: "?"} · Nothing OS: ${report.nothingOsInfo}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = openShareSheet,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Share,
                                        contentDescription = "Share diagnostics log",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Rapleify Diagnostics", sharePayload))
                                        onNotify("Full diagnostics copied.")
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy diagnostics",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = "carrier_config service: ${if (report.carrierConfigServicePresent) "available" else "missing"} · Overlays: ${report.systemUiOverlays.size} · Tap log to share",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 280.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = sharePayload,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        lineHeight = 14.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Setup guide
        item { SectionHeader(title = "Setup instructions") }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = groupItemShape(0, 2),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Wireless Debugging (No PC · Android 11+)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "1. Connect to Wi-Fi and enable Developer options (tap Build number 7×).\n2. Open Shizuku → Start via Wireless debugging → Pairing.\n3. Open Settings → System → Developer options → Wireless debugging → Pair device with pairing code.\n4. Enter the 6-digit code in the Shizuku notification, then tap Start.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = groupItemShape(1, 2),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Start via ADB (Computer)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = adbCommand,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Shizuku ADB Command", adbCommand))
                                    onNotify("ADB command copied.")
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy command")
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tip: Non-root Shizuku stops on reboot; restart it once after rebooting to re-apply Rapleify overrides.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckRow(label: String, ok: Boolean) {
    val semantics = LocalSemanticColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = if (ok) "Yes" else "No",
            style = MaterialTheme.typography.labelLarge,
            color = if (ok) semantics.success else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
