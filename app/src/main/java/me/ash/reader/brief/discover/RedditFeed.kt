package me.ash.reader.brief.discover

import com.rometools.rome.feed.synd.SyndContentImpl
import com.rometools.rome.feed.synd.SyndEntry
import com.rometools.rome.feed.synd.SyndEntryImpl
import com.rometools.rome.feed.synd.SyndFeed
import com.rometools.rome.feed.synd.SyndFeedImpl
import java.io.IOException
import java.util.Date
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.coroutines.executeAsync
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers

/**
 * Lede (19 Dec, owner's pick "Try Reddit direct, add Lemmy"): Reddit switched its RSS feeds off on
 * 17 Nov 2026, so every `reddit.com/…/.rss` feed stopped. Lede now reads the same listing as JSON
 * (`…/.json`, no account) and builds the feed itself. Existing Reddit feeds keep their address and
 * start working again on the next refresh; nothing is moved or renamed.
 *
 * Lede (owner, 26 Dec): since then Reddit refuses that too, and gives no new keys. Without a Reddit app key a subreddit or a
 * person is read through Open RSS and Redlisten ([RedditRoutes]); with one, through Reddit's API first, as before. A search or a
 * post's comments, which neither service has as a feed, still need the key.
 *
 * Address forms handled (all the ones Lede ever made, plus pasted ones):
 *  r/name/.rss → r/name/new.json (newest first, so refreshes stay in time order)
 *  r/a+b/.rss, r/name/top/.rss?t=week, r/name/search.rss?q=…&restrict_sr=1&sort=new → same path as .json
 *  user/name/.rss → user/name/.json (posts and comments, newest first)
 */
object RedditFeed : VirtualFeeds.Source {
    override val name = "reddit"

    private val RSS = Regex("^https?://(?:www\\.|old\\.|new\\.)?reddit\\.com/(.+?)/?\\.rss(?:\\?(.*))?$", RegexOption.IGNORE_CASE)
    private val SUB_FRONT = Regex("^r/[\\w+\\-]+$", RegexOption.IGNORE_CASE)
    private const val UA = RedditKey.UA // one place for the name Reddit's rules ask for

    override fun handles(url: String) = RSS.matches(url)

    private fun pathOf(url: String) = RSS.matchEntire(url)?.groupValues?.get(1)?.trimEnd('/') ?: throw IOException("Not a Reddit feed")

    /** The listing (path without ".json", and query) that replaces the RSS address [url]. */
    fun listingOf(url: String): Pair<String, String> {
        val m = RSS.matchEntire(url) ?: throw IOException("Not a Reddit feed")
        var path = m.groupValues[1].trimEnd('/')
        if (SUB_FRONT.matches(path)) path += "/new"
        val query = m.groupValues[2].split('&').filter { it.isNotBlank() && !it.startsWith("limit=") && !it.startsWith("raw_json=") }
        return path to (listOf("raw_json=1", "limit=50") + query).joinToString("&")
    }

    /** The JSON listing that replaces the RSS address [url]. */
    fun jsonOf(url: String): String = listingOf(url).let { (path, query) -> "https://www.reddit.com/$path.json?$query" }

    override fun siteOf(url: String): String? = runCatching {
        val parts = pathOf(url).split('/')
        "https://www.reddit.com/" + parts.take(2).joinToString("/")
    }.getOrNull()

    override suspend fun build(client: OkHttpClient, url: String): SyndFeed {
        if (!RedditRoutes.covers(url)) return fromReddit(url)
        if (!RedditKey.configured) return RedditRoutes.read(url)
        return try {
            fromReddit(url)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            RedditRoutes.read(url) // the key was refused, or Reddit is down
        }
    }

    private suspend fun fromReddit(url: String): SyndFeed {
        // Lede (owner, 19 Dec): through Reddit's API with the owner's app key, or directly without one
        // (RedditKey notes when Reddit refuses, so the feed and the Reddit tab can say why).
        val (path0, query) = listingOf(url)
        val body = kotlinx.coroutines.withContext(Dispatchers.IO) { RedditKey.get(path0, query) }
        val children = mutableListOf<JSONObject>()
        fun listing(o: JSONObject?) {
            val kids = o?.optJSONObject("data")?.optJSONArray("children") ?: return
            for (i in 0 until kids.length()) kids.optJSONObject(i)?.let { children += it }
        }
        val trimmed = body.trimStart()
        if (trimmed.startsWith("[")) JSONArray(trimmed).let { a -> for (i in 0 until a.length()) listing(a.optJSONObject(i)) }
        else listing(JSONObject(trimmed))
        val entries = children.mapNotNull { c ->
            val d = c.optJSONObject("data") ?: return@mapNotNull null
            when (c.optString("kind")) {
                "t3" -> post(d)
                "t1" -> comment(d)
                else -> null
            }
        }.sortedByDescending { it.publishedDate?.time ?: 0L }
        val path = pathOf(url)
        return SyndFeedImpl().apply {
            feedType = "rss_2.0"
            title = path.split('/').take(2).joinToString("/").replaceFirst("user/", "u/")
            link = siteOf(url) ?: "https://www.reddit.com/$path"
            description = "Read from Reddit by Lede"
            this.entries = entries
        }
    }

    private fun date(d: JSONObject) = d.optDouble("created_utc", 0.0).takeIf { it > 0 }?.let { Date((it * 1000).toLong()) }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun picture(d: JSONObject): String? {
        d.optJSONObject("preview")?.optJSONArray("images")?.optJSONObject(0)?.optJSONObject("source")?.optString("url")
            ?.takeIf { it.startsWith("http") }?.let { return it }
        val link = d.optString("url")
        if (Regex("\\.(jpe?g|png|gif|webp)(\\?.*)?$", RegexOption.IGNORE_CASE).containsMatchIn(link)) return link
        // A gallery: its first picture.
        val first = d.optJSONObject("gallery_data")?.optJSONArray("items")?.optJSONObject(0)?.optString("media_id")
        if (!first.isNullOrBlank()) d.optJSONObject("media_metadata")?.optJSONObject(first)?.optJSONObject("s")?.optString("u")
            ?.takeIf { it.startsWith("http") }?.let { return it }
        return d.optString("thumbnail").takeIf { it.startsWith("http") }
    }

    private fun post(d: JSONObject): SyndEntry? {
        val permalink = d.optString("permalink").ifBlank { return null }
        val link = "https://www.reddit.com$permalink"
        val outside = d.optString("url").takeIf { it.startsWith("http") && !d.optBoolean("is_self") && !it.contains("reddit.com$permalink") }
        val html = buildString {
            picture(d)?.let { append("<p><img src=\"${esc(it)}\"></p>") }
            d.optString("selftext_html").takeIf { it.isNotBlank() && it != "null" }?.let { append(it) }
            outside?.let { append("<p><a href=\"${esc(it)}\">${esc(it.substringAfter("://").substringBefore('/'))}</a></p>") }
            val sub = d.optString("subreddit_name_prefixed")
            append("<p>${d.optInt("score")} points · <a href=\"${esc(link)}\">${d.optInt("num_comments")} comments</a>${if (sub.isNotBlank()) " · " + esc(sub) else ""}</p>")
        }
        return SyndEntryImpl().apply {
            title = d.optString("title").ifBlank { "Post" }
            this.link = link
            uri = link
            author = d.optString("author").takeIf { it.isNotBlank() && it != "[deleted]" }?.let { "u/$it" }
            publishedDate = date(d)
            description = SyndContentImpl().apply { type = "text/html"; value = html }
        }
    }

    private fun comment(d: JSONObject): SyndEntry? {
        val permalink = d.optString("permalink").ifBlank { return null }
        val link = "https://www.reddit.com$permalink"
        return SyndEntryImpl().apply {
            title = "Comment on: " + d.optString("link_title").ifBlank { "a post" }
            this.link = link
            uri = link
            author = d.optString("author").takeIf { it.isNotBlank() && it != "[deleted]" }?.let { "u/$it" }
            publishedDate = date(d)
            description = SyndContentImpl().apply { type = "text/html"; value = d.optString("body_html").takeIf { it != "null" }.orEmpty() }
        }
    }
}
