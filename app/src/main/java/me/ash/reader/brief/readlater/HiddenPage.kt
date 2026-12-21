package me.ash.reader.brief.readlater

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import kotlin.coroutines.resume

/**
 * Lede (owner, 21 Dec): some free sites (The Times of India) refuse Lede's plain request for a page
 * but show it to a browser, which is how Smart RSS reads them. This loads the page once in a browser
 * view nobody sees, as if the owner had opened it, and hands back the page's HTML for the reader to
 * take the story from. Pictures aren't downloaded. Not used to get past paywalls or sign-ins: a page
 * that comes back with almost no text counts as not loaded.
 */
object HiddenPage {
    /** The longest Lede waits for a page. */
    private const val TIMEOUT_MS = 15_000L
    /** How often the page is looked at while it loads. */
    private const val LOOK_MS = 700L
    /** Fewer words than this on the page means a block page, a challenge or an empty shell. */
    private const val MIN_TEXT = 600
    /**
     * Lede (owner, 21 Dec: "our app takes so much longer"): asked of the page while it loads. The story is there once
     * the page has its search-engine copy of the story (articleBody) or about two screens of paragraphs; news pages
     * keep loading adverts and trackers for many seconds after that, and Lede used to wait for all of it.
     */
    private const val READY_JS = "(function(){var b=0;document.querySelectorAll('script[type=\"application/ld+json\"]').forEach(function(s){if(s.textContent.indexOf('articleBody')>=0)b=1;});" +
        "var t=0;document.querySelectorAll('p').forEach(function(p){t+=p.textContent.length;});return (b&&t>300)||t>=1500;})()"

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun html(context: Context, url: String): String? = withContext(Dispatchers.Main) {
        val web = runCatching { WebView(context.applicationContext) }.getOrNull() ?: return@withContext null
        val started = android.os.SystemClock.elapsedRealtime()
        try {
            web.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                blockNetworkImage = true
                loadsImagesAutomatically = false
                mediaPlaybackRequiresUserGesture = true
            }
            var finished = false
            web.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                    // Redirects stay in the page; links to apps (intent:, market:) are ignored.
                    !(request.url.scheme == "http" || request.url.scheme == "https")

                override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {}

                override fun onPageFinished(view: WebView, url: String?) { finished = true }
            }
            web.loadUrl(url)
            suspend fun ask(js: String): String? = withTimeoutOrNull(3_000L) {
                suspendCancellableCoroutine<String?> { cont -> web.evaluateJavascript(js) { if (cont.isActive) cont.resume(it) } }
            }
            // Look at the page as it loads and take it as soon as the story is in place (or the page has finished).
            withTimeoutOrNull(TIMEOUT_MS) {
                delay(LOOK_MS)
                while (true) {
                    if (ask(READY_JS) == "true") break
                    if (finished) { delay(LOOK_MS); if (ask(READY_JS) == "true") break; delay(LOOK_MS); break }
                    delay(LOOK_MS)
                }
            }
            val raw = ask("(function(){return document.documentElement.outerHTML;})()") ?: return@withContext null
            // evaluateJavascript hands back a JSON string; read it as one.
            val page = runCatching { JSONArray("[$raw]").getString(0) }.getOrNull() ?: return@withContext null
            val words = org.jsoup.Jsoup.parse(page).body()?.text()?.length ?: 0
            android.util.Log.d("LedeHiddenPage", "took ${android.os.SystemClock.elapsedRealtime() - started} ms, finished=$finished, text=$words")
            page.takeIf { words >= MIN_TEXT }
        } finally {
            runCatching { web.stopLoading(); web.destroy() }
        }
    }
}
