package com.duxtami.rapleify.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duxtami.rapleify.ui.theme.AppIcon
import com.duxtami.rapleify.ui.theme.AppSymbol
import kotlin.math.roundToInt

private val GlassRim = BorderStroke(
    0.8.dp,
    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.54f), Color.White.copy(alpha = 0.08f)))
)

@Composable
internal fun Modifier.pressScale(source: MutableInteractionSource, downScale: Float = 0.95f): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (pressed) downScale else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = if (pressed) 1100f else 380f),
        label = "pressScale"
    )
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

@Composable
internal fun LiquidButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tonal: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = source,
        modifier = modifier.pressScale(source),
        shape = CircleShape,
        color = when {
            !enabled -> colors.surfaceContainerHigh
            tonal -> colors.primaryContainer
            else -> colors.primary
        },
        contentColor = when {
            !enabled -> colors.onSurfaceVariant.copy(alpha = 0.65f)
            tonal -> colors.onPrimaryContainer
            else -> colors.onPrimary
        },
        border = if (enabled) GlassRim else null,
        shadowElevation = if (enabled) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.heightIn(min = 46.dp).padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center
        ) {
            androidx.compose.material3.ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                content()
            }
        }
    }
}

@Composable
internal fun ScreenHeader(title: String, onAction: () -> Unit, back: Boolean = false) {
    val source = remember { MutableInteractionSource() }
    val action: @Composable () -> Unit = {
        Surface(
            onClick = onAction,
            interactionSource = source,
            modifier = Modifier.size(48.dp).pressScale(source, 0.88f),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = CircleShape,
            border = GlassRim,
            shadowElevation = 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                AppIcon(
                    symbol = if (back) AppSymbol.ArrowBack else AppSymbol.Settings,
                    contentDescription = if (back) "Back" else "Settings",
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (back) action()
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).padding(start = if (back) 12.dp else 4.dp, end = 8.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (!back) action()
    }
}

@Composable
internal fun <T> IosSegmentedControl(
    options: List<T>,
    selectedOption: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val selectedIndex = options.indexOf(selectedOption)
    val position = animateFloatAsState(
        selectedIndex.coerceAtLeast(0).toFloat(),
        spring(dampingRatio = 0.82f, stiffness = 520f),
        label = "segmentPosition"
    )
    val indicator = if (colors.surface.luminance() < 0.5f) Color(0xFF56565C) else Color.White
    Box(
        modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.62f)
            .background(colors.surfaceContainerHigh, CircleShape).padding(3.dp)
    ) {
        if (selectedIndex >= 0) {
            Box(
                Modifier.matchParentSize()
                    .layout { measurable, constraints ->
                        val width = constraints.maxWidth.toFloat() / options.size
                        val thumb = measurable.measure(Constraints.fixed(width.roundToInt(), constraints.maxHeight))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            thumb.placeRelative((position.value * width).roundToInt(), 0)
                        }
                    }
                    .shadow(3.dp, CircleShape)
                    .background(indicator, CircleShape)
                    .border(GlassRim, CircleShape)
            )
        }
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            options.forEach { option ->
                val selected = option == selectedOption
                val source = remember { MutableInteractionSource() }
                val focused by source.collectIsFocusedAsState()
                Box(
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                        .pressScale(source, 0.91f)
                        .then(if (focused) Modifier.border(2.dp, colors.primary, CircleShape) else Modifier)
                        .selectable(
                            selected = selected,
                            interactionSource = source,
                            indication = null,
                            enabled = enabled,
                            role = Role.RadioButton
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(option)
                        }
                        .padding(horizontal = 3.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labelProvider(option),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 13.sp,
                        color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun LiquidSwitch(
    checked: Boolean,
    enabled: Boolean,
    source: MutableInteractionSource,
    onCheckedChange: (Boolean) -> Unit
) {
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val direction = LocalLayoutDirection.current
    val onCommit by rememberUpdatedState(onCheckedChange)
    var drag by remember(checked, enabled, direction) { mutableStateOf<Float?>(null) }
    val rest = if (checked) 1f else 0f
    val progress by animateFloatAsState(
        targetValue = drag ?: rest,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1000f),
        label = "switchPosition"
    )
    val stretch = pressed || drag != null
    val scaleX = animateFloatAsState(if (stretch) 1.13f else 1f, spring(0.6f, 250f), label = "thumbWidth")
    val scaleY = animateFloatAsState(if (stretch) 1.19f else 1f, spring(0.7f, 250f), label = "thumbHeight")
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val track = lerp(
        if (dark) Color(0xFF515156) else Color(0xFFD1D1D6),
        if (dark) Color(0xFF30D158) else Color(0xFF34C759),
        progress
    )
    val travel = 20.dp
    Box(
        modifier = Modifier.size(64.dp, 48.dp)
            .pointerInput(checked, enabled, direction) {
                if (!enabled) return@pointerInput
                val range = travel.toPx() * if (direction == LayoutDirection.Rtl) -1f else 1f
                detectHorizontalDragGestures(
                    onDragStart = { drag = rest },
                    onDragCancel = { drag = null },
                    onDragEnd = {
                        val target = (drag ?: rest) >= 0.5f
                        drag = null
                        if (target != checked) onCommit(target)
                    }
                ) { change, delta ->
                    change.consume()
                    drag = ((drag ?: rest) + delta / range).coerceIn(0f, 1f)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier.size(64.dp, 28.dp).background(track, CircleShape)
                .then(if (focused) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
        )
        Box(
            Modifier.offset { IntOffset((2.dp.toPx() + travel.toPx() * progress).roundToInt(), 0) }
                .size(40.dp, 24.dp)
                .graphicsLayer {
                    this.scaleX = scaleX.value
                    this.scaleY = scaleY.value
                }
                .shadow(3.dp, CircleShape)
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF5F6FA))), CircleShape)
                .border(GlassRim, CircleShape)
        )
    }
}
