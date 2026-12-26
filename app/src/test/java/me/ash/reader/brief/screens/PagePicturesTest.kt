package me.ash.reader.brief.screens

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import java.io.File
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.discover.RedditFeedNotice
import me.ash.reader.brief.discover.RedditPage
import me.ash.reader.brief.discover.RedditRoutes
import me.ash.reader.brief.discover.RedditViewModel
import me.ash.reader.brief.discover.Redlisten
import me.ash.reader.brief.discover.RedlistenKeyDialog
import me.ash.reader.brief.feeds.FeedSheetMix
import me.ash.reader.brief.feeds.add.CommunityChips
import me.ash.reader.brief.feeds.add.RedditHome
import me.ash.reader.brief.reading.DayNightMenuRow
import me.ash.reader.brief.splash.OpeningPage
import me.ash.reader.brief.ui.PlainSettingsHeader
import me.ash.reader.brief.ui.style.BottomBarPage
import me.ash.reader.R
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.brief.ui.style.FeedsPageHoldOptions
import me.ash.reader.brief.ui.style.OwnLookButton
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import me.ash.reader.infrastructure.preference.DarkThemePreference
import me.ash.reader.infrastructure.preference.LocalDarkTheme
import me.ash.reader.ui.page.settings.color.ColorAndStylePage
import me.ash.reader.ui.theme.AppTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Lede (26 Dec): draws settings pages and menus with the app's own code, in the three looks, by day and by night, and says which
 * of their texts end in dots. With LEDE_FRAMES set to a folder it writes the pictures there, to be looked at when neither a phone
 * nor the memory for an emulator is to hand; without it only the check for cut texts runs.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = android.app.Application::class, qualifiers = "w405dp-h880dp-xxhdpi")
class PagePicturesTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val folder: File? = System.getenv("LEDE_FRAMES")?.takeIf { it.isNotBlank() }?.let { File(it, "pages").apply { mkdirs() } }

    private var night by mutableStateOf(false)
    private var look by mutableStateOf("Classic")
    private var page by mutableStateOf<@Composable () -> Unit>({})
    private var name by mutableStateOf("")

    @After fun putBack() {
        BriefStyle.setPaper(context, false)
        BriefStyle.setDesign(context, DesignStyle.Expressive)
    }

    private fun start() = compose.setContent {
        CompositionLocalProvider(LocalDarkTheme provides if (night) DarkThemePreference.ON else DarkThemePreference.OFF) {
            key(name, look, night) { AppTheme(useDarkTheme = night) { Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) { page() } } }
        }
    }

    private fun wear(what: String, dark: Boolean) = compose.runOnIdle {
        BriefStyle.setPaper(context, what == "Eink")
        BriefStyle.setDesign(context, if (what == "Expressive") DesignStyle.Expressive else DesignStyle.Classic) // E-ink sits on Classic's shapes, as BriefStyle.setLook puts it on
        look = what; night = dark
    }

    private fun shot(file: String) {
        val to = folder ?: return
        // the page, and over it the box that is open, if one is: it has a window of its own, which only its own node leads to
        fun isBox(n: androidx.compose.ui.semantics.SemanticsNode): Boolean = SemanticsProperties.IsDialog in n.config || n.children.any(::isBox)
        val roots = compose.onAllNodes(isRoot())
        val base = roots[roots.fetchSemanticsNodes().indexOfFirst { !isBox(it) }].captureToImage().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, true)
        val boxes = compose.onAllNodes(isDialog())
        val last = boxes.fetchSemanticsNodes().lastIndex
        if (last >= 0) boxes[last].captureToImage().asAndroidBitmap().let { top ->
            android.graphics.Canvas(base).drawBitmap(top, (base.width - top.width) / 2f, (base.height - top.height) / 2f, null)
        }
        File(to, "$file.png").outputStream().use { base.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** The texts on the screen that don't show whole. */
    private fun cut(): List<String> = compose.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().flatMap { root ->
        val out = mutableListOf<String>()
        fun walk(n: androidx.compose.ui.semantics.SemanticsNode) {
            val text = n.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }
            if (text != null) {
                val laid = mutableListOf<TextLayoutResult>()
                n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(laid)
                laid.firstOrNull()?.let { r -> if (r.lineCount > 0 && r.isLineEllipsized(r.lineCount - 1) || r.didOverflowHeight) out += text }
            }
            n.children.forEach(::walk)
        }
        walk(root)
        out
    }

    private val looks = listOf("Classic", "Expressive", "Eink")

    private fun each(label: String, content: @Composable () -> Unit, after: (tag: String) -> Unit = {}): List<String> {
        val cuts = mutableListOf<String>()
        for (dark in listOf(false, true)) for (l in looks) {
            wear(l, dark)
            compose.runOnIdle { name = label; page = content }
            compose.waitForIdle()
            val tag = "$label-$l-${if (dark) "dark" else "light"}"
            shot(tag)
            cuts += cut().map { "$tag: $it" }
            after(tag)
        }
        return cuts
    }

    @Test fun theMenusDayAndNight() {
        start()
        val cuts = each("menu", { Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.TopCenter) { Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.width(280.dp)) { Column { DayNightMenuRow() } } } })
        assertEquals(emptyList<String>(), cuts)
    }

    @Test fun theSettingsHeader() {
        start()
        val cuts = each("header-title", { Box(Modifier.fillMaxSize()) { PlainSettingsHeader("Settings", {}, "", {}, compact = false) } }) +
            each("header-compact", { Box(Modifier.fillMaxSize()) { PlainSettingsHeader("Settings", {}, "", {}, compact = true) } })
        assertEquals(emptyList<String>(), cuts)
    }

    @Test fun theWayBackToALooksOwnLook() {
        start()
        val cuts = each("reset", { Box(Modifier.fillMaxSize().padding(top = 40.dp)) { Column(Modifier.fillMaxWidth()) { OwnLookButton() } } }) { tag ->
            compose.onAllNodes(hasText("own look", substring = true))[0].performClick()
            compose.waitForIdle()
            shot("$tag-asks")
            compose.onNodeWithTextOrNull("Cancel")?.performClick()
            compose.waitForIdle()
        }
        assertEquals(emptyList<String>(), cuts)
    }

    /** Lede (26 Dec): how subreddits are read, as the reader sees it: without a key, with one, and when the month runs low. */
    @Test fun theRedditScreens() {
        fun feed(name: String) = Feed(id = "1$$name", name = name, url = "https://www.reddit.com/$name/.rss", groupId = "g", accountId = 1)
        fun kept(file: String, how: SharedPreferences.Editor.() -> Unit) = context.ledePrefs(file).edit(commit = true) { clear(); how() }
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val feeds = listOf("r/astronomy", "r/space", "r/worldnews").map(::feed)
        /** [used] of the key's checks; null: no key. */
        fun state(used: Int?, busyBy: String, more: String = "") = compose.runOnIdle {
            kept("lede_redlisten_key") { if (used != null) putString("key", "not-a-key").putInt("used", used).putInt("limit", 1_000).putInt("posts", used * 40).putLong("at", now) }
            kept("lede_reddit_routes") {
                putString("p r/space", """{"c":"Automatic","by":"OpenRss","ba":${now - hour / 5},"on":${now + hour / 2},"w":$now,"s":${now - 90 * hour}}""")
                putString("p r/worldnews", """{"c":"Automatic","busy":true,"by":"$busyBy","ba":${now - hour},"ra":${now - hour},"on":${now + hour / 2},"rp":2,"w":$now,"s":${now - 90 * hour}$more}""")
            }
            RedditRoutes.readAgain(context); Redlisten.readAgain(context)
        }
        val page: @Composable () -> Unit = { RedditPage({}, RedditViewModel.Followed(feeds, server = false)) }
        val sheet: @Composable () -> Unit = {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp)) {
                RedditFeedNotice(feeds[2])
                FeedSheetMix(feeds[2], {}, {}, {}, listOf(Group("g", "News", 1)), {}, {}, showGroup = true, readOnPhone = true, clear = "Clear articles" to {}, remove = "Unsubscribe" to {})
            }
        }
        val keyBox: @Composable () -> Unit = { Box(Modifier.fillMaxSize()) { RedlistenKeyDialog {} } }
        start()
        state(null, "OpenRss")
        val cuts = each("reddit-nokey", page) + each("reddit-sheet-nokey", sheet) +
            each("reddit-communities", { Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 32.dp)) { CommunityChips("Reddit") {}; RedditHome() } }) +
            each("reddit-keybox", keyBox)
        state(null, "OpenRss", ",\"om\":${now - 48 * 24 * hour},\"st\":3")
        val stuck = each("reddit-stuck", page) + each("reddit-sheet-stuck", sheet)
        state(null, "", ",\"d\":true,\"g\":${now + hour / 2}")
        val down = each("reddit-down", page) + each("reddit-sheet-down", sheet)
        state(312, "Redlisten")
        val more = each("reddit-key", page) + each("reddit-sheet-key", sheet) + each("reddit-keybox-added", keyBox)
        state(861, "Redlisten")
        val low = each("reddit-low", page)
        state(1_000, "OpenRss")
        val out = each("reddit-usedup", page) + each("reddit-sheet-usedup", sheet)
        listOf("lede_redlisten_key", "lede_reddit_routes").forEach { kept(it) {} }
        RedditRoutes.readAgain(context); Redlisten.readAgain(context)
        assertEquals(emptyList<String>(), cuts + stuck + down + more + low + out)
    }

    @Test fun thePagesHeAskedAbout() {
        assumeTrue("only to be looked at", folder != null)
        start()
        compose.mainClock.autoAdvance = false
        val out = mutableListOf<String>()
        for (dark in listOf(false, true)) for (l in looks) {
            wear(l, dark)
            for ((label, content) in listOf<Pair<String, @Composable () -> Unit>>(
                "opening" to { OpeningPage {} },
                "bars" to { BottomBarPage {} },
                "colour" to { ColorAndStylePage({}, {}, {}, {}, {}, {}) },
                "feedsoptions" to { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 40.dp)) { FeedsPageHoldOptions() } },
            )) {
                compose.runOnIdle { name = label; page = content }
                compose.waitForIdle()
                compose.mainClock.advanceTimeBy(1_800)
                compose.waitForIdle()
                val tag = "page-$label-$l-${if (dark) "dark" else "light"}"
                shot(tag)
                out += cut().map { "$tag: $it" }
                // the other half of Bar & buttons, and further down in both long pages
                if (label == "bars") {
                    compose.onNodeWithTextOrNull("Article page")?.performSemanticsAction(SemanticsActions.OnClick)
                    compose.waitForIdle() // the change is taken note of first; only then do the frames of a standing clock draw it
                    compose.mainClock.advanceTimeBy(1_200)
                    compose.waitForIdle()
                    shot("$tag-article")
                    out += cut().map { "$tag-article: $it" }
                }
                if (label == "feedsoptions") {
                    compose.onNodeWithTextOrNull(context.getString(R.string.lede_t_on_tablets_and_foldables))?.performSemanticsAction(SemanticsActions.OnClick)
                    compose.waitForIdle()
                    compose.mainClock.advanceTimeBy(600)
                    compose.waitForIdle()
                    compose.mainClock.autoAdvance = true // scrolling needs a clock that runs; nothing on this page moves for ever
                    compose.onNodeWithTextOrNull("Feeds page on wide screens")?.performScrollTo()
                    compose.waitForIdle()
                    compose.mainClock.autoAdvance = false
                    compose.waitForIdle()
                    shot("$tag-below")
                }
            }
        }
        println("CUT " + out.distinct().joinToString(" | "))
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onNodeWithTextOrNull(text: String) =
        onAllNodesWithText(text).let { all -> if (all.fetchSemanticsNodes().isEmpty()) null else all[0] }
}
