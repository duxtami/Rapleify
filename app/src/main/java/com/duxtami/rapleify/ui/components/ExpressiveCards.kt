package com.duxtami.rapleify.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.duxtami.rapleify.ui.glass.shapes.ContinuousRoundedRectangle
import com.duxtami.rapleify.ui.theme.AppIcon
import com.duxtami.rapleify.ui.theme.AppSymbol

private val GroupShape = ContinuousRoundedRectangle(size = 20.dp)

fun groupItemShape(index: Int, count: Int): Shape {
    val top = if (index == 0) 20.dp else 0.dp
    val bottom = if (index == count - 1) 20.dp else 0.dp
    return ContinuousRoundedRectangle(top, top, bottom, bottom)
}

@Composable
internal fun GroupedRows(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(GroupShape)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
        verticalArrangement = Arrangement.spacedBy(0.5.dp),
        content = content
    )
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 8.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        trailing?.invoke()
    }
}

@Composable
fun ExpressiveCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape: Shape = GroupShape,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    containerColor: Color,
    contentColor: Color,
    leadingIcon: AppSymbol? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                AppIcon(
                    symbol = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun tileColor(symbol: AppSymbol) = when (symbol) {
    AppSymbol.BatteryChargingFull, AppSymbol.BatteryFull, AppSymbol.NetworkCell,
    AppSymbol.SignalCellularAlt, AppSymbol.CellTower, AppSymbol.WifiTethering -> Color(0xFF25AE54)
    AppSymbol.Alarm, AppSymbol.Schedule, AppSymbol.DataUsage -> Color(0xFFFF8A16)
    AppSymbol.DoNotDisturbOn, AppSymbol.VpnKey, AppSymbol.Headset -> Color(0xFF8057D9)
    AppSymbol.Lock, AppSymbol.ScreenRotation -> Color(0xFFE84156)
    AppSymbol.Code, AppSymbol.Verified -> Color(0xFF737382)
    else -> Color(0xFF0879F2)
}

@Composable
private fun PreferenceRow(
    title: String,
    subtitle: String,
    icon: AppSymbol,
    modifier: Modifier,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(34.dp).background(tileColor(icon), ContinuousRoundedRectangle(size = 9.dp)),
            contentAlignment = Alignment.Center
        ) {
            AppIcon(icon, null, Modifier.size(21.dp), Color.White)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing()
    }
}

@Composable
fun ExpressiveToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    icon: AppSymbol,
    shape: Shape,
    onCheckedChange: (Boolean) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(
        if (pressed) colors.surfaceContainerHigh else colors.surfaceContainerLow,
        label = "switchRow"
    )
    val commit: (Boolean) -> Unit = { next ->
        if (enabled && next != checked) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onCheckedChange(next)
        }
    }
    PreferenceRow(
        title, subtitle, icon,
        modifier = Modifier.clip(shape).background(background).alpha(if (enabled) 1f else 0.58f)
            .toggleable(
                value = checked,
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = commit
            )
    ) {
        LiquidSwitch(checked, enabled, source, commit)
    }
}

@Composable
fun ExpressiveActionRow(
    title: String,
    subtitle: String,
    icon: AppSymbol,
    shape: Shape,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    PreferenceRow(
        title, subtitle, icon,
        modifier = Modifier.pressScale(source, 0.985f).clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(interactionSource = source, indication = LocalIndication.current, role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        AppIcon(AppSymbol.ChevronRight, null, Modifier.size(17.dp), MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
