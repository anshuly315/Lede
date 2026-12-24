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
import me.ash.reader.brief.backup.ledePrefs
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.util.VelocityTracker
import me.ash.reader.brief.ui.style.BriefStyle

/**
 * Lede: what a swipe left or right, or a pull down (or up) on an article does. [Article] (next or
 * previous article) is offered for the sideways swipes only (owner, 12 Dec: pulls no longer change
 * article).
 */
enum class PullAction(val label: String) {
    Article("Next / previous article"),
    Star("Star / unstar"),
    UnreadBack("Mark unread & back to list"),
    Back("Back to list"),
    Share("Share"),
    Browser("Open in browser"),
    Summary("AI summary"),
    FullText("Full article"),
    Listen("Listen (read aloud)"),
    Translate("Translate"),
    Off("Nothing");

    companion object {
        /** The choices for a pull (up or down): everything but changing article. */
        val forPulls get() = entries.filter { it != Article }
    }
}

/** Lede: the page shown when the app starts. */
enum class StartPage(val label: String) { Feeds("Feeds"), Discover("Discover"), Front("Front page") }

/** Lede: where the floating "Mark as read" button sits on the list. */
enum class MarkReadFab(val label: String) { Off("Off"), Left("Left"), Right("Right") }

/** Lede: how Briefing opens from the end of the Feeds list (roadmap item 6). */
enum class BriefingFromFeeds(val label: String, val desc: String) {
    Swipe("Swipe up", "Swipe up past the end of the Feeds list"),
    // Lede (owner, 23 Dec: "this open front page small button in bottom even its a button on the top"): choosing the
    // button put one in the Feeds top bar and a second, small one at the end of the list. Only the top one is left.
    Button("Button", "A Front page button in the Feeds top bar"),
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
    /** Lede (12 Dec): what a swipe left (towards the next article) and a swipe right do. */
    var swipeLeft by mutableStateOf(PullAction.Article)
        private set
    var swipeRight by mutableStateOf(PullAction.Article)
        private set
    /** A sideways swipe does something (either way). */
    val swipeOn: Boolean get() = swipeLeft != PullAction.Off || swipeRight != PullAction.Off
    /** A sideways swipe turns to another article (either way): the pages beside are drawn. */
    val swipeArticles: Boolean get() = swipeLeft == PullAction.Article || swipeRight == PullAction.Article
    /** What the swipe towards the next article ([next], to the left) or the previous one does. */
    fun swipeAction(next: Boolean): PullAction = if (next) swipeLeft else swipeRight

    /**
     * Lede: a sideways swipe set to an action (not to another article): the action being dragged
     * ([actionSwipe], null when none), and whether it is past the line that fires it on release.
     * The page moves a little ([pageX]) and springs back; [onGestureAction] (set by the article page)
     * runs the action.
     */
    var actionSwipe by mutableStateOf<PullAction?>(null)
    var actionArmed by mutableStateOf(false)
    var onGestureAction: ((PullAction) -> Unit)? = null
    var pendingAction: PullAction? = null
    const val ACTION_LINE_DP = 72f
    /** Lede: the next article's card at the end of each article. On by default. */
    var showUpNext by mutableStateOf(true)
        private set
    /** Lede (owner, 13 Dec): two fingers swiped down over an article flip Day ↔ Night. Off by default. */
    var twoFingerTheme by mutableStateOf(false)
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
    var pullDown by mutableStateOf(PullAction.Summary)
        private set
    var pullUp by mutableStateOf(PullAction.Back)
        private set
    var markReadFab by mutableStateOf(MarkReadFab.Off)
        private set
    // Lede (owner, 23 Dec): E-ink opens the Front page and Discover with buttons, not swipes, until a choice is made
    // here (a swipe draws many frames, which an E-ink screen shows badly). A picked value always wins.
    private var briefingStored by mutableStateOf(BriefingFromFeeds.Swipe)
    private var briefingPicked by mutableStateOf(false)
    val briefingFromFeeds: BriefingFromFeeds
        get() = if (!briefingPicked && BriefStyle.paper) BriefingFromFeeds.Button else briefingStored
    private var forYouStored by mutableStateOf(ForYouFromFeeds.Swipe)
    private var forYouPicked by mutableStateOf(false)
    val forYouFromFeeds: ForYouFromFeeds
        get() = if (!forYouPicked && BriefStyle.paper) ForYouFromFeeds.Button else forYouStored
    /** Lede (Hidden settings): no Briefing at all from Feeds (no swipe, no pill, no top-bar icon). */
    var hideBriefing by mutableStateOf(false)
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
        swipeLeft = runCatching { PullAction.valueOf(p.getString("swipeLeft", null)!!) }.getOrDefault(PullAction.Article)
        swipeRight = runCatching { PullAction.valueOf(p.getString("swipeRight", null)!!) }.getOrDefault(PullAction.Article)
        showUpNext = p.getBoolean("showUpNext", true)
        twoFingerTheme = p.getBoolean("twoFingerTheme", false)
        // Lede (12 Dec): a pull no longer changes article; one saved as that becomes Nothing.
        pullDown = runCatching { PullAction.valueOf(p.getString("pullDown", null)!!) }.getOrDefault(PullAction.Summary).let { if (it == PullAction.Article) PullAction.Off else it }
        pullUp = runCatching { PullAction.valueOf(p.getString("pullUp", null)!!) }.getOrDefault(PullAction.Back).let { if (it == PullAction.Article) PullAction.Off else it }
        markReadFab = runCatching { MarkReadFab.valueOf(p.getString("markReadFab", null)!!) }.getOrDefault(MarkReadFab.Off)
        briefingPicked = p.contains("briefingFromFeeds"); forYouPicked = p.contains("forYouFromFeeds")
        briefingStored = runCatching { BriefingFromFeeds.valueOf(p.getString("briefingFromFeeds", null)!!) }.getOrDefault(BriefingFromFeeds.Swipe)
        forYouStored = runCatching { ForYouFromFeeds.valueOf(p.getString("forYouFromFeeds", null)!!) }.getOrDefault(ForYouFromFeeds.Swipe)
        // Lede: "Neither" used to be a Gestures choice; it is now "Hide Briefing" in Hidden settings.
        hideBriefing = p.getBoolean("hideBriefing", p.getString("briefingFromFeeds", null) == "Off")
        hideForYou = p.getBoolean("hideForYou", false)
        startPage = runCatching { StartPage.valueOf(p.getString("startPage", null)!!) }.getOrDefault(StartPage.Feeds)
    }

    fun setStartPage(context: Context, s: StartPage) { startPage = s; prefs(context).edit { putString("startPage", s.name) } }

    fun setHaptics(context: Context, on: Boolean) { haptics = on; prefs(context).edit { putBoolean("haptics", on) } }
    fun setPullDown(context: Context, a: PullAction) { pullDown = a; prefs(context).edit { putString("pullDown", a.name) } }
    fun setPullUp(context: Context, a: PullAction) { pullUp = a; prefs(context).edit { putString("pullUp", a.name) } }
    fun setBriefingFromFeeds(context: Context, b: BriefingFromFeeds) { briefingStored = b; briefingPicked = true; prefs(context).edit { putString("briefingFromFeeds", b.name) } }
    fun setForYouFromFeeds(context: Context, b: ForYouFromFeeds) { forYouStored = b; forYouPicked = true; prefs(context).edit { putString("forYouFromFeeds", b.name) } }
    fun setHideBriefing(context: Context, on: Boolean) { hideBriefing = on; prefs(context).edit { putBoolean("hideBriefing", on) } }
    fun setHideForYou(context: Context, on: Boolean) { hideForYou = on; prefs(context).edit { putBoolean("hideForYou", on) } }
    fun setMarkReadFab(context: Context, f: MarkReadFab) { markReadFab = f; prefs(context).edit { putString("markReadFab", f.name) } }
    fun setShowUpNext(context: Context, on: Boolean) { showUpNext = on; prefs(context).edit { putBoolean("showUpNext", on) } }
    fun setTwoFingerTheme(context: Context, on: Boolean) { twoFingerTheme = on; prefs(context).edit { putBoolean("twoFingerTheme", on) } }
    fun setSwipeLeft(context: Context, a: PullAction) { swipeLeft = a; prefs(context).edit { putString("swipeLeft", a.name) } }
    fun setSwipeRight(context: Context, a: PullAction) { swipeRight = a; prefs(context).edit { putString("swipeRight", a.name) } }
    fun setRestoreLast(context: Context, on: Boolean) { restoreLast = on; prefs(context).edit { putBoolean("restoreLast", on) } }

    /** The article open now (kept so it can be reopened when the app starts), or null. */
    fun lastArticle(context: Context): String? = prefs(context).getString("lastArticle", null)
    fun setLastArticle(context: Context, id: String?) = prefs(context).edit { putString("lastArticle", id) }

    private fun prefs(context: Context) = context.applicationContext.ledePrefs("lede_gestures")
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
        val pass = PointerEventPass.Initial
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = pass)
            LedeGestures.flickBlocked = false
            val edge = 32.dp.toPx()
            if (!LedeGestures.swipeOn || LedeGestures.turning ||
                down.position.x < edge || down.position.x > size.width - edge) return@awaitEachGesture
            // Lede: the article this watches moves with the drag (its graphicsLayer follows pageX), so
            // touch positions arrive in a frame that slides along with the finger. Adding the page's own
            // offset back gives where the finger really is on the screen; without it the page moved at
            // half the finger's speed and a long swipe measured as a short one (and didn't turn).
            fun onScreen(p: Offset) = Offset(p.x + LedeGestures.pageX, p.y)
            val start = onScreen(down.position)
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, start)
            var end = start
            var fingers = 1
            var sideways = false
            var actionDir = 0f // Lede: -1 or 1 while a swipe set to an action is dragged, else 0
            val line = LedeGestures.ACTION_LINE_DP.dp.toPx()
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
                        // Lede (12 Dec): what this way of swiping does: nothing (let the page have the
                        // touch), another article (the page turn), or an action (a short pull and back).
                        val action = LedeGestures.swipeAction(mx < 0)
                        if (action == PullAction.Off) return@awaitEachGesture
                        actionDir = if (action == PullAction.Article) 0f else kotlin.math.sign(mx)
                        LedeGestures.actionSwipe = action.takeIf { it != PullAction.Article }
                        LedeGestures.actionArmed = false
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
                    if (actionDir != 0f) {
                        // An action: the page follows at half speed, only the way it started, up to a
                        // little past the line.
                        val m = if (kotlin.math.sign(move) == actionDir) move * 0.5f else 0f
                        LedeGestures.pageX = m.coerceIn(-line * 1.3f, line * 1.3f)
                        LedeGestures.actionArmed = kotlin.math.abs(LedeGestures.pageX) >= line
                    } else {
                        val turns = LedeGestures.swipeAction(move < 0) == PullAction.Article && LedeGestures.canSwipe(move < 0)
                        LedeGestures.pageX = if (turns) move else move * 0.25f
                    }
                }
            }
            if (!sideways) return@awaitEachGesture
            LedeGestures.dragging = false
            if (actionDir != 0f) {
                // Lede: past the line on release runs the action; the page springs back either way.
                val action = LedeGestures.actionSwipe
                // It runs once the page is back in place (see ArticlePageTurn), so an action that leaves
                // the page (back to the list) doesn't cut the spring short.
                LedeGestures.pendingAction = if (fingers == 1 && LedeGestures.actionArmed) action else null
                LedeGestures.turning = true
                LedeGestures.pageRequest = LedeGestures.PageRequest.Release(0f, null)
                return@awaitEachGesture
            }
            val v = tracker.calculateVelocity().x
            val dx = end.x - start.x
            val next = dx < 0
            // Brief You (Lede): a deliberate turn: past a quarter of the screen, or a clear flick that way.
            val fast = kotlin.math.abs(v) > 1100f && (v < 0) == next
            val far = kotlin.math.abs(dx) > size.width * 0.25f
            val turn = fingers == 1 && !LedeGestures.flickBlocked && (fast || far) && LedeGestures.swipeAction(next) == PullAction.Article && LedeGestures.canSwipe(next)
            LedeGestures.turning = true
            LedeGestures.pageRequest = LedeGestures.PageRequest.Release(v, if (turn) next else null)
        }
    })

/** Lede: moves the article on screen with the page turn ([LedeGestures.pageX]). */
fun articleDragFollow(articleId: String?): androidx.compose.ui.Modifier =
    androidx.compose.ui.Modifier.graphicsLayer {
        translationX = if (articleId != null && articleId == LedeGestures.currentArticle) LedeGestures.pageX else 0f
    }
