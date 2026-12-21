package com.duxtami.rapleify.carrier

import android.annotation.SuppressLint
import android.os.Build
import com.duxtami.rapleify.data.model.DeviceCompatibility
import java.io.File

/**
 * Inspects device metadata, Nothing OS / Phone (2a) Plus specifics, and Android security patch
 * level to select the right CarrierConfig override strategy.
 */
object DeviceInspector {

    const val OCT_2025_RESTRICTION_PATCH = "2025-10-01"

    fun inspect(
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        model: String = Build.MODEL.orEmpty(),
        device: String = Build.DEVICE.orEmpty(),
        androidVersion: String = Build.VERSION.RELEASE.orEmpty(),
        apiLevel: Int = Build.VERSION.SDK_INT,
        securityPatch: String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH.orEmpty()
        } else {
            ""
        },
        nothingOsVersion: String? = readSystemPropertyFallback("ro.build.nothing.version")
            .ifBlank { readSystemPropertyFallback("ro.nothing.version.id") }
            .ifBlank { null }
    ): DeviceCompatibility {
        val mfrLower = manufacturer.lowercase()
        val modelLower = model.lowercase()
        val deviceLower = device.lowercase()
        val displayLower = Build.DISPLAY.orEmpty().lowercase()

        val isNothingDevice = mfrLower.contains("nothing") ||
            modelLower.contains("a142") ||
            modelLower.contains("a063") ||
            modelLower.contains("a065") ||
            modelLower.contains("a140") ||
            deviceLower.contains("pacman") ||
            deviceLower.contains("spacewar") ||
            deviceLower.contains("pong") ||
            deviceLower.contains("asteroids") ||
            displayLower.contains("pacman") ||
            !nothingOsVersion.isNullOrBlank()

        val isPhone2aPlus = deviceLower == "pacmanpro" ||
            modelLower.contains("a142p") ||
            modelLower.contains("phone (2a) plus") ||
            displayLower.contains("pacmanpro")

        val prefersBroker = shouldPreferBrokerPath(apiLevel, securityPatch)

        val recommendedNote = if (prefersBroker) {
            "Uses UiAutomation BrokerInstrumentation path first (compatible with Oct 2025+ / Android 16 QPR2 / 17 security restrictions) with direct-shell fallback."
        } else {
            "Uses direct Shizuku ICarrierConfigLoader path first (zero app restart) with UiAutomation BrokerInstrumentation fallback."
        }

        val caveat = when {
            isPhone2aPlus -> "Nothing Phone (2a) Plus (MediaTek Dimensity 7350 Pro): standard AOSP NR Advanced keys are applied via CarrierConfig. Some Nothing OS 5G++ vendor icons (e.g., Jio SA CA) may still depend on MediaTek RIL behavior — check Read-Back Verification after applying."
            isNothingDevice -> "Nothing OS detected: CarrierConfig overrides work for AOSP 5G+ rules. Check Read-Back Verification to confirm whether your firmware honors all NR Advanced keys."
            else -> "Non-persistent CarrierConfig overrides reset automatically on reboot and depend on OEM Telephony honoring AOSP NR Advanced keys."
        }

        return DeviceCompatibility(
            manufacturer = manufacturer.ifBlank { "Unknown" },
            model = model.ifBlank { "Android Device" },
            device = device.ifBlank { "unknown" },
            androidVersion = androidVersion.ifBlank { "API $apiLevel" },
            apiLevel = apiLevel,
            securityPatch = securityPatch.ifBlank { "Unknown" },
            nothingOsVersion = nothingOsVersion,
            isNothingDevice = isNothingDevice,
            isNothingPhone2aPlus = isPhone2aPlus,
            prefersBrokerPath = prefersBroker,
            recommendedPathNote = recommendedNote,
            romCaveat = caveat
        )
    }

    /**
     * Returns true on Android 16+ (API 36+) or builds whose security patch is >= 2025-10-01,
     * where direct `ICarrierConfigLoader.overrideConfig()` from shell UID 2000 throws
     * `SecurityException: overrideConfig cannot be invoked by shell`.
     */
    fun shouldPreferBrokerPath(apiLevel: Int, securityPatch: String): Boolean {
        if (apiLevel >= 36) return true
        val normalized = securityPatch.trim()
        if (normalized.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
            return normalized >= OCT_2025_RESTRICTION_PATCH
        }
        return false
    }

    /** Reads the kernel boot ID so Rapleify can detect reboots that clear in-memory overrides. */
    fun readBootId(): String {
        return runCatching {
            File("/proc/sys/kernel/random/boot_id").readText().trim()
        }.getOrElse {
            Build.ID.orEmpty()
        }
    }

    @SuppressLint("PrivateApi")
    private fun readSystemPropertyFallback(key: String): String {
        return runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val get = clazz.getMethod("get", String::class.java, String::class.java)
            (get.invoke(null, key, "") as? String).orEmpty()
        }.getOrDefault("")
    }
}
