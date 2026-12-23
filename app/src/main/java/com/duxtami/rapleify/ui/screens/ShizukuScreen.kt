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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duxtami.rapleify.R
import com.duxtami.rapleify.data.model.ShizukuState
import com.duxtami.rapleify.shizuku.ShizukuManager
import com.duxtami.rapleify.ui.components.ExpressiveCard
import com.duxtami.rapleify.ui.components.SectionHeader
import com.duxtami.rapleify.ui.components.groupItemShape
import com.duxtami.rapleify.ui.components.shareLogText
import com.duxtami.rapleify.ui.theme.LocalSemanticColors
import com.duxtami.rapleify.viewmodel.RapleifyUiState

@Composable
fun ShizukuScreen(
    state: RapleifyUiState,
    onOpenSettings: () -> Unit,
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
            MaterialTheme.colorScheme.surfaceContainerHigh
        )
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
        // Single-line header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Shizuku",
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

        // Status hero card
        item {
            ExpressiveCard(shape = RoundedCornerShape(26.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = statusStyle.third,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = statusStyle.first,
                            contentDescription = null,
                            tint = statusStyle.second,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.shizukuState.shortTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when (val s = state.shizukuState) {
                                ShizukuState.Checking -> "Checking service…"
                                ShizukuState.NotInstalled -> "Not installed"
                                ShizukuState.Stopped -> "Service stopped"
                                is ShizukuState.NeedsPermission -> "v${s.serverVersion} · Grant permission"
                                is ShizukuState.PermissionDenied -> "Permission denied"
                                is ShizukuState.Ready -> "v${s.serverVersion} · ${if (s.isRootServer) "UID 0" else "UID ${s.serverUid}"}"
                                is ShizukuState.Error -> s.message
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val readyState = state.shizukuState as? ShizukuState.Ready
                    CheckRow("Installed", state.shizukuState.isInstalled)
                    CheckRow("Running", state.shizukuState.isRunning)
                    CheckRow("Authorized", state.shizukuState.hasPermission)
                    CheckRow("Shell bridge", readyState?.shellBridgeReady == true)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "UserService",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = when {
                                readyState?.userServiceBound == true -> "Bound"
                                readyState?.shellBridgeReady == true -> "Bypassed"
                                else -> "Off"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (readyState?.userServiceBound == true || readyState?.shellBridgeReady == true) {
                                semantics.success
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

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
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Get Shizuku", maxLines = 1)
                        }
                    }

                    is ShizukuState.NeedsPermission -> {
                        Button(
                            onClick = onRequestPermission,
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape
                        ) {
                            Text("Authorize", maxLines = 1)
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
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reconnect", maxLines = 1)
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
                                Text("Open app", maxLines = 1)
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
                                Text("Open app", maxLines = 1)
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
                                Text("Refresh", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Device compatibility summary (segmented)
        item { SectionHeader(title = "Device") }

        item {
            val compat = state.compatibility
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ShizukuInfoRow("Model", "${compat.manufacturer} ${compat.model}", groupItemShape(0, 3))
                ShizukuInfoRow("Android", "${compat.androidVersion} · Patch ${compat.securityPatch}", groupItemShape(1, 3))
                ShizukuInfoRow(
                    "Strategy",
                    if (compat.prefersBrokerPath) "UiAutomation Broker" else "Direct Shell Binder",
                    groupItemShape(2, 3)
                )
            }
        }

        // Read-only diagnostics
        item { SectionHeader(title = "Diagnostics") }

        item {
            ExpressiveCard(shape = RoundedCornerShape(24.dp)) {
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
                        Text("Inspecting…", maxLines = 1)
                    } else {
                        Icon(Icons.Rounded.BugReport, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Run diagnostics", maxLines = 1)
                    }
                }

                state.diagnostics?.let { report ->
                    val sharePayload = report.rawDetails.trim().ifBlank {
                        report.currentConfigReadback.entries.joinToString("\n") { (k, v) -> "$k = $v" }
                            .ifBlank { "(Empty)" }
                    }
                    val openShareSheet = {
                        shareLogText(
                            context,
                            "Rapleify Diagnostics (${report.deviceSummary})",
                            sharePayload
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = openShareSheet),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "UID ${report.serviceUid ?: "?"} · ${report.nothingOsInfo}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = openShareSheet, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share", modifier = Modifier.size(15.dp))
                                }
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Rapleify Diagnostics", sharePayload))
                                        onNotify("Copied.")
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(15.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = sharePayload,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        lineHeight = 14.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Concise setup
        item { SectionHeader(title = "Setup") }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = groupItemShape(0, 2),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Wireless debugging",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "1. Developer options → Wireless debugging\n2. Shizuku → Pairing → Enter 6-digit code\n3. Tap Start in Shizuku",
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
                            text = "ADB",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.background
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = adbCommand,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Shizuku ADB Command", adbCommand))
                                    onNotify("Copied.")
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShizukuInfoRow(
    label: String,
    value: String,
    shape: androidx.compose.ui.graphics.Shape
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = if (ok) "Yes" else "No",
            style = MaterialTheme.typography.labelLarge,
            color = if (ok) semantics.success else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
