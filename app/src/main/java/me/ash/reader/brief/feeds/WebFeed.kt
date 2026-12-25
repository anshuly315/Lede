package me.ash.reader.brief.feeds

import com.rometools.rome.feed.synd.SyndContentImpl
import com.rometools.rome.feed.synd.SyndEntry
import com.rometools.rome.feed.synd.SyndEntryImpl
import com.rometools.rome.feed.synd.SyndFeed
import com.rometools.rome.feed.synd.SyndFeedImpl
import java.net.URI
import java.util.Date
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.net.URLDecoder
import java.net.URLEncoder
import me.ash.reader.brief.discover.TelegramFeed

/**
 * Lede (owner, 6 Dec, after NewsBlur's "Web Feed"): follow a page that has no RSS. The phone reads the
 * page, finds its list of stories ([PageStories]), and turns them into a feed. Nothing goes to a
 * server: the page is read again at every refresh ([WebPages]).
 *
 * A web feed is stored as the page address with `#lede-web` on the end (`#lede-web=<words>` when the
 * reader said which stories: words a story's link or headline must contain, or a CSS selector).
 * The fragment never reaches the site, so the address stays a normal web address. The word [LIVE] in it
 * marks a page whose list only shows in a browser.
 */
object WebFeed {
    const val MARK = "#lede-web"

    fun isWeb(url: String) = url.contains(MARK)

    /** Lede (owner, 25 Dec): "@live" in the address: the page is opened in the hidden browser, its list isn't in the plain page. */
    private const val LIVE = "@live"

    fun isLive(url: String) = isWeb(url) && LIVE in hintOf(url).split(' ')

    fun asLive(url: String) = if (isLive(url)) url else addressOf(pageOf(url), (LIVE + " " + hintOf(url)).trim())

    /** The reader's part of the address ("which stories", leave-out words), without Lede's own mark. */
    private fun askedOf(url: String) = split(hintOf(url).split(' ').filter { it != LIVE }.joinToString(" "))

    fun addressOf(page: String, which: String = "", leaveOut: List<String> = emptyList()): String {
        val base = page.trim().substringBefore('#').let { if (it.startsWith("http", true)) it else "https://$it" }
        // Lede (19 Dec, step 8): leave-out words ride along as "-word" after the rest.
        val all = (listOf(which.trim()) + leaveOut.map { it.trim().removePrefix("-") }.filter { it.isNotBlank() }.map { "-$it" }).filter { it.isNotBlank() }.joinToString(" ")
        return if (all.isBlank()) base + MARK else base + MARK + "=" + URLEncoder.encode(all, "UTF-8")
    }

    /** Lede (19 Dec, step 8): words, comma or space separated, as a clean list. */
    fun words(text: String): List<String> = text.split(',', ' ', ';').map { it.trim().removePrefix("-") }.filter { it.length >= 2 }.distinct()

    /** The hint without its leave-out words, and the leave-out words. */
    private fun split(hint: String): Pair<String, List<String>> {
        val parts = hint.split(' ')
        val none = parts.filter { it.length > 1 && it.startsWith("-") }.map { it.drop(1).lowercase() }
        return parts.filterNot { it.length > 1 && it.startsWith("-") }.joinToString(" ").trim() to none
    }

    fun pageOf(url: String) = url.substringBefore('#')

    private fun hintOf(url: String) = url.substringAfter("$MARK=", "").let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }

    /** Whether the reader said which stories: by words, or by picking the list. */
    fun isAsked(url: String): Boolean = askedOf(url).first.isNotBlank()

    /** Whether a page without stories means something is wrong, not that no story has the reader's words today. */
    fun expectsStories(url: String): Boolean = askedOf(url).let { (want, none) -> none.isEmpty() && (want.isBlank() || PageStories.isSelector(want)) }

    /**
     * The feed for [url] (a web-feed address) from the page's HTML. [arrived]: this is a refresh at that time, so a
     * story with no day of its own that Lede hasn't seen before is new now, whatever day its row or file suggests.
     */
    fun build(url: String, html: String, arrived: Date? = null): SyndFeed {
        val page = pageOf(url)
        val doc = Jsoup.parse(html, page)
        val (want, none) = askedOf(url)
        val stories =
            if (want == WebSitemap.HINT) WebSitemap.entries(html, page, none) // Lede (19 Dec, step 8): a site's sitemap
            else stories(doc, page, want).filterNot { e -> none.any { w -> w in e.title.orEmpty().lowercase() || w in e.link.orEmpty().lowercase() } }
        if (arrived != null) stories.forEachIndexed { i, e -> if (e.publishedDate == null) e.updatedDate = Date(arrived.time - i * 60_000L) }
        return SyndFeedImpl().apply {
            feedType = "rss_2.0"
            title = titleOf(doc, page)
            link = page
            description = doc.selectFirst("meta[name=description]")?.attr("content").orEmpty().ifBlank { "Stories from $page" }
            entries = stories
        }
    }

    /** The page's name. A site that gives all its pages the site's name ("AIIMS Jodhpur") gets the page's heading before it. */
    private fun titleOf(doc: Document, page: String): String {
        val site = PageWords.siteName(doc.title()).substringBefore(" | ").substringBefore(" – ").trim()
            .ifBlank { doc.selectFirst("meta[property=og:site_name]")?.attr("content").orEmpty().trim() }
            .ifBlank { page.substringAfter("://").substringBefore('/').removePrefix("www.") }
        if (site.length > 30 || runCatching { URI(page).path }.getOrNull().orEmpty().trim('/').isEmpty()) return site
        val heading = doc.select("main h1, main h2, h1").map { it.text().trim() }.firstOrNull { it.length in 4..50 } ?: return site
        return if (heading.contains(site, true) || site.contains(heading, true)) site else "$heading · $site"
    }

    /**
     * Lede (owner, 8 Dec): the posts of a public Telegram channel's page (t.me/s/name), newest first:
     * the text (its first line as the title), the picture, the date and the post's link.
     */
    private fun telegram(doc: Document): List<SyndEntry> = TelegramFeed.entries(doc) // Lede (19 Dec): albums, videos, polls, forwards

    /**
     * Lede (owner, 8 Dec): from the stories the reader kept and the ones they unticked, a part of the
     * address that every kept link has and no unticked one has (like "news" or "2026"), or null.
     */
    fun hintFrom(kept: List<String>, dropped: List<String>): String? {
        fun parts(u: String) = runCatching { URI(u).path }.getOrDefault("").split('/', '-', '_').filter { it.length >= 3 }.map { it.lowercase() }.toSet()
        if (kept.isEmpty()) return null
        val common = kept.map(::parts).reduce { a, b -> a intersect b }
        return common.firstOrNull { c -> dropped.none { c in parts(it) } }
    }

    /** Lede (owner, 8 Dec): the "which stories" word that means: watch the whole page for changes. */
    const val WATCH = "@watch"

    /** In the address of a watched page's story, before the fingerprint of the page's words. */
    const val CHANGED = "#lede-v="

    /**
     * Lede (owner, 8 Dec, toolbox idea after changedetection.io): a watched page is one story whose
     * address carries a fingerprint of the page's main text; when the text changes, the fingerprint
     * does, so a new story ("Changed: …") arrives with the start of the new text.
     */
    private fun watch(doc: Document, page: String): List<SyndEntry> {
        val body = doc.body()?.clone() ?: return emptyList()
        body.select("script, style, noscript, nav, header, footer, aside, form, iframe").remove()
        val main = (body.selectFirst("main, article, [role=main], #content, .content") ?: body).text().replace(Regex("\\s+"), " ").trim()
        if (main.isBlank()) return emptyList()
        // Numbers that tick on every visit (times, counters) would look like changes: leave digits out.
        val print = main.replace(Regex("\\d+"), "#").hashCode().toUInt().toString(16)
        val title = doc.title().ifBlank { page }
        return listOf(SyndEntryImpl().apply {
            this.title = "Changed: $title"
            link = page + CHANGED + print
            uri = link
            publishedDate = Date()
            description = SyndContentImpl().apply { type = "text/plain"; value = main.take(800) }
        })
    }

    /** What [build] would list, for the preview before following. */
    fun preview(url: String, html: String): List<Pair<String, String>> = build(url, html).entries.map { it.title to it.link }

    /**
     * The page's list ([PageStories]) as entries. A story whose day the page doesn't say carries its likely day apart
     * ([SyndEntry.getUpdatedDate]): on the first reading that is the best there is.
     */
    private fun stories(doc: Document, page: String, hint: String): List<SyndEntry> {
        val host = runCatching { URI(page).host.removePrefix("www.") }.getOrDefault("")
        if (host == "t.me") return telegram(doc) // Lede (owner, 8 Dec): a public Telegram channel
        if (hint == WATCH) return watch(doc, page) // Lede (owner, 8 Dec): watch a page for changes
        val now = System.currentTimeMillis()
        return PageStories.find(doc, page, hint).mapIndexed { i, story ->
            SyndEntryImpl().apply {
                title = story.title
                link = story.link
                uri = story.link
                description = SyndContentImpl().apply { type = "text/html"; value = story.html }
                if (story.date != null) publishedDate = story.date
                // No day anywhere above it on the page: new now, each a minute before the one above.
                else updatedDate = story.guess ?: Date(now - i * 60_000L)
            }
        }
    }

    /** Lede (owner, 12 Dec): one list on a page, for the reader or the AI to choose from. */
    data class Group(val selector: String, val size: Int, val samples: List<String>, val kind: PageStories.Kind = PageStories.Kind.Links)

    /** The lists on the page, the likeliest first, each with a CSS selector that finds that list again at every refresh. */
    fun groups(page: String, html: String, max: Int = 10): List<Group> =
        PageStories.lists(Jsoup.parse(html, page), page).take(max).mapNotNull { l ->
            l.selector?.let { Group(it, l.count, l.samples.map { s -> s.take(80) }.distinct(), l.kind) }
        }
}
