package me.ash.reader.brief.feeds.add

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

/**
 * Lede (owner, 6 Dec, after NewsBlur's Web Feed): follow any website, even one without RSS. Lede reads
 * the page on the phone, shows the stories it found, and follows the page as a feed.
 */
@Composable
fun WebFeedPane(a: AddFeedsActions) {
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var which by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf<Pair<String, List<Pair<String, String>>>?>(null) }
    var note by remember { mutableStateOf<String?>(null) }

    fun analyze() {
        if (url.isBlank() || working) return
        working = true; note = null; found = null
        val address = WebFeed.addressOf(url, which)
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(WebFeed.pageOf(address)).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 12_000; readTimeout = 20_000; instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36")
                    }
                    try {
                        if (conn.responseCode !in 200..299) error("The site answered ${conn.responseCode}")
                        val html = conn.inputStream.bufferedReader().use { it.readText() }
                        val feed = WebFeed.build(address, html)
                        feed.title to feed.entries.map { it.title to it.link }
                    } finally { conn.disconnect() }
                }
            }
            working = false
            result.onSuccess { if (it.second.isEmpty()) note = "No list of stories found there. Try the page that lists them (News, Blog), or say which stories below." else found = it }
            result.onFailure { note = it.message ?: "Couldn't read that page" }
        }
    }

    Text("Follow any website", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 14.dp))
    Text(
        "Make a feed from a page without RSS. Lede reads the page on your phone, finds its stories and checks it for new ones at every refresh.",
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
    )
    OutlinedTextField(
        value = url, onValueChange = { url = it; found = null },
        placeholder = { Text("Web page address") }, singleLine = true, shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
    )
    OutlinedTextField(
        value = which, onValueChange = { which = it; found = null },
        placeholder = { Text("Which stories? (optional: words in their links or titles)") }, singleLine = true, shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        FilledTonalButton(onClick = { analyze() }, enabled = url.isNotBlank() && !working) { Text(if (working) "Reading the page…" else "Find stories") }
    }
    if (working) me.ash.reader.brief.ui.BriefLinearProgress(Modifier.fillMaxWidth().padding(vertical = 12.dp))
    note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 10.dp)) }
    // Lede (owner, 8 Dec, from the RSS toolbox): when Lede can't find the stories, RSS-Bridge often
    // knows the site (it has bridges for hundreds of them); its "detect" link turns into the feed.
    if (note != null && url.isNotBlank()) {
        val bridge = "https://rss-bridge.org/bridge01/?action=detect&format=Atom&url=" + java.net.URLEncoder.encode(url.trim().let { if (it.startsWith("http")) it else "https://$it" }, "UTF-8")
        androidx.compose.material3.OutlinedButton(onClick = { a.follow(bridge, url.trim()) }, modifier = Modifier.fillMaxWidth()) { Text("Try RSS-Bridge instead") }
        Text("RSS-Bridge is a free service that makes feeds for sites without them. It works only for the sites it knows.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 6.dp))
    }
    found?.let { (title, stories) ->
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text("${stories.size} stories found. The newest few:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.padding(vertical = 6.dp)) {
            stories.take(6).forEachIndexed { i, (t, _) ->
                if (i > 0) HorizontalDivider()
                Text(t, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 8.dp))
            }
        }
        Button(onClick = { a.follow(WebFeed.addressOf(url, which), title) }, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("Follow this page") }
        Text("Wrong stories? Add words that their links share (like news/2026) above and find again.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 10.dp))
    }
}
