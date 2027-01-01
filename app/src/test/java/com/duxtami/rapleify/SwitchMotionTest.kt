package com.duxtami.rapleify

import com.duxtami.rapleify.ui.components.lensScaleX
import com.duxtami.rapleify.ui.components.lensScaleY
import com.duxtami.rapleify.ui.components.switchLift
import com.duxtami.rapleify.ui.components.switchStretch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SwitchMotionTest {
    @Test
    fun lensStaysClearUntilBothSpringsFinishCrossing() {
        assertEquals(0f, switchLift(0f, 0f, 0f), 0f)
        assertEquals(0f, switchLift(1f, 1f, 0f), 0f)
        assertEquals(1f, switchLift(0f, 0f, 1f), 0f)
        assertEquals(1f, switchLift(0.8f, 0.4f, 0f), 0f)
        assertTrue(switchLift(1f, 0.7f, 0f) > 0.8f)
        assertEquals(0f, switchLift(1.04f, 1.01f, -0.05f), 0f)
        assertEquals(1f, switchLift(0.1f, 0.2f, 1.1f), 0f)
    }

    @Test
    fun liftingIsSymmetricAcrossOnAndOffTransitions() {
        for (step in 0..100) {
            val position = step / 100f
            val shell = position * 0.6f
            assertEquals(
                switchLift(position, shell, 0.3f),
                switchLift(1f - position, 1f - shell, 0.3f),
                0.0001f
            )
        }
    }

    @Test
    fun stretchTracksDirectionAndRemainsBoundedDuringReversal() {
        assertTrue(switchStretch(0.51f, 0.4f) > 0f)
        assertTrue(switchStretch(0.49f, 0.4f) > 0f)
        assertTrue(switchStretch(0.51f, 0.6f) < 0f)
        assertEquals(0f, switchStretch(0.5f, 0.5f), 0f)
        assertEquals(0.65f, switchStretch(1f, 0f), 0f)
        assertEquals(-0.55f, switchStretch(0f, 1f), 0f)
    }

    @Test
    fun lensReturnsToRestAndStretchesWithoutInvertingItsScale() {
        for (velocity in listOf(-2f, -1f, 0f, 1f, 2f)) {
            assertEquals(1f, lensScaleX(0f, velocity), 0f)
            assertEquals(1f, lensScaleY(0f, velocity), 0f)
            assertTrue(lensScaleX(1f, velocity) > 1f)
            assertTrue(lensScaleY(1f, velocity) > 1f)
        }
        assertEquals(1.45f, lensScaleX(1f, 0f), 0.0001f)
        assertEquals(1.52f, lensScaleY(1f, 0f), 0.0001f)
        assertTrue(lensScaleX(1f, 0.5f) > lensScaleX(1f, -0.5f))
        assertTrue(lensScaleY(1f, 0.5f) < lensScaleY(1f, -0.5f))
    }
}
