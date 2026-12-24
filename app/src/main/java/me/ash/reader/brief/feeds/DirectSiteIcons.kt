package me.ash.reader.brief.feeds

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import me.ash.reader.infrastructure.di.UserAgentInterceptor
import me.ash.reader.infrastructure.di.cachingHttpClient
import okhttp3.OkHttpClient
import me.ash.reader.brief.backup.ledePrefs
import android.net.Uri

/**
 * Lede (owner, 9 Dec): a site's icon taken from the site itself (its home-screen icon, web app icon or
 * favicon, picked by [SiteIconFinder]), as other readers show a service's or site's icon, instead of a
 * third-party icon service (DuckDuckGo's small .ico). Used by lists that show sites not yet subscribed to:
 * Add feeds / Discover, the welcome tour's picks and the startup account choices.
 *
 * Each site is searched once; what was found is kept (an address, small) and a site with no icon isn't
 * searched again for a week. The pictures themselves are cached by the image loader as usual.
 */
object DirectSiteIcons {
    private const val PREFS = "direct_site_icons"
    private const val NONE_PREFIX = "none:"
    private const val RETRY_AFTER_MS = 7L * 24 * 60 * 60 * 1000

    private val memory = ConcurrentHashMap<String, String>()
    private val locks = ConcurrentHashMap<String, Mutex>()
    @Volatile private var client: OkHttpClient? = null

    private fun client(context: Context): OkHttpClient =
        client ?: synchronized(this) {
            client ?: cachingHttpClient(context = context.applicationContext, connectTimeoutSecs = 10L, readTimeoutSecs = 10L)
                .newBuilder()
                .addNetworkInterceptor(UserAgentInterceptor)
                .build()
                .also { client = it }
        }

    /** "https://www.example.com/x" or "example.com" → "example.com". */
    fun hostOf(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return runCatching {
            Uri.parse(if ("://" in url) url else "https://$url").host.orEmpty().lowercase().removePrefix("www.")
        }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    /** The icon's address for [host], searching the site when it isn't known yet; null when it has none. */
    suspend fun get(context: Context, host: String): String? {
        memory[host]?.let { return it.takeUnless { v -> v.startsWith(NONE_PREFIX) } }
        return locks.getOrPut(host) { Mutex() }.withLock {
            memory[host]?.let { return@withLock it.takeUnless { v -> v.startsWith(NONE_PREFIX) } }
            val prefs = context.ledePrefs(PREFS)
            val kept = prefs.getString(host, null)
            if (kept != null) {
                val failedAt = kept.removePrefix(NONE_PREFIX).toLongOrNull()
                if (!kept.startsWith(NONE_PREFIX)) { memory[host] = kept; return@withLock kept }
                if (failedAt != null && System.currentTimeMillis() - failedAt < RETRY_AFTER_MS) { memory[host] = kept; return@withLock null }
            }
            val found = SiteIconFinder(client(context)).find(host)
            if (found != null) {
                memory[host] = found
                prefs.edit { putString(host, found) }
            } else if (IconLookups.online(context)) {
                val none = NONE_PREFIX + System.currentTimeMillis()
                memory[host] = none
                prefs.edit { putString(host, none) }
            }
            found
        }
    }
}

/** The site's own icon address for [url] (a link or a bare domain), or null until found / when there is none. */
@Composable
fun rememberDirectSiteIcon(url: String?): String? {
    val context = LocalContext.current
    val host = DirectSiteIcons.hostOf(url)
    return produceState<String?>(initialValue = null, host) {
        value = host?.let { DirectSiteIcons.get(context.applicationContext, it) }
    }.value
}
