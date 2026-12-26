package me.ash.reader.brief.discover

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import com.sun.net.httpserver.HttpServer
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.net.URL
import java.time.Instant
import kotlinx.coroutines.runBlocking
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.feeds.add.FeedCatalogue
import me.ash.reader.brief.feeds.add.SourceDirectory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (26 Dec): how subreddits are read through Open RSS and Redlisten. The two services are played by the test (every post here
 * is made up); what they really send was looked at on 25 and 26 Dec 2026, and the samples have that form.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class RedditRoutesTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val space = "https://www.reddit.com/r/space/.rss"
    private val india = "https://www.reddit.com/r/india/.rss"
    private val cricket = "https://www.reddit.com/r/cricket/.rss"
    private val minute = 60_000L
    private val hour = 60 * minute
    private val day = 24 * hour

    private var now = Instant.parse("2026-12-10T12:00:00Z").toEpochMilli()
    private val openAsked = mutableListOf<String>()
    private val redAsked = mutableListOf<String>()
    private var openSays: (String) -> OpenRss.Answer = { throw IOException("not set") }
    private var redSays: (String) -> Redlisten.Answer = { throw IOException("not set") }

    @Before fun fresh() {
        context.ledePrefs("lede_reddit_routes").edit(commit = true) { clear() }
        context.ledePrefs("lede_redlisten_key").edit(commit = true) { clear() }
        File(context.cacheDir, "reddit").deleteRecursively()
        RedditRoutes.readAgain(context)
        Redlisten.readAgain(context)
        RedditRoutes.clock = { now }
        RedditRoutes.rest = { }
        RedditRoutes.askOpenRss = { openAsked += it; openSays(it) }
        RedditRoutes.askRedlisten = { redAsked += it; redSays(it) }
    }

    @After fun putBack() {
        RedditRoutes.clock = System::currentTimeMillis
        RedditRoutes.rest = { kotlinx.coroutines.delay(it) }
        RedditRoutes.askOpenRss = OpenRss::ask
        RedditRoutes.askRedlisten = Redlisten::ask
        context.ledePrefs("lede_reddit_routes").edit(commit = true) { clear() }
        context.ledePrefs("lede_redlisten_key").edit(commit = true) { clear() }
        RedditRoutes.readAgain(context)
        Redlisten.readAgain(context)
    }

    // ---- made-up answers in the form of the two services; a post is its id and how many minutes old it is ----

    private fun at(minutesAgo: Long) = Instant.ofEpochMilli(now - minutesAgo * minute).toString()

    /** [madeAgo]: how many minutes ago Open RSS looked at Reddit for it. */
    private fun openFeed(posts: List<Pair<String, Long>>, sub: String = "space", madeAgo: Long = 0) = posts.joinToString("", "<feed xmlns=\"http://www.w3.org/2005/Atom\"><title><![CDATA[/r/$sub/new]]></title><id>x</id><updated>${at(madeAgo)}</updated>", "</feed>") { (id, age) ->
        "<entry><updated>${at(age)}</updated><id>https://www.reddit.com/r/$sub/comments/$id/post_$id/</id><title><![CDATA[Post $id]]></title><published>${at(age)}</published>" +
            "<author><name>/u/somebody</name></author><link href=\"https://www.reddit.com/r/$sub/comments/$id/post_$id/\" rel=\"alternate\"></link>" +
            "<content type=\"html\">&lt;p&gt;Words of $id.&lt;/p&gt;&lt;p&gt;- (/u/somebody) December 10, 2026&lt;/p&gt;</content></entry>"
    }.toByteArray()

    private fun redFeed(posts: List<Pair<String, Long>>, sub: String = "space") = posts.joinToString("", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><feed xmlns=\"http://www.w3.org/2005/Atom\"><title>r/$sub new</title><updated>${at(0)}</updated><id>x</id>", "</feed>") { (id, age) ->
        "<entry><author><name>/u/somebody</name></author><content type=\"html\">&lt;div class=\"md\"&gt;&lt;p&gt;Words of $id.&lt;/p&gt;&lt;/div&gt;&lt;br/&gt;submitted by /u/somebody " +
            "&lt;a href=\"https://www.reddit.com/r/$sub/comments/$id/post_$id/\"&gt;[link]&lt;/a&gt; &lt;a href=\"https://www.reddit.com/r/$sub/comments/$id/post_$id/\"&gt;[comments]&lt;/a&gt;</content>" +
            "<id>t3_$id</id><link href=\"https://www.reddit.com/r/$sub/comments/$id/post_$id/\" /><updated>${at(age)}</updated><published>${at(age)}</published><title>Post $id</title></entry>"
    }.toByteArray()

    /** [n] posts, the newest [newest] minutes old and then one every [step] minutes; ids go up with time. */
    private fun posts(n: Int, newest: Long, step: Long, from: Int): List<Pair<String, Long>> = List(n) { i -> "1a%04d".format(from + n - 1 - i) to newest + i * step }

    private fun openAnswers(posts: List<Pair<String, Long>>, goodFor: Long = 30 * minute, madeAgo: Long = 0, sub: String = "space") { openSays = { OpenRss.Answer(openFeed(posts, sub, madeAgo), goodFor) } }
    private fun redAnswers(posts: List<Pair<String, Long>>, sub: String = "space") { redSays = { Redlisten.Answer(redFeed(posts, sub)) } }

    private fun read(url: String = space) = runBlocking { RedditRoutes.read(url) }
    private fun whyNot(url: String = space): String = runBlocking { runCatching { RedditRoutes.read(url) }.exceptionOrNull()?.message ?: "it read" }
    private fun ids(url: String = space) = read(url).entries.map { RedditPosts.id(it.link) }

    // ---- which page of which service ----

    @Test fun `each address is asked for where a service has it`() {
        fun of(url: String) = RedditAddress.of(url).let { a -> a?.openRss to a?.redlisten }
        val open = "https://openrss.org/feed/www.reddit.com/"
        val red = "https://api.redlisten.com/r/"
        assertEquals("${open}r/space/new/" to "${red}space/new.rss", of(space))
        assertEquals("${open}r/space+astronomy/new/" to "${red}space+astronomy/new.rss", of("https://www.reddit.com/r/space+astronomy/.rss"))
        assertEquals("${open}r/space/new/" to "${red}space/new.rss", of("https://www.reddit.com/r/space/new/.rss"))
        assertEquals("${open}r/space/top/?t=week" to null, of("https://www.reddit.com/r/space/top/.rss?t=week&limit=25"))
        assertEquals("${open}user/nasa/" to null, of("https://www.reddit.com/user/nasa/.rss"))
        assertEquals("u/nasa", RedditAddress.of("https://www.reddit.com/user/nasa/.rss")?.name)
        assertEquals("one memory for one subreddit, however it is written", RedditAddress.of(space)?.key, RedditAddress.of("https://old.reddit.com/r/Space/.rss?limit=100")?.key)
        for (url in listOf(
            "https://www.reddit.com/search.rss?sort=new&q=mars", "https://www.reddit.com/r/space/search.rss?q=mars&restrict_sr=1&sort=new",
            "https://www.reddit.com/r/space/comments/abc123/words/.rss", "https://openrss.org/feed/www.reddit.com/r/space/", "https://example.com/r/space/.rss",
        )) assertFalse(url, RedditRoutes.covers(url))
        assertTrue("Lede still makes these feeds itself, with an app key", RedditFeed.handles("https://www.reddit.com/search.rss?sort=new&q=mars"))
    }

    @Test fun `the same post has the same address whichever service brings it`() {
        val address = RedditAddress.of(space)!!
        val one = RedditPosts.feed(address, openFeed(posts(3, 5, 60, 10))).entries
        val two = RedditPosts.feed(address, redFeed(posts(3, 5, 60, 10))).entries
        assertEquals(one.map { it.link }, two.map { it.link })
        assertEquals("https://www.reddit.com/r/space/comments/1a0012/post_1a0012/", one.first().link)
        assertEquals(one.map { it.description.value }, two.map { it.description.value })
        assertEquals("Words of 1a0012.", one.first().description.value)
        assertEquals("u/somebody", two.first().author)
        for (link in listOf(
            "https://old.reddit.com/r/space/comments/1a0012/post_1a0012", "https://www.reddit.com/r/space/comments/1a0012/post_1a0012/?utm_source=x",
            "http://reddit.com/r/space/comments/1a0012/post_1a0012/#top",
        )) assertEquals(one.first().link, RedditPosts.linkOf(link))
    }

    @Test fun `a post's page has its picture, its words and its link, and not who signed it`() {
        val post = "https://www.reddit.com/r/space/comments/1a0001/a_picture/"
        val (page, line) = RedditPosts.page(
            "<p><a href=\"$post\"><img src=\"https://preview.redd.it/one.jpeg?width=1080&amp;s=abc\"></a></p><div class=\"md\"><p>Taken **last night** from [my garden](https://example.org/garden).</p></div>" +
                "<br/>submitted by /u/somebody <a href=\"https://i.redd.it/one.jpeg\">[link]</a> <a href=\"$post\">[comments]</a>", post,
        )
        assertEquals("Taken last night from my garden.", line)
        assertTrue(page, "<img src=\"https://preview.redd.it/one.jpeg?width=1080&amp;s=abc\">" in page)
        assertTrue(page, "<b>last night</b>" in page && "<a href=\"https://example.org/garden\">my garden</a>" in page)
        assertTrue(page, "Comments on Reddit" in page)
        assertFalse(page, "submitted by" in page || "[comments]" in page || "somebody" in page)

        val (news, site) = RedditPosts.page(
            "<div class=\"md\"><p></p></div><br/>submitted by /u/somebody <a href=\"https://www.example.com/news/1\">[link]</a> <a href=\"$post\">[comments]</a>", post,
        )
        assertEquals("a post that only leads elsewhere says where", "example.com", site)
        assertTrue(news, "<a href=\"https://www.example.com/news/1\">example.com</a>" in news)

        val (bare, bareLine) = RedditPosts.page("<p><a href=\"https://www.example.com/news/1\">https://www.example.com/news/1</a></p><p>- (/u/somebody) December 10, 2026</p>", post)
        assertEquals("Open RSS writes the same post as the bare address", site, bareLine)
        assertTrue(bare, "<a href=\"https://www.example.com/news/1\">example.com</a>" in bare)
    }

    @Test fun `a post that shares a story leads to it, and any other is all here`() {
        val post = "https://www.reddit.com/r/space/comments/1a0001/words/"
        fun leads(html: String) = RedditPosts.leadsTo(RedditPosts.page(html, post).first, post)
        fun signed(to: String) = "<br/>submitted by /u/somebody <a href=\"$to\">[link]</a> <a href=\"$post\">[comments]</a>"
        assertEquals("https://www.example.com/news/1", leads(signed("https://www.example.com/news/1")))
        assertEquals("https://www.example.com/news/1", leads("<p><a href=\"https://www.example.com/news/1\">https://www.example.com/news/1</a></p>"))
        assertEquals("a story with the poster's words", "https://www.example.com/news/1", leads("<div class=\"md\"><p>Worth a read.</p></div>" + signed("https://www.example.com/news/1")))
        assertNull("its own words", leads("<div class=\"md\"><p>I saw [this](https://example.org/a) last night.</p></div>" + signed(post)))
        assertNull("a picture", leads(signed("https://i.redd.it/one.jpeg")))
        assertNull("a picture of another site", leads(signed("https://example.org/one.png?w=1")))
        assertNull("a video", leads(signed("https://v.redd.it/abc")))
        assertNull("a gallery", leads(signed("https://www.reddit.com/gallery/1a0001")))
        // As Reddit's own feed wrote it, before 24 Dec.
        val old = "<table><tr><td><a href=\"$post\"><img src=\"https://b.thumbs.redditmedia.com/x.jpg\"></a></td><td> submitted by <a href=\"https://www.reddit.com/user/somebody\"> /u/somebody </a> <br/> " +
            "<span><a href=\"https://www.example.com/news/2\">[link]</a></span> <span><a href=\"$post\">[comments]</a></span></td></tr></table>"
        assertEquals("https://www.example.com/news/2", RedditPosts.leadsTo(old, post))
        assertNull("not a post", RedditPosts.leadsTo(old, "https://www.example.com/r/space/comments/1a0001/"))
    }

    @Test fun `the full article of such a post is the story, its own words and the way to the comments`() {
        val post = "https://www.reddit.com/r/space/comments/1a0001/words/"
        val lone = RedditPosts.page("<a href=\"https://www.example.com/news/1\">[link]</a>", post).first
        assertEquals("<p>The story.</p>" + RedditPosts.commentsLine(post), RedditPosts.withStory(lone, post, "<p>The story.</p>"))
        val words = RedditPosts.page("<p><img src=\"https://external-preview.redd.it/a.jpeg\"></p><div class=\"md\"><p>Worth a read.</p></div><a href=\"https://www.example.com/news/1\">[link]</a>", post).first
        val full = RedditPosts.withStory(words, post, "<p>The story.</p>")
        assertTrue(full, full.startsWith("<p>The story.</p><blockquote>") && "Worth a read." in full && full.endsWith(RedditPosts.commentsLine(post)))
        assertFalse(full, "<img" in full || "example.com" in full)
        assertEquals("said once", 1, Regex("Comments on Reddit").findAll(full).count())
    }

    @Test fun `Reddit's marks become a page`() {
        assertEquals("<p>Some <b>bold</b>, <i>slanted</i> and <s>struck</s> words</p>", RedditPosts.marks("Some **bold**, *slanted* and ~~struck~~ words"))
        assertEquals("<h3>A head</h3><p>Words</p>", RedditPosts.marks("## A head\n\nWords"))
        assertEquals("a # without a gap is no heading", "<p>#hashtag</p>", RedditPosts.marks("#hashtag"))
        assertEquals("<ul><li>one</li><li>two</li></ul><ol><li>first</li></ol>", RedditPosts.marks("* one\n* two\n\n1. first"))
        assertEquals("<blockquote>said</blockquote><p>answered</p>", RedditPosts.marks("&gt; said\n\nanswered".replace("&gt;", ">")))
        assertEquals("<p>snake_case_name and 2*3*4 stay</p>", RedditPosts.marks("snake_case_name and 2*3*4 stay"))
        assertEquals("<p>a &lt;b&gt; &amp; c</p>", RedditPosts.marks("a <b> & c"))
        assertEquals("<pre>if (a &lt; b)</pre>", RedditPosts.marks("```\nif (a < b)\n```"))
        assertTrue(RedditPosts.marks("see https://example.org/a_b_c."), "<a href=\"https://example.org/a_b_c\">" in RedditPosts.marks("see https://example.org/a_b_c."))
    }

    // ---- when a subreddit is too busy for Open RSS ----

    /** When the posts of r/worldnews came that Open RSS had on 26 Dec 2026, in minutes before its look: ten of the fifty there were. */
    private val worldnews = longArrayOf(29, 34, 50, 333, 334, 334, 694, 738, 740, 1_167)

    @Test fun `posts missed between two looks show as a long break behind the new ones`() {
        fun missed(newest: Long, vararg ages: Long, hours: Long = 6) = RedditRoutes.missed(now - newest * minute, now - hours * hour, ages.map { now - it * minute }, now)
        assertEquals("r/worldnews as it really came", true, missed(333, *worldnews))
        assertEquals("two new ones: it saw back to those it had", false, missed(400, 10, 20, 400, 401, 402))
        assertEquals("three, spread over the hours", false, missed(400, 60, 170, 290, 400, 700))
        assertEquals("nothing new", false, missed(400, 400, 700, 900))
        assertNull("the phone was off for two days", missed(3_000, 10, 20, 30, 3_000, hours = 50))
        assertNull("the same copy again", RedditRoutes.missed(now - 333 * minute, now, worldnews.map { now - it * minute }, now))
        assertNull("the first answer", RedditRoutes.missed(0, 0, worldnews.map { now - it * minute }, now))
    }

    @Test fun `three posts in the hour before the first look make a subreddit busy at once`() {
        fun rushes(vararg ages: Long) = RedditRoutes.rushes(ages.map { now - it * minute }, now)
        assertTrue("r/worldnews", rushes(*worldnews))
        assertFalse("r/space: three in two and a half hours", rushes(19, 127, 152, 4_556, 4_571, 5_444))
        assertFalse("three at once, but days ago", rushes(5_764, 5_765, 5_765, 21_556))
        assertFalse("two say nothing", rushes(1, 2))
    }

    @Test fun `a choice made by hand is kept`() {
        fun plan(choice: RedditRoutes.Choice, busy: Boolean, open: Boolean = true, red: Boolean = true) = RedditRoutes.plan(choice, busy, open, red).joinToString { it.name }
        assertEquals("OpenRss, Redlisten", plan(RedditRoutes.Choice.Automatic, busy = false))
        assertEquals("Redlisten, OpenRss", plan(RedditRoutes.Choice.Automatic, busy = true))
        assertEquals("without a key", "OpenRss", plan(RedditRoutes.Choice.Automatic, busy = true, red = false))
        assertEquals("never spends a check", "OpenRss", plan(RedditRoutes.Choice.OpenRss, busy = true))
        assertEquals("Redlisten, OpenRss", plan(RedditRoutes.Choice.Redlisten, busy = false))
        assertEquals("the key can't be used now", "OpenRss", plan(RedditRoutes.Choice.Redlisten, busy = false, red = false))
    }

    // ---- reading ----

    @Test fun `an answer is not asked for again before its own time is over`() {
        openAnswers(posts(6, 60, 120, 10))
        assertEquals(6, ids().size)
        now += 20 * minute
        assertEquals(6, ids().size)
        assertEquals("one question for two refreshes", 1, openAsked.size)
        assertEquals("https://openrss.org/feed/www.reddit.com/r/space/new/", openAsked.single())
        now += 11 * minute
        openAnswers(posts(6, 5, 120, 12))
        assertEquals("1a0017", ids().first())
        assertEquals(2, openAsked.size)
        assertEquals(RedditRoutes.Service.OpenRss, RedditRoutes.reading(context, space)?.by)
        assertFalse("two posts in half an hour: Open RSS brings them all", RedditRoutes.reading(context, space)!!.busy)
        assertTrue("without a key nobody else is asked", redAsked.isEmpty())
    }

    @Test fun `an address nobody asked for before is asked again after a few seconds`() {
        var tries = 0
        openSays = { if (++tries < 3) OpenRss.Answer(openFeed(emptyList()), 3_000) else OpenRss.Answer(openFeed(posts(5, 10, 100, 1)), 30 * minute) }
        assertEquals(5, ids().size)
        assertEquals(3, tries)
        openSays = { OpenRss.Answer(openFeed(emptyList(), "spcae"), 3_000) }
        assertEquals("Open RSS has no posts of r/spcae yet. If the name is right, try again in about 2 minutes", whyNot("https://www.reddit.com/r/spcae/.rss"))
        assertEquals("the same words while it is left alone", "Open RSS has no posts of r/spcae yet. If the name is right, try again in about 2 minutes", whyNot("https://www.reddit.com/r/spcae/.rss"))
    }

    @Test fun `when Open RSS asks for a rest nothing is asked until it is over, and the last posts stay`() {
        openAnswers(posts(5, 10, 100, 1))
        read()
        now += 40 * minute
        openSays = { throw OpenRss.Rest(2 * hour, "Open RSS asks for a pause") }
        assertEquals("the posts of before", 5, ids().size)
        assertEquals(2, openAsked.size)
        now += hour
        assertEquals(5, ids().size)
        assertEquals("another subreddit doesn't ask either", "Open RSS can't be asked just now. Try again in about an hour", whyNot("https://www.reddit.com/r/astronomy/.rss"))
        assertEquals(2, openAsked.size)
        now += hour + minute
        openAnswers(posts(5, 10, 100, 3))
        assertEquals("1a0007", ids().first())
        assertEquals(3, openAsked.size)
    }

    @Test fun `without the internet the last posts stay for a day, then it is said`() {
        openAnswers(posts(5, 10, 100, 1))
        read()
        openSays = { throw IOException("Unable to resolve host") }
        now += 5 * hour
        assertEquals(5, ids().size)
        now += 2 * day
        assertEquals("Unable to resolve host", whyNot())
    }

    @Test fun `a subreddit Open RSS doesn't have is not asked for again for some hours`() {
        openSays = { throw OpenRss.Gone("Open RSS has no such page") }
        assertEquals("Open RSS has no r/space. Is the name right?", whyNot())
        now += hour
        assertEquals("Open RSS has no r/space. Is the name right?", whyNot())
        assertEquals(1, openAsked.size)
        now += 6 * hour
        openAnswers(posts(5, 10, 100, 1))
        assertEquals(5, ids().size)
    }

    @Test fun `a busy subreddit goes to Redlisten once there is a key, and back when it is quiet`() {
        openAnswers(posts(10, 1, 2, 100)) // ten posts in twenty minutes
        read()
        val busy = RedditRoutes.reading(context, space)!!
        assertTrue(busy.busy)
        assertEquals("posts are missed, and its sheet says so", RedditRoutes.Trouble.Misses, busy.trouble)
        assertTrue(redAsked.isEmpty())

        Redlisten.set(context, "a-key")
        redAnswers(posts(50, 1, 30, 100)) // a day of posts
        now += 10 * minute
        assertEquals(50, ids().size)
        assertEquals("https://api.redlisten.com/r/space/new.rss?limit=50", redAsked.single())
        RedditRoutes.reading(context, space)!!.let { assertEquals(RedditRoutes.Service.Redlisten, it.by); assertNull(it.trouble) }

        now += hour
        assertEquals("not due again: the same posts, no check spent", 50, ids().size)
        assertEquals(1, redAsked.size)

        now += 5 * hour
        redAnswers(posts(20, 60, 3 * 24 * 60, 200)) // one every three days
        assertEquals(20, ids().size)
        assertFalse("quiet again", RedditRoutes.reading(context, space)!!.busy)
        now += 5 * hour
        openAnswers(posts(6, 60, 900, 215))
        assertEquals("1a0220", ids().first())
        assertEquals("Open RSS is enough again", 2, redAsked.size)
    }

    @Test fun `two looks that missed posts make a subreddit busy, and two that didn't make it quiet again`() {
        var had = emptyList<Pair<String, Long>>()
        var id = 100
        /** Open RSS's next look, six hours on: the new posts, so many minutes old, before the ones it had. Whether the subreddit is busy then. */
        fun look(vararg ages: Long): Boolean {
            now += 6 * hour
            had = (ages.mapIndexed { i, age -> "1a%04d".format(id + ages.size - i) to age } + had.map { (post, age) -> post to age + 360 }).take(10)
            id += ages.size
            openAnswers(had)
            read()
            return RedditRoutes.reading(context, space)!!.busy
        }
        assertFalse("nothing to compare it with yet", look(40, 90, 200))
        assertFalse("once can be chance", look(10, 40, 80))
        assertTrue(look(20, 50, 70))
        assertEquals("its sheet says so", RedditRoutes.Trouble.Misses, RedditRoutes.reading(context, space)!!.trouble)
        assertTrue("one quiet look can be chance too", look(300))
        assertFalse(look(100, 200))
    }

    @Test fun `with a key Redlisten stands in for an old copy, once a day at most`() {
        val weeks = 48 * 24 * 60L // nobody had asked Open RSS for it in all that time
        openAnswers(posts(4, weeks + 90, 10, 100), madeAgo = weeks)
        assertEquals("without a key it is all there is", "1a0103", ids().first())
        RedditRoutes.reading(context, space)!!.let {
            assertTrue(it.old(now))
            assertTrue(oldCopyInWords(it, now), oldCopyInWords(it, now).startsWith("Open RSS's copy of r/space is from 23 October. Lede looks again at "))
            assertTrue(readingInWords(it, now), readingInWords(it, now).endsWith(" · a copy from 23 October"))
        }
        assertTrue("no pace can be told from them", RedditRoutes.onlySome(context, space))

        Redlisten.set(context, "a-key")
        redAnswers(posts(50, 5, 200, 900)) // seven a day: Open RSS will do, once it looks again
        now += 5 * minute
        assertEquals("1a0949", ids().first())
        assertFalse(RedditRoutes.onlySome(context, space))
        assertFalse(RedditRoutes.reading(context, space)!!.old(now))
        now += 20 * minute
        assertEquals("following it brings what was just looked at", "1a0949", ids().first())
        assertEquals("one check", 1, redAsked.size)

        now += 10 * minute
        openAnswers(posts(6, 8, 200, 950)) // Open RSS has looked again
        assertEquals("1a0955", ids().first())
        assertEquals(RedditRoutes.Service.OpenRss, RedditRoutes.reading(context, space)!!.by)
        assertEquals("one check", 1, redAsked.size)
    }

    @Test fun `an old copy of a subreddit that posts a lot hands it over to Redlisten`() {
        Redlisten.set(context, "a-key")
        val weeks = 48 * 24 * 60L // r/india, 26 Dec 2026: four posts of 8 November, whenever Open RSS was asked
        openAnswers(posts(4, weeks + 90, 10, 100), madeAgo = weeks, sub = "india")
        redAnswers(posts(50, 5, 60, 900), "india") // one an hour
        assertEquals("1a0949", ids(india).first())
        assertTrue(RedditRoutes.reading(context, india)!!.busy)
        now += 6 * hour
        redAnswers(posts(50, 5, 60, 906), "india")
        assertEquals("the new posts, not once a day only", "1a0955", ids(india).first())
        assertEquals("Open RSS isn't asked in vain", 1, openAsked.size)
    }

    @Test fun `a copy that stays old however often it is asked for is told`() {
        val weeks = 48 * 24 * 60L
        val made = now - weeks * minute
        fun look() { ((now - made) / minute).let { ago -> openAnswers(posts(4, ago + 90, 10, 100), madeAgo = ago, sub = "india") }; read(india); now += 40 * minute }
        look()
        assertNull("nobody may have asked for it before", RedditRoutes.reading(context, india)!!.trouble)
        look()
        assertNull(RedditRoutes.reading(context, india)!!.trouble)
        look()
        assertEquals(RedditRoutes.Trouble.Stuck, RedditRoutes.reading(context, india)!!.trouble)
        RedditRoutes.readAgain(context)
        assertEquals("still known after a restart", RedditRoutes.Trouble.Stuck, RedditRoutes.reading(context, india)!!.trouble)
        openAnswers(posts(5, 30, 90, 200), sub = "india") // it has made a new one
        read(india)
        assertNull(RedditRoutes.reading(context, india)!!.trouble)
    }

    // ---- when Open RSS can't read one of them ----

    @Test fun `a subreddit Open RSS has trouble with doesn't hold up the others`() {
        val fine = OpenRss.Answer(openFeed(posts(5, 10, 100, 1)), 30 * minute)
        openSays = { if ("cricket" in it) throw OpenRss.Down("503") else fine }
        assertEquals("Open RSS can't read r/cricket just now", whyNot(cricket))
        assertEquals("the next in line is read", 5, ids().size)
        RedditRoutes.reading(context, cricket)!!.let {
            assertEquals(RedditRoutes.Trouble.Down, it.trouble)
            assertTrue(readingInWords(it, now), readingInWords(it, now).startsWith("Open RSS can't read it just now, next "))
        }
        assertEquals("nor is it asked again at once", "Open RSS can't read r/cricket just now", whyNot(cricket))
        assertEquals(2, openAsked.size)
    }

    @Test fun `such a subreddit is asked for less and less, and is read again when it has come right`() {
        openSays = { throw OpenRss.Down("503") }
        repeat(24 * 6) { whyNot(cricket); now += 10 * minute }
        assertTrue("a day of refreshes every ten minutes asked ${openAsked.size} times", openAsked.size in 6..9)
        openAnswers(posts(5, 10, 100, 1), sub = "cricket")
        now += 6 * hour
        assertEquals(5, ids(cricket).size)
        assertNull(RedditRoutes.reading(context, cricket)!!.trouble)
        now += 40 * minute
        openSays = { throw OpenRss.Down("503") }
        assertEquals("its last posts stay for a day", 5, ids(cricket).size)
        assertEquals(RedditRoutes.Trouble.Down, RedditRoutes.reading(context, cricket)!!.trouble)
    }

    @Test fun `with a key Redlisten reads what Open RSS can't`() {
        Redlisten.set(context, "a-key")
        openSays = { throw OpenRss.Down("503") }
        redAnswers(posts(50, 5, 60, 900), "cricket")
        assertEquals("1a0949", ids(cricket).first())
        assertNull("nothing to tell", RedditRoutes.reading(context, cricket)!!.trouble)
        now += 6 * hour
        redAnswers(posts(50, 5, 60, 906), "cricket")
        assertEquals("1a0955", ids(cricket).first())
        assertEquals(2, redAsked.size)
    }

    @Test fun `when Open RSS doesn't answer at all the others in line don't wait for the same`() {
        openSays = { throw SocketTimeoutException("timeout") }
        assertEquals("Open RSS isn't answering just now", whyNot())
        assertEquals("Open RSS can't be asked just now. Try again in about 5 minutes", whyNot(cricket))
        assertEquals(1, openAsked.size)
        now += 6 * minute
        openAnswers(posts(5, 10, 100, 1))
        assertEquals(5, ids().size)
    }

    @Test fun `a fault of one page is told from a rest for all`() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { x ->
            if (x.requestURI.path == "/rest") x.responseHeaders.add("Retry-After", "900")
            if (x.requestURI.path == "/slow") x.responseHeaders.apply { add("Cache-Control", "public,max-age=1201,stale-while-revalidate=1201"); add("Age", "99") }
            x.sendResponseHeaders(if (x.requestURI.path == "/slow") 408 else 503, -1); x.close()
        }
        server.start()
        try {
            fun ask(path: String) = runBlocking { runCatching { OpenRss.ask("http://127.0.0.1:${server.address.port}$path") }.exceptionOrNull() }
            assertTrue(ask("/page") is OpenRss.Down)
            assertEquals(15 * minute, (ask("/rest") as OpenRss.Rest).ms)
            assertEquals("as long as its answer stays the same", 1_102_000L, (ask("/slow") as OpenRss.Slow).ms)
        } finally {
            server.stop(0)
        }
    }

    @Test fun `an old copy is what there is when Redlisten can't help`() {
        Redlisten.set(context, "a-key")
        openAnswers(posts(4, 9_000, 10, 100), madeAgo = 8_900)
        redSays = { throw IOException("Unable to resolve host") }
        assertEquals("1a0103", ids().first())
        assertEquals(RedditRoutes.Service.OpenRss, RedditRoutes.reading(context, space)!!.by)
    }

    @Test fun `top posts are never taken for missed ones`() {
        val top = "https://www.reddit.com/r/space/top/.rss?t=week"
        openAnswers(posts(10, 1, 2, 100))
        read(top)
        assertFalse(RedditRoutes.reading(context, top)!!.busy)
    }

    @Test fun `further pages are read back to the newest post Lede had, three at most`() {
        Redlisten.set(context, "a-key")
        RedditRoutes.choose(context, space, RedditRoutes.Choice.Redlisten)
        redAnswers(posts(50, 1, 10, 1000))
        read()
        now += 12 * hour // 72 new posts since
        val all = posts(200, 1, 10, 900 + 22)
        redSays = { url -> Redlisten.Answer(redFeed(Regex("after=t3_(\\w+)").find(url)?.let { m -> all.dropWhile { it.first != m.groupValues[1] }.drop(1).take(50) } ?: all.take(50))) }
        assertEquals(100, ids().size)
        assertEquals("the first look, then two pages", 3, redAsked.size)
        assertTrue(redAsked.last(), "&after=t3_" in redAsked.last())
        assertEquals("no post twice", 100, ids().distinct().size)
    }

    @Test fun `a giant subreddit costs one check a look and says so`() {
        Redlisten.set(context, "a-key")
        RedditRoutes.choose(context, space, RedditRoutes.Choice.Redlisten)
        redAnswers(posts(50, 0, 1, 1000)) // fifty posts in fifty minutes
        read()
        now += 6 * hour
        redAnswers(posts(50, 0, 1, 1360))
        read()
        assertEquals(2, redAsked.size)
        assertTrue(RedditRoutes.reading(context, space)!!.flood)
        assertTrue(readingInWords(RedditRoutes.reading(context, space), now).endsWith("only its newest 50 each time"))
    }

    @Test fun `when the month is used up Open RSS takes over`() {
        Redlisten.set(context, "a-key")
        RedditRoutes.choose(context, space, RedditRoutes.Choice.Redlisten)
        context.ledePrefs("lede_redlisten_key").edit(commit = true) { putInt("used", 1_000).putInt("limit", 1_000).putLong("at", now) }
        Redlisten.readAgain(context)
        openAnswers(posts(5, 10, 100, 1))
        assertEquals(5, ids().size)
        assertTrue("no check is tried", redAsked.isEmpty())
        now = Instant.parse("2027-01-01T00:10:00Z").toEpochMilli()
        redAnswers(posts(30, 1, 60, 10))
        assertEquals("a new month", 30, ids().size)
        assertEquals(1, redAsked.size)
    }

    @Test fun `a subreddit Redlisten doesn't know is said, not shown as an empty feed`() {
        Redlisten.set(context, "a-key")
        RedditRoutes.choose(context, space, RedditRoutes.Choice.Redlisten)
        redAnswers(emptyList())
        openSays = { throw OpenRss.Gone("Open RSS has no such page") }
        assertEquals("Redlisten has no posts of r/space. Is the name right?", whyNot())
        assertEquals("nor asked again at once", "Redlisten has no posts of r/space. Is the name right?", whyNot())
        assertEquals(1, redAsked.size)
    }

    @Test fun `an old copy is asked for once more, and only once`() {
        val copies = ArrayDeque(listOf(OpenRss.Answer(openFeed(posts(6, 300, 90, 10)), -20 * minute), OpenRss.Answer(openFeed(posts(6, 30, 90, 13)), 25 * minute)))
        openSays = { copies.removeFirst() }
        assertEquals("the newer copy's posts", "1a0018", ids().first())
        assertEquals(2, openAsked.size)
        now += 10 * minute
        ids()
        assertEquals("the newer copy is still good", 2, openAsked.size)

        now += 50 * minute
        openAnswers(posts(6, 80, 90, 13), goodFor = -5 * minute) // still being made: the next refresh asks again
        ids()
        assertEquals(4, openAsked.size)
        now += 11 * minute
        openAnswers(posts(6, 20, 90, 14))
        assertEquals("1a0019", ids().first())
        assertEquals(5, openAsked.size)
    }

    @Test fun `an old copy is still shown when the second ask fails`() {
        var asks = 0
        openSays = { if (++asks == 1) OpenRss.Answer(openFeed(posts(6, 300, 90, 10)), -20 * minute) else throw OpenRss.Rest(30 * minute, "a pause") }
        assertEquals("1a0015", ids().first())
        assertEquals(2, asks)
        now += 15 * minute
        assertEquals("it asked for a rest: the kept posts, and no question", "1a0015", ids().first())
        assertEquals(2, asks)
    }

    @Test fun `what is remembered outlives the app, until nobody has read it for two months`() {
        openAnswers(posts(10, 1, 2, 100))
        read()
        RedditRoutes.choose(context, space, RedditRoutes.Choice.OpenRss)
        RedditRoutes.keepAsItIs(context, space)
        RedditRoutes.readAgain(context)
        RedditRoutes.reading(context, space)!!.let { assertTrue(it.busy); assertTrue(it.kept); assertEquals(RedditRoutes.Choice.OpenRss, it.choice); assertEquals(RedditRoutes.Service.OpenRss, it.by) }
        now += 70 * day
        read("https://www.reddit.com/r/astronomy/.rss")
        RedditRoutes.readAgain(context)
        assertNull(RedditRoutes.reading(context, space)!!.by)
        assertEquals(RedditRoutes.Choice.Automatic, RedditRoutes.reading(context, space)!!.choice)
    }

    // ---- a subreddit Open RSS is still fetching ("It's taking a while for this page to load", a 408 for twenty minutes) ----

    @Test fun `a subreddit that is still being fetched is told so, and asked for again when that can bring something`() {
        val astronomy = "https://www.reddit.com/r/astronomy/.rss"
        openSays = { throw OpenRss.Slow(1_102_000, "still fetching") }
        assertEquals("Open RSS has no posts of r/astronomy yet. If the name is right, try again in about 20 minutes", whyNot(astronomy))
        assertEquals("in about 20 minutes", RedditRoutes.postsCome(context, astronomy))
        RedditRoutes.reading(context, astronomy)!!.let {
            assertNull("no fault of the subreddit's", it.trouble)
            assertTrue(readingInWords(it, now), readingInWords(it, now).startsWith("No posts yet, next "))
        }
        now += 15 * minute
        assertEquals("Open RSS has no posts of r/astronomy yet. If the name is right, try again in about 4 minutes", whyNot(astronomy))
        assertEquals("nobody asks it in between", 1, openAsked.size)
        now += 5 * minute
        openAnswers(posts(5, 10, 100, 1), sub = "astronomy")
        assertEquals(5, ids(astronomy).size)
        assertNull(RedditRoutes.postsCome(context, astronomy))
    }

    @Test fun `with a key Redlisten brings the posts Open RSS is still fetching`() {
        Redlisten.set(context, "a-key")
        openSays = { throw OpenRss.Slow(1_102_000, "still fetching") }
        redAnswers(posts(50, 5, 60, 900))
        assertEquals("1a0949", ids().first())
        assertNull(RedditRoutes.postsCome(context, space))
    }

    @Test fun `only a subreddit Lede knows is followed before its posts are there`() = runBlocking {
        val feed = RedditRoutes.withoutPosts(context, "https://www.reddit.com/r/astronomy/.rss")!!
        assertEquals("its own spelling", "r/Astronomy", feed.title)
        assertEquals("https://www.reddit.com/r/astronomy", feed.link)
        assertTrue(feed.entries.isEmpty())
        assertNull("a slip of the finger", RedditRoutes.withoutPosts(context, "https://www.reddit.com/r/astrnomy/.rss"))
        assertNull("a person", RedditRoutes.withoutPosts(context, "https://www.reddit.com/user/nasa/.rss"))
        assertNull("not Reddit", RedditRoutes.withoutPosts(context, "https://example.com/feed"))
    }

    @Test fun `a wait is told in round words that are never too short`() {
        assertEquals("in about 2 minutes", RedditRoutes.inAbout(1))
        assertEquals("in about 10 minutes", RedditRoutes.inAbout(10 * minute))
        assertEquals("in about 15 minutes", RedditRoutes.inAbout(10 * minute + 1))
        assertEquals("in about 50 minutes", RedditRoutes.inAbout(46 * minute))
        assertEquals("in about an hour", RedditRoutes.inAbout(51 * minute))
        assertEquals("in about 2 hours", RedditRoutes.inAbout(hour + minute))
        assertEquals("in about 6 hours", RedditRoutes.inAbout(6 * hour))
    }

    // ---- the month's free checks ----

    private fun utc(text: String) = Instant.parse(text).toEpochMilli()

    @Test fun `the checks are spread so that they last to the end of the month`() {
        val start = utc("2026-12-01T00:00:00Z")
        val fresh = Redlisten.Use(at = start)
        assertEquals("one subreddit: every three hours", 3 * hour, RedlistenBudget.gap(start, fresh, 1))
        for (pages in listOf(1, 5, 10, 40)) {
            val gap = RedlistenBudget.gap(start, fresh, pages)
            val spent = 31 * day / gap * pages
            assertTrue("$pages at every ${gap / hour} h spend $spent", spent <= 1_000)
        }
        val late = utc("2026-12-31T12:00:00Z")
        assertEquals("the last hours with one left: once more at most", 12 * hour, RedlistenBudget.gap(late, Redlisten.Use(used = 979, at = late), 1))
        assertEquals(utc("2027-01-01T00:00:00Z"), RedlistenBudget.monthEnds(late))
        assertEquals("posts run out before requests", 10, Redlisten.Use(used = 10, posts = 49_500).left)
        assertEquals("a used-up month is tried again when it turns", utc("2027-01-01T00:00:00Z"), RedlistenBudget.nextTry(late, "9999999"))
        assertEquals("a day later without a word", late - 5 * day + day, RedlistenBudget.nextTry(late - 5 * day, null))
    }

    @Test fun `the checks are told in plain words, with a warning when they run low`() {
        val now = utc("2026-12-20T00:00:00Z")
        fun words(use: Redlisten.Use, busy: Int = 2) = checksInWords(use, busy, 5 * hour, now)
        assertEquals("312 of 1,000 free checks used in December. 2 busy subreddits share them: Lede looks at each every 5 hours." to null, words(Redlisten.Use(used = 312, at = now)))
        assertEquals("0 of 1,000 free checks used in December. No subreddit needs them now." to null, words(Redlisten.Use(), 0))
        words(Redlisten.Use(used = 850, at = now), 1).let { (line, warning) ->
            assertEquals("850 of 1,000 free checks used in December. One busy subreddit uses them: Lede looks at it every 5 hours.", line)
            assertEquals("Most of this month's checks are used. Lede looks less often, so that the rest lasts until 1 January.", warning)
        }
        words(Redlisten.Use(used = 1_003, at = now)).let { (line, warning) ->
            assertEquals("1,000 of 1,000 free checks used in December.", line)
            assertTrue(warning, warning!!.startsWith("This month's free checks are used up. Until 1 January"))
        }
        assertEquals("hour", apart(hour))
        assertEquals("3 days", apart(72 * hour))
    }

    /** An answer as Java's own connection gives it. */
    private class Said(private val code: Int, private val body: String, private val fields: Map<String, String>) : HttpURLConnection(URL("https://api.redlisten.com/x")) {
        override fun getResponseCode() = code
        override fun getInputStream(): InputStream = if (code in 200..299) ByteArrayInputStream(body.toByteArray()) else throw IOException("no")
        override fun getErrorStream(): InputStream = ByteArrayInputStream(body.toByteArray())
        override fun getHeaderField(name: String?): String? = fields[name?.lowercase()]
        override fun disconnect() = Unit
        override fun usingProxy() = false
        override fun connect() = Unit
    }

    @Test fun `what an answer says about the limit is noted`() {
        Redlisten.set(context, "a-key")
        val limits = mapOf("x-quota-limit" to "1000", "x-quota-used" to "41", "x-items-limit" to "50000", "x-items-used" to "900")
        Redlisten.read(Said(200, "words", limits), "a-key", count = true)
        assertEquals("the answer tells of the time before it", 42, Redlisten.use.used)
        assertEquals(950, Redlisten.use.posts)
        Redlisten.read(Said(200, "words", limits + ("x-quota-used" to "77")), "another-key", count = true)
        assertEquals("another key's count isn't mixed in", 42, Redlisten.use.used)

        val now = System.currentTimeMillis()
        val pause = runCatching { Redlisten.read(Said(429, "{\"error\":{\"code\":\"rate_limited\"}}", mapOf("retry-after" to "20")), "a-key", count = true) }.exceptionOrNull()
        assertEquals("Redlisten asks for a short pause", pause?.message)
        assertFalse(Redlisten.ready(now + 1_000))
        assertTrue(Redlisten.ready(now + 5 * minute))

        val month = runCatching { Redlisten.read(Said(429, "{\"error\":{\"code\":\"quota_exceeded\"}}", mapOf("retry-after" to "864000")), "a-key", count = true) }.exceptionOrNull()
        assertEquals("This month's free checks are used up", month?.message)
        assertFalse(Redlisten.ready(minOf(now + 23 * hour, RedlistenBudget.monthEnds(now) - 1)))
        assertTrue(Redlisten.ready(RedlistenBudget.monthEnds(now) + 1))

        Redlisten.set(context, "a-new-key")
        assertTrue("a new key starts clean", Redlisten.ready(now))
        val closed = runCatching { Redlisten.read(Said(403, "{\"error\":{\"status\":403,\"message\":\"private\"}}", emptyMap()), "a-new-key", count = true) }.exceptionOrNull()
        assertEquals("Redlisten doesn't know this subreddit", closed?.message)
        assertTrue("a closed subreddit says nothing about the key", Redlisten.ready(now))
        assertEquals(Redlisten.Why.Key, Redlisten.whyNot(403, "plan_required"))
        // As it answered a made-up key on 26 Dec.
        val refused = runCatching { Redlisten.read(Said(401, "{\"error\":{\"status\":401,\"message\":\"Invalid API key.\"}}", emptyMap()), "a-new-key", count = true) }.exceptionOrNull()
        assertEquals("Redlisten didn't accept the key", refused?.message)
        assertFalse(Redlisten.ready(now + 40 * day))
        listOf(pause, month, refused).forEach { assertFalse("no message holds the key", "key-" in it.toString() || "a-key" in it.toString() || "a-new-key" in it.toString()) }
        Redlisten.readAgain(context)
        assertTrue("still known after a restart", Redlisten.turnedDown)
    }

    @Test fun `a pasted key is cleaned of what came with it`() {
        for (pasted in listOf("abc_123", " abc_123\n", "Bearer abc_123", "Authorization: Bearer abc_123", "\"abc_123\"", "bearer abc_123", "\"Authorization: Bearer abc_123\"")) assertEquals("abc_123", Redlisten.clean(pasted))
        for (nothing in listOf("", " ", "Bearer", "Bearer ", "Authorization: Bearer ", "\"\"")) assertEquals("no key in it", "", Redlisten.clean(nothing))
        assertEquals("a key may begin with the word", "bearer_123", Redlisten.clean("bearer_123"))
    }

    @Test fun `Open RSS's own times are kept`() {
        assertEquals(1_800_000L, OpenRss.goodFor("public, max-age=1800"))
        assertEquals("nothing said: half an hour", 1_800_000L, OpenRss.goodFor(null))
        assertEquals("a copy it has had for ten minutes", 1_200_000L, OpenRss.goodFor("public, max-age=1800", "600"))
        assertTrue("a copy past its time", OpenRss.Answer(ByteArray(0), OpenRss.goodFor("public,max-age=2237,stale-while-revalidate=2237", "3706")).old)
        assertFalse(OpenRss.Answer(ByteArray(0), OpenRss.goodFor("public,max-age=2290", "135")).old)
        assertEquals(120_000L, OpenRss.restOf("120", 1L))
        assertEquals("at least a minute", 60_000L, OpenRss.restOf("3", 1L))
        val then = utc("2026-12-10T12:00:00Z")
        assertEquals(10 * minute, OpenRss.restOf("Thu, 10 Dec 2026 12:10:00 GMT", 1L, then))
        assertEquals(30 * minute, OpenRss.restOf(null, 30 * minute))
    }

    // ---- finding a subreddit ----

    @Test fun `subreddits are found in the packed list without asking anyone`() {
        fun sub(name: String, line: String, members: Int) = FeedCatalogue.Entry("r/$name", "https://www.reddit.com/r/$name/.rss", line, FeedCatalogue.Category.World, "", "", FeedCatalogue.Kind.Reddit).copy(readers = members)
        val list = listOf(sub("spaceporn", "Pictures", 3_700_000), sub("space", "Share and discuss", 28_000_000), sub("nasa", "Everything about space agencies", 2_900_000), sub("cooking", "Food", 5_000_000))
        assertEquals(listOf("r/space", "r/spaceporn", "r/nasa"), SourceDirectory.subredditsNamed("r/space", list).map { it.title })
        assertEquals("28M members · Share and discuss", SourceDirectory.subredditsNamed("space", list).first().desc)
        assertEquals(emptyList<String>(), SourceDirectory.subredditsNamed("  ", list).map { it.title })
        assertEquals("https://www.reddit.com/r/AskDocs/.rss", SourceDirectory.subredditCalled("r/AskDocs")?.url)
        assertNull("two words are no name", SourceDirectory.subredditCalled("space news"))
        assertEquals(listOf("", "940 members", "177k members", "1.2M members"), listOf(0L, 940L, 177_000L, 1_234_000L).map(SourceDirectory::members))
    }

    @Test fun `what Reddit's search says is read, without what is for adults`() {
        val found = SourceDirectory.subreddits(
            """{"data":{"children":[{"kind":"t5","data":{"display_name":"astronomy","subscribers":3100000,"public_description":"The night sky","community_icon":"https://styles.redditmedia.com/t5_x/icon.png?width=256&amp;s=1","over18":false}},
            {"kind":"t5","data":{"display_name":"notforhere","subscribers":5,"over18":true}},{"kind":"t5","data":{"display_name":"plain","subscribers":0,"public_description":null}}]}}""",
        )
        assertEquals(listOf("r/astronomy", "r/plain"), found.map { it.title })
        assertEquals("3.1M members · The night sky", found.first().desc)
        assertEquals("https://styles.redditmedia.com/t5_x/icon.png", found.first().image)
        assertNull(found.last().image)
        assertEquals("astronomy", RedditIcons.subreddit("https://www.reddit.com/r/Astronomy/.rss"))
        assertNull("several in one have no picture of their own", RedditIcons.subreddit("https://www.reddit.com/r/space+astronomy/.rss"))
        assertNotNull(found.first().url)
    }
}
