package me.ash.reader.brief.search

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Lede (26 Dec): the settings search has a list of its own, and three of its results led to settings that had been renamed or
 * joined to others since: the page opened and showed nothing. (Whether each one also comes up on its page is tried on a
 * device by the debug build's SearchWalk.)
 */
class SettingsSearchListTest {
    private val main: File = listOf(File("src/main"), File("app/src/main")).first { it.isDirectory }

    private val code by lazy { main.resolve("java").walk().filter { it.extension == "kt" && it.name != "SettingsIndex.kt" && it.name != "SettingsSearch.kt" }.joinToString("\n") { it.readText() } }
    private val words by lazy {
        val words = mutableMapOf<String, MutableList<String>>()
        for (file in main.resolve("res/values").listFiles().orEmpty().filter { it.extension == "xml" })
            for (m in Regex("""<string name="([^"]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL).findAll(file.readText()))
                words.getOrPut(m.groupValues[2].replace("\\'", "'").replace("&amp;", "&").replace("\\\"", "\"").trim('"')) { mutableListOf() } += m.groupValues[1]
        words
    }

    /** Whether the app's code still has these words, written out or as one of its texts. */
    private fun inUse(title: String) =
        "\"" + title.replace("\"", "\\\"") + "\"" in code || words[title].orEmpty().any { Regex("""R\.string\.$it\b""").containsMatchIn(code) }

    @Test fun everySettingItOffers_isStillCalledThat() {
        val gone = SettingsIndex.extras.filterNot { it.isPage }.map { it.title }.filterNot(::inUse)
        assertEquals("settings the search offers under a name nothing has any more", emptyList<String>(), gone)
    }

    /** Lede (26 Dec): a setting that isn't on its page yet leads to the row that brings it out, so that row must still be called that too. */
    @Test fun theRowShownInstead_isStillCalledThat() {
        val under = SettingsIndex.extras.mapNotNull { it.under }.distinct()
        assertEquals("rows the search shows instead, under a name nothing has any more", emptyList<String>(), under.filterNot(::inUse))
    }

    /** Lede (26 Dec): what lies under a held row is only there once the row is open, and it opens for the names it lists. Two were missing. */
    @Test fun theHeldListRow_opensForEverySettingTheSearchPlacesUnderIt() {
        val names = Regex("""rememberHoldOpen\(listOf\((.*?)\)\)""").findAll(code).joinToString { it.groupValues[1] }
        val held = SettingsIndex.extras.filter { it.path.endsWith("Article display mode (hold)") }.map { it.title }
        assertEquals("the test looks at them", 5, held.size)
        assertEquals(emptyList<String>(), held.filterNot { "\"" + it.replace("\"", "\\\"") + "\"" in names })
    }

    @Test fun noSettingIsOfferedTwiceOnOnePage() {
        val twice = SettingsIndex.extras.groupBy { it.route to it.title }.filterValues { it.size > 1 }.keys.map { it.second }
        assertEquals(emptyList<String>(), twice)
    }
}
