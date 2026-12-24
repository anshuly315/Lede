package me.ash.reader.brief.reading

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** Lede (24 Dec): a summary a feed escaped twice is shown without its leftover "&nbsp;" and "&amp;". */
class SummaryTextTest {
    @Test
    fun leftoverEntities_areShownAsTheirCharacters() {
        assertEquals("Trading volumes surged sharply.", "Trading volumes surged sharply.&nbsp;".shownSummary())
        assertEquals("AT&T and \"friends\" won't say", "AT&amp;T and &quot;friends&quot; won&#39;t say".shownSummary())
        assertEquals("one two", "one&nbsp;&nbsp;two".shownSummary())
        assertEquals("5 < 6 > 4", "5 &lt; 6 &gt; 4".shownSummary())
    }

    @Test
    fun anOrdinarySummary_isLeftExactlyAsItIs() {
        val plain = "Shares rose 7.5% to \u20b9462 on Thursday; volumes surged."
        assertSame(plain, plain.shownSummary())
        val amp = "Marks & Spencer; then more"
        assertEquals(amp, amp.shownSummary())
        assertEquals("", "".shownSummary())
    }
}
