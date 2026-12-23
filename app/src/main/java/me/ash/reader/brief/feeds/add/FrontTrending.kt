package me.ash.reader.brief.feeds.add

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Lede (owner, 8 Dec): Trending on the Front page (it was a tab in Discover). Closed, it is one line with
 * the story most sites are covering; the arrow opens the list, with Today | This week. Stories open in the app through [onOpen]. A story that none of
 * [myFeeds] (FollowKey of the feeds on the Front page) carried is marked. Mock-up B on the 8 Dec canvas.
 */
@Composable
fun FrontTrending(myFeeds: Set<String>, onOpen: (Trend) -> Unit) {
    val context = LocalContext.current
    AddFeedsPrefs.init(context)
    if (!AddFeedsPrefs.frontTrending) return // Advanced settings
    var week by rememberSaveable { mutableStateOf(false) }
    var open by rememberSaveable { mutableStateOf(false) }
    var shown by rememberSaveable { mutableIntStateOf(5) }
    val all = rememberTrending(if (week) 24 * 7 else 24)?.filter { it.sources > 1 }?.distinctBy { it.item.link } ?: return
    if (all.isEmpty() && !open) return // nothing several sites share yet: no strip
    val colours = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.heightIn(min = 52.dp).padding(start = 20.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Outlined.TrendingUp, null, tint = colours.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                val top = all.firstOrNull()
                Text(if (open || top == null) "TRENDING" else "TRENDING · ${top.sources} SITES", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = colours.primary)
                if (!open && top != null) Text(top.item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (open) {
                Word("Today", !week) { week = false; shown = 5 }
                Text("|", color = colours.outlineVariant, modifier = Modifier.padding(horizontal = 8.dp))
                Word("This week", week) { week = true; shown = 5 }
            }
            Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = if (open) "Close Trending" else "Open Trending", tint = colours.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp).size(20.dp))
        }
        if (open) {
            if (all.isEmpty()) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_nothing_several_sites_are_covering_in), style = MaterialTheme.typography.bodySmall, color = colours.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            all.take(shown).forEachIndexed { i, t ->
                Row(Modifier.fillMaxWidth().clickable { onOpen(t) }.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text("${i + 1}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colours.primary, modifier = Modifier.width(26.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val mine = FollowKey.isFollowed(t.sourceUrl, myFeeds)
                        Text("${t.sources} sites · ${t.source}" + if (mine || myFeeds.isEmpty()) "" else " · not in your feeds", style = MaterialTheme.typography.labelSmall, color = colours.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (all.size > shown) Text("Show ${all.size - shown} more", style = MaterialTheme.typography.labelLarge, color = colours.primary,
                modifier = Modifier.clickable { shown = all.size }.padding(start = 46.dp, end = 20.dp, top = 6.dp, bottom = 10.dp))
        }
        HorizontalDivider(color = colours.outlineVariant.copy(alpha = 0.6f))
    }
}

@Composable
private fun Word(text: String, on: Boolean, onClick: () -> Unit) {
    Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
        color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.clickable(onClick = onClick).padding(vertical = 12.dp))
}
