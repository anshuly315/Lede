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
    /** Set by the article page: true = next article, false = previous. */
    var onSwipeArticle: ((Boolean) -> Unit)? = null

    /** Lede: set by a sideways flick (true = next), so the article change slides sideways; read once. */
    var lastSwipeNext: Boolean? = null

    /** Lede: the article change in progress came from a pull (it keeps the vertical move). */
    var pullChange: Boolean = false

    /** Lede: the article that was turned to sideways, so its content arriving only cross-fades. */
    var sidewaysArticle: String? = null

    /** Lede: the article on screen and whether there is one next (true) or before it (false). */
    var currentArticle: String? = null
    var canSwipe: (Boolean) -> Boolean = { false }

    /** Lede: the sideways drag the article follows (in px), whose article, and whether it was let go. */
    var dragX by androidx.compose.runtime.mutableFloatStateOf(0f)
    var dragArticle by mutableStateOf<String?>(null)
    var dragging by mutableStateOf(false)
    var dragTurned by mutableStateOf(false)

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
    /** Lede (Hidden settings): no For You at all from Feeds (no swipe, no top-bar icon). */
    var hideForYou by mutableStateOf(false)
        private set
    private var ready = false

    fun init(context: Context) {
        if (ready) return
        ready = true
        val p = prefs(context)
        haptics = p.getBoolean("haptics", true)
        restoreLast = p.getBoolean("restoreLast", false)
        swipeArticles = p.getBoolean("swipeArticles", false)
        pullDown = runCatching { PullAction.valueOf(p.getString("pullDown", null)!!) }.getOrDefault(PullAction.Article)
        pullUp = runCatching { PullAction.valueOf(p.getString("pullUp", null)!!) }.getOrDefault(PullAction.Article)
        markReadFab = runCatching { MarkReadFab.valueOf(p.getString("markReadFab", null)!!) }.getOrDefault(MarkReadFab.Off)
        briefingFromFeeds = runCatching { BriefingFromFeeds.valueOf(p.getString("briefingFromFeeds", null)!!) }.getOrDefault(BriefingFromFeeds.Swipe)
        forYouFromFeeds = runCatching { ForYouFromFeeds.valueOf(p.getString("forYouFromFeeds", null)!!) }.getOrDefault(ForYouFromFeeds.Swipe)
        // Lede: "Neither" used to be a Gestures choice; it is now "Hide Briefing" in Hidden settings.
        hideBriefing = p.getBoolean("hideBriefing", p.getString("briefingFromFeeds", null) == "Off")
        hideForYou = p.getBoolean("hideForYou", false)
    }

    fun setHaptics(context: Context, on: Boolean) { haptics = on; prefs(context).edit { putBoolean("haptics", on) } }
    fun setPullDown(context: Context, a: PullAction) { pullDown = a; prefs(context).edit { putString("pullDown", a.name) } }
    fun setPullUp(context: Context, a: PullAction) { pullUp = a; prefs(context).edit { putString("pullUp", a.name) } }
    fun setBriefingFromFeeds(context: Context, b: BriefingFromFeeds) { briefingFromFeeds = b; prefs(context).edit { putString("briefingFromFeeds", b.name) } }
    fun setForYouFromFeeds(context: Context, b: ForYouFromFeeds) { forYouFromFeeds = b; prefs(context).edit { putString("forYouFromFeeds", b.name) } }
    fun setHideBriefing(context: Context, on: Boolean) { hideBriefing = on; prefs(context).edit { putBoolean("hideBriefing", on) } }
    fun setHideForYou(context: Context, on: Boolean) { hideForYou = on; prefs(context).edit { putBoolean("hideForYou", on) } }
    fun setMarkReadFab(context: Context, f: MarkReadFab) { markReadFab = f; prefs(context).edit { putString("markReadFab", f.name) } }
    fun setSwipeArticles(context: Context, on: Boolean) { swipeArticles = on; prefs(context).edit { putBoolean("swipeArticles", on) } }
    fun setRestoreLast(context: Context, on: Boolean) { restoreLast = on; prefs(context).edit { putBoolean("restoreLast", on) } }

    /** The article open now (kept so it can be reopened when the app starts), or null. */
    fun lastArticle(context: Context): String? = prefs(context).getString("lastArticle", null)
    fun setLastArticle(context: Context, id: String?) = prefs(context).edit { putString("lastArticle", id) }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("lede_gestures", Context.MODE_PRIVATE)
}

/**
 * Lede: the sideways flick between articles, watched over the whole article (headline, summary
 * and body, in either renderer). It only looks at the touch and never takes it, so scrolling,
 * selecting text and tapping links work as before. A flick goes 72 dp sideways, at least twice as
 * far as up or down, within 700 ms, starting away from the screen edges (the system's back
 * gesture), and not on a wide table or a carousel that scrolls sideways itself.
 */
fun androidx.compose.ui.Modifier.articleFlick(): androidx.compose.ui.Modifier =
    this.then(androidx.compose.ui.Modifier.pointerInput(Unit) {
        val pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = pass)
            LedeGestures.flickBlocked = false
            val edge = 32.dp.toPx()
            if (!LedeGestures.swipeArticles || down.position.x < edge || down.position.x > size.width - edge) return@awaitEachGesture
            var end = down.position
            var endTime = down.uptimeMillis
            var fingers = 1
            var sideways = false
            val slop = 14.dp.toPx()
            LedeGestures.dragTurned = false
            while (true) {
                val event = awaitPointerEvent(pass)
                fingers = maxOf(fingers, event.changes.count { it.pressed })
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                end = change.position
                endTime = change.uptimeMillis
                if (!change.pressed) break
                // Lede: once the finger clearly moves sideways, the article follows it (with a little
                // resistance when there's no article on that side).
                val mx = end.x - down.position.x
                val my = end.y - down.position.y
                if (!sideways && fingers == 1 && !LedeGestures.flickBlocked && kotlin.math.abs(mx) > slop && kotlin.math.abs(mx) > 2f * kotlin.math.abs(my)) {
                    sideways = true
                    LedeGestures.dragArticle = LedeGestures.currentArticle
                    LedeGestures.dragging = true
                }
                if (sideways) {
                    val open = LedeGestures.canSwipe(mx < 0)
                    LedeGestures.dragX = if (open) mx else mx * 0.25f
                }
            }
            LedeGestures.dragging = false
            if (fingers > 1) return@awaitEachGesture
            val dx = end.x - down.position.x
            val dy = end.y - down.position.y
            val dt = endTime - down.uptimeMillis
            if (kotlin.math.abs(dx) > 72.dp.toPx() && kotlin.math.abs(dx) > 2f * kotlin.math.abs(dy) && dt < 700 && !LedeGestures.flickBlocked) {
                val next = dx < 0
                if (LedeGestures.canSwipe(next)) {
                    LedeGestures.dragTurned = true
                    LedeGestures.lastSwipeNext = next
                    LedeGestures.onSwipeArticle?.invoke(next)
                }
            }
        }
    })

/**
 * Lede: moves the article with a sideways drag (see [articleFlick]). Let go without turning the
 * page and it springs back; turn it and it stays where the finger left it while it slides away.
 */
@androidx.compose.runtime.Composable
fun articleDragFollow(articleId: String?): androidx.compose.ui.Modifier {
    val g = LedeGestures
    val mine = articleId != null && g.dragArticle == articleId
    val back by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (mine && (g.dragging || g.dragTurned)) g.dragX else 0f,
        animationSpec = if (mine && (g.dragging || g.dragTurned)) androidx.compose.animation.core.snap()
            else androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
        label = "articleDrag",
    )
    return androidx.compose.ui.Modifier.graphicsLayer { translationX = back }
}
