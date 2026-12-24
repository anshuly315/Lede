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
import android.os.SystemClock
import android.util.Log
import java.net.URI
import java.util.Collections
import org.jsoup.Jsoup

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

    /**
     * Lede (owner, 21 Dec, learnt from how Smart RSS reads pages): pictures that load late keep their address in a
     * data attribute and an empty src; the address is put in place before the page is taken, so the story keeps them.
     */
    private const val PICTURES_JS = "(function(){document.querySelectorAll('img').forEach(function(i){var s=i.getAttribute('src')||'';" +
        "var l=i.getAttribute('data-src')||i.getAttribute('data-original')||i.getAttribute('data-lazy-src');" +
        "if(l&&(s===''||s.indexOf('data:')===0||s.indexOf('about:')===0))i.setAttribute('src',l);i.removeAttribute('loading');});return 1;})()"

    /**
     * Lede (owner, 21 Dec, the same lesson): a page that asks "are you a person?" (a captcha or a browser check) with
     * hardly any story on it. Lede never answers such a check itself; the reader offers the page so the owner can.
     */
    private const val CHECK_JS = "(function(){var m=document.querySelector('[id*=\"captcha\" i],[class*=\"captcha\" i],iframe[src*=\"captcha\" i]," +
        "script[src*=\"captcha\" i],[id*=\"challenge\" i],script[src*=\"challenge\" i],.cf-turnstile,.g-recaptcha,.h-captcha');" +
        "var t=0;document.querySelectorAll('p').forEach(function(p){t+=p.textContent.length;});return !!m&&t<500;})()"

    /**
     * Lede (owner, 21 Dec: "can we also get that hidden browser with readability"): Mozilla's Readability (the reader
     * mode of Firefox; assets/readability, Apache-2.0) is run on the page while it is open, after the site's own scripts
     * have put the story in place; that is how Smart RSS reads pages. What it finds is kept per address in [stories]
     * and the saver uses it when it holds more of the story than Lede's own reader found in the page's HTML.
     */
    private const val STORY_JS = "(function(){try{if(typeof Readability!=='function')return '';" +
        "var a=new Readability(document.cloneNode(true),{charThreshold:200}).parse();return a&&a.content?a.content:'';}catch(e){return '';}})()"
    private var readabilitySource: String? = null
    private val stories = Collections.synchronizedMap(object : LinkedHashMap<String, String>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean = size > 4
    })

    /** The story Mozilla's Readability found the last time the hidden browser loaded [url], if any. */
    fun story(url: String): String? = stories[url]

    /** Sites (hosts) whose page asked for a human check the last time Lede loaded it, this run of the app. */
    val askedForCheck: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    private fun host(url: String): String = runCatching { URI(url).host.orEmpty().removePrefix("www.") }.getOrDefault("")

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun html(context: Context, url: String): String? = withContext(Dispatchers.Main) {
        val web = runCatching { WebView(context.applicationContext) }.getOrNull() ?: return@withContext null
        val started = SystemClock.elapsedRealtime()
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
            if (ask(CHECK_JS) == "true") askedForCheck.add(host(url)) else askedForCheck.remove(host(url))
            ask(PICTURES_JS)
            stories.remove(url)
            val source = readabilitySource ?: runCatching {
                context.assets.open("readability/Readability.js").bufferedReader().use { it.readText() }
            }.getOrNull()?.also { readabilitySource = it }
            if (source != null) {
                ask("$source;0")
                ask(STORY_JS)?.let { runCatching { JSONArray("[$it]").getString(0) }.getOrNull() }
                    ?.takeIf { Jsoup.parse(it).text().length >= 500 }?.let { stories[url] = it }
            }
            val raw = ask("(function(){return document.documentElement.outerHTML;})()") ?: return@withContext null
            // evaluateJavascript hands back a JSON string; read it as one.
            val page = runCatching { JSONArray("[$raw]").getString(0) }.getOrNull() ?: return@withContext null
            val words = Jsoup.parse(page).body()?.text()?.length ?: 0
            Log.d("LedeHiddenPage", "took ${android.os.SystemClock.elapsedRealtime() - started} ms, finished=$finished, text=$words, readability=${stories[url]?.length ?: 0}")
            page.takeIf { words >= MIN_TEXT || stories.containsKey(url) }
        } finally {
            runCatching { web.stopLoading(); web.destroy() }
        }
    }
}
