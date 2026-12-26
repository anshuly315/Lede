package me.ash.reader.brief.feeds.add

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.brief.discover.Communities
import me.ash.reader.brief.discover.RedditKey
import me.ash.reader.brief.discover.RedditKeyDialog
import me.ash.reader.brief.discover.Redlisten
import me.ash.reader.brief.discover.RedlistenKeyDialog
import me.ash.reader.brief.discover.redlistenCount
import me.ash.reader.brief.ui.LedeFilterChip
import me.ash.reader.brief.ui.ledeButtonShape
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.ui.ext.openURL

/*
 * Lede (owner, 24 Dec: "go ahead and build the communities tab", as the approved mock-up): the pieces of the
 * Communities tab, which took the Reddit tab's place in Add feeds (see discover/CommunityProviders.kt for why).
 */

/** Which source shows: All, or one of them. Lede (owner, 26 Dec): over the places to start too, and Reddit for everyone. */
@Composable
internal fun CommunityChips(chosen: String?, onPick: (String?) -> Unit) {
    val names = listOf<String?>(null, Communities.REDDIT) + Communities.sources
    Row(Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEach { name ->
            LedeFilterChip(selected = chosen == name, onClick = { onPick(name) }, label = { Text(name ?: "All") }) // the app's own chip: in E-ink the chosen one could hardly be told
        }
    }
}

/** Before anything is typed: a few busy places from each source ([source]: only from that one), then the way into Reddit itself. */
@Composable
internal fun CommunitiesHome(a: AddFeedsActions, source: String?) {
    ResultsTitle("Places to start")
    // Lede (owner, 26 Dec, mock-up): the View button shows them as cards with their newest posts; as rows again while picking several.
    Communities.starters.filter { source == null || Communities.sourceOf(it) == source }.forEach { SourceItem(it, a, card = AddFeedsPrefs.communityCards && !AddSelect.on) }
    if (source == null) BrowseRedditRow()
}

/**
 * Lede (owner, 26 Dec: "use both services together"): Reddit chosen and nothing typed: how a subreddit is added, and what a
 * free key is for. The well-known subreddits follow (SourceTab lists them, as it does for the other kinds).
 */
@Composable
internal fun RedditHome() {
    val context = LocalContext.current
    Redlisten.init(context)
    var keyOpen by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val now = System.currentTimeMillis()
    Text(stringResource(R.string.lede_t_reddit_type_a_name), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface, modifier = Modifier.padding(top = 14.dp))
    if (!RedditKey.configured) Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (Redlisten.hasKey) redlistenCount(now) else stringResource(R.string.lede_t_reddit_busy_needs_key),
            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        if (!Redlisten.hasKey || Redlisten.turnedDown) TextButton(onClick = { keyOpen = true }, shape = ledeButtonShape()) {
            Text(stringResource(if (Redlisten.hasKey) R.string.lede_t_reddit_change_key else R.string.lede_t_reddit_add_free_key))
        }
    }
    BrowseRedditRow()
    if (keyOpen) RedlistenKeyDialog { keyOpen = false }
}

/** Lede (owner, 26 Dec): what Reddit's own list has for [term], for someone with a free key: asked for only on a tap, as it uses a check. */
@Composable
internal fun AllOfReddit(term: String, shown: Set<String>, a: AddFeedsActions) {
    val context = LocalContext.current
    Redlisten.init(context)
    if (RedditKey.configured || !Redlisten.ready(System.currentTimeMillis())) return
    var asked by remember(term) { mutableStateOf(false) }
    var found by remember(term) { mutableStateOf<SourceDirectory.Found?>(null) }
    if (!asked) {
        TextButton(onClick = { asked = true }, shape = ledeButtonShape()) { Text(stringResource(R.string.lede_t_reddit_search_all)) }
        return
    }
    LaunchedEffect(term) { found = SourceDirectory.allOfReddit(context, term) }
    val got = found ?: return LoadingRows()
    val more = got.list.filter { it.url.lowercase() !in shown }
    ResultsTitle("From all of Reddit")
    if (more.isEmpty()) Text(got.problem ?: "Nothing more there for that.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
    more.forEach { SourceItem(it, a, card = false) }
}

/**
 * Reddit itself, opened inside Lede in the phone's browser tab: what is read there stays there. Holding the row opens the box for
 * a Reddit app key, for someone who has one (hidden options open on a hold); it is on the Reddit page too.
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
    }
    if (keyOpen) RedditKeyDialog { keyOpen = false }
}
