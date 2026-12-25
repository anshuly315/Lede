package me.ash.reader.brief.list

import android.annotation.SuppressLint
import android.content.Context
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.edit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import me.ash.reader.brief.webview.LedeYouTube
import me.ash.reader.brief.webview.YouTubeCards
import me.ash.reader.brief.backup.ledePrefs
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.webkit.JavascriptInterface
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.Role
import me.ash.reader.brief.ui.BriefLoading
import me.ash.reader.brief.webview.LocalHidePlayMark
import me.ash.reader.brief.webview.noTouchFocus

/*
 * Lede (owner, 12 Dec, option B): YouTube videos play right in the article list, without opening
 * the story. A tap on a video's picture plays it inside its card (YouTube's own player); a tap
 * anywhere else on the row still opens the story. One video plays at a time: starting another, or
 * scrolling it off the screen, stops it. With "Autoplay videos in lists" on (Reading page → Advanced (hold) → YouTube, off by default), the video nearest the middle of the screen starts by itself, muted,
 * once the list has stopped scrolling, and only on Wi-Fi; a tap on it turns the sound on.
 * Videos play in the app only when "Play YouTube in Lede" is on; otherwise a tap opens YouTube.
 */
object ListVideo {
    private const val PREFS = "lede_motion_extras"
    private const val KEY_AUTOPLAY = "list_video_autoplay"

    /** The article whose video plays in the list, and whether it plays muted (autoplay). */
    var playing by mutableStateOf<String?>(null)
        private set
    var muted by mutableStateOf(false)
        private set

    /** Autoplay in lists: off by default. */
    var autoplay by mutableStateOf(false)
        private set
    private var ready = false

    /** Lede (26 Dec, LookReset): reads the settings file again. */
    internal fun readAgain(context: Context) { ready = false; init(context) }

    fun init(context: Context) {
        if (ready) return
        autoplay = prefs(context).getBoolean(KEY_AUTOPLAY, false)
        ready = true
    }

    fun setAutoplay(context: Context, on: Boolean) {
        init(context)
        autoplay = on
        prefs(context).edit { putBoolean(KEY_AUTOPLAY, on) }
        if (!on && muted) stop()
    }

    /** Plays [articleId]'s video in its card (with sound: the person tapped it). */
    fun play(articleId: String) { playing = articleId; muted = false }

    fun stop(articleId: String? = null) {
        if (articleId == null || playing == articleId) { playing = null; muted = false }
    }

    /** Videos on screen that autoplay may start, by article id: their bounds in the window. */
    private val onScreen = LinkedHashMap<String, Rect>()

    internal fun place(articleId: String, bounds: Rect) { onScreen[articleId] = bounds }
    internal fun gone(articleId: String) { onScreen.remove(articleId); stop(articleId) }

    internal fun autoplayPick(windowHeight: Float) {
        if (playing != null && !muted) return // the person's own choice keeps playing
        val middle = windowHeight / 2f
        val pick = onScreen.entries
            .filter { (_, r) -> r.height > 0f && r.top >= 0f && r.bottom <= windowHeight } // wholly on screen
            .minByOrNull { (_, r) -> kotlin.math.abs(r.center.y - middle) }?.key
        if (pick == null) { if (muted) stop(); return }
        if (pick != playing) { playing = pick; muted = true }
    }

    fun onWifi(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return@runCatching false
        !cm.isActiveNetworkMetered && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }.getOrDefault(false)

    private fun prefs(context: Context) = context.applicationContext.ledePrefs(PREFS)
}

/**
 * Starts the video nearest the middle once [listState] stops scrolling (autoplay on, on Wi-Fi);
 * while it scrolls, an autoplayed video stops. Put one per list.
 */
@Composable
fun ListVideoAutoplay(listState: LazyListState) {
    val context = LocalContext.current
    val view = LocalView.current
    ListVideo.init(context)
    if (!ListVideo.autoplay) return
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.collectLatest { scrolling ->
            if (scrolling) return@collectLatest
            delay(600) // settled
            if (ListVideo.onWifi(context)) ListVideo.autoplayPick(view.height.toFloat())
        }
    }
    DisposableEffect(Unit) { onDispose { if (ListVideo.muted) ListVideo.stop() } }
}

/**
 * The video's frame in a list row: [picture] (the thumbnail and play mark) until it plays, then
 * YouTube's player in the same place. A tap on the picture plays it here.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
fun ListVideoFrame(articleId: String?, link: String?, modifier: Modifier = Modifier, onLongClick: (() -> Unit)? = null, picture: @Composable BoxScope.() -> Unit) {
    val context = LocalContext.current
    val id = if (articleId == null) null else LedeYouTube.videoId(link)
    val inApp = remember { LedeYouTube.player(context) }
    if (articleId != null) DisposableEffect(articleId) { onDispose { ListVideo.gone(articleId) } } // scrolled off: it stops
    val playingHere = id != null && ListVideo.playing == articleId
    Box(
        modifier
            .then(if (id != null && inApp) Modifier.onGloballyPositioned { ListVideo.place(articleId!!, it.boundsInWindow()) } else Modifier)
            .then(
                if (id == null || playingHere) Modifier
                // Lede (round 8): a hold on the picture opens the story's menu, as on the rest of the row
                else Modifier.combinedClickable(onLongClick = onLongClick) { if (inApp) ListVideo.play(articleId!!) else link?.let { YouTubeCards.open(context, it) } }
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (playingHere && id != null) InlineYouTube(id, ListVideo.muted, picture) { ListVideo.play(articleId!!) }
        else {
            CompositionLocalProvider(LocalHidePlayMark provides (id != null && inApp)) { picture() }
            // Lede (owner, 13 Dec): a clear play button on every video picture in lists; a tap on it
            // (or anywhere on the picture) plays the video in the card.
            if (id != null && inApp) ListPlayButton(onLongClick) { ListVideo.play(articleId!!) } // Round 12: a hold on the button opens the menu too
        }
    }
}

/** The play button over a list video's picture: the accent colour, ringed in white, so it reads on any picture. */
@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun ListPlayButton(onLongClick: (() -> Unit)?, onClick: () -> Unit) {
    Box(
        Modifier.size(58.dp)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .border(2.dp, Color.White.copy(alpha = 0.9f), CircleShape)
            .combinedClickable(role = Role.Button, onClickLabel = "Play the video", onLongClick = onLongClick, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.PlayArrow, contentDescription = "Play the video", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(36.dp))
    }
}

/** YouTube's player inside a list card; muted until tapped when [muted]. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun BoxScope.InlineYouTube(id: String, muted: Boolean, poster: @Composable BoxScope.() -> Unit, onUnmute: () -> Unit) {
    var view by remember { mutableStateOf<WebView?>(null) }
    val startedMuted = remember(id) { muted }
    // Lede (round 8): the player takes a few seconds to start; until it plays, the thumbnail stays
    // with a loader over it (YouTube's player is shown anyway after 8 s, e.g. when it shows an error).
    var started by remember(id) { mutableStateOf(false) }
    LaunchedEffect(id) {
        delay(8000)
        // Lede (13 Dec): a muted autoplay that never started (some long videos only give a black
        // frame with Android's video icon) goes back to its picture and play button; a video the
        // person tapped still shows YouTube's player, which may say why it can't play.
        if (!started && ListVideo.muted) ListVideo.stop() else started = true
    }
    if (!started) {
        poster()
        Box(Modifier.size(52.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
            BriefLoading(color = Color.White, modifier = Modifier.size(30.dp)) // Lede (polish 8): the current look's spinner
        }
    }
    DisposableEffect(id) {
        onDispose { view?.apply { stopLoading(); loadUrl("about:blank"); destroy() } }
    }
    AndroidView(
        modifier = Modifier.fillMaxSize().alpha(if (started) 1f else 0f),
        factory = { c ->
            WebView(c).apply {
                noTouchFocus() // Lede (24 Dec): it sits in a list; see ListWebFocus
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                addJavascriptInterface(object {
                    @JavascriptInterface fun playing() { post { started = true } }
                }, "LedeYT")
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(v: WebView, request: WebResourceRequest): Boolean {
                        val url = request.url.toString()
                        if (request.isForMainFrame && !url.startsWith(LedeYouTube.ORIGIN)) { YouTubeCards.open(c, url); return true }
                        return false
                    }
                }
                loadDataWithBaseURL(LedeYouTube.ORIGIN + "/", LedeYouTube.playerHtml(id, mute = startedMuted, report = true), "text/html", "utf-8", null)
                view = this
            }
        },
    )
    LaunchedEffect(muted) {
        if (!muted && startedMuted) view?.evaluateJavascript(LedeYouTube.UNMUTE_JS, null)
    }
    if (muted) {
        // Autoplayed: a tap anywhere on it turns the sound on (then YouTube's own controls work).
        Box(Modifier.fillMaxSize().clickable(onClick = onUnmute)) {
            Box(
                Modifier.align(Alignment.BottomEnd).padding(10.dp).size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Outlined.VolumeOff, contentDescription = "Turn the sound on", tint = Color.White, modifier = Modifier.size(20.dp)) }
        }
    }
}
