package com.duxtami.rapleify.data.model

data class SimSlotInfo(
    val subscriptionId: Int,
    val slotIndex: Int,
    val displayName: String,
    val carrierName: String,
    val isDefaultData: Boolean,
    val mccMnc: String? = null
)

data class LiveNetworkStatus(
    val dataNetworkTypeLabel: String = "Unknown",
    val overrideNetworkTypeLabel: String = "None",
    val effectiveBadge: String = "—",
    val signalLevel: Int = 0,
    val maxSignalLevel: Int = 4,
    val isConnectedCellular: Boolean = false,
    val isNrAdvancedActive: Boolean = false,
    val isOnWifi: Boolean = false,
    val isMobileDataEnabled: Boolean? = null,
    val hasPhoneStatePermission: Boolean = false
)

enum class OverridePath {
    BROKER_UIAUTOMATION,
    DIRECT_SHELL_BINDER,
    NONE
}

data class DeviceCompatibility(
    val manufacturer: String,
    val model: String,
    val device: String,
    val androidVersion: String,
    val apiLevel: Int,
    val securityPatch: String,
    val nothingOsVersion: String?,
    val isNothingDevice: Boolean,
    val isNothingPhone2aPlus: Boolean,
    val prefersBrokerPath: Boolean,
    val recommendedPathNote: String,
    val romCaveat: String?
)

data class ApplyResult(
    val success: Boolean,
    val subscriptionId: Int,
    val appliedMode: NetworkMode,
    val methodUsed: OverridePath,
    val message: String,
    val readBackSummary: String? = null,
    val verifiedSuppression: Boolean? = null,
    val isPending: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class DiagnosticReport(
    val collectedAtMillis: Long,
    val serviceUid: Int?,
    val deviceSummary: String,
    val nothingOsInfo: String,
    val securityPatch: String,
    val carrierConfigServicePresent: Boolean,
    val currentConfigReadback: Map<String, String>,
    val systemUiOverlays: List<String>,
    val rawDetails: String
)

data class RapleifyPreferences(
    val desiredMode: NetworkMode = NetworkMode.ORIGINAL,
    val hideLtePlus: Boolean = false,
    val hideDataRatWhenOff: Boolean = false,
    val customCarrierName: String = "",
    val selectedSubId: Int = -1,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val navBarStyle: NavBarStyle = NavBarStyle.LIQUID_GLASS,
    val iconStyle: IconStyle = IconStyle.MATERIAL,
    val appFont: AppFont = AppFont.GOOGLE_SANS,
    val lastAppliedBootId: String = "",
    val lastAppliedModeKey: String = NetworkMode.ORIGINAL.key,
    val lastAppliedSubId: Int = -1,
    val lastAppliedMethod: String = "",
    val lastAppliedTimestamp: Long = 0L,
    val hasAcknowledgedShizukuLimit: Boolean = false
)
