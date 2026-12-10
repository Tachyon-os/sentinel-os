<div align="center">

# SENTINEL OS

**A HUD launcher for Android.** Monochrome by default, deeply customizable, and built to stay out of your way.

<img src="docs/screenshots/home-orbit.jpg" width="250" alt="Orbit face with the weather panel and colored dock icons">&nbsp;
<img src="docs/screenshots/home-mocha.jpg" width="250" alt="Orbit face on the Catppuccin palette with the weather line">&nbsp;
<img src="docs/screenshots/home-block.jpg" width="250" alt="Block face while charging, with the battery bar">

[**Download the latest APK**](https://github.com/Tachyon-os/sentinel-os/releases/download/latest/sentinel-os.apk)

Kotlin · Jetpack Compose · Android 12+

</div>

---

## Install

1. Download the APK above and open it. Allow installs from your browser or file manager if Android asks.
2. Open Sentinel and accept the prompt to make it your **home app**.
3. For notifications, music and double-tap lock, grant access from **Settings → 16 ACCESS**.

> [!NOTE]
> Android locks notification and accessibility access for apps installed from an APK. If a switch is greyed out,
> open **App info → ⋮ → Allow restricted settings**, then try again.

New builds install over the old one as updates and keep your settings. Only builds signed with the project's release key are published, so only those can update an installed copy.

## What it does

**Home**
- 13 clock faces: Orbit, Dial, Block, Min, Radar, Tape, Arcs, Words, Binary, Segment, Terminal, Matrix and Split
- Readouts under the clock: battery (with a charging bar), notifications, network type and live speed, storage, alarm, next event, weather
- Weather from [Open-Meteo](https://open-meteo.com) as a line or a panel, with a choice of forecast model and how much the major models agree
- A music player as a dock bar (classic, cover or slim) or a tab beside the clock, expanding to a full player, with a visualizer in six styles that follows the beat or the live sound
- Gestures for swipe up, swipe down, double tap and hold

**Apps**
- The INDEX: search, favorites, types (Social & News, Music & Video, Photos…), five sort orders and an A–Z strip
- Rename, hide, retype or uninstall any app from its hold menu
- A dock of up to five apps in three styles, with icon size, monochrome or color icons, icon packs and per-app icons

**Signals**
- Notifications in a panel that drops from the top, with red dots on apps that have something waiting

**Look**
- Dark, light, automatic, or Material You colors from your wallpaper
- Themed palettes: Catppuccin (all four flavors), Dracula, Nord, Gruvbox, Tokyo Night, Rosé Pine, Solarized, One Dark and Everforest, each with a light and a dark side
- 12 display and 7 text typefaces, or your own font file
- Built-in wallpapers or your own image, with dim, blur and an optional grid

Everything is in **System Config** (the sliders button, top right), with a search bar at the top. Hold the home screen for quick settings.

## Permissions

Sentinel asks only for what a feature needs, and only when you turn that feature on.

| Permission | Used for |
|---|---|
| Home app role | Being your launcher |
| Notification access | Signals panel, the NOTIF count, red dots and the music player |
| Device admin | Double-tap to lock, the way bank apps accept; it can only lock the screen, and Android asks for your PIN after each lock. Turn it off in ACCESS before uninstalling |
| Accessibility service | Double-tap to lock while keeping fingerprint unlock; it reads nothing on screen, but some bank apps refuse to open while it is on |
| Calendar | The NEXT readout |
| Approximate location | Weather where you are; not needed if you type a city |
| Phone state | Telling 5G from LTE in the NET readout |
| Microphone | The LIVE music visualizer; it reads the levels of what is playing and records nothing |
| Internet, network state | Weather and the NET readout |
| Request uninstall | The UNINSTALL button |

## Build

Requires JDK 17 and the Android SDK (compile SDK 36).

```sh
./gradlew assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # unit tests
./gradlew connectedDebugAndroidTest   # UI tests, on a device or emulator
```

Every push builds and tests on GitHub Actions, and the newest commit on the branch publishes the APK above.

## Project layout

```
app/src/main/java/dev/tachyon/sentinel
├── data/      settings, the app list, sorting and filtering, weather, media, icon packs
├── system/    Android services: notifications, screen lock, readouts, weather, sounds
└── ui/
    ├── home/      header, readouts, dock, music player, weather
    ├── faces/     the clock faces
    ├── index/     the app list and the A–Z strip
    ├── sheets/    hold menu, quick settings, signals, icon picker
    ├── settings/  System Config
    └── theme/     colors, palettes and fonts
```

## Credits

- Weather data by [Open-Meteo.com](https://open-meteo.com), licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)
- Typefaces under the SIL Open Font License: Michroma, Orbitron, Chakra Petch, Rajdhani, Audiowide, Oxanium, Tektur, Quantico, Major Mono Display, Share Tech Mono, Inter, JetBrains Mono, Space Mono, IBM Plex Mono and VT323. Their licenses ship in `app/src/main/assets/licenses`.

Made by [Tachyon](https://github.com/Tachyon-os).
