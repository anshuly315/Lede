package me.ash.reader.brief.foryou

import android.content.Context
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.nio.charset.Charset

/**
 * Lede (owner, 23 Dec): Discover keeps its last list.
 *
 * The page asked Google News for every topic again at each opening and at each return from a story, and showed
 * placeholders meanwhile. Now it opens with the stories it showed last, with their pictures and summaries, and
 * fetches behind them: a list younger than [FRESH_MS] is not fetched again at all.
 *
 * Kept in the app's cache folder (the system may clear it; the page then loads as it used to): one small file for
 * each list (a section, or the topics, in an edition and an order) and one for what the stories' own pages say
 * of themselves (picture, summary). Nothing is kept that the page had not already shown, and nothing new is sent
 * anywhere: the summary comes from the page that was already opened for the picture.
 */
object DiscoverKept {
    /** A list as it was fetched at [savedMs]. */
    data class Kept(val items: List<ForYouItem>, val savedMs: Long)

    /** What a story's page says of itself; "" where it says nothing. */
    data class Meta(val image: String = "", val summary: String = "") {
        val empty: Boolean get() = image.isEmpty() && summary.isEmpty()
    }

    /** A list younger than this is shown as it is. */
    const val FRESH_MS = 10 * 60_000L
    private const val MAX_LISTS = 12
    private const val MAX_META = 300
    private const val HEAD = "lede-discover 1"
    private const val META_HEAD = "lede-discover-meta 1"

    private val latest = ConcurrentHashMap<String, Kept>() // the newest fetched, by list
    private val shown = ConcurrentHashMap<String, Kept>() // the one on the page, so a return from a story finds it
    private val meta = ConcurrentHashMap<String, Meta>() // story link -> its page's picture and summary
    private val metaTime = ConcurrentHashMap<String, Long>() // when each was found; only these are written
    private val metaLock = Mutex()
    @Volatile private var metaLoaded = false

    /** Which list: a Google News section, or the reader's topics, in an edition and an order. */
    fun key(section: String?, topics: List<String>, edition: String, top: Boolean): String =
        (if (section != null) "s:$section" else "t:" + topics.joinToString("|")) + "#" + edition + "#" + (if (top) "top" else "new")

    // ------------------------------------------------------------------------------------------------------ lists

    private fun flat(s: String) = s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')

    /** A list as text: a first line saying what it is, then one story a line (title, link, source, time, topic). */
    fun encode(key: String, kept: Kept): String = buildString {
        append(HEAD).append('\t').append(kept.savedMs).append('\t').append(flat(key)).append('\n')
        kept.items.forEach {
            append(flat(it.title)).append('\t').append(flat(it.link)).append('\t').append(flat(it.source)).append('\t')
                .append(it.publishedMs).append('\t').append(flat(it.topic)).append('\n')
        }
    }

    /** The list [text] holds, when it is the one for [key] and has stories; else null. */
    fun decode(key: String, text: String): Kept? {
        val lines = text.split('\n')
        val head = lines.first().split('\t')
        if (head.size < 3 || head[0] != HEAD || head[2] != flat(key)) return null
        val saved = head[1].toLongOrNull() ?: return null
        val items = lines.drop(1).mapNotNull { line ->
            val f = line.split('\t')
            if (f.size < 5 || f[0].isBlank() || f[1].isBlank()) null else ForYouItem(f[0], f[1], f[2], f[3].toLongOrNull() ?: 0L, f[4])
        }
        return if (items.isEmpty()) null else Kept(items, saved)
    }

    private fun dir(c: Context) = File(c.applicationContext.cacheDir, "discover").apply { mkdirs() }
    private fun fileOf(c: Context, key: String) = File(dir(c), "list-" + Integer.toHexString(key.hashCode()) + ".tsv")

    private fun replace(file: File, text: String) {
        val part = File(file.parentFile, file.name + ".part")
        part.writeText(text)
        if (!part.renameTo(file)) { file.delete(); part.renameTo(file) }
    }

    /**
     * The list a page starts with, without waiting: the one it was showing ([stamp], when it comes back from a
     * story) if that is still in memory, else the newest in memory. Null on a first opening since the app started.
     */
    fun atOnce(key: String, stamp: Long): Kept? = shown[key]?.takeIf { stamp != 0L && it.savedMs == stamp } ?: latest[key]

    /** Notes which list the page shows. */
    fun setShown(key: String, kept: Kept) { shown[key] = kept }

    /** The newest list for [key]: from memory, else from its file. */
    suspend fun read(c: Context, key: String): Kept? {
        latest[key]?.let { return it }
        val read = withContext(Dispatchers.IO) { runCatching { fileOf(c, key).takeIf { it.isFile }?.readText()?.let { decode(key, it) } }.getOrNull() }
        return read?.let { latest.putIfAbsent(key, it) ?: it }
    }

    /** Keeps [items] as the newest list for [key]. */
    suspend fun write(c: Context, key: String, items: List<ForYouItem>): Kept {
        val kept = Kept(items, System.currentTimeMillis())
        latest[key] = kept
        withContext(Dispatchers.IO) {
            runCatching {
                replace(fileOf(c, key), encode(key, kept))
                dir(c).listFiles { f -> f.name.startsWith("list-") && f.name.endsWith(".tsv") }
                    ?.sortedByDescending { it.lastModified() }?.drop(MAX_LISTS)?.forEach { it.delete() }
            }
        }
        return kept
    }

    // ------------------------------------------------------------------------------- pictures and summaries

    fun metaOf(link: String): Meta? = meta[link]

    /** Notes what a story's page said. A page that could not be read is remembered only until the app closes. */
    fun putMeta(link: String, found: Meta) {
        meta[link] = found
        if (!found.empty) metaTime[link] = System.currentTimeMillis()
    }

    /** What earlier openings found, read once from its file. */
    suspend fun loadMeta(c: Context) {
        if (metaLoaded) return
        metaLock.withLock {
            if (metaLoaded) return
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(dir(c), "meta.tsv")
                    if (file.isFile) decodeMeta(file.readText()).forEach { (link, found) ->
                        if (meta.putIfAbsent(link, found.first) == null) metaTime[link] = found.second
                    }
                }
            }
            metaLoaded = true
        }
    }

    /** Writes the newest [MAX_META] of what the pages said. */
    suspend fun saveMeta(c: Context) {
        metaLock.withLock {
            withContext(Dispatchers.IO) {
                runCatching {
                    val newest = metaTime.entries.sortedByDescending { it.value }.take(MAX_META)
                    replace(File(dir(c), "meta.tsv"), encodeMeta(newest.mapNotNull { e -> meta[e.key]?.let { e.key to (it to e.value) } }))
                }
            }
        }
    }

    fun encodeMeta(entries: List<Pair<String, Pair<Meta, Long>>>): String = buildString {
        append(META_HEAD).append('\n')
        entries.forEach { (link, found) ->
            append(flat(link)).append('\t').append(flat(found.first.image)).append('\t').append(flat(found.first.summary)).append('\t').append(found.second).append('\n')
        }
    }

    fun decodeMeta(text: String): List<Pair<String, Pair<Meta, Long>>> {
        val lines = text.split('\n')
        if (lines.first() != META_HEAD) return emptyList()
        return lines.drop(1).mapNotNull { line ->
            val f = line.split('\t')
            if (f.size < 4 || f[0].isBlank()) null else f[0] to (Meta(f[1], f[2]) to (f[3].toLongOrNull() ?: 0L))
        }
    }

    // ------------------------------------------------------------------------------------------ reading a page

    private val charsetIn = Regex("charset\\s*=\\s*[\"']?([\\w.:-]+)", RegexOption.IGNORE_CASE)

    /** The start of a page as text, in the encoding its server or its own first lines name (UTF-8 otherwise). */
    fun decodePage(bytes: ByteArray, length: Int, contentType: String?): String {
        val named = contentType?.let { charsetIn.find(it)?.groupValues?.get(1) }
            ?: charsetIn.find(String(bytes, 0, minOf(length, 4_096), Charsets.ISO_8859_1))?.groupValues?.get(1)
        val charset = named?.let { runCatching { Charset.forName(it) }.getOrNull() } ?: Charsets.UTF_8
        return String(bytes, 0, length, charset)
    }

    /** The picture and the summary a page gives of itself (og:image, og:description and their older forms). */
    fun pageMeta(html: String, base: String, title: String): Meta {
        val doc = Jsoup.parse(html, base)
        val image = (doc.selectFirst("meta[property=og:image]") ?: doc.selectFirst("meta[name=twitter:image]"))
            ?.absUrl("content")?.takeIf { it.startsWith("http") }.orEmpty()
        val said = listOf("meta[property=og:description]", "meta[name=description]", "meta[name=twitter:description]")
            .firstNotNullOfOrNull { q -> doc.selectFirst(q)?.attr("content")?.takeIf { it.isNotBlank() } }.orEmpty()
        return Meta(image, summaryOf(said, title))
    }

    /** What sites put in a description when a page has none of its own, or instead of one. */
    private val notASummary =
        listOf("enable javascript", "cookies", "all rights reserved", "subscribe to", "subscribe now", "sign up for", "sign in to",
            "log in to", "latest news,", "latest news and", "breaking news,", "breaking news and", "download the app")

    private fun words(s: String): Set<String> =
        s.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 2 }.toSet()

    /**
     * A page's description as a summary for the story's card, or "" when it is not one: too short to say
     * anything, the site's own blurb, or the headline over again.
     */
    fun summaryOf(said: String, title: String): String {
        val s = Jsoup.parse(said).text().replace(Regex("\\s+"), " ").trim()
        if (s.length < 60) return ""
        val low = s.lowercase()
        if (notASummary.any { it in low }) return ""
        val inTitle = words(title)
        val inSummary = words(s)
        if (inSummary.isEmpty() || (inTitle.isNotEmpty() && inSummary.count { it in inTitle } >= inSummary.size * 0.8)) return ""
        if (s.length <= 320) return s
        return s.take(320).substringBeforeLast(' ').trimEnd(',', ';', ':', '-', '–', '—') + "…"
    }

    /** The summaries that several of [summaries] share word for word: a site's blurb, not a story's summary. */
    fun shared(summaries: Collection<String>): Set<String> =
        summaries.filter { it.isNotEmpty() }.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
}
