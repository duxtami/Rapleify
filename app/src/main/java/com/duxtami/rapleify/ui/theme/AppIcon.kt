package com.duxtami.rapleify.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCell
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiCalling3
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import com.duxtami.rapleify.R
import com.duxtami.rapleify.data.model.IconStyle

internal val LocalIconStyle = staticCompositionLocalOf { IconStyle.MATERIAL }

// Resolve the style when composing each icon so remembered tabs and status rows always agree.
enum class AppSymbol(
    val material: ImageVector,
    @DrawableRes val cupertino: Int
) {
    Alarm(Icons.Rounded.Alarm, R.drawable.ion_alarm_outline),
    ArrowBack(Icons.AutoMirrored.Rounded.ArrowBack, R.drawable.ion_chevron_back),
    BatteryChargingFull(Icons.Rounded.BatteryChargingFull, R.drawable.ion_battery_charging_outline),
    BatteryFull(Icons.Rounded.BatteryFull, R.drawable.ion_battery_full),
    Bluetooth(Icons.Rounded.Bluetooth, R.drawable.ion_bluetooth),
    BugReport(Icons.Rounded.BugReport, R.drawable.ion_bug_outline),
    Cast(Icons.Rounded.Cast, R.drawable.ic_cupertino_cast),
    CellTower(Icons.Rounded.CellTower, R.drawable.ion_radio_outline),
    Check(Icons.Rounded.Check, R.drawable.ion_checkmark),
    CheckCircle(Icons.Rounded.CheckCircle, R.drawable.ion_checkmark_circle),
    ChevronRight(Icons.Rounded.ChevronRight, R.drawable.ion_chevron_forward),
    Code(Icons.Rounded.Code, R.drawable.ion_code_slash_outline),
    ContentCopy(Icons.Rounded.ContentCopy, R.drawable.ion_copy_outline),
    DataSaverOn(Icons.Rounded.DataSaverOn, R.drawable.ion_leaf_outline),
    DataUsage(Icons.Rounded.DataUsage, R.drawable.ion_pie_chart_outline),
    DoNotDisturbOn(Icons.Rounded.DoNotDisturbOn, R.drawable.ion_moon_outline),
    ErrorOutline(Icons.Rounded.ErrorOutline, R.drawable.ion_alert_circle_outline),
    Hd(Icons.Rounded.Hd, R.drawable.ion_call_outline),
    Headset(Icons.Rounded.Headset, R.drawable.ion_headset_outline),
    Home(Icons.Rounded.Home, R.drawable.ion_home),
    HomeOutline(Icons.Outlined.Home, R.drawable.ion_home_outline),
    Import(Icons.Rounded.UploadFile, R.drawable.ion_document_outline),
    Info(Icons.Rounded.Info, R.drawable.ion_information_circle_outline),
    Lock(Icons.Rounded.Lock, R.drawable.ion_lock_closed_outline),
    NetworkCell(Icons.Rounded.NetworkCell, R.drawable.ion_cellular_outline),
    Nfc(Icons.Rounded.Nfc, R.drawable.ic_cupertino_nfc),
    OpenInNew(Icons.AutoMirrored.Rounded.OpenInNew, R.drawable.ion_open_outline),
    RadioButtonUnchecked(Icons.Rounded.RadioButtonUnchecked, R.drawable.ion_ellipse_outline),
    Refresh(Icons.Rounded.Refresh, R.drawable.ion_refresh_outline),
    Remove(Icons.Rounded.DeleteOutline, R.drawable.ion_trash_outline),
    RestartAlt(Icons.Rounded.RestartAlt, R.drawable.ion_sync_outline),
    Restore(Icons.Rounded.Restore, R.drawable.ion_reload_outline),
    Schedule(Icons.Rounded.Schedule, R.drawable.ion_time_outline),
    ScreenRotation(Icons.Rounded.ScreenRotation, R.drawable.ion_phone_landscape_outline),
    Security(Icons.Rounded.Security, R.drawable.ion_shield_checkmark),
    SecurityOutline(Icons.Outlined.Security, R.drawable.ion_shield_checkmark_outline),
    Settings(Icons.Rounded.Settings, R.drawable.ion_settings_outline),
    Share(Icons.Rounded.Share, R.drawable.ion_share_outline),
    SignalCellularAlt(Icons.Rounded.SignalCellularAlt, R.drawable.ion_cellular),
    Tune(Icons.Rounded.Tune, R.drawable.ion_options),
    TuneOutline(Icons.Outlined.Tune, R.drawable.ion_options_outline),
    Verified(Icons.Rounded.Verified, R.drawable.ion_checkmark_done_circle_outline),
    VpnKey(Icons.Rounded.VpnKey, R.drawable.ion_key_outline),
    Wifi(Icons.Rounded.Wifi, R.drawable.ion_wifi),
    WifiCalling3(Icons.Rounded.WifiCalling3, R.drawable.ic_cupertino_wifi_call),
    WifiTethering(Icons.Rounded.WifiTethering, R.drawable.ion_radio)
}

@Composable
fun AppIcon(
    symbol: AppSymbol,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    when (LocalIconStyle.current) {
        IconStyle.MATERIAL -> Icon(symbol.material, contentDescription, modifier, tint)
        IconStyle.CUPERTINO -> Icon(painterResource(symbol.cupertino), contentDescription, modifier, tint)
    }
}
