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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import com.duxtami.rapleify.R
import com.duxtami.rapleify.data.model.IconStyle

internal val LocalIconStyle = staticCompositionLocalOf { IconStyle.Default }

// Resolve the style when composing each icon so remembered tabs and status rows always agree.
enum class AppSymbol(
    val material: ImageVector,
    @DrawableRes val cupertino: Int
) {
    Alarm(Icons.Rounded.Alarm, R.drawable.ic_cupertino_alarm),
    ArrowBack(Icons.AutoMirrored.Rounded.ArrowBack, R.drawable.ic_cupertino_back),
    BatteryChargingFull(Icons.Rounded.BatteryChargingFull, R.drawable.ic_cupertino_battery_charging),
    BatteryFull(Icons.Rounded.BatteryFull, R.drawable.ic_cupertino_battery_full),
    Bluetooth(Icons.Rounded.Bluetooth, R.drawable.ic_cupertino_bluetooth),
    BugReport(Icons.Rounded.BugReport, R.drawable.ic_cupertino_bug),
    Cast(Icons.Rounded.Cast, R.drawable.ic_cupertino_cast),
    CellTower(Icons.Rounded.CellTower, R.drawable.ic_cupertino_antenna),
    Check(Icons.Rounded.Check, R.drawable.ic_cupertino_check),
    CheckCircle(Icons.Rounded.CheckCircle, R.drawable.ic_cupertino_check_circle),
    ChevronRight(Icons.Rounded.ChevronRight, R.drawable.ic_cupertino_forward),
    Code(Icons.Rounded.Code, R.drawable.ic_cupertino_code),
    ContentCopy(Icons.Rounded.ContentCopy, R.drawable.ic_cupertino_copy),
    DataSaverOn(Icons.Rounded.DataSaverOn, R.drawable.ic_cupertino_data_saver),
    DataUsage(Icons.Rounded.DataUsage, R.drawable.ic_cupertino_data_usage),
    DoNotDisturbOn(Icons.Rounded.DoNotDisturbOn, R.drawable.ic_cupertino_moon),
    ErrorOutline(Icons.Rounded.ErrorOutline, R.drawable.ic_cupertino_error),
    Hd(Icons.Rounded.Hd, R.drawable.ic_cupertino_hd),
    Headset(Icons.Rounded.Headset, R.drawable.ic_cupertino_headset),
    Home(Icons.Rounded.Home, R.drawable.ic_cupertino_home),
    HomeOutline(Icons.Outlined.Home, R.drawable.ic_cupertino_home_outline),
    Import(Icons.Rounded.UploadFile, R.drawable.ic_cupertino_import),
    Info(Icons.Rounded.Info, R.drawable.ic_cupertino_info),
    Lock(Icons.Rounded.Lock, R.drawable.ic_cupertino_lock),
    NetworkCell(Icons.Rounded.NetworkCell, R.drawable.ic_cupertino_network),
    Nfc(Icons.Rounded.Nfc, R.drawable.ic_cupertino_nfc),
    OpenInNew(Icons.AutoMirrored.Rounded.OpenInNew, R.drawable.ic_cupertino_open),
    RadioButtonUnchecked(Icons.Rounded.RadioButtonUnchecked, R.drawable.ic_cupertino_circle),
    Refresh(Icons.Rounded.Refresh, R.drawable.ic_cupertino_refresh),
    Remove(Icons.Rounded.DeleteOutline, R.drawable.ic_cupertino_remove),
    RestartAlt(Icons.Rounded.RestartAlt, R.drawable.ic_cupertino_restart),
    Restore(Icons.Rounded.Restore, R.drawable.ic_cupertino_restore),
    Schedule(Icons.Rounded.Schedule, R.drawable.ic_cupertino_clock),
    ScreenRotation(Icons.Rounded.ScreenRotation, R.drawable.ic_cupertino_rotation),
    Security(Icons.Rounded.Security, R.drawable.ic_cupertino_shield),
    SecurityOutline(Icons.Outlined.Security, R.drawable.ic_cupertino_shield_outline),
    Settings(Icons.Rounded.Settings, R.drawable.ic_cupertino_settings),
    Share(Icons.Rounded.Share, R.drawable.ic_cupertino_share),
    SignalCellularAlt(Icons.Rounded.SignalCellularAlt, R.drawable.ic_cupertino_signal),
    Tune(Icons.Rounded.Tune, R.drawable.ic_cupertino_tune),
    TuneOutline(Icons.Outlined.Tune, R.drawable.ic_cupertino_tune_outline),
    Verified(Icons.Rounded.Verified, R.drawable.ic_cupertino_verified),
    VpnKey(Icons.Rounded.VpnKey, R.drawable.ic_cupertino_vpn_key),
    Wifi(Icons.Rounded.Wifi, R.drawable.ic_cupertino_wifi),
    WifiCalling3(Icons.Rounded.WifiCalling3, R.drawable.ic_cupertino_wifi_call),
    WifiTethering(Icons.Rounded.WifiTethering, R.drawable.ic_cupertino_hotspot)
}

internal fun AppSymbol.forTab(style: IconStyle): AppSymbol = when (style) {
    IconStyle.MATERIAL -> this
    IconStyle.CUPERTINO -> when (this) {
        AppSymbol.HomeOutline -> AppSymbol.Home
        AppSymbol.TuneOutline -> AppSymbol.Tune
        AppSymbol.SecurityOutline -> AppSymbol.Security
        else -> this
    }
}

@Composable
internal fun TabSymbol(
    symbol: AppSymbol,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    val style = LocalIconStyle.current
    val glyph = symbol.forTab(style)
    val opticalModifier = if (style == IconStyle.CUPERTINO) {
        when (glyph) {
            AppSymbol.Home -> modifier.scale(1.04f)
            AppSymbol.Tune -> modifier.scale(1.08f)
            else -> modifier
        }
    } else modifier
    AppIcon(glyph, contentDescription, opticalModifier, tint)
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
