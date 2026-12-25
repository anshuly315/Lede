package me.ash.reader.brief.feeds

import java.util.IdentityHashMap
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.TextNode

/** Words on a page: which of them say something, and which only say how to open what they stand on. For [PageStories]. */
internal object PageWords {
    const val HEADS = "h1, h2, h3, h4, h5, h6"

    private const val WORD = "view|download|downloads|click|here|read|more|show|see|open|details?|documents?|docs?|files?|attachments?|pdf|links?|page|english|hindi|to|the|for|full|new|notice|notification|get|now|visit|apply|online|website|annexure|copy|advertisement|advt|learn|know|explore|continue|reading|\\d{1,3}|देखें|देखे|डाउनलोड|पीडीएफ|फ़ाइल|फाइल|यहां|यहाँ|क्लिक|करें|के|लिए|और|पढ़ें"

    /** Neither letter nor digit in any script. Java's \W counts Hindi letters as gaps, and "12वां योग दिवस" looked like "12". */
    private const val BETWEEN = "[^\\p{L}\\p{M}\\p{N}]"

    /** "View Document", "Click here", "Download (PDF)", "120 kb": words that say how to open a notice, not what it is. */
    private val GENERIC = Regex("(?i)^$BETWEEN*(?:(?:$WORD)(?:$BETWEEN+|$)){0,5}(?:[\\d.,]+\\s*(?:kb|mb|bytes|केबी|एमबी)$BETWEEN*)?$")
    private val FILE_SIZE = Regex("(?i)\\s*[(\\[]?\\s*(?:pdf|docx?|xlsx?)?\\s*[,:-]?\\s*[\\d.,]+\\s*(?:kb|mb)\\s*[)\\]]?\\s*(?:view|download)?\\s*$")

    /** What sites call the list a reader wants. */
    val NEWS = Regex("(?i)\\b(news|notices?|notice ?board|notifications?|announcements?|updates?|circulars?|what['’]?s new|press|releases?|tenders?|recruitments?|vacanc(y|ies)|bulletins?|advertisements?|events?|headlines|latest|recent)\\b|सूचना|समाचार|नवीनतम")

    fun isGeneric(text: String) = text.isBlank() || (text.length <= 80 && GENERIC.matches(text))

    fun String.plain() = replace('\u00a0', ' ').replace(SPACES, " ").trim()

    private val SPACES = Regex("\\s+")

    /** How long a title is to a reader: a Chinese or Japanese character counts as two letters. */
    fun String.reach() = sumOf { (if (it.code in 0x3040..0x9FFF || it.code in 0xAC00..0xD7AF) 2 else 1).toInt() }

    fun String.shortTo(most: Int) = if (length <= most) this else take(most).substringBeforeLast(' ').trimEnd(',', ';', ':', '-', ' ') + "…"

    /** "Read more: Data breach hits railway customers": written for those who hear the page, not part of the headline. */
    private val LEAD = Regex("(?i)^(?:(?:continue reading|read (?:more|full story|the article)|learn more)(?: about| on)?\\s*[:»-]?\\s*|title\\s*:\\s*)(?=\\S.{7})")

    fun titleFrom(text: String): String {
        val plain = text.plain().replace(LEAD, "")
        return PageDates.withoutEdgeDate(if (plain.takeLast(24).any(Char::isDigit)) plain.replace(FILE_SIZE, "") else plain).shortTo(300)
    }

    private const val ENTRANCE = "home ?page|home|welcome|index|main page|होम|मुख्य ?पृष्ठ|मुखपृष्ठ|accueil|startseite|inicio|página principal|pagina iniziale|strona główna|ana ?sayfa|главная|الرئيسية|首页|首頁|ホーム"
    private const val APART = "(?:\\s*[|:–—»·]+\\s*|\\s+-+\\s+)"
    private val AT_ENTRANCE = Regex("(?i)^\\s*(?:(?:$ENTRANCE)(?:$APART|\\s*$))+|^\\s*welcome to (?:the )?|$APART(?:$ENTRANCE)\\s*$")

    /** A site's name without "Home" or "Welcome to" at either end; empty when that is all it says. */
    fun siteName(title: String): String = title.plain().replace(AT_ENTRANCE, "").replace(TWICE, " ").trim()

    private val TWICE = Regex("\\s*\\|\\|\\s*")

    private const val KIND = "latest|recent|new|all|our|important|general|public|press|media|exams?|examination|academic|game|news|notices?|board|circulars?|announcements?|updates?|releases?|events?|tenders?|recruitments?|vacanc(?:y|ies)|bulletins?|notifications?|headlines|blogs?|articles?|orders?|results?|what['’]?s|and"

    /** The name of the list a story is in ("Press releases", "Notices & Circulars"), written on the story itself. */
    private val LABEL = Regex("(?i)^(?:(?:$KIND)(?:$BETWEEN+|$)){1,5}$")
    private val BADGE = Regex("(?i)^$BETWEEN*(?:new|latest|live|hot|updated|breaking|exclusive|watch|video|photos|gallery|sponsored|save|saved|share|bookmark)$BETWEEN*$")
    private val READ_TIME = Regex("(?i)^\\d{1,3}\\s*min(?:ute)?s?\\.?(?:\\s+(?:read|watch|listen))?$")

    fun isLabel(text: String) = text.length <= 48 && LABEL.matches(text)

    fun isBadge(text: String) = text.length <= 16 && BADGE.matches(text) || text.length <= 20 && READ_TIME.matches(text)

    /** Whether [text] reads like the lines under a headline: whole sentences. */
    fun isSummary(text: String) = text.length >= 60 && SENTENCE.containsMatchIn(text)

    private val SENTENCE = Regex("[.!?…।][\"'”’)]*$|[.!?।][\"'”’)]* +[\\p{Lu}\\p{Lo}]")
}

/**
 * Lede (owner, 25 Dec): what a link on a page is called, for [PageStories]. Often the link is a whole card: a label, a
 * day, the headline, a summary, the writer. Or it has no words of its own ("View", a picture) and its headline stands
 * beside it, or on another link to the same page.
 */
internal class PageTitles(
    private val doc: Document,
    private val anchors: List<Element>,
    private val dates: PageDates,
    private val target: (Element) -> String?,
    /** How many links an element holds. */
    private val held: (Element) -> Int,
) {
    private class Card(val title: String, val under: String)

    private class Piece(val text: String, val named: Boolean)

    private val cards = IdentityHashMap<Element, Card>()
    private val titles = IdentityHashMap<Element, String>()

    /** The headline of [a], or its few words when there is none. */
    fun of(a: Element): String = titles.getOrPut(a) { with(PageWords) { titleFrom(read(a)) } }

    /** The lines under the headline, when the link holds them too. */
    fun under(a: Element): String = cardOf(a).under

    private fun cardOf(a: Element) = cards.getOrPut(a) { readCard(a) }

    private fun read(a: Element): String = with(PageWords) {
        val own = cardOf(a).title
        if (!isGeneric(own) && (own.reach() >= 20 || (own.reach() >= 8 && a.selectFirst(HEADS) != null))) return own
        val near by lazy(LazyThreadSafetyMode.NONE) { around(a) }
        near.firstNotNullOfOrNull { headingIn(it, a) }?.let { return it }
        // A few words that do say something ("recently broke ground") are a link inside a sentence, not a headline.
        if (!isGeneric(own)) return own
        target(a)?.let { others[it] }?.let { return it }
        if (own.isBlank()) sequenceOf(a.attr("aria-label"), a.attr("title"), a.selectFirst("img[alt]")?.attr("alt").orEmpty()).map { it.plain() }
            .firstOrNull { it.reach() >= 20 && !isGeneric(it) }?.let { return it }
        near.firstNotNullOfOrNull(::wordsAround) ?: own
    }

    /** What stands around [a] and belongs to it alone: up to the list it is in, or to where there are links to other things. */
    private fun around(a: Element): List<Element> =
        a.parents().take(5).takeWhile { it.tagName() !in setOf("body", "table", "tbody", "ul", "ol", "main") && held(it) <= 4 }

    /**
     * The heading in [e] that [a] belongs to: the last one before it, else the first after it. Not one that leads
     * somewhere else: the district a story is filed under ("Baran") is no second link to that story.
     */
    private fun headingIn(e: Element, a: Element): String? = with(PageWords) {
        val all = e.select("$HEADS, $HEADLIKE, a[href]")
        val at = all.indexOfFirst { it === a }
        fun elsewhere(h: Element) = (h.parents().firstOrNull { it.tagName() == "a" } ?: h.selectFirst("a[href]"))?.let { l -> l !== a && target(l) != target(a) } == true
        fun said(h: Element) = if (h === a || !isNamed(h)) null else h.text().plain().takeIf { it.reach() in 12..300 && !isGeneric(it) && !isLabel(it) && !elsewhere(h) }
        all.take(at.coerceAtLeast(0)).asReversed().firstNotNullOfOrNull(::said) ?: all.drop(at + 1).firstNotNullOfOrNull(::said)
    }

    /**
     * What the links to one page call it: a card's picture is a link too, and says nothing or describes the picture.
     * Left out where they say different things, as on a board whose notices all lead to "recruitment.php".
     */
    private val others: Map<String, String> by lazy {
        with(PageWords) {
            val headings = HashMap<String, MutableSet<String>>()
            val words = HashMap<String, MutableSet<String>>()
            anchors.forEach { a ->
                val link = target(a) ?: return@forEach
                val title = cardOf(a).title
                if (title.reach() !in 8..300 || isGeneric(title) || dates.only(title) != null) return@forEach
                val heads = a.selectFirst(HEADS) != null || isNamed(a) || a.parents().take(2).any { isNamed(it) && held(it) == 1 }
                (if (heads) headings else words).getOrPut(link) { mutableSetOf() } += title
            }
            fun one(said: Set<String>?): String? = said?.maxByOrNull { it.length }?.takeIf { long -> said.all { it.take(16).equals(long.take(16), true) } }
            (headings.keys + words.keys).mapNotNull { link -> (one(headings[link]) ?: if (headings[link] == null) one(words[link]) else null)?.let { link to it } }.toMap()
        }
    }

    private val named = HashMap<String, Boolean>()

    /** A heading, by its tag or by the name its class gives it. */
    private fun isNamed(e: Element): Boolean {
        val tag = e.tagName()
        if (tag.length == 2 && tag[0] == 'h' && tag[1].isDigit()) return true
        fun says(name: String) = name.isNotEmpty() && named.getOrPut(name) { TITLED.containsMatchIn(name) }
        return says(e.className()) || says(e.attr("data-testid")) || e.attr("itemprop") == "headline"
    }

    /** How often each short line stands on the page: a department's name is on many cards, a headline on one or two. */
    private val lines: Map<String, Int> by lazy { doc.allElements.map { it.ownText().trim() }.filter { it.length in 3..60 }.groupingBy { it.lowercase() }.eachCount() }

    private fun readCard(a: Element): Card {
        val pieces = pieces(a)
        if (pieces.size <= 1) return Card(pieces.firstOrNull()?.text ?: with(PageWords) { a.text().plain() }, "")
        return with(PageWords) {
            val long = pieces.indices.maxBy { pieces[it].text.reach() }
            // A heading may hold a label and the headline. Where everything is in one heading, its name says nothing.
            val named = if (pieces.all { it.named }) -1 else pieces.indices.filter { pieces[it].named && !isGeneric(pieces[it].text) }.maxByOrNull { pieces[it].text.reach() } ?: -1
            val above = pieces.getOrNull(long - 1)?.text
            val at = when {
                named >= 0 && pieces[named].text.reach() >= 20 -> named
                // "Canara Bank" over "Recruitment of officers": neither says it all.
                named in 0..<long && !isSummary(pieces[long].text) && pieces[long].text.reach() in 20..160 ->
                    return Card(pieces[named].text.trimEnd(':', ' ').let { if (it.last().isLetterOrDigit()) "$it: " else "$it " } + pieces[long].text, pieces.drop(long + 1).firstOrNull { it.text.reach() > 40 }?.text.orEmpty())
                named >= 0 && pieces[named].text.reach() >= 8 -> named
                // The headline stands right above its summary. What stands on many cards is no headline.
                above != null && above.reach() >= 12 && (isSummary(pieces[long].text) || pieces[long].text.reach() >= 80) && (lines[above.lowercase()] ?: 0) < 3 && !inHeading(a) -> long - 1
                else -> long
            }
            Card(pieces[at].text, pieces.drop(at + 1).firstOrNull { it.text.reach() > 40 }?.text.orEmpty())
        }
    }

    /** Kept out of sight by the page: the long form of a shortened headline, words for a screen half as wide. */
    private fun isHidden(e: Element) = e.hasAttr("hidden") || e.attr("style").let { it.isNotEmpty() && UNSEEN.containsMatchIn(it) }

    private fun inHeading(a: Element) = a.parents().take(3).any { it.tagName().length == 2 && isNamed(it) }

    /**
     * The words of [e], a piece for every part that stands by itself, without days, badges ("New") and the name of the
     * list ("Press releases"). Inside a sentence nothing is taken out: only at its two ends.
     */
    private fun pieces(e: Element): List<Piece> = with(PageWords) {
        class Run(var words: String, val starts: Boolean, val named: Boolean)
        val runs = mutableListOf<Run>()
        val own = StringBuilder()
        var starts = true
        fun flush(named: Boolean, thenNew: Boolean) {
            if (own.isNotBlank()) { runs += Run(own.toString(), starts, named); starts = false }
            else if (own.isNotEmpty() && !starts) runs.last().words += " " // the gap between two parts of one line
            own.clear()
            if (thenNew) starts = true
        }
        fun walk(x: Element, named: Boolean) {
            x.childNodes().forEach { n ->
                when {
                    n is TextNode -> own.append(n.wholeText)
                    n !is Element || n.tagName() in SILENT || (n !== e && isHidden(n)) -> Unit
                    n.tagName() == "br" -> own.append(' ')
                    else -> {
                        val block = n.tagName() !in INLINE
                        val its = named || isNamed(n)
                        flush(named, block)
                        walk(n, its)
                        flush(its, block)
                    }
                }
            }
        }
        walk(e, false)
        flush(false, true)
        fun stamp(t: String) = isBadge(t) || dates.only(t) != null || ISO.matches(t)
        val parts = mutableListOf<MutableList<Run>>()
        runs.forEach { r -> if (r.starts || parts.isEmpty()) parts += mutableListOf(r) else parts.last() += r }
        parts.mapNotNull { part ->
            while (part.size > 1 && part.first().words.plain().let { stamp(it) || isLabel(it) }) part.removeAt(0)
            while (part.size > 1 && stamp(part.last().words.plain())) part.removeAt(part.lastIndex)
            // The same words for each language of the site, one of them shown.
            val once = if (part.size > 1 && part.map { it.words.plain().lowercase() }.distinct().size == 1) part.take(1) else part
            val text = once.joinToString("") { it.words }.plain().trimStart(':', '-', '–', '|', '•', '·', ' ')
            if (text.isBlank() || stamp(text)) null else Piece(text, part.any { it.named })
        }.distinctBy { it.text.lowercase() }.let { all -> all.filterNot { isLabel(it.text) || isGeneric(it.text) }.ifEmpty { all } }
    }

    /** The longest run of words in [e] that is neither a link nor only a date. */
    private fun wordsAround(e: Element): String? = with(PageWords) {
        val runs = mutableListOf<String>()
        fun walk(x: Element) {
            val own = StringBuilder()
            fun flush() { own.toString().plain().takeIf { it.isNotBlank() }?.let { runs += it }; own.clear() }
            x.childNodes().forEach { n ->
                when {
                    n is TextNode -> own.append(n.text())
                    n is Element && n.tagName() in setOf("script", "style", "a", "button") -> Unit
                    n is Element && n.tagName() in FONTS && n.select("a").isEmpty() -> own.append(' ').append(n.text())
                    n is Element -> { flush(); walk(n) }
                }
            }
            flush()
        }
        walk(e)
        runs.filter { dates.only(it) == null && !isGeneric(it) }.maxByOrNull { it.reach() }?.takeIf { it.reach() >= 20 }?.trim(' ', '-', '–', ':', '|')
    }

    private companion object {
        val FONTS = setOf("b", "strong", "i", "em", "u", "font", "sup", "sub", "small", "mark")
        val INLINE = FONTS + setOf("span", "a", "abbr", "q", "cite", "s", "del", "ins", "code", "bdi", "content")
        val SILENT = setOf("script", "style", "svg", "button", "noscript", "template", "picture", "video", "select")
        const val HEADLIKE = "[class*=title], [class*=heading], [class*=headline], .h1, .h2, .h3, .h4, .h5, .h6"
        val TITLED = Regex("(?i)(?:^|[\\s_-])(?<!sub-)(?<!sub_)(?:title|headline|heading|h[1-6])(?:[\\s_-]|$)")
        val UNSEEN = Regex("(?i)(?:^|;)\\s*display\\s*:\\s*none")
        val ISO = Regex("20\\d\\d-\\d\\d-\\d\\dT[\\d:.]+(?:Z|[+-]\\d\\d:?\\d\\d)?")
    }
}
