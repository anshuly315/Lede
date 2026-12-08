package me.ash.reader.infrastructure.rss

import me.ash.reader.infrastructure.rss.provider.greader.GoogleReaderAPI.Companion.isValidItemId
import me.ash.reader.infrastructure.rss.provider.greader.GoogleReaderAPI.Companion.shortId
import me.ash.reader.infrastructure.rss.provider.greader.GoogleReaderAPI.Companion.wireId
import me.ash.reader.ui.ext.dollarLast
import org.junit.Assert.assertEquals
import org.junit.Test

class GoogleReaderIdTest {
    @Test
    fun testParse() {
        assertEquals(
            "tag:google.com,2005:reader/item/5d0cfa30041d4348".shortId,
            "6705009029382226760",
        )

        assertEquals(
            "tag:google.com,2005:reader/item/024025978b5e50d2".shortId,
            "162170919393841362",
        )

        assertEquals(
            "tag:google.com,2005:reader/item/fb115bd6d34a8e9f".shortId,
            "-355401917359550817",
        )
    }

    /** Lede: The Old Reader's 24-character item numbers stay text, and both forms meet as one. */
    @Test
    fun testOldReaderIds() {
        val long = "tag:google.com,2005:reader/item/00157a17b192950b65be3791"
        val bare = "00157a17b192950b65be3791"
        assertEquals(true, long.isValidItemId())
        assertEquals(true, bare.isValidItemId())
        assertEquals(bare, long.shortId)
        assertEquals(bare, bare.shortId)
        assertEquals(long, bare.wireId)
        assertEquals(long, long.wireId)
        assertEquals("6705009029382226760", "6705009029382226760".wireId)
    }

    @Test
    fun testConvert() {
        assertEquals("17$128849041293".dollarLast(), "128849041293")
    }
}
