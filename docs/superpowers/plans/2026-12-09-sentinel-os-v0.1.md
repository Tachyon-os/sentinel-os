# Sentinel OS v0.1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** An installable Android launcher that matches the mockup's home, index and settings, with every v0.1 option applied live and persisted.

**Architecture:** One Activity hosting Compose. A single `HudViewModel` combines `SettingsStore` (DataStore JSON), `AppsRepository` (LauncherApps) and a clock ticker into one `UiState`; screens are pure functions of it. All decision logic (filter, sort, gestures, theme, time formatting) lives in plain Kotlin files with JVM unit tests.

**Tech Stack:** Kotlin, Jetpack Compose (Material3 only for primitives, no Material look), kotlinx.serialization, DataStore Preferences, JUnit4 + kotlin.test, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-09-sentinel-os-design.md` (visual source of truth: the "HUD Launcher Concept" mockup)

## Global Constraints

- Package `dev.tachyon.sentinel`, app name "Sentinel OS", launcher label "Sentinel".
- `minSdk 31`, `targetSdk`/`compileSdk` = Android 17's SDK. Portrait only. Edge-to-edge; Back on home never finishes the activity.
- No DI framework, no navigation library, one ViewModel.
- Fonts bundled from google/fonts (OFL): Michroma, Orbitron, Chakra Petch, Rajdhani, Inter, JetBrains Mono, Share Tech Mono.
- No network in v0.1. No analytics.
- Code: compact, readable, human-looking; simplify whenever behavior stays the same.
- Git: work on branch `v0.1`. Commits authored by `Tachyon <136933120+Tachyon-os@users.noreply.github.com>`, no Co-Authored-By or session lines. No PR opened or merged without Ace's explicit go-ahead.
- Touch targets ≥ 44 dp; every icon-only control has a contentDescription.
- **Build environment:** this workspace cannot reach Google Maven or Gradle. Every "run" step pushes the branch and reads the CI result:
  `git push origin v0.1 && sleep 90 && gh api "repos/Tachyon-os/sentinel-os/actions/runs?branch=v0.1&per_page=1" --jq '.workflow_runs[0] | .status+" "+.conclusion'` → expect `completed success` (re-poll while `in_progress`). On failure: `gh api repos/Tachyon-os/sentinel-os/actions/runs/<id>/jobs --jq '.jobs[].steps[] | select(.conclusion=="failure") | .name'`, then the job log.

## Review Focus

1. **App uninstalled while it is a favorite, hidden, renamed or in the custom order** → it silently drops out everywhere; no crash, no empty dock slot. (Task 3 test `prunesMissingApps`.)
2. **Same app in personal and work profile** → two distinct entries, keyed by component + user, both launchable. (Task 3 test `workProfileAppsAreDistinct`.)
3. **Settings JSON from an older version (missing or unknown keys)** → loads with defaults for missing keys and ignores unknown ones. (Task 2 test `decodesOldAndUnknownKeys`.)
4. **Custom font or wallpaper file that is invalid or later deleted** → falls back to the default font / no wallpaper with a note, never crashes. (Task 9 test `missingCustomFontFallsBack`.)
5. **Very long app labels and custom labels** → ellipsized in dock, index and menus, never overlapping. (Task 6/7 manual device check, listed in their verify steps.)

---

### Task 1: Project scaffold, fonts and CI

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `gradle/wrapper/*`, `gradlew`, `gradlew.bat`, `.gitignore`
- Create: `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/{strings,themes}.xml`
- Create: `app/src/main/res/font/*.ttf` (7 families), `app/src/main/java/dev/tachyon/sentinel/MainActivity.kt`
- Create: `.github/workflows/build.yml`
- Test: `app/src/test/java/dev/tachyon/sentinel/SmokeTest.kt`

**Interfaces:**
- Produces: `MainActivity` (HOME launcher activity), Gradle modules, CI that runs `testDebugUnitTest` and `assembleDebug` and uploads `app-debug.apk` as artifact `sentinel-debug`.

- [ ] **Step 1:** `git checkout -b v0.1`; generate the wrapper locally with `gradle wrapper` (works offline from `/opt/gradle`).
- [ ] **Step 2:** Pin the latest stable AGP, Kotlin, Compose BOM, DataStore, kotlinx.serialization in `libs.versions.toml`. `app`: `namespace`/`applicationId = "dev.tachyon.sentinel"`, minSdk 31, compile/target Android 17, Compose on, `kotlinOptions.jvmTarget = 17`.
- [ ] **Step 3:** Manifest: `<queries>` MAIN/LAUNCHER intent; `MainActivity` exported, `launchMode="singleTask"`, `stateNotNeeded`, `excludeFromRecents`, `screenOrientation="portrait"`, intent filter MAIN + HOME + DEFAULT + LAUNCHER; app label "Sentinel". Theme `Theme.Sentinel`: no action bar, `windowShowWallpaper=true`, transparent window background.
- [ ] **Step 4:** Fonts: download the 7 TTFs (regular + the weights used: Orbitron 500, Chakra Petch 500, Rajdhani 600, Inter 400/500, JetBrains Mono 400/500) from `https://github.com/google/fonts` into `res/font/` with snake_case names; add `OFL.txt` per family under `app/src/main/assets/licenses/`.
- [ ] **Step 5:** `MainActivity`: `enableEdgeToEdge()`, `setContent { Box(Modifier.fillMaxSize().background(Color(0xFF050505))) { Text("SENTINEL", color = Color(0xFFE8E8E8)) } }`; Back on this activity is consumed (`onBackPressedDispatcher` callback that does nothing).
- [ ] **Step 6:** `SmokeTest.packageNameIsSentinel()` asserts `BuildConfig.APPLICATION_ID == "dev.tachyon.sentinel"`.
- [ ] **Step 7:** `build.yml`: on push to any branch and PRs; `ubuntu-latest`, `actions/setup-java@v4` (temurin 17), `android-actions/setup-android@v3`, `./gradlew testDebugUnitTest assembleDebug`, `actions/upload-artifact@v4` name `sentinel-debug` path `app/build/outputs/apk/debug/app-debug.apk`.
- [ ] **Step 8:** Commit `chore: scaffold app, fonts and CI`, push, run the CI check from Global Constraints → `completed success`.

### Task 2: Settings model and store

**Files:**
- Create: `app/src/main/java/dev/tachyon/sentinel/data/Settings.kt`, `data/SettingsStore.kt`
- Test: `app/src/test/java/dev/tachyon/sentinel/data/SettingsTest.kt`

**Interfaces:**
- Produces:
  - Enums: `Face { ORBIT, DIAL, BLOCK, MIN, RADAR, TAPE, ARCS }`, `BlockLayout { STACK, ROW }`, `DateFmt { DMY, ISO, OFF }`, `Theme { DARK, LIGHT, AUTO }`, `AutoBy { SYSTEM, SCHEDULE }`, `Backdrop { DOTS, LINES, OFF }`, `Wallpaper { NONE, NEBULA, SCAN, RINGS, CUSTOM }`, `Readout { PWR, NOTIF, NET, STEPS, WX, STOR, ALARM, NEXT }`, `DockLabel { BOTH, ICON, NAME }`, `Action { INDEX, SIGNALS, LOCK, QUICK, FULL, NONE }`, `Sort { AZ, ZA, USAGE, CUSTOM }`, `Fx { FULL, FAST, OFF }`, `FontId { MICHROMA, ORBITRON, CHAKRA, RAJDHANI, SHARE, INTER, JET, SYSTEM, CUSTOM }`.
  - `@Serializable data class Settings` with these defaults (the mockup's): `face=ORBIT, block=STACK, h24=true, secs=false, date=DMY, motion=true, theme=DARK, autoBy=SYSTEM, accent=0xFFE5322D, font=MICHROMA, body=SHARE, backdrop=DOTS, wallpaper=NONE, wpDim=0.4f, wpBlur=0, slots=listOf(PWR, NOTIF, NET), favs=emptyList<String>(), labels=emptyMap<String,String>(), hidden=emptyList<String>(), order=emptyList<String>(), showHeader=true, showHint=true, showSlots=true, dockLabel=BOTH, swipeUp=INDEX, swipeDown=SIGNALS, doubleTap=NONE, hold=QUICK, sort=AZ, favFilter=false, showPkg=true, autoFocus=false, enterLaunch=true, listHidden=false, hiddenSearch=true, fx=FULL, unitId="TACHY-01"`. App references are `AppEntry.key` strings (Task 3).
  - `class SettingsStore(context: Context) { val settings: Flow<Settings>; suspend fun update(change: (Settings) -> Settings) }` — one Preferences key `"settings"` holding JSON; `Json { ignoreUnknownKeys = true; encodeDefaults = false }`.
  - `fun decodeSettings(json: String?): Settings` and `fun encodeSettings(s: Settings): String` (pure, used by the store and tests).

- [ ] **Step 1:** Tests: `defaultsMatchMockup()` (spot-check face, accent, slots, unitId, fx); `roundTrip()` (encode → decode equals); `decodesOldAndUnknownKeys()` — `decodeSettings("""{"face":"TAPE","legacyThing":1}""")` gives `face == TAPE` and every other field default; `decodesNullAsDefaults()`; `corruptJsonFallsBackToDefaults()` — `decodeSettings("{oops")` returns `Settings()`.
- [ ] **Step 2:** Push, CI → test job fails (types missing).
- [ ] **Step 3:** Implement the files above. `decodeSettings` catches `SerializationException` → `Settings()`.
- [ ] **Step 4:** Push, CI → `completed success`.
- [ ] **Step 5:** Commit `feat: settings model and store`.

### Task 3: Apps repository and index logic

**Files:**
- Create: `data/AppEntry.kt`, `data/AppsRepository.kt`, `data/IndexLogic.kt`, `data/UsageStore.kt`
- Test: `app/src/test/java/dev/tachyon/sentinel/data/IndexLogicTest.kt`

**Interfaces:**
- Consumes: `Settings`, `Sort` (Task 2).
- Produces:
  - `data class AppEntry(val key: String, val pkg: String, val name: String, val userId: Int)`; `key = "$pkg/$activity#$userId"`.
  - `fun AppEntry.label(s: Settings): String` = `s.labels[key]?.takeIf { it.isNotBlank() } ?: name.uppercase()`.
  - `fun visibleApps(apps: List<AppEntry>, s: Settings, query: String, unlocked: Boolean, uses: Map<String, Int>): List<AppEntry>` — rules: hidden apps excluded unless `unlocked && (s.listHidden || (query.isNotBlank() && s.hiddenSearch))` (v0.1 passes `unlocked = true`; v0.3 adds the password); `s.favFilter` keeps only favorites; query matches label or name, case-insensitive; sort AZ/ZA by label, USAGE by `uses` desc then label, CUSTOM by index in `s.order` (missing ones last, A–Z).
  - `fun dockApps(apps: List<AppEntry>, s: Settings): List<AppEntry>` — `s.favs` order, existing and not hidden only, max 5.
  - `fun Settings.pruned(existing: Set<String>): Settings` — drops unknown keys from favs, hidden, order, labels.
  - `fun Settings.toggleFav(key: String): Settings` (no-op past 5), `fun List<String>.move(key: String, dir: Int): List<String>` (swap with neighbour, unchanged at the edges).
  - `class AppsRepository(context) { val apps: StateFlow<List<AppEntry>>; fun icon(key: String): ImageBitmap; fun launch(key: String, bounds: Rect?); fun openInfo(key: String); fun uninstall(key: String) }` — LauncherApps `getActivityList` for every profile, `LauncherApps.Callback` refresh, icons cached in an `LruCache`.
  - `class UsageStore(context) { val uses: Flow<Map<String, Int>>; suspend fun bump(key: String) }`.

- [ ] **Step 1:** Tests: `sortsAzZaUsageCustom()`; `queryMatchesLabelAndName()` (custom label "WORK MAIL" for Gmail found by "mail" and by "gmail"); `hiddenExcludedUnlessUnlockedAndAllowed()` (4 cases: locked+search, unlocked+listHidden, unlocked+search+hiddenSearch, unlocked+search+!hiddenSearch); `favFilterKeepsFavoritesOnly()`; `dockSkipsHiddenAndMissingAndCapsAtFive()`; `prunesMissingApps()` (favs/hidden/order/labels lose the uninstalled key); `workProfileAppsAreDistinct()` (same pkg, userId 0 and 10 → two entries, two keys); `toggleFavCapsAtFive()`; `moveSwapsNeighboursAndClampsAtEdges()`.
- [ ] **Step 2:** Push, CI → fails.
- [ ] **Step 3:** Implement. `AppsRepository` calls `settingsStore.update { it.pruned(keys) }` after each refresh.
- [ ] **Step 4:** Push, CI → success.
- [ ] **Step 5:** Commit `feat: app list, index filtering and sorting`.

### Task 4: Theme, accent and type

**Files:**
- Create: `ui/theme/Tokens.kt`, `ui/theme/Fonts.kt`, `ui/theme/HudTheme.kt`
- Test: `app/src/test/java/dev/tachyon/sentinel/ui/theme/ThemeTest.kt`

**Interfaces:**
- Consumes: `Settings`, `Theme`, `AutoBy`, `FontId`.
- Produces:
  - `data class Tokens(val bg: Color, val panel: Color, val fg: Color, val dim: Color, val mute: Color, val soft: Color, val ink: Color)`; `DarkTokens` = `#050505 #0A0A0A #E8E8E8 #9A9A9A #8F8F8F #CFCFCF ink=#FFFFFF`, `LightTokens` = `#ECEBE6 #E2E1DB #111111 #5A5A57 #62625F #2E2E2C ink=#111111` (ink used with alpha for lines).
  - `fun isLight(s: Settings, hour: Int, systemDark: Boolean): Boolean` — AUTO+SCHEDULE: light for 7 ≤ hour < 19.
  - `fun effectiveAccent(s: Settings, light: Boolean): Color` — white accent `#E8E8E8` becomes `#111111` in light.
  - `fun contrast(a: Color, b: Color): Double` (WCAG ratio).
  - `fun fontFamily(id: FontId, customFile: File?): FontFamily` — CUSTOM with missing/invalid file → Michroma for display, Share Tech Mono for text.
  - `@Composable fun HudTheme(s: Settings, content: @Composable () -> Unit)` providing `LocalTokens`, `LocalAccent`, `LocalDisplayFont`, `LocalTextFont`, `LocalMotion`.
- [ ] **Step 1:** Tests: `autoScheduleSwitchesAt7And19()`, `autoSystemFollowsDeviceSetting()`, `whiteAccentFlipsInLight()`, `contrastMatchesWcag()` (black/white = 21.0 ± 0.01; `#E5322D` on `#050505` ≥ 4.5), `presetPaletteIsReadable()` (dim/mute on bg and panel ≥ 4.5 in both themes).
- [ ] **Step 2:** Push, CI → fails. **Step 3:** Implement. **Step 4:** Push, CI → success.
- [ ] **Step 5:** Commit `feat: theme tokens, accent and fonts`.

### Task 5: Clock state and the seven faces

**Files:**
- Create: `ui/faces/ClockState.kt`, `ui/faces/Faces.kt` (dispatcher), `ui/faces/{Orbit,Dial,Block,Min,Radar,Tape,Arcs}Face.kt`
- Test: `app/src/test/java/dev/tachyon/sentinel/ui/faces/ClockStateTest.kt`

**Interfaces:**
- Consumes: `Settings`, `Face`, `BlockLayout`, `DateFmt`, theme locals (Task 4).
- Produces:
  - `data class ClockState(val hh: String, val mm: String, val ss: String, val ampm: String, val date: String?, val dateShort: String, val hourDeg: Float, val minDeg: Float, val secDeg: Float, val dayFraction: Float)`
  - `fun clockState(now: LocalDateTime, s: Settings): ClockState` — 12h shows 12 for 0/12; date `WED 09.12.2026` (DMY, uppercase English day) / `2026-12-09` (ISO) / null.
  - `fun tickerFlow(needsSeconds: () -> Boolean): Flow<LocalDateTime>` — emits every second or on each minute boundary.
  - `@Composable fun ClockFace(state: ClockState, s: Settings, onClick: () -> Unit)` 300.dp square; faces drawn with `Canvas` per the mockup geometry (Orbit rings r 147/133/117 on a 300 viewbox, tilted orbit ellipse −18°, Dial 60 ticks, Radar 4 s sweep, Tape 20 dp per minute, Arcs r 136/118/102). Rotations use `rememberInfiniteTransition` and stop when `LocalMotion` is false.
- [ ] **Step 1:** Tests: `formats24hAnd12h()` (00:05 → "12" "05" "AM"; 15:49 → "03" "49" "PM"), `dateFormats()`, `anglesAtThreeOClock()` (hourDeg 90, minDeg 0), `dayFractionAtNoon()` = 0.5.
- [ ] **Step 2:** Push, CI → fails. **Step 3:** Implement state + faces. **Step 4:** Push, CI → success.
- [ ] **Step 5:** Commit `feat: clock state and faces`.

### Task 6: Home screen, gestures and dock

**Files:**
- Create: `HudViewModel.kt`, `ui/home/{HomeScreen,Header,Readouts,Dock,Gestures}.kt`, `system/Readings.kt`, `ui/Backdrop.kt`
- Modify: `MainActivity.kt` (host `HudApp()` root composable)
- Test: `app/src/test/java/dev/tachyon/sentinel/ui/home/GesturesTest.kt`

**Interfaces:**
- Consumes: Tasks 2–5.
- Produces:
  - `enum class View { HOME, INDEX, SETTINGS, LAUNCH }`; `data class Overlays(val quick: QuickTab? = null, val menuKey: String? = null)`; `enum class QuickTab { CHRONO, VIEW, SLOTS, DOCK }`.
  - `class HudViewModel(app: Application) : AndroidViewModel(app)` exposing `val ui: StateFlow<UiState>` and intents `open(view)`, `openQuick(tab)`, `openMenu(key)`, `close()`, `update(change: (Settings) -> Settings)`, `launch(key)`.
  - `enum class Gesture { SWIPE_UP, SWIPE_DOWN, DOUBLE_TAP, HOLD }`; `fun actionFor(g: Gesture, s: Settings): Action` and `fun hintText(s: Settings): String` (e.g. `"↑ INDEX · ↓ SIGNALS · HOLD CFG"`, NONE entries left out). In v0.1 SIGNALS and LOCK map to no-ops with a toast "AVAILABLE IN v0.2/v0.3".
  - `fun readout(r: Readout, ctx: Context): String` — PWR (BatteryManager %), NET (Wi-Fi/5G/4G/OFF from NetworkCapabilities), STOR (StatFs used %), ALARM (`AlarmManager.nextAlarmClock` → HH:mm or "--"), NEXT (next event start from `CalendarContract.Instances` when READ_CALENDAR is granted, else "--"), NOTIF/STEPS/WX → "--" in v0.1.
- [ ] **Step 1:** Tests: `defaultGestures()` (SWIPE_UP→INDEX, HOLD→QUICK, DOUBLE_TAP→NONE), `customGestureMapping()`, `hintSkipsNone()`.
- [ ] **Step 2:** Push, CI → fails.
- [ ] **Step 3:** Implement. Home layout top→bottom as the mockup: header (hidden text keeps the settings button), hatch, clock, readouts, spacer, hint, ALL UNITS button, dock (`dockApps`, labels per `DockLabel`, ellipsized). Gestures via `pointerInput`: swipe ≥ 70 dp vertical, double-tap ≤ 320 ms on empty space, hold 550 ms on empty space. Backdrop dots/lines and wallpaper layers drawn behind (`ui/Backdrop.kt`; wallpaper content arrives in Task 9).
- [ ] **Step 4:** Push, CI → success. Install the `sentinel-debug` APK on the phone: set as default home, Home press shows it instantly, Back does nothing, swipe up opens the empty index placeholder, a 40-character custom label stays inside its dock tile.
- [ ] **Step 5:** Commit `feat: home screen, gestures and dock`.

### Task 7: Index, unit menu and launch FX

**Files:**
- Create: `ui/index/{IndexScreen,IndexRow}.kt`, `ui/sheets/UnitMenu.kt`, `ui/launch/LaunchFx.kt`
- Test: `app/src/androidTest/java/dev/tachyon/sentinel/IndexFlowTest.kt` (runs in CI on an emulator job added here: `reactivecircus/android-emulator-runner@v2`, API 34)

**Interfaces:**
- Consumes: `visibleApps`, `AppEntry.label`, `toggleFav`, `move`, `AppsRepository.launch/openInfo/uninstall`, `UsageStore.bump`.
- Produces: `@Composable fun IndexScreen(...)`, `@Composable fun UnitMenu(key: String, ...)`, `@Composable fun LaunchFx(name: String, pkg: String, fx: Fx, onDone: () -> Unit)`.
- [ ] **Step 1:** Compose UI tests with a fake app list: `searchThenEnterLaunchesFirstMatch()`, `holdOpensMenuAndRenameShowsEverywhere()`, `hideRemovesFromIndexAndDock()`, `customSortArrowsReorder()`.
- [ ] **Step 2:** Push, CI → fails.
- [ ] **Step 3:** Implement per mockup: QUERY field (auto-focus per setting, IME action Go = Enter), SHOW all/★ favorites, SORT 4 options, rows (number or ★, label, optional package, dot placeholder for v0.2), CUSTOM shows up/down 44 dp buttons, hidden footer. Hold 480 ms or long-press → UnitMenu: LABEL + RENAME (≤ 12, A–Z 0–9 space), + FAV/− FAV ("DOCK FULL // 5 FAVORITES MAX"), HIDE/UNHIDE, APP INFO, UNINSTALL. LaunchFx: start the activity immediately, overlay the CAUTION // EXECUTING sequence for 1.6 s / 0.6 s / none.
- [ ] **Step 4:** Push, CI (unit + emulator jobs) → success. On the phone: 200+ apps scroll without jank, long labels ellipsize.
- [ ] **Step 5:** Commit `feat: index, unit menu and launch fx`.

### Task 8: Quick config and system config

**Files:**
- Create: `ui/settings/{Option,Group,Section}.kt` (shared HUD controls), `ui/sheets/QuickConfig.kt`, `ui/settings/SystemConfig.kt`
- Test: `app/src/androidTest/java/dev/tachyon/sentinel/SettingsFlowTest.kt`

**Interfaces:**
- Consumes: `HudViewModel.update`, all Settings enums, `contrast`, `effectiveAccent`.
- Produces: `@Composable fun OptionGroup(label: String, options: List<Opt>, columns: Int)` with `data class Opt(val text: String, val selected: Boolean, val swatch: Color? = null, val font: FontFamily? = null, val onClick: () -> Unit)`; `QuickConfig(tab)`, `SystemConfig()`.
- [ ] **Step 1:** UI tests: `quickConfigSwitchesFaceLive()`, `customHexAppliesAndRejectsInvalid()` ("INVALID // USE #RRGGBB"), `lowContrastAccentShowsWarning()`, `dockTabReordersAndRemoves()`, `resetAllRestoresDefaults()`, `settingsSurviveRecreate()` (activity recreate keeps a changed face).
- [ ] **Step 2:** Push, CI → fails.
- [ ] **Step 3:** Implement with the mockup's labels and order. Quick config: tabs CHRONO / VIEW / SLOTS / DOCK + checkmark + "FULL SYSTEM CONFIG →". System config sections 01 DISPLAY (theme, auto follows, accent presets RED/WHITE/AMBER/CYAN/LIME `#E5322D #E8E8E8 #FFB020 #3AD6E0 #9BE15D` + CUSTOM picker/hex + contrast note, display/text typefaces previewed in their own font, custom font upload, motion), 02 CHRONO, 03 ATMOS (shown, disabled "v0.2"), 04 HOME, 05 READOUTS, 06 DOCK ("THESE APPS ARE YOUR FAVORITES"), 07 GESTURES, 08 INDEX, 09 HIDDEN UNITS (list hidden apps, tap to unhide, UNHIDE ALL; password gate comes in v0.3), 10 SIGNALS (disabled "v0.2"), 11 SYSTEM (launch FX), 12 WALLPAPER, 13 IDENTITY (unit id ≤ 14 chars, RESET ALL). Group headers: accent tick + label + hairline; 24 dp between groups.
- [ ] **Step 4:** Push, CI → success.
- [ ] **Step 5:** Commit `feat: quick and system config`.

### Task 9: Wallpaper, custom font and final device pass

**Files:**
- Create: `data/MediaFiles.kt`
- Modify: `ui/Backdrop.kt`, `ui/theme/Fonts.kt`
- Test: `app/src/test/java/dev/tachyon/sentinel/data/MediaFilesTest.kt`

**Interfaces:**
- Consumes: `fontFamily`, `Settings.wallpaper/wpDim/wpBlur/font/body`.
- Produces: `class MediaFiles(dir: File) { fun saveWallpaper(input: InputStream): File; fun saveFont(input: InputStream, name: String): File?; val wallpaper: File?; val font: File? }` — copies into `filesDir/media/`, replaces the previous file; `saveFont` validates with `Typeface.createFromFile` (null on failure).
- [ ] **Step 1:** Tests (Robolectric not needed: inject a validator lambda): `replacesPreviousWallpaper()`, `invalidFontIsRejected()`, `missingCustomFontFallsBack()` (`fontFamily(CUSTOM, File("gone.ttf"))` returns the default family).
- [ ] **Step 2:** Push, CI → fails. **Step 3:** Implement; pickers via `PickVisualMedia` (images) and `OpenDocument` (`font/ttf`, `font/otf`, `font/woff2`, `application/octet-stream`); patterns NEBULA/SCAN/RINGS drawn with `Brush`, dim overlay, blur via `Modifier.blur` (API 31+). **Step 4:** Push, CI → success.
- [ ] **Step 5:** Device pass on the Android 17 / One UI 9 phone: default home, One UI gesture navigation works with Sentinel as home, Back on home, rotation stays portrait, dark/light/auto, every face, custom accent, custom font survives reboot, wallpaper survives reboot, 200+ apps search speed, long labels. Note any failure as a fix task before tagging.
- [ ] **Step 6:** Commit `feat: wallpaper and custom font`, then tag `v0.1.0` on the branch. Show Ace the APK and the diff; open the PR to `main` only after he says so.
