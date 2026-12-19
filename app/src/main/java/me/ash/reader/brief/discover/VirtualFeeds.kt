package me.ash.reader.brief.discover

import com.rometools.rome.feed.synd.SyndFeed
import okhttp3.OkHttpClient

/**
 * Lede (19 Dec, Add Feed discovery step 1): feeds that Lede builds itself instead of parsing RSS
 * (a source whose RSS is gone, a saved search, a site read through an API).
 *
 * Like the web feed (`<page>#lede-web`), a virtual feed is an ordinary `feed` row: its address is kept
 * in `feed.url` and [me.ash.reader.infrastructure.rss.RssHelper] asks [find] whether one of the sources
 * here builds it. So folders, unread counts, read state, bookmarks, notifications, background refresh,
 * renaming, deleting and OPML all work as for any feed, with no database change.
 *
 * Entries must come newest first: the refresh stops at the newest link it already has.
 */
object VirtualFeeds {

    interface Source {
        /** A short name for logs and for the feed's health note. */
        val name: String

        /** Whether this source builds the feed at [url]. Must be cheap: it runs for every feed at every refresh. */
        fun handles(url: String): Boolean

        /** The feed, newest entry first. Throws when the service can't be read, so the feed is marked as failing. */
        suspend fun build(client: OkHttpClient, url: String): SyndFeed

        /** The page whose icon stands for this feed (a subreddit, a community, a search page). */
        fun siteOf(url: String): String? = null
    }

    private val sources = mutableListOf<Source>()

    @Synchronized
    fun register(source: Source) {
        if (sources.none { it.name == source.name }) sources += source
    }

    private val fallbacks = mutableListOf<Source>()

    /** A source used only when an ordinary feed's own address fails (YouTube channel RSS 404s). */
    @Synchronized
    fun registerFallback(source: Source) {
        if (fallbacks.none { it.name == source.name }) fallbacks += source
    }

    fun fallbackFor(url: String): Source? {
        Providers.ensure()
        return fallbacks.firstOrNull { runCatching { it.handles(url) }.getOrDefault(false) }
    }

    /** The source that builds [url], or null for an ordinary feed. */
    fun find(url: String): Source? {
        Providers.ensure()
        return sources.firstOrNull { runCatching { it.handles(url) }.getOrDefault(false) }
    }
}
