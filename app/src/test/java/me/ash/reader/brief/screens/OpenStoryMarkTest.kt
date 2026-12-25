package me.ash.reader.brief.screens

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import java.util.Date
import me.ash.reader.brief.ui.adaptive.LocalDeskOpenId
import me.ash.reader.brief.ui.style.BriefLook
import me.ash.reader.brief.ui.style.ListMode
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.ui.page.home.flow.LocalLeadStoryCard
import me.ash.reader.ui.page.home.flow.SwipeableArticleItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Lede (25 Dec): the story open beside the list is marked in the list. The mark was drawn behind the row's own solid colour. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = android.app.Application::class, qualifiers = "w1280dp-h800dp-mdpi")
class OpenStoryMarkTest {
    @get:Rule val compose = createComposeRule()

    private fun story(id: String) = ArticleWithFeed(
        Article(id = id, date = Date(0), title = "Bakers share a bread recipe", rawDescription = "", shortDescription = "", link = "https://example.org/$id", feedId = "f1", accountId = 1)
            .apply { dateString = "8:00" },
        Feed(id = "f1", name = "Example", url = "https://example.org/feed.xml", groupId = "g1", accountId = 1),
    )

    /** The colour each row has near its right end, half way down (no text or picture there). */
    private fun colours(card: Boolean): Pair<Color, Color> {
        BriefLook.setMode(ApplicationProvider.getApplicationContext<Context>(), ListMode.Text)
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalDeskOpenId provides "open", LocalLeadStoryCard provides card) {
                    Column(Modifier.width(600.dp).verticalScroll(rememberScrollState())) {
                        listOf("open", "other").forEach { Box(Modifier.testTag(it)) { SwipeableArticleItem(story(it)) } }
                    }
                }
            }
        }
        compose.waitForIdle()
        fun at(tag: String) = compose.onNodeWithTag(tag).captureToImage().toPixelMap().let { it[it.width - 40, it.height / 2] }
        return at("open") to at("other")
    }

    @Test fun aRow() { val (open, other) = colours(card = false); assertNotEquals(other, open) }
    @Test fun aCard() { val (open, other) = colours(card = true); assertNotEquals(other, open) }

    @Test fun bothAreMarkedInTheSameColour() {
        val (open, _) = colours(card = true)
        val scheme = androidx.compose.material3.lightColorScheme()
        fun mix(a: Float, b: Float) = a + (b - a) * 0.55f
        assertEquals(mix(scheme.surface.red, scheme.secondaryContainer.red), open.red, 0.01f)
        assertEquals(mix(scheme.surface.blue, scheme.secondaryContainer.blue), open.blue, 0.01f)
    }
}
