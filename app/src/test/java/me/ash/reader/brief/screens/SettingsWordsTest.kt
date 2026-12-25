package me.ash.reader.brief.screens

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import java.io.File
import me.ash.reader.brief.ai.AiActions
import me.ash.reader.brief.ai.SummaryStyle
import me.ash.reader.brief.reading.TextSettingsSheet
import me.ash.reader.brief.ui.ChoiceRow
import me.ash.reader.brief.ui.LedeActionCard
import me.ash.reader.brief.ui.LedeCardButton
import me.ash.reader.brief.ui.LedeCardColumn
import me.ash.reader.brief.ui.LedeValuePill
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.ui.component.base.Banner
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.page.settings.SelectableSettingGroupItem
import me.ash.reader.ui.page.settings.SettingItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Lede (owner, 25 Dec: "some summaries and descriptions in the settings get cut off"): the rows and cards the settings
 * are made of show their words whole, at the owner's phone width, also in large type. And the words stay short.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = android.app.Application::class, qualifiers = "w405dp-h2400dp-xxhdpi")
class SettingsWordsTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val long = "Off: always Short and Normal, no choices shown. On: a length and style pill in the summary box and style chips in the full sheet. Holding the AI label in the box also switches it, and so does this row."

    /** Every text on the screen that ends before its last word, with what is missing. */
    private fun cut(): List<String> = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().mapNotNull { node ->
        val laid = mutableListOf<TextLayoutResult>().also { node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(it) }.first()
        val text = laid.layoutInput.text.text
        text.drop(laid.getLineEnd(laid.lineCount - 1, visibleEnd = true)).trim().ifEmpty { null }?.let { "$text: $it" }
    }

    private fun shownWhole(scale: Float) {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) {
                MaterialTheme {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        SettingItem(title = "Two columns of stories on wide screens", desc = long, onClick = {}) { RYSwitch(activated = true) {} }
                        ChoiceRow(title = "In the article, on its own", selected = true, shape = RectangleShape, onClick = {}, subtitle = long)
                        SelectableSettingGroupItem(title = "Backup and moving to another phone", desc = long, onClick = {})
                        Banner(title = "A heading of some length", desc = long, icon = Icons.Outlined.Star)
                        LedeCardColumn {
                            LedeActionCard(icon = Icons.Outlined.Star, title = "Export starred articles", desc = long) {
                                LedeValuePill("Markdown") {}
                                LedeCardButton(Icons.Outlined.Star, "Export", {})
                            }
                            LedeActionCard(icon = Icons.Outlined.Star, title = "Refresh on its own", desc = long) { LedeValuePill("Every 30 minutes") {} }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(emptyList<String>(), cut())
    }

    @Test fun inExpressive_nothingIsCut() { BriefStyle.setDesign(context, DesignStyle.Expressive); shownWhole(1f) }

    @Test fun inClassic_nothingIsCut() { BriefStyle.setDesign(context, DesignStyle.Classic); shownWhole(1f) }

    @Test fun inLargeType_nothingIsCut() { BriefStyle.setDesign(context, DesignStyle.Expressive); shownWhole(1.5f) }

    /** The article page's own text sheet: "Matches the look (Google Sans Flex)" ended after its G. */
    @Test fun theTextSheet_isWhole() {
        BriefStyle.setDesign(context, DesignStyle.Expressive)
        compose.setContent { MaterialTheme { TextSettingsSheet(onDismiss = {}, onAllSettings = {}) } }
        compose.waitForIdle()
        compose.onNodeWithText("Matches the look", substring = true).assertExists()
        assertEquals(emptyList<String>(), cut())
    }

    /** Beside one button the words keep their place; two buttons go under them, and stay in line with the other cards' buttons. */
    @Test fun twoButtons_goUnderTheWords() {
        BriefStyle.setDesign(context, DesignStyle.Expressive)
        compose.setContent {
            MaterialTheme {
                LedeCardColumn {
                    LedeActionCard(icon = Icons.Outlined.Star, title = "Save settings", desc = "Look, reading, AI and filters") { LedeCardButton(Icons.Outlined.Star, "Save", {}) }
                    LedeActionCard(icon = Icons.Outlined.Star, title = "Export starred articles", desc = "A list you can open in other apps") {
                        LedeValuePill("Markdown") {}
                        LedeCardButton(Icons.Outlined.Star, "Export", {})
                    }
                }
            }
        }
        val save = compose.onNodeWithText("Save", useUnmergedTree = true).getBoundsInRoot()
        val words = compose.onNodeWithText("Look, reading, AI and filters", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("Save stands beside its words", save.left > words.right && save.top < words.bottom)
        val export = compose.onNodeWithText("Export", useUnmergedTree = true).getBoundsInRoot()
        val starred = compose.onNodeWithText("A list you can open in other apps", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("Export goes under its words", export.top > starred.bottom)
        assertTrue("$save $export", kotlin.math.abs((export.right - save.right).value) < 12f)
        assertTrue("the words have the card's width", starred.bottom - starred.top < 24.dp) // one line
    }

    /** Lede's own AI actions and summary styles say what they give you (the long instruction is a tap away); your own words show as written. */
    @Test fun instructions_haveAPlainLine() {
        val all = AiActions.defaults + AiActions.templates.flatMap { it.second }
        assertEquals(emptyList<String>(), all.filter { val line = AiActions.line(it); line == it.prompt || line.length > 70 }.map { it.name })
        assertEquals("Only the names.", AiActions.line(all.first().copy(prompt = "Only the names.")))
        assertEquals(emptyList<String>(), SummaryStyle.entries.filter { it != SummaryStyle.Normal && it.says.length !in 10..70 }.map { it.label })
        assertEquals(SummaryStyle.Bullets.says, SummaryStyle.line(context, SummaryStyle.Bullets))
        SummaryStyle.setPrompt(context, SummaryStyle.Bullets, "Two points, no more.")
        assertEquals("Two points, no more.", SummaryStyle.line(context, SummaryStyle.Bullets))
        SummaryStyle.setPrompt(context, SummaryStyle.Bullets, null)
    }

    /** A row's description, in the code: short enough for three lines beside a switch. (Prompts and notes are longer.) */
    @Test fun descriptions_stayShort() {
        val root = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val tooLong = root.walkTopDown().filter { it.extension == "kt" }.flatMap { file ->
            Regex("""\bdesc = "((?:[^"\\]|\\.)*)"""").findAll(file.readText()).map { it.groupValues[1] }.filter { it.length > 90 }.map { "${file.name}: $it" }
        }.toList()
        assertEquals("say it in 90 letters", emptyList<String>(), tooLong)
    }
}
