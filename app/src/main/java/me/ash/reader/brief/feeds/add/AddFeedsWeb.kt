package me.ash.reader.brief.feeds.add

import me.ash.reader.brief.ui.plainMessage
import androidx.compose.foundation.clickable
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
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ash.reader.brief.feeds.WebFeed
import me.ash.reader.brief.feeds.WebSitemap
import android.text.format.DateUtils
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
import me.ash.reader.brief.net.LedeHttp
import me.ash.reader.brief.ui.BriefLinearProgress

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
    var found by remember { mutableStateOf<Pair<String, List<Pair<String, String>>>?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    // Lede (19 Dec, step 8): leave-out words, the site's sitemap, and picking the list by hand.
    var leave by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") } // Lede (audit, 24 Dec, LIFE-02): kept when Android closes the app in the background
    var leftOut by remember { mutableStateOf(0) }
    var sitemap by remember { mutableStateOf<WebSitemap.Result?>(null) }
    var lookingForSitemap by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var groups by remember { mutableStateOf<List<WebFeed.Group>?>(null) }
    var picked by remember { mutableStateOf<WebFeed.Group?>(null) } // shown by name, not as its CSS selector

    fun analyze() {
        if (url.isBlank() || working) return
        working = true; note = null; found = null; html = null; leftOut = 0; picking = false; groups = null
        val leaveWords = WebFeed.words(leave)
        val address = WebFeed.addressOf(url, which, leaveWords)
        if (which.isBlank()) { // the sitemap is looked for alongside the page
            sitemap = null; lookingForSitemap = true
            scope.launch { sitemap = WebSitemap.find(url.trim(), leaveWords); lookingForSitemap = false }
        }
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(WebFeed.pageOf(address)).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 12_000; readTimeout = 20_000; instanceFollowRedirects = true
                        setRequestProperty("User-Agent", LedeHttp.BROWSER)
                    }
                    try {
                        if (conn.responseCode !in 200..299) error("The site answered ${conn.responseCode}")
                        val text = conn.inputStream.bufferedReader().use { it.readText() }
                        html = text
                        val feed = WebFeed.build(address, text)
                        if (leaveWords.isNotEmpty()) leftOut = (WebFeed.build(WebFeed.addressOf(url, which), text).entries.size - feed.entries.size).coerceAtLeast(0)
                        feed.title to feed.entries.map { it.title to it.link }
                    } finally { conn.disconnect() }
                }
            }
            working = false
            result.onSuccess { if (it.second.isEmpty()) note = "No list of stories found there. Try the page that lists them (News, Blog), or say which stories below." else found = it }
            result.onFailure { note = it.plainMessage("Couldn't read that page") }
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

    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_follow_any_website), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 14.dp))
    Text(
        "Make a feed from a page without RSS. Lede reads the page on your phone, finds its stories and checks it for new ones at every refresh.",
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
    )
    OutlinedTextField(
        value = url, onValueChange = { url = it; found = null },
        placeholder = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_web_page_address)) }, singleLine = true, shape = AddLook.r(14),
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
    )
    val chosen = picked?.takeIf { it.selector == which }
    if (chosen != null) Surface(shape = AddLook.r(14), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("The list you picked (${chosen.size} links)", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.weight(1f))
            TextButton(onClick = { which = ""; picked = null; found = null }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_clear)) }
        }
    } else OutlinedTextField(
        value = which, onValueChange = { which = it; found = null },
        placeholder = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_which_stories_optional_words_in_their)) }, singleLine = true, shape = AddLook.r(14),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
    OutlinedTextField( // Lede (19 Dec, step 8)
        value = leave, onValueChange = { leave = it; found = null },
        placeholder = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_leave_out_stories_with_words_comma)) }, singleLine = true, shape = AddLook.r(14),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        FilledTonalButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { analyze() }, enabled = url.isNotBlank() && !working) { Text(if (working) "Reading the page…" else "Find stories") }
    }
    // Lede (owner, 8 Dec): or just watch the page and be told when it changes (a notice board, a results page).
    if (url.isNotBlank()) OutlinedButton(shape = me.ash.reader.brief.ui.ledeButtonShape(),
        onClick = { a.follow(WebFeed.addressOf(url.trim().let { if (it.startsWith("http")) it else "https://$it" }, WebFeed.WATCH), "Watching: " + url.trim().removePrefix("https://").removePrefix("http://").substringBefore('/')) },
        modifier = Modifier.padding(top = 8.dp),
    ) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_watch_this_page_for_changes)) }
    if (working) BriefLinearProgress(Modifier.fillMaxWidth().padding(vertical = 12.dp))
    SitemapCard(sitemap, lookingForSitemap, a, WebFeed.words(leave))
    note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 10.dp)) }
    // Lede (owner, 8 Dec, from the RSS toolbox): when Lede can't find the stories, RSS-Bridge often
    // knows the site (it has bridges for hundreds of them); its "detect" link turns into the feed.
    if (note != null && found == null) AiButton()
    if (note != null && url.isNotBlank()) {
        val bridge = OwnServices.bridgeDetect(url) // Lede (19 Dec, step 2): the owner's own RSS-Bridge when set
        val own = OwnServices.get(OwnServices.Kind.RssBridge)
        OutlinedButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { a.follow(bridge, url.trim()) }, modifier = Modifier.fillMaxWidth()) {
            Text(if (own != null) "Try RSS-Bridge (" + own.removePrefix("https://").removePrefix("http://") + ")" else "Try RSS-Bridge instead")
        }
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_rss_bridge_is_a_free_service), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 6.dp))
    }
    found?.let { (title, stories) ->
        // Lede (owner, 8 Dec): untick the ones that aren't stories; Lede then keeps only links like the ticked ones.
        val shownStories = stories.take(8)
        var off by remember(stories) { mutableStateOf(setOf<Int>()) }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text("${stories.size} stories found" + (if (leftOut > 0) " · $leftOut left out (" + WebFeed.words(leave).joinToString(", ") + ")" else "") + ". Untick any that aren't stories:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.padding(vertical = 6.dp)) {
            shownStories.forEachIndexed { i, (t, _) ->
                if (i > 0) HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(checked = i !in off, onCheckedChange = { on -> off = if (on) off - i else off + i })
                    Text(t, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 8.dp))
                }
            }
        }
        val keep = if (off.isEmpty()) which else WebFeed.hintFrom(shownStories.filterIndexed { i, _ -> i !in off }.map { it.second }, shownStories.filterIndexed { i, _ -> i in off }.map { it.second }) ?: which
        if (off.isNotEmpty() && keep.isNotBlank() && keep != which) Text("Keeping links with \"$keep\" in them.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
        Button(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { a.follow(WebFeed.addressOf(url, keep, WebFeed.words(leave)), title) }, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_follow_this_page)) }
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_wrong_stories_add_words_that_their) + (if (aiReady) ", or let the AI pick them." else "."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 10.dp))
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
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_looking_for_the_site_s_sitemap), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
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
                ) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_follow_the_sitemap)) }
            }
        }
        WebSitemap.Result.Blocked -> Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_this_site_has_a_sitemap_but), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
        else -> Unit
    }
}

/** Lede (19 Dec, step 8): the groups of similar links on a page, to choose the stories from. */
@Composable
private fun ListPicker(groups: List<WebFeed.Group>?, onPick: (WebFeed.Group) -> Unit) {
    Surface(shape = AddLook.r(16), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_which_list_are_the_stories), style = MaterialTheme.typography.titleSmall)
            when {
                groups == null -> BriefLinearProgress(Modifier.fillMaxWidth().padding(vertical = 10.dp))
                groups.isEmpty() -> Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_no_groups_of_similar_links_on), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                else -> groups.forEachIndexed { i, g ->
                    if (i > 0) HorizontalDivider()
                    Row(Modifier.fillMaxWidth().clickable { onPick(g) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = false, onClick = { onPick(g) })
                        Column(Modifier.padding(start = 4.dp)) {
                            Text("${g.size} links", style = MaterialTheme.typography.bodyMedium)
                            Text(g.samples.joinToString(" · ") { "\"$it\"" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
