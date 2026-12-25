package me.ash.reader.brief.feeds.add

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.discover.Communities
import me.ash.reader.brief.discover.RedditKey
import me.ash.reader.brief.discover.RedditKeyDialog
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.ui.ext.openURL

/*
 * Lede (owner, 24 Dec: "go ahead and build the communities tab", as the approved mock-up): the pieces of the
 * Communities tab, which took the Reddit tab's place in Add feeds (see discover/CommunityProviders.kt for why).
 */

/** Which source's results show: All, or one of the keyless sources (and Reddit, for someone who has a key). */
@Composable
internal fun CommunityChips(chosen: String?, onPick: (String?) -> Unit) {
    val names = listOf<String?>(null) + Communities.sources + if (RedditKey.configured) listOf(Communities.REDDIT) else emptyList()
    Row(Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEach { name ->
            FilterChip(selected = chosen == name, onClick = { onPick(name) }, label = { Text(name ?: "All") }, shape = AddLook.r(50))
        }
    }
}

/** Before anything is typed: a few busy places from each source, then the way into Reddit itself. */
@Composable
internal fun CommunitiesHome(a: AddFeedsActions) {
    ResultsTitle("Places to start")
    // Lede (owner, 26 Dec, mock-up): the View button shows them as cards with their newest posts; as rows again while picking several.
    Communities.starters.forEach { SourceItem(it, a, card = AddFeedsPrefs.communityCards && !AddSelect.on) }
    BrowseRedditRow()
}

/**
 * Reddit, opened inside Lede in the phone's browser tab: its posts stay there (they cannot become stories without a
 * key). Holding the row opens the app key dialog, for someone who does have a key (hidden options open on a hold).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BrowseRedditRow() {
    val context = LocalContext.current
    var keyOpen by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Surface(
            shape = AddLook.r(16), color = Color.Transparent, border = BorderStroke(1.dp, scheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().clip(AddLook.r(16)).combinedClickable(
                onClickLabel = "Open Reddit", onLongClickLabel = "Add a Reddit app key",
                onLongClick = { keyOpen = true },
                onClick = { context.openURL("https://www.reddit.com/", OpenLinkPreference.CustomTabs) },
            ),
        ) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(addIcon("brand_reddit"), null, Modifier.size(28.dp), tint = if (AddLook.paper) scheme.onSurface else Color(0xFFFF4500))
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_browse_reddit), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_opens_reddit_com_inside_lede_posts), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, Modifier.size(20.dp), tint = scheme.onSurfaceVariant)
            }
        }
        Box(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text(
                if (RedditKey.configured) "Your Reddit app key is in use. Hold Browse Reddit to change it."
                else "Have a Reddit app key? Hold Browse Reddit to add it.",
                style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    if (keyOpen) RedditKeyDialog { keyOpen = false }
}
