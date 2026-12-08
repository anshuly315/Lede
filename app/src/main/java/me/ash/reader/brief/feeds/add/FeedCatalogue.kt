package me.ash.reader.brief.feeds.add

import android.content.Context
import androidx.annotation.StringRes
import me.ash.reader.R
import org.json.JSONObject

/** The ready-made list the Add Feed page searches and browses (assets/feed_catalogue.json). Lede. */
object FeedCatalogue {

    /** Lede (Batch C): the sections of All topics. */
    enum class Section(val label: String) { News("News"), Money("Money & work"), Tech("Tech"), Science("Science & health"), Culture("Culture"), Living("Living"), More("More") }

    /** The topics, in the order shown. [core]: the original twelve, offered at first start (Personalize your feed). */
    enum class Category(val id: String, @StringRes val title: Int, val section: Section, val core: Boolean = false) {
        World("world", R.string.cat_world, Section.News, true),
        Local("local", R.string.cat_local, Section.News),
        Politics("politics", R.string.cat_politics, Section.News),
        Opinion("opinion", R.string.cat_opinion, Section.News),
        Money("money", R.string.cat_money, Section.Money, true),
        Startups("startups", R.string.cat_startups, Section.Money),
        Crypto("crypto", R.string.cat_crypto, Section.Money),
        Marketing("marketing", R.string.cat_marketing, Section.Money),
        Tech("tech", R.string.cat_tech, Section.Tech, true),
        Ai("ai", R.string.cat_ai, Section.Tech),
        Programming("programming", R.string.cat_programming, Section.Tech),
        Security("security", R.string.cat_security, Section.Tech),
        Medicine("medicine", R.string.cat_medicine, Section.Science, true),
        Health("health", R.string.cat_health, Section.Science, true),
        Science("science", R.string.cat_science, Section.Science, true),
        Space("space", R.string.cat_space, Section.Science),
        Planet("planet", R.string.cat_planet, Section.Science, true),
        Focus("focus", R.string.cat_focus, Section.Science, true),
        Books("books", R.string.cat_books, Section.Culture),
        Arts("arts", R.string.cat_arts, Section.Culture, true),
        Museums("museums", R.string.cat_museums, Section.Culture),
        Photography("photography", R.string.cat_photography, Section.Culture),
        Music("music", R.string.cat_music, Section.Culture),
        Movies("movies", R.string.cat_movies, Section.Culture),
        Gaming("gaming", R.string.cat_gaming, Section.Culture),
        Comics("comics", R.string.cat_comics, Section.Culture),
        Humor("humor", R.string.cat_humor, Section.Culture),
        Food("food", R.string.cat_food, Section.Living),
        Travel("travel", R.string.cat_travel, Section.Living),
        Outdoors("outdoors", R.string.cat_outdoors, Section.Living),
        Fitness("fitness", R.string.cat_fitness, Section.Living),
        Fashion("fashion", R.string.cat_fashion, Section.Living),
        Home("home", R.string.cat_home, Section.Living),
        Sport("sport", R.string.cat_sport, Section.Living, true),
        LongReads("longreads", R.string.cat_longreads, Section.More, true),
        Uplifting("uplifting", R.string.cat_uplifting, Section.More, true),
        Languages("languages", R.string.cat_languages, Section.More);

        companion object {
            fun of(id: String) = entries.firstOrNull { it.id == id } ?: World
        }
    }

    /** Lede (Batch D): what kind of source an entry is: a site, or one of the source tabs. */
    enum class Kind(val id: String, val label: String) {
        Site("site", "Sites"), YouTube("youtube", "YouTube"), Reddit("reddit", "Reddit"), Podcast("podcast", "Podcasts"),
        Newsletter("newsletter", "Newsletters"), Bluesky("bluesky", "Bluesky"), Telegram("telegram", "Telegram");
        companion object { fun of(id: String?) = entries.firstOrNull { it.id == id } ?: Site }
    }

    data class Entry(
        val title: String,
        val url: String,
        val desc: String,
        val category: Category,
        /** World news only: the region it is grouped under ("World", "India", "Europe"…). */
        val region: String,
        val language: String,
        /** Lede (Batch D): a site, or a YouTube channel, subreddit, podcast, newsletter or Bluesky account. */
        val kind: Kind = Kind.Site,
        /** Lede (Batch C): the feed carries the whole article (ZetFeed's list). */
        val full: Boolean = false,
        /** Lede (6 Dec): a picture from a live search (podcast artwork, channel or account avatar). */
        val image: String? = null,
        /** Lede (8 Dec): from NewsBlur's catalogue: its category name, reader count and platform. */
        val nbCategory: String = "",
        val readers: Int = 0,
        val platform: String = "",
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
                            kind = Kind.of(o.optString("kind", "site")),
                            full = o.optBoolean("full", false),
                        )
                    }
                }
                .getOrDefault(emptyList())
                .also { cache = it }

    fun inCategory(context: Context, category: Category): List<Entry> = all(context).filter { it.category == category && it.kind == Kind.Site }

    /** Lede (Batch D): the sources of one kind (a source tab), optionally of one topic. */
    fun ofKind(context: Context, kind: Kind, category: Category? = null): List<Entry> =
        all(context).filter { it.kind == kind && (category == null || it.category == category) }

    fun count(context: Context, category: Category): Int = all(context).count { it.category == category && it.kind == Kind.Site } // Lede: the sites a topic page lists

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

    /**
     * Every word typed must appear in the name, address, description or region. Empty query gives nothing.
     * Lede (owner, 8 Dec): the whole catalogue is searched, NewsBlur's 65,000 too (once it has loaded),
     * Lede's own picks first, then by how many NewsBlur readers follow each.
     */
    fun find(context: Context, query: String): List<Entry> {
        val words = query.trim().lowercase().split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        fun hit(e: Entry): Boolean {
            val hay = "${e.title} ${e.url} ${e.desc} ${e.region} ${e.nbCategory}".lowercase()
            return words.all { it in hay }
        }
        val own = all(context).filter(::hit)
        val ownUrls = own.mapTo(HashSet()) { it.url }
        val more = NewsBlurCatalogue.loaded()?.asSequence()?.filter { it.url !in ownUrls && hit(it) }?.take(60)?.toList().orEmpty()
        return own + more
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

/**
 * Lede (6 Dec): catalogue addresses that turned into a different feed address when followed (a YouTube
 * @handle becomes its channel feed), so Add feeds still shows them as followed and can unfollow them.
 */
object FollowAliases {
    private const val FILE = "lede_follow_alias"
    fun put(context: android.content.Context, entryUrl: String, feedUrl: String) {
        if (FollowKey.of(entryUrl) == FollowKey.of(feedUrl)) return
        context.applicationContext.getSharedPreferences(FILE, android.content.Context.MODE_PRIVATE).edit().putString(FollowKey.of(entryUrl), feedUrl).apply()
    }
    fun all(context: android.content.Context): Map<String, String> =
        context.applicationContext.getSharedPreferences(FILE, android.content.Context.MODE_PRIVATE).all.mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap()

    /** Catalogue key -> followed feed address: remembered aliases, and (for feeds followed before) a channel, subreddit, show or account of the same name. */
    fun match(context: android.content.Context, feeds: List<Pair<String, String>>): Map<String, String> {
        val byKey = feeds.associateBy { FollowKey.of(it.first) }
        val out = all(context).filterValues { FollowKey.of(it) in byKey }.toMutableMap()
        val byName = feeds.groupBy { it.second.trim().lowercase() }
        FeedCatalogue.all(context).filter { it.kind != FeedCatalogue.Kind.Site }.forEach { e ->
            val k = FollowKey.of(e.url)
            if (k in out || k in byKey) return@forEach
            val name = e.title.trim().lowercase()
            val hit = byName[name]?.firstOrNull() ?: feeds.firstOrNull { f -> val n = f.second.lowercase(); name.length > 3 && (n.startsWith("$name ") || n.startsWith("$name -") || n.startsWith("$name –")) }
            if (hit != null) out[k] = hit.first
        }
        return out
    }
}

/** Lede: unfollows a catalogue site (after a confirmation), provided by the Add Feed page. */
val LocalUnfollow = androidx.compose.runtime.compositionLocalOf<(String) -> Unit> { {} }

/** Lede: the followed feeds' keys, provided by the Add Feed page. */
val LocalFollowed = androidx.compose.runtime.compositionLocalOf { emptySet<String>() }
