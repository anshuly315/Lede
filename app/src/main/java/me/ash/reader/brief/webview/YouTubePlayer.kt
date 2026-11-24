package me.ash.reader.brief.webview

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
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

    /** Play videos inside Lede (YouTube's own player), instead of opening the YouTube app. On by default. */
    fun player(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_PLAYER, true)

    fun setPlayer(context: Context, on: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY_PLAYER, on) }

    /** Show YouTube videos as big picture cards in the article list. On by default. */
    fun cards(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_CARDS, true)

    fun setCards(context: Context, on: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY_CARDS, on) }

    /**
     * The page that holds YouTube's player. It is loaded with an https address naming the app, so
     * YouTube knows which app embeds it (without that it refuses with "Error 153").
     */
    fun playerHtml(id: String): String =
        """
        <!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
        <style>html,body{margin:0;padding:0;background:#000;height:100%;overflow:hidden}
        iframe{position:absolute;inset:0;width:100%;height:100%;border:0}</style></head><body>
        <iframe src="https://www.youtube-nocookie.com/embed/$id?autoplay=1&playsinline=1&rel=0&modestbranding=1"
          referrerpolicy="strict-origin-when-cross-origin"
          allow="autoplay; encrypted-media; picture-in-picture; fullscreen" allowfullscreen></iframe>
        </body></html>
        """.trimIndent()

    const val ORIGIN = "https://com.ay.lede"
}

/**
 * Lede: at the top of a YouTube article. The thumbnail with a play button; a tap plays the video
 * here with YouTube's player (Gestures → "Play YouTube in Lede", on by default) or opens it in the
 * YouTube app. "Open in YouTube" is always there in case the video won't play in apps.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubePlayerCard(link: String?, modifier: Modifier = Modifier) {
    val id = LedeYouTube.videoId(link) ?: return
    val context = LocalContext.current
    var playing by rememberSaveable(id) { mutableStateOf(false) }
    val inApp = remember { LedeYouTube.player(context) }

    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 16.dp)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card)).background(Color.Black),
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
                            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            webChromeClient = WebChromeClient()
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
                me.ash.reader.ui.component.base.RYAsyncImage(
                    modifier = Modifier.fillMaxSize().clickable {
                        if (inApp) playing = true else link?.let { YouTubeCards.open(context, it) }
                    },
                    data = LedeYouTube.thumbnail(link),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play the video", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(36.dp))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { link?.let { YouTubeCards.open(context, it) } }) {
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open in YouTube")
            }
        }
    }
}

/** The play mark drawn over a video's picture in the article list. */
@Composable
fun VideoPlayMark(modifier: Modifier = Modifier) {
    Box(
        modifier.size(48.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
    }
}
