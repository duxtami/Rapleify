package com.duxtami.rapleify.data.model

enum class AppTheme(
    val key: String,
    val label: String,
    val defaultFont: AppFont,
    val defaultNavBar: NavBarStyle
) {
    IOS("ios", "iOS", AppFont.IOS, NavBarStyle.LIQUID_GLASS),
    MATERIAL_YOU("material_you", "Material You", AppFont.GOOGLE_SANS, NavBarStyle.NORMAL);

    companion object {
        fun fromKey(key: String?, legacyIconStyle: String? = null): AppTheme {
            if (key == null && legacyIconStyle == "material") return MATERIAL_YOU
            return entries.firstOrNull { it.key == key } ?: IOS
        }
    }
}

enum class AppFont(val key: String, val label: String) {
    IOS("ios", "iOS"),
    GOOGLE_SANS("google_sans", "Google Sans Flex"),
    INTER("inter", "Inter"),
    CUSTOM("custom", "Custom");

    companion object {
        val Default = IOS
        fun fromKey(key: String?, fallback: AppFont = Default) =
            entries.firstOrNull { it.key == key } ?: fallback
    }

    fun availableOrDefault(hasCustomFont: Boolean, fallback: AppFont = Default) =
        if (this == CUSTOM && !hasCustomFont) fallback else this
}
