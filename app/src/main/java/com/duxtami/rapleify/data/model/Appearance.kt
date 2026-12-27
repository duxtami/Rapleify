package com.duxtami.rapleify.data.model

enum class IconStyle(val key: String, val label: String) {
    MATERIAL("material", "Material"),
    CUPERTINO("cupertino", "Cupertino");

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: MATERIAL
    }
}

enum class AppFont(val key: String, val label: String) {
    GOOGLE_SANS("google_sans", "Google Sans Flex"),
    INTER("inter", "Inter"),
    CUSTOM("custom", "Custom");

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: GOOGLE_SANS
    }

    fun availableOrDefault(hasCustomFont: Boolean) =
        if (this == CUSTOM && !hasCustomFont) GOOGLE_SANS else this
}
