package me.ash.reader.brief.feeds.add

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Rect
import me.ash.reader.R
import me.ash.reader.brief.feeds.NoticePage
import me.ash.reader.brief.feeds.PageStories
import me.ash.reader.brief.motion.FollowMorphButton
import me.ash.reader.ui.component.base.RYDialog
import me.ash.reader.brief.feeds.WebPages
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.res.stringResource
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.delay
import me.ash.reader.brief.ui.plainMessage
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ash.reader.brief.feeds.WebFeed
import me.ash.reader.brief.feeds.WebSitemap
import android.text.format.DateUtils
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import java.net.URI
import me.ash.reader.brief.discover.OwnServices
import me.ash.reader.brief.ui.BriefLinearProgress
import me.ash.reader.brief.ui.LedeFilterChip

/**
 * Lede (owner, 6 Dec, after NewsBlur's Web Feed): follow any website, even one without RSS. Lede reads
 * the page on the phone, shows the stories it found, and follows the page as a feed.
 */
@Composable
fun WebFeedPane(a: AddFeedsActions, seed: String? = null) { // Lede (12 Dec): [seed]: a site the Add box found no feed on
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var url by remember(seed) { mutableStateOf(seed.orEmpty()) }
    var html by remember { mutableStateOf<String?>(null) } // Lede (12 Dec): the page as last read, for the AI
    var asking by remember { mutableStateOf(false) }
    val aiReady = remember { WebFeedAi.ready(context) }
    var which by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") } // Lede (audit, 24 Dec, LIFE-02): kept when Android closes the app in the background
    var working by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf<WebPages.Look?>(null) }
    val density = LocalDensity.current
    val ask = rememberNotifyAsk()
    val answer = remember { BringIntoViewRequester() } // Lede (25 Dec): the answer came in under the screen's edge, unseen
    var note by remember { mutableStateOf<String?>(null) }
    var elsewhere by remember { mutableStateOf(emptyList<Pair<String, String>>()) } // Lede (owner, 25 Dec): the site's own pages of notices, news, results
    // Lede (19 Dec, step 8): leave-out words, the site's sitemap, and picking the list by hand.
    var leave by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") } // Lede (audit, 24 Dec, LIFE-02): kept when Android closes the app in the background
    var leftOut by remember { mutableStateOf(0) }
    var sitemap by remember { mutableStateOf<WebSitemap.Result?>(null) }
    var lookingForSitemap by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var groups by remember { mutableStateOf<List<WebFeed.Group>?>(null) }
    var picked by remember { mutableStateOf<WebFeed.Group?>(null) } // shown by name, not as its CSS selector

    /** [asBrowser]: read it as a browser shows it at once, for a page whose plain form holds the wrong list or half of it. */
    fun analyze(asBrowser: Boolean = false) {
        if (url.isBlank() || working) return
        working = true; note = null; found = null; html = null; leftOut = 0; picking = false; groups = null; elsewhere = emptyList()
        val leaveWords = WebFeed.words(leave)
        val address = WebFeed.addressOf(url, which, leaveWords).let { if (asBrowser) WebFeed.asLive(it) else it }
        if (which.isBlank()) { // the sitemap is looked for alongside the page
            sitemap = null; lookingForSitemap = true
            scope.launch { sitemap = WebSitemap.find(url.trim(), leaveWords); lookingForSitemap = false }
        }
        scope.launch {
            // Lede (owner, 25 Dec): read the way the refreshes will read it (WebPages), in the hidden browser when it must be.
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val helper = EntryPointAccessors.fromApplication(context.applicationContext, FeedPreviewDependencies::class.java).rssHelper()
                    helper.lookAtPage(address).also { look ->
                        elsewhere = WebPages.elsewhere(look)
                        if (leaveWords.isNotEmpty()) leftOut = (WebFeed.build(WebFeed.addressOf(url, which), look.html).entries.size - look.feed.entries.size).coerceAtLeast(0)
                    }
                }
            }
            working = false
            result.onSuccess { look ->
                html = look.html
                if (look.feed.entries.isEmpty()) note = context.getString(R.string.lede_t_web_no_list) else found = look
            }
            result.onFailure { note = it.plainMessage("Couldn't read that page") }
            delay(120) // the answer is on the page before the page moves to it
            runCatching { answer.bringIntoView(Rect(0f, 0f, 1f, with(density) { 440.dp.toPx() })) } // its first stories too, not only its name
        }
    }

    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(seed) { if (!seed.isNullOrBlank()) { keyboard?.hide(); analyze() } }

    /** Lede (owner, 12 Dec): the AI picks which group of links on the page are the stories. */
    fun askAi() {
        val page = html ?: return
        if (asking) return
        asking = true
        val pageUrl = WebFeed.pageOf(WebFeed.addressOf(url))
        scope.launch {
            val pick = WebFeedAi.pickStories(context, pageUrl, page)
            asking = false
            if (pick == null) note = "The AI couldn't find a list of stories on this page either."
            else { which = pick; analyze() }
        }
    }
    @Composable
    fun AiButton() {
        if (aiReady && html != null) OutlinedButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { askAi() }, enabled = !asking && !working, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Text(if (asking) "Asking the AI…" else "Let AI find the stories")
        }
        // Lede (19 Dec, step 8): or pick the list yourself, from the groups of similar links on the page.
        val page = html
        if (page != null) {
            // Lede (owner, 25 Dec): notice boards that fill themselves in after opening ("Show 10, 25, 50").
            if (found?.address?.let(WebFeed::isLive) != true) OutlinedButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { analyze(asBrowser = true) }, enabled = !working, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Text(stringResource(R.string.lede_t_web_read_as_browser))
            }
            OutlinedButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { picking = !picking }, enabled = !working, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Text(if (picking) "Hide the lists" else "Pick the list yourself")
            }
            if (picking) {
                LaunchedEffect(page) {
                    groups = withContext(Dispatchers.Default) { runCatching { WebFeed.groups(WebFeed.pageOf(WebFeed.addressOf(url)), page) }.getOrDefault(emptyList()) }
                }
                ListPicker(groups) { g -> which = g.selector; picked = g; picking = false; analyze() }
            }
        }
    }

    Text(stringResource(R.string.lede_t_follow_any_website), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 14.dp))
    Text(
        "Make a feed from a page without RSS. Lede reads the page on your phone, finds its stories and checks it for new ones at every refresh.",
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
    )
    OutlinedTextField(
        value = url, onValueChange = { url = it; found = null },
        placeholder = { Text(stringResource(R.string.lede_t_web_page_address)) }, singleLine = true, shape = AddLook.r(14),
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
    )
    if (url == WebPages.EXAMPLE) Text(
        stringResource(R.string.lede_t_web_example), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
    )
    val chosen = picked?.takeIf { it.selector == which }
    if (chosen != null) Surface(shape = AddLook.r(14), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.lede_t_web_picked_n, chosen.size), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.weight(1f))
            TextButton(onClick = { which = ""; picked = null; found = null }) { Text(stringResource(R.string.lede_t_clear)) }
        }
    } else OutlinedTextField(
        value = which, onValueChange = { which = it; found = null },
        placeholder = { Text(stringResource(R.string.lede_t_which_stories_optional_words_in_their)) }, singleLine = true, shape = AddLook.r(14),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
    OutlinedTextField( // Lede (19 Dec, step 8)
        value = leave, onValueChange = { leave = it; found = null },
        placeholder = { Text(stringResource(R.string.lede_t_leave_out_stories_with_words_comma)) }, singleLine = true, shape = AddLook.r(14),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        FilledTonalButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { analyze() }, enabled = url.isNotBlank() && !working) { Text(if (working) "Reading the page…" else "Find stories") }
    }
    // Lede (owner, 8 Dec): or just watch the page and be told when it changes (a notice board, a results page).
    if (url.isNotBlank()) {
        val watched = WebFeed.addressOf(url, WebFeed.WATCH)
        val watching = a.isFollowed(watched)
        OutlinedButton(
            shape = me.ash.reader.brief.ui.ledeButtonShape(),
            // Lede (25 Dec): being told is what watching a page is for; it used to arrive silently.
            onClick = { ask { a.followPage(watched, "Watching: " + url.trim().removePrefix("https://").removePrefix("http://").substringBefore('/'), true) } },
            enabled = !watching && watched !in LocalFollowing.current,
            modifier = Modifier.padding(top = 8.dp),
        ) { Text(stringResource(if (watching) R.string.lede_t_web_watching else R.string.lede_t_watch_this_page_for_changes)) }
    }
    if (working) BriefLinearProgress(Modifier.fillMaxWidth().padding(vertical = 12.dp))
    SitemapCard(sitemap, lookingForSitemap, a, WebFeed.words(leave))
    note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.bringIntoViewRequester(answer).padding(vertical = 10.dp)) }
    // Lede (owner, 8 Dec, from the RSS toolbox): when Lede can't find the stories, RSS-Bridge often
    // knows the site (it has bridges for hundreds of them); its "detect" link turns into the feed.
    if (note != null && found == null) {
        OtherPages(elsewhere, working) { link -> url = link; which = ""; picked = null; analyze() }
        AiButton()
    }
    if (note != null && url.isNotBlank()) {
        val bridge = OwnServices.bridgeDetect(url) // Lede (19 Dec, step 2): the owner's own RSS-Bridge when set
        val own = OwnServices.get(OwnServices.Kind.RssBridge)
        OutlinedButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { a.follow(bridge, url.trim()) }, modifier = Modifier.fillMaxWidth()) {
            Text(if (own != null) "Try RSS-Bridge (" + own.removePrefix("https://").removePrefix("http://") + ")" else "Try RSS-Bridge instead")
        }
        Text(stringResource(R.string.lede_t_rss_bridge_is_a_free_service), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 6.dp))
    }
    found?.let { look ->
        val title = look.feed.title
        val stories = look.feed.entries
        // Lede (owner, 8 Dec): untick the ones that aren't stories; Lede then keeps only links like the ticked ones.
        val shownStories = stories.take(8)
        var off by remember(stories) { mutableStateOf(setOf<Int>()) }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.bringIntoViewRequester(answer))
        Text("${stories.size} stories found" + (if (leftOut > 0) " · $leftOut left out (" + WebFeed.words(leave).joinToString(", ") + ")" else "") + ". Untick any that aren't stories:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.padding(vertical = 6.dp)) {
            shownStories.forEachIndexed { i, story ->
                if (i > 0) HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(checked = i !in off, onCheckedChange = { on -> off = if (on) off - i else off + i })
                    Column(Modifier.padding(vertical = 8.dp)) {
                        Text(story.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        story.publishedDate?.let { d -> // only a day the page itself gives
                            Text(DateUtils.formatDateTime(context, d.time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_ABBREV_MONTH), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        OtherPages(elsewhere, working) { link -> url = link; which = ""; picked = null; analyze() }
        val keep = if (off.isEmpty()) which else WebFeed.hintFrom(shownStories.filterIndexed { i, _ -> i !in off }.map { it.link }, shownStories.filterIndexed { i, _ -> i in off }.map { it.link }) ?: which
        if (off.isNotEmpty() && keep.isNotBlank() && keep != which) Text("Keeping links with \"$keep\" in them.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
        val live = WebFeed.isLive(look.address)
        if (live) Text(stringResource(R.string.lede_t_web_live_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
        val address = WebFeed.addressOf(url, keep, WebFeed.words(leave)).let { if (live) WebFeed.asLive(it) else it }
        val followed = a.isFollowed(address)
        // Lede (owner, 25 Dec): on by itself for a list of notices, off for a site's stories, of which there are many a day.
        var tell by androidx.compose.runtime.saveable.rememberSaveable(look.address) { mutableStateOf(NoticePage.areNotices(stories)) }
        var confirm by remember { mutableStateOf(false) }
        RYDialog(
            visible = confirm,
            onDismissRequest = { confirm = false },
            title = { Text("Unfollow $title?") },
            text = { Text(stringResource(R.string.lede_t_its_articles_are_removed_from_lede)) },
            confirmButton = { TextButton(onClick = { confirm = false; a.unfollow(address) }) { Text(stringResource(R.string.lede_t_unfollow)) } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(android.R.string.cancel)) } },
        )
        if (!followed) TellMeRow(tell, rememberMayNotify()) { tell = it }
        FollowMorphButton(
            followed = followed,
            busy = address in LocalFollowing.current,
            onFollow = { if (tell) ask { a.followPage(address, title, true) } else a.followPage(address, title, false) },
            onFollowedClick = { confirm = true },
            modifier = Modifier.padding(vertical = 6.dp),
            label = stringResource(R.string.lede_t_follow_this_page),
        )
        Text(stringResource(R.string.lede_t_wrong_stories_add_words_that_their) + (if (aiReady) ", or let the AI pick them." else "."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 10.dp))
        AiButton()
    }
}

/**
 * Lede (19 Dec, discovery step 8): the site's own list of stories for search engines, offered as a feed when
 * it has one (a news sitemap has titles, dates and pictures).
 */
@Composable
private fun SitemapCard(result: WebSitemap.Result?, looking: Boolean, a: AddFeedsActions, leaveOut: List<String>) {
    if (looking) {
        Text(stringResource(R.string.lede_t_looking_for_the_site_s_sitemap), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
        return
    }
    when (result) {
        is WebSitemap.Result.Found -> Surface(shape = AddLook.r(16), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Column(Modifier.padding(14.dp)) {
                Text(if (result.news) "This site lists its news for search engines" else "This site lists its pages for search engines", style = MaterialTheme.typography.titleSmall)
                val newest = result.stories.firstOrNull()?.publishedDate
                Text(
                    result.address.substringAfterLast('/') + " · ${result.stories.size} stories" + (if (result.news) " with titles and dates" else ", titles made from their addresses") +
                        (newest?.let { " · newest " + DateUtils.getRelativeTimeSpanString(it.time).toString().lowercase() } ?: ""),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp),
                )
                result.stories.take(3).forEach { e ->
                    HorizontalDivider(Modifier.padding(vertical = 6.dp))
                    Text(e.title.orEmpty(), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    shape = me.ash.reader.brief.ui.ledeButtonShape(),
                    onClick = { a.follow(WebFeed.addressOf(result.address, WebSitemap.HINT, leaveOut), (runCatching { URI(result.address).host.removePrefix("www.") }.getOrNull() ?: "Sitemap") + (if (result.news) " · news" else "")) },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                ) { Text(stringResource(R.string.lede_t_follow_the_sitemap)) }
            }
        }
        WebSitemap.Result.Blocked -> Text(stringResource(R.string.lede_t_this_site_has_a_sitemap_but), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
        else -> Unit
    }
}

/**
 * Lede (owner, 25 Dec): an institute's front page is mostly a menu, and what a reader wants to follow (its notices, its
 * results) is a page or two further on. Those are offered by name.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OtherPages(pages: List<Pair<String, String>>, working: Boolean, onPick: (String) -> Unit) {
    if (pages.isEmpty()) return
    Text(stringResource(R.string.lede_t_web_other_pages), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
        pages.forEach { (name, link) ->
            LedeFilterChip(selected = false, enabled = !working, onClick = { onPick(link) }, label = { Text(name) })
        }
    }
}

/** Lede (19 Dec, step 8): the groups of similar links on a page, to choose the stories from. */
@Composable
private fun ListPicker(groups: List<WebFeed.Group>?, onPick: (WebFeed.Group) -> Unit) {
    Surface(shape = AddLook.r(16), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(stringResource(R.string.lede_t_which_list_are_the_stories), style = MaterialTheme.typography.titleSmall)
            when {
                groups == null -> BriefLinearProgress(Modifier.fillMaxWidth().padding(vertical = 10.dp))
                groups.isEmpty() -> Text(stringResource(R.string.lede_t_no_groups_of_similar_links_on), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                else -> groups.forEachIndexed { i, g ->
                    if (i > 0) HorizontalDivider()
                    Row(Modifier.fillMaxWidth().clickable { onPick(g) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = false, onClick = null, modifier = Modifier.padding(horizontal = 12.dp))
                        Column(Modifier.padding(start = 4.dp)) {
                            Text(stringResource(when (g.kind) { PageStories.Kind.Links -> R.string.lede_t_web_links_n; PageStories.Kind.Rows -> R.string.lede_t_web_rows_n; PageStories.Kind.Blocks -> R.string.lede_t_web_entries_n }, g.size), style = MaterialTheme.typography.bodyMedium)
                            Text(g.samples.joinToString(" · ") { "\"$it\"" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
