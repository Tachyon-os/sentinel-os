package dev.tachyon.sentinel.ui

import dev.tachyon.sentinel.data.UiIcons
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IconLookTest {
    private val pack = IconPack.parse(File("src/main/assets/icons/keyline.json").readText())

    @Test fun everyMappedIconHasAllEightKeylineVersions() {
        for (name in keylineNames.values.toSet()) for (style in UiIcons.entries.filter { it != UiIcons.SENTINEL && !it.ownCorners }) for (sharp in listOf(false, true))
            assertTrue(pack.art(name, style, sharp)?.isNotEmpty() == true, "$name ${style.folder} sharp=$sharp")
    }

    @Test fun todayDrawsTheOwnPathAndKeylineSwapsItIn() {
        assertNull(IconLook(UiIcons.SENTINEL, pack = pack).art(Lucide.BELL))
        assertNotNull(IconLook(UiIcons.STROKE, pack = pack).art(Lucide.BELL))
        // an icon Keyline has no counterpart for keeps today's path in every style
        assertNull(IconLook(UiIcons.FILL, pack = pack).art("M0 0h24"))
    }

    @Test fun twoToneLaysASoftFillUnderTheLines() {
        val bell = IconLook(UiIcons.TWO_TONE, pack = pack).art(Lucide.BELL)!!
        assertTrue(bell.any { it.f in 0.1f..0.9f && !it.s })
        assertTrue(bell.any { it.s })
        // solid fill cuts the hands out of the clock face instead of drawing over them
        assertTrue(IconLook(UiIcons.FILL, pack = pack).art(Lucide.CLOCK)!!.any { it.e && it.f == 1f })
        assertEquals(false, IconLook(UiIcons.FILL, pack = pack).art(Lucide.CLOCK)!!.first().s)
    }

    private val core = IconPack.parse(File("src/main/assets/icons/core.json").readText())

    @Test fun coreHasItsThreeStylesWithItsOwnLineAndNoSharpOnes() {
        for (name in core.names) for (style in UiIcons.entries.filter { it.core }) assertTrue(core.art(name, style, false)?.isNotEmpty() == true, "$name ${style.folder}")
        val bell = IconLook(UiIcons.CORE_LINE, sharp = true, pack = core).art(Lucide.BELL)!!
        assertTrue(bell.all { !it.s || it.w > 0f })
        assertEquals("CORE LINE", UiIcons.CORE_LINE.label)
    }

    private val huge = IconPack.parse(File("src/main/assets/icons/huge.json").readText())

    @Test fun hugeiconsHasEveryMappedIconInItsOneStyleAndNoSharpOnes() {
        for (name in keylineNames.values.toSet()) assertTrue(huge.art(name, UiIcons.HUGE, sharp = true)?.isNotEmpty() == true, name)
        assertTrue(IconLook(UiIcons.HUGE, sharp = true, pack = huge).art(Lucide.BELL)!!.all { !it.s || it.w > 0f })
        assertTrue(UiIcons.HUGE.ownCorners)
        assertEquals("HUGEICONS", UiIcons.HUGE.label)
    }

    private val solar = IconPack.parse(File("src/main/assets/icons/solar.json").readText())
    private val tabler = IconPack.parse(File("src/main/assets/icons/tabler.json").readText())

    @Test fun solarAndTablerHaveEveryMappedIconInEachOfTheirStyles() {
        val styles = UiIcons.entries.filter { it.folder.startsWith("solar") || it.folder.startsWith("tabler") }
        assertEquals(8, styles.size)
        for (name in keylineNames.values.toSet()) for (style in styles) {
            val set = if (style.folder.startsWith("solar")) solar else tabler
            assertTrue(set.art(name, style, sharp = true)?.isNotEmpty() == true, "$name ${style.folder}")
        }
        assertTrue(styles.all { it.ownCorners })
        assertEquals("SOLAR LINE-DUOTONE", UiIcons.SOLAR_LINE_DUOTONE.label)
        assertEquals("TABLER FILLED", UiIcons.TABLER_FILLED.label)
    }

    @Test fun solarsDuotoneLinesAreHalfStrengthAndItsBoldIsSolid() {
        val bell = IconLook(UiIcons.SOLAR_LINE_DUOTONE, pack = solar).art(Lucide.BELL)!!
        assertTrue(bell.any { it.s && it.a == .5f } && bell.any { it.s && it.a == 1f })
        assertTrue(IconLook(UiIcons.SOLAR_BOLD, pack = solar).art(Lucide.BELL)!!.all { it.f == 1f && !it.s })
        assertTrue(IconLook(UiIcons.TABLER_OUTLINE, pack = tabler).art(Lucide.BELL)!!.all { it.s && it.w == 2f })
    }

    @Test fun aStarredMarkFillsInItsOwnSet() {
        assertEquals(UiIcons.SOLAR_BOLD, UiIcons.SOLAR_LINE_DUOTONE.solid)
        assertEquals(UiIcons.SOLAR_BOLD, UiIcons.SOLAR_BOLD_DUOTONE.solid)
        assertEquals(UiIcons.TABLER_FILLED, UiIcons.TABLER_OUTLINE.solid)
        assertEquals(UiIcons.CORE_SOLID, UiIcons.CORE_LINE.solid)
        assertEquals(UiIcons.FILL, UiIcons.TWO_TONE.solid)
        assertTrue(IconLook(UiIcons.SOLAR_BOLD, pack = solar).art(Lucide.STAR)!!.all { it.f == 1f })
        assertTrue(IconLook(UiIcons.TABLER_FILLED, pack = tabler).art(Lucide.STAR)!!.any { it.f == 1f })
    }
}
