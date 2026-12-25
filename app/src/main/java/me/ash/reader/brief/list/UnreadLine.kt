package me.ash.reader.brief.list

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import me.ash.reader.brief.feeds.BriefFeedsViewModel
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.general.Filter
import me.ash.reader.domain.model.group.Group
import java.text.NumberFormat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import me.ash.reader.brief.feeds.MediaFolders
import me.ash.reader.brief.ui.style.BriefStyle

/**
 * Lede (owner, 14 Dec, from Brief You): under a story list's big title, "1,442 unread in 15 feeds": the number large
 * and bold, the rest quiet. For a folder it counts that folder's feeds that have something unread, for one feed just
 * "N unread", and for All / Unread every feed. Counts come from the Feeds page's own unread lists (they include
 * stories marked read or unread a moment ago), so the line and the Feeds page always agree.
 *
 * Null when nothing is unread: no line then, and the bar keeps its usual height.
 */
@Composable
fun rememberUnreadLine(group: Group?, feed: Feed?): Pair<Int, Int>? {
    val lists = hiltViewModel<BriefFeedsViewModel>().lists
    val groups by lists.groups(Filter.Unread).collectAsState()
    return remember(groups, group?.id, feed?.id) {
        val feeds = when {
            feed != null -> groups.asSequence().flatMap { it.feeds }.filter { it.id == feed.id }.toList()
            group != null -> groups.firstOrNull { it.group.id == group.id }?.feeds.orEmpty()
            // Lede (owner, 21 Dec): like the Feeds page's top card, All and Unread leave out Watch & listen.
            else -> groups.filter { MediaFolders.kindOf(it.group) == null }.flatMap { it.feeds }
        }.filter { it.important > 0 }
        val unread = feeds.sumOf { it.important }
        if (unread > 0) unread to feeds.size else null
    }
}

@Composable
fun UnreadLine(
    count: Pair<Int, Int>,
    showFeeds: Boolean,
    modifier: Modifier = Modifier,
    /** Lede (25 Dec): the number alone where the words don't fit (they were cut in the middle: "176 u"). */
    fit: Boolean = false,
) {
    val (unread, feeds) = count
    val scheme = MaterialTheme.colorScheme
    val number = remember(unread) { NumberFormat.getIntegerInstance().format(unread) }
    // Lede (owner, 21 Dec, board 2 B): a small grey note with Lede's unread dot, so it no longer competes with the
    // title (it was a 26 sp bold number). E-ink: ink, no dot.
    val paper = BriefStyle.paper
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (!paper) Box(
            Modifier
                .padding(end = 8.dp)
                .size(7.dp)
                .background(scheme.primary, CircleShape),
        )
        val words = number + " unread" + if (showFeeds) (if (feeds == 1) " in 1 feed" else " in $feeds feeds") else ""
        val style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
        val line: @Composable (String) -> Unit = { shown ->
            Text(shown, style = style, color = if (paper) scheme.onSurface else scheme.onSurfaceVariant, maxLines = 1, softWrap = false)
        }
        if (!fit) line(words)
        else {
            val merged = LocalTextStyle.current.merge(style)
            val measurer = rememberTextMeasurer(cacheSize = 4)
            BoxWithConstraints(Modifier.clearAndSetSemantics { contentDescription = words }) { // Lede (26 Dec): said once
                val room = constraints.maxWidth
                val fits = remember(words, merged, room) { measurer.measure(words, merged, maxLines = 1, softWrap = false).size.width <= room }
                line(if (fits) words else number)
            }
        }
    }
}
