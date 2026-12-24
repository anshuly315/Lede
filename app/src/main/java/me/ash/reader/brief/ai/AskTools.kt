package me.ash.reader.brief.ai

import java.math.BigDecimal
import kotlin.math.ln
import me.ash.reader.brief.intel.StoryClusters
import org.jsoup.Jsoup
import java.net.URLDecoder
import java.text.SimpleDateFormat
import java.util.Locale
import org.jsoup.parser.Parser

/** Lede (owner, 23 Dec): what a question is after, read from its words. */
enum class AskIntent { Article, Compare, Background }

/**
 * Lede (owner, 23 Dec): the parts of "Ask about it" that are plain code, not the AI: which paragraphs of an
 * article a question is about, which other reports and which earlier coverage belong with it, and whether the
 * numbers and quotes of an answer are really in what the AI was given. Nothing of Android here, so it is unit
 * tested (AskToolsTest).
 */
object AskTools {
    // ---------------------------------------------------------------------------------------------------- intent

    private val compareWords =
        ("other others outlet outlets source sources compare compared comparison differ differs different difference " +
            "differences disagree agree elsewhere coverage versions bias biased framing conflicting contradict").split(' ').toSet()
    private val backgroundWords =
        "background context history historical earlier previously origin origins timeline backstory".split(' ').toSet()
    private val backgroundPhrases = listOf("so far", "led to", "led up", "lead up", "get here", "happened before", "came before", "until now")

    fun intent(question: String): AskIntent {
        val low = question.lowercase()
        val words = low.split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }.toSet()
        return when {
            words.any { it in compareWords } -> AskIntent.Compare
            words.any { it in backgroundWords } || backgroundPhrases.any { it in low } -> AskIntent.Background
            else -> AskIntent.Article
        }
    }

    // ------------------------------------------------------------------------------------------------ paragraphs

    private const val BLOCKS = "p, li, h1, h2, h3, h4, h5, h6, blockquote, pre, td"
    private val sentenceEnd = Regex("(?<=[.!?…।])[\"”’)\\]]*\\s+(?=[\\p{Lu}\\p{N}\"“‘(\\[])")
    private const val PARA_SMALL = 80
    private const val PARA_BIG = 900
    private const val CHUNK = 420

    /** An article's paragraphs as plain text, in reading order. Headings join the paragraph under them. */
    fun paragraphs(html: String): List<String> {
        val doc = Jsoup.parse(html)
        doc.select("script, style, figure, img, nav, aside, form, noscript").remove()
        val whole = doc.text().trim()
        if (whole.isEmpty()) return emptyList()
        // Leaf blocks only: a quote holding paragraphs gives its paragraphs, not itself as well.
        val blocks = doc.select(BLOCKS).filter { it.select(BLOCKS).size == 1 }.map { it.text().trim() }.filter { it.length >= 2 }
        // No paragraph tags (plain text, line breaks only), or tags that hold little of the text: cut by sentences.
        val parts = if (blocks.size >= 3 && blocks.sumOf { it.length } >= whole.length * 0.7) blocks else chunks(whole)
        val out = ArrayList<String>()
        var carry = ""
        for (p in parts) {
            val text = if (carry.isEmpty()) p else "$carry $p"
            when {
                text.length < PARA_SMALL -> carry = text // a heading or a one-liner: with what follows
                text.length > PARA_BIG -> { out += chunks(text); carry = "" }
                else -> { out += text; carry = "" }
            }
        }
        if (carry.isNotEmpty()) { if (out.isEmpty()) out += carry else out[out.lastIndex] = out.last() + " " + carry }
        return out
    }

    /** [text] in runs of whole sentences of about [CHUNK] characters. */
    private fun chunks(text: String): List<String> {
        val out = ArrayList<String>()
        val sb = StringBuilder()
        for (s in text.split(sentenceEnd)) {
            if (sb.isNotEmpty() && sb.length + s.length > CHUNK) { out += sb.toString(); sb.setLength(0) }
            if (sb.isNotEmpty()) sb.append(' ')
            sb.append(s.trim())
            while (sb.length > PARA_BIG) { out += sb.substring(0, PARA_BIG); sb.delete(0, PARA_BIG) } // no sentence ends at all
        }
        if (sb.isNotBlank()) out += sb.toString()
        return out
    }

    // ------------------------------------------------------------------------------------------------- passages

    /** The paragraphs chosen for a question: [text] in reading order ("[…]" where some were left out). */
    data class Picked(val text: String, val used: Int, val total: Int) {
        val partial: Boolean get() = used < total
    }

    /**
     * The paragraphs of [paras] that [question] is about, as many as fit in [room] characters. The first [lead]
     * paragraphs always come along (they say what the story is); [earlier] questions count a little, so "and what
     * did he say?" finds its subject. A question with no word of the article in it gets the article end to end in
     * samples, not only its start. With [figures], among the paragraphs about the subject the ones that carry
     * numbers or somebody's words come first (a comparison of reports is about those).
     */
    fun pick(paras: List<String>, question: String, room: Int, earlier: List<String> = emptyList(), lead: Int = 2, figures: Boolean = false): Picked {
        if (paras.isEmpty() || room <= 0) return Picked("", 0, paras.size)
        if (paras.sumOf { it.length + 2 } <= room) return Picked(paras.joinToString("\n\n"), paras.size, paras.size)
        val toks = paras.map { StoryClusters.tokens(it) }
        val df = HashMap<String, Int>()
        toks.forEach { set -> set.forEach { df[it] = (df[it] ?: 0) + 1 } }
        fun idf(t: String) = ln((paras.size + 1.0) / ((df[t] ?: 0) + 1.0)) + 0.2
        val q = StoryClusters.tokens(question)
        val prev = StoryClusters.tokens(earlier.joinToString(" ")) - q
        val score = DoubleArray(paras.size) { i -> toks[i].sumOf { t -> if (t in q) idf(t) else if (t in prev) 0.4 * idf(t) else 0.0 } }
        if (figures) for (i in paras.indices) if (score[i] > 0) {
            val numbers = minOf(3, number.findAll(paras[i]).count { it.value.length >= 2 })
            score[i] *= 1.0 + 0.2 * numbers + (if (quoted.containsMatchIn(paras[i])) 0.15 else 0.0)
        }

        val chosen = sortedSetOf<Int>()
        val cut = HashMap<Int, String>()
        var left = room
        fun add(i: Int, mayCut: Boolean = false): Boolean {
            if (i !in paras.indices || i in chosen) return false
            val p = paras[i]
            if (p.length + 2 <= left) { chosen += i; left -= p.length + 2; return true }
            if (mayCut && left >= 240) { // the start of it, to a sentence end where there is one
                val head = p.take(left - 4)
                val end = head.lastIndexOfAny(charArrayOf('.', '!', '?', '।'))
                cut[i] = (if (end >= 160) head.take(end + 1) else head.trimEnd() + "…")
                chosen += i; left = 0
                return true
            }
            return false
        }
        // The opening, in at most a third of the room.
        val leadRoom = room / 3
        var leadUsed = 0
        for (i in 0 until minOf(lead, paras.size)) {
            if (leadUsed + paras[i].length > leadRoom && i > 0) break
            if (add(i, mayCut = i == 0)) leadUsed += paras[i].length
        }
        val ranked = paras.indices.filter { score[it] > 0 }.sortedByDescending { score[it] }
        if (ranked.isEmpty()) {
            // Nothing to go on: the end, then evenly through the middle.
            add(paras.lastIndex)
            var step = paras.size / 2
            while (step >= 1 && left > 120) { var i = step; while (i < paras.size) { add(i); i += step }; step /= 2 }
        } else {
            ranked.forEachIndexed { n, i -> add(i, mayCut = n == 0) }
            // Then what follows and what precedes the best ones (an answer often runs on), then from the start.
            ranked.take(4).forEach { add(it + 1) }
            ranked.take(4).forEach { add(it - 1) }
            paras.indices.forEach { if (left > 200) add(it) }
        }
        val sb = StringBuilder()
        var last = -1
        for (i in chosen) {
            if (sb.isNotEmpty()) sb.append(if (i == last + 1) "\n\n" else "\n\n[…]\n\n")
            else if (i > 0) sb.append("[…]\n\n")
            sb.append(cut[i] ?: paras[i])
            last = i
        }
        return Picked(sb.toString(), chosen.size, paras.size)
    }

    // -------------------------------------------------------------------------------------------------- related

    /** An article's headline and opening lines; [date] in milliseconds. */
    data class Row(val id: String, val title: String, val desc: String, val date: Long, val feed: String, val link: String = "")

    /** [same]: other outlets on the same story, best match first. [earlier]: older coverage of its subject, oldest first. */
    data class Related(val same: List<Row> = emptyList(), val earlier: List<Row> = emptyList())

    private const val DAY = 86_400_000L

    /**
     * What in [pool] (the reader's own articles) belongs with [self]. The same story is matched the way the
     * Front page groups stories, within three days, one report per outlet. Earlier coverage shares at least two
     * headline words with it, one of them uncommon in the pool (a name, a place), so "minister" and "says" alone
     * never make a match. [searched]: the pool is the result of a search for this story (its names are in most of
     * the headlines, so none of them is uncommon there): two shared headline words are enough.
     */
    fun related(self: Row, pool: List<Row>, question: String = "", maxSame: Int = 4, maxEarlier: Int = 4, searched: Boolean = false): Related {
        val selfT = StoryClusters.tokens(self.title)
        if (selfT.isEmpty()) return Related()
        val selfD = StoryClusters.tokens(self.desc.take(240))
        val selfOutlet = StoryClusters.outlet(self.feed)
        val q = StoryClusters.tokens(question)
        val rows = pool.filter { it.id != self.id && (it.link.isBlank() || it.link != self.link) }
        val titles = rows.map { StoryClusters.tokens(it.title) }
        val df = HashMap<String, Int>()
        titles.forEach { set -> set.forEach { df[it] = (df[it] ?: 0) + 1 } }
        val n = rows.size
        val rareMax = maxOf(2, n / 50)
        fun idf(t: String) = ln((n + 1.0) / ((df[t] ?: 0) + 1.0)) + 0.2
        fun weight(shared: Set<String>) = shared.sumOf { idf(it) }

        // The same story, told by others.
        val sameScored = ArrayList<Pair<Int, Double>>()
        for (i in rows.indices) {
            val r = rows[i]
            if (kotlin.math.abs(r.date - self.date) > 3 * DAY || StoryClusters.outlet(r.feed) == selfOutlet) continue
            val t = titles[i]
            if (t == selfT && r.title.equals(self.title, ignoreCase = true) && r.desc.take(120) == self.desc.take(120)) continue // a copy
            if (StoryClusters.similar(selfT, t) || StoryClusters.similarByText(selfT, t, selfD, StoryClusters.tokens(r.desc.take(240)))) {
                sameScored += i to weight(selfT.intersect(t)) + 0.3 * weight(q.intersect(t))
            }
        }
        val sameIdx = sameScored.sortedByDescending { it.second }.map { it.first }
            .distinctBy { StoryClusters.outlet(rows[it].feed) }.take(maxSame)

        // What came before.
        val earlierScored = ArrayList<Pair<Int, Double>>()
        val sameSet = sameIdx.toSet()
        for (i in rows.indices) {
            val r = rows[i]
            if (i in sameSet || r.date > self.date - 18 * 3_600_000L) continue
            val shared = selfT.intersect(titles[i])
            val match = (shared.size >= 2 && (searched || shared.any { (df[it] ?: 0) <= rareMax })) || StoryClusters.similar(selfT, titles[i])
            if (match) earlierScored += i to weight(shared) + 0.5 * weight(q.intersect(titles[i]))
        }
        val earlierIdx = ArrayList<Int>()
        for ((i, _) in earlierScored.sortedByDescending { it.second }) {
            // One report per event: not the same headline again from another outlet on the same day.
            val again = earlierIdx.any { j -> kotlin.math.abs(rows[j].date - rows[i].date) <= DAY && StoryClusters.similar(titles[j], titles[i]) }
            if (!again) earlierIdx += i
            if (earlierIdx.size == maxEarlier) break
        }
        return Related(sameIdx.map { rows[it] }, earlierIdx.map { rows[it] }.sortedBy { it.date })
    }

    // ---------------------------------------------------------------------------------------------------- names

    private val nameRun = Regex("(?<![\\p{L}\\p{N}])\\p{Lu}[\\p{L}\\p{N}'’-]*(?:\\s+(?:(?:of|the|de|al|bin|van|von|da|del)\\s+)?\\p{Lu}[\\p{L}\\p{N}'’-]*){0,3}")
    /** Words that carry no subject: never a name, never worth searching for. */
    private val smallWords =
        ("the a an in on at for but and or he she it they we i you this that these those there here his her their its our my " +
            "after before when while if as by with from to of is was are were be been has have had will would can could not no " +
            "yes what who why how where which according however meanwhile also still now then so yet both some many most all").split(' ').toSet()
    /** Capitalised, but not names: days, months, titles before a name. (They can still be worth searching for: "march".) */
    private val notNames = smallWords +
        ("monday tuesday wednesday thursday friday saturday sunday january february march april may june july august " +
            "september october november december mr mrs ms dr prof sir new").split(' ').toSet()

    /**
     * The names an article is about: runs of capitalised words in its [text] (people, places, bodies), the ones
     * that are also in the [title] first. A single capitalised word that only ever starts a sentence is not a
     * name. Scripts without capitals give none (the search then goes by the headline's words).
     */
    fun names(title: String, text: String, max: Int = 3): List<String> {
        val count = LinkedHashMap<String, Int>()
        val shown = HashMap<String, String>()
        val inside = HashSet<String>()
        for (m in nameRun.findAll(text)) {
            val words = m.value.split(Regex("\\s+")).toMutableList()
            while (words.isNotEmpty() && words.first().lowercase().trimEnd('.') in notNames) words.removeAt(0)
            while (words.isNotEmpty() && words.last().lowercase() in notNames) words.removeAt(words.lastIndex)
            if (words.isEmpty()) continue
            val name = words.joinToString(" ").trimEnd('\'', '’', '-')
            if (name.length < 3) continue
            val key = name.lowercase()
            count[key] = (count[key] ?: 0) + 1
            shown.putIfAbsent(key, name)
            val before = text.substring(0, m.range.first).trimEnd()
            val starts = before.isEmpty() || before.last() in ".!?\"“”:\n"
            if (!starts || words.size >= 2) inside += key
        }
        val low = title.lowercase()
        val ranked = count.keys.filter { it in inside }
            .sortedByDescending { count.getValue(it) + (if (it in low) 3 else 0) + (if (' ' in it) 1 else 0) }
        val out = ArrayList<String>()
        for (k in ranked) {
            if (out.any { o -> " $o ".contains(" $k ") }) continue // "Sitharaman" when "Nirmala Sitharaman" is in
            val shorter = out.indexOfFirst { o -> " $k ".contains(" $o ") }
            if (shorter >= 0) out[shorter] = k else out += k
            if (out.size == max) break
        }
        return out.map { shown.getValue(it) }
    }

    /** A headline's telling words, as written (for a search; the matching elsewhere goes by word roots). */
    private fun telling(title: String): List<String> =
        title.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 3 && it.lowercase() !in smallWords && it.lowercase() !in setOf("says", "say", "said", "over", "into", "amid", "new") }

    /** What to search the news for, to find [title]'s story elsewhere: its first name in quotes, and a few headline words. */
    fun newsQuery(title: String, names: List<String>): String {
        val first = names.firstOrNull()
        val words = telling(title).filter { w -> names.none { n -> n.contains(w, ignoreCase = true) } }
        return if (first == null) telling(title).take(6).joinToString(" ")
        else (listOf("\"$first\"") + names.drop(1).take(1) + words.take(2)).joinToString(" ")
    }

    /**
     * Whether a Wikipedia page found for [name] is about it: the page is called that, or every word of its title
     * is a word of the article ([articleTokens]: [StoryClusters.tokens] of its title and text). "Tehri Dam" for
     * "Tehri" in a story about the dam, yes; "Tehri (film)" or a namesake nobody mentions, no.
     */
    fun wikiFits(pageTitle: String, name: String, articleTokens: Set<String>): Boolean {
        val bare = pageTitle.substringBefore(" (").trim()
        if (bare.equals(name, ignoreCase = true)) return true
        if (pageTitle.contains(" (")) return false
        val t = StoryClusters.tokens(bare)
        return t.isNotEmpty() && t.intersect(StoryClusters.tokens(name)).isNotEmpty() && articleTokens.containsAll(t)
    }

    // -------------------------------------------------------------------------------------------------- outside
    // What the outside searches answer, read here (as XML, with the parser the app already has) so it is tested.

    private fun xml(text: String) = Jsoup.parse(text, "", Parser.xmlParser())

    /** A Bing News search feed's stories. The link is the publisher's own (Bing wraps it); [Row.desc] is Bing's excerpt. */
    fun parseBing(feed: String): List<Row> {
        val format = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US)
        return xml(feed).select("item").mapNotNull { item ->
            fun child(name: String) = item.children().firstOrNull { it.tagName().equals(name, ignoreCase = true) }?.text()?.trim().orEmpty()
            val raw = child("link")
            val link = Regex("[?&]url=([^&]+)").find(raw)?.groupValues?.get(1)
                ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrNull() } ?: raw
            val date = runCatching { format.parse(child("pubDate"))?.time }.getOrNull() ?: 0L
            val title = child("title")
            val source = child("News:Source")
            if (title.isBlank() || source.isBlank() || date == 0L || !link.startsWith("http")) null
            else Row("web:$link", title, child("description"), date, source, link)
        }
    }

    /** A page of an encyclopedia, or a one-line fact about a name. */
    data class Reference(val title: String, val text: String, val from: String = "Wikipedia")

    /** The pages of a Wikipedia search reply (format=xml), best match first, each with its opening section. */
    fun parseWiki(reply: String): List<Reference> =
        xml(reply).select("page").sortedBy { it.attr("index").toIntOrNull() ?: 99 }.mapNotNull { page ->
            val text = page.selectFirst("extract")?.text()?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
            val title = page.attr("title")
            if (title.isBlank() || text.length < 80 || text.contains("may refer to:")) null else Reference(title, text)
        }

    /** Wikidata's one line for a name (format=xml): "Tehri Dam: dam in India". Null when it has none. */
    fun parseWikidata(reply: String, name: String): Reference? =
        xml(reply).select("entity").firstOrNull { it.attr("label").equals(name, ignoreCase = true) && it.attr("description").isNotBlank() }
            ?.let { Reference(it.attr("label"), it.attr("label") + ": " + it.attr("description") + ".", "Wikidata") }

    /** A research paper: where it appeared and what its abstract says. */
    data class Study(val title: String, val where: String, val year: String, val abstract: String)

    /** The papers of a Europe PMC search reply (format=xml, resultType=core) that have an abstract. */
    fun parseStudies(reply: String): List<Study> =
        xml(reply).select("result").mapNotNull { r ->
            fun own(name: String) = r.children().firstOrNull { it.tagName() == name }?.text()?.trim().orEmpty()
            val abstract = Jsoup.parse(own("abstractText")).text().replace(Regex("\\s+"), " ").trim()
            val where = r.selectFirst("journalInfo > journal > title")?.text() ?: r.selectFirst("bookOrReportDetails > publisher")?.text() ?: ""
            if (own("title").isBlank() || abstract.length < 120) null else Study(own("title").trimEnd('.'), where.trim(), own("pubYear"), abstract)
        }

    private val studyCues =
        listOf("study", "trial", "researchers", "journal", "published in", "peer-reviewed", "meta-analysis", "scientists", "cohort",
            "randomised", "randomized", "preprint", "placebo", "participants", "the lancet", "jama", "bmj", "nejm")

    /** Whether an article reports research (two of the usual words: study, trial, researchers, journal…). */
    fun studyLike(title: String, text: String): Boolean {
        val low = (title + " " + text.take(3_000)).lowercase()
        return studyCues.count { it in low } >= 2
    }

    /** What to search the papers for: the headline's telling words. */
    fun studyQuery(title: String): String = telling(title).take(6).joinToString(" ")

    /** Whether a paper is the one the article is about: its title shares three word roots with the article's opening. */
    fun studyFits(study: Study, articleTokens: Set<String>): Boolean =
        StoryClusters.tokens(study.title).intersect(articleTokens).size >= 3

    // ---------------------------------------------------------------------------------------------------- check

    /** Numbers and quotes of an answer that are not in what the AI was given. Empty: nothing to doubt. */
    data class Check(val numbers: List<String> = emptyList(), val quotes: List<String> = emptyList()) {
        val clean: Boolean get() = numbers.isEmpty() && quotes.isEmpty()
    }

    private val tag = Regex("\\[(?:A|[BWS]?\\d{1,2})(?:\\s*[,;]\\s*(?:A|[BWS]?\\d{1,2}))*]")
    private val listNumber = Regex("(?m)^\\s*\\d{1,2}[.)]\\s")
    private val number = Regex("(?<![\\p{L}\\d])\\d[\\d,.]*\\d|(?<![\\p{L}\\d])\\d")
    private val quoted = Regex("[“\"]([^”\"\\n]{16,400})[”\"]")
    private val ownKnowledge = Regex("(?is)(^|\\n)\\**\\s*from general knowledge.*$")

    private fun norm(n: String): String =
        runCatching { BigDecimal(n.replace(",", "").trimEnd('.')).stripTrailingZeros().toPlainString() }.getOrDefault(n)

    private fun numbersOf(text: String): Set<String> = number.findAll(text).map { norm(it.value) }.toSet()

    private fun flat(text: String): String =
        text.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    /**
     * Checks [answer] against [sources] (everything the AI was given, as text) and the [question]. A number of two
     * digits or more, or a quoted passage of four words or more, that appears in neither is reported. The part
     * the AI marks "From general knowledge:" is left out: it says itself that it is not from the sources.
     */
    fun check(answer: String, sources: String, question: String = ""): Check {
        val body = answer.replace(ownKnowledge, "").replace(tag, " ").replace(listNumber, "")
        val known = numbersOf(sources) + numbersOf(question)
        val numbers = number.findAll(body).map { it.value.trimEnd('.', ',') }
            .filter { raw -> norm(raw).let { it !in known && (it.length >= 2) } }
            .distinct().take(4).toList()
        val flatSources = flat(sources)
        val quotes = quoted.findAll(body).map { it.groupValues[1].trim() }
            .filter { it.split(Regex("\\s+")).size >= 4 }
            .filter { flat(it).trimEnd().let { f -> f.isNotEmpty() && f !in flatSources } }
            .distinct().take(3).toList()
        return Check(numbers, quotes)
    }
}
