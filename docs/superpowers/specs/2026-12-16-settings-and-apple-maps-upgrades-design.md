# Settings & Apple Maps-style upgrades — Design

Date: 2026-12-16

## Intent

The installed app (`IvanChanPing/applemaps-consumer-nav`, build-6) has no settings screen: map type,
traffic, 3D buildings, theme and voice state are either hard-coded or `remember`-only. The user wants
the **same app**, forked to their GitHub account, with a settings/customization option, built by
GitHub Actions, and with feasible "latest Apple Maps" upgrades.

## Goals

- Add an in-app Settings screen reachable from the map's top-right controls.
- Persist choices across process death / app restart.
- Wire every setting to existing app capabilities (no new network dependencies).
- Build and publish the modified APK with the repo's existing GitHub Actions workflow.
- Install the resulting APK over the current package via Shizuku.

## Non-goals

- No new map provider, no new API keys, no rewriting of navigation/Look Around.
- No change to `applicationId` (must stay `com.example.applemaps.consumernav` so it upgrades the installed app).
- No local Gradle build; GitHub Actions is the build path requested by the user.

## Constraints

- Kotlin + Jetpack Compose, AGP 9 / Gradle 9.4.1 / Java 17, Compose BOM 2025.12.01.
- Single-Activity app: `MainActivity` → `AppleMapsTheme { AppleMapsScreen(mapController) }`.
- Theme already supports dark tokens (`AppleMapsTheme(darkTheme = ...)`) but is hard-wired to `isSystemInDarkTheme()`.
- `ConsumerMapController` already exposes `setMapType(String)`, `setTrafficEnabled(Boolean)`,
  `setBuildings3DEnabled(Boolean)`.
- Release workflow `.github/workflows/release-apk.yml` runs `testDebugUnitTest`, `lintDebug`,
  `assembleDebug` and publishes a GitHub Release asset on push to `main` / `workflow_dispatch`.
- Vela runtime jars are intentionally untracked and downloaded by the workflow.

## Approaches considered

1. **Settings as a new Compose bottom sheet over the map (chosen).** Matches the app's existing
   sheet-over-sheet model, needs no new Activity or manifest entry, and can reuse existing Apple
   control/button primitives. Persist via `SharedPreferences` in a small singleton store; expose as
   Compose `State` so `MainActivity` can recompute the theme.
2. **Separate Settings Activity.** Cleaner isolation but requires manifest entry, a second theme host,
   and an intent contract just for five booleans/strings — unnecessary for this app.
3. **Android system Settings only (no code change).** Rejected: the user explicitly wants the option
   inside the app and a fork-built APK.

## Design (chosen)

New files:

- `app/src/main/java/com/example/applemaps/settings/AppSettings.kt`
  - `enum class ThemeMode { SYSTEM, LIGHT, DARK }`
  - `data class AppSettings(val mapStyle: String = "Standard", val theme: ThemeMode = SYSTEM,
    val traffic: Boolean = false, val buildings3D: Boolean = true, val voiceGuidance: Boolean = true)`
- `app/src/main/java/com/example/applemaps/settings/SettingsStore.kt`
  - `object SettingsStore`: `init(Context)`, `val settings: State<AppSettings>`,
    `update(transform: (AppSettings) -> AppSettings)`, `reset()`. Reads/writes one
    `SharedPreferences` file (`applemaps_settings`), keys `map_style`, `theme`, `traffic`,
    `buildings_3d`, `voice_guidance`.
- `app/src/main/java/com/example/applemaps/ui/SettingsSheet.kt`
  - `SettingsSheet(settings, onUpdate, onReset, onClose, modifier)` — a rounded top sheet with
    Apple-like grouped rows: map style segmented control (Standard / Transit / Satellite / Hybrid),
    Appearance segmented control (System / Light / Dark), traffic switch, 3D buildings switch,
    voice guidance switch, and a Reset row. Uses `MaterialTheme.colorScheme` + `LocalAppleColors`
    tokens, `AnimatedVisibility` slide-in like the existing MapTypePicker.

Modified files:

- `GeneratedLayout.kt`: `GeneratedAppleLayout` gains `onSettings: () -> Unit = {}`; top-right control
  column gets a third 44dp `AppleControlButton` using `R.drawable.ic_line_3_horizontal` (ellipsis)
  below the locate button, with a rounded bottom shape.
- `AppleMapsScreen.kt`: takes `settings: AppSettings` + `onUpdate` + `onReset`; replaces local
  `mapType`/`trafficEnabled`/`buildings3D` with values derived from `settings`; keeps `navMuted` as
  the inverse of `settings.voiceGuidance`; adds `showSettings` state, passes `onSettings` into
  `GeneratedAppleLayout`, and renders `SettingsSheet` with scrim + back handler.
- `MainActivity.kt`: calls `SettingsStore.init(applicationContext)`; collects `SettingsStore.settings`
  inside `setContent`, resolves `darkTheme` from `ThemeMode`, and passes settings callbacks into
  `AppleMapsScreen`.
- `app/build.gradle.kts`: bump `versionCode` 15 → 16, `versionName` → `0.17-settings`.
- `.github/workflows/release-apk.yml`: after "Stage APK", add
  `actions/upload-artifact@v4` so the APK is also downloadable from the run; keep release creation.
- `README.md` + `CHANGELOG.md`: document the new Settings screen and the fork build.

## What is left to the builder

- Exact Composable bodies and dimens are the builder's call, following existing `MapTypePicker`/
  `AppleControlButton` patterns.
- Unit test scope: pure state/persistence logic only (`SettingsStore` mapping defaults + reset),
  run by the existing `:app:testDebugUnitTest` step.
