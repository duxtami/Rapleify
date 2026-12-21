package com.duxtami.rapleify.data.model

/**
 * Available network indicator modes in Rapleify.
 *
 * Notice: [HIDE_ALL_TEXT] is intentionally represented as unsupported in Shizuku-only mode so the
 * UI can explain the exact SystemUI boundary transparently instead of shipping a fake toggle.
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
        title = "Original indicator",
        shortLabel = "5G+",
        previewBadge = "5G+",
        description = "Restore the carrier's default network technology badge (5G+ / 5G++ / 5G).",
        isSupportedViaShizuku = true
    ),
    HIDE_PLUS(
        key = "hide_plus",
        title = "Hide \"+\" symbol",
        shortLabel = "5G",
        previewBadge = "5G",
        description = "Suppresses NR Advanced (5G+/5G++) promotion via CarrierConfig while keeping 5G speeds and signal bars untouched.",
        isSupportedViaShizuku = true
    ),
    STRICT_NR(
        key = "strict_nr",
        title = "Strict 5G only",
        shortLabel = "5G*",
        previewBadge = "5G",
        description = "Hides \"+\" and only displays 5G when actively connected to an NR cell, not merely camping on an LTE anchor.",
        isSupportedViaShizuku = true
    ),
    HIDE_ALL_TEXT(
        key = "hide_all_text",
        title = "Hide complete text",
        shortLabel = "Hidden",
        previewBadge = "",
        description = "Requires hiding SystemUI's mobile_type view independently of signal bars. Blocked under Shizuku shell privileges.",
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
