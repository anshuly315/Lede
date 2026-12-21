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
    private const val TIMEOUT_MS = 20_000L
    /** Time for the page's own scripts to put the story in place after it reports loaded. */
    private const val SETTLE_MS = 1_500L
    /** Fewer words than this on the page means a block page, a challenge or an empty shell. */
    private const val MIN_TEXT = 600

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun html(context: Context, url: String): String? = withContext(Dispatchers.Main) {
        val web = runCatching { WebView(context.applicationContext) }.getOrNull() ?: return@withContext null
        try {
            web.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                blockNetworkImage = true
                loadsImagesAutomatically = false
                mediaPlaybackRequiresUserGesture = true
            }
            val loaded = withTimeoutOrNull(TIMEOUT_MS) {
                suspendCancellableCoroutine<Boolean> { cont ->
                    web.webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                            // Redirects stay in the page; links to apps (intent:, market:) are ignored.
                            !(request.url.scheme == "http" || request.url.scheme == "https")

                        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {}

                        override fun onPageFinished(view: WebView, url: String?) {
                            if (cont.isActive) cont.resume(true)
                        }
                    }
                    web.loadUrl(url)
                }
            } ?: return@withContext null
            if (!loaded) return@withContext null
            delay(SETTLE_MS)
            val raw = withTimeoutOrNull(5_000L) {
                suspendCancellableCoroutine<String?> { cont ->
                    web.evaluateJavascript("(function(){return document.documentElement.outerHTML;})()") { cont.resume(it) }
                }
            } ?: return@withContext null
            // evaluateJavascript hands back a JSON string; read it as one.
            val page = runCatching { JSONArray("[$raw]").getString(0) }.getOrNull() ?: return@withContext null
            val words = org.jsoup.Jsoup.parse(page).body()?.text()?.length ?: 0
            page.takeIf { words >= MIN_TEXT }
        } finally {
            runCatching { web.stopLoading(); web.destroy() }
        }
    }
}
