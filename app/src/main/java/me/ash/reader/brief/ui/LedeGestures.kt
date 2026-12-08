package me.ash.reader.brief.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown

/** Lede: what pulling down (or up) on an article does. */
enum class PullAction(val label: String) {
    Article("Previous / next article"),
    Summary("AI summary"),
    FullText("Fetch full article"),
    Browser("Open in browser"),
    Off("Nothing"),
}

/** Lede: the page shown when the app starts. */
enum class StartPage(val label: String) { Feeds("Feeds"), Discover("Discover"), Front("Front page") }

/** Lede: where the floating "Mark as read" button sits on the list. */
enum class MarkReadFab(val label: String) { Off("Off"), Left("Left"), Right("Right") }

/** Lede: how Briefing opens from the end of the Feeds list (roadmap item 6). */
enum class BriefingFromFeeds(val label: String, val desc: String) {
    Swipe("Swipe up", "Swipe up past the end of the Feeds list"),
    Button("Small button", "A small Front page button at the end of the Feeds list"),
}

/** Lede: how For you opens from Feeds. */
enum class ForYouFromFeeds(val label: String, val desc: String) {
    Swipe("Swipe past All", "Keep swiping left on the All page"),
    Button("Button", "A compass button in the Feeds top bar"),
}

/** Lede: extra gesture settings (haptic feedback, reopening the last article on start). */
object LedeGestures {
    var haptics by mutableStateOf(true)
        private set
    var restoreLast by mutableStateOf(false)
        private set
    /** Swipe left or right on an article for the next or previous one. Off by default. */
    var swipeArticles by mutableStateOf(false)
        private set
    /** Lede: the next article's card at the end of each article. On by default. */
    var showUpNext by mutableStateOf(true)
        private set
    /** Set by the article page: true = next article, false = previous. */
    var onSwipeArticle: ((Boolean) -> Unit)? = null


    /** Lede: the article change in progress came from a pull (it keeps the vertical move). */
    var pullChange: Boolean = false

    /** Lede: the article that was turned to sideways, so its content arriving only cross-fades. */
    var sidewaysArticle: String? = null

    /** Lede: the article on screen and whether there is one next (true) or before it (false). */
    var currentArticle: String? = null
    var canSwipe: (Boolean) -> Boolean = { false }

    /**
     * Lede: the page turn. [pageX] is how far the article is moved sideways (px); the next or
     * previous article is drawn right beside it ([ArticlePageTurn]). [pageRequest] asks the page
     * turn to settle: let go after a drag (with its speed), or turn by a button.
     */
    var pageX by androidx.compose.runtime.mutableFloatStateOf(0f)
    var dragging by mutableStateOf(false)
    var pageRequest by mutableStateOf<PageRequest?>(null)

    /** Lede: the page is still sliding to its place (a new drag waits only for this). */
    var turning by mutableStateOf(false)

    /** Lede: the next article change is the end of a page turn: no animation of its own. */
    var instantChange: Boolean = false

    sealed interface PageRequest {
        data class Release(val velocity: Float, val turn: Boolean?) : PageRequest
        data class Turn(val next: Boolean) : PageRequest
    }


    /** Lede: set by the article's web view when the touch starts on something that scrolls sideways. */
    @Volatile var flickBlocked: Boolean = false
    var pullDown by mutableStateOf(PullAction.Article)
        private set
    var pullUp by mutableStateOf(PullAction.Article)
        private set
    var markReadFab by mutableStateOf(MarkReadFab.Off)
        private set
    var briefingFromFeeds by mutableStateOf(BriefingFromFeeds.Swipe)
        private set
    var forYouFromFeeds by mutableStateOf(ForYouFromFeeds.Swipe)
        private set
    /** Lede (Hidden settings): no Briefing at all from Feeds (no swipe, no pill, no top-bar icon). */
    var hideBriefing by mutableStateOf(false)
        private set
    /** Lede (owner, 8 Dec): no sort button in the Feeds top bar; holding the expand-all button still opens the sort menu. */
    var hideSortButton by mutableStateOf(false)
        private set
    /** Lede (Hidden settings): no For You at all from Feeds (no swipe, no top-bar icon). */
    var hideForYou by mutableStateOf(false)
        private set
    /** Lede: the page shown when the app starts (Discover and the Front page open over Feeds). */
    var startPage by mutableStateOf(StartPage.Feeds)
        private set
    private var ready = false

    fun init(context: Context) {
        if (ready) return
        ready = true
        val p = prefs(context)
        haptics = p.getBoolean("haptics", true)
        restoreLast = p.getBoolean("restoreLast", false)
        swipeArticles = p.getBoolean("swipeArticles", false)
        showUpNext = p.getBoolean("showUpNext", true)
        pullDown = runCatching { PullAction.valueOf(p.getString("pullDown", null)!!) }.getOrDefault(PullAction.Article)
        pullUp = runCatching { PullAction.valueOf(p.getString("pullUp", null)!!) }.getOrDefault(PullAction.Article)
        markReadFab = runCatching { MarkReadFab.valueOf(p.getString("markReadFab", null)!!) }.getOrDefault(MarkReadFab.Off)
        briefingFromFeeds = runCatching { BriefingFromFeeds.valueOf(p.getString("briefingFromFeeds", null)!!) }.getOrDefault(BriefingFromFeeds.Swipe)
        forYouFromFeeds = runCatching { ForYouFromFeeds.valueOf(p.getString("forYouFromFeeds", null)!!) }.getOrDefault(ForYouFromFeeds.Swipe)
        // Lede: "Neither" used to be a Gestures choice; it is now "Hide Briefing" in Hidden settings.
        hideSortButton = p.getBoolean("hideSortButton", false)
        hideBriefing = p.getBoolean("hideBriefing", p.getString("briefingFromFeeds", null) == "Off")
        hideForYou = p.getBoolean("hideForYou", false)
        startPage = runCatching { StartPage.valueOf(p.getString("startPage", null)!!) }.getOrDefault(StartPage.Feeds)
    }

    fun setStartPage(context: Context, s: StartPage) { startPage = s; prefs(context).edit { putString("startPage", s.name) } }

    fun setHaptics(context: Context, on: Boolean) { haptics = on; prefs(context).edit { putBoolean("haptics", on) } }
    fun setPullDown(context: Context, a: PullAction) { pullDown = a; prefs(context).edit { putString("pullDown", a.name) } }
    fun setPullUp(context: Context, a: PullAction) { pullUp = a; prefs(context).edit { putString("pullUp", a.name) } }
    fun setBriefingFromFeeds(context: Context, b: BriefingFromFeeds) { briefingFromFeeds = b; prefs(context).edit { putString("briefingFromFeeds", b.name) } }
    fun setForYouFromFeeds(context: Context, b: ForYouFromFeeds) { forYouFromFeeds = b; prefs(context).edit { putString("forYouFromFeeds", b.name) } }
    fun setHideSortButton(context: Context, on: Boolean) { hideSortButton = on; prefs(context).edit { putBoolean("hideSortButton", on) } }
    fun setHideBriefing(context: Context, on: Boolean) { hideBriefing = on; prefs(context).edit { putBoolean("hideBriefing", on) } }
    fun setHideForYou(context: Context, on: Boolean) { hideForYou = on; prefs(context).edit { putBoolean("hideForYou", on) } }
    fun setMarkReadFab(context: Context, f: MarkReadFab) { markReadFab = f; prefs(context).edit { putString("markReadFab", f.name) } }
    fun setShowUpNext(context: Context, on: Boolean) { showUpNext = on; prefs(context).edit { putBoolean("showUpNext", on) } }
    fun setSwipeArticles(context: Context, on: Boolean) { swipeArticles = on; prefs(context).edit { putBoolean("swipeArticles", on) } }
    fun setRestoreLast(context: Context, on: Boolean) { restoreLast = on; prefs(context).edit { putBoolean("restoreLast", on) } }

    /** The article open now (kept so it can be reopened when the app starts), or null. */
    fun lastArticle(context: Context): String? = prefs(context).getString("lastArticle", null)
    fun setLastArticle(context: Context, id: String?) = prefs(context).edit { putString("lastArticle", id) }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("lede_gestures", Context.MODE_PRIVATE)
}

/**
 * Lede: the sideways page turn between articles, watched over the whole article (headline, summary
 * and body, in either renderer). It only looks at the touch and never takes it, so scrolling,
 * selecting text and tapping links work as before. Once the finger moves clearly sideways the page
 * follows it, with the next or previous article beside it; let go past a third of the screen, or
 * with a quick flick, and the page turns. Not from the screen edges (the system's back gesture), nor
 * on a wide table or a carousel that scrolls sideways itself.
 */
fun androidx.compose.ui.Modifier.articleFlick(): androidx.compose.ui.Modifier =
    this.then(androidx.compose.ui.Modifier.pointerInput(Unit) {
        val pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = pass)
            LedeGestures.flickBlocked = false
            val edge = 32.dp.toPx()
            if (!LedeGestures.swipeArticles || LedeGestures.turning ||
                down.position.x < edge || down.position.x > size.width - edge) return@awaitEachGesture
            // Lede: the article this watches moves with the drag (its graphicsLayer follows pageX), so
            // touch positions arrive in a frame that slides along with the finger. Adding the page's own
            // offset back gives where the finger really is on the screen; without it the page moved at
            // half the finger's speed and a long swipe measured as a short one (and didn't turn).
            fun onScreen(p: androidx.compose.ui.geometry.Offset) = androidx.compose.ui.geometry.Offset(p.x + LedeGestures.pageX, p.y)
            val start = onScreen(down.position)
            val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
            tracker.addPosition(down.uptimeMillis, start)
            var end = start
            var fingers = 1
            var sideways = false
            // Lede: decide early, at about half the system's touch slop (~4dp), so the page moves
            // under even a short swipe, as in Smart RSS.
            val slop = viewConfiguration.touchSlop * 0.5f
            while (true) {
                val event = awaitPointerEvent(pass)
                fingers = maxOf(fingers, event.changes.count { it.pressed })
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                end = onScreen(change.position)
                tracker.addPosition(change.uptimeMillis, end)
                if (!change.pressed) break
                val mx = end.x - start.x
                val my = end.y - start.y
                // Lede: one decision, early (half the touch slop):
                // clearly sideways (more than 1.2 times as far across as up or down) turns pages;
                // anything else is the article's scroll and this drag stops watching.
                if (!sideways && kotlin.math.hypot(mx, my) > slop) {
                    if (fingers == 1 && !LedeGestures.flickBlocked && kotlin.math.abs(mx) > kotlin.math.abs(my) * 1.2f) {
                        sideways = true
                        LedeGestures.dragging = true
                    } else return@awaitEachGesture
                }
                if (sideways) {
                    // Lede: from here the drag is the page turn's alone: taking the touch stops the
                    // article from also scrolling up or down (and the pull-to-load from reacting),
                    // the way a pager owns a sideways drag in Smart RSS.
                    event.changes.forEach { it.consume() }
                    // A little resistance when there's no article on that side. The page sits under
                    // the finger from the first move (nothing held back for the slop).
                    val move = mx
                    LedeGestures.pageX = if (LedeGestures.canSwipe(move < 0)) move else move * 0.25f
                }
            }
            if (!sideways) return@awaitEachGesture
            LedeGestures.dragging = false
            val v = tracker.calculateVelocity().x
            val dx = end.x - start.x
            val next = dx < 0
            // Brief You (Lede): a deliberate turn: past a quarter of the screen, or a clear flick that way.
            val fast = kotlin.math.abs(v) > 1100f && (v < 0) == next
            val far = kotlin.math.abs(dx) > size.width * 0.25f
            val turn = fingers == 1 && !LedeGestures.flickBlocked && (fast || far) && LedeGestures.canSwipe(next)
            LedeGestures.turning = true
            LedeGestures.pageRequest = LedeGestures.PageRequest.Release(v, if (turn) next else null)
        }
    })

/** Lede: moves the article on screen with the page turn ([LedeGestures.pageX]). */
fun articleDragFollow(articleId: String?): androidx.compose.ui.Modifier =
    androidx.compose.ui.Modifier.graphicsLayer {
        translationX = if (articleId != null && articleId == LedeGestures.currentArticle) LedeGestures.pageX else 0f
    }
