package me.ash.reader.brief.reading

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lede (owner, 24 Dec, "loading marks" A and P1, and "the tidied icons"): the timing of the marks shown while the
 * full article is fetched, when the headline stays put, and the sizes of the bar's icons.
 */
class FetchMarksTest {

    @Test
    fun `the lines write one after another, top to bottom`() {
        for (line in 0..2) assertEquals(0f, lineWritten(0f, line), 0f)
        // Each line has a fifth of the round: when one is done the next has not begun.
        assertEquals(1f, lineWritten(0.2f, 0), 1e-4f); assertEquals(0f, lineWritten(0.2f, 1), 1e-4f)
        assertEquals(1f, lineWritten(0.4f, 1), 1e-4f); assertEquals(0f, lineWritten(0.4f, 2), 1e-4f)
        assertEquals(1f, lineWritten(0.6f, 2), 1e-4f)
        assertEquals(0.5f, lineWritten(0.1f, 0), 1e-4f) // half way through its turn, half written
        var before = floatArrayOf(0f, 0f, 0f)
        for (i in 0..200) {
            val phase = i / 200f
            val now = FloatArray(3) { lineWritten(phase, it) }
            assertTrue("a later line ahead of an earlier one at $phase", now[0] >= now[1] && now[1] >= now[2])
            for (line in 0..2) {
                assertTrue("line $line went backwards at $phase", now[line] >= before[line])
                assertTrue(now[line] in 0f..1f)
            }
            before = now
        }
    }

    @Test
    fun `the written lines rest, then clear before the next round begins`() {
        for (line in 0..2) assertEquals(1f, lineWritten(0.75f, line), 0f)
        assertEquals(1f, linesInk(0f), 0f)
        assertEquals(1f, linesInk(0.84f), 1e-4f)
        assertTrue(linesInk(0.92f) > 0.2f && linesInk(0.92f) < 0.8f)
        // Nothing shows at the very end and nothing at the very start, so the round joins up without a jump.
        assertEquals(0f, linesInk(1f), 1e-4f)
        for (line in 0..2) assertEquals(0f, lineWritten(0f, line) * linesInk(0f), 0f)
    }

    @Test
    fun `in steps a whole line is added each time and then it starts over`() {
        assertEquals(listOf(0, 1, 2, 3, 0, 1, 2, 3, 0), (0..8).map { linesAtStep(it) })
        // A whole round in steps takes about as long as a smooth one.
        assertTrue(4 * WRITE_STEP_MS in 1200L..1800L && WRITE_ROUND_MS in 1200f..1800f)
    }

    @Test
    fun `the rule goes out along its line and comes back the same way`() {
        val oneWay = 1100f
        assertEquals(0f, ruleAt(0f, oneWay), 0f)
        assertEquals(0.5f, ruleAt(oneWay / 2f, oneWay), 1e-4f)
        assertEquals(1f, ruleAt(oneWay, oneWay), 1e-4f)
        assertEquals(0f, ruleAt(2f * oneWay, oneWay), 1e-3f)
        assertEquals(0.5f, ruleAt(3.5f * oneWay, oneWay), 1e-3f) // still going after many rounds
        var before = 0f
        for (i in 0..110) {
            val ms = i * 10f
            val at = ruleAt(ms, oneWay)
            assertTrue(at in 0f..1f)
            assertTrue("it went back on the way out at $ms", at >= before - 1e-5f)
            assertEquals("the way back is not the way out at $ms", at, ruleAt(2f * oneWay - ms, oneWay), 1e-3f)
            before = at
        }
        // It eases: slower at the ends than in the middle.
        assertTrue(ruleAt(110f, oneWay) < 0.1f && ruleAt(990f, oneWay) > 0.9f)
        // Nonsense in, home out.
        assertEquals(0f, ruleAt(-500f, oneWay), 0f)
        assertEquals(0f, ruleAt(500f, 0f), 0f)
    }

    @Test
    fun `in steps the rule hops out in four and back in four`() {
        assertEquals(listOf(0f, 0.25f, 0.5f, 0.75f, 1f, 0.75f, 0.5f, 0.25f, 0f, 0.25f), (0..9).map { ruleAtStep(it) })
    }

    @Test
    fun `a quick fetch still shows its mark for the least time`() {
        assertEquals(FETCH_MIN_SHOWN_MS, holdLeftMs(0L))
        assertEquals(FETCH_MIN_SHOWN_MS - 200L, holdLeftMs(200L))
        assertEquals(0L, holdLeftMs(FETCH_MIN_SHOWN_MS))
        assertEquals(0L, holdLeftMs(8_000L)) // a slow fetch ends its mark at once
        assertEquals(FETCH_MIN_SHOWN_MS, holdLeftMs(-40L)) // a clock that stepped back never waits longer than the least time
    }

    @Test
    fun `the headline stays only when its story is already on the page`() {
        HeadlineHeld.clear()
        // A story that opens straight into fetching arrives the usual way.
        assertFalse(HeadlineHeld.stays("a", loading = true))
        HeadlineHeld.enter("a", loading = false) // its feed text is showing
        assertTrue(HeadlineHeld.stays("a", loading = true)) // the fetching page drawn over it
        assertFalse(HeadlineHeld.stays("a", loading = false)) // feed text straight to full text: as before
        HeadlineHeld.enter("a", loading = true)
        assertTrue(HeadlineHeld.stays("a", loading = false)) // the page that follows the fetching one
        assertFalse(HeadlineHeld.stays("b", loading = true)) // another story
        assertFalse(HeadlineHeld.stays("b", loading = false))
        HeadlineHeld.leave("a", loading = false)
        assertTrue(HeadlineHeld.stays("a", loading = true)) // the fetching page itself is still there
        HeadlineHeld.leave("a", loading = true)
        assertFalse(HeadlineHeld.stays("a", loading = true))
        assertFalse(HeadlineHeld.stays("a", loading = false))
        // Leaving once too often never counts below nothing.
        HeadlineHeld.leave("a", loading = true)
        HeadlineHeld.enter("a", loading = true)
        assertTrue(HeadlineHeld.stays("a", loading = false))
        HeadlineHeld.clear()
    }

    @Test
    fun `the reading time is kept for the story it was shown for`() {
        HeadlineHeld.clear()
        assertNull(HeadlineHeld.minutesFor("a"))
        HeadlineHeld.noteMinutes("a", 6)
        assertEquals(6, HeadlineHeld.minutesFor("a"))
        assertNull(HeadlineHeld.minutesFor("b"))
        // The pages of the stories either side are drawn too and note theirs: the open story's stays.
        HeadlineHeld.noteMinutes("b", null)
        HeadlineHeld.noteMinutes("c", 2)
        assertEquals(6, HeadlineHeld.minutesFor("a"))
        assertNull(HeadlineHeld.minutesFor("b"))
        HeadlineHeld.noteMinutes("a", 9) // the full text is longer
        assertEquals(9, HeadlineHeld.minutesFor("a"))
        // Only the last dozen stories are kept.
        for (i in 0 until 40) HeadlineHeld.noteMinutes("s$i", i)
        assertNull(HeadlineHeld.minutesFor("a"))
        assertNull(HeadlineHeld.minutesFor("s27"))
        assertEquals(28, HeadlineHeld.minutesFor("s28"))
        assertEquals(39, HeadlineHeld.minutesFor("s39"))
        // Lede (25 Dec): so is a notice's short headline; it jumped to the long one while the document's words were looked for.
        HeadlineHeld.noteHeading("a", "Interview notice")
        assertEquals("Interview notice", HeadlineHeld.headingFor("a"))
        assertNull(HeadlineHeld.headingFor("b"))
        HeadlineHeld.clear()
        assertNull(HeadlineHeld.headingFor("a"))
    }

    @Test
    fun `thick-lined icons get 18 dp of ink, the others 20 and an arrow 15`() {
        // Material's headphones and page fill three quarters of their 24 dp box: left at 24 they are 18 dp of ink.
        assertEquals(24.dp, barIconBox(Icons.Outlined.Headphones.name, 0.75f))
        assertEquals(24.dp, barIconBox(Icons.AutoMirrored.Outlined.Article.name, 0.75f))
        // The filled page shown once the article is whole is the same size, so the icon doesn't jump.
        assertEquals(barIconBox(Icons.AutoMirrored.Outlined.Article.name, 0.75f), barIconBox(Icons.AutoMirrored.Filled.Article.name, 0.75f))
        assertEquals(20f / 0.8f, barIconBox(Icons.Outlined.StarOutline.name, 0.8f).value, 1e-3f)
        assertEquals(20f / 0.875f, barIconBox(Icons.Outlined.AutoAwesome.name, 0.875f).value, 1e-3f)
        assertEquals(30.dp, barIconBox("Rounded.KeyboardArrowDown", 0.5f))
        assertEquals(30.dp, barIconBox("AutoMirrored.Rounded.ChevronRight", 0.5f))
        assertEquals(24.dp, barIconBox("Outlined.Anything", 0f)) // could not be measured: the usual box
        assertEquals(32.dp, barIconBox("Outlined.Tiny", 0.3f)) // never bigger than 32
        assertEquals(18.dp, barIconBox("Outlined.Full", 1.25f)) // never smaller than 18
    }
}
