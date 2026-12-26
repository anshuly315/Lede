package me.ash.reader.brief.discover

import com.rometools.rome.feed.synd.SyndContentImpl
import com.rometools.rome.feed.synd.SyndEnclosureImpl
import com.rometools.rome.feed.synd.SyndEntry
import com.rometools.rome.feed.synd.SyndFeed
import com.rometools.rome.feed.synd.SyndPersonImpl
import com.rometools.rome.io.SyndFeedInput
import com.rometools.rome.io.XmlReader
import java.io.ByteArrayInputStream
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.TextNode

/**
 * Lede (owner, 26 Dec): reads the answers of Open RSS and Redlisten (RedditRoutes). The two write the same post differently, so
 * it is put into one form here: the same link (Lede tells new posts from old ones by it), a real page of the post's picture, words
 * and link, and a plain line for the list, without "submitted by /u/name [link] [comments]".
 */
internal object RedditPosts {
    private val POST = Regex("/comments/([a-z0-9]+)", RegexOption.IGNORE_CASE)
    private val SIGNED = Regex("^-?\\s*(?:submitted by\\s+|\\()/?u/[\\w-]+\\)?.*$", RegexOption.IGNORE_CASE)
    private const val COMMENTS = "Comments on Reddit"
    private val PICTURE = Regex("\\.(?:jpe?g|png|gif|webp)(?:\\?.*)?$", RegexOption.IGNORE_CASE)

    /** The post's own id: Reddit gives them out in order, so a later post has a higher one. */
    fun id(link: String?): String? = link?.let { POST.find(it)?.groupValues?.get(1)?.lowercase() }

    /** Whether [link] is a post on Reddit. */
    fun isPost(link: String): Boolean = id(link) != null && hostOf(link)?.let { it == "reddit.com" || it.endsWith(".reddit.com") } == true

    /**
     * Where a post leads that shares a story of another site, from its page ([html]) as [page] wrote it, or as Reddit's own feed did
     * ("[link] [comments]"). Null for a post that is all here: its own words, a picture or a video of Reddit's.
     */
    fun leadsTo(html: String, link: String): String? {
        if (!isPost(link)) return null
        val body = Jsoup.parseBodyFragment(html).body()
        val lines = body.children()
        val a = lines.getOrNull(lines.indexOfLast { it.text() == COMMENTS } - 1)?.takeIf { it.tagName() == "p" }?.children()?.singleOrNull()?.takeIf { it.tagName() == "a" && it.text() == hostOf(it.attr("href")) }
            ?: body.select("a").firstOrNull { it.text().trim() == "[link]" }
        val to = a?.attr("href")?.takeIf { it.startsWith("http") && !PICTURE.containsMatchIn(it) } ?: return null
        return to.takeUnless { hostOf(it).let { host -> host == null || host.endsWith("redd.it") || host.endsWith("reddit.com") } }
    }

    /** The full article of a post that shares [story]: that story, what the post itself says under it, and the way to the comments. */
    fun withStory(html: String, link: String, story: String): String {
        val body = Jsoup.parseBodyFragment(html).body()
        body.select("img, picture, figure, video, iframe").remove() // the story has its own
        val lead = body.children().filter { p -> p.text() == COMMENTS || p.select("a").singleOrNull()?.let { it.text() == p.text() && it.text() == hostOf(it.attr("href")) } == true }
        val own = if (lead.isEmpty()) "" else { lead.forEach { it.remove() }; if (body.hasText()) "<blockquote>${body.html()}</blockquote>" else "" } // not in Reddit's own old form, which only signs
        return story + own + commentsLine(link)
    }

    /** The way to a post's comments, as the last line of its page. */
    fun commentsLine(link: String): String = Element("p").appendChild(Element("a").attr("href", link).text(COMMENTS)).outerHtml()

    /** The feed in [bytes], newest post first, named after [address]. */
    fun feed(address: RedditAddress, bytes: ByteArray): SyndFeed {
        val feed = ByteArrayInputStream(bytes).use { SyndFeedInput().build(XmlReader(it, "application/xml; charset=UTF-8")) }
        feed.title = address.name
        feed.link = address.site
        feed.description = ""
        feed.entries = feed.entries.onEach(::tidy).distinctBy { it.link }.sortedByDescending { it.publishedDate?.time ?: 0L }
        return feed
    }

    private fun tidy(e: SyndEntry) {
        val link = linkOf(e.link ?: e.uri.orEmpty())
        e.link = link
        e.uri = link
        e.title = e.title?.trim().orEmpty().ifEmpty { "Post" }
        val by = e.author?.trim()?.removePrefix("/")?.takeIf { it.isNotBlank() && "[deleted]" !in it }
        e.authors = listOfNotNull(by?.let { SyndPersonImpl().apply { name = it } })
        e.publishedDate = e.publishedDate ?: e.updatedDate
        val html = e.contents.firstOrNull()?.value ?: e.description?.value.orEmpty()
        val (page, line) = page(html, link)
        e.contents = listOf(SyndContentImpl().apply { type = "text/html"; value = page })
        // The list's picture as it is written in the page: Reddit's picture addresses are signed, and a small one comes beside them.
        Jsoup.parseBodyFragment(page).selectFirst("img[src^=http]")?.attr("src")?.let { e.enclosures = listOf(SyndEnclosureImpl().apply { url = it; type = "image/jpeg" }) }
        e.description = SyndContentImpl().apply { type = "text/plain"; value = line }
    }

    /** `https://www.reddit.com/r/name/comments/id/words/`, the form Lede has always kept, whichever way it came. */
    internal fun linkOf(link: String): String {
        val path = Regex("^https?://(?:www\\.|old\\.|new\\.|np\\.)?reddit\\.com/([^?#]+)", RegexOption.IGNORE_CASE).find(link.trim())?.groupValues?.get(1) ?: return link.trim()
        return "https://www.reddit.com/" + path.trimEnd('/') + "/"
    }

    /** A post's page and its line in the list, from what a service sent. */
    internal fun page(html: String, link: String): Pair<String, String> {
        val body = Jsoup.parseBodyFragment(html).body()
        var outside: String? = null
        // Redlisten's end of a post: "submitted by /u/name [link] [comments]".
        body.select("a").forEach { a ->
            when (a.text().trim()) {
                "[link]" -> { outside = a.attr("href"); a.remove() }
                "[comments]" -> a.remove()
            }
        }
        body.childNodes().filterIsInstance<TextNode>().filter { SIGNED.matches(it.text().trim()) }.forEach { it.remove() }
        // Open RSS's: "- (/u/name) December 25, 2026".
        body.select("p").lastOrNull()?.let { if (SIGNED.matches(it.text().trim())) it.remove() }
        // Redlisten leaves a post's words in Reddit's own marks, with <br/> for the ends of lines.
        body.select("div.md").forEach { md ->
            md.select("br").forEach { it.replaceWith(TextNode("\n")) }
            val words = md.select("p").joinToString("\n\n") { it.wholeText() }.ifBlank { md.wholeText() }
            if (words.isBlank()) md.remove() else md.html(marks(words)).unwrap()
        }
        body.select("> br").forEach { it.remove() }
        // A picture that only leads to the post it is on is just a picture.
        body.select("a:has(img)").forEach { a -> if (id(a.attr("href")) != null || a.attr("href").isBlank()) a.unwrap() }
        // Open RSS writes a link post as the bare address: it gets the same line as Redlisten's.
        body.select("p").forEach { p ->
            val a = p.children().singleOrNull()?.takeIf { it.tagName() == "a" && it.selectFirst("img") == null } ?: return@forEach
            val to = a.attr("href")
            if (outside == null && p.text().trim() == a.text().trim() && a.text().trim() == to && body.select("p").size == 1) { outside = to; p.remove() }
        }
        body.select("p").forEach { if (it.text().isBlank() && it.selectFirst("img, video, iframe, picture") == null) it.remove() }
        val line = body.text().replace(Regex("\\s+"), " ").trim()

        val to = outside?.trim()?.takeIf { it.startsWith("http") && id(it) == null }
        val host = to?.let { hostOf(it) }
        if (to != null && host != null) {
            if (PICTURE.containsMatchIn(to)) { if (body.selectFirst("img") == null) body.prependChild(Element("p").appendChild(Element("img").attr("src", to))) }
            else body.appendChild(Element("p").appendChild(Element("a").attr("href", to).text(named(host, to))))
        }
        body.append(commentsLine(link))
        return body.html() to line.ifEmpty { host?.takeIf { !it.endsWith("redd.it") && !it.endsWith("reddit.com") && !PICTURE.containsMatchIn(to.orEmpty()) }.orEmpty() }
    }

    private fun hostOf(url: String) = url.substringAfter("://").substringBefore('/').substringBefore(':').removePrefix("www.").lowercase().ifBlank { null }

    private fun named(host: String, url: String) = when {
        host == "v.redd.it" -> "Video on Reddit"
        host.endsWith("reddit.com") && "/gallery/" in url -> "Gallery on Reddit"
        else -> host
    }

    // ---- Reddit's marks (Markdown), as far as posts use them ----

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    /** [text] in Reddit's marks as HTML. Anything that is not a mark is shown as it was written. */
    internal fun marks(text: String): String {
        val out = StringBuilder()
        val para = mutableListOf<String>()
        var list: String? = null
        fun endPara() { if (para.isNotEmpty()) { out.append("<p>").append(para.joinToString("<br>") { inline(it) }).append("</p>"); para.clear() } }
        fun endList() { list?.let { out.append("</$it>") }; list = null }
        var code: StringBuilder? = null
        for (raw in text.replace("\r\n", "\n").replace('\u00A0', ' ').split('\n')) {
            val row = raw.trim()
            if (row.startsWith("```")) {
                val c = code
                if (c == null) { endPara(); endList(); code = StringBuilder() } else { out.append("<pre>").append(esc(c.toString().trimEnd('\n'))).append("</pre>"); code = null }
                continue
            }
            if (code != null) { code!!.append(raw).append('\n'); continue }
            val head = HEADING.matchEntire(row)
            val dot = DOT.matchEntire(row)
            val number = NUMBER.matchEntire(row)
            when {
                row.isEmpty() || row == "&#x200B;" || row == "\u200B" -> { endPara(); endList() }
                RULE.matches(row) -> { endPara(); endList(); out.append("<hr>") }
                head != null -> { endPara(); endList(); out.append("<h3>").append(inline(head.groupValues[2])).append("</h3>") }
                row.startsWith(">!") -> { endList(); para += row }
                row.startsWith(">") -> { endPara(); endList(); out.append("<blockquote>").append(inline(row.trimStart('>', ' '))).append("</blockquote>") }
                dot != null || number != null -> {
                    endPara()
                    val kind = if (dot != null) "ul" else "ol"
                    if (list != kind) { endList(); out.append("<$kind>"); list = kind }
                    out.append("<li>").append(inline((dot ?: number)!!.groupValues[1])).append("</li>")
                }
                else -> { endList(); para += row }
            }
        }
        code?.let { out.append("<pre>").append(esc(it.toString().trimEnd('\n'))).append("</pre>") }
        endPara(); endList()
        return out.toString().replace("</blockquote><blockquote>", "<br>")
    }

    private val HEADING = Regex("^(#{1,6})\\s+(.+?)\\s*#*$")
    private val DOT = Regex("^[*+\\-•]\\s+(.+)$")
    private val NUMBER = Regex("^\\d{1,3}[.)]\\s+(.+)$")
    private val RULE = Regex("^(?:\\*\\s*){3,}$|^(?:-\\s*){3,}$|^(?:_\\s*){3,}$")
    private val LINK = Regex("\\[([^\\[\\]]*(?:\\[[^\\]]*\\][^\\[\\]]*)*)\\]\\((https?://[^\\s()]*(?:\\([^\\s()]*\\)[^\\s()]*)*)(?:\\s+[\"'][^)]*[\"'])?\\)")
    private val BARE = Regex("(?<![\\w\"'=/])https?://[^\\s<>()\\[\\]\"]+[^\\s<>()\\[\\]\".,;:!?']")
    private val CODE = Regex("`([^`]+)`")

    /** The marks inside a line: links, bold, italics, struck out, code. */
    private fun inline(row: String): String {
        val kept = mutableListOf<String>() // finished pieces, out of the way of the marks that follow
        fun keep(html: String): String { kept += html; return "\uE000${kept.size - 1}\uE001" }
        var s = row.replace("&#x200B;", "").replace("&nbsp;", " ").replace("&amp;", "&").replace("&gt;", ">").replace("&lt;", "<")
        s = CODE.replace(s) { keep("<code>" + esc(it.groupValues[1]) + "</code>") }
        s = LINK.replace(s) { m ->
            val words = m.groupValues[1].trim().ifEmpty { m.groupValues[2] }
            keep("<a href=\"${esc(m.groupValues[2])}\">" + bold(esc(if (words.startsWith("http")) shorter(words) else words)) + "</a>")
        }
        s = BARE.replace(s) { keep("<a href=\"${esc(it.value)}\">${esc(shorter(it.value))}</a>") }
        s = bold(esc(s.replace(Regex("\\\\([\\\\`*_{}\\[\\]()#+\\-.!~>^|])"), "$1")))
        while (true) {
            val next = Regex("\uE000(\\d+)\uE001").replace(s) { kept[it.groupValues[1].toInt()] }
            if (next == s) return s
            s = next
        }
    }

    private fun bold(s: String) = s
        .replace(Regex("\\*\\*(?=\\S)(.+?)(?<=\\S)\\*\\*"), "<b>$1</b>").replace(Regex("(?<![\\w_])__(?=\\S)(.+?)(?<=\\S)__(?![\\w_])"), "<b>$1</b>")
        .replace(Regex("(?<![\\w*])\\*(?=[^\\s*])([^*]+?)(?<=[^\\s*])\\*(?![\\w*])"), "<i>$1</i>").replace(Regex("(?<![\\w_])_(?=[^\\s_])([^_]+?)(?<=[^\\s_])_(?![\\w_])"), "<i>$1</i>")
        .replace(Regex("~~(?=\\S)(.+?)(?<=\\S)~~"), "<s>$1</s>")

    /** An address as words: its site and a little of the page. */
    private fun shorter(url: String): String = url.substringAfter("://").removePrefix("www.").trimEnd('/').let { if (it.length <= 42) it else it.take(40) + "…" }
}
