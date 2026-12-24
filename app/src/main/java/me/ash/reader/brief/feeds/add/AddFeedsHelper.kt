package me.ash.reader.brief.feeds.add

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.Group
import me.ash.reader.brief.ui.groupShape
import me.ash.reader.brief.backup.ledePrefs
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.CircleShape
import me.ash.reader.brief.ui.BriefCircularProgress

/*
 * Lede (owner, 9 Dec): the Add feeds search helper. Tapping the box used to fold everything below it
 * away and leave the space above the keyboard empty; now it shows what you can do there: follow the
 * link you copied, your recent searches, and the kinds of thing you can type.
 */

/** Lede: up to five recent Add feeds searches, newest first (kept on this phone only). */
object AddFeedsRecent {
    private const val PREFS = "lede_add_recent"
    private const val KEY = "recent"
    private const val MAX = 5
    val items = mutableStateListOf<String>()
    private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        loaded = true
        val saved = context.ledePrefs(PREFS).getString(KEY, "").orEmpty()
        items.clear()
        items.addAll(saved.split('\n').filter { it.isNotBlank() }.take(MAX))
    }

    fun add(context: Context, text: String) {
        val t = text.trim().replace('\n', ' ')
        if (t.isEmpty()) return
        init(context)
        items.removeAll { it.equals(t, ignoreCase = true) }
        items.add(0, t)
        while (items.size > MAX) items.removeAt(items.lastIndex)
        save(context)
    }

    fun clear(context: Context) {
        items.clear()
        save(context)
    }

    private fun save(context: Context) {
        context.ledePrefs(PREFS).edit().putString(KEY, items.joinToString("\n")).apply()
    }
}

/**
 * Whether the clipboard holds text or a link. Only its description is read (never the clip), so
 * Android doesn't show its "pasted" notice.
 */
private fun clipboardHasText(context: Context): Boolean {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
    val d = runCatching { clipboard.primaryClipDescription }.getOrNull() ?: return false
    return d.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) || d.hasMimeType(ClipDescription.MIMETYPE_TEXT_URILIST) ||
        d.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)
}

/** What "You can type" offers: the label, and what it puts in the box ("" just keeps the box focused). */
private val examples = listOf(
    "a site name" to "",
    "a link" to "https://",
    "r/subreddit" to "r/",
    "@channel" to "@", // as the YouTube button's prefix
    "a podcast" to "https://podcasts.apple.com/", // as the Podcasts button's prefix
    "a topic" to "",
)

/**
 * The helper column under a focused, empty box: [onPasteFollow] pastes the copied link and follows it;
 * [onFill] puts text in the box and keeps it focused.
 */
@Composable
fun SearchHelper(
    onPasteFollow: () -> Unit,
    onFill: (String) -> Unit,
    onTopic: (FeedCatalogue.Category) -> Unit = {}, // Lede (owner, 9 Dec): Popular topics open the topic's page
    onFollow: (FeedCatalogue.Entry) -> Unit = {}, // Lede (owner, 9 Dec): Most followed sites
    onOptions: (String) -> Unit = {},
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { AddFeedsRecent.init(context) }
    var hasClip by remember { mutableStateOf(clipboardHasText(context)) }
    LaunchedEffect(Unit) { hasClip = clipboardHasText(context) }
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        if (hasClip) {
            HelperLabel("LINK YOU COPIED")
            Surface(
                shape = groupShape(0, 1),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Outlined.ContentPaste, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp)) }
                    Text(
                        "Paste the link you copied",
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                    )
                    TextButton(onClick = onPasteFollow) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_paste_follow), fontWeight = FontWeight.SemiBold) }
                }
            }
        }
        val recent = AddFeedsRecent.items
        if (recent.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HelperLabel("RECENT", Modifier.weight(1f))
                TextButton(onClick = { AddFeedsRecent.clear(context) }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_clear), style = MaterialTheme.typography.labelLarge) }
            }
            Column(verticalArrangement = Arrangement.spacedBy(Group.Gap)) {
                recent.forEachIndexed { i, text ->
                    Surface(
                        shape = groupShape(i, recent.size),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().clip(groupShape(i, recent.size)).clickable { onFill(text) },
                    ) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.History, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(text, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        HelperLabel("YOU CAN TYPE")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            examples.forEach { (label, fill) ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onFill(fill) },
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                }
            }
        }
        PopularBelow(onTopic, onFollow, onOptions)
        Spacer(Modifier.height(8.dp))
    }
}

/**
 * Lede (owner, 9 Dec, option B of the mockup): under the helper, Popular topics (the Explore topics'
 * own list, in its order) and Most followed sites (Lede's hand-picked Popular list, in its order,
 * leaving out sites already followed), so the space above the keyboard always has something to tap.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
internal fun PopularBelow(onTopic: (FeedCatalogue.Category) -> Unit, onFollow: (FeedCatalogue.Entry) -> Unit, onOptions: (String) -> Unit) {
    val context = LocalContext.current
    val topics = remember { ExploreTrending.order(context).take(8) }
    if (topics.isNotEmpty()) {
        HelperLabel("POPULAR TOPICS")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            topics.forEach { c ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onTopic(c) },
                ) {
                    Text(
                        androidx.compose.ui.res.stringResource(c.title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
    val followed = LocalFollowed.current
    val following = LocalFollowing.current
    val sites = remember(followed) { FeedCatalogue.popular(context).filter { !FollowKey.isFollowed(it.url, followed) }.take(5) }
    if (sites.isNotEmpty()) {
        HelperLabel("MOST FOLLOWED SITES")
        Column(verticalArrangement = Arrangement.spacedBy(Group.Gap)) {
            sites.forEachIndexed { i, e ->
                val busy = e.url in following
                Surface(
                    shape = groupShape(i, sites.size),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().clip(groupShape(i, sites.size))
                        .combinedClickable(enabled = !busy, onLongClick = { onOptions(e.url) }, onClick = { onFollow(e) }),
                ) {
                    Row(Modifier.padding(start = 12.dp, end = 10.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(e.title.take(1).uppercase(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(e.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                androidx.compose.ui.res.stringResource(e.category.title) + " · " + e.shortUrl.substringBefore('/'),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(40.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                if (busy) BriefCircularProgress(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                else Icon(Icons.Outlined.Add, contentDescription = "Follow ${e.title}", tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HelperLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 4.dp, top = 14.dp, bottom = 8.dp),
    )
}
