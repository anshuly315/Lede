package me.ash.reader.brief.discover

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.ash.reader.brief.feeds.add.FeedCatalogue
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import me.ash.reader.brief.net.LedeHttp
import org.json.JSONArray

/**
 * Lede (19 Dec, owner's pick "Try Reddit direct, add Lemmy"): Lemmy is an open, Reddit-like network
 * whose communities each have a real RSS feed (`https://<home>/feeds/c/<name>.xml?sort=New`) and a public
 * search, with no account and no key. Shown in the Reddit tab after Reddit's own results, as the route
 * that stays when Reddit's public access closes (March 2027).
 *
 * Search goes to one large instance (it knows communities from the whole network); the feed is taken
 * from the community's own home instance.
 */
object LemmyProvider : DiscoveryProvider {
    override val id = "lemmy"
    override val label = "Lemmy"
    override val kind = FeedCatalogue.Kind.Reddit
    override val capabilities = setOf(Capability.Sources)
    override val credit = "Lemmy: communities from lemmy.world's search (other Lemmy servers when it is down)."

    /** The instance asked for search first. Later: a setting. */
    var searchInstance = "https://lemmy.world"

    /**
     * Lede (owner, 24 Dec: "even that lemmy thing doesn't load many of the times"): search hung on one volunteer-run
     * server. When it is slow or refuses, the next ones are asked (every large server can search all of Lemmy), the
     * one that answered is asked first next time, and a search that fails everywhere gives its last good answer.
     */
    private val others = listOf("https://lemmy.ml", "https://sh.itjust.works", "https://programming.dev")
    @Volatile private var answered: String? = null
    private val lastGood = ConcurrentHashMap<String, List<FeedCatalogue.Entry>>()

    // Short timeouts, so the next server is tried while the person still waits.
    private fun get(url: String): String? =
        LedeHttp.text(url, connectMs = 7_000, readMs = 9_000, headers = mapOf("Accept" to "application/json"))

    /** The RSS feed of a community called [name] whose home is [host] (no scheme). */
    fun feedOf(host: String, name: String) = "https://$host/feeds/c/$name.xml?sort=New"

    private val COMMUNITY = Regex("^https://([^/]+)/feeds/c/([^/?]+)\\.xml")

    /** The server and the name of the community behind a feed address made by [feedOf]; null for any other address. */
    internal fun communityOf(feed: String): Pair<String, String>? = COMMUNITY.find(feed)?.let { it.groupValues[1] to it.groupValues[2] }

    /** Lede (owner, 26 Dec): that community's own icon, asked from its server; null when it has none or doesn't answer. */
    internal fun iconOf(feed: String): String? {
        val (host, name) = communityOf(feed) ?: return null
        return get("https://$host/api/v3/community?name=" + URLEncoder.encode(name, "UTF-8"))?.let { iconIn(it) }
    }

    /** The icon in a server's answer about one community. */
    internal fun iconIn(body: String): String? =
        runCatching { JSONObject(body).getJSONObject("community_view").getJSONObject("community").optString("icon") }.getOrNull()
            ?.takeIf { it.startsWith("http") }?.let { small(it) }

    /** Lemmy's picture store makes a small copy when asked: an icon came as 65 KB and is 4 KB this way. */
    private fun small(icon: String) = if ("/pictrs/image/" in icon && '?' !in icon) "$icon?format=webp&thumbnail=256" else icon

    override suspend fun search(spec: SearchSpec): List<FeedCatalogue.Entry> = withContext(Dispatchers.IO) {
        val term = spec.query.trim()
        if (term.isBlank()) return@withContext emptyList()
        val key = term.lowercase()
        val order = (listOfNotNull(answered) + searchInstance + others).distinct()
        var list: JSONArray? = null
        for (server in order) {
            val body = get("$server/api/v3/search?type_=Communities&listing_type=All&sort=TopAll&limit=20&q=" + URLEncoder.encode(term, "UTF-8")) ?: continue
            list = runCatching { JSONObject(body).optJSONArray("communities") }.getOrNull() ?: continue
            answered = server
            break
        }
        if (list == null) return@withContext lastGood[key].orEmpty()
        (0 until list.length()).mapNotNull { i ->
            val item = list.optJSONObject(i) ?: return@mapNotNull null
            val c = item.optJSONObject("community") ?: return@mapNotNull null
            if (c.optBoolean("nsfw") || c.optBoolean("removed") || c.optBoolean("deleted")) return@mapNotNull null
            val name = c.optString("name").ifBlank { return@mapNotNull null }
            val host = runCatching { URL(c.optString("actor_id")).host }.getOrNull()?.ifBlank { null } ?: return@mapNotNull null
            val members = item.optJSONObject("counts")?.optLong("subscribers") ?: 0L
            val about = c.optString("description").takeIf { it != "null" }.orEmpty()
                .replace(Regex("[#*_>\\[\\]`]"), "").replace(Regex("\\(https?://[^)]*\\)"), "").replace(Regex("\\s+"), " ").trim()
            FeedCatalogue.Entry(
                title = c.optString("title").takeIf { it.isNotBlank() && it != "null" } ?: name,
                url = feedOf(host, name),
                desc = listOf("Lemmy · !$name@$host", if (members > 0) "%,d members".format(members) else "", about)
                    .filter { it.isNotBlank() }.joinToString(" · ").take(140),
                category = FeedCatalogue.Category.World, region = "", language = "",
                kind = FeedCatalogue.Kind.Reddit,
                image = c.optString("icon").takeIf { it.startsWith("http") }?.let { small(it) },
            )
        }.also { if (it.isNotEmpty()) lastGood[key] = it }
    }
}
