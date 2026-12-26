package me.ash.reader.brief.feeds.add

import me.ash.reader.brief.ui.plainMessage
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import org.json.JSONObject
import me.ash.reader.brief.backup.ledePrefs
import android.content.Context
import me.ash.reader.brief.discover.LemmyProvider
import me.ash.reader.brief.discover.Providers
import me.ash.reader.brief.discover.RedditIcons
import me.ash.reader.brief.discover.RedditKey
import me.ash.reader.brief.discover.Redlisten
import me.ash.reader.brief.discover.SearchSpec
import me.ash.reader.brief.net.LedeHttp

/**
 * Lede (owner, 6 Dec): live search inside the source tabs, as Podcasts already had. Each uses the
 * service's own public search, with no account and no key:
 *  - Reddit: the 6,600 subreddits of NewsBlur's packed list, without asking anyone; all of Reddit through the reader's own
 *    Redlisten key when they ask for it, or through their Reddit app key (26 Dec)
 *  - Bluesky: public.api.bsky.app (app.bsky.actor.searchActors)
 *  - Newsletters: Substack's publication search (substack.com/api/v1/publication/search)
 *  - YouTube: the channel results of youtube.com/results, read from the page
 * Anything that fails returns an empty list; the tab then shows Lede's picks as before.
 */
object SourceDirectory {

    private fun get(url: String, browser: Boolean = false): String? {
        // PAGE, not APP: Substack's search answers the long app name with an empty list (seen 24 Dec), and answers this one.
        return LedeHttp.text(
            url,
            agent = if (browser) LedeHttp.BROWSER else LedeHttp.PAGE,
            headers = if (browser) mapOf("Accept-Language" to "en", "Cookie" to "CONSENT=YES+1; SOCS=CAI") else mapOf("Accept-Language" to "en"),
        )
    }

    private fun q(term: String) = URLEncoder.encode(term.trim(), "UTF-8")

    private fun entry(title: String, url: String, desc: String, kind: FeedCatalogue.Kind, image: String?) =
        FeedCatalogue.Entry(
            title = title, url = url, desc = desc.replace('\n', ' ').take(140),
            category = FeedCatalogue.Category.World, region = "", language = "", kind = kind,
            image = image?.takeIf { it.startsWith("http") },
        )

    /** Whether this tab can search live. */
    fun canSearch(kind: FeedCatalogue.Kind) = kind in setOf(
        FeedCatalogue.Kind.Reddit, FeedCatalogue.Kind.Bluesky, FeedCatalogue.Kind.Newsletter, FeedCatalogue.Kind.YouTube, FeedCatalogue.Kind.Podcast,
    ) || Providers.forKind(kind).isNotEmpty()

    suspend fun search(kind: FeedCatalogue.Kind, term: String): List<FeedCatalogue.Entry> = searchChecked(kind, term).list

    /** Lede (owner, 19 Dec, step 3): results, and what went wrong with the source's own search (null: nothing). */
    class Found(val list: List<FeedCatalogue.Entry>, val problem: String?)

    suspend fun searchChecked(kind: FeedCatalogue.Kind, term: String): Found = withContext(Dispatchers.IO) {
        if (term.isBlank()) return@withContext Found(emptyList(), null)
        var problem: String? = null
        val own = (kotlinx.coroutines.withTimeoutOrNull(20_000) { runCatching {
            when (kind) {
                FeedCatalogue.Kind.Podcast -> PodcastDirectory.search(term).map(PodcastDirectory::entryOf).let { found -> found + topicMatches(term).filter { t -> found.none { it.url == t.url } } }
                FeedCatalogue.Kind.Reddit -> reddit(term)
                FeedCatalogue.Kind.Bluesky -> bluesky(term)
                FeedCatalogue.Kind.Newsletter -> substack(term)
                FeedCatalogue.Kind.YouTube -> youtube(term)
                else -> emptyList()
            }
        }.getOrElse { problem = it.plainMessage("No answer"); emptyList() } } ?: run { problem = "No answer in 20 s"; emptyList() })
        // Lede (19 Dec, discovery step 1): providers added for this tab (Lemmy beside Reddit…), after its own results.
        val more = kotlinx.coroutines.coroutineScope {
            Providers.forKind(kind).map { p ->
                async { runCatching { p.search(SearchSpec(term)) }.getOrDefault(emptyList()) }
            }.awaitAll().flatten()
        }
        Found((own + more).distinctBy { it.url }, problem)
    }

    /**
     * Lede (owner, 8 Dec): search by topic. For a phrase of two or more words, shows from NewsBlur's
     * 32,000-podcast list whose name, description or category share most of its words (plain word
     * matching on the phone; no AI), most followed first.
     */
    private val STOP = setOf("the", "and", "for", "with", "about", "from", "that", "this", "into", "podcast", "podcasts", "show", "shows")
    private fun topicMatches(term: String): List<FeedCatalogue.Entry> {
        val words = term.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 3 && it !in STOP }
        if (words.size < 2) return emptyList()
        val need = (words.size * 2 + 2) / 3
        return NewsBlurCatalogue.loaded().orEmpty().asSequence()
            .filter { it.kind == FeedCatalogue.Kind.Podcast }
            .map { e -> e to "${e.title} ${e.desc} ${e.nbCategory}".lowercase().let { hay -> words.count { it in hay } } }
            .filter { it.second >= need }
            .sortedWith(compareByDescending<Pair<FeedCatalogue.Entry, Int>> { it.second }.thenByDescending { it.first.readers })
            .take(15).map { it.first.copy(desc = "Matches your topic · " + it.first.desc) }.toList()
    }

    private fun reddit(term: String): List<FeedCatalogue.Entry> {
        // Lede (owner, 19 Dec): with a Reddit app key through Reddit's own search.
        if (RedditKey.configured) runCatching { RedditKey.get("subreddits/search", "limit=25&include_over_18=off&raw_json=1&q=${q(term)}") }.getOrNull()?.let { return subreddits(it) }
        return subredditsNamed(term, NewsBlurCatalogue.loaded().orEmpty())
    }

    private val SUBREDDIT = Regex("^(?:/?r/)?([A-Za-z0-9][A-Za-z0-9_]{1,20})/?$", RegexOption.IGNORE_CASE)

    /** The subreddit called just what was typed, if that can be a name; whether there is one shows when its posts are looked at. */
    internal fun subredditCalled(typed: String): FeedCatalogue.Entry? = SUBREDDIT.matchEntire(typed.trim())?.groupValues?.get(1)?.let { name ->
        entry("r/$name", "https://www.reddit.com/r/$name/.rss", "Tap to see its newest posts", FeedCatalogue.Kind.Reddit, null)
    }

    /**
     * Lede (owner, 26 Dec): the subreddits of [list] (NewsBlur's, packed in the app) that go with [term], without asking anyone:
     * the one of that name, then those with every word in the name, then in the name or the line about them; the biggest first.
     */
    internal fun subredditsNamed(term: String, list: List<FeedCatalogue.Entry>): List<FeedCatalogue.Entry> {
        val said = term.trim().removePrefix("/").removePrefix("r/").trim('/').lowercase()
        val words = said.split(Regex("[^\\p{L}\\p{M}\\p{N}_]+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        return list.asSequence().filter { it.kind == FeedCatalogue.Kind.Reddit }.mapNotNull { e ->
            val name = e.title.removePrefix("r/").lowercase()
            val place = when {
                name == said.replace(" ", "") -> 0
                words.all { it in name } -> 1
                else -> e.desc.lowercase().let { line -> if (words.all { it in name || it in line }) 2 else return@mapNotNull null }
            }
            place to e
        }.sortedWith(compareBy<Pair<Int, FeedCatalogue.Entry>> { it.first }.thenByDescending { it.second.readers }).take(20)
            .map { (_, e) -> e.copy(desc = listOf(members(e.readers.toLong()), e.desc.replace('\n', ' ')).filter { it.isNotBlank() }.joinToString(" · ").take(140)) }.toList()
    }

    /** "28M members", "177k members"; nothing for a number nobody knows. */
    internal fun members(n: Long): String = when {
        n <= 0 -> ""
        n >= 10_000_000 -> "${n / 1_000_000}M members"
        n >= 1_000_000 -> "%.1fM members".format(java.util.Locale.ENGLISH, n / 1_000_000f)
        n >= 1_000 -> "${n / 1_000}k members"
        else -> "$n members"
    }

    /** Lede (owner, 26 Dec): all of Reddit's subreddits, through the reader's own Redlisten key: one of the month's checks. */
    suspend fun allOfReddit(context: Context, term: String): Found = withContext(Dispatchers.IO) {
        try {
            val found = subreddits(String(Redlisten.ask(Redlisten.address("subreddits/search.json?limit=25&q=${q(term)}")).bytes))
            found.forEach { e -> RedditIcons.subreddit(e.url)?.let { RedditIcons.remember(context, it, e.image) } } // they come with their pictures: none is asked for again
            Found(found, null)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Found(emptyList(), e.plainMessage("No answer"))
        }
    }

    /** What Reddit's search says, as entries; without what is marked for adults. Redlisten sends the same form. */
    internal fun subreddits(body: String): List<FeedCatalogue.Entry> {
        val kids = JSONObject(body).optJSONObject("data")?.optJSONArray("children") ?: return emptyList()
        return (0 until kids.length()).mapNotNull { i ->
            val d = kids.optJSONObject(i)?.optJSONObject("data") ?: return@mapNotNull null
            if (d.optBoolean("over18")) return@mapNotNull null
            val name = d.optString("display_name").ifBlank { return@mapNotNull null }
            entry(
                "r/$name", "https://www.reddit.com/r/$name/.rss",
                listOf(members(d.optLong("subscribers")), d.optString("public_description").takeIf { it != "null" }.orEmpty()).filter { it.isNotBlank() }.joinToString(" · "),
                FeedCatalogue.Kind.Reddit, RedditIcons.iconIn(d),
            )
        }
    }

    private fun bluesky(term: String): List<FeedCatalogue.Entry> {
        val body = get("https://public.api.bsky.app/xrpc/app.bsky.actor.searchActors?limit=25&q=${q(term)}") ?: return emptyList()
        val actors = JSONObject(body).optJSONArray("actors") ?: return emptyList()
        return (0 until actors.length()).mapNotNull { i ->
            val a = actors.optJSONObject(i) ?: return@mapNotNull null
            val handle = a.optString("handle").ifBlank { return@mapNotNull null }
            entry(a.optString("displayName").ifBlank { handle }, "https://bsky.app/profile/$handle/rss", "@$handle · " + a.optString("description"), FeedCatalogue.Kind.Bluesky, a.optString("avatar").ifBlank { null })
        }
    }

    private fun substack(term: String): List<FeedCatalogue.Entry> {
        val body = get("https://substack.com/api/v1/publication/search?page=0&limit=25&query=${q(term)}") ?: return emptyList()
        val results = JSONObject(body).optJSONArray("results") ?: return emptyList()
        return (0 until results.length()).mapNotNull { i ->
            val p = results.optJSONObject(i) ?: return@mapNotNull null
            val sub = p.optString("subdomain").ifBlank { return@mapNotNull null }
            val domain = p.optString("custom_domain").takeIf { it.isNotBlank() && it != "null" }
            val home = domain?.let { "https://$it" } ?: "https://$sub.substack.com"
            entry(p.optString("name").ifBlank { sub }, "$home/feed", p.optString("hero_text"), FeedCatalogue.Kind.Newsletter, p.optString("logo_url").ifBlank { null })
        }
    }

    private val YT_CHANNEL = Regex("\"channelRenderer\":\\{\"channelId\":\"(UC[\\w-]{22})\",\"title\":\\{\"simpleText\":\"((?:[^\"\\\\]|\\\\.)*)\"\\}")
    private val YT_THUMB = Regex("\"thumbnails\":\\[\\{\"url\":\"((?:https:)?//yt\\d\\.[^\"]+)\"")
    private val YT_DESC = Regex("\"descriptionSnippet\":\\{\"runs\":\\[\\{\"text\":\"((?:[^\"\\\\]|\\\\.)*)\"")

    private fun youtube(term: String): List<FeedCatalogue.Entry> {
        // sp=EgIQAg%3D%3D: YouTube's own "Channels" filter.
        val page = get("https://www.youtube.com/results?sp=EgIQAg%253D%253D&search_query=${q(term)}", browser = true) ?: return emptyList()
        val seen = HashSet<String>()
        return YT_CHANNEL.findAll(page).mapNotNull { m ->
            val id = m.groupValues[1]
            if (!seen.add(id)) return@mapNotNull null
            val after = page.substring(m.range.last, minOf(page.length, m.range.last + 4000))
            val thumb = YT_THUMB.find(after)?.groupValues?.get(1)?.let { if (it.startsWith("//")) "https:$it" else it }
            val desc = YT_DESC.find(after)?.groupValues?.get(1).orEmpty()
            entry(unescape(m.groupValues[2]), "https://www.youtube.com/feeds/videos.xml?channel_id=$id", unescape(desc), FeedCatalogue.Kind.YouTube, thumb)
        }.take(25).toList()
    }

    private fun unescape(s: String) = runCatching { JSONObject("{\"v\":\"$s\"}").getString("v") }.getOrDefault(s)

    // ---- Lede (owner, 6 Dec): pictures for Lede's own picks too, as podcasts have ----

    private val OG_IMAGE = Regex("<meta[^>]+property=\"og:image\"[^>]+content=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
    private val memory = java.util.concurrent.ConcurrentHashMap<String, String>()

    /** The picture for [e] (channel or account avatar, subreddit icon, show artwork), or null. Kept on the phone. */
    suspend fun artwork(context: Context, e: FeedCatalogue.Entry): String? = withContext(Dispatchers.IO) {
        e.image?.let { return@withContext it }
        val prefs = context.ledePrefs("lede_artwork")
        // Lede (owner, 26 Dec): a Lemmy community has an icon of its own. Kept under another key, as its address was
        // remembered as having none; and only an icon that was found is kept, so a busy server is asked again next time.
        if (LemmyProvider.communityOf(e.url) != null) {
            val key = "lemmy " + e.url
            (memory[key] ?: prefs.getString(key, null))?.let { return@withContext it.ifBlank { null } }
            return@withContext LemmyProvider.iconOf(e.url).also { icon ->
                memory[key] = icon.orEmpty()
                if (icon != null) prefs.edit().putString(key, icon).apply()
            }
        }
        // Lede (owner, 26 Dec): a subreddit's picture is known, or Reddit's sign stands for it: a list never spends the key's checks.
        if (RedditIcons.subreddit(e.url) != null) return@withContext RedditIcons.known(context, e.url) ?: if (RedditKey.configured) RedditIcons.of(context, e.url) else null
        (memory[e.url] ?: prefs.getString(e.url, null))?.let { return@withContext it.ifBlank { null } }
        val found = runCatching {
            when (e.kind) {
                FeedCatalogue.Kind.Podcast -> PodcastDirectory.search(e.title).firstOrNull()?.artwork
                FeedCatalogue.Kind.Bluesky -> Regex("profile/([^/]+)").find(e.url)?.groupValues?.get(1)?.let { handle ->
                    get("https://public.api.bsky.app/xrpc/app.bsky.actor.getProfile?actor=${q(handle)}")?.let { JSONObject(it).optString("avatar") }
                }
                FeedCatalogue.Kind.YouTube -> {
                    val page = Regex("channel_id=(UC[\\w-]{22})").find(e.url)?.groupValues?.get(1)?.let { "https://www.youtube.com/channel/$it" }
                        ?: Regex("youtube\\.com/(@[^/?]+)").find(e.url)?.groupValues?.get(1)?.let { "https://www.youtube.com/$it" }
                    page?.let { get(it, browser = true) }?.let { OG_IMAGE.find(it)?.groupValues?.get(1) }
                }
                FeedCatalogue.Kind.Newsletter -> get(e.url.removeSuffix("/feed").removeSuffix("/rss"), browser = true)?.let { OG_IMAGE.find(it)?.groupValues?.get(1) }
                else -> null
            }
        }.getOrNull()?.replace("&amp;", "&")?.takeIf { it.startsWith("http") }
        memory[e.url] = found.orEmpty()
        prefs.edit().putString(e.url, found.orEmpty()).apply()
        found
    }
}
