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
        Playlists("Playlists", YoutubeSearchQueryHandlerFactory.PLAYLISTS),
        Live("Live", YoutubeSearchQueryHandlerFactory.VIDEOS),
    }

    enum class When(val label: String, val days: Long) { Any("Any time", 0), Today("Today", 1), Week("This week", 7), Month("This month", 31), Year("This year", 366) }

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
    class Result(val entry: FeedCatalogue.Entry, val published: Long = 0L, val seconds: Long = 0L, val live: Boolean = false)

    suspend fun search(
        term: String,
        type: Type,
        sortNewest: Boolean = false,
        within: When = When.Any,
        length: Length = Length.Any,
    ): List<FeedCatalogue.Entry> = withContext(Dispatchers.IO) {
        if (term.isBlank()) return@withContext emptyList()
        runCatching {
            init()
            val extractor = ServiceList.YouTube.getSearchExtractor(term.trim(), listOf(type.filter), "")
            extractor.fetchPage()
            var page = extractor.initialPage
            val items = ArrayList<InfoItem>(page.items)
            // A second page when filters will throw many away.
            if ((within != When.Any || length != Length.Any || type == Type.Live) && page.hasNextPage()) {
                page = extractor.getPage(page.nextPage)
                items += page.items
            }
            val now = System.currentTimeMillis()
            items.mapNotNull { item -> resultOf(item, type) }
                .filter { r -> type != Type.Live || r.live }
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
        }.onFailure { android.util.Log.w("Lede", "YouTube search failed: ${it.message}") }.getOrDefault(emptyList())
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
                published = published, seconds = item.duration, live = live,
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

        fun addressOf(query: String, days: Long = 0): String =
            "https://www.youtube.com/results?search_query=" + java.net.URLEncoder.encode(query.trim(), "UTF-8") + MARK + (if (days > 0) "&days=$days" else "")

        override fun handles(url: String) = url.contains(MARK)
        override fun siteOf(url: String) = "https://www.youtube.com/"

        private fun queryOf(url: String) = java.net.URLDecoder.decode(url.substringAfter("search_query=").substringBefore('#').substringBefore('&'), "UTF-8")

        override suspend fun build(client: OkHttpClient, url: String): SyndFeed = withContext(Dispatchers.IO) {
            init()
            val query = queryOf(url)
            val days = url.substringAfter("&days=", "").toLongOrNull() ?: 0L
            val extractor = ServiceList.YouTube.getSearchExtractor(query, listOf(YoutubeSearchQueryHandlerFactory.VIDEOS), "")
            extractor.fetchPage()
            var page = extractor.initialPage
            val videos = ArrayList(page.items.filterIsInstance<StreamInfoItem>())
            if (page.hasNextPage()) runCatching { page = extractor.getPage(page.nextPage); videos += page.items.filterIsInstance<StreamInfoItem>() }
            val now = System.currentTimeMillis()
            val kept = videos
                .filter { v -> days <= 0 || dateOf(v).let { it > 0 && now - it <= days * 86_400_000L } }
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

    /** Used by RssHelper only after a YouTube channel's RSS failed. */
    object ChannelFallback : VirtualFeeds.Source {
        override val name = "youtube-channel-fallback"
        private val FEED = Regex("youtube\\.com/feeds/videos\\.xml\\?channel_id=(UC[\\w-]{22})", RegexOption.IGNORE_CASE)
        override fun handles(url: String) = FEED.containsMatchIn(url)
        override fun siteOf(url: String) = FEED.find(url)?.groupValues?.get(1)?.let { "https://www.youtube.com/channel/$it" }
        override suspend fun build(client: OkHttpClient, url: String): SyndFeed = withContext(Dispatchers.IO) {
            channelVideos(FEED.find(url)?.groupValues?.get(1) ?: throw java.io.IOException("Not a YouTube channel feed"))
        }
    }
}
