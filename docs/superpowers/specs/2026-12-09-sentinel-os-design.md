# Sentinel OS — design

Date: 2026-12-09
Visual source of truth: the interactive mockup "HUD Launcher Concept" (claude.ai artifact `BwCrCqXRUPwLdATBavLLqG`). Every screen, label and option below exists there; when this doc and the mockup disagree on looks, the mockup wins.

## 1. Intent

Sentinel OS is an Android home screen (a launcher) with a monochrome sci-fi HUD look: thin white lines on near-black, technical microtext, orbital rings, crosshairs, one red accent reserved for alerts. Reference mood: motion-graphics HUDs ("CAUTION" kinetic type, "RESEARCH" panels, the "Pulsar" orbital diagram).

It is Ace's own launcher, built to be installed and used on his phone, and deeply customizable without losing the look.

### Goals
- Feel like the mockup: same layout, type, motion and interactions.
- Fast enough for daily use: home appears instantly on Home press, index search has no lag with 200+ apps.
- Everything in settings applies live and survives restarts.
- Readable for anyone: full app names, no forced abbreviations.

### Non-goals (for now)
- Home-screen widgets (AppWidgetHost) — later phase.
- Icon packs, multiple home pages, folders.
- Tablet / landscape layouts (portrait phone only).
- Play Store release work (signing, listing, privacy policy) — later.

### Anti-goals (failure even if it "works")
- Generic Material look leaking in (default ripples, rounded cards, purple tints, emoji).
- Motion that drains battery or replays the full boot animation on every Home press.
- Any setting that can lock the user out of settings (the settings button always stays).
- Hidden apps reachable without the password.

## 2. Constraints

- Kotlin, Jetpack Compose, single Activity. `minSdk 31` (Android 12), `targetSdk`/`compileSdk` = Android 17's SDK. Primary device: Samsung on Android 17 / One UI 9.
- Edge-to-edge and predictive back are mandatory on current Android: draw behind system bars with insets, and Back on home must not finish the activity.
- Samsung specifics to verify on device: gesture navigation with a third-party default home, and battery optimization killing the notification listener (prompt to exclude Sentinel from "sleeping apps").
- Portrait, edge-to-edge; system bars can be shown or hidden by a setting.
- No network except weather. No analytics.
- Fonts bundled (all OFL): Michroma, Orbitron, Chakra Petch, Rajdhani, Inter, JetBrains Mono, Share Tech Mono.
- Code style: compact, readable, human-looking; simplify whenever behavior stays the same.
- Git: no Claude attribution in commits or PRs; no PR opened or merged without Ace's explicit go-ahead.

## 3. Approaches considered

| | Approach | Trade-off | Verdict |
|---|---|---|---|
| A | Kotlin + Jetpack Compose from scratch | Everything built by us; widgets later. Compose maps 1:1 onto the mockup's rings, arcs, sheets and transitions; launcher APIs are native. | **Picked** |
| B | Fork Lawnchair (Launcher3) | Widgets, icon packs, edge cases for free, but a large grid-of-icons codebase we'd fight to get the HUD layout. | Rejected |
| C | Flutter | Fast UI, but every launcher API needs a platform channel; extra layer for an Android-only app. | Rejected |

## 4. Architecture

```
app/
  MainActivity            HOME + LAUNCHER intent filters, singleTask, hosts Compose
  HudApp                  Application: creates repositories once (manual DI, no Hilt)
  data/
    Settings.kt           one @Serializable data class = every option in the mockup
    SettingsStore.kt      DataStore<Preferences> holding Settings as JSON, exposes Flow<Settings>
    AppsRepository.kt     LauncherApps list + callbacks (install/remove/update), labels, icons
    UsageStore.kt         launch counts for the USAGE sort
  system/
    SignalsListener.kt    NotificationListenerService: per-package counts + list for SIGNALS
    MediaWatcher.kt       MediaSessionManager.getActiveSessions → title, artist, art, position, controls
    Weather.kt            Open-Meteo client (no API key), cached 30 min
    LockService.kt        AccessibilityService: GLOBAL_ACTION_LOCK_SCREEN for double-tap
    Secrets.kt            hidden-apps password: PBKDF2-HMAC-SHA256 + random salt
  ui/
    theme/                tokens (bg, panel, fg, dim, mute, soft, ink), accent, fonts, light/dark/auto
    home/                 HomeScreen, header, readouts, dock, media bar, gestures, hint line
    faces/                Orbit, Dial, Block (stacked/horizontal), Min, Radar, Tape, Arcs, MediaFace
    index/                IndexScreen: search, SHOW filter, SORT, custom order, rows, hidden footer
    sheets/               QuickConfig (CHRONO / VIEW / SLOTS / DOCK), UnitMenu (hold menu), Signals, MediaExpanded
    settings/             SystemConfig page, sections 01–13, password gate
    launch/               launch FX screen (FULL / FAST / OFF)
  HudViewModel            combines settings + apps + signals + media + weather into one UiState
```

- One `HudViewModel` with a `StateFlow<UiState>`; UI is a pure function of it. Settings changes go through `update { it.copy(...) }` on the store.
- Navigation is state, not a nav library: `view = HOME | INDEX | SETTINGS | LAUNCH | LOCK`, plus overlay flags (quick config tab, unit menu, signals, expanded media). Back closes the top overlay, then returns to HOME; Back on HOME does nothing.
- Clock: one ticker flow (1 s, or 1 min when seconds are off and no face needs seconds), stopped when the activity is not resumed.

## 5. Screens and behavior (mirror the mockup)

### Home
- Header: `UNIT // <unit id>`, `SEC_HOME RCN.002`, `T+ss`, blinking LIVE square, settings button (always visible). Header text can be hidden.
- Clock face (tap → quick config): ORBIT, DIAL, BLOCK (STACKED / HORIZONTAL), MIN, RADAR, TAPE, ARCS. Options: 24H/12H, seconds, date D.M.Y / ISO / off, motion on/off.
- Weather: OFF / LINE (under clock) / PANEL (ATMOS box under readouts); °C·km/h or °F·mph.
- Readouts: 3 slots, each one of PWR, NOTIF, NET, STEPS, WX, STOR, ALARM, NEXT. NOTIF turns accent when > 0.
- Gesture hint line (built from the current gesture settings), ALL UNITS button, media bar, dock.
- Dock: the favorites (1–5, ordered), hidden apps excluded; labels BOTH / ICON / NAME; red dot when the app has notifications.
- Gestures (configurable): swipe up, swipe down, double-tap, hold on empty space → INDEX / SIGNALS / LOCK / QUICK CFG / FULL CFG / NONE.

### Media
- Placement: OFF / DOCK BAR / CLOCK TAB (CHRONO | MEDIA tabs, optional auto-switch on play).
- Shows while a media session is playing or paused; dismiss hides it until playback restarts.
- Tap → expanded sheet: album art (from `MediaMetadata` art), or for video sessions the session's artwork as preview; progress, prev / play-pause / next, OPEN <APP>.
- PiP note: a launcher can't embed another app's video. "VIDEO IN PIP" means: when on, opening the video app and leaving it lets the app enter its own PiP window; in the expanded sheet we show artwork + a live-looking frame, never the real video.

### Index
- Search (optional auto-focus; Enter launches first match), SHOW all / favorites, SORT A–Z / Z–A / USAGE / CUSTOM (up/down arrows, order persisted).
- Rows: index number or ★ for favorites, label (custom or app name), package (toggle), notification dot.
- Hold (or long-press) a row or dock tile → unit menu: LABEL + RENAME (≤ 12 chars), + FAV / − FAV, HIDE / UNHIDE, APP INFO (system settings), UNINSTALL (system dialog).

### Hidden units
- Hiding never needs the password. Seeing or restoring hidden apps does: first visit sets a password (≥ 4 chars), later visits unlock. Leaving settings re-locks.
- While locked, hidden apps never appear in the index, search or dock.
- Unlocked: list of hidden apps (tap to unhide), UNHIDE ALL, FOUND BY SEARCH, LIST IN INDEX (dimmed / never), LOCK NOW.
- Optional later: biometric unlock via BiometricPrompt.

### Signals
- Swipe-down panel: notifications from the listener, app icon + name + preview (preview text can be hidden → "CONTENT HIDDEN"). Tap opens the app (the notification's content intent); CLEAR dismisses all.
- Badges on/off.

### Settings
- Quick config sheet (hold on home or tap clock): tabs CHRONO / VIEW (theme, wallpaper, media, weather, units) / SLOTS / DOCK (reorder, remove, add), link to full config.
- System config page, sections: 01 DISPLAY (theme dark/light/auto by system or 07–19 schedule, accent presets + custom picker + hex with contrast warning, display and text typefaces incl. SYSTEM and uploaded custom font), 02 CHRONO, 03 ATMOS, 04 HOME (media player, expand, PiP, header, hint, readouts, dock labels), 05 READOUTS, 06 DOCK, 07 GESTURES, 08 INDEX, 09 HIDDEN UNITS, 10 SIGNALS, 11 SYSTEM (launch FX, haptics, status bar), 12 WALLPAPER (none / nebula / scan / rings / custom image, dim, blur, dotted or lined backdrop), 13 IDENTITY (unit id, reset all).
- Custom image and font: picked with the system picker, copied into app storage so they survive restarts.

### Launch FX
- FULL (≈1.6 s CAUTION // EXECUTING sequence), FAST (≈0.6 s), OFF (start immediately). The app actually launches as the sequence starts; the sequence covers the transition.

## 6. Permissions and special access

| Feature | Needs | Without it |
|---|---|---|
| App list | `<queries>` MAIN/LAUNCHER, LauncherApps | — |
| Signals, NOTIF readout, dots, media player | Notification access (user grants in system settings) | features show an "ENABLE NOTIFICATION ACCESS" prompt |
| Double-tap lock | Accessibility service (user enables) | double-tap falls back to NONE with a prompt |
| Weather | Coarse location, or a manually typed city | weather shows "SET LOCATION" |
| STEPS readout | ACTIVITY_RECOGNITION + step sensor | slot shows "--" |

Each prompt is a HUD-styled card explaining why, then the system screen.

## 7. Phases and acceptance

**v0.1 — installable home**
- Set as default home; Home press shows it instantly; Back does nothing on home.
- All 7 faces + block layouts + time/date options; readouts with PWR, NET, STOR, ALARM, NEXT, WX placeholder.
- Dock + favorites, index (search, filter, sort incl. custom), unit menu (rename, fav, hide without lock, app info, uninstall).
- Quick config + system config for everything above, themes, accent (presets + custom), fonts (bundled + system + custom), wallpaper (patterns + custom image), identity, reset.
- Settings persist across process death; list updates live on install/uninstall.

**v0.2 — live data**
- Notification listener: signals panel, NOTIF readout, badges, previews toggle.
- Media sessions: dock bar, clock tab, expanded sheet with art and controls.
- Weather (Open-Meteo) line and panel, unit switch.

**v0.3 — control and polish**
- Configurable gestures incl. double-tap lock via accessibility.
- Hidden units behind the hashed password.
- Launch FX, haptics, status bar toggle, motion off respected everywhere, plus system "remove animations".

Each phase ends with: unit tests green, the mockup flows checked by hand on Ace's phone, and an APK Ace installs.

## 8. Testing

- Unit tests: settings serialization and migration, index filter/sort/hidden logic, password hashing/verify, gesture → action mapping, contrast check.
- Compose UI tests: open index, search + Enter launch, hold menu actions, quick config switches face, password gate.
- Manual on device each phase: performance with many apps, battery with motion on, light/dark/auto, TalkBack basics (every control has a label, touch targets ≥ 44 dp).

## 9. Calls I made (check these)

- `minSdk 31` (Android 12) so we skip pre-12 workarounds; target the newest SDK since the main phone runs Android 17. Portrait only.
- No DI framework, no navigation library, one ViewModel.
- Settings as one JSON blob in DataStore (simple, easy to export later).
- Weather from Open-Meteo (free, no key).
- "VIDEO IN PIP" interpreted as above (artwork in the launcher; real PiP stays in the video app).
- App name "Sentinel OS" (launcher label "Sentinel"), package `dev.tachyon.sentinel`, repo `Tachyon-os/sentinel-os`.

## 10. Left to the builder

- Exact Compose structure of each face (Canvas drawing vs composables).
- Icon rendering for the dock (monochrome tint of the app icon vs line icons for known apps, fallback glyph otherwise).
- Animation specs, matching the mockup's timings (rise 550 ms, sheet 400 ms, launch 1.6 s / 0.6 s).
- File layout inside packages, naming, and test framework details.
