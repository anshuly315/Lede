package me.ash.reader.brief.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import me.ash.reader.brief.intel.StoryClusters
import me.ash.reader.domain.model.article.ArticleFlowItem
import me.ash.reader.domain.model.article.ArticleWithFeed
import java.util.LinkedHashMap
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.WordCutText
import me.ash.reader.brief.ui.adaptive.LocalDeskOpenId

/**
 * Lede: stories with alike titles, grouped in the list. The first one stays in the list; the rest
 * are in [members] (by the first one's id) and are left out of the list itself. Each keeps its own
 * read state. Worked out from the pages loaded so far, looking a short way down the list.
 */
class SimilarGroups(
    val members: Map<String, List<Pair<ArticleWithFeed, Int>>>,
    val hidden: Set<String>,
) {
    /** The story whose row shows [id]: itself, or the one above the strip it is in. */
    fun rowOf(id: String?): String? =
        if (id == null || id !in hidden) id else members.entries.firstOrNull { (_, alike) -> alike.any { it.first.article.id == id } }?.key ?: id
}

/**
 * Lede (Phase 7): the grouping is worked out again only when the loaded list changes (its ids,
 * titles or read states), not on every recomposition, and each title's words are kept by title.
 */
fun rememberSimilarGroups(items: LazyPagingItems<ArticleFlowItem>): SimilarGroups {
    var signature = items.itemCount.toLong()
    for (i in 0 until items.itemCount) {
        val item = items.peek(i)
        if (item is ArticleFlowItem.Article) {
            val a = item.articleWithFeed.article
            signature = signature * 31 + a.id.hashCode() * 7 + a.title.hashCode() + (if (a.isUnread) 1 else 0)
        }
    }
    synchronized(lastLock) {
        lastResult?.takeIf { lastSignature == signature }?.let { return it }
    }
    val result = similarGroups(items)
    synchronized(lastLock) { lastSignature = signature; lastResult = result }
    return result
}

private val lastLock = Any()
private var lastSignature = 0L
private var lastResult: SimilarGroups? = null

private val tokenCache = object : LinkedHashMap<String, Set<String>>(256, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Set<String>>?) = size > 2000
}

private fun tokensOf(title: String): Set<String> =
    synchronized(tokenCache) { tokenCache.getOrPut(title) { StoryClusters.tokens(title) } }

fun similarGroups(items: LazyPagingItems<ArticleFlowItem>): SimilarGroups {
    val rows = ArrayList<Triple<Int, ArticleWithFeed, Set<String>>>()
    for (i in 0 until items.itemCount) {
        val item = items.peek(i)
        if (item is ArticleFlowItem.Article) {
            rows.add(Triple(i, item.articleWithFeed, tokensOf(item.articleWithFeed.article.title)))
        }
    }
    val hidden = HashSet<String>()
    val members = HashMap<String, MutableList<Pair<ArticleWithFeed, Int>>>()
    for (a in rows.indices) {
        val lead = rows[a]
        if (lead.second.article.id in hidden) continue
        var seen = 0
        for (b in a + 1 until rows.size) {
            val other = rows[b]
            if (++seen > WINDOW) break
            if (other.second.article.id in hidden) continue
            if (StoryClusters.similar(lead.third, other.third) && !StoryClusters.apart(lead.second, other.second)) {
                hidden.add(other.second.article.id)
                members.getOrPut(lead.second.article.id) { ArrayList() }.add(other.second to other.first)
            }
        }
    }
    return SimilarGroups(members, hidden)
}

private const val WINDOW = 60

/** The sideways strip of a lead story's similar stories. [lead]: that story's title, where several stand above the strip. */
@Composable
fun SimilarStrip(stories: List<Pair<ArticleWithFeed, Int>>, onClick: (ArticleWithFeed, Int) -> Unit, lead: String? = null) {
    Column(Modifier.padding(start = 24.dp, bottom = 8.dp)) {
        Text(
            "${stories.size} similar ${if (stories.size == 1) "story" else "stories"}" + lead?.let { " \u00B7 $it" }.orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 6.dp, end = 24.dp),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(stories, key = { it.first.article.id }) { (a, index) ->
                Surface(
                    shape = RoundedCornerShape(Corner.Small),
                    // Lede (25 Dec): the one open beside the list wears the colour an open story's row has.
                    color = if (LocalDeskOpenId.current == a.article.id) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.width(220.dp).alpha(if (a.article.isUnread) 1f else 0.5f).clickable { onClick(a, index) },
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        WordCutText(a.feed.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary) // Lede (21 Dec, note 29)
                        Text(a.article.title, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
