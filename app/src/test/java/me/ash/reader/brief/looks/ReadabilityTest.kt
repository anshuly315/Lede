package me.ash.reader.brief.looks

import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import me.ash.reader.brief.motion.RollingNumber
import me.ash.reader.brief.reading.BAR_FAINT_CONTRAST
import me.ash.reader.brief.reading.BAR_ICON_CONTRAST
import me.ash.reader.brief.reading.BAR_INK
import me.ash.reader.brief.reading.barInkOn
import me.ash.reader.brief.reading.fainterInkOn
import me.ash.reader.brief.ui.DayPart
import me.ash.reader.brief.ui.contrastRatio
import me.ash.reader.brief.ui.skyColours
import me.ash.reader.brief.ui.skyInk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (owner, 25 Dec: "improve readability in article bottom bar and in front page in classic", "its in the top").
 * The numbers are the ones measured on his phone that night.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class ReadabilityTest {
    @get:Rule val rule = createComposeRule()

    // His palette's pill and its ink: the icons stood at 3.5 : 1 and the empty star at 2.3 : 1.
    private val tanPill = Color(206, 177, 150)
    private val tanInk = Color(88, 66, 45)
    // Classic's grey bar and the page's ink: 9.4 : 1 with the softer ink, which is kept.
    private val greyBar = Color(240, 237, 238)
    private val pageInk = Color(28, 27, 31)

    private fun on(ink: Color, ground: Color) = contrastRatio(ink.compositeOver(ground), ground)

    @Test
    fun onAMiddleTonePill_theIconsReachSevenToOne() {
        val before = on(tanInk.copy(alpha = BAR_INK), tanPill)
        assertTrue("the fault as measured: $before", before < 4f)
        val after = on(barInkOn(tanInk, tanPill, paper = false), tanPill)
        assertTrue("icons on the tan pill: $after", after >= BAR_ICON_CONTRAST - 0.05f)
    }

    @Test
    fun whereTheSofterInkAlreadyReads_itIsKeptExactly() {
        val soft = pageInk.copy(alpha = BAR_INK)
        assertTrue(on(soft, greyBar) >= BAR_ICON_CONTRAST)
        assertEquals(soft, barInkOn(pageInk, greyBar, paper = false))
    }

    @Test
    fun eInkKeepsItsFullInk_andGlassKeepsTheSofterOne() {
        assertEquals(pageInk, barInkOn(pageInk, greyBar, paper = true))
        assertEquals(pageInk.copy(alpha = BAR_INK), barInkOn(pageInk, null, paper = false))
        assertEquals(tanInk.copy(alpha = 0.6f), fainterInkOn(tanInk, null, paper = false))
    }

    @Test
    fun theEmptyStarIsFainterThanTheOtherIcons_butNeverUnderFourAndAHalf() {
        val star = on(fainterInkOn(tanInk, tanPill, paper = false), tanPill)
        val icons = on(barInkOn(tanInk, tanPill, paper = false), tanPill)
        assertTrue("empty star on the tan pill: $star", star >= BAR_FAINT_CONTRAST - 0.05f)
        assertTrue("still fainter than the others: $star against $icons", star < icons)
        // On Classic's bar the 60 % star stood at 4.3 : 1 (measured); it is lifted just over the line and no further.
        val classicStar = on(fainterInkOn(pageInk, greyBar, paper = false), greyBar)
        assertTrue("empty star on Classic's bar: $classicStar", classicStar >= BAR_FAINT_CONTRAST - 0.05f && classicStar < 5.2f)
    }

    @Test
    fun theBannersInkReadsOnEverySky_byDayByNightAndInADarkTheme() {
        for (part in DayPart.entries) for (dark in listOf(false, true)) {
            val ink = skyInk(part == DayPart.Night, dark)
            val (top, bottom) = skyColours(part, dark)
            assertTrue("$part dark=$dark top ${contrastRatio(ink, top)}", contrastRatio(ink, top) >= 4.5f)
            assertTrue("$part dark=$dark bottom ${contrastRatio(ink, bottom)}", contrastRatio(ink, bottom) >= 4.5f)
        }
    }

    @Test
    fun theFaultOnTheNightBanner_thePagesInkOnTheNightSky() {
        // What "Today" and "Week" had: the light theme's ink on the navy sky.
        val (top, bottom) = skyColours(DayPart.Night, dark = false)
        assertTrue(contrastRatio(pageInk, bottom) < 1.5f)
        assertTrue(contrastRatio(skyInk(night = true, dark = false), top) > 10f)
    }

    @Test
    fun aRollingNumberIsOneNumberToAScreenReader() {
        rule.setContent { RollingNumber(343) }
        // The merged tree is what a screen reader is given: the figures under the number are cleared from it.
        rule.onAllNodesWithText("343").assertCountEquals(1)
        rule.onAllNodesWithText("3").assertCountEquals(0)
        rule.onAllNodesWithText("4").assertCountEquals(0)
    }

    @Test
    fun aPlainNumberBesideItIsStillRead() {
        rule.setContent { Text("Default"); RollingNumber(7) }
        rule.onAllNodesWithText("Default").assertCountEquals(1)
        rule.onAllNodesWithText("7").assertCountEquals(1)
    }
}
