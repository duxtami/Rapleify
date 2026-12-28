package com.duxtami.rapleify.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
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
import com.duxtami.rapleify.BuildConfig
import com.duxtami.rapleify.data.model.AppFont
import com.duxtami.rapleify.data.model.IconStyle
import com.duxtami.rapleify.data.model.NavBarStyle
import com.duxtami.rapleify.data.model.ThemeMode
import com.duxtami.rapleify.ui.components.ExpressiveActionRow
import com.duxtami.rapleify.ui.components.ExpressiveCard
import com.duxtami.rapleify.ui.components.RapleifyBrandMark
import com.duxtami.rapleify.ui.components.SectionHeader
import com.duxtami.rapleify.ui.components.StepsySegmentedPillRow
import com.duxtami.rapleify.ui.components.groupItemShape
import com.duxtami.rapleify.ui.theme.AppIcon
import com.duxtami.rapleify.ui.theme.AppSymbol
import com.duxtami.rapleify.ui.theme.TabSymbol
import com.duxtami.rapleify.viewmodel.RapleifyUiState

private const val GITHUB_REPO_URL = "https://github.com/duxtami/Rapleify"

@Composable
fun SettingsScreen(
    state: RapleifyUiState,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetNavBarStyle: (NavBarStyle) -> Unit,
    onSetIconStyle: (IconStyle) -> Unit,
    onSetAppFont: (AppFont) -> Unit,
    onImportFont: (Uri) -> Unit,
    onRemoveFont: () -> Unit,
    onOpenLimitationSheet: () -> Unit
) {
    val context = LocalContext.current
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onImportFont)
    }
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navBarInset + 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Minimal back header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalIconButton(
                    onClick = onBack,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    AppIcon(
                        symbol = AppSymbol.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Appearance
        item { SectionHeader(title = "Appearance") }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ExpressiveCard(shape = groupItemShape(0, 4)) {
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    StepsySegmentedPillRow(
                        options = ThemeMode.entries.toList(),
                        selectedOption = state.prefs.themeMode,
                        labelProvider = { it.label },
                        onSelect = onSetThemeMode
                    )
                }
                ExpressiveCard(shape = groupItemShape(1, 4)) {
                    Text(
                        text = "Navigation tabs",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Switch between floating liquid glass and standard tabs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    StepsySegmentedPillRow(
                        options = NavBarStyle.entries.toList(),
                        selectedOption = state.prefs.navBarStyle,
                        labelProvider = { it.label },
                        onSelect = onSetNavBarStyle
                    )
                }
                ExpressiveCard(shape = groupItemShape(2, 4)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "App icons",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TabSymbol(AppSymbol.Home, null, Modifier.size(22.dp))
                        TabSymbol(AppSymbol.TuneOutline, null, Modifier.size(22.dp))
                        TabSymbol(AppSymbol.SecurityOutline, null, Modifier.size(22.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    StepsySegmentedPillRow(
                        options = IconStyle.entries,
                        selectedOption = state.prefs.iconStyle,
                        labelProvider = { it.label },
                        onSelect = onSetIconStyle
                    )
                }
                ExpressiveCard(shape = groupItemShape(3, 4)) {
                    AppFontControls(
                        selected = state.prefs.appFont,
                        hasCustomFont = state.customTypeface != null,
                        busy = state.fontBusy,
                        onSelect = onSetAppFont,
                        onImport = {
                            try {
                                // Some providers classify TTF and OTF files as generic binary data.
                                fontPicker.launch(arrayOf("*/*"))
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(context, "No file picker available.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onRemove = onRemoveFont
                    )
                }
            }
        }

        // About (zero dividers, zero outlines)
        item { SectionHeader(title = "About") }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ExpressiveCard(shape = groupItemShape(0, 4)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        RapleifyBrandMark(size = 72.dp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Rapleify",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                InfoSegmentRow("Developer", "Duxtami", shape = groupItemShape(1, 4))
                InfoSegmentRow("Package", BuildConfig.APPLICATION_ID, shape = groupItemShape(2, 4))
                InfoSegmentRow("Typeface", state.prefs.appFont.label, shape = groupItemShape(3, 4))
            }
        }

        // Technical, Source & Licenses
        item { SectionHeader(title = "Technical") }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ExpressiveActionRow(
                    title = "Source code",
                    subtitle = "github.com/duxtami/Rapleify",
                    icon = AppSymbol.OpenInNew,
                    shape = groupItemShape(0, 3),
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_REPO_URL))
                            )
                        }
                    }
                )
                ExpressiveActionRow(
                    title = "SystemUI limits",
                    subtitle = "Non-root boundaries",
                    icon = AppSymbol.Verified,
                    shape = groupItemShape(1, 3),
                    onClick = onOpenLimitationSheet
                )
                ExpressiveCard(shape = groupItemShape(2, 3)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppIcon(
                            symbol = AppSymbol.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Open-source",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• Shizuku API (Apache 2.0)\n" +
                            "• HiddenApiBypass (Apache 2.0)\n" +
                            "• Compose, Material 3 & DataStore (Apache 2.0)\n" +
                            "• Google Sans Flex & Inter (SIL OFL 1.1)\n" +
                            "• Ionicons by Ionic (MIT)\n" +
                            "• Brik liquid glass nav bar (Hotaro26, Apache 2.0)\n" +
                            "• backdrop & Capsule (Kyant0, Apache 2.0)\n" +
                            "• compose-floating-tab-bar (Elyes Mansour, Apache 2.0)\n" +
                            "• CarrierVanityName (nullbytepl) — custom carrier name inspiration",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AppFontControls(
    selected: AppFont,
    hasCustomFont: Boolean,
    busy: Boolean,
    onSelect: (AppFont) -> Unit,
    onImport: () -> Unit,
    onRemove: () -> Unit
) {
    Text(text = "App font", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(4.dp))
    Text(
        text = "Fonts and icons apply only inside Rapleify.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(12.dp))
    StepsySegmentedPillRow(
        options = AppFont.entries.filter { it != AppFont.CUSTOM || hasCustomFont },
        selectedOption = selected,
        labelProvider = { if (it == AppFont.GOOGLE_SANS) "Google" else it.label },
        onSelect = onSelect,
        enabled = !busy
    )
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilledTonalButton(
            onClick = onImport,
            enabled = !busy,
            modifier = Modifier.weight(1f)
        ) {
            AppIcon(AppSymbol.Import, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = when {
                    busy -> "Loading font…"
                    hasCustomFont -> "Replace font"
                    else -> "Import font"
                }
            )
        }
        if (hasCustomFont) {
            FilledTonalIconButton(onClick = onRemove, enabled = !busy) {
                AppIcon(AppSymbol.Remove, contentDescription = "Remove imported font")
            }
        }
    }
    Spacer(Modifier.height(4.dp))
    Text(
        text = "TTF or OTF · Up to 20 MB · Stored on this device",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun InfoSegmentRow(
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
                .padding(horizontal = 18.dp, vertical = 14.dp),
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
