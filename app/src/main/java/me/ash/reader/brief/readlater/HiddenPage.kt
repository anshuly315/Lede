package me.ash.reader.brief.readlater

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.view.View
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
import kotlin.math.abs
import me.ash.reader.brief.feeds.PageStories
import org.json.JSONObject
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

    /** Lede (owner, 25 Dec): how much there is of the kind a list is made of. It stops growing once the list is in. */
    private const val COUNT_JS = "(function(){return document.querySelectorAll('a[href],tr,li').length+':'+((document.body&&document.body.textContent)||'').length;})()"
    /** A list filled in by scripts is given this long after the page itself has opened. */
    private const val LIST_MS = 12_000L
    private const val PAGE_JS = "(function(){return document.documentElement.outerHTML;})()"

    /** Some sites are an app that opens empty and then asks for the story; such a page gets this long after it has "opened". */
    private const val SHELL_MS = 6_000L
    /** With this many letters a page is no empty shell, whatever its headline is called there. */
    private const val PLENTY = 2_000
    private const val WORDS_JS = "(function(){var b=document.body;if(!b)return 0;var t=b.textContent.length;" +
        "b.querySelectorAll('script,style,noscript,template').forEach(function(s){t-=s.textContent.length;});return t;})()"

    /** Asks whether the start of [headline] stands on the page. Null when there is too little to ask for. */
    private fun standsThere(headline: String): String? {
        val start = headline.replace(Regex("\\s+"), " ").trim().trimEnd('…').lowercase().let { if (it.length <= 30) it else it.take(30).substringBeforeLast(' ') }
        return if (start.length < 8) null else "(function(){return ((document.body&&document.body.textContent)||'').replace(/\\s+/g,' ').toLowerCase().indexOf(${JSONObject.quote(start)})>=0;})()"
    }

    /**
     * Lede (owner, 25 Dec, the Rajasthan notice portal): a notice's PDF may hang behind a button ("View Attachments")
     * with no address anywhere on the page. The page is asked what the button would open, as if it had been pressed:
     * window.open is a stand-in that only notes the address, nothing opens and nothing is sent. The button then becomes
     * a plain link to that file. Only on a page with no document among its links, and only buttons that say they open
     * one; never a form's. Answers how many buttons gave no address at once: some ask their site first ([LATE_JS]).
     */
    private const val PRESS_JS = "(function(){var paper=/\\.(pdf|docx?|xlsx?|pptx?)(?=${'$'}|[?#])/i;var i,all=document.querySelectorAll('a[href]');" +
        "for(i=0;i<all.length;i++)if(paper.test(all[i].href)&&!all[i].closest('nav,header,footer'))return 0;" +
        "var says=/attachment|\\bpdf\\b|संलग्न|डाउनलोड|^(?:download|(?:view|open|show|see|download)\\s+(?:the\\s+)?(?:full\\s+)?(?:notice|notification|order|document|file|circular|letter|copy|advertisement|result)s?)${'$'}/i;" +
        "function name(b){return (b.textContent||b.value||'').replace(/\\s+/g,' ').trim()||b.title||b.getAttribute('aria-label')||'';}" +
        "var buttons=[].filter.call(document.querySelectorAll('button,[role=\"button\"],input[type=\"button\"],a'),function(b){var h=b.getAttribute('href')||'';" +
        "if(b.tagName==='A'&&h&&h.charAt(0)!=='#'&&h.toLowerCase().indexOf('javascript:')!==0)return false;" +
        "if(b.closest('nav,header,footer')||(b.type==='submit'&&b.closest('form')))return false;var t=name(b);return t.length<40&&says.test(t);}).slice(0,6);" +
        "if(!buttons.length)return 0;var noted=[],late=[];" +
        "function note(u){try{var w=new URL(String(u).trim(),location.href);if(/^https?:/.test(w.protocol)&&!/'|%27/.test(w.href))noted.push(w.href);}catch(e){}}" +
        "function inside(h){String(h).replace(/(?:src|href|data)\\s*=\\s*[\"']([^\"']+)[\"']/gi,function(m,u){note(u);return m;});}" +
        "var page={write:inside,writeln:inside,open:function(){return page;},close:function(){},body:{appendChild:function(e){if(e)note(e.src||e.href||e.data||'');return e;}}};" +
        "var place={assign:note,replace:note};Object.defineProperty(place,'href',{set:note,get:function(){return '';}});" +
        "var other={document:page,focus:function(){},close:function(){},print:function(){},addEventListener:function(){}};Object.defineProperty(other,'location',{set:note,get:function(){return place;}});" +
        "window.open=function(u){if(u)note(u);return other;};HTMLAnchorElement.prototype.click=function(){note(this.href);};" +
        "window.addEventListener('click',function(e){e.preventDefault();});" +
        "function file(){return noted.filter(function(u){return paper.test(u);})[0]||noted.filter(function(u){return /download|attach|file|pdf|document/i.test(u.replace(location.origin,''))&&u.split('#')[0]!==location.href.split('#')[0];})[0];}" +
        "function link(b){var u=file();if(!u||!b.parentNode)return false;var a=document.createElement('a');a.setAttribute('href',u);a.textContent=name(b);b.parentNode.replaceChild(a,b);return true;}" +
        "buttons.forEach(function(b){noted=[];try{b.dispatchEvent(new MouseEvent('click',{bubbles:true,cancelable:true,view:window}));}catch(e){}if(!link(b))late.push(b);});" +
        "noted=[];window.ledeLate=function(u){if(u)note(u);return late.length===1&&link(late[0]);};return late.length;})()"
    /** What a button opened after asking its site for it, or [went] to in place of the page. */
    private fun lateJs(went: String?) = "(function(){return !!window.ledeLate&&window.ledeLate(${went?.let(JSONObject::quote) ?: "null"});})()"
    private const val LATE_MS = 1_500L

    /** A phone's width, so nothing is left out for want of room, and two screens tall: some lists fill in only what is in view. */
    private fun WebView.giveRoom() {
        val screen = resources.displayMetrics
        measure(View.MeasureSpec.makeMeasureSpec(screen.widthPixels, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(screen.heightPixels * 2, View.MeasureSpec.EXACTLY))
        layout(0, 0, measuredWidth, measuredHeight)
    }

    private val turns = HiddenTurns()

    /** The story at [url] is the one on the screen: its page goes before those got ready ahead. */
    fun first(url: String) = turns.first(url)

    /**
     * The page at [url] as a browser shows it. [ahead]: nobody is looking at the story yet (see [HiddenTurns]). [headline]: the story it should hold; a page that has opened without it
     * may still be fetching it. [listIn]: Lede wants the list on the page, not a story (a notice board
     * that fills itself in, for [me.ash.reader.brief.feeds.WebPages]), and this says whether the page as it stands has
     * it. A page that has fallen quiet without one may still be waiting for its site, so it gets some seconds more; in
     * the end any page with words on it will do.
     */
    suspend fun html(context: Context, url: String, headline: String = "", ahead: Boolean = false, listIn: ((String) -> Boolean)? = null): String? =
        turns.take(url, ahead) { load(context, url, headline, listIn) }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun load(context: Context, url: String, headline: String, listIn: ((String) -> Boolean)?): String? = withContext(Dispatchers.Main) {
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
            var pressing = false
            var went: String? = null
            web.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    // A pressed button's file in place of the page: noted, not opened.
                    if (pressing) { if (request.isForMainFrame) went = request.url.toString(); return true }
                    // Redirects stay in the page; links to apps (intent:, market:) are ignored.
                    return !(request.url.scheme == "http" || request.url.scheme == "https")
                }

                override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {}

                override fun onPageFinished(view: WebView, url: String?) { finished = true }
            }
            if (listIn != null) web.giveRoom()
            web.loadUrl(url)
            suspend fun ask(js: String): String? = withTimeoutOrNull(3_000L) {
                suspendCancellableCoroutine<String?> { cont -> web.evaluateJavascript(js) { if (cont.isActive) cont.resume(it) } }
            }
            // evaluateJavascript hands back a JSON string; read it as one.
            suspend fun asItStands(): String? = ask(PAGE_JS)?.let { raw -> withContext(Dispatchers.Default) { runCatching { JSONArray("[$raw]").getString(0) }.getOrNull() } }
            // Look at the page as it loads and take it as soon as the story is in place (or the page has finished).
            if (listIn != null) withTimeoutOrNull(TIMEOUT_MS + LIST_MS) {
                var last: String? = null
                var same = 0
                var until = Long.MAX_VALUE
                while (SystemClock.elapsedRealtime() < until) {
                    delay(LOOK_MS)
                    if (finished && until == Long.MAX_VALUE) until = SystemClock.elapsedRealtime() + LIST_MS
                    val now = ask(COUNT_JS)
                    same = if (now != null && now == last) same + 1 else 0
                    last = now
                    if (same == 3 && asItStands()?.let { withContext(Dispatchers.Default) { runCatching { listIn(it) }.getOrDefault(false) } } == true) break
                    if (same >= 9 && finished) break // nothing more is coming
                }
            } else withTimeoutOrNull(TIMEOUT_MS) {
                val itsHeadline = standsThere(headline)
                var words = Int.MIN_VALUE / 2
                var quiet = 0
                var until = Long.MAX_VALUE
                delay(LOOK_MS)
                while (SystemClock.elapsedRealtime() < until) {
                    if (ask(READY_JS) == "true") break
                    if (finished) {
                        if (until == Long.MAX_VALUE) until = SystemClock.elapsedRealtime() + SHELL_MS
                        val now = ask(WORDS_JS)?.toIntOrNull() ?: 0
                        quiet = if (abs(now - words) < 40) quiet + 1 else 0
                        words = now
                        if (quiet >= 2 && (words >= PLENTY || itsHeadline == null || ask(itsHeadline) == "true")) break
                    }
                    delay(LOOK_MS)
                }
            }
            if (listIn == null) {
                pressing = true
                if ((ask(PRESS_JS)?.toIntOrNull() ?: 0) > 0) { delay(LATE_MS); ask(lateJs(went)) }
            }
            if (ask(CHECK_JS) == "true") askedForCheck.add(host(url)) else askedForCheck.remove(host(url))
            ask(PICTURES_JS)
            stories.remove(url)
            val source = readabilitySource ?: runCatching {
                context.assets.open("readability/Readability.js").bufferedReader().use { it.readText() }
            }.getOrNull()?.also { readabilitySource = it }
            if (source != null && listIn == null) {
                ask("$source;0")
                ask(STORY_JS)?.let { runCatching { JSONArray("[$it]").getString(0) }.getOrNull() }
                    ?.takeIf { Jsoup.parse(it).text().length >= 500 }?.let { stories[url] = it }
            }
            val page = asItStands() ?: return@withContext null
            val words = Jsoup.parse(page).body()?.text()?.length ?: 0
            Log.d("LedeHiddenPage", "took ${android.os.SystemClock.elapsedRealtime() - started} ms, finished=$finished, text=$words, readability=${stories[url]?.length ?: 0}")
            page.takeIf { words >= MIN_TEXT || stories.containsKey(url) || (listIn != null && words > 0) || (listIn == null && PageStories.documents(it, url, 1).isNotEmpty()) }
        } finally {
            runCatching { web.stopLoading(); web.destroy() }
        }
    }
}
