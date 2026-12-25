package me.ash.reader.brief.readlater

import android.content.Context
import okhttp3.Request
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.infrastructure.di.UserAgentInterceptor
import android.webkit.WebSettings
import java.net.URI

/**
 * Lede (owner, 21 Dec, after how Smart RSS reads pages): what Lede's page loader knows about sites.
 *
 * - A page is asked for as the phone's own browser would ask (its real identity, the one the hidden browser already
 *   sends), because many sites give an app's plain request an empty frame or a refusal.
 * - A site whose plain page had no story but whose page in the hidden browser did is remembered for two weeks, and
 *   its pages go straight to the hidden browser meanwhile (the plain try only cost time).
 * - Reddit is left out of both: it refuses apps on purpose, and Lede doesn't work round that.
 */
object BrowserSites {
    private const val PREFS = "lede_browser_sites"
    private const val KEEP_MS = 14L * 24 * 60 * 60 * 1000
    private var app: Context? = null
    private var agent: String? = null

    fun init(context: Context) {
        if (app != null) return
        app = context.applicationContext
        agent = runCatching { WebSettings.getDefaultUserAgent(context.applicationContext) }.getOrNull()
    }

    private fun host(url: String): String? = runCatching { URI(url).host?.removePrefix("www.")?.lowercase() }.getOrNull()
    fun isReddit(url: String): Boolean = host(url)?.let { it == "reddit.com" || it.endsWith(".reddit.com") || it == "redd.it" } == true

    /** The request for a story's page, in the phone's own browser's name. */
    fun pageRequest(url: String): Request =
        Request.Builder().url(url).apply { agent?.takeIf { !isReddit(url) }?.let {
            header("User-Agent", it)
            // Lede (25 Dec): without this the name was put on and then replaced by Lede's own on its way out.
            tag(UserAgentInterceptor.KeepName::class.java, UserAgentInterceptor.KeepName)
        } }.build()

    /** Whether [url]'s site needed the hidden browser lately. */
    fun needs(url: String): Boolean {
        val h = host(url) ?: return false
        val at = app?.ledePrefs(PREFS)?.getLong(h, 0L) ?: 0L
        return at > 0L && System.currentTimeMillis() - at < KEEP_MS
    }

    fun remember(url: String) {
        if (isReddit(url)) return
        val h = host(url) ?: return
        app?.ledePrefs(PREFS)?.edit()?.putLong(h, System.currentTimeMillis())?.apply()
    }

    /** The plain page had the story after all: the site no longer needs the hidden browser. */
    fun forget(url: String) {
        val h = host(url) ?: return
        app?.ledePrefs(PREFS)?.edit()?.remove(h)?.apply()
    }
}
