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
import org.jsoup.nodes.Element
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.OffsetDateTime
import java.util.Locale
import me.ash.reader.brief.discover.TelegramFeed

/**
 * Lede (owner, 6 Dec, after NewsBlur's "Web Feed"): follow a page that has no RSS. The phone reads the
 * page, finds its list of stories (the largest group of similar links with real headlines), and turns
 * them into a feed. Nothing goes to a server: the page is read again at every refresh.
 *
 * A web feed is stored as the page address with `#lede-web` on the end (`#lede-web=<words>` when the
 * reader said which stories: words a story's link or headline must contain, or a CSS selector).
 * The fragment never reaches the site, so the address stays a normal web address.
 */
object WebFeed {
    const val MARK = "#lede-web"

    fun isWeb(url: String) = url.contains(MARK)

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

    /** The feed for [url] (a web-feed address) from the page's HTML. */
    fun build(url: String, html: String): SyndFeed {
        val page = pageOf(url)
        val doc = Jsoup.parse(html, page)
        val (want, none) = split(hintOf(url))
        val stories =
            if (want == WebSitemap.HINT) WebSitemap.entries(html, page, none) // Lede (19 Dec, step 8): a site's sitemap
            else stories(doc, page, want).filterNot { e -> none.any { w -> w in e.title.orEmpty().lowercase() || w in e.link.orEmpty().lowercase() } }
        return SyndFeedImpl().apply {
            feedType = "rss_2.0"
            title = doc.title().substringBefore(" | ").substringBefore(" – ").trim().ifBlank { URI(page).host.removePrefix("www.") }
            link = page
            description = doc.selectFirst("meta[name=description]")?.attr("content").orEmpty().ifBlank { "Stories from $page" }
            entries = stories
        }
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
            link = "$page#lede-v=$print"
            uri = link
            publishedDate = Date()
            description = SyndContentImpl().apply { type = "text/plain"; value = main.take(800) }
        })
    }

    /** What [build] would list, for the preview before following. */
    fun preview(url: String, html: String): List<Pair<String, String>> = build(url, html).entries.map { it.title to it.link }

    private val SKIP = Regex("(?i)/(tag|tags|category|categories|author|authors|login|signin|signup|subscribe|account|search|about|contact|privacy|terms|cookie)(/|$)")

    private fun stories(doc: Document, page: String, hint: String): List<SyndEntry> {
        val host = runCatching { URI(page).host.removePrefix("www.") }.getOrDefault("")
        if (host == "t.me") return telegram(doc) // Lede (owner, 8 Dec): a public Telegram channel
        if (hint == WATCH) return watch(doc, page) // Lede (owner, 8 Dec): watch a page for changes
        val selector = hint.takeIf { it.startsWith(".") || it.startsWith("#") || it.contains(" ") && it.any { c -> c in ".#>[" } }
        val anchors: List<Element> =
            if (selector != null) runCatching { doc.select(selector).flatMap { if (it.tagName() == "a") listOf(it) else it.select("a[href]") }.filter { it.text().isNotBlank() } }.getOrDefault(emptyList())
            else doc.select("a[href]").filter { a ->
                val href = a.absUrl("href")
                val text = a.text().trim()
                href.startsWith("http") && text.length in 20..220 &&
                    runCatching { URI(href).host.removePrefix("www.") }.getOrDefault("").endsWith(host) &&
                    href.substringBefore('#').trimEnd('/') != page.trimEnd('/') && !SKIP.containsMatchIn(href) &&
                    (hint.isBlank() || hint.lowercase().split(' ').all { w -> w in href.lowercase() || w in text.lowercase() })
            }
        if (anchors.isEmpty()) return emptyList()
        // The story list: links that sit in the same kind of place on the page (the same chain of tags and classes).
        val groups = anchors.groupBy { signature(it) }
        val best = if (selector != null) anchors else groups.values.filter { it.size >= 3 }.maxByOrNull { g -> g.size * 2 + g.count { inHeading(it) } * 3 } ?: anchors
        val now = System.currentTimeMillis()
        return best.distinctBy { it.absUrl("href").substringBefore('#') }.take(40).mapIndexed { i, a ->
            val box = container(a)
            val summary = box?.select("p")?.firstOrNull { it.text().length > 40 && it.text() != a.text() }?.text().orEmpty()
            val img = (box?.selectFirst("img[src], img[data-src]"))?.let { it.absUrl("src").ifBlank { it.absUrl("data-src") } }.orEmpty()
            val time = box?.selectFirst("time[datetime]")?.attr("datetime")?.let { parseDate(it) }
            SyndEntryImpl().apply {
                title = a.text().trim()
                link = a.absUrl("href").substringBefore('#')
                description = SyndContentImpl().apply {
                    type = "text/html"
                    value = (if (img.startsWith("http")) "<img src=\"$img\"/>" else "") + (if (summary.isNotBlank()) "<p>${org.jsoup.nodes.Entities.escape(summary)}</p>" else "")
                }
                // No date on the page: keep the page's order (newest first, as most lists are).
                publishedDate = time ?: Date(now - i * 60_000L)
            }
        }
    }

    /** Lede (owner, 12 Dec): one group of similar links on a page, for the AI to choose from. */
    data class Group(val selector: String, val size: Int, val samples: List<String>)

    /**
     * The groups of similar links on the page (the same kind of place, as [stories] groups them), biggest
     * first, each with a CSS selector that finds that group again at every refresh.
     */
    fun groups(page: String, html: String, max: Int = 10): List<Group> {
        val doc = Jsoup.parse(html, page)
        val host = runCatching { URI(page).host.removePrefix("www.") }.getOrDefault("")
        val anchors = doc.select("a[href]").filter { a ->
            val href = a.absUrl("href")
            href.startsWith("http") && a.text().trim().length in 12..220 && !SKIP.containsMatchIn(href) &&
                runCatching { URI(href).host.removePrefix("www.") }.getOrDefault("").endsWith(host)
        }
        return anchors.groupBy { signature(it) }.values
            .filter { it.size >= 3 }
            .mapNotNull { g ->
                val sel = selectorFor(g.first()) ?: return@mapNotNull null
                // The selector must find this group again (and not much else).
                val again = runCatching { doc.select(sel).size }.getOrDefault(0)
                if (again < g.size || again > g.size * 3) return@mapNotNull null
                Group(sel, g.size, g.map { it.text().trim().take(80) }.distinct().take(3))
            }
            .distinctBy { it.selector }
            .sortedByDescending { it.size }
            .take(max)
    }

    private val PLAIN_CLASS = Regex("^[A-Za-z_][A-Za-z0-9_-]{0,40}$")

    /** "div.list > h2 > a": the link's tag with up to three of its parents and their plain class names. */
    private fun selectorFor(a: Element): String? {
        fun part(e: Element) = e.tagName() + e.classNames().filter { PLAIN_CLASS.matches(it) }.sorted().take(2).joinToString("") { ".$it" }
        val chain = a.parents().take(3).reversed().map(::part) + "a"
        return chain.joinToString(" > ").takeIf { it.isNotBlank() }
    }

    private fun inHeading(a: Element) = a.parents().take(3).any { it.tagName() in setOf("h1", "h2", "h3", "h4") } || a.selectFirst("h1, h2, h3, h4") != null

    private fun signature(a: Element): String =
        a.parents().take(4).joinToString(">") { p -> p.tagName() + "." + p.classNames().sorted().take(2).joinToString(".") }

    private fun container(a: Element): Element? =
        a.parents().take(5).firstOrNull { p -> p.tagName() in setOf("article", "li") || p.select("a[href]").size in 1..4 && p.text().length > a.text().length + 30 }

    private fun parseDate(s: String): Date? = runCatching { Date.from(OffsetDateTime.parse(s).toInstant()) }.getOrNull()
        ?: runCatching { Date.from(Instant.parse(s)) }.getOrNull()
        ?: runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(s.take(10)) }.getOrNull()
}
