package me.ash.reader.brief.stats

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.materialkolor.PaletteStyle
import me.ash.reader.brief.ui.ColourLook
import me.ash.reader.brief.ui.ThemeColorSource
import me.ash.reader.brief.ui.contrastRatio
import me.ash.reader.brief.ui.previewColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Lede (25 Dec): the recap and week cards on Reading stats. On the Lede blue the bars were 1.2:1 against their card and
 * the small words 3:1, seen only once a test phone's clock was moved into January.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = android.app.Application::class)
class StatsInkTest {
    @get:Rule val compose = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    /** Every colour look, the Lede colours, and six picked colours in every Material style, by day and by night. */
    private fun schemes(): Map<String, ColorScheme> = buildMap {
        for (dark in listOf(false, true)) {
            put("Lede dark=$dark", previewColorScheme(context, ThemeColorSource.Lede, dark, PaletteStyle.TonalSpot, 0.0))
            for (look in ColourLook.entries) put("${look.name} dark=$dark", previewColorScheme(context, ThemeColorSource.Look(look), dark, PaletteStyle.TonalSpot, 0.0))
            for (seed in listOf(0xFF2D7FF9, 0xFFF25200, 0xFF1F8A4C, 0xFFFFC107, 0xFF6D4BD8, 0xFF777777)) for (style in PaletteStyle.entries) {
                put("${seed.toString(16)} $style dark=$dark", previewColorScheme(context, ThemeColorSource.Seed(Color(seed)), dark, style, 0.0))
            }
        }
    }

    @Test
    fun everyWordAndBarShowsOnItsCard_inEveryColour() {
        val faults = buildList {
            schemes().forEach { (name, scheme) ->
                listOf("card" to statsInk(scheme), "picture" to statsPictureInk(scheme)).forEach { (where, i) ->
                    fun need(what: String, a: Color, b: Color, min: Float) {
                        val got = contrastRatio(a, b)
                        if (got < min - 0.01f) add("$name, $where: $what $got, needs $min")
                    }
                    need("words", i.ink, i.fill, 4.5f)
                    need("words on a tile", i.ink, i.tile, 4.5f)
                    need("quiet words", i.quiet, i.fill, 4.5f)
                    need("quiet words on a tile", i.quiet, i.tile, 4.5f)
                    need("bars", i.mark, i.fill, 3f)
                    need("words on the badge", i.onMark, i.mark, 3f)
                }
            }
        }
        assertEquals(faults.joinToString("\n"), 0, faults.size)
    }

    @Test
    fun onTheLedeBlue_theBarsTakeTheWordsColour() {
        val lede = previewColorScheme(context, ThemeColorSource.Lede, false, PaletteStyle.TonalSpot, 0.0)
        assertTrue("the accent is lost on the card", contrastRatio(lede.primary, lede.primaryContainer) < 1.5f)
        assertEquals(lede.onPrimaryContainer, statsInk(lede).mark)
    }

    @Test
    fun aLongFeedNameGivesWay_notItsCount() {
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(300.dp).testTag("list")) {
                    RowList(listOf(topFeedRow("The Rather Long Name of a Travelling Food Newspaper", 128)), rememberStatsInk())
                }
            }
        }
        val count = compose.onNodeWithText(" · 128").getUnclippedBoundsInRoot()
        val list = compose.onNodeWithTag("list").getUnclippedBoundsInRoot()
        assertTrue("$count in $list", count.right <= list.right && count.right - count.left > 20.dp)
    }
}
