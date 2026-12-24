package me.ash.reader.brief.looks

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lede (audit, 24 Dec, accessibility): what a screen reader is told on the first-run pages. Found by walking a first
 * start on the emulator and reading the accessibility tree: a picked topic only looked picked, and the three small
 * phone previews on Pick your style offered their own Skip, Begin and Restore as buttons that do nothing.
 * These read the sources, as the other guards do: the fault was in how the pages are written.
 */
class FirstRunAccessTest {
    private val looks: File = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }.resolve("me/ash/reader/brief/looks")
    private fun text(name: String) = looks.resolve(name).readText()

    @Test fun aPickedTopic_isReadOutAsPicked_inAllThreeLooks() {
        val toggles = mapOf("ClassicTour.kt" to 1, "EinkTour.kt" to 1, "ExpressiveTour.kt" to 2)
        for ((file, cells) in toggles) {
            val source = text(file)
            assertEquals(
                "$file: every topic cell says whether it is picked",
                cells,
                Regex("""\.toggleable\(value = on, enabled = !f\.preview, role = Role\.Checkbox\) \{[^}]*onToggle\(interest\.key\)""").findAll(source).count(),
            )
            assertFalse(
                "$file: a topic cell that is only tappable tells a screen reader nothing about being picked",
                Regex("""\.clickable\([^)]*\) \{[^}]*onToggle\(interest\.key\)""").containsMatchIn(source),
            )
        }
    }

    @Test fun thePreviewsOnPickYourStyle_areNotOfferedAsButtons_andTheTabsSayWhichIsChosen() {
        val source = text("StylePicker.kt")
        val card = source.substringAfter("HorizontalPager(").substringBefore("StylePreview(s, cardW)")
        assertTrue("the preview card clears what a screen reader would see inside it", ".clearAndSetSemantics { }" in card)
        assertTrue(
            "the clearing comes before the card's own tap, so the card is passed over too (the tabs below do the same)",
            card.indexOf(".clearAndSetSemantics { }") < card.indexOf(".clickable {"),
        )
        assertTrue("the three look tabs are read out as tabs, with the chosen one", ".selectable(selected = on, role = Role.Tab)" in source)
    }

    @Test fun theToursPageMarks_haveNames() {
        val source = looks.resolveSibling("tour/LedeTourPages.kt").readText()
        val marks = source.substringAfter("repeat(tourPages.size) { i ->").substringBefore(".padding(vertical = 14.dp)")
        assertTrue("each mark is named for its page and says whether it is the one shown", "contentDescription = \"Page \${i + 1} of \${tourPages.size}\"; selected = here" in marks)
        assertTrue("the name comes before the tap, so both belong to the same item", marks.indexOf(".semantics {") < marks.indexOf(".clickable("))
    }
}
