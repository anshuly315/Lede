package me.ash.reader.brief.reading

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Web
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import me.ash.reader.brief.ui.selectedLookClip
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.brief.backup.ledePrefs
import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import me.ash.reader.brief.readlater.ReadLater
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.SelectedLook
import me.ash.reader.brief.ui.SettingGroup

/**
 * Lede (owner, 21 Dec, mock-up "open-mode", after Smart RSS's Article Open Mode): how a tapped story opens. Reader is
 * Lede's own page; Page is the site's page shown inside Lede, between Lede's bars; Browser hands the link over. One
 * choice for the app, and a feed can have its own. A feed's old "In browser" switch still means Browser.
 */
object OpenMode {
    enum class Mode(val label: String, val desc: String) {
        Reader("Reader", "Just the story, in Lede's type. Read aloud, AI and translate work here."),
        Page("Page inside Lede", "The site's own page, without leaving Lede. Your sign-in to the site works."),
        Browser("Browser", "Hands the link to your browser."),
    }

    private const val PREFS = "lede_open_mode"
    var app by mutableStateOf(Mode.Reader); private set
    /** A feed's own choice (Reader or Page), by feed id; none means "same as the app". */
    private val feeds = mutableStateMapOf<String, Mode>()
    /** Stories flipped by hand this run (⋮ › Show the page / Show the reader), by article id. */
    val showing = mutableStateMapOf<String, Boolean>()
    /** Whether the open story is showing the site's page now (the bar greys what only the reader can do). */
    var pageNow by mutableStateOf(false)
    private var ready = false

    private fun prefs(c: Context) = c.applicationContext.ledePrefs(PREFS)

    fun init(context: Context) {
        if (ready) return
        ready = true
        prefs(context).all.forEach { (k, v) ->
            val mode = (v as? String)?.let { name -> Mode.entries.firstOrNull { it.name == name } } ?: return@forEach
            if (k == "__app") app = mode else feeds[k] = mode
        }
    }

    fun setApp(context: Context, mode: Mode) {
        app = mode
        prefs(context).edit().putString("__app", mode.name).apply()
    }

    fun feedChoice(feedId: String): Mode? = feeds[feedId]

    fun setFeed(context: Context, feedId: String, mode: Mode?) {
        if (mode == null) { feeds.remove(feedId); prefs(context).edit().remove(feedId).apply() }
        else { feeds[feedId] = mode; prefs(context).edit().putString(feedId, mode.name).apply() }
    }

    /** How stories of [feed] open. Saved pages always open in the reader (it loads them itself). */
    fun of(feed: Feed): Mode = when {
        ReadLater.isSavedFeed(feed) -> Mode.Reader
        feed.isBrowser -> Mode.Browser
        else -> feeds[feed.id] ?: app
    }

    /** Whether the open story shows the site's page: flipped by hand, else by its feed's choice. */
    fun pageShown(articleId: String, feed: Feed): Boolean = showing[articleId] ?: (of(feed) == Mode.Page)
}

/** Settings › Reading: "When I tap a story". */
@Composable
fun OpenModeSetting() {
    val context = LocalContext.current
    OpenMode.init(context)
    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "When I tap a story")
    SettingGroup {
        OpenMode.Mode.entries.forEach { mode ->
            SettingItem(
                title = mode.label,
                desc = mode.desc,
                icon = when (mode) {
                    OpenMode.Mode.Reader -> Icons.AutoMirrored.Outlined.Article
                    OpenMode.Mode.Page -> Icons.Outlined.Web
                    OpenMode.Mode.Browser -> Icons.Outlined.OpenInBrowser
                },
                onClick = { OpenMode.setApp(context, mode) },
            ) { RadioButton(selected = OpenMode.app == mode, onClick = { OpenMode.setApp(context, mode) }) }
        }
    }
    Text(
        "A feed can have its own choice: hold the feed, then pick under \"Stories open as\".",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
    )
}

/** Feed options: "Stories from this feed open as" (Same as the app, Reader, Page inside Lede, Browser). */
@Composable
fun FeedOpenModeRow(feed: Feed?, onBrowser: () -> Unit) {
    feed ?: return
    if (ReadLater.isSavedFeed(feed)) return
    val context = LocalContext.current
    OpenMode.init(context)
    val own = OpenMode.feedChoice(feed.id)
    val chosen = when { feed.isBrowser -> 3; own == OpenMode.Mode.Reader -> 1; own == OpenMode.Mode.Page -> 2; else -> 0 }
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_stories_from_this_feed_open_as), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        listOf(listOf(0 to "Same as the app", 1 to "Reader"), listOf(2 to "Page inside Lede", 3 to "Browser")).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                line.forEach { (i, name) ->
                    val on = chosen == i
                    Box(
                        Modifier.weight(1f).height(40.dp)
                            .selectedLookClip(on, RoundedCornerShape(Corner.Small))
                            .clickable {
                                LedeHaptics.tap()
                                // Browser is the feed's own "In browser" switch (kept in backups and OPML); the others are Lede's.
                                if ((i == 3) != feed.isBrowser) onBrowser()
                                OpenMode.setFeed(context, feed.id, when (i) { 1 -> OpenMode.Mode.Reader; 2 -> OpenMode.Mode.Page; else -> null })
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            name, style = MaterialTheme.typography.labelLarge, maxLines = 1,
                            fontWeight = SelectedLook.weight(on), color = SelectedLook.content(on),
                        )
                    }
                }
            }
        }
    }
}

/**
 * The site's own page for the open story, between Lede's bars. It shares the browser store of the hidden loader, so a
 * sign-in or a human check done here also lets the reader fetch the story later.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SitePageView(url: String, paddings: PaddingValues) {
    androidx.compose.runtime.key(url) {
        AndroidView(
            modifier = Modifier.fillMaxSize().padding(top = paddings.calculateTopPadding() + 64.dp, bottom = paddings.calculateBottomPadding()),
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
