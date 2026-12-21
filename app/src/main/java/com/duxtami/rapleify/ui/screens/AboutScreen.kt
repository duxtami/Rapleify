package com.duxtami.rapleify.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.duxtami.rapleify.BuildConfig
import com.duxtami.rapleify.data.model.ThemeMode
import com.duxtami.rapleify.ui.components.ExpressiveActionRow
import com.duxtami.rapleify.ui.components.ExpressiveCard
import com.duxtami.rapleify.ui.components.ExpressiveToggleRow
import com.duxtami.rapleify.ui.components.RapleifyBrandMark
import com.duxtami.rapleify.ui.components.SectionHeader
import com.duxtami.rapleify.ui.components.groupItemShape
import com.duxtami.rapleify.viewmodel.RapleifyUiState

@Composable
fun AboutScreen(
    state: RapleifyUiState,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onOpenLimitationSheet: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                    text = "About",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Appearance, creator details, and open-source notices.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Identity Card
        item {
            ExpressiveCard(shape = RoundedCornerShape(28.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RapleifyBrandMark(size = 76.dp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Rapleify",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(12.dp))
                    InfoPair("Developer", "Duxtami")
                    Spacer(modifier = Modifier.height(6.dp))
                    InfoPair("Package", BuildConfig.APPLICATION_ID)
                    Spacer(modifier = Modifier.height(6.dp))
                    InfoPair("Typeface", "Google Sans Flex (OFL 1.1)")
                }
            }
        }

        // Appearance Settings
        item { SectionHeader(title = "Appearance") }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ExpressiveCard(shape = groupItemShape(0, 2)) {
                    Text(
                        text = "Theme mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = state.prefs.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                                label = {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }
                ExpressiveToggleRow(
                    title = "Material You dynamic color",
                    subtitle = "Pull accent palette from wallpaper on Android 12+",
                    checked = state.prefs.dynamicColor,
                    icon = Icons.Rounded.Palette,
                    shape = groupItemShape(1, 2),
                    onCheckedChange = onSetDynamicColor
                )
            }
        }

        // Technical Architecture & Open Source
        item { SectionHeader(title = "Technical & open source") }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ExpressiveActionRow(
                    title = "Feasibility & SystemUI boundary",
                    subtitle = "How Rapleify suppresses \"+\" safely and what Shizuku cannot alter",
                    icon = Icons.Rounded.Verified,
                    shape = groupItemShape(0, 2),
                    onClick = onOpenLimitationSheet
                )
                ExpressiveCard(shape = groupItemShape(1, 2)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Open-source libraries",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• Shizuku API (dev.rikka.shizuku) — Apache 2.0\n" +
                            "• AndroidHiddenApiBypass (LSPosed) — Apache 2.0\n" +
                            "• Jetpack Compose, Material 3, Navigation & DataStore — Apache 2.0\n" +
                            "• Google Sans Flex variable typeface — SIL Open Font License 1.1",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoPair(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
