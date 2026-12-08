package me.ash.reader.brief.feeds.add

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.zip.GZIPInputStream

/**
 * Lede (owner, 8 Dec): NewsBlur's catalogue of popular feeds (MIT licence, github.com/samuelclay/NewsBlur,
 * credited in Licences and the README): about 6,900 newsletters, 6,600 subreddits, 32,000 podcasts,
 * 1,700 YouTube channels and 17,600 sites, each with NewsBlur's category and reader count. Packed by
 * tools (see HANDOVER) into assets/newsblur_catalogue.json.gz; read once, on demand, off the main thread.
 */
/**
 * Lede (8 Dec): the text of a gzipped asset. Android's build unpacks assets ending in .gz and drops the
 * ending (name.json.gz is packed as name.json), so opening the .gz name found nothing and the NewsBlur
 * lists came up empty. Reads [name] as packed, or [name].gz if a build ever keeps it.
 */
internal fun packedAsset(context: Context, name: String): String {
    val assets = context.applicationContext.assets
    return runCatching { assets.open(name).bufferedReader().use { it.readText() } }
        .getOrElse { GZIPInputStream(assets.open("$name.gz")).bufferedReader().use { it.readText() } }
}

object NewsBlurCatalogue {
    @Volatile private var cache: List<FeedCatalogue.Entry>? = null

    /** The list if it has been read already (searches don't wait for it). */
    fun loaded(): List<FeedCatalogue.Entry>? = cache

    suspend fun all(context: Context): List<FeedCatalogue.Entry> = cache ?: withContext(Dispatchers.IO) {
        cache ?: runCatching {
            val text = packedAsset(context, "newsblur_catalogue.json")
            val arr = JSONObject(text).getJSONArray("feeds")
            List(arr.length()) { i ->
                val a = arr.getJSONArray(i)
                val kind = when (a.getString(0)) {
                    "r" -> FeedCatalogue.Kind.Reddit; "n" -> FeedCatalogue.Kind.Newsletter; "p" -> FeedCatalogue.Kind.Podcast
                    "y" -> FeedCatalogue.Kind.YouTube; else -> FeedCatalogue.Kind.Site
                }
                val cat = a.getString(1)
                FeedCatalogue.Entry(
                    title = a.getString(2), url = a.getString(3), desc = a.getString(4),
                    category = topicOf(cat), region = "", language = "en", kind = kind,
                    nbCategory = cat, readers = a.optInt(5), platform = a.optString(6),
                )
            }
        }.getOrDefault(emptyList()).also { cache = it }
    }

    /** The categories of one kind, biggest first (for the drop-down). */
    fun categories(list: List<FeedCatalogue.Entry>, kind: FeedCatalogue.Kind): List<String> =
        list.asSequence().filter { it.kind == kind && it.nbCategory.isNotBlank() }.groupingBy { it.nbCategory }.eachCount()
            .entries.sortedByDescending { it.value }.map { it.key }

    fun of(list: List<FeedCatalogue.Entry>, kind: FeedCatalogue.Kind, category: String?, platform: String? = null): List<FeedCatalogue.Entry> =
        list.filter { it.kind == kind && (category == null || it.nbCategory == category) && (platform == null || it.platform == platform) }

    /** NewsBlur's category names, written as Lede writes topics ("news & politics" → "News & politics"). */
    fun label(category: String) = category.replaceFirstChar { it.uppercase() }

    /** NewsBlur's category put under the nearest Lede topic, so its feeds join the topic pages too. */
    private fun topicOf(c: String): FeedCatalogue.Category {
        val id = when {
            "politic" in c || "news" in c -> "politics"
            "crypto" in c -> "crypto"
            "startup" in c || "entrepreneur" in c -> "startups"
            "finance" in c || "business" in c || "econom" in c || "real estate" in c || "career" in c -> "money"
            "market" in c -> "marketing"
            "data science" in c || "artificial" in c -> "ai"
            "program" in c || "software" in c || "develop" in c -> "programming"
            "security" in c -> "security"
            "tech" in c || "internet" in c -> "tech"
            "psycholog" in c || "health" in c || "fitness" in c -> "health"
            "science" in c -> "science"
            "space" in c -> "space"
            "environment" in c || "climate" in c || "nature" in c -> "planet"
            "book" in c || "philosoph" in c || "education" in c -> "books"
            "photo" in c -> "photography"
            "music" in c -> "music"
            "entertainment" in c || "movie" in c || "film" in c || "anime" in c -> "movies"
            "gaming" in c -> "gaming"
            "comedy" in c || "humor" in c -> "humor"
            "food" in c -> "food"
            "travel" in c -> "travel"
            "fashion" in c || "beauty" in c -> "fashion"
            "home" in c || "garden" in c || "diy" in c || "parent" in c || "lifestyle" in c || "pets" in c || "relationship" in c -> "home"
            "sport" in c || "automotive" in c -> "sport"
            "art" in c || "design" in c || "architecture" in c || "history" in c || "culture" in c -> "arts"
            else -> "world"
        }
        return FeedCatalogue.Category.of(id)
    }
}
