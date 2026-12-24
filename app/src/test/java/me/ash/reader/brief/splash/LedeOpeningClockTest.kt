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

    @Test fun theNameAndTaglineStayTwoSeconds_asClassicsDo() {
        assertEquals(SIGNAL_LATER.stay / 1000f, LEDE_WHOLE - LEDE_NAME_WHOLE + LEDE_STAY, 1e-5f)
        assertEquals(5.2f, LEDE_PLAYS, 1e-5f)
        assertTrue(LEDE_WHOLE < LEDE_TIMELINE)
    }
}
