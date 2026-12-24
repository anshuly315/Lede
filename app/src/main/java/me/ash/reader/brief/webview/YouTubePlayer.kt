package me.ash.reader.brief.webview

import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PlayArrow
import android.annotation.SuppressLint
import android.content.Context
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.edit
import androidx.compose.ui.graphics.graphicsLayer
import me.ash.reader.brief.motion.pictureLanding
import me.ash.reader.brief.backup.ledePrefs
import android.app.Activity
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import me.ash.reader.brief.motion.PictureFlight
import me.ash.reader.brief.ui.Corner
import me.ash.reader.ui.component.base.RYAsyncImage

/** Lede: YouTube videos from YouTube feeds — the card look in lists and YouTube's player in the app. */
object LedeYouTube {
    private const val PREFS = "lede_gestures"
    private const val KEY_PLAYER = "youtube_player"
    private const val KEY_CARDS = "youtube_cards"

    private val ID =
        Regex("(?:youtube\\.com/(?:watch\\?(?:.*&)?v=|shorts/|live/|embed/)|youtu\\.be/)([\\w-]{11})", RegexOption.IGNORE_CASE)

    /** The video's 11-character id from a watch, short, live or youtu.be link, or null. */
    fun videoId(link: String?): String? = link?.let { ID.find(it)?.groupValues?.get(1) }

    fun thumbnail(link: String?): String? = videoId(link)?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }

    /** Lede (owner, 9 Dec): a YouTube Short by its address (YouTube's feeds link Shorts as /shorts/…). */
    fun isShortLink(link: String?): Boolean = link != null && link.contains("youtube.com/shorts/", ignoreCase = true)

    /** Play videos inside Lede (YouTube's own player), instead of opening the YouTube app. On by default. */
    fun player(context: Context): Boolean =
        context.ledePrefs(PREFS).getBoolean(KEY_PLAYER, true)

    fun setPlayer(context: Context, on: Boolean) =
        context.ledePrefs(PREFS).edit { putBoolean(KEY_PLAYER, on) }

    /** Show YouTube videos as big picture cards in the article list. On by default. */
    fun cards(context: Context): Boolean =
        context.ledePrefs(PREFS).getBoolean(KEY_CARDS, true)

    fun setCards(context: Context, on: Boolean) =
        context.ledePrefs(PREFS).edit { putBoolean(KEY_CARDS, on) }

    /**
     * The page that holds YouTube's player. It is loaded with an https address naming the app, so
     * YouTube knows which app embeds it (without that it refuses with "Error 153").
     */
    fun playerHtml(id: String, mute: Boolean = false, report: Boolean = false): String =
        """
        <!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
        <style>html,body{margin:0;padding:0;background:#000;height:100%;overflow:hidden}
        iframe{position:absolute;inset:0;width:100%;height:100%;border:0${if (me.ash.reader.brief.ui.style.BriefStyle.paper && me.ash.reader.brief.ui.style.BriefStyle.paperGreyPictures) ";filter:grayscale(1)" else ""}}</style></head><body>
        <iframe src="https://www.youtube-nocookie.com/embed/$id?autoplay=1&playsinline=1&rel=0&modestbranding=1&enablejsapi=1${if (mute) "&mute=1" else ""}${if (report) "&origin=$ORIGIN" else ""}"
          referrerpolicy="strict-origin-when-cross-origin"
          allow="autoplay; encrypted-media; picture-in-picture; fullscreen" allowfullscreen></iframe>
        ${if (report) REPORT_JS else ""}
        </body></html>
        """.trimIndent()

    const val ORIGIN = "https://com.ay.lede"

    /**
     * Lede (round 8): tells the app (window.LedeYT.playing()) once the video is really playing, by
     * listening to the iframe API's state messages, so the list can show the poster until then.
     */
    private const val REPORT_JS =
        "<script>(function(){var f=document.querySelector('iframe'),done=false;" +
            "function hello(){try{f.contentWindow.postMessage(JSON.stringify({event:'listening',id:1,channel:'widget'}),'*')}catch(e){}}" +
            "f.addEventListener('load',function(){hello();var n=0,t=setInterval(function(){hello();if(done||++n>40)clearInterval(t)},250)});" +
            "window.addEventListener('message',function(e){try{var d=typeof e.data==='string'?JSON.parse(e.data):e.data;" +
            "if(!done&&d&&d.info&&d.info.playerState===1&&window.LedeYT){done=true;LedeYT.playing()}}catch(x){}})})()</script>"

    /** Lede (12 Dec): turns the sound on in [playerHtml]'s player (YouTube's iframe API, by message). */
    const val UNMUTE_JS =
        "(function(){var f=document.querySelector('iframe');if(!f)return;" +
            "['unMute','playVideo'].forEach(function(c){f.contentWindow.postMessage(JSON.stringify({event:'command',func:c,args:[]}),'*')});})()"

    private val tallSeen = ConcurrentHashMap<String, Boolean>()

    /**
     * Lede (owner, 8 Dec): whether the video is an upright one (a Short). YouTube answers its
     * /shorts/ address directly for Shorts and sends every other video on to the watch page.
     * Remembered while the app is open; false when it can't be told.
     */
    suspend fun isTall(link: String?): Boolean {
        val id = videoId(link) ?: return false
        if (link != null && link.contains("/shorts/", ignoreCase = true)) return true
        tallSeen[id]?.let { return it }
        return kotlinx.coroutines.withContext(Dispatchers.IO) {
            runCatching {
                val c = URL("https://www.youtube.com/shorts/$id").openConnection() as HttpURLConnection
                c.instanceFollowRedirects = false
                c.requestMethod = "HEAD"
                c.connectTimeout = 6000; c.readTimeout = 6000
                val code = c.responseCode
                c.disconnect()
                (code == 200).also { tallSeen[id] = it }
            }.getOrDefault(false)
        }
    }
}

/**
 * Lede (owner, 8 Dec): YouTube's full screen button. The player's own view is laid over the whole
 * screen; wide videos turn the phone sideways, upright ones stay upright. Back (or the button again) closes it.
 */
private class FullScreenChrome(private val activity: Activity?, private val tall: () -> Boolean) : WebChromeClient() {
    private var shown: View? = null
    private var callback: CustomViewCallback? = null
    private var before: Int? = null

    override fun onShowCustomView(view: View, cb: CustomViewCallback) {
        val a = activity ?: return cb.onCustomViewHidden()
        if (shown != null) { cb.onCustomViewHidden(); return }
        shown = view; callback = cb; before = a.requestedOrientation
        view.setBackgroundColor(android.graphics.Color.BLACK)
        (a.window.decorView as ViewGroup).addView(view, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        a.requestedOrientation =
            if (tall()) ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        WindowCompat.getInsetsController(a.window, view).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onHideCustomView() {
        val a = activity ?: return
        val v = shown ?: return
        (a.window.decorView as ViewGroup).removeView(v)
        WindowCompat.getInsetsController(a.window, a.window.decorView).show(WindowInsetsCompat.Type.systemBars())
        before?.let { a.requestedOrientation = it }
        callback?.onCustomViewHidden()
        shown = null; callback = null
    }

    val isFull get() = shown != null
}

/**
 * Lede: at the top of a YouTube article. The thumbnail with a play button; a tap plays the video
 * here with YouTube's player (Gestures → "Play YouTube in Lede", on by default) or opens it in the
 * YouTube app. "Open in YouTube" is always there in case the video won't play in apps.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubePlayerCard(link: String?, modifier: Modifier = Modifier, picture: String? = null) {
    // Round 11: the list's own picture when there is one (already in the image cache, so it is there as the flight melts into it)
    val poster = picture ?: LedeYouTube.thumbnail(link)
    val id = LedeYouTube.videoId(link) ?: return
    val context = LocalContext.current
    var playing by rememberSaveable(id) { mutableStateOf(false) }
    val inApp = remember { LedeYouTube.player(context) }
    // Lede (owner, 8 Dec): upright videos (Shorts) get an upright frame, as tall as fits the screen, instead of a small picture in a wide one.
    val tall by androidx.compose.runtime.produceState(link?.contains("/shorts/", ignoreCase = true) == true, id) { value = LedeYouTube.isTall(link) }
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val activity = remember(context) {
        var c = context
        while (c is ContextWrapper && c !is Activity) c = c.baseContext
        c as? Activity
    }
    val isTall = androidx.compose.runtime.rememberUpdatedState(tall)
    val chrome = remember(activity) { FullScreenChrome(activity) { isTall.value } }
    BackHandler(enabled = playing) { if (chrome.isFull) chrome.onHideCustomView() else playing = false }
    DisposableEffect(chrome) { onDispose { if (chrome.isFull) chrome.onHideCustomView() } }

    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val cardCornerPx = with(LocalDensity.current) { Corner.Card.toPx() }
        Box(
            (if (tall) Modifier.height(screenHeight * 0.72f).aspectRatio(9f / 16f, matchHeightConstraintsFirst = true) else Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                // Lede (round 10): a YouTube story's picture is where the list's picture lands as it opens, and flies back from on Back.
                .then(if (playing) Modifier else Modifier.pictureLanding(cardCornerPx, poster)
                    .graphicsLayer { alpha = if (PictureFlight.hidesLanding) 0f else 1f })
                .clip(RoundedCornerShape(Corner.Card)).background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            if (playing) {
                var view by remember { mutableStateOf<WebView?>(null) }
                DisposableEffect(id) {
                    onDispose {
                        view?.apply {
                            stopLoading()
                            loadUrl("about:blank")
                            destroy()
                        }
                    }
                }
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { c ->
                        WebView(c).apply {
                            noTouchFocus() // Lede (24 Dec): it sits in the story's list; see ListWebFocus
                            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            webChromeClient = chrome // Lede (8 Dec): full screen
                            webViewClient =
                                object : WebViewClient() {
                                    // Links inside the player (the YouTube logo, "Watch on YouTube") open outside.
                                    override fun shouldOverrideUrlLoading(v: WebView, request: WebResourceRequest): Boolean {
                                        val url = request.url.toString()
                                        if (request.isForMainFrame && !url.startsWith(LedeYouTube.ORIGIN)) {
                                            YouTubeCards.open(c, url)
                                            return true
                                        }
                                        return false
                                    }
                                }
                            loadDataWithBaseURL(LedeYouTube.ORIGIN + "/", LedeYouTube.playerHtml(id), "text/html", "utf-8", null)
                            view = this
                        }
                    },
                )
            } else {
                RYAsyncImage(
                    modifier = Modifier.fillMaxSize().clickable {
                        if (inApp) playing = true else link?.let { YouTubeCards.open(context, it) }
                    },
                    data = poster,
                    contentScale = ContentScale.Crop,
                )
                Box(
                    Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = "Play the video", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(36.dp))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { link?.let { YouTubeCards.open(context, it) } }) {
                Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_open_in_youtube))
            }
        }
    }
}

/** Lede (13 Dec): true where the list draws its own play button instead (see ListVideoFrame). */
val LocalHidePlayMark = androidx.compose.runtime.compositionLocalOf { false }

/** The play mark drawn over a video's picture in the article list. */
@Composable
fun VideoPlayMark(modifier: Modifier = Modifier) {
    if (LocalHidePlayMark.current) return
    Box(
        modifier.size(48.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
    }
}
