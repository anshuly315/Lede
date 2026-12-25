package me.ash.reader.brief.screens

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.core.app.ApplicationProvider
import me.ash.reader.brief.reading.ArticleBarPreview
import me.ash.reader.brief.ui.contrastRatio
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Lede (owner, 25 Dec: "in expressive the article bottom bar circle is different colored"): the ring round the next-story
 * arrow is drawn in the arrow's own ink. It was whitish round a black arrow on his blue bar. The bar's sample is drawn
 * by the same rule, and its buttons have names.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = android.app.Application::class, qualifiers = "w411dp-h800dp-xhdpi")
class BarRingTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val blue = Color(0xFF447CF1)

    @Test fun theRing_isTheArrowsColour() {
        BriefStyle.setPaper(context, false)
        BriefStyle.setDesign(context, DesignStyle.Expressive)
        compose.setContent { MaterialTheme(lightColorScheme(primaryContainer = blue, onPrimaryContainer = Color.White)) { ArticleBarPreview() } }
        compose.waitForIdle()
        val map = compose.onNodeWithContentDescription("Next story (moves up)").captureToImage().toPixelMap()
        val ring = map[map.width / 2, 2]
        // The arrow: the pixel in the inner half that differs most from the bar.
        val inner = (map.width / 4 until map.width * 3 / 4).flatMap { x -> (map.height / 4 until map.height * 3 / 4).map { y -> map[x, y] } }
        val arrow = inner.maxBy { contrastRatio(it, blue) }
        assertEquals("both darker than the bar", arrow.luminance() < blue.luminance(), ring.luminance() < blue.luminance())
        assertTrue("ring $ring, arrow $arrow", contrastRatio(ring, blue) >= 4.5f)
    }

    @Test fun everySampleButton_hasAName() {
        compose.setContent { MaterialTheme { ArticleBarPreview() } }
        listOf("Read aloud", "Full article", "Next story (moves up)", "AI summary", "Star").forEach { compose.onNodeWithContentDescription(it).assertExists() }
    }
}
