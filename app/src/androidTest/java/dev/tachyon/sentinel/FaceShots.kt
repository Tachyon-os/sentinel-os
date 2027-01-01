package dev.tachyon.sentinel

import dev.tachyon.sentinel.data.WeatherLook
import dev.tachyon.sentinel.data.IndexStyle
import dev.tachyon.sentinel.data.SheetColor
import dev.tachyon.sentinel.data.NameSize
import dev.tachyon.sentinel.data.DeckLine
import dev.tachyon.sentinel.data.Unused
import dev.tachyon.sentinel.data.RowSize
import dev.tachyon.sentinel.data.IndexKnobs
import dev.tachyon.sentinel.ui.launch.BootSequence
import dev.tachyon.sentinel.ui.launch.WelcomeTour
import dev.tachyon.sentinel.ui.settings.Grants
import dev.tachyon.sentinel.system.Access
import dev.tachyon.sentinel.data.pin
import dev.tachyon.sentinel.data.Pin
import dev.tachyon.sentinel.data.Signal
import dev.tachyon.sentinel.ui.IconPack
import dev.tachyon.sentinel.data.Pic
import dev.tachyon.sentinel.data.Detail
import androidx.compose.foundation.layout.height
import dev.tachyon.sentinel.data.Theme
import dev.tachyon.sentinel.data.PanelStyle
import dev.tachyon.sentinel.data.Readout
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performClick
import dev.tachyon.sentinel.ui.settings.FontPicker
import androidx.compose.ui.test.performScrollToNode
import dev.tachyon.sentinel.data.WhatsNew
import dev.tachyon.sentinel.data.Wallpaper
import dev.tachyon.sentinel.data.ScreenFilter
import dev.tachyon.sentinel.ui.screenFilter
import dev.tachyon.sentinel.ui.Backdrop
import dev.tachyon.sentinel.ui.settings.WallpaperPicker
import dev.tachyon.sentinel.ui.settings.SystemConfig
import dev.tachyon.sentinel.ui.sheets.SignalsPanel
import dev.tachyon.sentinel.ui.sheets.UpdateCard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.platform.app.InstrumentationRegistry
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.BlockLayout
import dev.tachyon.sentinel.data.DateFmt
import dev.tachyon.sentinel.data.Face
import dev.tachyon.sentinel.data.FontId
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.WordsStyle
import dev.tachyon.sentinel.ui.faces.ClockFace
import dev.tachyon.sentinel.ui.faces.clockState
import dev.tachyon.sentinel.ui.index.IndexScreen
import dev.tachyon.sentinel.ui.theme.HudTheme
import dev.tachyon.sentinel.ui.theme.LocalTokens
import org.junit.Rule
import dev.tachyon.sentinel.data.PlayerLook
import dev.tachyon.sentinel.data.Track
import dev.tachyon.sentinel.data.VizStyle
import dev.tachyon.sentinel.ui.home.PlayerSheet
import dev.tachyon.sentinel.ui.settings.VisualizerPicker
import org.junit.Test
import java.io.File
import java.time.LocalDateTime

/**
 * Draws every face as it looks on the phone and saves the pictures with the test results (the CI run keeps them as
 * the "face-shots" artifact), so a face can be checked without a device. Doubles as a check that every face draws.
 */
class FaceShots {
    @get:Rule val rule = createComposeRule()

    private val base = Settings(font = FontId.CHAKRA)
    private val shots = Face.entries.map { it.name to base.copy(face = it) } + listOf(
        "BLOCK_ROW" to base.copy(face = Face.BLOCK, block = BlockLayout.ROW),
        "BLOCK_SECS" to base.copy(face = Face.BLOCK, secs = true),
        "BLOCK_ROW_SECS" to base.copy(face = Face.BLOCK, block = BlockLayout.ROW, secs = true),
        "BLOCK_MICHROMA" to Settings(face = Face.BLOCK, secs = true),
        "WORDS_POSTER" to base.copy(face = Face.WORDS, words = WordsStyle.POSTER),
        "WORDS_EXACT" to base.copy(face = Face.WORDS, words = WordsStyle.EXACT),
        "TAPE_SECS" to base.copy(face = Face.TAPE, secs = true),
        "ROLL_SECS" to base.copy(face = Face.ROLL, secs = true),
        "DIAL_SECS" to base.copy(face = Face.DIAL, secs = true),
        "TAPE_SECS_NO_DATE" to base.copy(face = Face.TAPE, secs = true, date = DateFmt.OFF),
        "BLOCK_SPACE_SECS_NO_DATE" to base.copy(face = Face.BLOCK, font = FontId.SPACE, secs = true, date = DateFmt.OFF),
        "BLOCK_PLEX_SECS_NO_DATE" to base.copy(face = Face.BLOCK, font = FontId.PLEX, secs = true, date = DateFmt.OFF),
        "WORDS_EXACT_NO_DATE" to base.copy(face = Face.WORDS, words = WordsStyle.EXACT, date = DateFmt.OFF),
    ) + Face.entries.map { "${it.name}_NO_DATE" to base.copy(face = it, date = DateFmt.OFF) }

    @Test fun everyFaceDraws() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        var s by mutableStateOf(base)
        rule.setContent {
            HudTheme(s, 12, null) {
                showIndex?.let { apps ->
                    Box(Modifier.size(392.dp, 760.dp).background(LocalTokens.current.bg).testTag("index")) { IndexScreen(apps, s, emptyMap(), { icon }, {}, {}, {}, {}) }
                } ?: Box(Modifier.width(392.dp).background(LocalTokens.current.bg).padding(24.dp).testTag("shot")) {
                    ClockFace(clockState(LocalDateTime.of(2026, 12, 11, 14, 42, 27), s), s, {})
                }
            }
        }
        val apps = listOf("Arena", "Bank", "Browser", "Calendar", "Camera", "Chat", "Clock", "Files", "Gallery", "Mail", "Maps", "Music", "Notes", "Phone", "Podcasts", "Weather")
            .map { AppEntry("pkg.${it.lowercase()}/.Main#0", "pkg.${it.lowercase()}", it, 0) }
        showIndex = apps
        rule.waitForIdle()
        save(dir, "screen_INDEX", "index")
        s = base.copy(indexIcons = true)
        rule.waitForIdle()
        save(dir, "screen_INDEX_ICONS", "index")
        // every style as it ships, then with ICONS ONLY and its own options turned
        val turned = IndexKnobs(rowSize = RowSize.COMPACT, letterHeads = true, classicCols = 5, byKind = true, rankNumbers = true, unused = Unused.FOLD,
            pins = 6, deckLine = DeckLine.NONE, twoColumns = false, columnsSize = NameSize.L, caps = false, greeting = true, mostUsed = 8, round = false,
            bandsSize = NameSize.S, sheet = SheetColor.ACCENT, alignRight = true, bandsIcons = true)
        for (style in IndexStyle.entries) for ((tag, look) in listOf("" to base, "_ICONS_ONLY" to base.copy(iconsOnly = true), "_TURNED" to base.copy(idx = turned))) {
            s = look.copy(matchIndex = false, indexStyle = style)
            rule.waitForIdle()
            save(dir, "index_${style.name}$tag", "index")
        }
        s = base
        showIndex = null
        for ((name, settings) in shots) {
            s = settings
            rule.waitForIdle()
            save(dir, "face_$name", "shot")
        }
    }

    @Test fun newScreensDraw() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        var screen by mutableStateOf("signals")
        val update = UpdateCard("1.1.0", "UPDATED TODAY 11:28", WhatsNew, {}, {})
        rule.setContent {
            HudTheme(base, 12, null) {
                Box(Modifier.size(392.dp, 760.dp).background(LocalTokens.current.bg).testTag("screen")) {
                    if (screen == "signals") SignalsPanel(emptyList(), emptyList(), base, { _, _ -> null }, {}, {}, {}, update = update)
                    else SystemConfig(base, emptyList(), {}, {})
                }
            }
        }
        save(dir, "screen_SIGNALS_UPDATE", "screen")
        screen = "settings"
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("creator"))
        rule.waitForIdle()
        save(dir, "screen_CREATOR", "screen")
    }

    @Test fun signalsAndTourDraw() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        val now = 10_000_000_000L
        fun sig(k: String, pkg: String, app: String, title: String, text: String, ago: Long) = Signal(k, pkg, 0, title, text, now - ago * 60_000, ongoing = false, summary = false, app = app)
        val list = listOf(sig("c1", "pkg.chat", "Chat", "Ana", "are we still on for tonight?", 2), sig("g1", "pkg.github", "GitHub", "sentinel-os", "CI passed on v1.2", 3),
            sig("c2", "pkg.chat", "Chat", "Ana", "bring the tripod, the light is great", 5), sig("a1", "pkg.agenda", "Agenda", "Standup in 10 min", "Room 2", 9),
            sig("c3", "pkg.chat", "Chat", "Leo", "sent a photo", 12), sig("p1", "pkg.parcel", "Parcel", "Out for delivery", "Arriving today, 14:00 to 18:00", 25),
            sig("m1", "pkg.mail", "Mail", "Ko-fi", "Someone bought you a coffee", 80))
        val pinned = base.copy(pins = listOf(list[5].pin(), Pin("w1", "pkg.weather", 0, "Rain from 16:00", "80% · take the long coat", now - 7_200_000, "Weather")))
        var screen by mutableStateOf("signals"); var style by mutableStateOf(PanelStyle.ORIGINAL); var light by mutableStateOf(false)
        val withCode = list + sig("b1", "pkg.bank", "Bank", "Bank", "Your login code is 482913", 1).copy(code = "482913")
        rule.setContent {
            val ss = base.copy(panelStyle = style, theme = if (light) Theme.LIGHT else base.theme)
            HudTheme(ss, 12, null) {
                Box(Modifier.size(392.dp, 760.dp).background(LocalTokens.current.bg).testTag("screen")) {
                    if (screen == "signals") SignalsPanel(if (style.triaged) withCode else list, emptyList(), pinned.copy(panelStyle = style, theme = ss.theme), { _, _ -> icon }, {}, {}, {}, now = now)
                    else WelcomeTour(base.copy(toured = false), Access(), Grants(), {}) {}
                }
            }
        }
        rule.waitForIdle()
        save(dir, "screen_SIGNALS_PINS", "screen")
        // TRIAGE, on the same signals, then light
        for (st in PanelStyle.entries.filter { it.triaged }) { style = st; rule.waitForIdle(); save(dir, "screen_SIGNALS_${st.name}", "screen") }
        style = PanelStyle.TRIAGE; light = true; rule.waitForIdle(); save(dir, "screen_SIGNALS_TRIAGE_LIGHT", "screen")
        style = PanelStyle.ORIGINAL; light = false
        screen = "tour"
        rule.waitForIdle()
        save(dir, "screen_TOUR", "screen")
        repeat(6) { rule.onNodeWithTag("tourNext").performClick() }
        rule.waitForIdle()
        save(dir, "screen_TOUR_SUPPORT", "screen")
    }

    // the start-up at three moments: sparks flying in, the mark solid, the unit online
    @Test fun bootDraws() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        rule.mainClock.autoAdvance = false
        rule.setContent {
            HudTheme(base, 12, null) { Box(Modifier.size(392.dp, 760.dp).background(LocalTokens.current.bg).testTag("screen")) { BootSequence("TACHY-01", 9) {} } }
        }
        for ((name, step) in listOf("900" to 900L, "1700" to 800L, "3000" to 1300L)) {
            rule.mainClock.advanceTimeBy(step)
            save(dir, "boot_$name", "screen")
        }
    }

    @Test fun settingsPagesDraw() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        var fonts by mutableStateOf(false)
        rule.setContent {
            HudTheme(base, 12, null) {
                Box(Modifier.size(392.dp, 820.dp).background(LocalTokens.current.bg).testTag("settings")) {
                    if (fonts) FontPicker(base, {}, {}, null) {} else SystemConfig(base, emptyList(), {}, {})
                }
            }
        }
        IconPack.keyline(InstrumentationRegistry.getInstrumentation().targetContext) // ICONS draws every style on its first frame
        for (title in listOf("DISPLAY", "PALETTE", "ICONS", "FILTERS", "READOUTS", "INDEX", "SEARCH", "SIGNALS", "IDENTITY")) {
            rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("section_$title"))
            rule.onNodeWithTag("section_$title").performClick()
            rule.waitForIdle()
            save(dir, "settings_$title", "settings")
            if (title == "PALETTE") {
                rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("palette_POIMANDRES"))
                rule.waitForIdle()
                save(dir, "settings_PALETTE_LIST", "settings")
            }
            rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("sectionBack"))
            rule.onNodeWithTag("sectionBack").performClick()
        }
        fonts = true
        rule.waitForIdle()
        save(dir, "settings_TYPEFACE", "settings")
    }

    @Test fun everyWallpaperPaints() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        var s by mutableStateOf(base)
        rule.setContent { HudTheme(s, 12, null) { Box(Modifier.size(196.dp, 424.dp).testTag("wall")) { Backdrop(s.copy(wpDim = 0f), null, 0) } } }
        for (w in Wallpaper.entries - Wallpaper.CUSTOM) {
            s = base.copy(wallpaper = w)
            rule.waitForIdle()
            save(dir, "wall_${w.name}", "wall")
        }
        // ACCENT on every wallpaper, on NOT YELLOW: the four new ones paint one part, the rest draw in it
        for (w in Wallpaper.entries - Wallpaper.CUSTOM - Wallpaper.NONE) {
            s = base.copy(wallpaper = w, wpAccent = true, palette = "NOT YELLOW", accent = 0xFFF3CE34)
            rule.waitForIdle()
            save(dir, "wall_${w.name}_ACCENT", "wall")
        }
    }

    @Test fun wallpaperPickerDraws() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        rule.setContent { HudTheme(base, 12, null) { Box(Modifier.size(392.dp, 820.dp).testTag("picker")) { WallpaperPicker(base.copy(wallpaper = Wallpaper.TOPO), {}, {}, null, null) {} } } }
        rule.waitForIdle()
        save(dir, "screen_WALLPAPERS", "picker")
    }

    @Test fun playerLooksDraw() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        val art = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888).also { android.graphics.Canvas(it).drawColor(0xFF6A3A2E.toInt()) }
        val track = Track("The Long Way Back Through the Static", "Mira K.", art, playing = true, app = "Mochy", duration = 344_000, position = 102_000, updatedAt = android.os.SystemClock.elapsedRealtime())
        var s by mutableStateOf(base.copy(viz = true, vizStyle = VizStyle.LEVEL))
        var picker by mutableStateOf(false); var video by mutableStateOf(false)
        val clip = Bitmap.createBitmap(320, 180, Bitmap.Config.ARGB_8888).apply { android.graphics.Canvas(this).drawColor(0xFF8A5A6A.toInt()) }
        val film = track.copy(title = "Sunset Drive Through the Hills", artist = "Channel Name", art = clip, app = "YouTube", duration = 634_000, position = 192_000)
        rule.mainClock.autoAdvance = false // the track plays forever, so the test moves the clock itself
        rule.setContent { HudTheme(s, 12, null) {
            if (picker) Box(Modifier.size(392.dp, 860.dp).background(LocalTokens.current.bg).testTag("looks")) { VisualizerPicker(s, {}, true, {}, {}) }
            else Box(Modifier.size(392.dp, 860.dp).background(LocalTokens.current.bg).testTag("player")) { PlayerSheet(if (video) film else track, video, {}, {}, {}, s) }
        } }
        for (look in PlayerLook.entries) { s = s.copy(playerLook = look); rule.mainClock.advanceTimeBy(800); save(dir, "player_${look.name}", "player") }
        video = true
        for (look in dev.tachyon.sentinel.data.VideoLook.entries) { s = s.copy(videoLook = look); rule.mainClock.advanceTimeBy(800); save(dir, "video_${look.name}", "player") }
        picker = true; rule.mainClock.advanceTimeBy(800); save(dir, "settings_PLAYER", "looks")
        rule.onNodeWithTag("looks_VIDEO").performClick(); rule.mainClock.advanceTimeBy(800); save(dir, "settings_VIDEO_PLAYER", "looks")
    }

    @Test fun readoutIconsDraw() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        var s by mutableStateOf(base)
        rule.setContent {
            HudTheme(s, 12, null) {
                androidx.compose.foundation.layout.Box(Modifier.testTag("readouts").width(360.dp).background(LocalTokens.current.bg).padding(24.dp)) {
                    dev.tachyon.sentinel.ui.home.Readouts(listOf(Readout.PWR, Readout.NOTIF, Readout.WX), mapOf(Readout.PWR to "76%", Readout.NOTIF to "01", Readout.WX to "28°"), true,
                        power = dev.tachyon.sentinel.ui.home.Power(76, false), icons = true, sky = "STORM")
                }
            }
        }
        for (theme in listOf(Theme.DARK, Theme.LIGHT)) { s = base.copy(theme = theme); rule.waitForIdle(); save(dir, "readouts_${theme.name}", "readouts") }
    }

    // every mapped icon in each of Solar's and Tabler's styles, one sheet per style
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    @Test fun solarAndTablerIconsDraw() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        val pack = IconPack.keyline(InstrumentationRegistry.getInstrumentation().targetContext)
        val styles = dev.tachyon.sentinel.data.UiIcons.entries.filter { it.folder.startsWith("solar") || it.folder.startsWith("tabler") }
        var style by mutableStateOf(styles.first())
        rule.setContent {
            HudTheme(base, 12, null) {
                androidx.compose.runtime.CompositionLocalProvider(dev.tachyon.sentinel.ui.LocalIconLook provides dev.tachyon.sentinel.ui.IconLook(style, pack = pack)) {
                    androidx.compose.foundation.layout.FlowRow(Modifier.testTag("iconSheet").width(360.dp).background(LocalTokens.current.bg).padding(16.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp)) {
                        dev.tachyon.sentinel.ui.keylineNames.keys.forEach { dev.tachyon.sentinel.ui.LineIcon(it, size = 26.dp, stroke = 2f) }
                    }
                }
            }
        }
        for (st in styles) { style = st; rule.waitForIdle(); save(dir, "icons_${st.name}", "iconSheet") }
    }

        @Test fun indexHeaderDraws() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        var s by mutableStateOf(base)
        val apps = listOf("Calculator", "Calendar", "Camera", "Discord", "Gmail", "Maps", "Spotify", "WhatsApp").map { AppEntry("pkg.${it.lowercase()}/.Main#0", "pkg.${it.lowercase()}", it, 0) }
        rule.setContent {
            HudTheme(s, 12, null) {
                androidx.compose.foundation.layout.Box(Modifier.testTag("index").width(360.dp).height(700.dp)) {
                    dev.tachyon.sentinel.ui.index.IndexScreen(apps, s, emptyMap(), { null }, {}, {}, {}, {})
                }
            }
        }
        for (bottom in listOf(false, true)) { s = base.copy(searchBottom = bottom, autoFocus = false); rule.waitForIdle(); save(dir, "index_${if (bottom) "BOTTOM" else "TOP"}", "index") }
    }

    @Test fun monthPeekDraws() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        var s by mutableStateOf(base)
        val today = java.time.LocalDate.of(2026, 12, 13)
        val plans = listOf(1 to "Standup", 4 to "Dentist", 4 to "Dinner", 6 to "Abu Dhabi GP", 9 to "Standup", 9 to "Lunch", 9 to "Groceries", 13 to "Ship v1.2", 13 to "Gym", 24 to "Christmas Eve", 31 to "New Year")
            .mapIndexed { i, (d, name) -> dev.tachyon.sentinel.data.CalEvent(today.withDayOfMonth(d), 0L + i, name, listOf("WORK", "LIFE", "F1")[i % 3], listOf(0xFF6FB6FF, 0xFFF2C14E, 0xFFFF5A60)[i % 3].toInt()) }
        rule.setContent {
            HudTheme(s, 12, null) {
                androidx.compose.foundation.layout.Box(Modifier.testTag("month").width(360.dp).height(780.dp)) {
                    dev.tachyon.sentinel.ui.home.MonthPeek(today, java.time.YearMonth.of(2026, 12), plans, {}, {}, {}) {}
                }
            }
        }
        for (theme in listOf(Theme.DARK, Theme.LIGHT)) { s = base.copy(theme = theme); rule.mainClock.advanceTimeBy(800); save(dir, "month_${theme.name}", "month") }
    }

    @Test fun briefingDraws() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        var s by mutableStateOf(base)
        val now = System.currentTimeMillis(); val h = java.time.LocalTime.now().let { it.hour + it.minute / 60f }
        val plans = listOf(Triple(3.3f, 1f, "Design review"), Triple(5.8f, 1f, "Lunch"), Triple(11.8f, 2f, "Gym"))
            .map { (at, long, name) -> dev.tachyon.sentinel.data.DayPlan(h + at, h + at + long, now + (at * 3_600_000).toLong(), name) }
        val wx = dev.tachyon.sentinel.data.Weather(24, "RAIN", 8, 27, 19, 80, hourRain = List(24) { listOf(10, 10, 15, 20, 25, 30, 55, 80, 85, 70, 45, 30, 20, 15, 10, 10)[(it - h.toInt() + 24) % 24 % 16] })
        val waiting = listOf("Chat" to 3, "GitHub" to 2, "Mail" to 2, "News" to 1, "Bank" to 1)
            .map { (app, n) -> dev.tachyon.sentinel.data.Signal(app, "pkg.$app", 0, "", "", 0, false, false, app = app, count = n) }
        rule.setContent {
            HudTheme(s, 12, null) {
                androidx.compose.foundation.layout.Box(Modifier.testTag("brief").width(360.dp).height(780.dp)) {
                    dev.tachyon.sentinel.ui.home.BriefingSheet(java.time.LocalDate.now(), "USER-01", plans, wx, dev.tachyon.sentinel.ui.home.Power(82, false, 845), waiting) {}
                }
            }
        }
        for (theme in listOf(Theme.DARK, Theme.LIGHT)) { s = base.copy(theme = theme); rule.mainClock.advanceTimeBy(1600); save(dir, "briefing_${theme.name}", "brief") }
    }

    @Test fun monthPageDraws() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        val today = java.time.LocalDate.of(2026, 12, 19)
        fun at(h: Int) = today.atTime(h, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val plans = listOf(dev.tachyon.sentinel.data.CalEvent(today, at(10), "Design review", "WORK", 0xFF6FB6FF.toInt(), end = at(12), place = "Studio, room 2"),
            dev.tachyon.sentinel.data.CalEvent(today, at(13), "Lunch with Ana", "FRIENDS", 0xFFC99BFF.toInt(), end = at(14), place = "Café Lisboa"),
            dev.tachyon.sentinel.data.CalEvent(today, at(19), "Gym", "GYM", 0xFFF2C14E.toInt(), end = at(20)),
            dev.tachyon.sentinel.data.CalEvent(today.plusDays(1), at(11), "Market", "HOME", 0xFF7AD37A.toInt()))
        rule.setContent { HudTheme(base, 12, null) { androidx.compose.foundation.layout.Box(Modifier.testTag("page").width(360.dp).height(760.dp)) {
            dev.tachyon.sentinel.ui.home.MonthPage(today, java.time.YearMonth.of(2026, 12), plans, {}, {}) {} } } }
        rule.mainClock.advanceTimeBy(800); save(dir, "month_page", "page")
    }

    @Test fun trayDockDraws() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        val apps = listOf("Mochy", "Duck", "Chat", "Camera", "Photos").map { AppEntry("pkg.${it.lowercase()}/.Main#0", "pkg.${it.lowercase()}", it, 0) }
        val s = base.copy(dockStyle = dev.tachyon.sentinel.data.DockStyle.TRAY, iconSize = dev.tachyon.sentinel.data.IconSize.XL, dockLabel = dev.tachyon.sentinel.data.DockLabel.ICON)
        rule.setContent { HudTheme(s, 12, null) { androidx.compose.foundation.layout.Box(Modifier.testTag("page").width(360.dp)) {
            dev.tachyon.sentinel.ui.home.DockPreview(apps, s) } } }
        rule.mainClock.advanceTimeBy(500); save(dir, "dock_tray", "page")
    }

    @Test fun readoutDetailsDraw() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        val temps = listOf(21, 20, 20, 19, 19, 19, 20, 22, 24, 25, 27, 28, 29, 29, 28, 27, 26, 25, 24, 23, 22, 22, 21, 21)
        val rain = listOf(10, 10, 5, 0, 0, 0, 0, 5, 10, 20, 40, 70, 100, 100, 90, 60, 40, 20, 10, 10, 5, 5, 5, 0)
        val samples = listOf(
            Detail("PWR", "76%", lines = "ON BATTERY" to "~9H 40M LEFT", caption = "LAST 3 HOURS", pic = Pic.Cells(76, listOf(.92f, .9f, .88f, .85f, .82f, .8f, .78f, .76f)), tiles = listOf("TIME LEFT" to "~9H 40M", "TEMPERATURE" to "31.2°C", "VOLTAGE" to "4.02 V", "HEALTH" to "GOOD")),
            Detail("NET", "4.2 M/S", lines = "WIFI" to "PEAK 9.8 M/S", caption = "LAST MINUTE", pic = Pic.Trace(listOf(.1f, .3f, .2f, .5f, .7f, .4f, 1f, .6f, .4f, .5f)), tiles = listOf("CONNECTION" to "WIFI", "PEAK" to "9.8 M/S")),
            Detail("STOR", "41 GB", "FREE", "OF 128 GB" to "68% USED", "STORAGE", Pic.Ring(.68f, "87 GB", "41 GB"), listOf("USED" to "87 GB", "TOTAL" to "128 GB")),
            Detail("DATA", "6.4 GB", lines = "MOBILE · DECEMBER" to "LIMIT 10 GB", caption = "EACH DAY THIS MONTH", pic = Pic.Days(listOf(.3f, .5f, .2f, .6f, .4f, .8f, .3f, .2f, .5f, .7f, .4f, .3f, 1f), 31, .64f), tiles = listOf("TODAY" to "420 MB", "THIS MONTH" to "6.4 GB")),
            Detail("SUN", "18:47", lines = "NEXT · SUNSET" to "6H 27M AWAY", caption = "SUNRISE TO SUNSET", pic = Pic.Arc(.52f, "05:21", "18:47"), tiles = listOf("SUNRISE" to "05:21", "SUNSET" to "18:47")),
            Detail("TRIP", "243", "DAYS", "UNTIL 13.08.2027" to "34 WEEKS", "TODAY TO THE DATE", Pic.Countdown(listOf("DEC", "FEB", "APR", "JUN", "AUG"), "13.08"), listOf("DATE" to "13.08.2027", "WEEKS" to "34")),
            Detail("NEXT", "16:30", lines = "DENTIST" to "IN 4H 10M", caption = "TODAY", pic = Pic.Agenda(listOf(Triple(9f, 10f, "STANDUP"), Triple(16.5f, 17.5f, "DENTIST"), Triple(19f, 20.5f, "GYM")), 1, 12.3f), tiles = listOf("EVENT" to "DENTIST", "AT" to "16:30")),
            Detail("WX", "28°", lines = "STORM" to "H29 · L19", caption = "TODAY · TEMPERATURE AND RAIN", pic = Pic.Day(temps.map { (it - 19) / 10f }, rain.map { it / 100f }, 12), tiles = listOf("PLACE" to "LOCAL", "RAIN" to "100%")),
            Detail("NOTIF", "04", lines = "SIGNALS" to "FROM 3 APPS", caption = "BY APP", pic = Pic.Bars(listOf("WHATSAPP" to 2, "GMAIL" to 1, "SENTINEL" to 1)), tiles = listOf("SIGNALS" to "4", "APPS" to "3")),
            Detail("ALARM", "06:30", lines = "TOMORROW" to "IN 18H 09M", caption = "NOW TO THE ALARM", pic = Pic.Until(18.15f, "12:20", "06:30"), tiles = listOf("IN" to "18H 09M", "APP" to "CLOCK")),
            Detail("STEPS", "6,214", lines = "62% OF 10,000" to "~4.7 KM", caption = "EACH HOUR TODAY", pic = Pic.Hours(listOf(0f, 0f, 0f, 0f, 0f, 0f, .1f, .5f, 1f, .3f, .2f, .4f, .6f) + List(11) { 0f }, 12, .62f), tiles = listOf("GOAL" to "10,000", "LEFT" to "3,786")),
            Detail("HDG", "274°", lines = "W" to "HOLD THE PHONE FLAT", caption = "COMPASS", pic = Pic.Compass(274f), tiles = listOf("HEADING" to "274°", "POINTS" to "W")),
        )
        var d by mutableStateOf(samples.first())
        rule.mainClock.autoAdvance = false
        rule.setContent { HudTheme(base, 12, null) { androidx.compose.foundation.layout.Box(Modifier.testTag("detail").width(360.dp).height(780.dp)) { dev.tachyon.sentinel.ui.home.ReadoutDetails(d) {} } } }
        for (x in samples) { d = x; rule.mainClock.advanceTimeBy(1600); save(dir, "detail_${x.title}", "detail") }
    }

    // a stand-in app icon: a filled circle, so the icon frames show something
    // each filter over a wallpaper and some text: the shader must compile on a real phone, and the picture shows the look
    @Test fun filmFilterDraws() = filterDraws(ScreenFilter.FILM)
    @Test fun cineFilterDraws() = filterDraws(ScreenFilter.CINE)
    @Test fun crtFilterDraws() = filterDraws(ScreenFilter.CRT)

    // a filter turned off and on again must leave the wallpaper drawn: a painted one, a blurred one and a plain pattern
    @Test fun theWallpaperOutlivesTheFilterGoingOff() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        val plain = Wallpaper.entries.first { it !in dev.tachyon.sentinel.ui.PaintedWallpapers && it != Wallpaper.NONE && it != Wallpaper.CUSTOM }
        val walls = listOf(base.copy(wallpaper = Wallpaper.BEACON), base.copy(wallpaper = Wallpaper.BEACON, wpBlur = 8), base.copy(wallpaper = plain))
        var f by mutableStateOf(ScreenFilter.FILM)
        rule.setContent {
            HudTheme(base, 12, null) {
                androidx.compose.foundation.layout.Row(Modifier.testTag("walls")) {
                    for (s in walls) Box(Modifier.size(120.dp, 260.dp).screenFilter(f, 1f)) { Backdrop(s.copy(wpDim = 0f), null, 0) }
                }
            }
        }
        for ((i, step) in listOf(ScreenFilter.FILM, ScreenFilter.NONE, ScreenFilter.FILM, ScreenFilter.NONE).withIndex()) {
            f = step; rule.waitForIdle(); save(dir, "walls_${i}_${step.name}", "walls")
        }
    }

    // which painted wallpaper survives FILM: plain, with ACCENT, with a clock over it, and without the filter
    @Test fun paintedWallpaperUnderFilm() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        val b = base.copy(wallpaper = Wallpaper.BEACON, wpDim = 0f)
        rule.setContent {
            HudTheme(base, 12, null) {
                androidx.compose.foundation.layout.Row(Modifier.testTag("film4")) {
                    Box(Modifier.size(100.dp, 220.dp).screenFilter(ScreenFilter.FILM, 1f)) { Backdrop(b, null, 0) }
                    Box(Modifier.size(100.dp, 220.dp).screenFilter(ScreenFilter.FILM, 1f)) { Backdrop(b.copy(wpAccent = true), null, 0) }
                    Box(Modifier.size(100.dp, 220.dp).screenFilter(ScreenFilter.FILM, 1f)) { Backdrop(b, null, 0); ClockFace(clockState(LocalDateTime.of(2026, 12, 11, 14, 42, 27), b), b, {}) }
                    Box(Modifier.size(100.dp, 220.dp)) { Backdrop(b, null, 0) }
                }
            }
        }
        rule.waitForIdle(); save(dir, "film4_now", "film4")
        Thread.sleep(1500); rule.waitForIdle(); save(dir, "film4_later", "film4")
    }

    // the battery's moments, each part way through and settled
    @Test fun batteryMomentsDraw() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        rule.mainClock.autoAdvance = false
        var m by mutableStateOf(dev.tachyon.sentinel.ui.launch.BatteryMoment.SAVER)
        rule.setContent { HudTheme(base.copy(twoAccents = true), 12, null) { Box(Modifier.size(360.dp, 640.dp).testTag("battery")) {
            androidx.compose.runtime.key(m) { dev.tachyon.sentinel.ui.launch.BatteryScene(m, if (m == dev.tachyon.sentinel.ui.launch.BatteryMoment.CHARGING) 50 else 18, 72) {} } } } }
        for (moment in dev.tachyon.sentinel.ui.launch.BatteryMoment.entries) {
            m = moment; rule.mainClock.advanceTimeBy(1200); save(dir, "battery_${moment.name}_mid", "battery")
            rule.mainClock.advanceTimeBy(1900); save(dir, "battery_${moment.name}_end", "battery")
        }
    }

    private fun filterDraws(f: ScreenFilter) {
        android.graphics.RuntimeShader(dev.tachyon.sentinel.ui.RECIPE)
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        val s = base.copy(wallpaper = Wallpaper.BEACON, wpAccent = true)
        rule.setContent {
            HudTheme(s, 12, null) {
                Box(Modifier.size(196.dp, 424.dp).testTag("filter").screenFilter(f, 1f)) {
                    Backdrop(s.copy(wpDim = 0f), null, 0)
                    ClockFace(clockState(LocalDateTime.of(2026, 12, 11, 14, 42, 27), s), s, {})
                }
            }
        }
        rule.waitForIdle()
        save(dir, "filter_${f.name}", "filter")
    }

    private val icon = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).also {
        android.graphics.Canvas(it).drawCircle(48f, 48f, 36f, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF3DDC84.toInt() })
    }.asImageBitmap()

    private var showIndex by mutableStateOf<List<AppEntry>?>(null)

    @Test fun everyWeatherLookDraws() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        val now = System.currentTimeMillis()
        fun sky(cond: String) = dev.tachyon.sentinel.system.Atmos(
            dev.tachyon.sentinel.data.Weather(21, cond, 14, 24, 16, 60, now - 3_600_000, now + 3_600_000, List(12) { now + it * 900_000L to it * 8 },
                List(24) { 16 + (8 * (1 + kotlin.math.cos((it - 15) / 24.0 * 2 * Math.PI)) / 2).toInt() }, List(24) { if (it in 13..19) 70 else 10 }, uv = 4,
                days = List(7) { dev.tachyon.sentinel.data.Day(15 + it % 3, 24 - it % 2, it * 10, cond) }, feels = 20, humidity = 70, windFrom = 200), "HALCYON 9", air = null)
        var s by mutableStateOf(base); var atmos by mutableStateOf(sky("RAIN"))
        rule.setContent { HudTheme(s, 12, null) { Box(Modifier.size(392.dp, 820.dp).testTag("wx")) { dev.tachyon.sentinel.ui.home.WeatherPage(atmos, s, {}, {}, {}) } } }
        val looks = WeatherLook.entries.drop(2)
        for ((look, cond) in looks.zip(listOf("CLEAR", "RAIN", "SNOW", "CLOUDY", "STORM", "FOG", "CLEAR"))) {
            atmos = sky(cond); s = base.copy(weatherLook = look)
            rule.waitForIdle(); save(dir, "wx_${look.name}_$cond", "wx")
            s = base.copy(weatherLook = look, theme = dev.tachyon.sentinel.data.Theme.LIGHT, palette = "NORD")
            rule.waitForIdle(); save(dir, "wx_${look.name}_${cond}_NORD_LIGHT", "wx")
        }
    }

    @Test fun splitHomeDraws() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        val apps = listOf("Camera", "Chat", "Clock", "Maps", "Music", "Phone").map { AppEntry("pkg.${it.lowercase()}/.Main#0", "pkg.${it.lowercase()}", it, 0) }
        val split = base.copy(homeStyle = dev.tachyon.sentinel.data.HomeStyle.SPLIT)
        var s by mutableStateOf(split)
        rule.setContent {
            HudTheme(s, 12, null) {
                Box(Modifier.size(392.dp, 820.dp).background(LocalTokens.current.bg).testTag("split")) { dev.tachyon.sentinel.ui.home.StyledHome(dev.tachyon.sentinel.ui.home.previewKit(s, apps) { null }) }
            }
        }
        for (face in dev.tachyon.sentinel.data.facesFor(dev.tachyon.sentinel.data.HomeStyle.SPLIT)) {
            s = split.copy(homeFaces = mapOf(dev.tachyon.sentinel.data.HomeStyle.SPLIT to face))
            rule.mainClock.advanceTimeBy(2500)
            rule.waitForIdle()
            save(dir, "split_${face.name}", "split")
        }
        s = split.copy(theme = Theme.LIGHT, palette = "NORD")
        rule.mainClock.advanceTimeBy(2500)
        rule.waitForIdle()
        save(dir, "split_FLAP_NORD_LIGHT", "split")
    }

    @Test fun flapTurnsCleanly() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        var d by mutableStateOf('5')
        rule.setContent { HudTheme(base, 12, null) { Box(Modifier.background(LocalTokens.current.bg).padding(8.dp).testTag("flap")) { dev.tachyon.sentinel.ui.home.Flap(d, 62.dp, 96.dp, 76.sp, 0) } } }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        d = '6'
        // every frame of one flip, to check it never shows the new digit before turning
        repeat(40) { i -> rule.mainClock.advanceTimeBy(16); save(dir, "flap_%02d".format(i), "flap") }
        rule.mainClock.autoAdvance = true
    }

    private fun save(dir: File, name: String, tag: String) {
        val image = rule.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
