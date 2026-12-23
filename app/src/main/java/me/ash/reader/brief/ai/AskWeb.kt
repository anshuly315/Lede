package me.ash.reader.brief.ai

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import me.ash.reader.brief.foryou.ForYouFetcher
import me.ash.reader.brief.foryou.GoogleNews
import me.ash.reader.brief.intel.StoryClusters
import me.ash.reader.infrastructure.rss.RssHelper

/** Lede (owner, 23 Dec): what a question about an article may be answered from. Kept on the phone. */
enum class AskReach(val label: String, val about: String) {
    Article("The article only", "Nothing else is read, and the AI adds nothing of its own"),
    Feeds("My feeds", "Also other reports and earlier coverage in your own feeds. Nothing new leaves the phone"),
    Web("My feeds and the web", "Also a search outside your feeds, in the places switched on below");

    companion object {
        private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("brief_ask", Context.MODE_PRIVATE)
        fun of(c: Context): AskReach = entries.getOrElse(prefs(c).getInt("reach", Feeds.ordinal)) { Feeds }
        fun set(c: Context, reach: AskReach) = prefs(c).edit().putInt("reach", reach.ordinal).apply()
    }
}

/** Lede (owner, 23 Dec): the places a search outside the feeds asks, each with its own switch. No account, no key. */
enum class AskSource(val label: String, val about: String, private val byDefault: Boolean = true) {
    GoogleNews("Google News", "Other outlets' reports of the story, from the last month"),
    BingNews("Bing News", "A second news search, for outlets the first one misses"),
    Wikipedia("Wikipedia and Wikidata", "Who and what the story names, and their history"),
    Studies("Europe PMC", "The research paper behind a health or science story"),
    Gemini("Gemini's own web search", "Gemini looks things up itself with your key. Only while Gemini is your online provider", byDefault = false);

    fun on(c: Context): Boolean = c.applicationContext.getSharedPreferences("brief_ask", Context.MODE_PRIVATE).getBoolean("source_$name", byDefault)
    fun set(c: Context, on: Boolean) = c.applicationContext.getSharedPreferences("brief_ask", Context.MODE_PRIVATE).edit().putBoolean("source_$name", on).apply()
}

/**
 * Lede (owner, 23 Dec: "true outside background search … scraping the web"): what lies outside the reader's feeds
 * on an article's story, for Ask about it. Only when [AskReach.Web] is chosen, and only the [AskSource]s left on.
 *
 * News: Google News' and Bing News' search feeds for other outlets' reports of the last month; the best matching
 * reports are then opened and read as the reader opens any article (a page behind a paywall or a human check is
 * left out; its headline and excerpt still count). Background: Wikipedia's page on each name in the article, or
 * Wikidata's one line where Wikipedia has none. Research: for an article that reports a study, the paper's
 * abstract from Europe PMC.
 *
 * What leaves the phone: the names and a few headline words, as a search. The article's text and the question do
 * not.
 */
@Singleton
class AskWeb
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val rssHelper: RssHelper,
) {
    /** [reports] with [texts] (by [AskTools.Row.id]; missing: the headline and excerpt only), [earlier] headlines. */
    data class Finds(
        val reports: List<AskTools.Row> = emptyList(),
        val earlier: List<AskTools.Row> = emptyList(),
        val references: List<AskTools.Reference> = emptyList(),
        val studies: List<AskTools.Study> = emptyList(),
        val texts: Map<String, String> = emptyMap(),
    ) {
        val empty: Boolean get() = reports.isEmpty() && earlier.isEmpty() && references.isEmpty() && studies.isEmpty()
    }

    private val cache = object : LinkedHashMap<String, Finds>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Finds>?) = size > 8
    }

    /** What the searches find for [self] (its text in [paras]). An article is searched once a session. */
    suspend fun find(self: AskTools.Row, paras: List<String>): Finds {
        val key = self.id + AskSource.entries.joinToString("") { if (it.on(context)) "1" else "0" }
        synchronized(cache) { cache[key] }?.let { return it }
        val text = paras.joinToString(" ")
        val names = AskTools.names(self.title, text)
        val found = coroutineScope {
            val news = async { runCatching { news(self, names) }.getOrDefault(Finds()) }
            val refs = async { if (AskSource.Wikipedia.on(context)) runCatching { references(self, names, text) }.getOrDefault(emptyList()) else emptyList() }
            val studies = async { if (AskSource.Studies.on(context) && AskTools.studyLike(self.title, text)) runCatching { studies(self, text) }.getOrDefault(emptyList()) else emptyList() }
            news.await().copy(references = refs.await(), studies = studies.await())
        }
        if (!found.empty) synchronized(cache) { cache[key] = found }
        return found
    }

    private suspend fun news(self: AskTools.Row, names: List<String>): Finds {
        val query = AskTools.newsQuery(self.title, names)
        if (query.isBlank()) return Finds()
        val edition = GoogleNews.edition(context)
        val rows = coroutineScope {
            val google = async(Dispatchers.IO) {
                if (!AskSource.GoogleNews.on(context)) emptyList()
                else ForYouFetcher.fetchUrl(GoogleNews.searchFeed(query, edition, days = 30), "")
                    .filter { it.publishedMs > 0 && it.source.isNotBlank() }
                    .map { AskTools.Row("web:" + it.link, it.title, "", it.publishedMs, it.source, it.link) }
            }
            val bing = async(Dispatchers.IO) {
                if (!AskSource.BingNews.on(context)) emptyList()
                else runCatching {
                    AskTools.parseBing(get("https://www.bing.com/news/search?q=" + enc(query) + "&format=rss&setmkt=" + edition.lang + "-" + edition.region))
                }.getOrDefault(emptyList())
            }
            // Bing first: its link is the publisher's own and it brings an excerpt.
            (bing.await() + google.await()).distinctBy { StoryClusters.outlet(it.feed) + "|" + StoryClusters.tokens(it.title).sorted().joinToString(" ") }
        }
        if (rows.isEmpty()) return Finds()
        val related = AskTools.related(self, rows, maxSame = 3, maxEarlier = 5, searched = true)
        // The reports of the same story are read; of the earlier ones the headline and its date say enough.
        val texts = coroutineScope {
            related.same.map { row ->
                async(Dispatchers.IO) {
                    row.id to withTimeoutOrNull(PAGE_MS) {
                        runCatching {
                            val address = if (row.link.contains("news.google.com")) ForYouFetcher.resolve(row.link) ?: return@runCatching null else row.link
                            rssHelper.parseFullContent(address, row.title)
                        }.getOrNull()
                    }
                }
            }.awaitAll()
        }
        return Finds(related.same, related.earlier, texts = texts.mapNotNull { (id, html) -> html?.takeIf { it.length > 400 }?.let { id to it } }.toMap())
    }

    private suspend fun references(self: AskTools.Row, names: List<String>, text: String): List<AskTools.Reference> {
        if (names.isEmpty()) return emptyList()
        val tokens = StoryClusters.tokens(self.title + " " + text)
        val lang = GoogleNews.edition(context).lang.takeIf { it.matches(Regex("[a-z]{2,3}")) } ?: "en"
        return coroutineScope {
            names.take(2).map { name ->
                async(Dispatchers.IO) {
                    runCatching {
                        AskTools.parseWiki(get("https://$lang.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=" + enc(name) +
                            "&gsrlimit=3&prop=extracts&exintro=1&explaintext=1&exlimit=3&redirects=1&format=xml"))
                            .firstOrNull { AskTools.wikiFits(it.title, name, tokens) }
                    }.getOrNull()
                        // No page of its own: Wikidata's one line says at least what it is.
                        ?: runCatching {
                            AskTools.parseWikidata(get("https://www.wikidata.org/w/api.php?action=wbsearchentities&search=" + enc(name) + "&language=$lang&format=xml&limit=3"), name)
                        }.getOrNull()
                }
            }.awaitAll()
        }.filterNotNull().distinctBy { it.title }
    }

    private suspend fun studies(self: AskTools.Row, text: String): List<AskTools.Study> = withContext(Dispatchers.IO) {
        val query = AskTools.studyQuery(self.title)
        if (query.isBlank()) return@withContext emptyList()
        val tokens = StoryClusters.tokens(self.title + " " + text.take(1_500))
        AskTools.parseStudies(get("https://www.ebi.ac.uk/europepmc/webservices/rest/search?query=" + enc(query) + "&format=xml&pageSize=5&resultType=core"))
            .filter { AskTools.studyFits(it, tokens) }.take(2)
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    /** A plain request that says who is asking; these services ask for that and need no key. */
    private fun get(address: String): String {
        val conn = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6_000; readTimeout = 8_000
            setRequestProperty("User-Agent", "Lede/1.0 (RSS reader; https://github.com/anshuly315/Lede)")
        }
        return try { conn.inputStream.bufferedReader().readText() } finally { conn.disconnect() }
    }

    private companion object {
        const val PAGE_MS = 7_000L
    }
}
