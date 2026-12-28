package com.duxtami.rapleify.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.duxtami.rapleify.data.model.AppFont
import com.duxtami.rapleify.data.model.AppTheme
import com.duxtami.rapleify.data.model.NavBarStyle
import com.duxtami.rapleify.data.model.NetworkMode
import com.duxtami.rapleify.data.model.RapleifyPreferences
import com.duxtami.rapleify.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.rapleifyDataStore: DataStore<Preferences> by preferencesDataStore(name = "rapleify_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val DESIRED_MODE = stringPreferencesKey("desired_mode")
        val HIDE_LTE_PLUS = booleanPreferencesKey("hide_lte_plus")
        val HIDE_DATA_RAT_WHEN_OFF = booleanPreferencesKey("hide_data_rat_when_off")
        val CUSTOM_CARRIER_NAME = stringPreferencesKey("custom_carrier_name")
        val SELECTED_SUB_ID = intPreferencesKey("selected_sub_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NAV_BAR_STYLE = stringPreferencesKey("nav_bar_style")
        val APP_THEME = stringPreferencesKey("app_theme")
        val LEGACY_ICON_STYLE = stringPreferencesKey("icon_style")
        val APP_FONT = stringPreferencesKey("app_font")
        val LAST_APPLIED_BOOT_ID = stringPreferencesKey("last_applied_boot_id")
        val LAST_APPLIED_MODE = stringPreferencesKey("last_applied_mode")
        val LAST_APPLIED_SUB_ID = intPreferencesKey("last_applied_sub_id")
        val LAST_APPLIED_METHOD = stringPreferencesKey("last_applied_method")
        val LAST_APPLIED_TS = longPreferencesKey("last_applied_ts")
        val ACK_LIMIT = booleanPreferencesKey("ack_shizuku_limit")
    }

    val preferencesFlow: Flow<RapleifyPreferences> = context.rapleifyDataStore.data.map { prefs ->
        val appTheme = AppTheme.fromKey(prefs[Keys.APP_THEME], prefs[Keys.LEGACY_ICON_STYLE])
        RapleifyPreferences(
            desiredMode = NetworkMode.fromKey(prefs[Keys.DESIRED_MODE]),
            hideLtePlus = prefs[Keys.HIDE_LTE_PLUS] ?: false,
            hideDataRatWhenOff = prefs[Keys.HIDE_DATA_RAT_WHEN_OFF] ?: false,
            customCarrierName = prefs[Keys.CUSTOM_CARRIER_NAME] ?: "",
            selectedSubId = prefs[Keys.SELECTED_SUB_ID] ?: -1,
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            appTheme = appTheme,
            navBarStyle = NavBarStyle.fromKey(prefs[Keys.NAV_BAR_STYLE], appTheme.defaultNavBar),
            appFont = AppFont.fromKey(prefs[Keys.APP_FONT], appTheme.defaultFont),
            lastAppliedBootId = prefs[Keys.LAST_APPLIED_BOOT_ID] ?: "",
            lastAppliedModeKey = prefs[Keys.LAST_APPLIED_MODE] ?: NetworkMode.ORIGINAL.key,
            lastAppliedSubId = prefs[Keys.LAST_APPLIED_SUB_ID] ?: -1,
            lastAppliedMethod = prefs[Keys.LAST_APPLIED_METHOD] ?: "",
            lastAppliedTimestamp = prefs[Keys.LAST_APPLIED_TS] ?: 0L,
            hasAcknowledgedShizukuLimit = prefs[Keys.ACK_LIMIT] ?: false
        )
    }

    suspend fun saveSelectedSubId(subId: Int) {
        context.rapleifyDataStore.edit { it[Keys.SELECTED_SUB_ID] = subId }
    }

    suspend fun saveThemeMode(mode: ThemeMode) {
        context.rapleifyDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun saveNavBarStyle(style: NavBarStyle) {
        context.rapleifyDataStore.edit { it[Keys.NAV_BAR_STYLE] = style.key }
    }

    suspend fun saveAppTheme(theme: AppTheme) {
        context.rapleifyDataStore.edit { prefs ->
            prefs[Keys.APP_THEME] = theme.key
            prefs.remove(Keys.LEGACY_ICON_STYLE)
        }
    }

    suspend fun saveAppFont(font: AppFont) {
        context.rapleifyDataStore.edit { it[Keys.APP_FONT] = font.key }
    }

    suspend fun clearCustomFontSelection() {
        context.rapleifyDataStore.edit { prefs ->
            if (prefs[Keys.APP_FONT] == AppFont.CUSTOM.key) prefs.remove(Keys.APP_FONT)
        }
    }

    suspend fun saveAppliedState(
        mode: NetworkMode,
        hideLtePlus: Boolean,
        hideDataRatWhenOff: Boolean,
        customCarrierName: String,
        subId: Int,
        bootId: String,
        method: String,
        timestampMillis: Long
    ) {
        context.rapleifyDataStore.edit {
            it[Keys.DESIRED_MODE] = mode.key
            it[Keys.HIDE_LTE_PLUS] = hideLtePlus
            it[Keys.HIDE_DATA_RAT_WHEN_OFF] = hideDataRatWhenOff
            it[Keys.CUSTOM_CARRIER_NAME] = customCarrierName.trim().take(48)
            it[Keys.LAST_APPLIED_MODE] = mode.key
            it[Keys.LAST_APPLIED_SUB_ID] = subId
            it[Keys.LAST_APPLIED_BOOT_ID] = bootId
            it[Keys.LAST_APPLIED_METHOD] = method
            it[Keys.LAST_APPLIED_TS] = timestampMillis
        }
    }

    suspend fun clearAppliedState(bootId: String, timestampMillis: Long) {
        context.rapleifyDataStore.edit {
            it[Keys.DESIRED_MODE] = NetworkMode.ORIGINAL.key
            it[Keys.HIDE_LTE_PLUS] = false
            it[Keys.HIDE_DATA_RAT_WHEN_OFF] = false
            it[Keys.CUSTOM_CARRIER_NAME] = ""
            it[Keys.LAST_APPLIED_MODE] = NetworkMode.ORIGINAL.key
            it[Keys.LAST_APPLIED_BOOT_ID] = bootId
            it[Keys.LAST_APPLIED_METHOD] = "restored"
            it[Keys.LAST_APPLIED_TS] = timestampMillis
        }
    }
}
