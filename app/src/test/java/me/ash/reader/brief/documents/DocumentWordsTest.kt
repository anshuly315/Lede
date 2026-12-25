package me.ash.reader.brief.documents

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lede (owner, 25 Dec): the words of a PDF put back into paragraphs, and what its file is called. */
class DocumentWordsTest {
    @Test fun lines_becomeParagraphs_andPageNumbersGo() {
        val story = DocumentText.story(listOf(
            "NOTICE\nAll candidates are informed that the interview for the post of senior\nresident will be held in the main hall of the hospital on the date given\nbelow.\n1. Bring the original papers.\n2. Come before nine.\nPage 1 of 2",
            "The result will be put up on the website of the hospital after the inter-\nview is over.\nPage 2 of 2",
        ))
        assertEquals(
            "<p><b>NOTICE</b></p><p>All candidates are informed that the interview for the post of senior resident will be held in the main hall of the hospital on the date given below.</p>" +
                "<p>1. Bring the original papers.</p><p>2. Come before nine.</p><p>The result will be put up on the website of the hospital after the interview is over.</p>",
            story,
        )
    }

    @Test fun aLetterhead_isSaidOnce() {
        val story = DocumentText.story((1..4).map { "City Hospital, Main Road\nThe words of page number $it, which are quite different from the others.\n- $it -" })
        assertEquals(1, Regex("City Hospital, Main Road").findAll(story).count())
        assertEquals(4, Regex("The words of page number").findAll(story).count())
    }

    /** A table's rows, numbered but without a full stop, ran into each other (AIIMS Jodhpur's list of posts, on the phone). */
    @Test fun aTablesNumberedRows_standApart() {
        val rows = listOf("23 Nuclear Medicine 0 0 0 0 0 1 0 0 0 0 0 0 0 0", "24 Obstetrics and Gynaecology 0 0 0 0 0 1 0 0 0", "25 Ophthalmology 0 0 0 0 0 0 0 0 0 1 0 1 0 0 2")
        assertEquals(rows.joinToString("") { "<p>$it</p>" }, DocumentText.story(listOf(rows.joinToString("\n"))))
        // A number that happens to begin a line of running words is no row.
        assertEquals(
            "<p>Candidates who joined the course before the end of the year and hold 40 Marks or more may apply for it again.</p>",
            DocumentText.story(listOf("Candidates who joined the course before the end of the year and hold\n40 Marks or more may apply for it again.")),
        )
    }

    @Test fun aScan_hasNoWords() = assertEquals("", DocumentText.story(listOf("", "  \n ", "- 3 -")))

    @Test fun marksInTheWords_stayWords() = assertTrue(DocumentText.story(listOf("Marks < 40 & > 20 are a pass in the first part.")).contains("&lt; 40 &amp; &gt; 20"))

    @Test fun aPdf_isKnownByItsFirstBytes() {
        fun isPdf(s: String) = s.toByteArray().let { DocumentFiles.isPdf(it, it.size) }
        assertTrue(isPdf("%PDF-1.7\n…"))
        assertTrue("some have a few strays first", isPdf("\r\n\r\n%PDF-1.4"))
        assertFalse(isPdf("<!doctype html><html><body>Please sign in</body></html>"))
        assertFalse(isPdf(""))
    }

    @Test fun aSharedCopy_hasANamePeopleCanRead() {
        assertEquals("Result 04 2025, Senior Resident.pdf", DocumentFiles.fileName("Result: 04/2025, Senior Resident?"))
        assertEquals("परिणाम 2025.pdf", DocumentFiles.fileName("परिणाम 2025"))
        assertEquals("Document.pdf", DocumentFiles.fileName("???"))
        assertTrue(DocumentFiles.fileName("A long title of a notice ".repeat(12)).length <= 84)
        assertEquals("Interview Notice 1", DocumentActivity.nameIn("https://h.in/a/Interview%20Notice_1.pdf?v=2"))
        assertEquals("C++ paper", DocumentActivity.nameIn("https://h.in/a/C++%20paper.pdf"))
    }
}
