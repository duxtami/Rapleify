package com.duxtami.rapleify.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.duxtami.rapleify.ui.theme.LocalSemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechnicalLimitationSheet(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantics = LocalSemanticColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = semantics.warningContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = semantics.warning,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Column {
                    Text(
                        text = "Why \"Hide complete text\" is locked",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Honest Shizuku (UID 2000) boundary",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "Rapleify refuses to ship fake toggles. While Shizuku can suppress the \"+\" symbol (5G+ → 5G) through Android's CarrierConfig API, hiding the entire network text (\"5G\", \"4G\", \"LTE\") while keeping signal bars visible is blocked on unrooted stock Android and Nothing OS:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val items = listOf(
                    "1. Combined SystemUI component" to
                        "In AOSP and Nothing OS SystemUI (status_bar_mobile_signal_group.xml), the mobile_type badge and mobile_signal bars live inside a single mobile_group view cluster.",
                    "2. icon_blacklist is all-or-nothing" to
                        "Settings.Secure.icon_blacklist only accepts \"mobile\", which hides both the signal bars AND the network text together. No slot exists for mobile_type alone.",
                    "3. CarrierConfig cannot blank active RAT" to
                        "NetworkTypeController maps 5G+ → 5G via CarrierConfig, but offers no key to hide the underlying 5G/4G/LTE label while mobile data is connected.",
                    "4. Fabricated overlays require root" to
                        "`cmd overlay fabricate` requires UID 0 (root) on modern Android. SystemUI does not mark mobile type drawables as public <overlayable> resources, so third-party RRO APKs cannot override them.",
                    "5. What would actually be required" to
                        "Hiding only mobile_type requires modifying SystemUI bytecode/resources directly (root, Magisk/KernelSU overlay, or LSPosed hook). Rapleify does not silently introduce root or LSPosed dependencies."
                )
                items.forEachIndexed { index, (title, body) ->
                    LimitationRow(
                        title = title,
                        body = body,
                        shape = groupItemShape(index, items.size)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = androidx.compose.foundation.shape.CircleShape
            ) {
                Text(
                    text = "Got it",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun LimitationRow(
    title: String,
    body: String,
    shape: androidx.compose.ui.graphics.Shape
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
