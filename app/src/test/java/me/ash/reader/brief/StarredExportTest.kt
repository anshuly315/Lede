package me.ash.reader.brief

import me.ash.reader.brief.backup.StarredExport
import me.ash.reader.brief.backup.StarredExport.Format
import me.ash.reader.brief.backup.StarredExport.Row
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StarredExportTest {
    private val rows = listOf(
        Row("A [bracketed] title", "https://example.org/a b", "Feed, One", "Ann", 1_764_547_200_000, "He said \"hi\"\nand left"),
        Row("=SUM(A1)", "https://example.org/b", "Feed Two", null, 0, ""),
    )

    @Test
    fun markdown() {
        val md = StarredExport.build(rows, Format.Markdown, now = 0)
        assertTrue(md, md.startsWith("# Starred articles\n\n_2 articles, exported from Lede on "))
        assertTrue(md, md.contains("- [A \\[bracketed\\] title](https://example.org/a%20b)  \n  Feed, One · Ann · "))
        assertTrue(md, md.contains("- [=SUM(A1)](https://example.org/b)  \n  Feed Two · "))
    }

    @Test
    fun csv() {
        val lines = StarredExport.build(rows, Format.Csv).split("\r\n")
        assertEquals("Title,Link,Feed,Author,Date,Summary", lines[0])
        assertTrue(lines[1], lines[1].startsWith("\"A [bracketed] title\",\"https://example.org/a b\",\"Feed, One\",\"Ann\","))
        assertTrue(lines[1], lines[1].endsWith("\"He said \"\"hi\"\" and left\""))
        // A cell that a spreadsheet would run as a formula is held back.
        assertTrue(lines[2], lines[2].startsWith("\"'=SUM(A1)\","))
    }

    @Test
    fun json() {
        val text = StarredExport.build(rows, Format.Json)
        val back = kotlinx.serialization.json.Json.decodeFromString<List<Row>>(text)
        assertEquals(rows, back)
    }
}
