package com.duxtami.rapleify

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.duxtami.rapleify.data.model.AppTheme
import com.duxtami.rapleify.ui.components.ExpressiveToggleRow
import com.duxtami.rapleify.ui.theme.AppSymbol
import com.duxtami.rapleify.ui.theme.LocalAppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class IosSwitchTest {
    @get:Rule val compose = createComposeRule()

    private fun showToggle(
        checked: State<Boolean>,
        enabled: State<Boolean> = mutableStateOf(true),
        theme: State<AppTheme> = mutableStateOf(AppTheme.IOS),
        direction: State<LayoutDirection> = mutableStateOf(LayoutDirection.Ltr),
        onChange: (Boolean) -> Unit
    ) {
        compose.setContent {
            CompositionLocalProvider(
                LocalAppTheme provides theme.value,
                LocalLayoutDirection provides direction.value
            ) {
                MaterialTheme {
                    Column {
                        ExpressiveToggleRow(
                            title = "Network label",
                            subtitle = "Status bar",
                            checked = checked.value,
                            enabled = enabled.value,
                            icon = AppSymbol.Settings,
                            shape = RoundedCornerShape(14.dp),
                            onCheckedChange = onChange
                        )
                    }
                }
            }
        }
    }

    @Test
    fun thumbRowAndAccessibleClicksCommitOnceInBothThemes() {
        val checked = mutableStateOf(false)
        val theme = mutableStateOf(AppTheme.IOS)
        val changes = mutableListOf<Boolean>()
        showToggle(checked, theme = theme) { changes.add(it); checked.value = it }
        val row = compose.onNode(isToggleable())
        for (choice in AppTheme.entries) {
            compose.runOnIdle { theme.value = choice; changes.clear() }
            row.performTouchInput { click(Offset(width - 48.dp.toPx(), center.y)) }.assertIsOn()
            row.performTouchInput { click(Offset(64.dp.toPx(), center.y)) }.assertIsOff()
            row.performClick().assertIsOn()
            row.performClick().assertIsOff()
            compose.runOnIdle { assertEquals(listOf(true, false, true, false), changes) }
        }
    }

    @Test
    fun rapidTapsStayResponsiveWhilePreferenceWritesArriveLater() {
        val stored = mutableStateOf(false)
        val changes = mutableListOf<Boolean>()
        showToggle(stored) { changes.add(it) }
        val row = compose.onNode(isToggleable())
        compose.mainClock.autoAdvance = false
        try {
            row.performTouchInput { click(Offset(width - 48.dp.toPx(), center.y)) }
            compose.mainClock.advanceTimeBy(80)
            row.assertIsOn()
            row.performTouchInput { click(Offset(64.dp.toPx(), center.y)) }
            compose.mainClock.advanceTimeBy(80)
            row.assertIsOff()
            compose.runOnIdle { stored.value = true }
            compose.mainClock.advanceTimeBy(32)
            row.assertIsOff()
            compose.runOnIdle { stored.value = false }
            compose.mainClock.advanceTimeBy(100)
            row.assertIsOff()
            compose.runOnIdle { assertEquals(listOf(true, false), changes) }
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test
    fun rejectedPreferenceWriteReturnsToTheStoredValue() {
        val stored = mutableStateOf(false)
        val changes = mutableListOf<Boolean>()
        showToggle(stored) { changes.add(it) }
        val row = compose.onNode(isToggleable())
        compose.mainClock.autoAdvance = false
        try {
            row.performClick()
            compose.mainClock.advanceTimeBy(80)
            row.assertIsOn()
            compose.mainClock.advanceTimeBy(900)
            row.assertIsOff()
            compose.runOnIdle { assertEquals(listOf(true), changes) }
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test
    fun cancelledDragDoesNotCommitAndNextDragStillWorks() {
        val checked = mutableStateOf(false)
        val changes = mutableListOf<Boolean>()
        showToggle(checked) { changes.add(it); checked.value = it }
        val row = compose.onNode(isToggleable())
        row.performTouchInput {
            down(Offset(width - 48.dp.toPx(), center.y))
            moveBy(Offset(48.dp.toPx(), 0f))
            cancel()
        }.assertIsOff()
        compose.runOnIdle { assertTrue(changes.isEmpty()) }
        row.performTouchInput {
            down(Offset(width - 48.dp.toPx(), center.y))
            moveBy(Offset(48.dp.toPx(), 0f))
            up()
        }.assertIsOn()
        compose.runOnIdle { assertEquals(listOf(true), changes) }
    }

    @Test
    fun draggingBackFromAnEndStopDoesNotStickInEitherLayoutDirection() {
        val checked = mutableStateOf(false)
        val direction = mutableStateOf(LayoutDirection.Ltr)
        val changes = mutableListOf<Boolean>()
        showToggle(checked, direction = direction) { changes.add(it); checked.value = it }
        val row = compose.onNode(isToggleable())
        for (layout in LayoutDirection.entries) {
            compose.runOnIdle { direction.value = layout }
            row.performTouchInput {
                val sign = if (layout == LayoutDirection.Ltr) 1f else -1f
                val start = if (layout == LayoutDirection.Ltr) width - 48.dp.toPx() else 48.dp.toPx()
                down(Offset(start, center.y))
                moveBy(Offset(sign * 48.dp.toPx(), 0f))
                moveBy(Offset(-sign * 16.dp.toPx(), 0f))
                up()
            }.assertIsOff()
            compose.runOnIdle { assertTrue(changes.isEmpty()) }
        }
    }

    @Test
    fun disabledSwitchIgnoresTapsAndDragsThenCanBeEnabled() {
        val checked = mutableStateOf(false)
        val enabled = mutableStateOf(false)
        val changes = mutableListOf<Boolean>()
        showToggle(checked, enabled = enabled) { changes.add(it); checked.value = it }
        val row = compose.onNode(isToggleable())
        row.assertIsNotEnabled().performTouchInput {
            click()
            down(Offset(width - 48.dp.toPx(), center.y))
            moveBy(Offset(48.dp.toPx(), 0f))
            up()
        }.assertIsOff()
        compose.runOnIdle { assertTrue(changes.isEmpty()); enabled.value = true }
        row.performClick().assertIsOn()
        compose.runOnIdle { assertEquals(listOf(true), changes) }
    }
}
