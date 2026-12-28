package com.duxtami.rapleify.data.model

/**
 * Available network indicator modes in Rapleify.
 *
 * Notice: [HIDE_ALL_TEXT] is intentionally locked in Shizuku-only mode so the UI explains the
 * real SystemUI boundary instead of shipping a fake toggle.
 */
enum class NetworkMode(
    val key: String,
    val title: String,
    val shortLabel: String,
    val previewBadge: String,
    val description: String,
    val isSupportedViaShizuku: Boolean
) {
    ORIGINAL(
        key = "original",
        title = "Original",
        shortLabel = "5G+",
        previewBadge = "5G+",
        description = "Carrier default badge.",
        isSupportedViaShizuku = true
    ),
    HIDE_PLUS(
        key = "hide_plus",
        title = "Hide \"+\" symbol",
        shortLabel = "5G",
        previewBadge = "5G",
        description = "5G+/5G++ → 5G. Bars & speed untouched.",
        isSupportedViaShizuku = true
    ),
    STRICT_NR(
        key = "strict_nr",
        title = "Strict 5G",
        shortLabel = "5G*",
        previewBadge = "5G",
        description = "Show 5G only on active NR cell.",
        isSupportedViaShizuku = true
    ),
    HIDE_ALL_TEXT(
        key = "hide_all_text",
        title = "Hide all text",
        shortLabel = "Off",
        previewBadge = "",
        description = "Requires root / SystemUI hook.",
        isSupportedViaShizuku = false
    );

    companion object {
        fun fromKey(key: String?): NetworkMode =
            entries.firstOrNull { it.key == key && it.isSupportedViaShizuku } ?: ORIGINAL
    }
}

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    AMOLED("amoled", "AMOLED");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class NavBarStyle(val key: String, val label: String) {
    LIQUID_GLASS("liquid_glass", "Liquid glass"),
    NORMAL("normal", "Normal");

    companion object {
        fun fromKey(key: String?, fallback: NavBarStyle = LIQUID_GLASS): NavBarStyle =
            entries.firstOrNull { it.key == key } ?: fallback
    }
}
