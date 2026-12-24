package me.ash.reader.brief.feeds

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.rometools.rome.feed.synd.SyndFeed
import kotlinx.coroutines.flow.first
import me.ash.reader.brief.media.ArticleMedia
import me.ash.reader.brief.media.MediaFiles
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.service.AbstractRssRepository
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.domain.model.article.Article

/** Lede: where Watch & listen sits on the Feeds page. */
enum class WatchListenPlace(val label: String) { Top("Top"), Bottom("Bottom") }

/**
 * Lede (owner, 6 Dec): YouTube channels and podcasts live in their own folders, "YouTube" (TV icon) and
 * "Podcasts" (headphones icon), made when first needed. Following one always files it there (the folder
 * picked in Add feeds doesn't apply to them). The ones followed before this version are moved there once;
 * a later move by hand is left alone.
 *
 * The Feeds page shows these folders apart, in a collapsible "Watch & listen" section (see WatchListen.kt),
 * at the top or the bottom of the folders. Remembered here: the folders' ids, the section's place, whether
 * it's folded, and which rows are open (prefs `lede_media_folders`).
 */
object MediaFolders {
    enum class Kind(val folder: String, val icon: String, val pill: String) {
        Video("YouTube", "tv", "VIDEO"),
        Audio("Podcasts", "headphones", "AUDIO"),
    }

    private const val FILE = "lede_media_folders"
    private var app: Context? = null
    private var ready = false

    /** Kind → folder id. */
    private val ids = mutableStateMapOf<Kind, String>()
    var place by mutableStateOf(WatchListenPlace.Bottom)
        private set
    var folded by mutableStateOf(false)
        private set
    /** Folder ids whose row is open (its card with pictures and its feeds). */
    val open = mutableStateMapOf<String, Boolean>()

    fun init(context: Context) {
        if (ready) return
        val c = context.applicationContext
        app = c
        val p = prefs(c)
        Kind.entries.forEach { k -> p.getString("id_${k.name}", null)?.let { ids[k] = it } }
        place = WatchListenPlace.entries.firstOrNull { it.name == p.getString("place", null) } ?: WatchListenPlace.Bottom
        folded = p.getBoolean("folded", false)
        p.getStringSet("open", emptySet())?.forEach { open[it] = true }
        ready = true
    }

    private fun prefs(c: Context) = c.ledePrefs(FILE)

    fun setPlace(context: Context, value: WatchListenPlace) {
        init(context); place = value; prefs(context).edit { putString("place", value.name) }
    }

    fun setFolded(context: Context, value: Boolean) {
        init(context); folded = value; prefs(context).edit { putBoolean("folded", value) }
    }

    fun toggleOpen(context: Context, groupId: String) {
        init(context)
        if (open[groupId] == true) open.remove(groupId) else open[groupId] = true
        prefs(context).edit { putStringSet("open", open.keys.toSet()) }
    }

    /** The kind of folder [group] is, if it is one of the two (by its remembered id, else its name). */
    /** Lede (23 Dec): whether [groupId] is the Podcasts folder. */
    fun isAudioFolder(groupId: String): Boolean = ids[Kind.Audio] == groupId

    fun kindOf(group: Group): Kind? =
        Kind.entries.firstOrNull { ids[it] == group.id }
            ?: Kind.entries.firstOrNull { ids[it] == null && group.name.equals(it.folder, ignoreCase = true) }

    /** YouTube by its feed address; a podcast by its episodes (audio or video files in most of its first items). */
    fun kindOf(feedLink: String, feed: SyndFeed?): Kind? {
        if (isYouTube(feedLink)) return Kind.Video
        val entries = feed?.entries.orEmpty().take(6)
        if (entries.isEmpty()) return null
        val withFiles = entries.count { e -> e.enclosures.orEmpty().any { MediaFiles.kindOf(it.url, it.type) != null } }
        return if (withFiles >= minOf(2, entries.size)) Kind.Audio else null
    }

    fun isYouTube(link: String): Boolean =
        link.contains("youtube.com/feeds/videos.xml", ignoreCase = true) ||
            link.contains("youtube.com/feeds/", ignoreCase = true)

    /** The folder for [kind]: the remembered one, one already named so, or a new one with its icon. */
    suspend fun folderId(repo: AbstractRssRepository, kind: Kind): String {
        val c = app
        if (c != null) init(c)
        val groups = repo.pullGroups().first()
        ids[kind]?.let { id -> if (groups.any { it.id == id }) return id }
        val found = groups.firstOrNull { it.name.equals(kind.folder, ignoreCase = true) }?.id
        val id = found ?: repo.addGroup(null, kind.folder).also { new ->
            if (c != null) GroupIcons.setSymbol(c, new, kind.icon)
        }
        ids[kind] = id
        c?.let { prefs(it).edit { putString("id_${kind.name}", id) } }
        return id
    }

    /**
     * Once after the update: YouTube channels and podcasts already followed move into their folders. A
     * podcast is known by the episodes in its newest articles (as the auto Cards layout decides it).
     */
    suspend fun moveOnce(context: Context, repo: AbstractRssRepository, latest: suspend (feedId: String) -> List<Article>) {
        init(context)
        val p = prefs(context)
        if (p.getBoolean("moved_once", false)) return
        val groups = repo.pullFeeds().first()
        val folderIds = mutableMapOf<Kind, String>()
        for (gwf in groups) {
            if (kindOf(gwf.group) != null) continue
            for (feed in gwf.feeds) {
                val kind = when {
                    isYouTube(feed.url) -> Kind.Video
                    else -> {
                        val items = runCatching { latest(feed.id) }.getOrDefault(emptyList()).take(6)
                        val media = items.count { a ->
                            MediaFiles.isMedia(a.img) || ArticleMedia.of(a.id, a.img)?.let { it.isAudio || it.isVideo } == true
                        }
                        if (items.isNotEmpty() && media >= minOf(2, items.size)) Kind.Audio else null
                    }
                } ?: continue
                val target = folderIds.getOrPut(kind) { folderId(repo, kind) }
                if (feed.groupId != target) runCatching { repo.moveFeed(feed.groupId, feed.copy(groupId = target)) }
            }
        }
        p.edit { putBoolean("moved_once", true) }
    }
}
