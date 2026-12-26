package me.ash.reader.brief.reading

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lede (audit, 26 Dec, F78 and F79): stories without a title of their own, and titles that turn their line back to front. */
class StoryTitleTest {
    @Test fun aTitleStaysAsItIs() {
        assertEquals("Rain, again", StoryTitle.of("Rain, again", "<p>It rained.</p>"))
        assertEquals("मुंबई में बारिश", StoryTitle.of("मुंबई में बारिश", null))
        assertEquals("שלום עולם", StoryTitle.of("שלום עולם", null))
    }

    @Test fun noTitle_theFirstWords() {
        assertEquals("Saw a kingfisher today.", StoryTitle.of(null, "<p>Saw a <b>kingfisher</b> today.</p>"))
        assertEquals("Saw a kingfisher today.", StoryTitle.of("", "<p>Saw a kingfisher today.</p>"))
        assertEquals("only blanks", "Saw a kingfisher today.", StoryTitle.of(" \u00A0\u200B ", "<p>Saw a kingfisher today.</p>"))
    }

    @Test fun aLongPost_isCutBetweenWords() {
        val post = "<p>" + "word ".repeat(60) + "</p>"
        val title = StoryTitle.of(null, post)!!
        assertTrue(title, title.length <= 91 && title.endsWith("word\u2026"))
        val oneWord = StoryTitle.of(null, "x".repeat(300))!!
        assertEquals(91, oneWord.length)
        val hindi = StoryTitle.of(null, "नमस्ते दुनिया ".repeat(20))!!
        assertTrue(hindi, hindi.length <= 91 && (hindi.endsWith("दुनिया\u2026") || hindi.endsWith("नमस्ते\u2026")))
    }

    @Test fun neither_leavesTheFeedsName() {
        assertNull(StoryTitle.of(null, null))
        assertNull(StoryTitle.of("  ", "<p><img src=\"a.png\"></p>"))
    }

    @Test fun marksThatTurnTheLine_comeOff() {
        assertEquals("Prices fall gnp.exe", StoryTitle.of("Prices fall \u202Egnp.exe", null))
        assertEquals("a b", StoryTitle.of("\u2066a\u2069 \u202Ab\u202C", null))
    }
}
