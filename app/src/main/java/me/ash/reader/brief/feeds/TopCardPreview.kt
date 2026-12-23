package me.ash.reader.brief.feeds

import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import me.ash.reader.domain.model.general.Filter
import me.ash.reader.ui.page.home.feeds.FeedsBanner

/**
 * Lede (owner, 23 Dec: "the preview for top card just says the same thing in the preview without actually showing
 * what is it"): the Feeds page preview in Settings drew a pill that named the chosen top card. It now draws the card
 * itself, the same composables the Feeds page uses, with sample numbers. A tap plays the card's own tap animation;
 * it opens nothing.
 */
@Composable
fun TopCardPreview(filter: Filter, modifier: Modifier = Modifier) {
    TopCard.init(LocalContext.current)
    val what = when {
        filter.isStarred() -> "starred"
        filter == Filter.Unread -> "unread"
        else -> "stories"
    }
    when (TopCard.look) {
        TopCardLook.Numbers -> NumbersCard(
            count = SAMPLE_COUNT, what = what, busiest = SAMPLE_FOLDER, busiestCount = SAMPLE_FOLDER_COUNT,
            modifier = modifier.padding(horizontal = 16.dp, vertical = 4.dp), onClick = {},
        )
        TopCardLook.Greeting -> HomeHero(
            filter = filter, count = SAMPLE_COUNT, groupCount = 5, feedCount = 21, topGroup = SAMPLE_FOLDER,
            topShare = SAMPLE_FOLDER_COUNT / SAMPLE_COUNT.toFloat(), updatedAt = null, hasFeeds = true, loading = false,
            cameOutToday = -1, oldestDays = null, topFeed = null, syncing = false, online = true, onRetry = {},
            accountSignsIn = false, onSignIn = {}, onClick = {}, onAddFeed = {}, modifier = modifier,
        )
        // The card fills whatever height it is given (on the Feeds page the list gives it none to fill); here it keeps its own.
        else -> FeedsBanner(modifier = modifier.height(IntrinsicSize.Min), filter = filter, desc = "$SAMPLE_COUNT $what")
    }
}

private const val SAMPLE_COUNT = 128
private const val SAMPLE_FOLDER = "Science"
private const val SAMPLE_FOLDER_COUNT = 41
