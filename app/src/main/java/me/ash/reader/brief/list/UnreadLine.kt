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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import me.ash.reader.brief.feeds.BriefFeedsViewModel
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.general.Filter
import me.ash.reader.domain.model.group.Group
import java.text.NumberFormat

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
            else -> groups.flatMap { it.feeds }
        }.filter { it.important > 0 }
        val unread = feeds.sumOf { it.important }
        if (unread > 0) unread to feeds.size else null
    }
}

@Composable
fun UnreadLine(count: Pair<Int, Int>, showFeeds: Boolean, modifier: Modifier = Modifier) {
    val (unread, feeds) = count
    val scheme = MaterialTheme.colorScheme
    val number = remember(unread) { NumberFormat.getIntegerInstance().format(unread) }
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)) { append(number) }
            withStyle(SpanStyle(color = scheme.onSurfaceVariant)) {
                append("  unread")
                if (showFeeds) append(if (feeds == 1) " in 1 feed" else " in $feeds feeds")
            }
        },
        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
        maxLines = 1,
        modifier = modifier,
    )
}
