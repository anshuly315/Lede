package me.ash.reader.brief.tour

import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.ui.draw.drawBehind
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.layout.fillMaxHeight // Lede (adaptive UI)
import androidx.compose.foundation.verticalScroll // Lede (adaptive UI)
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import kotlinx.coroutines.launch
import me.ash.reader.brief.backup.ledePrefs
import android.os.Handler
import android.os.Looper
import me.ash.reader.brief.brand.LogoAnchor
import me.ash.reader.brief.looks.NotificationAsk

/**
 * Lede: the what's-new tour (roadmap item 20; owner's pick, 28 Nov). Full-screen pages: story-style
 * bars at the top, "What's new in Lede" and Skip, a big picture of the feature (moving where it
 * helps), a kicker, a serif headline and one short paragraph; "Show me" jumps to the feature and
 * Next / Done move on. Shown once after an update per [WHATS_NEW_ID]; Settings → About → "What's new
 * in Lede" shows it again. The first-run tour is BriefTour.
 */
object LedeTour {

    enum class Art { ForYou, Briefing, Summary, Voices, Accounts, Topics, Looks, Backup, Triage, Hold }
    /** Where "Show me" goes (the Feeds page picks it up). */
    enum class Target { ForYou, Briefing, AddAccount, ColorAndStyle, HelpAndInfo, AddFeeds, Subreddit } // Lede (9 Dec): What's new's Try it opens settings pages too

    data class Card(val art: Art, val kicker: String, val title: String, val text: String, val target: Target? = null)

    // Lede (owner, 8 Dec): brought up to date with what the December builds added. Change WHATS_NEW_ID with it,
    // so people who saw the last set see this one once.
    val whatsNew = listOf(
        Card(Art.Accounts, "Sync", "Your feeds, wherever they live", "Keep them on this phone, or sign in to your own server (FreshRSS, Miniflux and others) or a reader service. Settings → Refresh & accounts → Add an account."),
        Card(Art.Topics, "Add feeds", "Topics, countries, interests", "Add feeds has topic pages and feeds by country. Take the tour again in Help & info to pick from fifty interests, each a folder of feeds you can untick."),
        Card(Art.Briefing, "Front page", "Trending across your sites", "Swipe up at the end of your feeds: today’s stories, who covers them, what is trending today and this week, and Ask AI.", Target.Briefing),
        Card(Art.ForYou, "Discover", "A quieter Discover", "One line for your topics and an options sheet for edition, order and following a search as a feed. Swipe past All to open it.", Target.ForYou),
        Card(Art.Looks, "Look", "Expressive, Classic, E-ink", "Each look now carries through shapes, motion, menus and fonts. Pick one in Settings → Colour & style; ten more reading fonts are there too."),
        Card(Art.Backup, "Backup", "An online copy, and your stars", "Turn on Online copy and your phone’s Google backup keeps the newest Lede backup. Starred articles export as Markdown, CSV or JSON."),
    )

    /**
     * Lede (owner, 9 Dec): "What Lede can do": after the first-run tour (instead of What's new), and from
     * Settings → Help & info. One card per feature, each with a one-line example.
     */
    val whatLedeCanDo = listOf(
        Card(Art.Briefing, "Front page", "Today across your sites", "Swipe up at the end of your feeds: the day’s stories, who covers them and what is trending.", Target.Briefing),
        Card(Art.ForYou, "Discover", "Stories beyond your feeds", "Swipe past All: one line of topics, an edition, and any search kept as a feed.", Target.ForYou),
        Card(Art.Summary, "AI summaries and Ask AI", "Sum it up, on this phone", "Tap the sparkle on a story for a summary; hold it to pick the style. Ask AI answers from your feeds."),
        Card(Art.Triage, "Triage", "Clear a backlog, one card at a time", "Swipe right to mark a story read, left to star it, up to open it and down to skip."),
        Card(Art.Voices, "Read aloud", "Listen while you walk", "Press play on any story; pick a voice, a speed and a sleep timer."),
        Card(Art.Backup, "Offline copies and backup", "Your reading, kept safe", "Stories are saved to read offline; Back up everything moves feeds, stars and settings to a new phone."),
        Card(Art.Looks, "Looks", "Expressive, Classic, E-ink", "Change the whole app’s shapes, motion and colours in Settings → Color & style."),
        Card(Art.Hold, "Hold for more", "Most things do more when held", "Hold a story for save, share and mark read; hold a dotted word in Settings for its hidden options."),
    )

    var cards by mutableStateOf<List<Card>>(emptyList())
        private set

    /** The heading over the cards: What's new, or What Lede can do. */
    var heading by mutableStateOf("What’s new in Lede")
        private set

    /** Set by "Show me"; the Feeds page opens it and clears this. */
    var showMe by mutableStateOf<Target?>(null)

    /** Called once per launch, after the opening animation. */
    fun checkOnLaunch(context: Context) {
        val p = prefs(context)
        val info = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
        val fresh = info != null && info.firstInstallTime == info.lastUpdateTime
        // Lede (owner, 9 Dec): What's new is now its own page (WhatsNew.kt): every release since the last one
        // seen, five highlights with Try it, the rest behind See all. A fresh install gets the first-run tour.
        WhatsNew.checkOnLaunch(context, fresh)
    }

    /** Settings → About → What's new. */
    fun showWhatsNew() = WhatsNew.open()

    /** After the first-run tour, and Settings → Help & info → What Lede can do. */
    fun showFeatures() { heading = "What Lede can do"; cards = whatLedeCanDo }

    fun dismiss() {
        cards = emptyList()
        if (firstRunTour) {
            firstRunTour = false
            // The notification request was held back for this tour; it comes a moment after the tour has gone.
            Handler(Looper.getMainLooper()).postDelayed({ NotificationAsk.ask() }, 1500L)
        }
    }

    /**
     * Lede (owner, 24 Dec: "yes play it once after the first-run pages"): until now nothing opened Everything Lede
     * does by itself, so a new install only saw it by going to Help & info. A first start that was not a restored
     * backup now leaves a note here; once its ending has played out over Feeds the tour opens, once, with Skip on
     * every page. The note is kept on the phone, so an app closed before the tour showed still shows it next time.
     * Updates are not touched: they keep showing What's new.
     */
    var afterFirstStart by mutableStateOf(false)
        private set
    private var firstRunTour = false
    private const val DUE = "tour_after_first_start"

    /**
     * Lede (owner, 24 Dec, pick 4): a new reader landed on Feeds with a tip line, the backup card, the tour and the
     * notification request all at once. While the tour is still owed or open, the page's tips wait.
     */
    val holdsTips: Boolean get() = afterFirstStart || cards.isNotEmpty()

    /** The first start has just finished (FirstStart.finishFirstStart). */
    fun planAfterFirstStart(context: Context) {
        prefs(context).edit().putBoolean(DUE, true).apply()
        afterFirstStart = true
    }

    /** Once per launch: a tour still owed from a first start that was cut short. */
    fun loadPlan(context: Context) { if (prefs(context).getBoolean(DUE, false)) afterFirstStart = true }

    /** Feeds is showing and the first start's ending is over: the tour, this once. */
    fun playAfterFirstStart(context: Context) {
        prefs(context).edit().remove(DUE).apply()
        afterFirstStart = false
        firstRunTour = true
        showFeatures()
    }

    private fun prefs(context: Context) = context.applicationContext.ledePrefs("lede_tour")
}


/** Draws the tour over the app while it has pages. */
@Composable
fun LedeTourHost() {
    // Lede (8 Dec, seen on the phone): not over the first-run pages (an install whose data was cleared counted as an update).
    val cards = if (LogoAnchor.away) emptyList() else LedeTour.cards
    AnimatedVisibility(
        visible = cards.isNotEmpty(),
        enter = fadeIn() + slideInVertically { it / 12 },
        exit = fadeOut() + slideOutVertically { it / 12 },
    ) {
        val shown = remember(cards.isNotEmpty()) { cards }
        if (shown.isEmpty()) return@AnimatedVisibility
        // Lede (owner, 23 Dec: "build the tour"): Everything Lede does is the nine-page tour (LedeTourPages.kt).
        // Lede (owner, 24 Dec, pick 15): the card tour it replaced is gone; nothing had opened it since.
        LedeTourPages(onShowMe = { LedeTour.showMe = it; LedeTour.dismiss() }) { LedeTour.dismiss() }
    }
}
