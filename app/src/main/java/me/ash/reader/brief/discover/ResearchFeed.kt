package me.ash.reader.brief.discover

import com.rometools.rome.feed.synd.SyndContentImpl
import com.rometools.rome.feed.synd.SyndEntry
import com.rometools.rome.feed.synd.SyndEntryImpl
import com.rometools.rome.feed.synd.SyndFeed
import com.rometools.rome.feed.synd.SyndFeedImpl
import java.io.IOException
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.coroutines.executeAsync
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.parser.Parser

/**
 * Lede (owner, 23 Dec, "research feeds in Add feeds"): new research papers on a subject, as a feed.
 *
 * Europe PMC (the European Bioinformatics Institute's open index: all of PubMed, PubMed Central and the preprint
 * servers such as medRxiv and bioRxiv) is asked for the papers whose title or abstract has the words, newest
 * first by the day it took them in, and the reply becomes the feed's items: the title, where and by whom it was
 * published, and the abstract. No account and no key; only the search words are sent.
 *
 * The address is Europe PMC's own search page for the words (so "open the site" shows the same search), with
 * `#lede-research=epmc` and the words after it: `&w=` the chips that may match (any of them), `&x=` the ones to
 * leave out, `&pre=0` for no preprints. A chip's words must all be in the title or abstract; a chip in quotes
 * is looked for as a phrase.
 */
object ResearchFeed : VirtualFeeds.Source {
    override val name = "research"

    private const val MARK = "#lede-research=epmc"
    private const val API = "https://www.ebi.ac.uk/europepmc/webservices/rest/search"
    private const val PAGE = "https://europepmc.org/search?query="
    private const val UA = "Lede/1.0 (RSS reader; https://github.com/anshuly315/Lede)"
    private const val COUNT = 40

    /** What a research feed looks for. */
    data class Words(val any: List<String>, val none: List<String> = emptyList(), val preprints: Boolean = true)

    override fun handles(url: String) = url.contains(MARK)
    override fun siteOf(url: String) = "https://europepmc.org/"

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun dec(s: String) = runCatching { URLDecoder.decode(s, "UTF-8") }.getOrDefault(s)

    /** The feed's address for [words]. */
    fun addressOf(words: Words): String {
        val any = words.any.map { it.replace('|', ' ').trim() }.filter { it.isNotBlank() }
        val none = words.none.map { it.replace('|', ' ').trim() }.filter { it.isNotBlank() }
        return PAGE + enc(queryOf(Words(any, none, words.preprints))) + MARK +
            "&w=" + enc(any.joinToString("|")) +
            (if (none.isNotEmpty()) "&x=" + enc(none.joinToString("|")) else "") +
            (if (!words.preprints) "&pre=0" else "")
    }

    /** The words an address holds, or null when it is not a research feed. */
    fun wordsOf(url: String): Words? {
        if (!handles(url)) return null
        val parts = url.substringAfter(MARK).split('&')
        fun part(key: String) = parts.firstOrNull { it.startsWith("$key=") }?.substringAfter('=')?.let { dec(it) }
            ?.split('|')?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
        return Words(part("w"), part("x"), preprints = parts.none { it == "pre=0" })
    }

    /** One chip as Europe PMC reads it: all its words in the title or abstract, or the phrase when it is in quotes. */
    private fun term(chip: String): String? {
        val phrase = chip.trim().let { it.length > 2 && it.first() in "\"“" && it.last() in "\"”" }
        // The marks of the search language are taken out, and so are its own words (AND, OR, NOT).
        val words = chip.lowercase().replace(Regex("[^\\p{L}\\p{N}'’.+-]+"), " ").trim().split(' ')
            .map { it.trim('-', '+', '.', '\'', '’') }.filter { it.isNotBlank() && it !in operators }
        return when {
            words.isEmpty() -> null
            phrase -> "TITLE_ABS:\"" + words.joinToString(" ") + "\""
            words.size == 1 -> "TITLE_ABS:" + words[0]
            else -> "TITLE_ABS:(" + words.joinToString(" AND ") + ")"
        }
    }

    private val operators = setOf("and", "or", "not")

    /** The search sent to Europe PMC: any chip of [Words.any], none of [Words.none], journals and (if wanted) preprints. */
    fun queryOf(words: Words): String {
        val any = words.any.mapNotNull { term(it) }
        val none = words.none.mapNotNull { term(it) }
        if (any.isEmpty()) return ""
        return "(" + any.joinToString(" OR ") + ")" +
            (if (none.isNotEmpty()) " NOT (" + none.joinToString(" OR ") + ")" else "") +
            " AND (SRC:MED OR SRC:PMC" + (if (words.preprints) " OR SRC:PPR" else "") + ")"
    }

    /** The request for [words]: the newest [COUNT], by the day Europe PMC first had them. */
    fun apiOf(words: Words): String =
        API + "?query=" + enc(queryOf(words)) + "&sort=" + enc("FIRST_IDATE_D desc") + "&resultType=core&pageSize=$COUNT&format=xml"

    override suspend fun build(client: OkHttpClient, url: String): SyndFeed {
        val words = wordsOf(url)?.takeIf { queryOf(it).isNotBlank() } ?: throw IOException("This research feed has no words to look for")
        val request = Request.Builder().url(apiOf(words)).header("User-Agent", UA).header("Accept", "application/xml").build()
        val reply = client.newCall(request).executeAsync().use { r ->
            if (!r.isSuccessful) throw IOException("Europe PMC answered ${r.code}")
            r.body.string()
        }
        return feedOf(url, words, reply)
    }

    /** The feed a Europe PMC reply (format=xml, resultType=core) makes, newest first as it came. */
    fun feedOf(url: String, words: Words, reply: String): SyndFeed {
        val doc = Jsoup.parse(reply, "", Parser.xmlParser())
        if (doc.selectFirst("responseWrapper") == null) throw IOException("Europe PMC's answer could not be read")
        val found = doc.select("resultList > result").mapNotNull { entry(it) }
        return SyndFeedImpl().apply {
            feedType = "atom_1.0"
            title = "Research: " + words.any.joinToString(" · ")
            link = url.substringBefore('#')
            description = "New papers from Europe PMC about " + words.any.joinToString(", ")
            entries = found
        }
    }

    private fun day(text: String): Date? =
        runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(text) }.getOrNull()

    /** "2026-12-22" as "22 Dec 2026". */
    private fun readable(text: String): String =
        day(text)?.let { SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(it) } ?: text

    /**
     * An abstract as paragraphs. Europe PMC sends a structured one as headings with text between them
     * ("Background", "Methods"); each heading runs into its paragraph in bold, as journals print them.
     */
    fun abstractHtml(raw: String): String {
        val body = Jsoup.parseBodyFragment(raw).body()
        val out = StringBuilder()
        var open = false
        fun close() {
            if (!open) return
            while (out.isNotEmpty() && out.last() == ' ') out.setLength(out.length - 1)
            out.append("</p>"); open = false
        }
        for (node in body.childNodes()) {
            val tag = (node as? Element)?.tagName()?.lowercase()
            when {
                tag == "h3" || tag == "h4" -> {
                    close()
                    val heading = (node as Element).text().trim().trimEnd(':', '.')
                    if (heading.isNotBlank()) { out.append("<p><b>").append(esc(heading)).append(".</b> "); open = true }
                }
                tag == "p" || tag == "div" -> { val inside = StringBuilder().also { plain(node, it, top = true) }; if (inside.isNotBlank()) { if (!open) out.append("<p>"); out.append(inside.trim()); open = true; close() } }
                else -> {
                    val inside = StringBuilder().also { plain(node, it, top = false) }
                    if (inside.isBlank() && !open) continue
                    if (!open) { out.append("<p>"); open = true }
                    out.append(inside)
                }
            }
        }
        close()
        return out.toString()
    }

    private val marks = setOf("b", "i", "em", "strong", "sub", "sup")

    /** [node] as text with only bold, italic, sub- and superscript kept: whatever else the abstract carries is dropped. */
    private fun plain(node: Node, out: StringBuilder, top: Boolean) {
        when (node) {
            is TextNode -> out.append(esc(node.text()))
            is Element -> {
                val keep = !top && node.tagName().lowercase() in marks
                if (keep) out.append('<').append(node.tagName().lowercase()).append('>')
                node.childNodes().forEach { plain(it, out, top = false) }
                if (keep) out.append("</").append(node.tagName().lowercase()).append('>')
            }
            else -> Unit
        }
    }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    /** "Smith J, Doe A, Roe B, and 9 others" from the full list. */
    private fun authors(all: String): String {
        val names = all.trimEnd('.').split(", ").map { it.trim() }.filter { it.isNotBlank() }
        return if (names.size <= 4) names.joinToString(", ") else names.take(3).joinToString(", ") + ", and ${names.size - 3} others"
    }

    private fun entry(r: Element): SyndEntry? {
        fun own(tag: String) = r.children().firstOrNull { it.tagName() == tag }?.text()?.trim().orEmpty()
        val id = own("id")
        val source = own("source")
        val headline = Jsoup.parse(own("title")).text().trim().trimEnd('.')
        if (id.isBlank() || source.isBlank() || headline.isBlank()) return null
        val page = "https://europepmc.org/article/$source/$id"
        val preprint = source == "PPR"
        val journal = r.selectFirst("journalInfo > journal > title")?.text()?.trim()
            ?: r.selectFirst("bookOrReportDetails > publisher")?.text()?.trim().orEmpty()
        val kinds = r.select("pubTypeList > pubType").map { it.text().trim() }
            .filter { k -> telling.any { it.equals(k, ignoreCase = true) } }
        val published = own("firstPublicationDate")
        val line = listOfNotNull(
            journal.takeIf { it.isNotBlank() }?.let { "<b>" + esc(it) + "</b>" },
            "Preprint, not peer reviewed".takeIf { preprint },
            kinds.joinToString(", ").takeIf { it.isNotBlank() }?.let { esc(it) },
            published.takeIf { it.isNotBlank() }?.let { "published " + esc(readable(it)) },
            "open access".takeIf { own("isOpenAccess") == "Y" },
        ).joinToString(" · ")
        val who = authors(own("authorString"))
        val abstract = abstractHtml(own("abstractText"))
        val doi = own("doi")
        val html = buildString {
            if (line.isNotBlank()) append("<p>").append(line).append("</p>")
            append(abstract.ifBlank { "<p>Europe PMC has no abstract for this paper.</p>" })
            if (who.isNotBlank()) append("<p>").append(esc(who)).append("</p>")
            append("<p>")
            if (doi.isNotBlank()) append("<a href=\"https://doi.org/").append(esc(doi)).append("\">doi:").append(esc(doi)).append("</a> · ")
            append("<a href=\"").append(page).append("\">Europe PMC</a></p>")
        }
        return SyndEntryImpl().apply {
            title = headline
            link = page
            uri = page
            author = who.substringBefore(',').takeIf { it.isNotBlank() }?.let { first -> if (who.contains(',')) "$first et al." else first }
            // The day Europe PMC took it in, which is the order of the feed (a paper's own date can be months
            // before or after it shows up); its publication date is in the first line of the text.
            publishedDate = day(own("firstIndexDate")) ?: day(published)
            description = SyndContentImpl().apply { type = "text/html"; value = html }
        }
    }

    /** The kinds of paper worth a word in the list (the rest, such as "Journal Article", say nothing). */
    private val telling =
        listOf("Randomized Controlled Trial", "Clinical Trial", "Meta-Analysis", "Systematic Review", "Review", "Practice Guideline",
            "Guideline", "Case Reports", "Observational Study", "Comparative Study", "Multicenter Study", "Editorial", "Letter", "Comment",
            "Retracted Publication", "Retraction of Publication", "Published Erratum")
}
