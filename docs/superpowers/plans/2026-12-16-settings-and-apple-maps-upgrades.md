# Settings & Apple Maps-style upgrades Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a persistent in-app Settings screen to the forked Apple Maps consumer app and publish the upgraded APK via GitHub Actions.

**Architecture:** A `SharedPreferences`-backed `SettingsStore` exposes Compose `State<AppSettings>`; `MainActivity` resolves theme and passes settings/callbacks to `AppleMapsScreen`; a new `SettingsSheet` bottom sheet edits them; existing `ConsumerMapController` APIs apply map/traffic/3D changes. GitHub Actions keeps building and releasing the debug APK, with an added artifact upload.

**Tech Stack:** Kotlin, Jetpack Compose / Material3, SharedPreferences, AGP 9, Gradle 9.4.1, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-16-settings-and-apple-maps-upgrades-design.md`

## Global Constraints

- `applicationId = "com.example.applemaps.consumernav"` — must not change (installed-app upgrade).
- `minSdk 29`, `compileSdk/targetSdk 36`, Java 17, Compose BOM `2025.12.01`.
- No new dependencies; no API keys; no manifest activity added.
- `versionCode` 15 → 16, `versionName` → `0.17-settings`.
- Build gate in CI: `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`.

## Review Focus

- Restart persistence: after process death, all five choices return exactly (owner task: Task 1 test + store).
- Map style round-trip: choosing Satellite/Hybrid in Settings produces the same `setMapType` value as the existing picker (owner: Task 2, existing `consumerMapType()` reused verbatim).
- Theme override: Dark choice overrides a light system theme and vice versa; System follows the platform (owner: Task 3).
- Voice setting inversion: `voiceGuidance=false` maps to `navMuted=true`, no double toggle (owner: Task 3).
- Old install upgrade: APK keeps the package name so `pm install -r` upgrades rather thanside-by-side installs (owner: Task 4 verification).

---

### Task 1: Settings model + persistence store

**Files:**
- Create: `app/src/main/java/com/example/applemaps/settings/AppSettings.kt`
- Create: `app/src/main/java/com/example/applemaps/settings/SettingsStore.kt`
- Test: `app/src/test/java/com/example/applemaps/settings/SettingsStoreTest.kt`

**Interfaces:**
- Produces: `AppSettings(mapStyle, theme, traffic, buildings3D, voiceGuidance)` with defaults `Standard / SYSTEM / false / true / true`.
- Produces: `SettingsStore.init(Context)`, `SettingsStore.settings: State<AppSettings>`, `SettingsStore.update(transform)`, `SettingsStore.reset()`, `internal fun AppSettings.toPrefsMap()` / `fromPrefs(map: Map<String, Any?>)` for pure tests.

- [ ] **Step 1: Write the failing pure-mapping test**

```kotlin
class SettingsStoreTest {
    @Test fun `defaults are apple-like`() {
        val s = AppSettings()
        assertEquals("Standard", s.mapStyle)
        assertEquals(ThemeMode.SYSTEM, s.theme)
        assertFalse(s.traffic); assertTrue(s.buildings3D); assertTrue(s.voiceGuidance)
    }
    @Test fun `map round trips every field`() {
        val s = AppSettings("Hybrid", ThemeMode.DARK, true, false, false)
        assertEquals(s, AppSettings.fromPrefs(s.toPrefsMap()))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew --no-daemon :app:testDebugUnitTest --tests '*SettingsStoreTest*'`
Expected: FAIL — classes unresolved.

- [ ] **Step 3: Implement model and store**

`AppSettings.kt`: enums + data class with the defaults above.
`SettingsStore.kt`: `SharedPreferences` name `applemaps_settings`; keys `map_style`, `theme`, `traffic`, `buildings_3d`, `voice_guidance`; `mutableStateOf` updated in `init` and on every `update`/`reset`; `toPrefsMap`/`fromPrefs` are `internal` pure helpers used by both Android and JVM test paths.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew --no-daemon :app:testDebugUnitTest --tests '*SettingsStoreTest*'`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/applemaps/settings app/src/test/java/com/example/applemaps/settings
git commit -m "add persistent settings store"
```

---

### Task 2: Settings sheet UI and map control entry

**Files:**
- Create: `app/src/main/java/com/example/applemaps/ui/SettingsSheet.kt`
- Modify: `app/src/main/java/com/example/applemaps/ui/GeneratedLayout.kt`
- Test: `app/src/test/java/com/example/applemaps/ui/SettingsSheetContractTest.kt`

**Interfaces:**
- Consumes: `AppSettings`, `SettingsStore.update/reset` from Task 1.
- Produces: `SettingsSheet(settings: AppSettings, onUpdate: (AppSettings) -> Unit, onReset: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier)`.
- Produces: `GeneratedAppleLayout(..., onSettings: () -> Unit = {})`.

- [ ] **Step 1: Write the failing option-set test**

```kotlin
class SettingsSheetContractTest {
    @Test fun `map styles match controller values`() {
        assertEquals(listOf("Standard", "Transit", "Satellite", "Hybrid"), SETTINGS_MAP_STYLES)
    }
    @Test fun `theme modes are system light dark`() {
        assertEquals(listOf("System", "Light", "Dark"), SETTINGS_THEME_LABELS)
    }
}
```

- [ ] **Step 2: Run it to verify failure**

Run: `./gradlew --no-daemon :app:testDebugUnitTest --tests '*SettingsSheetContractTest*'`
Expected: FAIL — unresolved `SETTINGS_MAP_STYLES`.

- [ ] **Step 3: Implement sheet and entry button**

`SettingsSheet.kt`: declare `SETTINGS_MAP_STYLES` and `SETTINGS_THEME_LABELS` as plain top-level lists; render grouped rows with segmented selectors and switches using existing Apple tokens; Reset row calls `onReset`. `GeneratedLayout.kt`: add `onSettings` parameter and a third 44dp control button using `R.drawable.ic_line_3_horizontal`, bottom corners rounded, placed under the locate button inside the existing `AnimatedVisibility(chromeVisible)` column.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew --no-daemon :app:testDebugUnitTest --tests '*SettingsSheetContractTest*'`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/applemaps/ui/SettingsSheet.kt app/src/main/java/com/example/applemaps/ui/GeneratedLayout.kt app/src/test/java/com/example/applemaps/ui/SettingsSheetContractTest.kt
git commit -m "add settings sheet and map control entry"
```

---

### Task 3: Wire settings into screen, theme, navigation and version

**Files:**
- Modify: `app/src/main/java/com/example/applemaps/MainActivity.kt`
- Modify: `app/src/main/java/com/example/applemaps/ui/AppleMapsScreen.kt`
- Modify: `app/build.gradle.kts`

**Interfaces:**
- Consumes: `SettingsSheet`, `GeneratedAppleLayout.onSettings`, `AppSettings`, `SettingsStore`.
- Produces: `AppleMapsScreen(mapController, settings, onUpdate, onReset)`.

- [ ] **Step 1: Add pure theme-resolution test**

```kotlin
class ThemeModeTest {
    @Test fun `dark overrides system`() {
        assertEquals(true, ThemeMode.DARK.resolve(systemDark = false))
        assertEquals(false, ThemeMode.LIGHT.resolve(systemDark = true))
        assertEquals(true, ThemeMode.SYSTEM.resolve(systemDark = true))
    }
}
```
Add `internal fun ThemeMode.resolve(systemDark: Boolean): Boolean` in `AppSettings.kt`.

- [ ] **Step 2: Run it to verify failure**

Run: `./gradlew --no-daemon :app:testDebugUnitTest --tests '*ThemeModeTest*'`
Expected: FAIL — unresolved `resolve`.

- [ ] **Step 3: Implement theme resolution and wiring**

In `AppSettings.kt` add `resolve`. In `MainActivity.kt`: `SettingsStore.init(applicationContext)` in `onCreate`; inside `setContent` collect `SettingsStore.settings` and pass `darkTheme = settings.theme.resolve(isSystemInDarkTheme())` to `AppleMapsTheme`; call `AppleMapsScreen(mapController, settings, SettingsStore::update, SettingsStore::reset)`. In `AppleMapsScreen.kt`: remove local `mapType`/`trafficEnabled`/`buildings3D` state; derive from `settings`; keep `showSettings` state with scrim + `BackHandler`; pass `onSettings` into `GeneratedAppleLayout`; set `navMuted = !settings.voiceGuidance` (remove local mutation); keep `LaunchedEffect(mapStyle/traffic/buildings3D)` calls to `mapController`.

- [ ] **Step 4: Run all tests and lint gate**

Run: `./gradlew --no-daemon :app:testDebugUnitTest :app:lintDebug`
Expected: PASS (no new lint errors; existing disabled rules unchanged).

- [ ] **Step 5: Bump version and commit**

Edit `app/build.gradle.kts`: `versionCode = 16`, `versionName = "0.17-settings"`.
```bash
git add app/src/main/java/com/example/applemaps app/build.gradle.kts app/src/test/java/com/example/applemaps/ThemeModeTest.kt
git commit -m "wire settings into map, theme and navigation"
```

---

### Task 4: GitHub Actions artifact + docs, push and install

**Files:**
- Modify: `.github/workflows/release-apk.yml`
- Modify: `README.md`
- Modify: `CHANGELOG.md`

**Interfaces:**
- Consumes: build from Task 3.
- Produces: workflow run with a downloadable `applemaps-consumer-nav-debug.apk` artifact and a `build-N` release asset.

- [ ] **Step 1: Add artifact upload step**

Insert after "Stage APK":
```yaml
      - name: Upload APK artifact
        uses: actions/upload-artifact@v4
        with:
          name: applemaps-consumer-nav-debug
          path: ${{ runner.temp }}/applemaps-consumer-nav-debug.apk
```
Keep the existing "Publish GitHub Release" step unchanged.

- [ ] **Step 2: Document the feature**

`README.md`: add a "Settings" section listing the six controls and the fork build URL. `CHANGELOG.md`: add a `2026-12-16` entry with version `0.17-settings` and the fork location.

- [ ] **Step 3: Commit and push**

```bash
git add .github/workflows/release-apk.yml README.md CHANGELOG.md
git commit -m "publish settings build via GitHub Actions"
git push origin main
```

- [ ] **Step 4: Verify the workflow run and download the APK**

Run: `gh run list -R hemantkumar30590-tech/applemaps-consumer-nav --limit 3`
Expected: newest run "Build and release APK" succeeded on `main`.
Download the release asset with `gh release download` into `~/projects`.

- [ ] **Step 5: Install and verify on device**

Copy APK to `/data/local/tmp/`, then
`rish -c 'pm install -r -d /data/local/tmp/applemaps-settings.apk'` → `Success`; launch with
`am start -n com.example.applemaps.consumernav/com.example.applemaps.MainActivity`; confirm the new
settings control appears and the app process is alive.
