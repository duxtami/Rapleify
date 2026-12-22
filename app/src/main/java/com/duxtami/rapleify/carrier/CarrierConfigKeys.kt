package com.duxtami.rapleify.carrier

import android.os.PersistableBundle
import com.duxtami.rapleify.data.model.NetworkMode

/**
 * Pure-Kotlin representation of CarrierConfig overrides so bundle generation and safety invariants
 * can be verified with standard JVM unit tests.
 */
data class CarrierConfigSpec(
    val isRestore: Boolean,
    val strings: Map<String, String> = emptyMap(),
    val stringArrays: Map<String, Array<String>> = emptyMap(),
    val ints: Map<String, Int> = emptyMap(),
    val intArrays: Map<String, IntArray> = emptyMap(),
    val booleans: Map<String, Boolean> = emptyMap()
) {
    fun allKeys(): Set<String> =
        strings.keys + stringArrays.keys + ints.keys + intArrays.keys + booleans.keys

    fun toPersistableBundle(): PersistableBundle? {
        if (isRestore) return null
        return PersistableBundle().apply {
            strings.forEach { (k, v) -> putString(k, v) }
            stringArrays.forEach { (k, v) -> putStringArray(k, v) }
            ints.forEach { (k, v) -> putInt(k, v) }
            intArrays.forEach { (k, v) -> putIntArray(k, v) }
            booleans.forEach { (k, v) -> putBoolean(k, v) }
        }
    }

    fun hasAnyOverride(): Boolean = !isRestore && allKeys().isNotEmpty()
}

/**
 * Verified AOSP, Nothing OS 4.1, and MediaTek CarrierConfigManager keys controlling mobile
 * network technology indicator display.
 *
 * Safety invariant: Rapleify NEVER touches signal-strength threshold arrays
 * (ssrsrp/ssrsrq/sssinr/rsrp) or SystemUI's icon_blacklist "mobile" slot, so mobile signal bars
 * always remain intact and accurate.
 */
object CarrierConfigKeys {
    const val KEY_5G_ICON_CONFIGURATION = "5g_icon_configuration_string"
    const val KEY_NR_ADVANCED_THRESHOLD_BW_KHZ = "nr_advanced_threshold_bandwidth_khz_int"
    const val KEY_ADDITIONAL_NR_ADVANCED_BANDS = "additional_nr_advanced_bands_int_array"
    const val KEY_NR_ADVANCED_CAPABLE_PCO_ID = "nr_advanced_capable_pco_id_int"
    const val KEY_INCLUDE_LTE_FOR_NR_ADV_BW = "include_lte_for_nr_advanced_threshold_bandwidth_bool"
    const val KEY_RATCHET_NR_ADV_BW_IDLE = "ratchet_nr_advanced_bandwidth_if_rrc_idle_bool"
    const val KEY_ENABLE_NR_ADV_FOR_ROAMING = "enable_nr_advanced_for_roaming_bool"
    const val KEY_5G_ICON_DISPLAY_GRACE_PERIOD = "5g_icon_display_grace_period_string"
    const val KEY_5G_ICON_DISPLAY_SECONDARY_GRACE_PERIOD = "5g_icon_display_secondary_grace_period_string"
    const val KEY_NR_ADV_BANDS_SECONDARY_TIMER_SEC = "nr_advanced_bands_secondary_timer_seconds_int"
    const val KEY_NR_ADV_PCI_CHANGE_SECONDARY_TIMER_SEC = "nr_advanced_pci_change_secondary_timer_seconds_int"

    // Nothing OS 4.1 proprietary 5G+ / 5G++ rules (confirmed on Nothing A142P / B4.1-260813-0941):
    // Jio (SUB 1): nt_5g_plus_display_rules_string_array=[NR, UWB], nt_5g_plus_plus_display_rules_string_array=[NRCA]
    // Airtel (SUB 3): nt_5g_plus_display_rules_string_array=[NRCA, UWB]
    const val KEY_NT_5G_PLUS_DISPLAY_RULES = "nt_5g_plus_display_rules_string_array"
    const val KEY_NT_5G_PLUS_PLUS_DISPLAY_RULES = "nt_5g_plus_plus_display_rules_string_array"
    const val KEY_NT_CARRIER_ENHANCE_NR_ICON = "nt_carrier_enhance_nr_icon_bool"

    // MediaTek NR bandwidth ratchet
    const val KEY_MTK_RATCHET_NR_BANDWIDTH = "mtk_key_ratchet_nr_bandwidth_bool"

    const val KEY_HIDE_LTE_PLUS_DATA_ICON = "hide_lte_plus_data_icon_bool"
    const val KEY_LTE_PLUS_THRESHOLD_BW_KHZ = "lte_plus_threshold_bandwidth_khz_int"
    const val KEY_ALWAYS_SHOW_DATA_RAT_ICON = "always_show_data_rat_icon_bool"

    // Custom carrier vanity name (credited to nullbytepl/CarrierVanityName)
    const val KEY_CARRIER_NAME_OVERRIDE = "carrier_name_override_bool"
    const val KEY_CARRIER_NAME = "carrier_name_string"
    const val MAX_CARRIER_NAME_LENGTH = 48

    /**
     * Suppresses NR Advanced ("5G+" / "5G++") in every AOSP NetworkTypeController state while
     * keeping regular "5G" visible.
     */
    const val VALUE_5G_ICON_CONFIG_HIDE_PLUS =
        "connected_mmwave:5G,connected:5G,connected_rrc_idle:5G,not_restricted_rrc_idle:5G,not_restricted_rrc_con:5G,restricted:None,legacy:None"

    /**
     * Displays "5G" only when actually connected to an NR cell, hiding both "5G+" and passive
     * LTE-anchor "5G" icons.
     */
    const val VALUE_5G_ICON_CONFIG_STRICT_NR =
        "connected_mmwave:5G,connected:5G,connected_rrc_idle:5G,not_restricted_rrc_idle:None,not_restricted_rrc_con:None,restricted:None,legacy:None"

    /** 2 GHz in kHz — intentionally unreachable on commercial sub-6/mmWave deployments. */
    const val VALUE_UNREACHABLE_NR_ADV_BW_KHZ = 2_000_000_000

    /** Exhaustive list of keys inspected during before/after verification read-back. */
    val INSPECTED_KEYS: List<String> = listOf(
        KEY_5G_ICON_CONFIGURATION,
        KEY_NR_ADVANCED_THRESHOLD_BW_KHZ,
        KEY_ADDITIONAL_NR_ADVANCED_BANDS,
        KEY_NR_ADVANCED_CAPABLE_PCO_ID,
        KEY_INCLUDE_LTE_FOR_NR_ADV_BW,
        KEY_RATCHET_NR_ADV_BW_IDLE,
        KEY_ENABLE_NR_ADV_FOR_ROAMING,
        KEY_5G_ICON_DISPLAY_GRACE_PERIOD,
        KEY_5G_ICON_DISPLAY_SECONDARY_GRACE_PERIOD,
        KEY_NR_ADV_BANDS_SECONDARY_TIMER_SEC,
        KEY_NR_ADV_PCI_CHANGE_SECONDARY_TIMER_SEC,
        KEY_NT_5G_PLUS_DISPLAY_RULES,
        KEY_NT_5G_PLUS_PLUS_DISPLAY_RULES,
        KEY_NT_CARRIER_ENHANCE_NR_ICON,
        KEY_MTK_RATCHET_NR_BANDWIDTH,
        KEY_HIDE_LTE_PLUS_DATA_ICON,
        KEY_LTE_PLUS_THRESHOLD_BW_KHZ,
        KEY_ALWAYS_SHOW_DATA_RAT_ICON,
        KEY_CARRIER_NAME_OVERRIDE,
        KEY_CARRIER_NAME
    )

    private val NOISY_DIAGNOSTIC_PREFIXES: List<String> = listOf(
        "ims.",
        "imsemergency.",
        "imsserviceentitlement.",
        "imssms.",
        "imsss.",
        "imsvoice.",
        "iwlan.",
        "satellite.",
        "qns."
    )

    /** Matches AOSP and vendor (MediaTek / Nothing OS) display-indicator keys for diagnostics. */
    val DIAGNOSTIC_KEY_REGEX = Regex(
        "(5g|(^|_)nr(_|$)|plus|icon|nrca|advanced|mtk|nothing|(^|_)nt_|grace|pco|bandwidth|unmetered_nr|carrier_nr|lte_ca|5gpp|slice|override|rat_)",
        RegexOption.IGNORE_CASE
    )

    fun isSafeDiagnosticKey(key: String): Boolean {
        if (key in FORBIDDEN_SIGNAL_BAR_KEYS) return false
        val lower = key.lowercase()
        if (NOISY_DIAGNOSTIC_PREFIXES.any { lower.startsWith(it) }) return false
        if (lower.contains("threshold") &&
            lower != KEY_NR_ADVANCED_THRESHOLD_BW_KHZ &&
            lower != KEY_LTE_PLUS_THRESHOLD_BW_KHZ
        ) {
            return false
        }
        if (lower.contains("imsi") || lower.contains("imei") || lower.contains("iccid") ||
            lower.contains("msisdn") || lower.contains("number") || lower.contains("gid") ||
            lower.contains("spn") || lower.contains("operator_name") || lower.contains("pin")
        ) {
            return false
        }
        return DIAGNOSTIC_KEY_REGEX.containsMatchIn(key)
    }

    /** Signal-bar keys explicitly forbidden from ever being added to any Rapleify override. */
    val FORBIDDEN_SIGNAL_BAR_KEYS: Set<String> = setOf(
        "5g_nr_ssrsrp_thresholds_int_array",
        "5g_nr_ssrsrq_thresholds_int_array",
        "5g_nr_sssinr_thresholds_int_array",
        "lte_rsrp_thresholds_int_array",
        "lte_rssnr_thresholds_int_array",
        "wcdma_rscp_thresholds_int_array",
        "gsm_rssi_thresholds_int_array",
        "always_show_primary_signal_bar_in_opportunistic_network_boolean"
    )

    fun buildSpec(
        mode: NetworkMode,
        hideLtePlus: Boolean = false,
        hideDataRatWhenOff: Boolean = false,
        customCarrierName: String = ""
    ): CarrierConfigSpec {
        val cleanName = customCarrierName.trim().take(48)
        val hasCustomName = cleanName.isNotEmpty()
        val effectiveMode = if (mode.isSupportedViaShizuku) mode else NetworkMode.ORIGINAL
        if (effectiveMode == NetworkMode.ORIGINAL && !hideLtePlus && !hideDataRatWhenOff && !hasCustomName) {
            return CarrierConfigSpec(isRestore = true)
        }

        val strings = mutableMapOf<String, String>()
        val stringArrays = mutableMapOf<String, Array<String>>()
        val ints = mutableMapOf<String, Int>()
        val intArrays = mutableMapOf<String, IntArray>()
        val booleans = mutableMapOf<String, Boolean>()

        when (effectiveMode) {
            NetworkMode.HIDE_PLUS -> {
                strings[KEY_5G_ICON_CONFIGURATION] = VALUE_5G_ICON_CONFIG_HIDE_PLUS
                applyNrAdvancedSuppression(strings, stringArrays, ints, intArrays, booleans)
            }

            NetworkMode.STRICT_NR -> {
                strings[KEY_5G_ICON_CONFIGURATION] = VALUE_5G_ICON_CONFIG_STRICT_NR
                applyNrAdvancedSuppression(strings, stringArrays, ints, intArrays, booleans)
            }

            NetworkMode.ORIGINAL, NetworkMode.HIDE_ALL_TEXT -> Unit
        }

        if (hideLtePlus) {
            booleans[KEY_HIDE_LTE_PLUS_DATA_ICON] = true
            ints[KEY_LTE_PLUS_THRESHOLD_BW_KHZ] = VALUE_UNREACHABLE_NR_ADV_BW_KHZ
        }
        if (hideDataRatWhenOff) {
            booleans[KEY_ALWAYS_SHOW_DATA_RAT_ICON] = false
        }
        if (hasCustomName) {
            booleans[KEY_CARRIER_NAME_OVERRIDE] = true
            strings[KEY_CARRIER_NAME] = cleanName
        }

        val spec = CarrierConfigSpec(
            isRestore = false,
            strings = strings,
            stringArrays = stringArrays,
            ints = ints,
            intArrays = intArrays,
            booleans = booleans
        )

        require(spec.allKeys().none { it in FORBIDDEN_SIGNAL_BAR_KEYS }) {
            "Safety violation: attempted to override a signal-bar threshold key."
        }
        return spec
    }

    private fun applyNrAdvancedSuppression(
        strings: MutableMap<String, String>,
        stringArrays: MutableMap<String, Array<String>>,
        ints: MutableMap<String, Int>,
        intArrays: MutableMap<String, IntArray>,
        booleans: MutableMap<String, Boolean>
    ) {
        // AOSP NR Advanced suppression
        strings[KEY_5G_ICON_DISPLAY_GRACE_PERIOD] = ""
        strings[KEY_5G_ICON_DISPLAY_SECONDARY_GRACE_PERIOD] = ""
        ints[KEY_NR_ADVANCED_THRESHOLD_BW_KHZ] = VALUE_UNREACHABLE_NR_ADV_BW_KHZ
        intArrays[KEY_ADDITIONAL_NR_ADVANCED_BANDS] = intArrayOf()
        ints[KEY_NR_ADVANCED_CAPABLE_PCO_ID] = 0
        ints[KEY_NR_ADV_BANDS_SECONDARY_TIMER_SEC] = 0
        ints[KEY_NR_ADV_PCI_CHANGE_SECONDARY_TIMER_SEC] = 0
        booleans[KEY_INCLUDE_LTE_FOR_NR_ADV_BW] = false
        booleans[KEY_RATCHET_NR_ADV_BW_IDLE] = false
        booleans[KEY_ENABLE_NR_ADV_FOR_ROAMING] = false

        // Nothing OS 4.1 proprietary 5G+ / 5G++ rules (prevents [NR, UWB] / [NRCA] badges)
        stringArrays[KEY_NT_5G_PLUS_DISPLAY_RULES] = emptyArray()
        stringArrays[KEY_NT_5G_PLUS_PLUS_DISPLAY_RULES] = emptyArray()
        booleans[KEY_NT_CARRIER_ENHANCE_NR_ICON] = false

        // MediaTek NR bandwidth ratchet
        booleans[KEY_MTK_RATCHET_NR_BANDWIDTH] = false
    }

    /** Formats PersistableBundle values (including String[] and IntArray) cleanly for read-back. */
    fun formatConfigValue(value: Any?): String = when (value) {
        null -> "<default/unset>"
        is IntArray -> value.joinToString(prefix = "[", postfix = "]")
        is Array<*> -> value.joinToString(prefix = "[", postfix = "]")
        else -> value.toString()
    }

    /**
     * Checks whether a read-back CarrierConfig snapshot confirms that NR Advanced ("5G+")
     * suppression keys actually took effect in Telephony — including Nothing OS 4.1 `nt_*`
     * display rules when present on the device.
     */
    fun verifySuppressionReadBack(readBack: Map<String, String>): Boolean {
        val iconCfg = readBack[KEY_5G_ICON_CONFIGURATION] ?: return false
        val thresholdStr = readBack[KEY_NR_ADVANCED_THRESHOLD_BW_KHZ]
        val threshold = thresholdStr?.toIntOrNull() ?: 0
        val noPlusInIconConfig = !iconCfg.contains("5G_Plus", ignoreCase = true)
        if (!noPlusInIconConfig || threshold < VALUE_UNREACHABLE_NR_ADV_BW_KHZ) return false

        val ntPlus = readBack[KEY_NT_5G_PLUS_DISPLAY_RULES]
        if (ntPlus != null && ntPlus != "<default/unset>" && ntPlus != "[]") return false

        val ntPlusPlus = readBack[KEY_NT_5G_PLUS_PLUS_DISPLAY_RULES]
        if (ntPlusPlus != null && ntPlusPlus != "<default/unset>" && ntPlusPlus != "[]") return false

        val ntEnhance = readBack[KEY_NT_CARRIER_ENHANCE_NR_ICON]
        if (ntEnhance != null && ntEnhance != "<default/unset>" && ntEnhance != "false") return false

        return true
    }
}
