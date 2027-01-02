package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class IndexLogicTest {
    private fun app(name: String, user: Int = 0) = AppEntry("pkg.${name.lowercase()}/.Main#$user", "pkg.${name.lowercase()}", name, user)
    private val calc = app("Calculator"); private val gmail = app("Gmail"); private val maps = app("Maps"); private val phone = app("Phone")
    private val all = listOf(phone, maps, calc, gmail)
    private fun names(list: List<AppEntry>) = list.map { it.name }

    @Test fun sortsAzZaUsageCustom() {
        assertEquals(listOf("Calculator", "Gmail", "Maps", "Phone"), names(visibleApps(all, Settings(), "", true, emptyMap())))
        assertEquals(listOf("Phone", "Maps", "Gmail", "Calculator"), names(visibleApps(all, Settings(sort = Sort.ZA), "", true, emptyMap())))
        val uses = mapOf(maps.key to 5, phone.key to 2)
        assertEquals(listOf("Maps", "Phone", "Calculator", "Gmail"), names(visibleApps(all, Settings(sort = Sort.USAGE), "", true, uses)))
        val custom = Settings(sort = Sort.CUSTOM, order = listOf(phone.key, gmail.key))
        assertEquals(listOf("Phone", "Gmail", "Calculator", "Maps"), names(visibleApps(all, custom, "", true, emptyMap())))
    }

    @Test fun queryMatchesLabelAndName() {
        val s = Settings(labels = mapOf(gmail.key to "WORK MAIL"))
        assertEquals(listOf("Gmail"), names(visibleApps(all, s, "mail", true, emptyMap())))
        assertEquals(listOf("Gmail"), names(visibleApps(all, s, "GMAIL", true, emptyMap())))
        assertEquals("WORK MAIL", gmail.label(s))
        assertEquals("MAPS", maps.label(s))
    }

    @Test fun hiddenExcludedUnlessUnlockedAndAllowed() {
        val s = Settings(hidden = listOf(maps.key))
        assertEquals(emptyList(), names(visibleApps(all, s, "maps", false, emptyMap())))
        assertEquals(true, "Maps" in names(visibleApps(all, s.copy(listHidden = true), "", true, emptyMap())))
        assertEquals(listOf("Maps"), names(visibleApps(all, s, "maps", true, emptyMap())))
        assertEquals(emptyList(), names(visibleApps(all, s.copy(hiddenSearch = false), "maps", true, emptyMap())))
        assertEquals(false, "Maps" in names(visibleApps(all, s, "", true, emptyMap())))
    }

    @Test fun favFilterKeepsFavoritesOnly() {
        val s = Settings(favs = listOf(phone.key, calc.key), favFilter = true)
        assertEquals(listOf("Calculator", "Phone"), names(visibleApps(all, s, "", true, emptyMap())))
    }

    @Test fun dockSkipsHiddenAndMissingAndCapsAtFive() {
        val many = (1..7).map { app("App$it") }
        val s = Settings(favs = listOf("gone/.X#0", many[0].key) + many.drop(1).map { it.key }, hidden = listOf(many[1].key))
        assertEquals(listOf("App1", "App3", "App4", "App5", "App6"), names(dockApps(many, s)))
    }

    @Test fun prunesMissingApps() {
        val s = Settings(favs = listOf(maps.key, "gone/.X#0"), hidden = listOf("gone/.X#0"), order = listOf("gone/.X#0", phone.key),
            labels = mapOf("gone/.X#0" to "OLD", phone.key to "CALL"))
        val p = s.pruned(all.map { it.key }.toSet())
        assertEquals(listOf(maps.key), p.favs)
        assertEquals(listOf(phone.key), Settings(dock = listOf(phone.key, "gone/.X#0")).pruned(setOf(phone.key)).dock)
        assertEquals(emptyList(), p.hidden)
        assertEquals(listOf(phone.key), p.order)
        assertEquals(mapOf(phone.key to "CALL"), p.labels)
    }

    @Test fun workProfileAppsAreDistinct() {
        val personal = app("Gmail", 0); val work = app("Gmail", 10)
        assertNotEquals(personal.key, work.key)
        assertEquals(2, visibleApps(listOf(personal, work), Settings(), "", true, emptyMap()).size)
    }

    @Test fun filtersResetOnOpenUnlessRemembered() {
        val filtered = Settings(catFilter = AppCategory.GAMES, favFilter = true, sort = Sort.ZA)
        assertEquals(Settings(sort = Sort.ZA), filtered.freshIndex())
        assertEquals(filtered.copy(keepFilters = true), filtered.copy(keepFilters = true).freshIndex())
    }

    @Test fun alphabetJumpsToTheFirstAppOfEachLetter() {
        assertEquals(mapOf('#' to 0, 'A' to 1, 'C' to 3), letterIndex(listOf("99 TAXI", "AMAZON", "ALIEXPRESS", "CHROME")))
        assertEquals('#', letterOf("Ícone".drop(1).let { "_x" }))
        assertEquals('E', letterOf("éclair"))
    }

    @Test fun favoritesHaveNoCapButTheDockStopsAtFive() {
        val six = Settings(favs = (1..5).map { "k$it" }).toggleFav("k6")
        assertEquals((1..6).map { "k$it" }, six.favs)
        assertEquals((1..5).map { "k$it" }, six.dockKeys)
        assertEquals(emptyList(), Settings().toggleFav("a").dockKeys) // favoriting never adds to the dock
    }

    @Test fun removingFromTheDockKeepsTheFavorite() {
        val s = Settings(favs = listOf("a", "b")).toggleDock("a")
        assertEquals(listOf("a", "b"), s.favs)
        assertEquals(listOf("b"), s.dockKeys)
    }

    @Test fun unfavoritingLeavesTheDockAlone() {
        val s = Settings(favs = listOf("a", "b")).toggleFav("a")
        assertEquals(listOf("b"), s.favs)
        assertEquals(listOf("a", "b"), s.dockKeys)
    }

    @Test fun dockTakesAppsThatAreNotFavorites() {
        assertEquals(listOf("x"), Settings().toggleDock("x").dockKeys)
        assertEquals(emptyList(), Settings().toggleDock("x").favs)
        val full = Settings(dock = (1..5).map { "k$it" })
        assertEquals(full, full.toggleDock("k6"))
        assertEquals(listOf("k2", "k1", "k3", "k4", "k5"), full.moveInDock("k2", -1).dockKeys)
    }

    @Test fun replaceKeepsTheSlotAndTheFavorite() {
        val s = Settings(favs = listOf("a", "b", "c"), dock = listOf("a", "b", "c"))
        assertEquals(listOf("a", "x", "c"), s.replaceInDock("b", "x").dockKeys)
        assertEquals(listOf("a", "b", "c"), s.replaceInDock("b", "x").favs)
        assertEquals(listOf("a", "c"), s.replaceInDock("b", "c").dockKeys) // never twice
    }

    @Test fun moveSwapsNeighboursAndClampsAtEdges() {
        val l = listOf("a", "b", "c")
        assertEquals(listOf("b", "a", "c"), l.move("b", -1))
        assertEquals(listOf("a", "c", "b"), l.move("b", 1))
        assertEquals(l, l.move("a", -1))
        assertEquals(l, l.move("c", 1))
        assertEquals(l, l.move("zz", 1))
    }

    @Test fun hiddenFavoritesDontCountTowardCap() {
        val five = Settings(favs = (1..5).map { "k$it" }, hidden = listOf("k3"))
        assertEquals((1..6).map { "k$it" }, five.toggleFav("k6").favs)
    }

    @Test fun cleanLabelEnforcesRules() {
        assertEquals("WORK MAIL", cleanLabel("work mail"))
        assertEquals("ABCDEFGHIJKL", cleanLabel("abcdefghijklmnop"))
        assertEquals("ATT", cleanLabel("AT&T."))
    }

    @Test fun blankLabelRemovesKey() {
        val s = Settings(labels = mapOf("a" to "OLD"))
        assertEquals(mapOf("a" to "NEW"), s.withLabel("a", " new ").labels)
        assertEquals(emptyMap(), s.withLabel("a", "   ").labels)
    }

    @Test fun categorizeUsesDeclaredThenNameHints() {
        assertEquals(AppCategory.GAMES, categorize("com.x", "Whatever", android.content.pm.ApplicationInfo.CATEGORY_GAME))
        assertEquals(AppCategory.MEDIA, categorize("com.spotify.music", "Spotify", -1))
        assertEquals(AppCategory.MEDIA, categorize("com.x", "Whatever", android.content.pm.ApplicationInfo.CATEGORY_VIDEO))
        assertEquals(AppCategory.SOCIAL, categorize("com.whatsapp", "WhatsApp", -1))
        assertEquals(AppCategory.SOCIAL, categorize("com.x", "Whatever", android.content.pm.ApplicationInfo.CATEGORY_NEWS))
        assertEquals(AppCategory.MONEY, categorize("com.bradesco", "Bradesco", -1))
        assertEquals(AppCategory.MONEY, categorize("com.alibaba.aliexpresshd", "AliExpress", -1))
        assertEquals(AppCategory.HEALTH, categorize("com.strava", "Strava", -1))
        assertEquals(AppCategory.TRAVEL, categorize("com.ubercab", "Uber", -1))
        assertEquals(AppCategory.PHOTOS, categorize("com.sec.android.app.camera", "Camera", -1))
        assertEquals(AppCategory.TOOLS, categorize("com.x.y", "Calculator", -1))
    }

    @Test fun categoriesReadLikeTheSamsungRooms() {
        assertEquals(listOf("SOCIAL & NEWS", "MUSIC & VIDEO", "PHOTOS", "GAMES", "TRAVEL & MAPS", "PRODUCTIVITY", "MONEY & SHOPPING", "HEALTH & FITNESS", "TOOLS & MORE"),
            AppCategory.entries.map { it.title })
    }

    @Test fun oldCategoryNamesStillLoad() {
        val s = decodeSettings("""{"catFilter":"AUDIO","categories":{"a":"MAPS","b":"OTHER","c":"IMAGE","d":"NEWS"}}""")
        assertEquals(AppCategory.MEDIA, s.catFilter)
        assertEquals(mapOf("a" to AppCategory.TRAVEL, "b" to AppCategory.TOOLS, "c" to AppCategory.PHOTOS, "d" to AppCategory.SOCIAL), s.categories)
    }

    @Test fun videoAppsAreKnownForThePlayerPreview() {
        assertEquals(true, isVideoApp("com.google.android.youtube"))
        assertEquals(false, isVideoApp("com.spotify.music"))
        assertEquals(false, isVideoApp("com.google.android.apps.youtube.music"))
        assertEquals(false, isVideoApp("app.morphe.android.apps.youtube.music"))
    }

    @Test fun theCoverShapeTellsVideoFromMusic() {
        // a square song in YouTube Music, a wide MV in it, and a wide video from a client with no video word in its name
        assertEquals(false, isVideo("com.google.android.apps.youtube.music", 544, 544))
        assertEquals(true, isVideo("com.google.android.apps.youtube.music", 1280, 720))
        assertEquals(true, isVideo("dev.some.yuno", 1280, 720))
        assertEquals(false, isVideo("com.google.android.youtube", 720, 720))
        // no cover: the app decides
        assertEquals(true, isVideo("com.google.android.youtube", 0, 0))
        assertEquals(false, isVideo("com.spotify.music", 0, 0))
    }

    @Test fun categoryFilterAndTypeSort() {
        val spotify = AppEntry("s/.M#0", "com.spotify.music", "Spotify", 0, AppCategory.MEDIA)
        val yt = AppEntry("y/.M#0", "com.google.android.youtube", "YouTube", 0, AppCategory.MEDIA)
        val deezer = AppEntry("d/.M#0", "deezer.android", "Deezer", 0, AppCategory.MEDIA)
        val list = listOf(yt, spotify, deezer, calc)
        assertEquals(listOf("Deezer", "Spotify", "YouTube"), names(visibleApps(list, Settings(catFilter = AppCategory.MEDIA), "", true, emptyMap())))
        assertEquals(listOf("Deezer", "Spotify", "YouTube", "Calculator"), names(visibleApps(list, Settings(sort = Sort.TYPE), "", true, emptyMap())))
    }

    @Test fun manualTypeOverridesAutomatic() {
        val bank = AppEntry("b/.M#0", "com.bank", "Bradesco", 0, AppCategory.TOOLS)
        val s = Settings(categories = mapOf(bank.key to AppCategory.WORK), catFilter = AppCategory.WORK)
        assertEquals(AppCategory.WORK, bank.type(s))
        assertEquals(listOf("Bradesco"), names(visibleApps(listOf(bank, calc), s, "", true, emptyMap())))
        assertEquals(AppCategory.TOOLS, bank.type(Settings()))
    }

    @Test fun weatherAppPrefersKnownApps() {
        val samsung = AppEntry("w/.M#0", "com.sec.android.daemonapp", "Weather", 0)
        val other = AppEntry("o/.M#0", "com.example.weatherpro", "Weather Pro", 0)
        assertEquals(samsung, weatherApp(listOf(app("Chat"), other, samsung)))
        assertEquals(other, weatherApp(listOf(app("Chat"), other)))
        assertEquals("Clima", weatherApp(listOf(app("Clima")))?.name)
        assertEquals(null, weatherApp(listOf(app("Chat"), app("Maps"))))
    }

    @Test fun hiddenAppsAreLeftOutOfTheCount() {
        val apps = listOf(app("Chrome"), app("Docs"), app("Vault"))
        assertEquals(3, unitCount(apps, Settings()))
        assertEquals(2, unitCount(apps, Settings(hidden = listOf(apps[2].key))))
    }

    @Test fun focusSearchShowsOnlyTheLetter() {
        val list = listOf(app("Camera"), app("Bank"), app("Clock"), app("Évora"), app("99 Taxi"))
        val s = Settings(labels = mapOf(list[1].key to "Coins"))
        assertEquals(listOf("Camera", "Bank", "Clock"), underLetter(list, s, 'C').map { it.name })
        assertEquals(listOf("Évora"), underLetter(list, s, 'E').map { it.name })
        assertEquals(listOf("99 Taxi"), underLetter(list, s, '#').map { it.name })
        assertEquals(false, Settings().focusSearch); assertEquals(FocusLook.TILES, Settings().focusLook)
    }

    @Test fun autoLaunchMatchesUniquePrefixAndDefaultsOff() {
        assertEquals(calc, autoLaunchTarget(all, Settings(), "cal"))
        assertEquals(calc, autoLaunchTarget(all, Settings(), "  cal  "))
        assertEquals(false, Settings().autoLaunch)
    }

    @Test fun autoLaunchRejectsAmbiguousPrefix() {
        val chrome = app("Chrome"); val beta = app("Chrome Beta")
        assertEquals(null, autoLaunchTarget(listOf(chrome, beta), Settings(), "chr"))
    }

    @Test fun autoLaunchExactMatchBeatsLongerPrefix() {
        val chrome = app("Chrome"); val beta = app("Chrome Beta")
        assertEquals(chrome, autoLaunchTarget(listOf(chrome, beta), Settings(), "chrome"))
        assertEquals(chrome, autoLaunchTarget(listOf(beta, chrome), Settings(), "CHROME"))
    }

    @Test fun autoLaunchRejectsTwoExactMatches() {
        val personal = app("Gmail", 0); val work = app("Gmail", 10)
        assertEquals(null, autoLaunchTarget(listOf(personal, work), Settings(), "gmail"))
    }

    @Test fun autoLaunchFindsTheQueryAnywhereInAName() {
        val gpt = app("ChatGPT"); val yt = app("YouTube"); val insta = app("Instagram"); val tele = app("Telegram")
        assertEquals(gpt, autoLaunchTarget(listOf(gpt, yt, insta), Settings(), "gpt"))
        assertEquals(yt, autoLaunchTarget(listOf(gpt, yt, insta), Settings(), "TUBE"))
        assertEquals(insta, autoLaunchTarget(listOf(gpt, yt, insta), Settings(), "gram"))
        // two names with it in the middle: show the results instead
        assertEquals(null, autoLaunchTarget(listOf(insta, tele), Settings(), "gram"))
        // in the middle of a name needs three letters
        assertEquals(null, autoLaunchTarget(listOf(gpt, yt), Settings(), "gp"))
    }

    @Test fun autoLaunchPrefersAStartOverAMiddle() {
        val tele = app("Telegram"); val hotel = app("Hotels")
        assertEquals(tele, autoLaunchTarget(listOf(hotel, tele), Settings(), "tel"))
    }

    @Test fun searchIgnoresAccents() {
        val cam = app("Câmera"); val mus = app("Música")
        assertEquals(listOf("Câmera"), names(visibleApps(listOf(cam, mus), Settings(), "camera", true, emptyMap())))
        assertEquals(mus, autoLaunchTarget(listOf(cam, mus), Settings(), "MUSI"))
    }

    @Test fun searchPutsTheBestMatchesFirst() {
        val list = listOf(app("Local"), app("Google Calendar"), app("Calculator"))
        assertEquals(listOf("Calculator", "Google Calendar", "Local"), names(visibleApps(list, Settings(), "cal", true, emptyMap())))
        // no query keeps the sort as it is
        assertEquals(listOf("Calculator", "Google Calendar", "Local"), names(visibleApps(list, Settings(), "", true, emptyMap())))
        assertEquals(listOf("Local", "Google Calendar", "Calculator"), names(visibleApps(list, Settings(sort = Sort.ZA), "", true, emptyMap())))
    }

    @Test fun autoLaunchPrefersAWordStartOverTheMiddle() {
        val maps = app("Google Maps"); val roadmaps = app("Roadmapsy")
        assertEquals(maps, autoLaunchTarget(listOf(roadmaps, maps), Settings(), "maps"))
    }

    @Test fun autoLaunchWaitsByDefault() = assertEquals(true, Settings().autoLaunchWait)

    @Test fun autoLaunchNeedsAtLeastTwoCharacters() {
        assertEquals(null, autoLaunchTarget(all, Settings(), "c"))
        assertEquals(null, autoLaunchTarget(all, Settings(), ""))
        assertEquals(null, autoLaunchTarget(all, Settings(), "   "))
        assertEquals(null, autoLaunchTarget(all, Settings(), " c "))
    }

    @Test fun autoLaunchSkipsHiddenAndPrivateApps() {
        val magazine = app("Magazine")
        val hidden = Settings(hidden = listOf(maps.key), hiddenSearch = true)
        assertEquals(magazine, autoLaunchTarget(listOf(maps, magazine), hidden, "ma"))
        assertEquals(null, autoLaunchTarget(listOf(maps, magazine), hidden, "maps"))
        val secret = Settings(privateApps = listOf(gmail.key))
        assertEquals(null, autoLaunchTarget(all, secret, "gm"))
    }

    @Test fun autoLaunchMatchesTheCustomLabelAnywhereAndIgnoresCase() {
        val s = Settings(labels = mapOf(gmail.key to "WORK MAIL"))
        assertEquals(gmail, autoLaunchTarget(all, s, "wor"))
        assertEquals(gmail, autoLaunchTarget(all, s, "WoRk"))
        assertEquals(gmail, autoLaunchTarget(all, s, "mail"))
        // the app's own name no longer counts once it has a label of its own
        assertEquals(null, autoLaunchTarget(all, s, "gmail"))
    }

    @Test fun autoLaunchOnEmptyListIsNull() {
        assertEquals(null, autoLaunchTarget(emptyList(), Settings(), "cal"))
    }

    // an app updating keeps every other app's icon: only the cache entries that name its package go
    @Test fun anUpdateDropsOnlyThatPackagesIcons() {
        val cached = listOf("|null|pkg.maps/.Main#0", "pack.x|null|pkg.maps/.Main#10", "|pkg.maps/ic_a|pkg.phone/.Main#0", "pkg.maps|null|pkg.phone/.Main#0",
            "mono|pkg.maps/.Main#0", "#pkg.maps", "@pkg.maps/ic_a", "|null|pkg.phone/.Main#0", "|null|pkg.mapsplus/.Main#0", "#pkg.mapsplus", "mono|pkg.phone/.Main#0")
        assertEquals(cached.take(7), cached.filter { namesPackage(it, "pkg.maps") })
    }

    @Test fun usesCountAllTimeTodayOrTheWeek() {
        val all = mapOf("a" to 9, "b" to 4)
        val log = mapOf(dayKey(100, "a") to 2, dayKey(97, "a") to 3, dayKey(90, "a") to 4, dayKey(100, "b") to 1)
        assertEquals(all, usesIn(UseRange.ALL, all, log, 100))
        assertEquals(mapOf("a" to 2, "b" to 1), usesIn(UseRange.TODAY, all, log, 100))
        assertEquals(mapOf("a" to 5, "b" to 1), usesIn(UseRange.WEEK, all, log, 100))
    }

    @Test fun runsSplitByLetterOnlyWhenAskedAndByKindWhenSorted() {
        val sorted = visibleApps(all, Settings(), "", true, emptyMap())
        assertEquals(listOf<String?>(null), runsOf(sorted, Settings()).map { it.first })
        assertEquals(listOf<String?>("C", "G", "M", "P"), runsOf(sorted, Settings(idx = IndexKnobs(letterHeads = true))).map { it.first })
        assertEquals(sorted, runsOf(sorted, Settings(idx = IndexKnobs(letterHeads = true))).flatMap { it.second })
    }

    @Test fun newIndexOptionsKeepTodaysLook() {
        val s = Settings()
        assertEquals(false, s.iconsOnly)
        assertEquals(RowSize.NORMAL, s.idx.rowSize)
        assertEquals("Gmail", gmail.written(s))
    }

    @Test fun sidewaysGridsGetAboutSevenQuartersTheColumns() {
        assertEquals(5, dev.tachyon.sentinel.ui.index.across(5, false))
        assertEquals(8, dev.tachyon.sentinel.ui.index.across(5, true))
        assertEquals(1, dev.tachyon.sentinel.ui.index.across(1, true))
    }

    @Test fun anUprightTabletGetsAColumnMoreForEveryFour() {
        assertEquals(5, dev.tachyon.sentinel.ui.index.across(4, false, tablet = true))
        assertEquals(4, dev.tachyon.sentinel.ui.index.across(4, false))
        assertEquals(7, dev.tachyon.sentinel.ui.index.across(4, true, tablet = true))
    }

    @Test fun appIconsBelongToEachStyle() {
        val s = Settings()
        assertEquals(false, s.appIcons(IndexStyle.SENTINEL))
        assertEquals(true, s.appIcons(IndexStyle.CLASSIC))
        assertEquals(false, s.withAppIcons(IndexStyle.CLASSIC, false).appIcons(IndexStyle.DECK))
        assertEquals(true, s.withAppIcons(IndexStyle.SENTINEL, true).indexIcons)
        assertEquals(false, s.withAppIcons(IndexStyle.COLUMNS, false).idx.columnsIcons)
    }
}
