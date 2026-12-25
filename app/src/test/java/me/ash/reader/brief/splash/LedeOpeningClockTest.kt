package me.ash.reader.brief.splash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lede (owner, 24 Dec): Expressive's opening "By style" stays on: its own timeline stands still while the whole
 * picture is there, then carries on from the same frame.
 */
class LedeOpeningClockTest {
    @Test fun itRunsThenStandsThenRunsOnFromTheSameFrame() {
        assertEquals(0f, ledeClockAt(0f), 0f)
        assertEquals(1.3f, ledeClockAt(1.3f), 0f)
        assertEquals(LEDE_WHOLE, ledeClockAt(LEDE_WHOLE), 0f)
        assertEquals(LEDE_WHOLE, ledeClockAt(LEDE_WHOLE + LEDE_STAY / 2f), 0f)
        assertEquals(LEDE_WHOLE, ledeClockAt(LEDE_WHOLE + LEDE_STAY), 0f)
        assertEquals(LEDE_WHOLE + 0.5f, ledeClockAt(LEDE_WHOLE + LEDE_STAY + 0.5f), 1e-5f)
        assertEquals(LEDE_TIMELINE, ledeClockAt(LEDE_PLAYS), 1e-5f)
        // A late last frame does not run past the end.
        assertEquals(LEDE_TIMELINE, ledeClockAt(LEDE_PLAYS + 1f), 0f)
    }

    @Test fun itNeverGoesBackOrLeaps() {
        var last = 0f
        var ms = 0
        while (ms <= (LEDE_PLAYS * 1000f).toInt()) {
            val now = ledeClockAt(ms / 1000f)
            assertTrue("never back at $ms ms", now >= last)
            assertTrue("no leap at $ms ms", now - last <= 0.0101f)
            last = now
            ms += 10
        }
    }

    // Owner, 25 Dec: the ring was "not [to] hold up there longer": the stay went from 1.6 s to 1.2 s.
    @Test fun theNameAndTaglineStayOneAndAHalfSeconds_andItPlaysUnderFive() {
        assertEquals(1.6f, LEDE_WHOLE - LEDE_NAME_WHOLE + LEDE_STAY, 1e-5f)
        assertEquals(4.8f, LEDE_PLAYS, 1e-5f)
        assertTrue(LEDE_WHOLE < LEDE_TIMELINE)
    }

    // ---- The launch icon becomes the picture (owner, 26 Dec, "Every part goes on") ----

    @Test fun atTheStartTheTileIsAsTheLaunchPageShowsIt() {
        val f = FirstSecond(0f)
        for (none in listOf(f.glide, f.round, f.grown, f.open, f.swept, f.thick)) assertEquals(0f, none, 0f)
        assertEquals(1f, f.bump, 1e-6f)
        assertEquals(1f, f.light, 0f)
        for (leaves in PAGES_LEAVE) assertTrue("the pages stand a moment first", leaves > 0.1f)
    }

    @Test fun atTheSeamEveryPartIsWhereTheOpeningGoesOnFrom() {
        val f = FirstSecond(PARTS_WHOLE)
        for (done in listOf(f.glide, f.round, f.grown, f.open, f.swept, f.thick)) assertEquals(1f, done, 1e-4f)
        assertEquals(ringDepthAt(PARTS_WHOLE), f.depth, 1e-5f)
        assertEquals(ringTurnAt(PARTS_WHOLE), f.turn, 1e-5f)
        for (i in 0..2) assertTrue("every page has landed and settled", PAGES_LAND[i] + .16f <= PARTS_WHOLE)
    }

    @Test fun theScallopsTurnOneWay_andNeverTick() {
        var last = FirstSecond(0f).turn
        var ms = 0
        while (ms <= 2000) {
            val u = ms / 1000f
            val now = if (u < PARTS_WHOLE) FirstSecond(u).turn else ringTurnAt(u)
            assertTrue("never back at $ms ms", now >= last - 1e-5f)
            assertTrue("no tick at $ms ms: ${now - last}", now - last < 0.02f)
            last = now
            ms += 8
        }
    }

    // ---- The orange ring opens completely (owner, 25 Dec) ----

    private val gone = 3.7f // about what a phone needs: the farthest corner over the ring's size
    private val opensAt = LEDE_WHOLE + LEDE_STAY

    @Test fun theRing_isNeverStillOnceItIsWhole_andNeverShrinks() {
        assertEquals(1f, ledeRingGrowth(0f, gone), 0f)
        assertEquals(1f, ledeRingGrowth(LEDE_WHOLE, gone), 0f)
        var last = 1f
        var ms = (LEDE_WHOLE * 1000f).toInt() + 50
        while (ms <= ((opensAt + LEDE_RING_OPENS) * 1000f).toInt()) {
            val now = ledeRingGrowth(ms / 1000f, gone)
            assertTrue("still opening at $ms ms", now > last)
            last = now
            ms += 50
        }
    }

    @Test fun theRing_opensUntilItHasLeftTheScreen_insideTheTimeline() {
        assertEquals(1f + LEDE_RING_CREEP, ledeRingGrowth(opensAt, gone), 1e-4f)
        assertEquals(gone, ledeRingGrowth(opensAt + LEDE_RING_OPENS, gone), 1e-3f)
        assertEquals("and stays gone", gone, ledeRingGrowth(LEDE_PLAYS + 1f, gone), 1e-3f)
        assertTrue("it has left before the opening ends", LEDE_WHOLE + LEDE_RING_OPENS <= LEDE_TIMELINE)
        assertTrue("the stickers are not run over while they are read", LEDE_RING_CREEP <= 0.15f)
    }

    @Test fun theRing_hasNoStepInSpeedWhereTheStayEnds() {
        val before = ledeRingGrowth(opensAt, gone) - ledeRingGrowth(opensAt - 0.02f, gone)
        val after = ledeRingGrowth(opensAt + 0.02f, gone) - ledeRingGrowth(opensAt, gone)
        assertTrue("it does not slow down: $before then $after", after >= before * 0.99f)
        assertTrue("it does not leap: $before then $after", after <= before * 1.5f)
    }

    @Test fun aSmallScreenWhereTheRingIsNearlyGoneAlready_neverGoesBack() {
        var last = 1f
        var ms = 0
        while (ms <= 6000) {
            val now = ledeRingGrowth(ms / 1000f, 1.05f)
            assertTrue("never back at $ms ms", now >= last)
            last = now
            ms += 25
        }
    }

    // ---- A clock that is held at its start and cannot hang (audit, 25 Dec) ----

    private fun held() = me.ash.reader.brief.looks.HeldClock(heldMs = 700f, maxStepMs = 50f, budgetMs = 400f)

    @Test fun ordinaryFrames_countWhole() {
        val c = held()
        var at = 0f
        repeat(100) { at += c.step(at, 8.3f) }
        assertEquals(830f, at, 0.01f)
        assertEquals(0f, c.forgiven, 0f)
    }

    @Test fun aLateFrameAtTheStart_holdsThePicture() {
        // The owner's phone, recorded: the frame after the launch page lifted came 130 ms late and the L's rise was leapt over.
        val c = held()
        assertEquals(50f, c.step(8f, 130f), 0f)
        assertEquals(80f, c.forgiven, 0f)
    }

    @Test fun aBusyPhone_isNeverShownInSlowMotion() {
        // Recorded the same night: two seconds at one frame a second. Held without limit, the opening crawled.
        val c = held()
        var at = 0f
        var real = 0f
        repeat(6) { at += c.step(at, 1000f); real += 1000f }
        assertTrue("at most 400 ms behind real time: $at of $real", real - at <= 400f)
        assertEquals("once that is used up a late frame counts whole", 1000f, c.step(at, 1000f), 0f)
    }

    @Test fun afterTheStart_aLateFrameCountsWhole() {
        assertEquals(300f, held().step(700f, 300f), 0f)
        assertEquals(300f, held().step(2600f, 300f), 0f)
    }

    // ---- From a dark launch page to the light page (audit, 25 Dec) ----

    private fun day() = me.ash.reader.brief.looks.HeldClock(LaunchIcon.DAY_MS, LaunchIcon.DAY_STEP_MS, LaunchIcon.DAY_WAITS_MS)

    @Test fun aLateFrame_cannotSkipTheFadeFromTheDarkLaunchPage() {
        val c = day()
        var at = 0f
        var shown = 0
        at += c.step(at, 8f); shown++
        at += c.step(at, 130f); shown++
        assertTrue("the late frame moves it a sixth at most, not most of the way: ${at / LaunchIcon.DAY_MS}", at / LaunchIcon.DAY_MS <= 0.17f)
        while (at < LaunchIcon.DAY_MS) { at += c.step(at, 8f); shown++ }
        assertTrue("the fade is drawn in many frames: $shown", shown >= 8)
    }

    @Test fun theFade_endsInHalfASecond_howeverLateTheFramesAre() {
        val c = day()
        var at = 0f
        var real = 0f
        while (at < LaunchIcon.DAY_MS) { at += c.step(at, 200f); real += 200f }
        assertTrue("it took $real ms", real <= LaunchIcon.DAY_MS + LaunchIcon.DAY_WAITS_MS + 200f)
    }
}
