package me.ash.reader.brief.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ComponentName
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.net.Uri
import android.webkit.WebResourceRequest
import androidx.test.core.app.ApplicationProvider
import me.ash.reader.brief.reading.FeedContent
import me.ash.reader.brief.webview.WebViewClient
import me.ash.reader.infrastructure.compose.AppUriHandler
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.infrastructure.preference.OpenLinkSpecificBrowserPreference
import me.ash.reader.ui.ext.openURL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

/**
 * Lede (audit, 26 Dec, F33, F34, F37): a link in a story that no app on the phone opens (a magnet link, "tg://…" without
 * Telegram) closed Lede, and a story could open a page in the browser by itself, without a tap.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class LinksNothingOpensTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var page: Activity
    private val ways = listOf(
        OpenLinkPreference.AutoPreferCustomTabs, OpenLinkPreference.AutoPreferDefaultBrowser, OpenLinkPreference.CustomTabs,
        OpenLinkPreference.DefaultBrowser, OpenLinkPreference.SpecificBrowser,
    )

    @Before fun strict() {
        page = Robolectric.buildActivity(Activity::class.java).setup().get()
        shadowOf(context as android.app.Application).checkActivities(true) // as on a phone: no app for it, no start
    }

    private fun started(): Intent? = shadowOf(context as android.app.Application).nextStartedActivity

    @Test fun aLinkNothingOpens_saysSo_whateverOpensLinks() {
        for (way in ways) {
            ShadowToast.reset()
            AppUriHandler(page, way, OpenLinkSpecificBrowserPreference.default).openUri("magnet:?xt=urn:btih:abc")
            assertEquals("$way", "Nothing on this phone could open that.", ShadowToast.getTextOfLatestToast())
            assertNull(started())
        }
    }

    @Suppress("DEPRECATION")
    @Test fun theOlderWay_too() {
        for (way in ways) {
            ShadowToast.reset()
            page.openURL("tg://resolve?domain=example", way)
            assertEquals("$way", "Nothing on this phone could open that.", ShadowToast.getTextOfLatestToast())
        }
    }

    /** The browser chosen in Settings is gone: the link still opens, in whatever takes it. */
    @Test fun theChosenBrowserIsGone_theLinkOpensElsewhere() {
        val app = ComponentName("org.example.browser", "org.example.browser.Main")
        shadowOf(context.packageManager).run {
            addActivityIfNotPresent(app)
            addIntentFilterForActivity(app, IntentFilter(Intent.ACTION_VIEW).apply {
                addCategory(Intent.CATEGORY_DEFAULT); addCategory(Intent.CATEGORY_BROWSABLE); addDataScheme("https")
            })
        }
        AppUriHandler(page, OpenLinkPreference.SpecificBrowser, OpenLinkSpecificBrowserPreference("org.example.taken.off")).openUri("https://news.example/1")
        val went = started()!!
        assertEquals(Uri.parse("https://news.example/1"), went.data)
        assertNull("not tied to the browser that is gone", went.`package`)
    }

    // ---- a story and the browser

    private class Ask(private val at: String, private val tapped: Boolean) : WebResourceRequest {
        override fun getUrl(): Uri = Uri.parse(at)
        override fun isForMainFrame() = true
        override fun isRedirect() = false
        override fun hasGesture() = tapped
        override fun getMethod() = "GET"
        override fun getRequestHeaders(): Map<String, String> = emptyMap()
    }

    @Test fun aPageOpensOnATapOnly() {
        val opened = mutableListOf<String>()
        val client = WebViewClient(context, null, null, onOpenLink = { opened += it })
        assertTrue("the reader stays on the story", client.shouldOverrideUrlLoading(null, Ask("https://advert.example/", tapped = false)))
        assertEquals(emptyList<String>(), opened)
        assertTrue(client.shouldOverrideUrlLoading(null, Ask("https://news.example/next", tapped = true)))
        assertEquals(listOf("https://news.example/next"), opened)
    }

    @Test fun aStoryBringsNoOrdersForThePage() {
        val html = FeedContent.forReader(
            """<meta http-equiv="refresh" content="0;url=https://advert.example/"><base href="https://advert.example/"><p>The story <a href="/more">goes on</a>.</p>""",
            "https://news.example/1",
        )
        assertFalse(html, html.contains("<meta", ignoreCase = true))
        assertFalse(html, html.contains("<base", ignoreCase = true))
        assertTrue(html, html.contains("goes on"))
        assertFalse("its links are its own site's", html.contains("advert.example"))
    }
}
