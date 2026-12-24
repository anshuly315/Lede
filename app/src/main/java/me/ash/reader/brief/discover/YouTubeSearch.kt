package me.ash.reader.brief.discover

import com.rometools.rome.feed.synd.SyndContentImpl
import com.rometools.rome.feed.synd.SyndEntryImpl
import com.rometools.rome.feed.synd.SyndFeed
import com.rometools.rome.feed.synd.SyndFeedImpl
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.ash.reader.brief.feeds.add.FeedCatalogue
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType
import android.util.Base64
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URLDecoder
import java.net.URLEncoder
import org.json.JSONArray
import org.json.JSONObject
import org.schabi.newpipe.extractor.Extractor

/**
 * Lede (19 Dec, Add Feed discovery step 3): YouTube search and channel reading through
 * NewPipeExtractor (TeamNewPipe, GPL-3.0, the library NewPipe itself uses). No Google account, no key.
 *
 *  - [search]: channels, videos, playlists or live streams. YouTube ranks by relevance; "Newest" and
 *    the date and length filters are applied by Lede to what YouTube returns (the extractor has no
 *    sort of its own), so they narrow results rather than fetch more.
 *  - [ChannelFallback]: YouTube's channel RSS has failed now and then since Dec 2025 (404 for hours).
 *    When it does, Lede reads the channel's Videos tab instead, so the feed still refreshes.
 */
object YouTubeSearch {

    enum class Type(val label: String, val filter: String) {
        Channels("Channels", YoutubeSearchQueryHandlerFactory.CHANNELS),
        Videos("Videos", YoutubeSearchQueryHandlerFactory.VIDEOS),
        Shorts("Shorts", YoutubeSearchQueryHandlerFactory.VIDEOS), // Lede (19 Dec, step 7): only Shorts
        Playlists("Playlists", YoutubeSearchQueryHandlerFactory.PLAYLISTS),
        Live("Live", YoutubeSearchQueryHandlerFactory.VIDEOS),
    }

    enum class When(val label: String, val days: Long) { Any("Any time", 0), Today("Today", 1), Week("This week", 7), Month("This month", 31), Year("This year", 366) }

    /** Lede (19 Dec, step 7): Shorts kept, left out, or the only thing kept. */
    enum class ShortsMode(val key: String) { Any(""), Hide("no"), Only("only") }

    /** A video is a Short when YouTube marks it so or links it as one. */
    fun isShort(v: StreamInfoItem): Boolean = v.isShortFormContent || v.url.contains("/shorts/", ignoreCase = true)

    /** The country searches are made from (Places & languages, else the phone's). */
    private fun searchCountry(): String = countryOverride ?: Locale.getDefault().country.ifBlank { "US" }

    /** Lede (19 Dec, step 7): search as a speaker of [language] (YouTube ranks that language first; it has no strict filter). */
    private fun localise(extractor: Extractor, language: String?) {
        if (language.isNullOrBlank()) return
        val country = searchCountry()
        extractor.forceLocalization(Localization(language, country))
        extractor.forceContentCountry(ContentCountry(country))
    }

    /**
     * Lede (19 Dec, step 7): a channel's feed of only its videos (no Shorts), only its Shorts, or only its
     * live streams: YouTube keeps each as a playlist named after the channel id (UULF, UUSH, UULV).
     */
    enum class ChannelPart(val label: String, val prefix: String, val suffix: String) {
        Videos("Videos only (no Shorts)", "UULF", "videos"), Shorts("Shorts only", "UUSH", "Shorts"), Live("Live streams only", "UULV", "live"),
    }
    private val CHANNEL_FEED = Regex("feeds/videos\\.xml\\?channel_id=UC([\\w-]{22})")
    fun channelIdOfFeed(url: String): String? = CHANNEL_FEED.find(url)?.groupValues?.get(1)
    fun channelPartFeed(url: String, part: ChannelPart): String? =
        channelIdOfFeed(url)?.let { "https://www.youtube.com/feeds/videos.xml?playlist_id=${part.prefix}$it" }

    /** One video from YouTube's own web search (a Short when [short]). */
    class Short(val id: String, val title: String, val channel: String, val channelId: String?, val views: String?, val length: String?, val ago: String?, val short: Boolean = true) {
        val link get() = if (short) "https://www.youtube.com/shorts/$id" else "https://www.youtube.com/watch?v=$id"
        /** The tall cover picture (1080 × 1920) for a Short, the usual one for a video. */
        val picture get() = if (short) "https://i.ytimg.com/vi/$id/oar2.jpg" else "https://i.ytimg.com/vi/$id/hqdefault.jpg"
        /** Roughly when it was posted, from "4 days ago" (0: unknown). */
        val published: Long get() = agoMillis(ago)
    }

    private val AGO = Regex("(\\d+)\\s*(second|minute|hour|day|week|month|year)", RegexOption.IGNORE_CASE)
    private fun agoMillis(text: String?): Long {
        val m = text?.let { AGO.find(it) } ?: return 0L
        val n = m.groupValues[1].toLong()
        val unit = when (m.groupValues[2].lowercase()) {
            "second" -> 1_000L; "minute" -> 60_000L; "hour" -> 3_600_000L; "day" -> 86_400_000L
            "week" -> 7 * 86_400_000L; "month" -> 30 * 86_400_000L; else -> 365 * 86_400_000L
        }
        return System.currentTimeMillis() - n * unit
    }

    private val shortsClient by lazy { OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build() }

    /**
     * Lede (19 Dec, step 7): YouTube's own search with its "Shorts" type filter. NewPipe's search leaves
     * Shorts out (it reads them only on channel pages), so this asks YouTube's web search directly, as the
     * site does, and reads the plain video items it returns (each links to /shorts/). No account or key.
     */
    fun searchShorts(term: String, language: String? = null, within: When = When.Any): List<Short> = webSearch(term, language, type = 9, within = within)

    /**
     * YouTube's search filters, as the site sends them: [type] 1 video, 9 Short; upload date, length,
     * live and newest-first. YouTube applies them itself, so no date needs reading here (dates come back
     * in the chosen language).
     */
    private fun filterParams(type: Int, within: When, length: Length, newest: Boolean, live: Boolean): String {
        val f = ByteArrayOutputStream()
        val date = when (within) { When.Today -> 2; When.Week -> 3; When.Month -> 4; When.Year -> 5; else -> 0 }
        if (date > 0) { f.write(0x08); f.write(date) }
        f.write(0x10); f.write(type)
        val dur = when (length) { Length.Short -> 1; Length.Long -> 2; Length.Medium -> 3; else -> 0 }
        if (dur > 0) { f.write(0x18); f.write(dur) }
        if (live) { f.write(0x40); f.write(1) }
        val out = ByteArrayOutputStream()
        if (newest) { out.write(0x08); out.write(2) }
        out.write(0x12); out.write(f.size()); out.write(f.toByteArray())
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    /**
     * Lede (19 Dec, step 7): YouTube's own web search, used for Shorts (NewPipe's search leaves them out)
     * and whenever a language is chosen (NewPipe can't read dates written in most languages and drops
     * every video). No account or key.
     */
    fun webSearch(term: String, language: String?, type: Int = 1, within: When = When.Any, length: Length = Length.Any, newest: Boolean = false, live: Boolean = false): List<Short> {
        val client = JSONObject()
            .put("clientName", "WEB").put("clientVersion", "2.20251201.01.00")
            .put("hl", language?.ifBlank { null } ?: Locale.getDefault().language.ifBlank { "en" }).put("gl", searchCountry())
        val body = JSONObject().put("context", JSONObject().put("client", client)).put("query", term.trim()).put("params", filterParams(type, within, length, newest, live))
        val request = okhttp3.Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/search?prettyPrint=false")
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        val text = shortsClient.newCall(request).execute().use { r -> if (!r.isSuccessful) throw IOException("YouTube said ${r.code}"); r.body.string() }
        val found = ArrayList<JSONObject>()
        fun walk(o: Any?) {
            when (o) {
                is JSONObject -> { o.optJSONObject("videoRenderer")?.let { found += it }; o.keys().forEach { k -> if (k != "videoRenderer") walk(o.opt(k)) } }
                is JSONArray -> for (i in 0 until o.length()) walk(o.opt(i))
            }
        }
        walk(JSONObject(text))
        return found.mapNotNull { v ->
            val id = v.optString("videoId").ifBlank { return@mapNotNull null }
            val url = v.optJSONObject("navigationEndpoint")?.optJSONObject("commandMetadata")?.optJSONObject("webCommandMetadata")?.optString("url").orEmpty()
            val isShort = url.startsWith("/shorts/")
            if (type == 9 && !isShort) return@mapNotNull null
            val owner = v.optJSONObject("ownerText")?.optJSONArray("runs")?.optJSONObject(0)
            Short(
                id = id,
                title = v.optJSONObject("title")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text").orEmpty().ifBlank { "Short" },
                channel = owner?.optString("text").orEmpty(),
                channelId = owner?.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")?.optString("browseId")?.takeIf { it.startsWith("UC") },
                views = v.optJSONObject("shortViewCountText")?.optString("simpleText")?.ifBlank { null },
                length = v.optJSONObject("lengthText")?.optString("simpleText")?.ifBlank { null },
                ago = v.optJSONObject("publishedTimeText")?.optString("simpleText")?.ifBlank { null },
                short = isShort,
            )
        }.distinctBy { it.id }
    }

    enum class Length(val label: String) { Any("Any length"), Short("Under 4 min"), Medium("4–20 min"), Long("Over 20 min") }

    private class OkDownloader(private val client: OkHttpClient) : Downloader() {
        override fun execute(request: Request): Response {
            val body = request.dataToSend()?.toRequestBody()
            val builder = okhttp3.Request.Builder().url(request.url()).method(request.httpMethod(), body)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0")
            request.headers().forEach { (name, values) ->
                builder.removeHeader(name)
                values.forEach { builder.addHeader(name, it) }
            }
            client.newCall(builder.build()).execute().use { r ->
                return Response(r.code, r.message, r.headers.toMultimap(), r.body.string(), r.request.url.toString())
            }
        }
    }

    @Volatile private var ready = false

    @Synchronized
    private fun init() {
        if (ready) return
        val client = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()
        val locale = Locale.getDefault()
        val country = locale.country.ifBlank { "US" }
        NewPipe.init(OkDownloader(client), Localization(locale.language.ifBlank { "en" }, country), ContentCountry(country))
        ready = true
        countryOverride?.let { setCountry(it) }
    }

    /** Lede (owner, 19 Dec): the country YouTube searches for, set by Places & languages; null: the phone's own. */
    @Volatile var countryOverride: String? = null
        private set

    @Synchronized
    fun setCountry(code: String?) {
        countryOverride = code
        if (!ready) return
        val locale = Locale.getDefault()
        val country = code ?: locale.country.ifBlank { "US" }
        NewPipe.setupLocalization(Localization(locale.language.ifBlank { "en" }, country), ContentCountry(country))
    }

    private val CHANNEL_ID = Regex("/channel/(UC[\\w-]{22})")
    private val PLAYLIST_ID = Regex("[?&]list=([\\w-]+)")

    fun channelFeed(channelUrl: String?): String? =
        channelUrl?.let { CHANNEL_ID.find(it)?.groupValues?.get(1) }?.let { "https://www.youtube.com/feeds/videos.xml?channel_id=$it" }

    private fun picture(item: InfoItem): String? =
        item.thumbnails.maxByOrNull { it.width }?.url?.let { if (it.startsWith("//")) "https:$it" else it }?.takeIf { it.startsWith("http") }

    private fun count(n: Long, one: String): String? = when {
        n < 0 -> null
        n >= 1_000_000 -> "%.1fM $one".format(n / 1_000_000f)
        n >= 1_000 -> "${n / 1_000}k $one"
        else -> "$n $one"
    }

    private fun duration(s: Long): String? = if (s <= 0) null else if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)

    private fun dateOf(v: StreamInfoItem): Long = runCatching { v.uploadDate?.instant?.toEpochMilli() }.getOrNull() ?: 0L

    /** One result: a source to follow, or a video whose channel is followed. */
    class Result(val entry: FeedCatalogue.Entry, val published: Long = 0L, val seconds: Long = 0L, val live: Boolean = false, val short: Boolean = false)

    suspend fun search(
        term: String,
        type: Type,
        sortNewest: Boolean = false,
        within: When = When.Any,
        length: Length = Length.Any,
        shorts: ShortsMode = ShortsMode.Any,
        language: String? = null,
    ): List<FeedCatalogue.Entry> = withContext(Dispatchers.IO) {
        if (term.isBlank()) return@withContext emptyList()
        val onlyShortsHere = type == Type.Shorts || shorts == ShortsMode.Only
        val web = onlyShortsHere || (!language.isNullOrBlank() && (type == Type.Videos || type == Type.Live))
        if (web) return@withContext runCatching {
            webSearch(
                term, language, type = if (onlyShortsHere) 9 else 1, within = within,
                length = if (type == Type.Videos) length else Length.Any, newest = sortNewest, live = type == Type.Live,
            )
                .filter { s -> onlyShortsHere || !(shorts == ShortsMode.Hide && s.short) }
                .let { list -> if (sortNewest && list.all { it.published > 0 }) list.sortedByDescending { it.published } else list }
                .mapNotNull { s ->
                    val feed = s.channelId?.let { "https://www.youtube.com/feeds/videos.xml?channel_id=$it" } ?: return@mapNotNull null
                    entry(s.title, feed, listOfNotNull(s.channel.takeIf { it.isNotBlank() }?.let { "By $it" }, s.length, s.views, s.ago, "Following adds the channel").joinToString(" · "), s.picture)
                }
                .distinctBy { it.url + it.title }.take(30)
        }.onFailure { Log.w("Lede", "YouTube web search failed: ${it.message}") }.getOrDefault(emptyList())
        runCatching {
            init()
            val extractor = ServiceList.YouTube.getSearchExtractor(term.trim(), listOf(type.filter), "")
            localise(extractor, language)
            extractor.fetchPage()
            var page = extractor.initialPage
            val items = ArrayList<InfoItem>(page.items)
            val onlyShorts = type == Type.Shorts || shorts == ShortsMode.Only
            val hideShorts = !onlyShorts && shorts == ShortsMode.Hide && (type == Type.Videos || type == Type.Live)
            // A second page when filters will throw many away (two more for Shorts only).
            if ((within != When.Any || length != Length.Any || type == Type.Live || hideShorts) && page.hasNextPage()) {
                page = extractor.getPage(page.nextPage)
                items += page.items
            }
            val now = System.currentTimeMillis()
            items.mapNotNull { item -> resultOf(item, type) }
                .filter { r -> type != Type.Live || r.live }
                .filter { r -> if (onlyShorts) r.short else !(hideShorts && r.short) }
                .filter { r -> within == When.Any || (r.published > 0 && now - r.published <= within.days * 86_400_000L) }
                .filter { r ->
                    when (length) {
                        Length.Any -> true
                        Length.Short -> r.seconds in 1 until 240
                        Length.Medium -> r.seconds in 240..1200
                        Length.Long -> r.seconds > 1200
                    }
                }
                .let { list -> if (sortNewest) list.sortedByDescending { it.published } else list }
                .map { it.entry }
                .distinctBy { it.url + it.title }
                .take(30)
        }.onFailure { Log.w("Lede", "YouTube search failed: ${it.message}") }.getOrDefault(emptyList())
    }

    private fun resultOf(item: InfoItem, type: Type): Result? = when (item) {
        is ChannelInfoItem -> channelFeed(item.url)?.let { feed ->
            Result(entry(item.name, feed, listOfNotNull(count(item.subscriberCount, "subscribers"), count(item.streamCount, "videos"), item.description?.takeIf { it.isNotBlank() }).joinToString(" · "), picture(item)))
        }
        is PlaylistInfoItem -> PLAYLIST_ID.find(item.url)?.groupValues?.get(1)?.let { id ->
            Result(entry(item.name, "https://www.youtube.com/feeds/videos.xml?playlist_id=$id", listOfNotNull("Playlist", item.uploaderName?.takeIf { it.isNotBlank() }, count(item.streamCount, "videos")).joinToString(" · "), picture(item)))
        }
        is StreamInfoItem -> channelFeed(item.uploaderUrl)?.let { feed ->
            val live = item.streamType == StreamType.LIVE_STREAM || item.streamType == StreamType.AUDIO_LIVE_STREAM
            val published = dateOf(item)
            Result(
                entry(
                    item.name, feed,
                    listOfNotNull(
                        item.uploaderName?.let { "By $it" }, if (live) "Live now" else duration(item.duration), count(item.viewCount, "views"),
                        item.textualUploadDate?.takeIf { it.isNotBlank() }, "Following adds the channel",
                    ).joinToString(" · "),
                    picture(item),
                ),
                published = published, seconds = item.duration, live = live, short = isShort(item),
            )
        }
        else -> null
    }

    private fun entry(title: String, url: String, desc: String, image: String?) = FeedCatalogue.Entry(
        title = title, url = url, desc = desc.replace('\n', ' ').take(160),
        category = FeedCatalogue.Category.World, region = "", language = "", kind = FeedCatalogue.Kind.YouTube, image = image,
    )

    /** The newest videos of a channel, read from its Videos tab (used when its RSS fails). */
    fun channelVideos(channelId: String): SyndFeed {
        init()
        val tab = ServiceList.YouTube.getChannelTabExtractorFromId("channel/$channelId", ChannelTabs.VIDEOS)
        tab.fetchPage()
        val videos = tab.initialPage.items.filterIsInstance<StreamInfoItem>()
        return SyndFeedImpl().apply {
            feedType = "atom_1.0"
            title = videos.firstOrNull()?.uploaderName ?: "YouTube channel"
            link = "https://www.youtube.com/channel/$channelId"
            description = "YouTube"
            entries = videos.map { v ->
                SyndEntryImpl().apply {
                    title = v.name
                    link = v.url
                    uri = v.url
                    author = v.uploaderName
                    publishedDate = dateOf(v).takeIf { it > 0 }?.let { Date(it) }
                    description = SyndContentImpl().apply {
                        type = "text/html"
                        value = (picture(v)?.let { "<p><img src=\"$it\"></p>" } ?: "") + (v.shortDescription?.let { "<p>$it</p>" } ?: "")
                    }
                }
            }
        }
    }

    /**
     * Lede (19 Dec, discovery step 4): a saved YouTube search, kept as a feed. Its address is the search
     * page with `#lede-search=yt` (and `&days=N` for "only the last N days"); each refresh searches again
     * and the newest videos become the feed's items. Words with a minus (-word) are left out by YouTube.
     */
    object SavedSearch : VirtualFeeds.Source {
        override val name = "youtube-search"
        private const val MARK = "#lede-search=yt"

        fun addressOf(query: String, days: Long = 0, shorts: ShortsMode = ShortsMode.Any, language: String? = null): String =
            "https://www.youtube.com/results?search_query=" + URLEncoder.encode(query.trim(), "UTF-8") + MARK + (if (days > 0) "&days=$days" else "") +
                (if (shorts != ShortsMode.Any) "&shorts=${shorts.key}" else "") + (language?.takeIf { it.isNotBlank() }?.let { "&hl=$it" } ?: "") // Lede (19 Dec, step 7)

        /** The Shorts setting and language kept in a saved search's address. */
        fun shortsOf(url: String): ShortsMode = url.substringAfter("&shorts=", "").substringBefore('&').let { k -> ShortsMode.entries.firstOrNull { it.key == k && k.isNotEmpty() } } ?: ShortsMode.Any
        fun languageOf(url: String): String? = url.substringAfter("&hl=", "").substringBefore('&').ifBlank { null }

        override fun handles(url: String) = url.contains(MARK)
        override fun siteOf(url: String) = "https://www.youtube.com/"

        private fun queryOf(url: String) = URLDecoder.decode(url.substringAfter("search_query=").substringBefore('#').substringBefore('&'), "UTF-8")

        override suspend fun build(client: OkHttpClient, url: String): SyndFeed = withContext(Dispatchers.IO) {
            init()
            val query = queryOf(url)
            val days = url.substringAfter("&days=", "").substringBefore('&').toLongOrNull() ?: 0L
            val shorts = shortsOf(url)
            if (shorts == ShortsMode.Only || SavedSearch.languageOf(url) != null) return@withContext webFeed(url, query, days, shorts)
            val extractor = ServiceList.YouTube.getSearchExtractor(query, listOf(YoutubeSearchQueryHandlerFactory.VIDEOS), "")
            localise(extractor, languageOf(url))
            extractor.fetchPage()
            var page = extractor.initialPage
            val videos = ArrayList(page.items.filterIsInstance<StreamInfoItem>())
            repeat(1) { if (page.hasNextPage()) runCatching { page = extractor.getPage(page.nextPage); videos += page.items.filterIsInstance<StreamInfoItem>() } }
            val now = System.currentTimeMillis()
            val kept = videos
                .filter { v -> days <= 0 || dateOf(v).let { it > 0 && now - it <= days * 86_400_000L } }
                .filter { v -> when (shorts) { ShortsMode.Any -> true; ShortsMode.Hide -> !isShort(v); ShortsMode.Only -> isShort(v) } }
                .distinctBy { it.url }
                .sortedByDescending { dateOf(it) }
            SyndFeedImpl().apply {
                feedType = "atom_1.0"
                title = "YouTube: $query"
                link = url.substringBefore('#')
                description = "Videos matching \"$query\""
                entries = kept.map { v ->
                    SyndEntryImpl().apply {
                        title = v.name
                        link = v.url
                        uri = v.url
                        author = v.uploaderName
                        publishedDate = dateOf(v).takeIf { it > 0 }?.let { Date(it) }
                        description = SyndContentImpl().apply {
                            type = "text/html"
                            value = (picture(v)?.let { "<p><img src=\"$it\"></p>" } ?: "") +
                                "<p>" + listOfNotNull(v.uploaderName, duration(v.duration), count(v.viewCount, "views")).joinToString(" · ") + "</p>" +
                                (v.shortDescription?.let { "<p>$it</p>" } ?: "")
                        }
                    }
                }
            }
        }
    }

    /** Lede (19 Dec, step 7): a saved search of Shorts, or in a chosen language, from YouTube's own web search. */
    private fun webFeed(url: String, query: String, days: Long, shorts: ShortsMode): SyndFeed {
        val now = System.currentTimeMillis()
        val within = when { days <= 0 -> When.Any; days <= 1 -> When.Today; days <= 7 -> When.Week; days <= 31 -> When.Month; else -> When.Year }
        val kept = webSearch(query, SavedSearch.languageOf(url), type = if (shorts == ShortsMode.Only) 9 else 1, within = within, newest = true)
            .filter { s -> shorts != ShortsMode.Hide || !s.short }
        return SyndFeedImpl().apply {
            feedType = "atom_1.0"
            title = (if (shorts == ShortsMode.Only) "YouTube Shorts: " else "YouTube: ") + query
            link = url.substringBefore('#')
            description = "Shorts matching \"$query\""
            entries = kept.map { s ->
                SyndEntryImpl().apply {
                    title = s.title
                    link = s.link
                    uri = s.link
                    author = s.channel
                    publishedDate = Date(s.published.takeIf { it > 0 } ?: (now - kept.indexOf(s) * 60_000L)) // dates in other languages: YouTube's order
                    description = SyndContentImpl().apply {
                        type = "text/html"
                        value = "<p><img src=\"${s.picture}\"></p><p>" + listOfNotNull(s.channel.ifBlank { null }, s.length, s.views).joinToString(" · ") + "</p>"
                    }
                }
            }
        }
    }

    /** Used by RssHelper only after a YouTube channel's RSS failed. */
    object ChannelFallback : VirtualFeeds.Source {
        override val name = "youtube-channel-fallback"
        private val FEED = Regex("youtube\\.com/feeds/videos\\.xml\\?channel_id=(UC[\\w-]{22})", RegexOption.IGNORE_CASE)
        override fun handles(url: String) = FEED.containsMatchIn(url)
        override fun siteOf(url: String) = FEED.find(url)?.groupValues?.get(1)?.let { "https://www.youtube.com/channel/$it" }
        override suspend fun build(client: OkHttpClient, url: String): SyndFeed = withContext(Dispatchers.IO) {
            channelVideos(FEED.find(url)?.groupValues?.get(1) ?: throw IOException("Not a YouTube channel feed"))
        }
    }
}
