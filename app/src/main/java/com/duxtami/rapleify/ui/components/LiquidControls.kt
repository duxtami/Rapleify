package com.duxtami.rapleify.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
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
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duxtami.rapleify.data.model.AppTheme
import com.duxtami.rapleify.ui.glass.backdrop.backdrops.rememberCanvasBackdrop
import com.duxtami.rapleify.ui.glass.backdrop.drawPlainBackdrop
import com.duxtami.rapleify.ui.glass.backdrop.effects.blur
import com.duxtami.rapleify.ui.glass.backdrop.effects.lens
import com.duxtami.rapleify.ui.glass.isGlassAllowed
import com.duxtami.rapleify.ui.theme.AppIcon
import com.duxtami.rapleify.ui.theme.AppSymbol
import com.duxtami.rapleify.ui.theme.LocalAppTheme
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
    if (LocalAppTheme.current == AppTheme.MATERIAL_YOU) {
        if (tonal) {
            FilledTonalButton(onClick, modifier, enabled, content = content)
        } else {
            Button(onClick, modifier, enabled, content = content)
        }
        return
    }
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
    val material = LocalAppTheme.current == AppTheme.MATERIAL_YOU
    val source = remember { MutableInteractionSource() }
    val icon: @Composable () -> Unit = {
        AppIcon(
            symbol = if (back) AppSymbol.ArrowBack else AppSymbol.Settings,
            contentDescription = if (back) "Back" else "Settings",
            modifier = Modifier.size(24.dp),
            tint = if (material) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
        )
    }
    val action: @Composable () -> Unit = {
        if (material) {
            IconButton(onClick = onAction, content = icon)
        } else {
            Surface(
                onClick = onAction,
                interactionSource = source,
                modifier = Modifier.size(48.dp).pressScale(source, 0.88f),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = CircleShape,
                border = GlassRim,
                shadowElevation = 2.dp
            ) {
                Box(contentAlignment = Alignment.Center) { icon() }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (back) action()
        Text(
            text = title,
            style = if (material) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).padding(start = if (back) 12.dp else 4.dp, end = 8.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (!back) action()
    }
}

@Composable
internal fun <T> SegmentedControl(
    options: List<T>,
    selectedOption: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    val material = LocalAppTheme.current == AppTheme.MATERIAL_YOU
    val haptics = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val selectedIndex = options.indexOf(selectedOption)
    val position = animateFloatAsState(
        selectedIndex.coerceAtLeast(0).toFloat(),
        spring(dampingRatio = 0.82f, stiffness = 520f),
        label = "segmentPosition"
    )
    val indicator = when {
        material -> colors.primary
        colors.surface.luminance() < 0.5f -> colors.surfaceContainerHighest
        else -> Color.White
    }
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
                    .then(if (material) Modifier else Modifier.shadow(3.dp, CircleShape))
                    .background(indicator, CircleShape)
                    .then(if (material) Modifier else Modifier.border(GlassRim, CircleShape))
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
                        color = when {
                            !selected -> colors.onSurfaceVariant
                            material -> colors.onPrimary
                            else -> colors.onSurface
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private val TrackWidth = 64.dp
private val TrackHeight = 28.dp
private val ThumbWidth = 40.dp
private val ThumbInset = 2.dp
private val ThumbTravel = TrackWidth - ThumbWidth - ThumbInset * 2

internal fun liquidAmount(position: Float, contact: Float): Float =
    maxOf(contact, 4f * position * (1f - position)).coerceIn(0f, 1f)

private fun DrawScope.drawSwitchTrack(position: Float, off: Color, on: Color, left: Float = 0f) {
    val height = TrackHeight.toPx()
    val width = TrackWidth.toPx()
    val radius = CornerRadius(height / 2f)
    val top = center.y - height / 2f
    drawRoundRect(off, Offset(left, top), Size(width, height), radius)
    val progress = position.coerceIn(0f, 1f)
    val fill = height + (width - height) * progress
    val start = if (layoutDirection == LayoutDirection.Rtl) width - fill else 0f
    drawRoundRect(on, Offset(left + start, top), Size(fill, height), radius, alpha = (progress * 2f).coerceAtMost(1f))
}

@Composable
internal fun AppSwitch(
    checked: Boolean,
    enabled: Boolean,
    source: MutableInteractionSource,
    onCheckedChange: (Boolean) -> Unit
) {
    val direction = LocalLayoutDirection.current
    val onCommit by rememberUpdatedState(onCheckedChange)
    var drag by remember(checked, enabled, direction) { mutableStateOf<Float?>(null) }
    val rest = if (checked) 1f else 0f
    val gesture = Modifier.pointerInput(checked, enabled, direction) {
        if (!enabled) return@pointerInput
        val range = ThumbTravel.toPx() * if (direction == LayoutDirection.Rtl) -1f else 1f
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
    }
    if (LocalAppTheme.current == AppTheme.MATERIAL_YOU) {
        Switch(
            checked = (drag ?: rest) >= 0.5f,
            onCheckedChange = null,
            enabled = enabled,
            interactionSource = source,
            modifier = Modifier.heightIn(min = 48.dp).then(gesture)
        )
        return
    }

    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val position by animateFloatAsState(
        targetValue = drag ?: rest,
        animationSpec = if (drag != null) snap() else spring(dampingRatio = 0.74f, stiffness = 390f),
        label = "switchPosition"
    )
    val contact by animateFloatAsState(
        if (pressed || drag != null) 1f else 0f,
        spring(dampingRatio = 0.74f, stiffness = 450f),
        label = "switchContact"
    )
    val liquid by remember { derivedStateOf { liquidAmount(position, contact) } }
    val moving by remember { derivedStateOf { liquid > 0.01f } }
    val colors = MaterialTheme.colorScheme
    val off = colors.onSurface.copy(alpha = 0.2f)
    val on = if (colors.surface.luminance() < 0.5f) Color(0xFF30D158) else Color(0xFF34C759)
    val refraction = if (moving && isGlassAllowed() && LocalView.current.isHardwareAccelerated) {
        val track = rememberCanvasBackdrop {
            val progress = if (direction == LayoutDirection.Rtl) 1f - position else position
            val left = ThumbInset.toPx() + ThumbTravel.toPx() * progress
            drawSwitchTrack(position, off, on, -left)
        }
        Modifier.drawPlainBackdrop(
            backdrop = track,
            shape = { CircleShape },
            effects = {
                blur(0.75.dp.toPx())
                lens(6.dp.toPx(), 8.dp.toPx(), depthEffect = true)
            }
        )
    } else Modifier
    Box(
        modifier = Modifier.size(TrackWidth, 48.dp).then(gesture),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier.size(TrackWidth, TrackHeight).drawBehind { drawSwitchTrack(position, off, on) }
                .then(if (focused) Modifier.border(2.dp, colors.primary, CircleShape) else Modifier)
        )
        Box(
            Modifier.offset { IntOffset((ThumbInset.toPx() + ThumbTravel.toPx() * position).roundToInt(), 0) }
                .size(ThumbWidth, TrackHeight - ThumbInset * 2)
                .graphicsLayer {
                    scaleX = 1f + 0.18f * liquid
                    scaleY = 1f + 0.32f * liquid
                    shape = CircleShape
                    shadowElevation = (2f + 3f * liquid).dp.toPx()
                }
                .clip(CircleShape)
                .then(refraction)
                .drawWithCache {
                    val frost = Brush.verticalGradient(listOf(Color.White, Color(0xFFF5F6FA)))
                    val reflection = Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.72f), Color.Transparent, Color.White.copy(alpha = 0.42f))
                    )
                    onDrawBehind {
                        drawRect(frost, alpha = 1f - 0.84f * liquid)
                        drawRect(reflection, alpha = liquid)
                    }
                }
                .border(GlassRim, CircleShape)
        )
    }
}
