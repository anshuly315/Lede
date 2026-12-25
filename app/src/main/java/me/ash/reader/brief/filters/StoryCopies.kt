package me.ash.reader.brief.filters

import java.text.Normalizer
import java.util.Locale
import me.ash.reader.brief.intel.StoryClusters
import me.ash.reader.domain.model.article.ArticleWithFeed

/**
 * Lede (24 Dec): how "Hide duplicate stories" tells a copy of a story. Moved out of [BriefFilters] word for word,
 * so that it can be tested without a database (StoryCopiesTest).
 */
internal object StoryCopies {
    /** A copy of a story counts as a duplicate up to 48 hours after the first. */
    const val WINDOW_MS = 48L * 60 * 60 * 1000
    const val MIN_TOKENS = 4
    const val SIMILARITY = 0.6
    /** Within one feed, titles must be almost word for word. */
    const val SAME_FEED_SIMILARITY = 0.8
    private val STOPWORDS =
        setOf(
            "the", "and", "for", "with", "from", "that", "this", "are", "was", "will", "has",
            "have", "its", "into", "after", "over", "about", "new", "says", "say", "how",
            "why", "what", "who", "you", "your", "not", "but", "out", "more",
        )

    /**
     * Articles are in date order. An unread article is a duplicate when an article with a very
     * similar title was published up to 48 hours before it: from another feed, or from the same
     * feed with an almost identical title and the same numbers in it. Returns (duplicate, the
     * earlier original) pairs.
     */
    fun find(
        recent: List<ArticleWithFeed>
    ): List<Pair<ArticleWithFeed, ArticleWithFeed>> {
        val seen = ArrayList<Pair<ArticleWithFeed, Set<String>>>()
        val dupes = ArrayList<Pair<ArticleWithFeed, ArticleWithFeed>>()
        for (a in recent) {
            val tokens = tokens(a.article.title)
            if (tokens.size < MIN_TOKENS) continue
            val time = a.article.date.time
            val original =
                seen.firstOrNull { (other, otherTokens) ->
                    if (time - other.article.date.time > WINDOW_MS) return@firstOrNull false
                    val similarity = jaccard(tokens, otherTokens)
                    val alike =
                        if (other.article.feedId != a.article.feedId) similarity >= SIMILARITY
                        else
                            similarity >= SAME_FEED_SIMILARITY &&
                                numbers(other.article.title) == numbers(a.article.title)
                    // Lede (25 Dec): a new notice named like the last one is not a copy of it, to be marked read unseen.
                    alike && !StoryClusters.apart(other, a)
                }
            if (original != null) {
                if (a.article.isUnread) dupes += a to original.first
            } else {
                seen += a to tokens
            }
        }
        return dupes
    }

    private fun tokens(title: String): Set<String> =
        Normalizer.normalize(title.lowercase(Locale.ROOT), Normalizer.Form.NFKD)
            .replace(Regex("\\p{M}+"), "")
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length >= 3 && it !in STOPWORDS }
            .toSet()

    /** The numbers in a title ("Part 2", "iOS 26"), which tell a feed's follow-ups apart. */
    private fun numbers(title: String): List<String> = Regex("\\d+").findAll(title).map { it.value }.toList()

    private fun jaccard(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val inter = a.count { it in b }
        return inter.toDouble() / (a.size + b.size - inter)
    }
}
