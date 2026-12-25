package me.ash.reader.brief.intel

import me.ash.reader.brief.feeds.PageStories
import me.ash.reader.brief.feeds.WebFeed
import me.ash.reader.domain.model.article.ArticleWithFeed

/** Lede: one story told by one or more articles (grouped by how alike their titles are). */
data class Story(val articles: List<ArticleWithFeed>) {
    val lead: ArticleWithFeed get() = articles.first()
    /** Lede: outlets, not feeds: "NYT" and "NYT › Science" count once. */
    val sources: Int get() = articles.map { StoryClusters.outlet(it.feed.name) }.distinct().size
    val developing: Boolean get() = sources >= 2
}

object StoryClusters {
    /** Lede: the outlet behind a feed name ("The Hindu - National" and "The Hindu › Sport" are both "the hindu"). */
    fun outlet(feedName: String): String =
        feedName.split(" › ", " > ", " - ", " – ", " — ", " | ", ": ").first().trim().lowercase()

    private val stop =
        ("the a an and or of to in on for with at by from as is are was were be been it its this that " +
                "these those after before over into than then new says say said will can could would " +
                "has have had not but about up out how why what who when where more most").split(' ').toSet()

    fun tokens(text: String): Set<String> =
        text.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 3 && it !in stop }.map(::stem).toSet()

    /** Lede: a rough word root, so "psychiatry", "psychiatric" and "psychiatrists" match. */
    private fun stem(w: String): String {
        if (w.length <= 4 || w.any { it.isDigit() }) return w
        for (suffix in listOf("ically", "ations", "ation", "ists", "ical", "ings", "ing", "ies", "ied", "ers", "est", "ist", "ism", "ic", "ed", "es", "ly", "al", "er", "s", "y")) {
            if (w.endsWith(suffix) && w.length - suffix.length >= 4) return w.dropLast(suffix.length)
        }
        return w
    }

    fun similar(a: Set<String>, b: Set<String>): Boolean {
        if (a.isEmpty() || b.isEmpty()) return false
        val shared = a.intersect(b).size
        if (shared < 2) return false
        val union = a.size + b.size - shared
        return shared.toFloat() / union >= 0.4f || shared.toFloat() / minOf(a.size, b.size) >= 0.7f
    }

    /**
     * Lede (owner, 25 Dec, following the notices of a site): one office's notices share most of their words ("Interview
     * notice · Recruitment of faculty posts"), so names alike don't make two of them one story: 42 of 43 went out of
     * sight. Two stories of one followed page, or two papers, are the same only at the same address.
     */
    fun apart(a: ArticleWithFeed, b: ArticleWithFeed): Boolean {
        if (a.article.link == b.article.link) return false
        if (WebFeed.isWeb(a.feed.url) && (a.article.feedId == b.article.feedId || WebFeed.isWeb(b.feed.url) && PageStories.sameSite(a.feed.url, b.feed.url))) return true
        return PageStories.isPaper(a.article.link) && PageStories.isPaper(b.article.link)
    }

    /** Lede: one shared headline word, and the opening lines share most of their key words. */
    internal fun similarByText(ta: Set<String>, tb: Set<String>, da: Set<String>, db: Set<String>): Boolean {
        if (ta.intersect(tb).isEmpty() || da.size < 5 || db.size < 5) return false
        val shared = da.intersect(db).size
        return shared >= 5 && shared.toFloat() / minOf(da.size, db.size) >= 0.45f
    }

    /** Newest first in, stories out (biggest first, then newest). */
    fun group(articles: List<ArticleWithFeed>): List<Story> {
        val toks = articles.map { tokens(it.article.title) }
        // Lede: the first lines of each article too, so differently worded headlines about one story meet.
        val desc = articles.map { tokens(it.article.shortDescription.take(240)) }
        val parent = IntArray(articles.size) { it }
        fun find(x: Int): Int {
            var r = x
            while (parent[r] != r) r = parent[r]
            var c = x
            while (parent[c] != r) { val n = parent[c]; parent[c] = r; c = n }
            return r
        }
        // Lede (23 Dec): both tests need the two headlines to share a word, so each article is compared with the
        // earlier ones that share one with it, not with every other article: the same groups, without the million
        // comparisons a week of 1,500 articles took.
        val byWord = HashMap<String, MutableList<Int>>()
        val seenBy = IntArray(articles.size) { -1 }
        for (i in articles.indices) {
            for (w in toks[i]) for (j in byWord[w].orEmpty()) {
                if (seenBy[j] == i) continue
                seenBy[j] = i
                if (find(i) != find(j) && (similar(toks[i], toks[j]) || similarByText(toks[i], toks[j], desc[i], desc[j]))) parent[find(i)] = find(j)
            }
            for (w in toks[i]) byWord.getOrPut(w) { ArrayList() }.add(i)
        }
        return articles.indices.groupBy { find(it) }.values
            .map { idx -> Story(idx.sorted().map { articles[it] }) }
            .sortedWith(compareByDescending<Story> { it.sources }.thenByDescending { it.lead.article.date })
    }

    /** The articles that best match [question], for Ask AI to answer from (most relevant first). */
    fun retrieve(question: String, articles: List<ArticleWithFeed>, limit: Int = 6): List<ArticleWithFeed> {
        val q = tokens(question)
        if (q.isEmpty()) return emptyList()
        return articles
            .map { a ->
                val t = tokens(a.article.title)
                val d = tokens(a.article.shortDescription)
                a to (q.intersect(t).size * 3 + q.intersect(d).size)
            }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<ArticleWithFeed, Int>> { it.second }.thenByDescending { it.first.article.date })
            .take(limit)
            .map { it.first }
    }
}
