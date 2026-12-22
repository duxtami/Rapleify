package com.duxtami.rapleify.status

import com.duxtami.rapleify.shizuku.ShizukuManager
import com.duxtami.rapleify.shizuku.ShizukuShellBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Status bar icon slots controlled via Android's real `Settings.Secure.icon_blacklist` API.
 * All writes strictly preserve unknown OEM tokens already present in the user's blacklist.
 */
enum class StatusBarIconSlot(
    val slotKey: String,
    val aliases: List<String>,
    val title: String,
    val subtitle: String,
    val isNetworkGroup: Boolean
) {
    VOLTE("volte", listOf("volte"), "Hide VoLTE", "Icon blacklist slot", true),
    VOWIFI("vowifi", listOf("vowifi"), "Hide VoWiFi", "Icon blacklist slot", true),
    VONR("vonr", listOf("vonr"), "Hide VoNR", "Icon blacklist slot", true),
    WIFI("wifi", listOf("wifi"), "Hide Wi-Fi", "Icon blacklist slot", true),
    MOBILE(
        "mobile",
        listOf("mobile"),
        "Hide mobile icon",
        "Hides bars & text together",
        true
    ),
    CLOCK("clock", listOf("clock"), "Hide clock", "Status bar clock", false),
    BATTERY("battery", listOf("battery"), "Hide battery", "Battery icon & level", false),
    BLUETOOTH("bluetooth", listOf("bluetooth"), "Hide Bluetooth", "Icon blacklist slot", false),
    ALARM("alarm_clock", listOf("alarm_clock", "alarm"), "Hide alarm", "Icon blacklist slot", false),
    NFC("nfc", listOf("nfc"), "Hide NFC", "Icon blacklist slot", false),
    VPN("vpn", listOf("vpn"), "Hide VPN", "Icon blacklist slot", false),
    ROTATE("rotate", listOf("rotate"), "Hide auto-rotate", "Icon blacklist slot", false),
    HOTSPOT("hotspot", listOf("hotspot"), "Hide hotspot", "Icon blacklist slot", false),
    DATA_SAVER("data_saver", listOf("data_saver"), "Hide Data Saver", "Icon blacklist slot", false),
    HEADSET("headset", listOf("headset"), "Hide headset", "Icon blacklist slot", false),
    CAST("cast", listOf("cast"), "Hide cast", "Icon blacklist slot", false),
    ZEN("zen", listOf("zen"), "Hide DND / Zen", "Icon blacklist slot", false);

    companion object {
        val networkSlots: List<StatusBarIconSlot> = entries.filter { it.isNetworkGroup }
        val systemSlots: List<StatusBarIconSlot> = entries.filterNot { it.isNetworkGroup }
    }
}

enum class FontWeightPreset(val adjustment: Int, val label: String) {
    NORMAL(0, "Normal"),
    MEDIUM(150, "Medium"),
    BOLD(300, "Bold");

    companion object {
        fun fromAdjustment(value: Int): FontWeightPreset = when {
            value >= 250 -> BOLD
            value >= 100 -> MEDIUM
            else -> NORMAL
        }
    }
}

enum class FontScalePreset(val scale: Float, val valueString: String, val label: String) {
    SMALL(0.85f, "0.85", "0.85×"),
    DEFAULT(1.0f, "1.0", "1.0×"),
    LARGE(1.15f, "1.15", "1.15×"),
    XLARGE(1.3f, "1.30", "1.3×");

    companion object {
        fun fromScale(value: Float): FontScalePreset =
            entries.minByOrNull { kotlin.math.abs(it.scale - value) } ?: DEFAULT
    }
}

data class SystemStatusBarState(
    val loaded: Boolean = false,
    val hiddenSlots: Set<String> = emptySet(),
    val showBatteryPercent: Boolean = false,
    val showClockSeconds: Boolean = false,
    val fontWeightAdjustment: Int = 0,
    val fontScale: Float = 1.0f
) {
    fun isHidden(slot: StatusBarIconSlot): Boolean =
        slot.aliases.any { it in hiddenSlots }
}

/**
 * Pure shell-backed controller for real Android status bar settings (`Settings.Secure` /
 * `Settings.System`). Executes instantly through `ShizukuShellBridge` with zero app restart.
 */
class SystemStatusBarController(private val shizukuManager: ShizukuManager) {

    suspend fun readState(): SystemStatusBarState? = withContext(Dispatchers.IO) {
        if (!shizukuManager.isBinderAuthorized()) return@withContext null
        if (!shizukuManager.ensureShellBridgeReady()) return@withContext null

        val cmd = buildString {
            append("echo \"BL=\$(settings get secure icon_blacklist)\"; ")
            append("echo \"BP=\$(settings get system status_bar_show_battery_percent)\"; ")
            append("echo \"CS=\$(settings get secure clock_seconds)\"; ")
            append("echo \"FW=\$(settings get secure font_weight_adjustment)\"; ")
            append("echo \"FS=\$(settings get system font_scale)\"")
        }
        val res = ShizukuShellBridge.exec(arrayOf("sh", "-c", cmd), timeoutSeconds = 6L)
        if (res.exitCode != 0) return@withContext null

        var blRaw = ""
        var bp = false
        var cs = false
        var fw = 0
        var fs = 1.0f

        res.stdout.lineSequence().forEach { line ->
            when {
                line.startsWith("BL=") -> blRaw = line.removePrefix("BL=").trim()
                line.startsWith("BP=") -> bp = line.removePrefix("BP=").trim() == "1"
                line.startsWith("CS=") -> cs = line.removePrefix("CS=").trim() == "1"
                line.startsWith("FW=") -> fw = line.removePrefix("FW=").trim().toIntOrNull() ?: 0
                line.startsWith("FS=") -> fs = line.removePrefix("FS=").trim().toFloatOrNull() ?: 1.0f
            }
        }

        SystemStatusBarState(
            loaded = true,
            hiddenSlots = parseIconBlacklist(blRaw),
            showBatteryPercent = bp,
            showClockSeconds = cs,
            fontWeightAdjustment = fw,
            fontScale = fs
        )
    }

    suspend fun setIconHidden(
        slot: StatusBarIconSlot,
        hidden: Boolean
    ): Pair<Boolean, SystemStatusBarState?> = withContext(Dispatchers.IO) {
        if (!shizukuManager.ensureShellBridgeReady()) return@withContext false to null

        val currentRes = ShizukuShellBridge.exec(
            arrayOf("settings", "get", "secure", "icon_blacklist"),
            timeoutSeconds = 5L
        )
        if (currentRes.exitCode != 0) return@withContext false to null

        val current = parseIconBlacklist(currentRes.stdout.trim())
        val updated = toggleIconBlacklist(current, slot, hidden)
        val formatted = formatIconBlacklist(updated)

        val writeRes = if (formatted.isEmpty()) {
            ShizukuShellBridge.exec(
                arrayOf("settings", "delete", "secure", "icon_blacklist"),
                timeoutSeconds = 5L
            )
        } else {
            ShizukuShellBridge.exec(
                arrayOf("settings", "put", "secure", "icon_blacklist", formatted),
                timeoutSeconds = 5L
            )
        }
        (writeRes.exitCode == 0) to readState()
    }

    suspend fun showAllIcons(): Pair<Boolean, SystemStatusBarState?> = withContext(Dispatchers.IO) {
        if (!shizukuManager.ensureShellBridgeReady()) return@withContext false to null
        val res = ShizukuShellBridge.exec(
            arrayOf("settings", "delete", "secure", "icon_blacklist"),
            timeoutSeconds = 5L
        )
        (res.exitCode == 0) to readState()
    }

    suspend fun setBatteryPercent(enabled: Boolean): Pair<Boolean, SystemStatusBarState?> =
        putSetting("system", "status_bar_show_battery_percent", if (enabled) "1" else "0")

    suspend fun setClockSeconds(enabled: Boolean): Pair<Boolean, SystemStatusBarState?> =
        putSetting("secure", "clock_seconds", if (enabled) "1" else "0")

    suspend fun setFontWeight(preset: FontWeightPreset): Pair<Boolean, SystemStatusBarState?> =
        putSetting("secure", "font_weight_adjustment", preset.adjustment.toString())

    suspend fun setFontScale(preset: FontScalePreset): Pair<Boolean, SystemStatusBarState?> =
        putSetting("system", "font_scale", preset.valueString)

    suspend fun resetTextStyle(): Pair<Boolean, SystemStatusBarState?> = withContext(Dispatchers.IO) {
        if (!shizukuManager.ensureShellBridgeReady()) return@withContext false to null
        val ok1 = ShizukuShellBridge.exec(
            arrayOf("settings", "put", "secure", "font_weight_adjustment", "0"),
            timeoutSeconds = 5L
        ).exitCode == 0
        val ok2 = ShizukuShellBridge.exec(
            arrayOf("settings", "put", "system", "font_scale", "1.0"),
            timeoutSeconds = 5L
        ).exitCode == 0
        (ok1 && ok2) to readState()
    }

    private suspend fun putSetting(
        namespace: String,
        key: String,
        value: String
    ): Pair<Boolean, SystemStatusBarState?> = withContext(Dispatchers.IO) {
        if (!shizukuManager.ensureShellBridgeReady()) return@withContext false to null
        val res = ShizukuShellBridge.exec(
            arrayOf("settings", "put", namespace, key, value),
            timeoutSeconds = 5L
        )
        (res.exitCode == 0) to readState()
    }

    companion object {
        fun parseIconBlacklist(raw: String): Set<String> {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.equals("null", ignoreCase = true)) return emptySet()
            return trimmed.split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() && it.matches(Regex("[a-zA-Z0-9_]+")) }
                .toCollection(linkedSetOf())
        }

        fun toggleIconBlacklist(
            current: Set<String>,
            slot: StatusBarIconSlot,
            hidden: Boolean
        ): Set<String> {
            val next = linkedSetOf<String>()
            next.addAll(current)
            if (hidden) {
                next.add(slot.slotKey)
            } else {
                next.removeAll(slot.aliases.toSet())
            }
            return next
        }

        fun formatIconBlacklist(slots: Set<String>): String =
            slots.filter { it.matches(Regex("[a-zA-Z0-9_]+")) }.joinToString(",")
    }
}
