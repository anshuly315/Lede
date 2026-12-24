package me.ash.reader.brief.readlater

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.ui.ext.openURL
import android.annotation.SuppressLint
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.net.URI
import me.ash.reader.R
import me.ash.reader.brief.app.hasInternet
import me.ash.reader.brief.motion.ledeToast
import me.ash.reader.brief.ui.Button
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.style.BriefStyle

/**
 * Lede (owner, 21 Dec, board 4 item 2): a saved page whose site refused the fetch has no text, so the reader was an
 * empty page (seen on the phone with a New York Times link). The reader now says why and offers the page itself.
 * The list opens such a page directly; this card is for every other way in (the Front page, Up next, a shortcut).
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReadLaterEntryPoint {
    fun readLater(): ReadLater
}

/**
 * Lede (owner, 21 Dec): on opening, the page is loaded again (in a hidden browser view if the site refuses
 * Lede's plain request, as Smart RSS does); when that works, [onFetched] reloads the story with its text.
 */
@Composable
fun LinkOnlyCard(articleWithFeed: ArticleWithFeed?, onFetched: () -> Unit = {}) {
    val a = articleWithFeed ?: return
    val linkOnly = ReadLater.isLinkOnly(a.feed, a.article)
    // Lede (21 Dec): a saved page that came back with almost no story (The Times of India gave its author's bio)
    // is quietly loaded again too; only a link-only page shows this card.
    val thin = !linkOnly && ReadLater.isSavedFeed(a.feed) &&
        androidx.compose.runtime.remember(a.article.id, a.article.rawDescription, a.article.fullContent) {
            // Lede (owner, 21 Dec, the NYT story on the phone): only words a reader would see count; a page frame's
            // hidden blocks (noscript, templates, display:none) made an empty story look long enough.
            val seen = ReadLater.seenLength(a.article.rawDescription)
            val full = a.article.fullContent?.let { ReadLater.seenLength(it) }
            Log.d("LedeSaved", "saved story text: ${seen} seen, ${org.jsoup.Jsoup.parse(a.article.rawDescription).text().length} in all, full article ${full ?: "none"}")
            seen < 500 && (full ?: 0) < 500
        }
    val forced = SavedReload.asked[a.article.id] ?: 0 // the full-article button asked for the page again
    if (!linkOnly && !thin && forced == 0) return
    val context = LocalContext.current
    var trying by androidx.compose.runtime.remember(a.article.id) { androidx.compose.runtime.mutableStateOf(true) }
    // Lede (owner, 21 Dec, as Smart RSS does): the page can be opened inside Lede to pass the site's own check (or to
    // sign in with your own account); [round] then loads the story again with what the site now allows.
    var round by androidx.compose.runtime.remember(a.article.id) { androidx.compose.runtime.mutableIntStateOf(0) }
    var inside by androidx.compose.runtime.remember(a.article.id) { androidx.compose.runtime.mutableStateOf(false) }
    val fetched by androidx.compose.runtime.rememberUpdatedState(onFetched)
    // Lede (audit, 25 Dec, the phone with its network off): with no internet nothing is tried and the site isn't blamed.
    var offline by androidx.compose.runtime.remember(a.article.id) { androidx.compose.runtime.mutableStateOf(!context.hasInternet()) }
    LaunchedEffect(a.article.id, round, forced) {
        offline = !context.hasInternet()
        if (offline) {
            trying = false
            if (forced > 0 && !linkOnly && !thin) ledeToast(context, R.string.lede_t_no_internet_saved_copy, long = true)
            return@LaunchedEffect
        }
        trying = true
        // Lede (owner, 24 Dec, loading marks A): the bar's page button writes its lines while the page it asked for loads.
        if (forced > 0) SavedReload.busy[a.article.id] = true
        try {
        // The retry gives up after half a minute (a site that never answers left the card waiting for ever).
        val ok = kotlinx.coroutines.withTimeoutOrNull(30_000L) {
            runCatching {
                EntryPointAccessors.fromApplication(context.applicationContext, ReadLaterEntryPoint::class.java)
                    .readLater().refetch(a.article.id)
            }.getOrDefault(false)
        } ?: false
        Log.d("LedeSaved", "loaded again: $ok")
        trying = false
        if (ok) fetched()
        } finally { SavedReload.busy.remove(a.article.id) } // also when the page is left half way
    }
    // Lede (owner, 21 Dec, NYT "Eisenkot"): a thin page stays quiet only while it's tried again; if that fails, the
    // card offers the page itself instead of leaving the story empty.
    // (Shown while it tries too: a hidden retry looked like an empty story.)
    if (!linkOnly && !thin && !trying) return // a readable story loaded again by the button: nothing to say once done
    val site = runCatching { URI(a.article.link).host.removePrefix("www.") }.getOrNull() ?: "The site"
    val check = !trying && !offline && site in HiddenPage.askedForCheck
    if (inside) SitePage(a.article.link, site, onDone = { inside = false; round++ })
    val paper = BriefStyle.paper
    val shape = RoundedCornerShape(Corner.Card)
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = shape,
        color = if (paper) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (paper) BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface) else null,
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(if (offline) androidx.compose.ui.res.stringResource(R.string.lede_t_no_internet_connection) else if (trying) "Loading the page…" else if (check) "$site wants to check you're a person" else if (thin) "Lede couldn't get the whole story" else "Lede couldn't load this page", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            if (trying && !offline) LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 6.dp))
            Text(
                if (offline) androidx.compose.ui.res.stringResource(R.string.lede_t_link_saved_connect_and_try)
                else if (trying) androidx.compose.ui.res.stringResource(R.string.lede_t_loading_the_story_from, site)
                else if (check) "The page asked for a human check, so Lede couldn't read the story. Do the check here, then tap Done and Lede loads the story."
                else if (thin) "$site didn't let Lede fetch the story's text. It opens here over Lede, as the site shows it; your own sign-in to the site works there."
                else "$site didn't let Lede fetch the text, so only the link was saved. It opens here over Lede, as the site shows it; your own sign-in to the site works there.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            if (offline) Button(onClick = { round++ }) { Text(androidx.compose.ui.res.stringResource(R.string.lede_t_try_again)) }
            else if (trying) Button(onClick = { context.openURL(a.article.link, OpenLinkPreference.CustomTabs) }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_open_the_page)) }
            else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { inside = true }) { Text(if (check) "Do the check here" else "Load it inside Lede") }
                TextButton(onClick = { context.openURL(a.article.link, OpenLinkPreference.CustomTabs) }, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_open_the_page)) }
            }
        }
    }
}

/**
 * Lede (owner, 21 Dec): the page itself, inside Lede, for a site that wants a human check or your own sign-in before it
 * shows the story. It uses the same browser store as the hidden loader, so what the site allows after this, Lede can
 * read; Lede answers nothing itself. Done closes it and loads the story again.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SitePage(url: String, site: String, onDone: () -> Unit) {
    Dialog(
        onDismissRequest = onDone,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxWidth().padding(vertical = 24.dp), color = MaterialTheme.colorScheme.surface) {
            Column {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(site, style = MaterialTheme.typography.titleMedium, maxLines = 1, modifier = Modifier.weight(1f))
                    Button(onClick = onDone) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_done)) }
                }
                AndroidView(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    factory = { c ->
                        WebView(c).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                                    !(request.url.scheme == "http" || request.url.scheme == "https")
                            }
                            loadUrl(url)
                        }
                    },
                    onRelease = { runCatching { CookieManager.getInstance().flush(); it.stopLoading(); it.destroy() } },
                )
            }
        }
    }
}

/** Lede (owner, 21 Dec): the full-article button on a saved page asks for the page to be loaded again; the card does it. */
object SavedReload {
    val asked = androidx.compose.runtime.mutableStateMapOf<String, Int>()
    fun ask(articleId: String) { asked[articleId] = (asked[articleId] ?: 0) + 1 }
    /** The saved pages being loaded again right now because the button asked (the bar shows it). */
    val busy = androidx.compose.runtime.mutableStateMapOf<String, Boolean>()
}
