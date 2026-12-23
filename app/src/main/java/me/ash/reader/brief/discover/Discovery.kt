package me.ash.reader.brief.discover

import me.ash.reader.brief.feeds.add.FeedCatalogue

/**
 * Lede (19 Dec, Add Feed discovery step 1): one search adapter per kind of source, behind the
 * existing Add feeds tabs. A provider says what it can do ([capabilities]); the tabs only offer
 * filters a provider really supports.
 *
 * Results are [FeedCatalogue.Entry], the type the Add feeds lists already show, so the screens
 * stay as they are while providers are added and improved one at a time.
 */
enum class Capability {
    /** Finds sources to follow (channels, communities, shows, newsletters…). */
    Sources,
    /** Finds single posts or videos. */
    Posts,
    Playlists,
    /** A search can be saved as a feed that keeps finding new matches. */
    SaveAsFeed,
    SortNewest, SortTop, TimeRange, Language, Region, Pagination,
}

data class SearchSpec(
    val query: String,
    val exclude: List<String> = emptyList(),
    val language: String? = null,
    val country: String? = null,
    val page: Int = 0,
)

interface DiscoveryProvider {
    /** Stable id, kept in prefs (enabled providers, last used…). */
    val id: String
    val label: String
    /** The Add feeds tab it serves, if any. */
    val kind: FeedCatalogue.Kind?
    val capabilities: Set<Capability>

    /** Sources matching [spec]; empty on any failure (the tab then shows its picks as before). */
    suspend fun search(spec: SearchSpec): List<FeedCatalogue.Entry>

    /** Where the results come from, shown under them ("Search: Reddit's community search."). */
    val credit: String get() = ""
}

/** The providers Lede knows. Each is added once, the first time anything asks. */
object Providers {
    private val all = mutableListOf<DiscoveryProvider>()
    @Volatile private var ready = false

    @Synchronized
    fun ensure() {
        if (ready) return
        ready = true
        VirtualFeeds.register(RedditFeed) // Reddit's RSS is gone (17 Nov 2026): read as JSON
        register(LemmyProvider) // beside Reddit in the Reddit tab
        // Lede (owner, 24 Dec): the tab is Communities now; these need no key (CommunityProviders.kt).
        register(HackerNewsProvider)
        register(MastodonTagProvider)
        register(StackExchangeProvider)
        VirtualFeeds.registerFallback(YouTubeSearch.ChannelFallback) // when a channel's RSS answers 404
        VirtualFeeds.register(YouTubeSearch.SavedSearch) // "Save this search as a feed"
        VirtualFeeds.register(TelegramFeed) // several public channels as one feed, with words to keep or leave out
        VirtualFeeds.register(ResearchFeed) // Lede (owner, 23 Dec): new papers on a subject, from Europe PMC
    }

    @Synchronized
    fun register(p: DiscoveryProvider) {
        if (all.none { it.id == p.id }) all += p
    }

    /** The providers for a tab, in the order they were added. */
    fun forKind(kind: FeedCatalogue.Kind): List<DiscoveryProvider> {
        ensure()
        return all.filter { it.kind == kind }
    }
}
