package me.ash.reader.brief.webview

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Lede (owner, 21 Dec, note 24): whether a YouTube video is upright (a Short). Channel feeds link Shorts as
 * ordinary watch?v= addresses, so the list drew them landscape. YouTube answers /shorts/<id> directly for a
 * Short and redirects it to /watch for any other video; that answer is asked once per video and kept on the
 * phone. No account, no key, nothing sent but the video's id.
 */
object ShortsCheck {
    private const val PREFS = "lede_shorts"
    private val known = mutableStateMapOf<String, Boolean>()
    private val asking = mutableSetOf<String>()
    private var loaded = false
    private val client by lazy {
        OkHttpClient.Builder()
            .followRedirects(false).followSslRedirects(false)
            .connectTimeout(10, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private fun load(context: Context) {
        if (loaded) return
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).all.forEach { (k, v) ->
            if (v is Boolean) known[k] = v
        }
        loaded = true
    }

    /** True for a Short, false for a normal video, null while not yet known. */
    fun of(id: String): Boolean? = known[id]

    suspend fun ask(context: Context, id: String) {
        load(context)
        if (known.containsKey(id) || !asking.add(id)) return
        try {
            val answer = withContext(Dispatchers.IO) {
                runCatching {
                    client.newCall(Request.Builder().url("https://www.youtube.com/shorts/$id").head().build()).execute().use { r ->
                        val to = r.header("Location").orEmpty()
                        when {
                            r.code == 200 -> true
                            r.code in 300..399 && to.contains("/watch") -> false
                            else -> null // a consent page or an error: ask again another time
                        }
                    }
                }.getOrNull()
            }
            if (answer != null) {
                known[id] = answer
                context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putBoolean(id, answer) }
            }
        } finally {
            asking.remove(id)
        }
    }
}

/** Whether the video at [link] is upright: a /shorts/ link at once, otherwise what YouTube says (asked once). */
@Composable
fun rememberIsShort(link: String?): Boolean {
    if (LedeYouTube.isShortLink(link)) return true
    val id = LedeYouTube.videoId(link) ?: return false
    val context = LocalContext.current
    LaunchedEffect(id) { ShortsCheck.ask(context, id) }
    return ShortsCheck.of(id) == true
}
