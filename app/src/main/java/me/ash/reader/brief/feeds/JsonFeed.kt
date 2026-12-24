package me.ash.reader.brief.feeds

import com.rometools.rome.feed.synd.SyndContentImpl
import com.rometools.rome.feed.synd.SyndEnclosureImpl
import com.rometools.rome.feed.synd.SyndEntryImpl
import com.rometools.rome.feed.synd.SyndFeed
import com.rometools.rome.feed.synd.SyndFeedImpl
import org.json.JSONObject
import java.util.Date
import android.text.TextUtils
import java.time.OffsetDateTime

/**
 * Lede (owner, 8 Dec): JSON Feed (jsonfeed.org, versions 1 and 1.1), which some blogs publish instead of
 * RSS. The JSON is turned into the same feed object the RSS reader makes, so the rest of the app is unchanged.
 */
object JsonFeed {
    /** Whether [body] is a JSON Feed (by its content type, or by how it starts). */
    fun looksLike(body: ByteArray, contentType: String?): Boolean {
        val head = String(body, 0, minOf(body.size, 600), Charsets.UTF_8).trimStart('\uFEFF', ' ', '\n', '\r', '\t')
        if (!head.startsWith("{")) return false
        return contentType?.contains("json", ignoreCase = true) == true || head.contains("jsonfeed.org/version")
    }

    fun build(text: String): SyndFeed {
        val o = JSONObject(text)
        require(o.optString("version").contains("jsonfeed.org")) { "Not a JSON Feed" }
        val items = o.optJSONArray("items")
        return SyndFeedImpl().apply {
            feedType = "rss_2.0"
            title = o.optString("title").ifBlank { "Feed" }
            link = o.optString("home_page_url").ifBlank { o.optString("feed_url") }
            description = o.optString("description")
            entries = List(items?.length() ?: 0) { i ->
                val it = items!!.getJSONObject(i)
                val url = it.optString("url").ifBlank { it.optString("external_url") }.ifBlank { it.optString("id") }
                val html = it.optString("content_html").ifBlank { it.optString("content_text").split("\n\n").filter { p -> p.isNotBlank() }.joinToString("") { p -> "<p>" + TextUtils.htmlEncode(p) + "</p>" } }
                val picture = it.optString("image").ifBlank { it.optString("banner_image") }
                SyndEntryImpl().apply {
                    title = it.optString("title").ifBlank { it.optString("summary").ifBlank { it.optString("content_text") }.take(120).ifBlank { "(no title)" } }
                    link = url
                    uri = it.optString("id").ifBlank { url }
                    // Lede (audit, 24 Dec; found by JsonFeedTest): an item without "date_modified" (most of them) used
                    // to stop the whole feed from loading, because the library refuses a missing date here.
                    date(it.optString("date_published"))?.let { d -> publishedDate = d }
                    date(it.optString("date_modified"))?.let { d -> updatedDate = d }
                    author = (it.optJSONArray("authors")?.optJSONObject(0) ?: it.optJSONObject("author") ?: o.optJSONArray("authors")?.optJSONObject(0) ?: o.optJSONObject("author"))?.optString("name").orEmpty()
                    description = SyndContentImpl().apply {
                        type = "text/html"
                        value = (if (picture.isNotBlank() && !html.contains("<img", ignoreCase = true)) "<p><img src=\"$picture\"></p>" else "") + html
                    }
                    val files = it.optJSONArray("attachments")
                    if (files != null) enclosures = List(files.length()) { k ->
                        val f = files.getJSONObject(k)
                        SyndEnclosureImpl().apply { this.url = f.optString("url"); type = f.optString("mime_type"); length = f.optLong("size_in_bytes") }
                    }
                }
            }
        }
    }

    private fun date(s: String): Date? =
        if (s.isBlank()) null else runCatching { Date.from(OffsetDateTime.parse(s).toInstant()) }.getOrNull()
}
