package com.duxtami.rapleify

import com.duxtami.rapleify.carrier.DeviceInspector
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceInspectorTest {

    @Test
    fun prefersBrokerOnAndroid16OrOct2025SecurityPatch() {
        assertTrue(DeviceInspector.shouldPreferBrokerPath(apiLevel = 36, securityPatch = "2025-06-05"))
        assertTrue(DeviceInspector.shouldPreferBrokerPath(apiLevel = 35, securityPatch = "2025-10-01"))
        assertTrue(DeviceInspector.shouldPreferBrokerPath(apiLevel = 35, securityPatch = "2026-12-05"))
        assertFalse(DeviceInspector.shouldPreferBrokerPath(apiLevel = 35, securityPatch = "2025-09-05"))
        assertFalse(DeviceInspector.shouldPreferBrokerPath(apiLevel = 34, securityPatch = "2024-11-01"))
    }

    @Test
    fun detectsNothingPhone2aPlusCorrectly() {
        val compat = DeviceInspector.inspect(
            manufacturer = "Nothing",
            model = "A142P",
            device = "PacmanPro",
            androidVersion = "15",
            apiLevel = 35,
            securityPatch = "2025-08-01",
            nothingOsVersion = "3.0"
        )
        assertTrue(compat.isNothingDevice)
        assertTrue(compat.isNothingPhone2aPlus)
        assertFalse(compat.prefersBrokerPath)
        assertTrue(compat.romCaveat?.contains("Nothing Phone (2a) Plus") == true)
    }

    @Test
    fun nonNothingDeviceReportsGenericAndroidSupport() {
        val compat = DeviceInspector.inspect(
            manufacturer = "Google",
            model = "Pixel 9",
            device = "tokay",
            androidVersion = "16",
            apiLevel = 36,
            securityPatch = "2026-10-05",
            nothingOsVersion = null
        )
        assertFalse(compat.isNothingDevice)
        assertFalse(compat.isNothingPhone2aPlus)
        assertTrue(compat.prefersBrokerPath)
    }
}
