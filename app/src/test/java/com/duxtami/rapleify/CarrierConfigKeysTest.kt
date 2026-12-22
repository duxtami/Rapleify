package com.duxtami.rapleify

import com.duxtami.rapleify.carrier.CarrierConfigKeys
import com.duxtami.rapleify.data.model.NetworkMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CarrierConfigKeysTest {

    @Test
    fun originalWithNoExtrasProducesRestoreSpec() {
        val spec = CarrierConfigKeys.buildSpec(NetworkMode.ORIGINAL)
        assertTrue(spec.isRestore)
        assertFalse(spec.hasAnyOverride())
    }

    @Test
    fun hideAllTextFallsBackSafelyToRestoreSpec() {
        val spec = CarrierConfigKeys.buildSpec(NetworkMode.HIDE_ALL_TEXT)
        assertTrue(spec.isRestore)
        assertTrue(spec.allKeys().isEmpty())
    }

    @Test
    fun hidePlusWritesVerifiedNrAdvancedKeysWithoutTouchingSignalBars() {
        val spec = CarrierConfigKeys.buildSpec(NetworkMode.HIDE_PLUS)
        assertFalse(spec.isRestore)
        val iconCfg = spec.strings[CarrierConfigKeys.KEY_5G_ICON_CONFIGURATION]!!
        assertFalse(iconCfg.contains("5G_Plus"))
        assertTrue(iconCfg.contains("connected_mmwave:5G"))
        assertTrue(iconCfg.contains("connected:5G"))
        assertEquals(
            CarrierConfigKeys.VALUE_UNREACHABLE_NR_ADV_BW_KHZ,
            spec.ints[CarrierConfigKeys.KEY_NR_ADVANCED_THRESHOLD_BW_KHZ]
        )
        assertEquals(0, spec.ints[CarrierConfigKeys.KEY_NR_ADVANCED_CAPABLE_PCO_ID])
        assertEquals(0, spec.intArrays[CarrierConfigKeys.KEY_ADDITIONAL_NR_ADVANCED_BANDS]?.size)
        assertEquals(false, spec.booleans[CarrierConfigKeys.KEY_INCLUDE_LTE_FOR_NR_ADV_BW])
        assertEquals(false, spec.booleans[CarrierConfigKeys.KEY_RATCHET_NR_ADV_BW_IDLE])
        assertEquals(false, spec.booleans[CarrierConfigKeys.KEY_ENABLE_NR_ADV_FOR_ROAMING])
        assertEquals("", spec.strings[CarrierConfigKeys.KEY_5G_ICON_DISPLAY_GRACE_PERIOD])
        assertEquals("", spec.strings[CarrierConfigKeys.KEY_5G_ICON_DISPLAY_SECONDARY_GRACE_PERIOD])
        assertEquals(0, spec.ints[CarrierConfigKeys.KEY_NR_ADV_BANDS_SECONDARY_TIMER_SEC])
        assertEquals(0, spec.ints[CarrierConfigKeys.KEY_NR_ADV_PCI_CHANGE_SECONDARY_TIMER_SEC])
        assertEquals(0, spec.stringArrays[CarrierConfigKeys.KEY_NT_5G_PLUS_DISPLAY_RULES]?.size)
        assertEquals(0, spec.stringArrays[CarrierConfigKeys.KEY_NT_5G_PLUS_PLUS_DISPLAY_RULES]?.size)
        assertEquals(false, spec.booleans[CarrierConfigKeys.KEY_NT_CARRIER_ENHANCE_NR_ICON])
        assertEquals(false, spec.booleans[CarrierConfigKeys.KEY_MTK_RATCHET_NR_BANDWIDTH])
        assertTrue(iconCfg.contains("restricted:None"))
        assertTrue(iconCfg.contains("legacy:None"))
        assertTrue(spec.allKeys().none { it in CarrierConfigKeys.FORBIDDEN_SIGNAL_BAR_KEYS })
    }

    @Test
    fun strictNrModeUsesNoneForIdleAndAnchorStates() {
        val spec = CarrierConfigKeys.buildSpec(NetworkMode.STRICT_NR)
        val iconCfg = spec.strings[CarrierConfigKeys.KEY_5G_ICON_CONFIGURATION]!!
        assertTrue(iconCfg.contains("not_restricted_rrc_idle:None"))
        assertTrue(iconCfg.contains("not_restricted_rrc_con:None"))
        assertTrue(iconCfg.contains("restricted:None"))
        assertTrue(iconCfg.contains("legacy:None"))
        assertFalse(iconCfg.contains("5G_Plus"))
        assertEquals(0, spec.stringArrays[CarrierConfigKeys.KEY_NT_5G_PLUS_DISPLAY_RULES]?.size)
        assertEquals(0, spec.stringArrays[CarrierConfigKeys.KEY_NT_5G_PLUS_PLUS_DISPLAY_RULES]?.size)
        assertEquals(false, spec.booleans[CarrierConfigKeys.KEY_NT_CARRIER_ENHANCE_NR_ICON])
    }

    @Test
    fun independentLtePlusAndDataOffTogglesWorkWithOriginalMode() {
        val spec = CarrierConfigKeys.buildSpec(
            mode = NetworkMode.ORIGINAL,
            hideLtePlus = true,
            hideDataRatWhenOff = true
        )
        assertFalse(spec.isRestore)
        assertEquals(true, spec.booleans[CarrierConfigKeys.KEY_HIDE_LTE_PLUS_DATA_ICON])
        assertEquals(
            CarrierConfigKeys.VALUE_UNREACHABLE_NR_ADV_BW_KHZ,
            spec.ints[CarrierConfigKeys.KEY_LTE_PLUS_THRESHOLD_BW_KHZ]
        )
        assertEquals(false, spec.booleans[CarrierConfigKeys.KEY_ALWAYS_SHOW_DATA_RAT_ICON])
        assertFalse(spec.strings.containsKey(CarrierConfigKeys.KEY_5G_ICON_CONFIGURATION))
    }

    @Test
    fun verifySuppressionReadBackDetectsActiveAndUnsuppressedStates() {
        val goodAospOnly = mapOf(
            CarrierConfigKeys.KEY_5G_ICON_CONFIGURATION to CarrierConfigKeys.VALUE_5G_ICON_CONFIG_HIDE_PLUS,
            CarrierConfigKeys.KEY_NR_ADVANCED_THRESHOLD_BW_KHZ to CarrierConfigKeys.VALUE_UNREACHABLE_NR_ADV_BW_KHZ.toString(),
            CarrierConfigKeys.KEY_NT_5G_PLUS_DISPLAY_RULES to "<default/unset>"
        )
        val goodNothing = mapOf(
            CarrierConfigKeys.KEY_5G_ICON_CONFIGURATION to CarrierConfigKeys.VALUE_5G_ICON_CONFIG_HIDE_PLUS,
            CarrierConfigKeys.KEY_NR_ADVANCED_THRESHOLD_BW_KHZ to CarrierConfigKeys.VALUE_UNREACHABLE_NR_ADV_BW_KHZ.toString(),
            CarrierConfigKeys.KEY_NT_5G_PLUS_DISPLAY_RULES to "[]",
            CarrierConfigKeys.KEY_NT_5G_PLUS_PLUS_DISPLAY_RULES to "[]",
            CarrierConfigKeys.KEY_NT_CARRIER_ENHANCE_NR_ICON to "false"
        )
        val badNothingRules = mapOf(
            CarrierConfigKeys.KEY_5G_ICON_CONFIGURATION to CarrierConfigKeys.VALUE_5G_ICON_CONFIG_HIDE_PLUS,
            CarrierConfigKeys.KEY_NR_ADVANCED_THRESHOLD_BW_KHZ to CarrierConfigKeys.VALUE_UNREACHABLE_NR_ADV_BW_KHZ.toString(),
            CarrierConfigKeys.KEY_NT_5G_PLUS_DISPLAY_RULES to "[NR, UWB]",
            CarrierConfigKeys.KEY_NT_5G_PLUS_PLUS_DISPLAY_RULES to "[NRCA]",
            CarrierConfigKeys.KEY_NT_CARRIER_ENHANCE_NR_ICON to "true"
        )
        val bad = mapOf(
            CarrierConfigKeys.KEY_5G_ICON_CONFIGURATION to "connected_mmwave:5G_Plus,connected:5G",
            CarrierConfigKeys.KEY_NR_ADVANCED_THRESHOLD_BW_KHZ to "20000"
        )
        assertTrue(CarrierConfigKeys.verifySuppressionReadBack(goodAospOnly))
        assertTrue(CarrierConfigKeys.verifySuppressionReadBack(goodNothing))
        assertFalse(CarrierConfigKeys.verifySuppressionReadBack(badNothingRules))
        assertFalse(CarrierConfigKeys.verifySuppressionReadBack(bad))
        assertFalse(CarrierConfigKeys.verifySuppressionReadBack(emptyMap()))
    }

    @Test
    fun formatConfigValueFormatsStringAndIntArrays() {
        assertEquals("<default/unset>", CarrierConfigKeys.formatConfigValue(null))
        assertEquals("[]", CarrierConfigKeys.formatConfigValue(emptyArray<String>()))
        assertEquals("[NR, UWB]", CarrierConfigKeys.formatConfigValue(arrayOf("NR", "UWB")))
        assertEquals("[1, 2]", CarrierConfigKeys.formatConfigValue(intArrayOf(1, 2)))
        assertEquals("true", CarrierConfigKeys.formatConfigValue(true))
    }

    @Test
    fun diagnosticKeyFilterIncludesVendorKeysAndExcludesNoiseSignalBarsAndPii() {
        assertTrue(CarrierConfigKeys.isSafeDiagnosticKey("mtk_5g_plus_icon_bool"))
        assertTrue(CarrierConfigKeys.isSafeDiagnosticKey("nt_show_5g_plus_bool"))
        assertTrue(CarrierConfigKeys.isSafeDiagnosticKey("show_5g_plus_icon_bool"))
        assertTrue(CarrierConfigKeys.isSafeDiagnosticKey("unmetered_nr_sa_mmwave_bool"))
        assertTrue(CarrierConfigKeys.isSafeDiagnosticKey(CarrierConfigKeys.KEY_NR_ADVANCED_THRESHOLD_BW_KHZ))
        assertTrue(CarrierConfigKeys.isSafeDiagnosticKey(CarrierConfigKeys.KEY_LTE_PLUS_THRESHOLD_BW_KHZ))
        assertFalse(CarrierConfigKeys.isSafeDiagnosticKey("carrier_instant_lettering_available_bool"))
        assertFalse(CarrierConfigKeys.isSafeDiagnosticKey("ims.supported_rats_int_array"))
        assertFalse(CarrierConfigKeys.isSafeDiagnosticKey("imsserviceentitlement.entitlement_version_int"))
        assertFalse(CarrierConfigKeys.isSafeDiagnosticKey("iwlan.diffie_hellman_groups_int_array"))
        assertFalse(CarrierConfigKeys.isSafeDiagnosticKey("5g_nr_ssrsrp_thresholds_int_array"))
        assertFalse(CarrierConfigKeys.isSafeDiagnosticKey("mtk_imsi_prefix_string"))
        assertFalse(CarrierConfigKeys.isSafeDiagnosticKey("lte_rsrp_thresholds_int_array"))
    }

    @Test
    fun customCarrierNameOverridesOnlyCarrierNameKeysWhenOriginal() {
        val spec = CarrierConfigKeys.buildSpec(
            mode = NetworkMode.ORIGINAL,
            customCarrierName = "  Rapleify 5G  "
        )
        assertFalse(spec.isRestore)
        assertEquals(true, spec.booleans[CarrierConfigKeys.KEY_CARRIER_NAME_OVERRIDE])
        assertEquals("Rapleify 5G", spec.strings[CarrierConfigKeys.KEY_CARRIER_NAME])
        assertFalse(spec.strings.containsKey(CarrierConfigKeys.KEY_5G_ICON_CONFIGURATION))
        assertTrue(spec.allKeys().none { it in CarrierConfigKeys.FORBIDDEN_SIGNAL_BAR_KEYS })
    }

    @Test
    fun blankCarrierNameFallsBackToRestoreAndLongNameIsCapped() {
        val blankSpec = CarrierConfigKeys.buildSpec(
            mode = NetworkMode.ORIGINAL,
            customCarrierName = "   "
        )
        assertTrue(blankSpec.isRestore)

        val longName = "A".repeat(80)
        val cappedSpec = CarrierConfigKeys.buildSpec(
            mode = NetworkMode.HIDE_PLUS,
            customCarrierName = longName
        )
        assertFalse(cappedSpec.isRestore)
        assertEquals(CarrierConfigKeys.MAX_CARRIER_NAME_LENGTH, cappedSpec.strings[CarrierConfigKeys.KEY_CARRIER_NAME]?.length)
        assertEquals(true, cappedSpec.booleans[CarrierConfigKeys.KEY_CARRIER_NAME_OVERRIDE])
        assertEquals(CarrierConfigKeys.VALUE_5G_ICON_CONFIG_HIDE_PLUS, cappedSpec.strings[CarrierConfigKeys.KEY_5G_ICON_CONFIGURATION])
    }
}
