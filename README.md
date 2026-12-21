# Rapleify

Native Android status bar network indicator customization utility built with **Kotlin**, **Jetpack Compose**, **Material 3 Expressive**, and **Shizuku**.

- **App Name:** Rapleify
- **Package Name:** `com.duxtami.rapleify`
- **Developer:** Duxtami
- **Minimum SDK:** Android 9 (API 28) · **Target/Compile SDK:** Android 15 (API 35)
- **Typography:** Bundled Google Sans Flex (SIL Open Font License 1.1)

---

## Technical Feasibility Investigation

### Summary

| Requested Behavior | Shizuku-only Status | Mechanism / Reason |
| --- | --- | --- |
| `5G+  ▮▮▮` → `5G  ▮▮▮` (Hide only `"+"`) | **Supported (non-root, in-memory)** | `CarrierConfigManager.overrideConfig(subId, bundle, false)` suppressing `OVERRIDE_NETWORK_TYPE_NR_ADVANCED` |
| `5G+  ▮▮▮` → `5G+  ▮▮▮` (Restore original) | **Supported** | `CarrierConfigManager.overrideConfig(subId, null, false)` |
| `4G+` / `LTE+` → `4G` / `LTE` (Bonus) | **Supported** | `hide_lte_plus_data_icon_bool = true` |
| Strict `5G` (Connected NR only, Bonus) | **Supported** | `5g_icon_configuration_string` (`not_restricted_rrc_idle/con:None`) |
| Hide RAT badge when mobile data is OFF | **Supported** | `always_show_data_rat_icon_bool = false` |
| `5G+  ▮▮▮` → `▮▮▮` (Hide complete text) | **Impossible with Shizuku alone** | Requires root / SystemUI modification (see below) |

### Why hiding ONLY `"+"` works without root

Android computes whether to display **`5G+`** (`OVERRIDE_NETWORK_TYPE_NR_ADVANCED`) vs **`5G`** inside `com.android.internal.telephony.NetworkTypeController` (in `com.android.phone`), driven by per-SIM `CarrierConfigManager` values:

1. `5g_icon_configuration_string` → `"connected_mmwave:5G,connected:5G,connected_rrc_idle:5G,not_restricted_rrc_idle:5G,not_restricted_rrc_con:5G"` (or `:None` for `not_restricted_*` in Strict 5G mode)
2. `nr_advanced_threshold_bandwidth_khz_int` → `2000000000` (2 GHz, unreachable on commercial NR carriers)
3. `additional_nr_advanced_bands_int_array` → `[]`
4. `nr_advanced_capable_pco_id_int` → `0`
5. `include_lte_for_nr_advanced_threshold_bandwidth_bool` → `false`
6. `ratchet_nr_advanced_bandwidth_if_rrc_idle_bool` → `false`

These keys only affect the **status bar display override** (`TelephonyDisplayInfo`), never RF carrier aggregation, speeds, or signal bars (`SignalStrength` thresholds are explicitly protected and never modified).

#### Android 16 QPR2 / Oct 2025+ Security Patch Compatibility

Starting with the October 2025 security patch (`CVE-2025-48617` hardening) and Android 16 QPR2 / Android 17, calling `ICarrierConfigLoader.overrideConfig()` directly from `shell` (`UID 2000`) throws:

```
SecurityException: overrideConfig cannot be invoked by shell
```

and `persistent = true` is rejected. Rapleify handles **both eras automatically**:

- **Oct 2025+ / API 36+:** Shizuku `UserService` launches our self-targeted `RapleifyBrokerInstrumentation` via `am instrument -w -r`. Inside our app's own UID, it calls the public `UiAutomation.adoptShellPermissionIdentity("android.permission.MODIFY_PHONE_STATE", "android.permission.READ_PRIVILEGED_PHONE_STATE")`, invokes `CarrierConfigManager.overrideConfig(subId, bundle, false)`, reads back live config values to verify, and drops shell identity in `finally`.
- **Pre-Oct 2025 patches:** Calls `ICarrierConfigLoader.overrideConfig(subId, bundle, false)` directly through the Shizuku `UserService` (zero UI restart), with automatic fallback to `BrokerInstrumentation` if blocked.

All overrides are **strictly non-persistent (`persistent = false`)** — they never touch `/system` or `/vendor`, never risk bootloops, and automatically revert on reboot (or immediately via **Restore original carrier indicator**).

### Why hiding the COMPLETE network technology text (`▮▮▮`) is impossible with Shizuku alone

1. **Combined SystemUI layout:** In AOSP and Nothing OS (`status_bar_mobile_signal_group.xml`), `mobile_type` (the `5G`/`5G+` badge) and `mobile_signal` (the signal bars) are sibling views inside a single `mobile_group` container (`StatusBarMobileView` / modern mobile pipeline).
2. **`Settings.Secure.icon_blacklist` is all-or-nothing:** Only the `"mobile"` slot exists, which hides signal bars **and** network text together.
3. **No CarrierConfig key to blank active RAT text:** `CarrierConfigManager` can downgrade `5G+` → `5G`, never remove `5G`/`4G`/`LTE` while mobile data is enabled.
4. **RRO / `cmd overlay fabricate` requires root:** Creating fabricated overlays via `OverlayManagerShellCommand` requires `UID 0` (root) on modern Android. SystemUI does not expose mobile type icons as `<overlayable>` with `<policy type="public">`, so third-party RRO APKs cannot override them.
5. **Nothing OS status bar settings:** `Settings → Display → Status bar` toggles VoLTE/VoWiFi, Bluetooth, NFC, VPN, Location, and internet speed, not the `5G`/`5G+` badge independently of signal bars.

Rapleify **never ships fake toggles** and does not silently depend on root or LSPosed. The "Hide complete text" row honestly explains this boundary inside the app.

### Nothing Phone (2a) Plus & Nothing OS Notes

- Automatically detects Nothing OS devices (`ro.build.nothing.version`, `ro.nothing.version.id`, model `A142P`, device `PacmanPro`).
- Includes a **Read-Only Diagnostics** runner in the Shizuku tab to inspect the active `CarrierConfig` key values, `serviceUid`, Nothing OS build info, and `cmd overlay list com.android.systemui`.
- **Vendor caveat:** On MediaTek-based Nothing Phone (2a) Plus devices (Dimensity 7350 Pro), vendor `5G++` badges (e.g., Jio SA CA) may occasionally be influenced by MediaTek RIL extensions outside standard AOSP keys. Check the **Read-Back Verification** card after applying.

---

## Building from Source

```bash
gradle testDebugUnitTest assembleDebug assembleRelease --no-daemon
```

APKs are produced under:
- `app/build/outputs/apk/release/app-release.apk` (R8-optimized & resource-shrunk)
- `app/build/outputs/apk/debug/app-debug.apk`
