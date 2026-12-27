package com.duxtami.rapleify.data.model

enum class IconStyle(val key: String, val label: String) {
    MATERIAL("material", "Material"),
    CUPERTINO("cupertino", "Cupertino");

    companion object {
        val Default = CUPERTINO
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: Default
    }
}

enum class AppFont(val key: String, val label: String) {
    IOS("ios", "iOS"),
    GOOGLE_SANS("google_sans", "Google Sans Flex"),
    INTER("inter", "Inter"),
    CUSTOM("custom", "Custom");

    companion object {
        val Default = IOS
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: Default
    }

    fun availableOrDefault(hasCustomFont: Boolean) =
        if (this == CUSTOM && !hasCustomFont) Default else this
}
