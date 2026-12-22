package com.duxtami.rapleify

import com.duxtami.rapleify.status.FontScalePreset
import com.duxtami.rapleify.status.FontWeightPreset
import com.duxtami.rapleify.status.StatusBarIconSlot
import com.duxtami.rapleify.status.SystemStatusBarController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemStatusBarControllerTest {

    @Test
    fun parseAndFormatIconBlacklistHandlesNullEmptyAndUnknownTokens() {
        assertTrue(SystemStatusBarController.parseIconBlacklist("").isEmpty())
        assertTrue(SystemStatusBarController.parseIconBlacklist("null").isEmpty())
        val parsed = SystemStatusBarController.parseIconBlacklist("rotate, vowifi,custom_oem_slot,bad;token")
        assertEquals(setOf("rotate", "vowifi", "custom_oem_slot"), parsed)
        assertEquals("rotate,vowifi,custom_oem_slot", SystemStatusBarController.formatIconBlacklist(parsed))
    }

    @Test
    fun toggleIconBlacklistPreservesUnknownTokensAndClearsAlarmAliases() {
        val initial = setOf("rotate", "alarm", "alarm_clock", "custom_slot")
        val afterShowAlarm = SystemStatusBarController.toggleIconBlacklist(initial, StatusBarIconSlot.ALARM, hidden = false)
        assertFalse("alarm" in afterShowAlarm)
        assertFalse("alarm_clock" in afterShowAlarm)
        assertTrue("rotate" in afterShowAlarm)
        assertTrue("custom_slot" in afterShowAlarm)

        val afterHideVolte = SystemStatusBarController.toggleIconBlacklist(afterShowAlarm, StatusBarIconSlot.VOLTE, hidden = true)
        assertTrue("volte" in afterHideVolte)
        assertTrue("custom_slot" in afterHideVolte)
    }

    @Test
    fun presetsMapNearestValuesCleanly() {
        assertEquals(FontWeightPreset.NORMAL, FontWeightPreset.fromAdjustment(0))
        assertEquals(FontWeightPreset.MEDIUM, FontWeightPreset.fromAdjustment(150))
        assertEquals(FontWeightPreset.BOLD, FontWeightPreset.fromAdjustment(300))

        assertEquals(FontScalePreset.SMALL, FontScalePreset.fromScale(0.85f))
        assertEquals(FontScalePreset.DEFAULT, FontScalePreset.fromScale(1.0f))
        assertEquals(FontScalePreset.LARGE, FontScalePreset.fromScale(1.15f))
        assertEquals(FontScalePreset.XLARGE, FontScalePreset.fromScale(1.3f))
    }
}
