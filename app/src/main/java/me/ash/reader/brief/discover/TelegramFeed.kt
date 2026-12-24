package me.ash.reader.brief.discover

import com.rometools.rome.feed.synd.SyndContentImpl
import com.rometools.rome.feed.synd.SyndEntry
import com.rometools.rome.feed.synd.SyndEntryImpl
import com.rometools.rome.feed.synd.SyndFeed
import com.rometools.rome.feed.synd.SyndFeedImpl
import java.io.IOException
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Date
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.coroutines.executeAsync
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.time.OffsetDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import me.ash.reader.brief.net.LedeHttp

/**
 * Lede (19 Dec, Telegram batch 1): public Telegram channels, read from their public page
 * (`t.me/s/<name>`) on the phone. No Telegram account, phone number or API key.
 *
 * Two things live here:
 *  - [entries]: the posts on a channel page, newest first, with what the page shows: text, every
 *    picture of an album, a video's still (the video file's address expires, so the still opens the
 *    post), polls, files, link previews, "forwarded from" and the post it replies to.
 *  - a virtual feed of **several channels as one feed**, optionally keeping only posts that match some
 *    words. Its address is `https://t.me/s/<first>#lede-tg=<a+b+c>&w=<words>&x=<left out>`.
 *    The channels' newest posts are read at every refresh and filtered on the phone, so this is not a
 *    search of all of Telegram: only the listed channels, only what their public page shows.
 */
object TelegramFeed : VirtualFeeds.Source {
    override val name = "telegram"

    private const val MARK = "#lede-tg="
    private const val UA = LedeHttp.BROWSER
    private const val MAX_CHANNELS = 25
    private val NAME = Regex("^[A-Za-z][A-Za-z0-9_]{3,31}$")

    /** A channel's name from what was typed or pasted (`@name`, `t.me/name`, `t.me/s/name`, a post's link), or null. */
    fun channelOf(input: String): String? {
        val t = input.trim().removePrefix("https://").removePrefix("http://").removePrefix("www.")
            .removePrefix("telegram.me/").removePrefix("t.me/").removePrefix("s/").removePrefix("@")
            .substringBefore('/').substringBefore('?').substringBefore('#')
        return t.takeIf { NAME.matches(it) }
    }

    /** The channels in a typed list (commas, spaces or new lines between them), in order, without repeats. */
    fun channelsOf(input: String): List<String> =
        input.split(',', ' ', '\n', ';').mapNotNull { channelOf(it) }.distinctBy { it.lowercase() }.take(MAX_CHANNELS)

    data class Words(val any: List<String>, val none: List<String>) {
        val isEmpty get() = any.isEmpty() && none.isEmpty()
    }

    /**
     * "local ai, gemma, #llm -giveaway": parts between commas are words or phrases a post must have at
     * least one of; a part (or a word) starting with `-` leaves posts out.
     */
    fun wordsOf(input: String): Words {
        val any = mutableListOf<String>()
        val none = mutableListOf<String>()
        input.split(',', '\n').forEach { part ->
            val keep = mutableListOf<String>()
            part.trim().split(' ').filter { it.isNotBlank() }.forEach { w ->
                if (w.startsWith("-") && w.length > 1) none += w.drop(1).trim('"').lowercase() else keep += w
            }
            keep.joinToString(" ").trim('"', ' ').lowercase().takeIf { it.isNotBlank() }?.let { any += it }
        }
        return Words(any.distinct(), none.distinct())
    }

    /** The address of a feed made of [channels], keeping only posts that match [words] (all posts when empty). */
    fun addressOf(channels: List<String>, words: Words = Words(emptyList(), emptyList()), keep: Keep = Keep.All): String {
        fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
        return "https://t.me/s/${channels.first()}$MARK" + channels.joinToString("+") +
            (if (words.any.isNotEmpty()) "&w=" + enc(words.any.joinToString("|")) else "") +
            (if (words.none.isNotEmpty()) "&x=" + enc(words.none.joinToString("|")) else "") +
            (if (keep != Keep.All) "&k=" + keep.key else "")
    }

    /** Lede (owner, 19 Dec, step 6): which posts a feed keeps. Kept in the address (`&k=`), like the words. */
    enum class Keep(val key: String, val label: String) {
        All("all", "All posts"), Media("media", "Only with pictures or videos"), Links("link", "Only with links (articles)"), Text("text", "Only text");
        companion object { fun of(url: String?): Keep = entries.firstOrNull { k -> url?.substringAfter(MARK, "")?.split('&')?.any { it == "k=" + k.key } == true } ?: All }
    }

    override fun handles(url: String) = url.contains(MARK)

    override fun siteOf(url: String): String? = url.substringBefore('#').takeIf { it.startsWith("http") }

    private fun part(url: String, key: String): List<String> =
        url.substringAfter(MARK, "").split('&').firstOrNull { it.startsWith("$key=") }?.substringAfter('=')
            ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
            ?.split('|')?.filter { it.isNotBlank() }.orEmpty()

    override suspend fun build(client: OkHttpClient, url: String): SyndFeed {
        val channels = url.substringAfter(MARK).substringBefore('&').split('+').filter { NAME.matches(it) }.take(MAX_CHANNELS)
        if (channels.isEmpty()) throw IOException("No Telegram channels in this feed")
        val any = part(url, "w")
        val none = part(url, "x")
        val keep = Keep.of(url)
        val kinds = HashMap<String, Set<String>>()
        val all = mutableListOf<SyndEntry>()
        var read = 0
        var lastError: String? = null
        for (channel in channels) {
            runCatching { page(client, channel) }
                .onSuccess { doc -> read++; all += entries(doc, kinds) }
                .onFailure { if (it is CancellationException) throw it; lastError = it.message }
        }
        if (read == 0) throw IOException(lastError ?: "Telegram's channel pages couldn't be read")
        val kept = all.filter { e ->
            val k = kinds[e.link].orEmpty()
            when (keep) {
                Keep.All -> true
                Keep.Media -> "media" in k
                Keep.Links -> "link" in k
                Keep.Text -> "media" !in k
            }
        }.filter { e ->
            if (any.isEmpty() && none.isEmpty()) return@filter true
            val text = (e.title.orEmpty() + " " + Jsoup.parse(e.description?.value.orEmpty()).text()).lowercase()
            (any.isEmpty() || any.any { it in text }) && none.none { it in text }
        }.distinctBy { it.link }.sortedByDescending { it.publishedDate?.time ?: 0L }
        return SyndFeedImpl().apply {
            feedType = "rss_2.0"
            title = "Telegram: " + channels.take(3).joinToString(", ") { "@$it" } + (if (channels.size > 3) " +${channels.size - 3}" else "")
            link = "https://t.me/s/${channels.first()}"
            description = "Public Telegram channels, read by Lede" + (if (any.isNotEmpty()) " · " + any.joinToString(", ") else "")
            entries = kept
        }
    }

    private suspend fun page(client: OkHttpClient, channel: String): Document {
        val address = "https://t.me/s/$channel"
        val request = Request.Builder().url(address).header("User-Agent", UA).header("Accept-Language", "en").build()
        val html = client.newCall(request).executeAsync().use { r ->
            if (r.code == 429) throw IOException("Telegram asked Lede to slow down")
            if (!r.isSuccessful) throw IOException("Telegram answered ${r.code} for @$channel")
            r.body.string()
        }
        val doc = Jsoup.parse(html, address)
        // A private or missing channel sends its "open in Telegram" page instead, with no posts on it.
        if (doc.selectFirst(".tgme_channel_history, .tgme_widget_message_wrap") == null) throw IOException("@$channel has no public page")
        return doc
    }

    /** Lede (owner, 19 Dec, step 6): what a channel's public page says about it, for its card. */
    data class ChannelInfo(val name: String, val title: String, val photo: String?, val subscribers: String?, val about: String, val posts: List<SyndEntry>, val perWeek: Double?)

    suspend fun channelInfo(name: String): ChannelInfo = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val doc = page(cardClient, name)
        val posts = entries(doc)
        val dates = posts.mapNotNull { it.publishedDate?.time }.sorted()
        val perWeek = if (dates.size >= 2) {
            val days = ((System.currentTimeMillis() - dates.first()) / 86_400_000.0).coerceAtLeast(1.0)
            dates.size / days * 7
        } else null
        val counters = doc.select(".tgme_channel_info_counter").associate { c ->
            c.selectFirst(".counter_type")?.text().orEmpty().lowercase() to c.selectFirst(".counter_value")?.text().orEmpty()
        }
        ChannelInfo(
            name = name,
            title = doc.selectFirst(".tgme_channel_info_header_title")?.text()?.ifBlank { null } ?: "@$name",
            photo = doc.selectFirst(".tgme_page_photo_image img, .tgme_channel_info_header img")?.absUrl("src")?.ifBlank { null },
            subscribers = counters.entries.firstOrNull { it.key.startsWith("subscriber") }?.value?.ifBlank { null },
            about = doc.selectFirst(".tgme_channel_info_description")?.text().orEmpty(),
            posts = posts.sortedByDescending { it.publishedDate?.time ?: 0L },
            perWeek = perWeek,
        )
    }

    private val cardClient by lazy { OkHttpClient() }

    /** "~4 a week", "~10 a day", "~2 a month". */
    fun pace(perWeek: Double?): String? = when {
        perWeek == null -> null
        perWeek >= 14 -> "~${(perWeek / 7).toInt()} a day"
        perWeek >= 1 -> "~${perWeek.toInt()} a week"
        else -> "~${(perWeek * 30 / 7).toInt().coerceAtLeast(1)} a month"
    }

    private val STYLE_URL = Regex("url\\(['\"]?([^'\")]+)['\"]?\\)")

    private fun styleUrl(e: Element?) = e?.attr("style")?.let { STYLE_URL.find(it)?.groupValues?.get(1) }?.takeIf { it.startsWith("http") }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun parseDate(s: String): Date? = runCatching { Date.from(OffsetDateTime.parse(s).toInstant()) }.getOrNull()

    /** The posts on a channel page, newest first. */
    fun entries(doc: Document, kinds: MutableMap<String, Set<String>>? = null): List<SyndEntry> {
        val channelTitle = doc.selectFirst(".tgme_channel_info_header_title")?.text()?.ifBlank { null }
        return doc.select(".tgme_widget_message_wrap").mapNotNull { wrap ->
            val msg = wrap.selectFirst(".tgme_widget_message") ?: return@mapNotNull null
            if (msg.hasClass("service_message")) return@mapNotNull null // "channel photo updated", pins…
            val link = msg.selectFirst("a.tgme_widget_message_date")?.absUrl("href")?.ifBlank { null } ?: return@mapNotNull null
            // The post's own text: a reply shows the other post's text in the same kind of box, so leave that out.
            val textEl = msg.select(".tgme_widget_message_text").firstOrNull { it.parents().none { p -> p.hasClass("tgme_widget_message_reply") } }
            val photos = msg.select(".tgme_widget_message_photo_wrap").mapNotNull { styleUrl(it) }.distinct()
            val videos = msg.select(".tgme_widget_message_video_player, .tgme_widget_message_roundvideo_player")
            val forwarded = msg.selectFirst(".tgme_widget_message_forwarded_from_name")?.text()?.ifBlank { null }
            val reply = msg.selectFirst(".tgme_widget_message_reply")
            val poll = msg.selectFirst(".tgme_widget_message_poll")
            val document = msg.selectFirst(".tgme_widget_message_document_title")?.text()?.ifBlank { null }
            val preview = msg.selectFirst("a.tgme_widget_message_link_preview")
            val unsupported = msg.selectFirst(".message_media_not_supported") != null

            val html = buildString {
                forwarded?.let { append("<p><i>Forwarded from ${esc(it)}</i></p>") }
                reply?.let { r ->
                    val who = r.selectFirst(".tgme_widget_message_author_name")?.text().orEmpty()
                    val what = r.selectFirst(".tgme_widget_message_metatext, .tgme_widget_message_text")?.text().orEmpty().take(200)
                    if (who.isNotBlank() || what.isNotBlank()) {
                        append("<blockquote>${if (who.isNotBlank()) "<b>${esc(who)}</b><br>" else ""}${esc(what)}</blockquote>")
                    }
                }
                photos.forEach { append("<p><img src=\"${esc(it)}\"></p>") }
                videos.forEach { v ->
                    val still = styleUrl(v.selectFirst(".tgme_widget_message_video_thumb, .tgme_widget_message_roundvideo_thumb"))
                    val length = v.selectFirst(".message_video_duration")?.text().orEmpty()
                    append("<p>")
                    if (still != null) append("<a href=\"${esc(link)}\"><img src=\"${esc(still)}\"></a><br>")
                    append("<a href=\"${esc(link)}\">▶ Video${if (length.isNotBlank()) " · ${esc(length)}" else ""} · open in Telegram</a></p>")
                }
                textEl?.html()?.let { append("<p>").append(it).append("</p>") }
                poll?.let { p ->
                    val question = p.selectFirst(".tgme_widget_message_poll_question")?.text().orEmpty()
                    val options = p.select(".tgme_widget_message_poll_option_text").map { it.text() }.filter { it.isNotBlank() }
                    append("<p><b>Poll: ${esc(question)}</b></p>")
                    if (options.isNotEmpty()) append(options.joinToString("", "<ul>", "</ul>") { "<li>${esc(it)}</li>" })
                }
                document?.let { name ->
                    val size = msg.selectFirst(".tgme_widget_message_document_extra")?.text().orEmpty()
                    append("<p><a href=\"${esc(link)}\">File: ${esc(name)}${if (size.isNotBlank()) " (${esc(size)})" else ""}</a></p>")
                }
                preview?.let { p ->
                    val to = p.absUrl("href")
                    val site = p.selectFirst(".link_preview_site_name")?.text().orEmpty()
                    val title = p.selectFirst(".link_preview_title")?.text().orEmpty()
                    val about = p.selectFirst(".link_preview_description")?.text().orEmpty().take(300)
                    val picture = styleUrl(p.selectFirst(".link_preview_image, .link_preview_right_image"))
                    if (to.startsWith("http") && (title.isNotBlank() || site.isNotBlank())) {
                        append("<blockquote>")
                        if (picture != null && photos.isEmpty() && videos.isEmpty()) append("<img src=\"${esc(picture)}\"><br>")
                        append("<a href=\"${esc(to)}\">${esc(title.ifBlank { site })}</a>")
                        if (site.isNotBlank() && title.isNotBlank()) append("<br><small>${esc(site)}</small>")
                        if (about.isNotBlank()) append("<br>${esc(about)}")
                        append("</blockquote>")
                    }
                }
                if (unsupported && isEmpty()) append("<p><a href=\"${esc(link)}\">This post can only be seen in Telegram</a></p>")
            }

            // The headline: the text's first line, or what the post is when it has no text.
            val firstLine = textEl?.html()?.split(Regex("(?i)<br\\s*/?>"))?.asSequence()
                ?.map { Jsoup.parse(it).text().trim() }?.firstOrNull { it.isNotBlank() }
            val headline = firstLine
                ?: poll?.selectFirst(".tgme_widget_message_poll_question")?.text()?.ifBlank { null }?.let { "Poll: $it" }
                ?: document
                ?: preview?.selectFirst(".link_preview_title")?.text()?.ifBlank { null }
                ?: when {
                    videos.isNotEmpty() -> "Video"
                    photos.size > 1 -> "${photos.size} photos"
                    photos.size == 1 -> "Photo"
                    else -> "Post"
                }
            // Lede (owner, 19 Dec, step 6): what the post carries, for "Keep posts".
            kinds?.put(link, buildSet {
                if (photos.isNotEmpty() || videos.isNotEmpty()) add("media")
                if (preview != null || textEl?.select("a[href]")?.any { a -> a.absUrl("href").let { h -> h.startsWith("http") && "//t.me/" !in h } } == true) add("link")
            })
            SyndEntryImpl().apply {
                title = if (headline.length > 140) headline.take(139).trimEnd() + "…" else headline
                this.link = link
                uri = link
                author = msg.selectFirst(".tgme_widget_message_owner_name")?.text()?.ifBlank { null } ?: channelTitle
                publishedDate = msg.selectFirst("time[datetime]")?.attr("datetime")?.let { parseDate(it) }
                description = SyndContentImpl().apply { type = "text/html"; value = html }
            }
        }.reversed()
    }
}
