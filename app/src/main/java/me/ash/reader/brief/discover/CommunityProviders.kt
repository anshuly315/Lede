package me.ash.reader.brief.discover

import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.ash.reader.brief.feeds.add.FeedCatalogue
import org.json.JSONObject
import me.ash.reader.brief.net.LedeHttp

/**
 * Lede (owner, 24 Dec: "go ahead and build the communities tab"): Reddit answers no app without a key and no longer
 * gives new accounts one, so its tab stood empty for most people. The tab is Communities now: places where people
 * post and talk that still have open feeds and need no key or sign-in. Lemmy was there already ([LemmyProvider]);
 * these add Hacker News, Mastodon hashtags and Stack Exchange. Since 26 Dec subreddits can be followed again, through
 * Open RSS and Redlisten ([RedditRoutes]), so Reddit stands among them. Every entry keeps the tab's kind (Reddit) and says where it is from at the start of its description.
 */
object Communities {
    const val REDDIT = "Reddit"
    const val LEMMY = "Lemmy"
    const val HN = "Hacker News"
    const val MASTODON = "Mastodon"
    const val STACK = "Stack Exchange"
    internal const val HN_ICON = "https://news.ycombinator.com/favicon.ico"

    /** The sources beside Reddit, in the order their results are shown. */
    val sources = listOf(LEMMY, HN, MASTODON, STACK)

    fun sourceOf(e: FeedCatalogue.Entry): String = sources.firstOrNull { e.desc.startsWith("$it ·") } ?: REDDIT

    /** Lede (owner, 26 Dec): a feed of Hacker News (its own, or one hnrss.org makes); these never carry a picture. */
    internal fun isHackerNews(feed: String) = feed.startsWith("https://news.ycombinator.com/") || feed.startsWith("https://hnrss.org/")

    /** Lede (owner, 26 Dec): the icon a followed community gets: Hacker News' for hnrss.org's feeds, a Lemmy community's own. Null: any other feed. */
    internal fun iconFor(feed: String): String? = if (feed.startsWith("https://hnrss.org/")) HN_ICON else LemmyProvider.iconOf(feed)

    internal fun entry(title: String, url: String, desc: String, image: String? = null) = FeedCatalogue.Entry(
        title = title, url = url, desc = desc.replace('\n', ' ').take(140),
        category = FeedCatalogue.Category.World, region = "", language = "",
        kind = FeedCatalogue.Kind.Reddit, image = image?.takeIf { it.startsWith("http") },
    )

    /** What the tab shows before anything is typed: a few busy places from each source (no request is made). */
    val starters: List<FeedCatalogue.Entry> = listOf(
        entry("Hacker News: front page", "https://news.ycombinator.com/rss", "$HN · The front page, about 30 stories a day", HN_ICON),
        entry("Hacker News: best", "https://hnrss.org/best", "$HN · The highest-voted recent stories", HN_ICON),
        entry("Technology", LemmyProvider.feedOf("lemmy.world", "technology"), "$LEMMY · !technology@lemmy.world"),
        entry("World News", LemmyProvider.feedOf("lemmy.world", "world"), "$LEMMY · !world@lemmy.world"),
        entry("Science", LemmyProvider.feedOf("lemmy.world", "science"), "$LEMMY · !science@lemmy.world"),
        entry("Ask Lemmy", LemmyProvider.feedOf("lemmy.world", "asklemmy"), "$LEMMY · !asklemmy@lemmy.world"),
        entry("#news", "https://mastodon.social/tags/news.rss", "$MASTODON · Posts with this tag on mastodon.social"),
        entry("Hot questions", "https://stackexchange.com/feeds/questions", "$STACK · The most active questions across all its sites"),
    )

    internal fun q(term: String): String = URLEncoder.encode(term.trim(), "UTF-8")

    /** A GET that also reads gzip (Stack Exchange's API always answers compressed). Null on any failure. */
    internal fun get(url: String): String? =
        LedeHttp.text(url, connectMs = 8_000, readMs = 10_000, headers = mapOf("Accept" to "application/json"), gzip = true)
}

/**
 * Hacker News. Its own site has one feed (the front page); feeds of stories matching words come from hnrss.org, the
 * long-standing free feed service for it. Nothing is requested here: the feeds are built from the words.
 */
object HackerNewsProvider : DiscoveryProvider {
    override val id = "hackernews"
    override val label = Communities.HN
    override val kind = FeedCatalogue.Kind.Reddit
    override val capabilities = setOf(Capability.Sources)
    override val credit = "Hacker News: story feeds by hnrss.org."

    override suspend fun search(spec: SearchSpec): List<FeedCatalogue.Entry> {
        val term = spec.query.trim()
        if (term.isBlank() || "://" in term) return emptyList()
        return listOf(
            Communities.entry("Hacker News: \"$term\"", "https://hnrss.org/newest?q=" + Communities.q(term), "${Communities.HN} · New stories that match these words", Communities.HN_ICON),
            Communities.entry("Hacker News: \"$term\", 50 points and up", "https://hnrss.org/newest?points=50&q=" + Communities.q(term), "${Communities.HN} · Only the stories people voted up", Communities.HN_ICON),
        )
    }
}

/** Mastodon: the public feed of a hashtag on mastodon.social (the words run together make the tag). Nothing is requested. */
object MastodonTagProvider : DiscoveryProvider {
    override val id = "mastodon_tag"
    override val label = Communities.MASTODON
    override val kind = FeedCatalogue.Kind.Reddit
    override val capabilities = setOf(Capability.Sources)
    override val credit = "Mastodon: hashtag feeds from mastodon.social."

    /** A hashtag holds letters, digits and underscores only. */
    internal fun tagOf(term: String): String = term.trim().removePrefix("#").filter { it.isLetterOrDigit() || it == '_' }

    override suspend fun search(spec: SearchSpec): List<FeedCatalogue.Entry> {
        if ("://" in spec.query) return emptyList()
        val tag = tagOf(spec.query)
        if (tag.length < 2) return emptyList()
        return listOf(Communities.entry("#$tag", "https://mastodon.social/tags/${Communities.q(tag)}.rss", "${Communities.MASTODON} · Posts with this tag on mastodon.social"))
    }
}

/**
 * Stack Exchange: whole sites whose name or audience matches (their newest questions), and Stack Overflow tags.
 * Its public API needs no key for this little (300 requests a day from one address); the list of sites is read once.
 */
object StackExchangeProvider : DiscoveryProvider {
    override val id = "stackexchange"
    override val label = Communities.STACK
    override val kind = FeedCatalogue.Kind.Reddit
    override val capabilities = setOf(Capability.Sources)
    override val credit = "Stack Exchange: its public API and question feeds."

    /** [key] is the word in its address ("cooking" for Seasoned Advice), which is often what people type. */
    private class Site(val name: String, val url: String, val audience: String, val key: String, val icon: String?)

    @Volatile private var sites: List<Site>? = null

    private fun allSites(): List<Site> {
        sites?.let { return it }
        val body = Communities.get("https://api.stackexchange.com/2.3/sites?pagesize=500") ?: return emptyList()
        val items = runCatching { JSONObject(body).optJSONArray("items") }.getOrNull() ?: return emptyList()
        val list = (0 until items.length()).mapNotNull { i ->
            val s = items.optJSONObject(i) ?: return@mapNotNull null
            if (s.optString("site_type") != "main_site") return@mapNotNull null
            val url = s.optString("site_url").takeIf { it.startsWith("https://") } ?: return@mapNotNull null
            Site(s.optString("name"), url.trimEnd('/'), s.optString("audience"), s.optString("api_site_parameter"), s.optString("icon_url").takeIf { it.startsWith("http") })
        }
        if (list.isNotEmpty()) sites = list
        return list
    }

    /** The sites that match every word of [term], the best-known first (the API lists them by size). */
    internal fun matching(term: String, from: List<Pair<String, String>>): List<Int> {
        val words = term.lowercase().split(Regex("\\s+")).filter { it.length >= 2 }
        if (words.isEmpty()) return emptyList()
        return from.indices.filter { i -> val hay = (from[i].first + " " + from[i].second).lowercase(); words.all { it in hay } }
    }

    override suspend fun search(spec: SearchSpec): List<FeedCatalogue.Entry> = withContext(Dispatchers.IO) {
        val term = spec.query.trim()
        if (term.isBlank() || "://" in term) return@withContext emptyList()
        val all = allSites()
        val whole = matching(term, all.map { it.name to it.audience + " " + it.key }).take(3).map { all[it] }.map { s ->
            Communities.entry(s.name, s.url + "/feeds", "${Communities.STACK} · Newest questions" + if (s.audience.isNotBlank()) " for " + s.audience else "", s.icon)
        }
        val tagWord = term.lowercase().replace(Regex("\\s+"), "-")
        val tags = Communities.get("https://api.stackexchange.com/2.3/tags?site=stackoverflow&order=desc&sort=popular&pagesize=3&inname=" + Communities.q(tagWord))
            ?.let { runCatching { JSONObject(it).optJSONArray("items") }.getOrNull() }
        val byTag = if (tags == null) emptyList() else (0 until tags.length()).mapNotNull { i ->
            val t = tags.optJSONObject(i) ?: return@mapNotNull null
            val name = t.optString("name").ifBlank { return@mapNotNull null }
            Communities.entry(
                "$name questions", "https://stackoverflow.com/feeds/tag?sort=newest&tagnames=" + Communities.q(name),
                "${Communities.STACK} · Stack Overflow, %,d questions with this tag".format(t.optLong("count")),
            )
        }
        whole + byTag
    }
}
