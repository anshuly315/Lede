package me.ash.reader.brief.reading

import android.content.Context
import androidx.core.content.edit
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.feeds.PageStories
import me.ash.reader.brief.feeds.WebFeed
import me.ash.reader.brief.readlater.ReadLater
import me.ash.reader.domain.model.article.ArticleWithFeed

/**
 * Lede (5 Dec feedback): articles you asked to see in full (from a feed that sends only a summary).
 * They open in full again when you come back later, from the full text already kept, instead of
 * falling back to the feed's summary. Remembers the last 500.
 */
object FullArticleChoice {
    private const val FILE = "lede_full_articles"
    private const val MAX = 500
    @Volatile private var ids: LinkedHashSet<String>? = null
    @Volatile private var app: Context? = null

    fun init(context: Context) {
        if (ids != null) return
        app = context.applicationContext
        val saved = context.applicationContext.ledePrefs(FILE).getString("ids", null)
        ids = LinkedHashSet(saved?.split('\n')?.filter { it.isNotBlank() } ?: emptyList())
    }

    fun has(id: String?): Boolean = id != null && ids?.contains(id) == true

    /**
     * Whether [item] opens with its full article: asked for on the story or on its feed, or (owner, 25 Dec) by itself when
     * a page's list says next to nothing of it, as a notice board does: the notice's own page has its words and papers. A
     * PDF opens as its pages; its words come when they are asked for.
     */
    fun opensInFull(item: ArticleWithFeed): Boolean {
        val link = item.article.link
        return when {
            ReadLater.isSavedFeed(item.feed) -> item.feed.isFullContent
            has(item.article.id) -> true
            PageStories.isPaper(link) -> false
            item.feed.isFullContent -> true
            else -> WebFeed.isWeb(item.feed.url) && link.startsWith("http") && PageStories.ENTRY !in link && WebFeed.CHANGED !in link &&
                ReadLater.seenLength(item.article.rawDescription) < 200
        }
    }

    fun set(id: String?, full: Boolean) {
        val set = ids ?: return
        if (id == null) return
        synchronized(set) {
            if (full) { set.remove(id); set.add(id); while (set.size > MAX) set.remove(set.first()) } else if (!set.remove(id)) return
            app?.ledePrefs(FILE)?.edit { putString("ids", set.joinToString("\n")) }
        }
    }
}
