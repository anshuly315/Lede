package me.ash.reader.brief.arch

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Lede (audit, 24 Dec, ARCH-02 and ARCH-03): holds the line on three things the audit found. Some files draw a
 * screen and also fetch from the network, or read the database, or have grown past a thousand lines. Those are
 * listed here as they stood on 24 Dec. A new file that does the same fails this test; so does a listed file that
 * no longer does it, so the lists only ever get shorter. Nothing here changes how the app works.
 */
class ArchitectureGuardTest {
    private val root: File = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
    private val sources: Map<String, String> =
        root.walkTopDown().filter { it.extension == "kt" }.associate { it.relativeTo(root).invariantSeparatorsPath.removePrefix("me/ash/reader/") to it.readText() }

    private val fetches = Regex("""\.newCall\(|OkHttpClient|HttpURLConnection|\.openConnection\(|\.openStream\(|Jsoup\.connect\(""")
    private val readsDatabase = Regex("""\b\w+Dao\(\)|:\s*\w+Dao\b|RoomDatabase|AndroidDatabase""")

    private fun drawsAnd(what: Regex) = sources.filter { (_, text) -> "@Composable" in text && what.containsMatchIn(text) }.keys.sorted()

    @Test fun noNewFileDrawsAScreenAndFetchesFromTheNetwork() {
        assertEquals(
            "a screen that fetches: move the fetching into its own class (or, if a listed file was cleaned, take it off the list)",
            listOf(
                "brief/discover/OwnServices.kt", "brief/discover/RedditKey.kt", "brief/feeds/DirectSiteIcons.kt",
                "brief/feeds/add/AddFeedsWeb.kt", "brief/feeds/add/PlacesLanguages.kt", "brief/foryou/DiscoverPictureTile.kt",
                "brief/foryou/ForYou.kt", "brief/foryou/ForYouPage.kt", "brief/media/PodcastExtras.kt",
                "brief/webview/ShortsCheck.kt", "brief/webview/YouTubePlayer.kt",
            ),
            drawsAnd(fetches),
        )
    }

    @Test fun noNewFileDrawsAScreenAndReadsTheDatabase() {
        assertEquals(
            "a screen that reads the database: go through a repository or a view model (or shorten the list)",
            // 24 Dec, later: ForYou.kt and NotificationsPage.kt were always of this kind. They named the database
            // class by its full name (me.ash.reader...ArticleDao), which this check could not see; with the names
            // shortened to imports it can. The two were added to the list, not to the app.
            listOf(
                "brief/app/BriefActivity.kt", "brief/feeds/SavedCard.kt", "brief/feeds/WatchListen.kt",
                "brief/feeds/add/AddFeedsDiscover.kt", "brief/foryou/ForYou.kt", "brief/list/OlderCounts.kt",
                "brief/looks/StyleBridge.kt", "brief/notifications/NotificationsPage.kt", "brief/stats/ReadingStatsPage.kt",
                "domain/model/account/AccountType.kt", "ui/widget/LedeWidgets.kt",
            ),
            drawsAnd(readsDatabase),
        )
    }

    @Test fun noNewFileGrowsPastAThousandLines() {
        assertEquals(
            "a file over 1,000 lines: split it (or shorten the list)",
            // 24 Dec, later: ArticleItem.kt went from 982 to 1,035 lines by import lines alone (53 full names in its
            // code became imports); its code did not grow.
            listOf("domain/repository/ArticleDao.kt", "ui/page/home/flow/ArticleItem.kt", "ui/page/home/flow/FlowPage.kt"),
            sources.filter { (_, text) -> text.count { it == '\n' } + 1 > 1000 }.keys.sorted(),
        )
    }

    /**
     * 24 Dec, after a crash on the phone: a web view that sits in a scrolling list must not take the focus from a
     * touch (why is in brief/webview/ListWebFocus.kt). Every file that puts a web view on a page is listed here.
     * Those inside a list call noTouchFocus(); the others are whole pages, where people type, and sit in no list.
     * A new file that shows a web view fails this until its author has put it on the right side.
     */
    @Test fun aWebViewInsideAList_cannotTakeFocusFromATouch() {
        val hosts = sources.filter { (_, text) -> "AndroidView(" in text && "WebView" in text }
        assertEquals(
            "a new place shows a web view: call noTouchFocus() on it if it sits in a list, then add the file here",
            listOf(
                "brief/list/ListVideo.kt", "brief/reading/OpenMode.kt", "brief/readlater/LinkOnlyCard.kt",
                "brief/webview/RYWebView.kt", "brief/webview/YouTubePlayer.kt", "ui/component/webview/RYWebView.kt",
            ),
            hosts.keys.sorted(),
        )
        assertEquals(
            "the three that sit in lists: the video in a story list, the video on a story's page, the sample on a settings page",
            listOf("brief/list/ListVideo.kt", "brief/webview/YouTubePlayer.kt", "ui/component/webview/RYWebView.kt"),
            hosts.filter { (_, text) -> "noTouchFocus()" in text }.keys.sorted(),
        )
    }
}
