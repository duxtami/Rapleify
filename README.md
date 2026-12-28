# Rapleify

Turn `5G+` into clean `5G` on Android — **no root, no LSPosed, just Shizuku.**

Your signal bars, carrier aggregation, and real 5G speeds stay untouched. Rapleify only changes the badge you see in the status bar, along with a handful of real status bar icon and text controls.

Built by **Duxtami** · Package: `com.duxtami.rapleify` · Android 9–16+

---

## Screenshots

<p align="center">
  <img src="screenshots/01-home.png" width="32%" alt="Rapleify" /> <img src="screenshots/02-customize-network.png" width="32%" alt="Rapleify" /> <img src="screenshots/03-customize-text-network-icons.png" width="32%" alt="Rapleify" />
</p>
<p align="center">
  <img src="screenshots/04-customize-system-icons.png" width="32%" alt="Rapleify" /> <img src="screenshots/05-shizuku.png" width="32%" alt="Rapleify" /> <img src="screenshots/06-settings.png" width="32%" alt="Rapleify" />
</p>

---

## What it does

- **Hide only the `+` in `5G+` / `5G++`** — shows plain `5G` while keeping signal bars and speeds untouched.
- **Strict 5G mode** — show `5G` only when actually connected to an NR cell.
- **Per-SIM controls** — apply to SIM 1, SIM 2, or both SIMs at once.
- **Custom carrier name (per-SIM)** — override the carrier provider label shown on the lock screen and quick settings shade (inspired by [CarrierVanityName](https://github.com/nullbytepl/CarrierVanityName)).
- **Extra carrier toggles** — hide `4G+`/`LTE+` plus symbol and hide the RAT badge when mobile data is off.
- **Status bar icon toggles** — hide or show VoLTE, VoWiFi, VoNR, Wi-Fi, Mobile, Clock, Battery, Bluetooth, Alarm, NFC, VPN, Auto-rotate, Hotspot, Data Saver, Headset, Cast, and DND using Android's `icon_blacklist`. Existing tokens from your ROM are preserved.
- **Text size & weight** — adjust system font weight (`Normal` / `Medium` / `Bold`) and scale (`0.85×`–`1.3×`), plus battery percentage and clock seconds.
- **App theme** — in **Settings → Appearance → App theme**, choose **iOS** (default) or **Material You**. Both use transparent icons and rounded, separated rows. iOS uses Cupertino vectors and animated glass switches, with lens refraction on supported Android 13+ devices. Material You uses Material controls and system colors on Android 12+, with a standard palette on earlier versions. The APK contains no Apple SF Symbols assets.
- **Color mode, tabs and fonts** — System, Light, Dark and AMOLED remain independent of the app theme. Explicit font and navigation choices take priority over the theme defaults. The iOS font pairs rounded Google Sans Flex headings with Inter body text. Imported TTF/OTF fonts (up to 20 MB) stay in private, backup-excluded storage. Appearance settings work without Shizuku.
- **Safe & reversible** — all `CarrierConfig` overrides are in-memory (`persistent = false`). Tap **Restore carrier defaults** or reboot to go straight back to normal.
- **Built-in diagnostics** — run read-only checks and share logs with one tap to help add support for more phones.

---

## Compatibility

- **Confirmed working:** **Nothing Phone (2a) Plus (Nothing OS 4.1, Android 16)** — including Nothing's custom `nt_5g_plus_display_rules_string_array`, `nt_5g_plus_plus_display_rules_string_array`, and `nt_carrier_enhance_nr_icon_bool` keys.
- **Expected to work well:** Other Nothing/CMF phones, Google Pixel, Motorola, Asus, Sony, and clean AOSP ROMs (Android 9–16+).
- **Untested / may vary:** Samsung (One UI), OnePlus/Oppo/Realme (OxygenOS/ColorOS/Realme UI), Xiaomi/POCO (HyperOS), Vivo/iQOO. Unknown vendor keys are safely ignored, so trying it won't hurt anything. If `5G+` still stays on your phone, open the **Shizuku** tab, run diagnostics, and share the log in an issue!

### Android 16 / MediaTek note

On Android 16 builds where Shizuku's `UserService` fails to bind (`LoadedApk.makeApplicationInner()` bug) and direct shell `overrideConfig()` is restricted, Rapleify automatically uses:
1. **`Shizuku.newProcess()` Shell Bridge** (bypasses `UserService` completely)
2. **Self-targeted `UiAutomation` broker instrumentation** (handles October 2025+ / Android 16 QPR2+ security checks)

---

## Honest limits (no fake switches)

Without root or LSPosed, Shizuku (`UID 2000`) **cannot**:
- **Hide only `5G` / `4G` text while keeping signal bars** — AOSP and Nothing OS put both inside one SystemUI `mobile_group`, and `icon_blacklist`'s `mobile` slot hides bars and text together.
- **Hide the mobile icon for just one SIM** — `icon_blacklist` only has a single global `mobile` slot. (The `5G+` / `4G+` badge rules *are* per-SIM.)
- **Change font size or boldness for the status bar only** — Android only exposes system-wide `font_scale` and `font_weight_adjustment` to shell.

Anything that can't genuinely work with Shizuku is clearly marked or locked inside the app.

---

## Quick start

1. Download the latest APK from **[Releases](https://github.com/duxtami/Rapleify/releases)**.
2. Install and start **[Shizuku](https://shizuku.rikka.app/download/)** (via Wireless Debugging or ADB).
3. Open **Rapleify** → authorize Shizuku → pick **5G** (or **Hide "+" symbol** in **Customize**).
4. If the old badge lingers for a few seconds, toggle **Airplane mode** off and on once.

*(Because `CarrierConfig` overrides stay in memory only, they reset after a reboot — just start Shizuku and tap **Apply** again.)*

### Upgrading from an older test build

Releases are now signed with Rapleify's permanent release key, so future updates install right over the previous version. If you had an older debug-signed test APK installed, uninstall it once before installing the signed release.

**Release signing certificate (SHA-256):**
```
33:D0:2D:9D:77:D3:D8:1E:9C:3B:CA:78:A0:88:68:9E:02:91:D7:BB:E5:08:53:A7:BB:C8:41:C3:60:66:65:A4
```

---

## Build from source

Requirements: JDK 17 and Android SDK 35 (`build-tools 35.0.0`).

```bash
./gradlew testDebugUnitTest assembleRelease
```

Release builds fall back to your local debug keystore automatically if `RELEASE_KEYSTORE_*` environment variables aren't set.

---

## Credits

- [Shizuku API](https://github.com/RikkaApps/Shizuku-API) — Apache 2.0
- [AndroidHiddenApiBypass](https://github.com/LSPosed/AndroidHiddenApiBypass) — Apache 2.0
- [CarrierVanityName](https://github.com/nullbytepl/CarrierVanityName) by `nullbytepl` — inspiration for the custom carrier name override feature
- Jetpack Compose, Material 3, Navigation & DataStore — Apache 2.0
- Google Sans Flex — SIL Open Font License 1.1

---

## License

Licensed under the [GNU General Public License v3.0 or later](LICENSE) (`GPL-3.0-or-later`).


## Appearance credits

- [Inter Variable](https://github.com/google/fonts/tree/main/ofl/inter) by the Inter Project Authors. [SIL Open Font License 1.1](app/src/main/assets/licenses/Inter-OFL.txt).
- [Rounded Google Sans Flex](https://github.com/Clash-Projects/LastWave-iOS/tree/4d3b080936127d71a393d94d8a0634ea7513d1a4/LastWave/Resources/Fonts) by the Google Sans Flex Authors, from LastWave iOS. [SIL Open Font License 1.1](app/src/main/assets/licenses/GoogleSansFlex-OFL.txt).
- The Cupertino Wi-Fi calling icon includes a handset adapted from [Ionicons](https://github.com/ionic-team/ionicons/tree/89cba595a74a36596b7e3a461474bb517a9685a1/src/svg) by Ionic. [MIT license](app/src/main/assets/licenses/Ionicons-MIT.txt).
