package me.ash.reader.brief.reading

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.security.MessageDigest
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import me.ash.reader.brief.discover.RedditPosts
import me.ash.reader.domain.model.article.Article
import me.ash.reader.infrastructure.rss.ReaderCacheHelper
import me.ash.reader.infrastructure.rss.RssHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verifyBlocking
import org.mockito.kotlin.wheneverBlocking
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Lede (26 Dec): what counts as a full article. An empty one took the place of the feed's own text, and stayed there. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class FullArticleTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val rss = mock<RssHelper>()
    private val helper by lazy { ReaderCacheHelper(context, Dispatchers.IO, rss, mock(), mock()) }

    private val story = "<div><p>" + "The story, told in full. ".repeat(40) + "</p></div>"
    private val empty = "<div id=\"readability-page-1\"><p> </p><span></span></div>"

    private fun article(link: String, text: String = "<p>What the feed says.</p>") =
        Article(id = "1$" + link.hashCode(), date = Date(0), title = "t", rawDescription = text, shortDescription = "", link = link, feedId = "f", accountId = 1)

    private fun page(link: String, html: String) = wheneverBlocking { rss.parseFullContent(eq(link), any()) }.thenReturn(html)
    private fun read(a: Article) = runBlocking { helper.readOrFetchFullContent(a) }
    private fun copyOf(a: Article): File = File(context.cacheDir, "readability/0/" + MessageDigest.getInstance("SHA-256").digest(a.id.toByteArray()).joinToString("") { "%02x".format(it) } + ".html")

    @Test fun `a page with nothing to see in it is no article, and isn't kept`() {
        val a = article("https://example.com/empty")
        page(a.link, empty)
        assertTrue(read(a).isFailure)
        assertFalse(copyOf(a).exists())
        page(a.link, story)
        assertEquals("the next try is asked for anew", story, read(a).getOrNull())
        assertTrue(copyOf(a).exists())
    }

    @Test fun `an empty copy kept by an earlier Lede counts as none`() {
        val a = article("https://example.com/kept")
        copyOf(a).run { parentFile!!.mkdirs(); writeText(empty) }
        assertTrue(runBlocking { helper.readFullContent(a.id) }.isFailure)
        page(a.link, story)
        assertEquals(story, read(a).getOrNull())
        assertEquals(story, copyOf(a).readText())
    }

    @Test fun `a page that is one picture is an article`() {
        val a = article("https://example.com/picture")
        page(a.link, "<div><img src=\"https://example.com/a.png\"></div>")
        assertTrue(read(a).isSuccess)
    }

    private val post = "https://www.reddit.com/r/space/comments/1a0001/words/"

    @Test fun `a Reddit post that shares a story brings that story`() {
        val a = article(post, RedditPosts.page("<a href=\"https://www.example.com/news/1\">[link]</a>", post).first)
        page("https://www.example.com/news/1", story)
        assertEquals(story + RedditPosts.commentsLine(post), read(a).getOrNull())
        verifyBlocking(rss, never()) { parseFullContent(eq(post), any()) }
    }

    @Test fun `when that story can't be had the post stays as it is`() {
        val a = article(post, RedditPosts.page("<a href=\"https://www.example.com/news/2\">[link]</a>", post).first)
        page("https://www.example.com/news/2", empty)
        assertTrue(read(a).isFailure)
        assertFalse(copyOf(a).exists())
    }

    @Test fun `a Reddit post in its own words is whole, and nobody is asked`() {
        val a = article(post, RedditPosts.page("<div class=\"md\"><p>I saw it last night.</p></div>", post).first)
        assertEquals(a.rawDescription, read(a).getOrNull())
        verifyBlocking(rss, never()) { parseFullContent(any(), any()) }
    }

    /** Lede (audit, 26 Dec, F22): the neighbouring stories are prepared at once; one shared name-maker gave them each other's kept pages. */
    @Test fun `many stories asked for at once each get their own kept page`() {
        val many = (1..300).map { article("https://example.com/many/$it") }
        many.forEach { copyOf(it).run { parentFile!!.mkdirs(); writeText("<div><p>Kept for ${it.id}, in full. " + "More words. ".repeat(20) + "</p></div>") } }
        val got = runBlocking(Dispatchers.Default) {
            (1..6).flatMap { many }.map { a -> async { a.id to helper.readFullContent(a.id).getOrNull() } }.awaitAll()
        }
        assertEquals(emptyList<String>(), got.filter { (id, text) -> text == null || "Kept for $id," !in text }.map { it.first })
    }
}
