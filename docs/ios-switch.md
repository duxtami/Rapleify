# iOS switch

The iOS toggle motion and lens rendering in `IosSwitch.kt` are adapted from
[`LiquidControls.kt` in Clash-Projects/LastWave-native](https://github.com/Clash-Projects/LastWave-native/blob/f29651541c695bd8fc329a515817838b38bdb0b9/app/src/main/java/com/lastwave/app/ui/theme/LiquidControls.kt),
commit `f29651541c695bd8fc329a515817838b38bdb0b9`, under GPL-3.0-or-later.
That implementation originally adapted Rapleify's controls at `115cdd8`.
Rapleify's existing GPL-3.0-or-later license applies to this integration.

The port retains the 64 x 28 dp track, 40 x 24 dp thumb, independent position,
shell, tint and contact springs, signed stretch on reversal, translucent lens,
rim reflections, inverse rail transform and whole-track color transition.
Refraction uses Rapleify's existing backdrop renderer on supported,
hardware-accelerated devices. Other devices retain the animated geometry and
drawn lens. Disabling system animations makes the switch settle immediately.

`ExpressiveToggleRow` owns the single accessible switch action, haptics and
pending preference intent. The thumb observes physical contact immediately,
accepts horizontal drags and yields vertical movement to scrolling. Pending
intents make rapid taps respond immediately while settings writes finish;
unacknowledged changes roll back after 750 ms. Material You keeps its native
Material switch.

Run `./gradlew testDebugUnitTest assembleRelease` to check the motion math,
Compose interaction regressions and release compilation. Compose tests use
Robolectric on Android API 34; they do not verify GPU refraction on a device.
