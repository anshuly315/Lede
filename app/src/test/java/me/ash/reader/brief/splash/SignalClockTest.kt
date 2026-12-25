package me.ash.reader.brief.splash

import me.ash.reader.brief.looks.CLASSIC_LEAD
import me.ash.reader.brief.looks.StartStyle
import me.ash.reader.brief.looks.bridgeEnd
import me.ash.reader.brief.looks.bridgeSplit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Lede (owner, 24 Dec): Classic's opening "By style" got fine rings behind the name and stays on two seconds; the
 * first start's hand-over keeps the times he approved on 22 Dec. Both share one drawing, so the times are held here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class SignalClockTest {
    private val clocks = listOf(SIGNAL_FIRST, SIGNAL_LATER)

    @Test fun theFirstStartKeepsTheTimesItWasApprovedWith() {
        assertEquals(1900f, SIGNAL_FIRST.tagOut, 0f)
        assertEquals(2050f, SIGNAL_FIRST.flyFrom, 0f)
        assertEquals(2950f, SIGNAL_FIRST.total, 0f)
        assertEquals(2150f, SIGNAL_FIRST.fadeFrom, 0f)
        assertEquals(2750f, SIGNAL_FIRST.fadeTo, 0f)
        // The hand-over's two halves are cut from the same clock: the app moves to Feeds before the name sets off,
        // and the second half ends when the name has landed.
        assertEquals(CLASSIC_LEAD + SIGNAL_FIRST.total, StartStyle.Classic.bridgeEnd(), 0f)
        assertTrue(StartStyle.Classic.bridgeSplit() < CLASSIC_LEAD + SIGNAL_FIRST.flyFrom)
        assertTrue(StartStyle.Classic.bridgeSplit() > CLASSIC_LEAD + SIGNAL_WHOLE)
    }

    @Test fun laterStartsStayOnTwoSeconds_longerThanTheFirstStart() {
        assertEquals(2000f, SIGNAL_LATER.stay, 50f)
        assertTrue(SIGNAL_LATER.stay > SIGNAL_FIRST.stay)
        assertTrue("it plays under five seconds", SIGNAL_LATER.total < 5000f)
        // Only the stay is longer: the name takes about as long to reach the Feeds logo as before.
        assertEquals(850f, SIGNAL_LATER.total - SIGNAL_LATER.flyFrom, 0f)
    }

    @Test fun everyStepComesInOrder() {
        for (c in clocks) {
            assertTrue(c.whole < c.tagOut)
            assertEquals("the tagline is the last of the name's own parts", c.whole, c.tag.to, 0f)
            assertTrue(maxOf(c.word.to, c.swish.to, c.dotGone.to) <= c.whole)
            assertTrue(c.figures.to < c.tagOut)
            assertTrue(c.tagOut < c.flyFrom)
            assertTrue(c.flyFrom < c.fadeFrom)
            assertTrue(c.fadeFrom < c.fadeTo)
            assertTrue(c.fadeTo < c.total)
        }
    }

    @Test fun theRingIsDrawnRoundOnce_andIsWholeAsTheTaglineLands() {
        assertEquals(0f, signalRingDrawn(0f), 0f)
        assertEquals(0f, signalRingDrawn(RING_FROM), 0f)
        assertEquals(1f, signalRingDrawn(RING_WHOLE), 0f)
        assertEquals(1f, signalRingDrawn(SIGNAL_LATER.total), 0f)
        assertEquals(0.5f, signalRingDrawn((RING_FROM + RING_WHOLE) / 2f), 1e-4f)
        assertTrue(RING_WHOLE <= SIGNAL_LATER.whole)
        var last = 0f
        var ms = 0f
        while (ms <= SIGNAL_LATER.total) {
            val now = signalRingDrawn(ms)
            assertTrue("the ring never goes back (at $ms ms)", now >= last)
            // Calm: never more than about half a degree a millisecond.
            assertTrue("no leap at $ms ms", (now - last) * 360f < 0.5f * 10f)
            last = now
            ms += 10f
        }
    }

    @Test fun thePointGoesOnSlowlyWhileThePictureStands_withoutAJump() {
        assertEquals(0f, signalRingDrift(0f), 0f)
        assertEquals(0f, signalRingDrift(RING_WHOLE), 0f)
        var last = 0f
        var ms = RING_WHOLE
        while (ms <= SIGNAL_LATER.total) {
            val now = signalRingDrift(ms)
            assertTrue("it never goes back (at $ms ms)", now >= last)
            assertTrue("no jump at $ms ms", now - last <= RING_DRIFT * 10f + 1e-3f)
            last = now
            ms += 10f
        }
        // Over the two seconds it stands, the point moves on visibly but far less than a quarter of the ring.
        val moved = signalRingDrift(SIGNAL_LATER.tagOut)
        assertTrue("moved $moved degrees", moved in 20f..80f)
    }

    @Test fun theRingsStandWithThePicture_andAreGoneBeforeTheEnd() {
        for (c in clocks) {
            assertEquals(1f, signalRingInk(0f, c), 0f)
            assertEquals(1f, signalRingInk(c.tagOut, c), 0f)
            assertEquals(0f, signalRingInk(c.flyFrom + 300f, c), 0f)
            assertEquals(0f, signalRingInk(c.total, c), 0f)
            assertTrue(c.flyFrom + 300f < c.total)
            var last = 1f
            var ms = 0f
            while (ms <= c.total) {
                val now = signalRingInk(ms, c)
                assertTrue(now <= last)
                last = now
                ms += 10f
            }
        }
    }

    @Test fun theDashesCloseWithoutAnOddOne() {
        // The ring's radius is 159 units on a phone (1 unit is about 1 dp); also a small and a large screen.
        for (unit in listOf(1.9f, 2.625f, 3f, 4.2f)) {
            val round = 2f * PI.toFloat() * 159f * unit
            val gap = wholeDashGap(round, 3f * unit, 9f * unit)
            val dashes = round / (3f * unit + gap)
            assertEquals(dashes.roundToInt().toFloat(), dashes, 1e-3f)
            assertTrue("the gap stays close to the one asked for", abs(gap - 9f * unit) < 0.2f * unit)
        }
        // A ring too small for even one dash and gap still gets one.
        assertTrue(wholeDashGap(5f, 3f, 9f) > 0f)
    }

    // ---- The launch icon becomes the picture (owner, 26 Dec, "One quiet move") ----

    @Test fun atTheStartTheIconIsAsTheLaunchPageShowsIt() {
        for (ms in listOf(0f, 60f)) {
            assertEquals(0f, QuietIcon.opened(ms), 0f)
            assertEquals(1f, QuietIcon.tile(ms), 0f)
            assertEquals(1f, QuietIcon.light(ms), 0f)
            assertEquals(1f, QuietIcon.pages(ms), 0f)
            for (none in listOf(QuietIcon.fan(ms), QuietIcon.edge(ms), QuietIcon.drawnBack(ms), QuietIcon.inner(ms), QuietIcon.outer(ms), QuietIcon.gone(ms))) assertEquals(0f, none, 0f)
        }
    }

    @Test fun itsWavesAreHomeAndItsPagesGone_whenTheNameDrawsItsOwnCurves() {
        val c = SIGNAL_LATER
        assertEquals(null, c.curves)
        assertEquals(1f, QuietIcon.gone(QuietIcon.HOME), 0f)
        assertEquals(1f, QuietIcon.inner(QuietIcon.HOME), 0f)
        assertEquals(1f, QuietIcon.outer(QuietIcon.HOME), 0f)
        assertEquals(0f, QuietIcon.pages(QuietIcon.HOME), 0f)
        assertEquals(0f, QuietIcon.tile(QuietIcon.HOME), 0f)
        assertTrue("the name is still coming out as they arrive", c.word.at(QuietIcon.HOME) in 0.5f..0.99f)
        assertTrue("the ripples leave from where they are", c.ripples in QuietIcon.HOME - 150f..QuietIcon.HOME)
    }

    @Test fun theTilesEdgeIsTheRingsCircle_beforeTheDashesGoFar() {
        assertEquals(1f, QuietIcon.opened(820f), 0f)
        assertTrue("the dashes start as the edge arrives", signalRingDrawn(820f) in 0f..0.1f)
        // The blue is gone before the edge is a thin line, and its light goes first.
        assertEquals(0f, QuietIcon.tile(620f), 0f)
        assertEquals(0f, QuietIcon.light(420f), 0f)
    }

    @Test fun nothingOfTheIconGoesBackOrLeaps() {
        val parts = listOf(QuietIcon::opened, QuietIcon::fan, QuietIcon::edge, QuietIcon::drawnBack, QuietIcon::inner, QuietIcon::outer, QuietIcon::gone)
        for (p in parts) {
            var last = 0f
            var ms = 0f
            while (ms <= 2000f) { val now = p(ms); assertTrue("${p.name} at $ms", now >= last && now - last < 0.12f); last = now; ms += 8f }
        }
    }

    // ---- The first start's circle (owner, 24 Dec) ----

    @Test fun theFirstStartsCircle_growsOutOfTheHandDisc_andIsWholeBeforeThePictureIs() {
        assertEquals(0f, firstCircleGrown(0f), 0f)
        assertEquals(0f, firstCircleGrown(CIRCLE_FROM), 0f)
        assertEquals(1f, firstCircleGrown(CIRCLE_WHOLE), 0f)
        var last = 0f
        var u = 0f
        while (u <= 4000f) { val g = firstCircleGrown(u); assertTrue("never shrinks at $u", g >= last); last = g; u += 25f }
        assertTrue("whole before the name, curves and tagline are", CIRCLE_WHOLE < CLASSIC_LEAD + SIGNAL_WHOLE)
        // it reaches the name's middle a little before it is whole, and never overshoots
        assertEquals(1f, firstCircleGlide(CIRCLE_WHOLE), 0f)
        assertTrue(firstCircleGlide(1300f) > firstCircleGrown(1300f))
        assertTrue(firstCircleGlide(4000f) <= 1f)
    }

    @Test fun theCircle_standsWhileThePictureStands_andIsGoneBeforeTheNameLands() {
        val c = SIGNAL_FIRST
        assertEquals(0f, firstCircleInk(0f, CLASSIC_LEAD, c), 0f)
        assertEquals(1f, firstCircleInk(CLASSIC_LEAD + SIGNAL_WHOLE, CLASSIC_LEAD, c), 0f)
        assertEquals("still whole when the name sets off", 1f, firstCircleInk(CLASSIC_LEAD + c.flyFrom, CLASSIC_LEAD, c), 0f)
        assertTrue(firstCircleInk(CLASSIC_LEAD + (c.flyFrom + c.total) / 2f, CLASSIC_LEAD, c) in 0.2f..0.8f)
        assertEquals(0f, firstCircleInk(CLASSIC_LEAD + c.total - 100f, CLASSIC_LEAD, c), 0f)
        assertEquals(0f, firstCircleInk(CLASSIC_LEAD + c.total, CLASSIC_LEAD, c), 0f)
    }

    @Test fun theHandOversTwoHalves_drawTheSameCircleWhereTheyMeet() {
        // The first half plays over the Startup page and the second over Feeds; each has its own clock, so the circle
        // depends on the time alone. At the cut it is whole, in place and at full ink: nothing can jump.
        val cut = StartStyle.Classic.bridgeSplit()
        assertEquals(1f, firstCircleGrown(cut), 0f)
        assertEquals(1f, firstCircleGlide(cut), 0f)
        assertEquals(1f, firstCircleInk(cut, CLASSIC_LEAD, SIGNAL_FIRST), 0f)
    }
}
