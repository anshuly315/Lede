package me.ash.reader.brief.feeds.add

import android.content.Context
import androidx.annotation.StringRes
import me.ash.reader.R
import org.json.JSONObject

/** The ready-made list the Add Feed page searches and browses (assets/feed_catalogue.json). Lede. */
object FeedCatalogue {

    /** The category tiles, in the order shown. */
    enum class Category(val id: String, @StringRes val title: Int) {
        World("world", R.string.cat_world),
        Money("money", R.string.cat_money),
        Tech("tech", R.string.cat_tech),
        Science("science", R.string.cat_science),
        Health("health", R.string.cat_health),
        Medicine("medicine", R.string.cat_medicine),
        Focus("focus", R.string.cat_focus),
        Planet("planet", R.string.cat_planet),
        LongReads("longreads", R.string.cat_longreads),
        Arts("arts", R.string.cat_arts),
        Uplifting("uplifting", R.string.cat_uplifting),
        Sport("sport", R.string.cat_sport),
        Local("local", R.string.cat_local),
        Languages("languages", R.string.cat_languages);

        companion object {
            fun of(id: String) = entries.firstOrNull { it.id == id } ?: World
        }
    }

    data class Entry(
        val title: String,
        val url: String,
        val desc: String,
        val category: Category,
        /** World news only: the region it is grouped under ("World", "India", "Europe"…). */
        val region: String,
        val language: String,
    ) {
        /** The address without its scheme. */
        val shortUrl: String get() = url.removePrefix("https://").removePrefix("http://")

        /** The sub-group shown inside a tile: the region for World news, the language for Other languages. */
        val group: String get() = if (category == Category.Languages) language else region
    }

    @Volatile private var cache: List<Entry>? = null

    fun all(context: Context): List<Entry> =
        cache
            ?: runCatching {
                    val text = context.applicationContext.assets.open("feed_catalogue.json").bufferedReader().use { it.readText() }
                    val array = JSONObject(text).getJSONArray("feeds")
                    List(array.length()) { i ->
                        val o = array.getJSONObject(i)
                        Entry(
                            title = o.getString("title"),
                            url = o.getString("url"),
                            desc = o.optString("desc", ""),
                            category = Category.of(o.optString("category", "world")),
                            region = o.optString("region", ""),
                            language = o.optString("language", "en"),
                        )
                    }
                }
                .getOrDefault(emptyList())
                .also { cache = it }

    fun inCategory(context: Context, category: Category): List<Entry> = all(context).filter { it.category == category }

    fun count(context: Context, category: Category): Int = all(context).count { it.category == category }

    /** Lede: a short list of well-known sites from across the topics, for the Popular pill. */
    private val popularTitles = listOf(
        "BBC News, World", "The Guardian, World", "Al Jazeera English", "The Economist", "The Verge",
        "Ars Technica", "Hacker News", "Quanta Magazine", "STAT", "Aeon", "Atlas Obscura",
        "Inside Climate News", "Positive News", "BBC Sport",
    )

    fun popular(context: Context): List<Entry> {
        val byTitle = all(context).associateBy { it.title }
        return popularTitles.mapNotNull { byTitle[it] }
    }

    /** Every word typed must appear in the name, address, description or region. Empty query gives nothing. */
    fun find(context: Context, query: String): List<Entry> {
        val words = query.trim().lowercase().split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        return all(context).filter { e ->
            val hay = "${e.title} ${e.url} ${e.desc} ${e.region}".lowercase()
            words.all { it in hay }
        }
    }
}

/** Kept between the Add Feed page and the found-feed step. */
object AddFeedPrefs {
    /** The group picked on the page, applied when the found feed's settings open (see AddFeedDialog). */
    var pendingGroupId: String? = null
}

/** Lede: compares a catalogue address with followed feeds (scheme, "www." and a trailing slash don't count). */
object FollowKey {
    fun of(url: String): String {
        val u = url.trim().lowercase().substringBefore('#')
            .removePrefix("https://").removePrefix("http://").removePrefix("feed://").removePrefix("www.")
        return u.trimEnd('/')
    }

    /** Whether [url] (a catalogue entry) is one of [followed]: the same address, or the same site when the entry is just a site. */
    fun isFollowed(url: String, followed: Set<String>): Boolean {
        val k = of(url)
        if (k in followed) return true
        if ('/' !in k) return followed.any { it == k || it.startsWith("$k/") }
        return false
    }
}

/** Lede: unfollows a catalogue site (after a confirmation), provided by the Add Feed page. */
val LocalUnfollow = androidx.compose.runtime.compositionLocalOf<(String) -> Unit> { {} }

/** Lede: the followed feeds' keys, provided by the Add Feed page. */
val LocalFollowed = androidx.compose.runtime.compositionLocalOf { emptySet<String>() }
