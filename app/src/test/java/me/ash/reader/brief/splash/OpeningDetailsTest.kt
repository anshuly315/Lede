package me.ash.reader.brief.splash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.GregorianCalendar
import java.util.Locale
import kotlin.math.hypot

/**
 * Lede (owner, 24 Dec): Classic's and Expressive's openings "By style" show the date and two counts, as E-ink's
 * masthead does: two figures under Classic's rings, three stickers round Expressive's ring. These are the rules for
 * what is said and for where it goes on screens of other sizes than the phone they were drawn on.
 */
class OpeningDetailsTest {
    private val day = GregorianCalendar(2026, 11, 24, 16, 30).time

    @Test fun theDateIsWholeWordsInClassic_andShortOnTheSticker() {
        assertEquals("Thursday 24 December", openingDate(long = true, now = day, locale = Locale.UK))
        assertEquals("Thu 24 Dec", openingDate(long = false, now = day, locale = Locale.UK))
    }

    @Test fun aCountTheAppDoesNotKnowIsLeftOut_andSoAreTopicsWithNoNews() {
        assertNull(OpeningDetails(null, null).newSince)
        assertNull(OpeningDetails(11, 0).topicsShown)
        assertNull(OpeningDetails(11, null).topicsShown)
        assertEquals(7, OpeningDetails(11, 7).topicsShown)
        // No new story is still worth saying, as the masthead says it.
        assertEquals(0, OpeningDetails(0, 7).newSince)
    }

    // ---- Classic ----

    @Test fun onATallPhoneTheFiguresFitUnderTheRingsAsTheyAre() {
        // The owner's phone: 1216 x 2640 px, rings from 861 to 1933, 180 dp (540 px) needed.
        assertEquals(0f, signalLift(2640f, 861f, 1933f, 540f, 100f, 72f)!!, 0f)
    }

    @Test fun onAShortPhoneThePictureMovesUpJustEnough() {
        // 1080 x 1920 px with a three-button bar: rings from 496 to 1449.
        val lift = signalLift(1920f, 496f, 1449f, 540f, 72f, 144f)
        assertNotNull(lift)
        assertTrue(lift!! > 0f)
        assertEquals(1920f - 144f, 1449f - lift + 540f, 0.01f) // the figures end exactly at the bar
        assertTrue("the rings stay under the status bar", 496f - lift >= 72f)
    }

    @Test fun withNoRoomTheOpeningPlaysWithoutTheFigures() {
        // A phone on its side: the rings alone nearly fill the height.
        assertNull(signalLift(1216f, 60f, 1150f, 540f, 0f, 72f))
        // Room above, but not as much as is missing below.
        assertNull(signalLift(1500f, 200f, 1300f, 540f, 72f, 144f))
    }

    // ---- Expressive ----

    private fun far(s: StickerSpot, x: Float, y: Float) = hypot(s.cx - x, s.cy - y)

    @Test fun onTheOwnersPhoneTheThreeStickersSitWhereTheyWereDrawn_clearOfTheRing() {
        val w = 1216f; val h = 2640f; val ringY = 1323f; val r = w * .42f
        val spots = stickerSpots(w, h, ringY, r, w, 100f, 72f, 24f)
        val (pill, cookie, square) = spots.map { assertNotNull(it); it!! }
        assertEquals(660f, pill.cy, 6f); assertEquals(2031f, cookie.cy, 6f); assertEquals(2084f, square.cy, 6f)
        val ringX = 915f; val ringEdge = r + w * .0275f // the ring's line is 5.5 % of the width thick
        for (s in listOf(pill, cookie, square)) {
            assertTrue("clear of the ring", far(s, ringX, ringY) - hypot(s.halfW, s.halfH) > ringEdge)
            assertTrue(s.cx - s.halfW > 0f && s.cx + s.halfW < w)
            assertTrue(s.cy - s.halfH > 100f && s.cy + s.halfH < h - 72f)
        }
        assertTrue("the two counts do not touch", far(cookie, square.cx, square.cy) > cookie.halfW + square.halfW)
        assertTrue("the date is above the name, the counts below it", pill.cy < ringY && cookie.cy > ringY && square.cy > ringY)
    }

    @Test fun onAShortPhoneTheCountsMoveUpAboveTheBar_stillUnderTheTaglineAndTheRing() {
        val w = 1080f; val h = 1920f; val ringY = 942f; val r = w * .42f
        val (pill, cookie, square) = stickerSpots(w, h, ringY, r, w, 72f, 144f, 24f).map { assertNotNull(it); it!! }
        for (s in listOf(cookie, square)) assertTrue("above the bar", s.cy + s.halfH < h - 144f)
        assertTrue(cookie.cy < ringY + r * 1.385f) // it moved up from its drawn place
        assertTrue("under the tagline", cookie.cy - cookie.halfH >= ringY + r * .74f)
        assertTrue("under the ring", square.cy - square.halfH >= ringY + r * 1.105f)
        assertTrue(pill.cy - pill.halfH > 72f)
    }

    @Test fun onAWideScreenWithNoRoomTheyAreLeftOut() {
        // A tablet on its side: the ring is taller than the screen.
        val w = 2560f; val h = 1600f
        assertEquals(listOf(null, null, null), stickerSpots(w, h, 790f, w * .42f, 1200f, 60f, 60f, 24f))
        // The settings page's small preview: the same.
        assertEquals(listOf(null, null, null), stickerSpots(1000f, 520f, 250f, 420f, 1000f, 0f, 0f, 24f))
    }

    // Owner, 26 Dec, "Every part goes on": the icon's three pages become the three stickers in the first second.
    @Test fun theStickersLandOneAfterAnother_andHaveTheirWordsLongBeforeThePictureStands() {
        val lands = listOf(PAGES_LAND[0], PAGES_LAND[2], PAGES_LAND[1]) // the pill, the square, then the cookie: the front page last
        assertTrue(lands[0] < lands[1] && lands[1] < lands[2])
        for (i in 0..2) {
            assertTrue("a page takes its time", PAGES_LAND[i] - PAGES_LEAVE[i] >= 0.6f)
            assertEquals("no words while it flies", 0f, stickerSaid(i, PAGES_LAND[i]), 0f)
            assertEquals(1f, stickerSaid(i, LEDE_NAME_WHOLE), 0f)
            assertEquals("still when the picture stands", 1f, stickerBump(i, LEDE_WHOLE + LEDE_STAY / 2f), 1e-5f)
            assertTrue(stickerBump(i, STICKER_BUMPS[i] + .2f) in 1.05f..1.08f)
        }
    }
}
