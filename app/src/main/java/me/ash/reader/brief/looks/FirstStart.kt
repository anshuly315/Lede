package me.ash.reader.brief.looks

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.put
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import me.ash.reader.brief.accounts.AccountChooserHost
import me.ash.reader.brief.brand.LedeWordmark
import me.ash.reader.brief.feeds.TopCard
import me.ash.reader.brief.feeds.TopCardLook
import me.ash.reader.brief.tour.LedeTour
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.SoftBackground
import me.ash.reader.brief.ui.SoftBackgroundPrefs
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.infrastructure.preference.FeedsFilterBarPaddingPreference
import me.ash.reader.infrastructure.preference.FlowFilterBarPaddingPreference

/** Where the first start is. */
private object Step {
    const val OPENING = 0
    const val PICK = 1
    const val TOUR = 2
    const val LEAVING = 3
}

/**
 * Lede (startup v2, owner 14 Dec): the first start, in this order: the Night edition opening → Pick your style →
 * Welcome (in that style) → "Where do your feeds live?" rising as a sheet over Welcome → Topics (Welcome turns into
 * it as the sheet goes down) → Hold for more with the terms → the style's opening as a bridge into Feeds.
 * The account choices, Restore, topic following and terms behave as before; only the order and the drawing changed.
 */
@Composable
fun LedeFirstStart(onNavigateToFeeds: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by rememberSaveable { mutableIntStateOf(Step.OPENING) }
    var styleName by rememberSaveable { mutableStateOf(StartStyle.Expressive.name) }
    val style = StartStyle.valueOf(styleName)
    var placeChosen by rememberSaveable { mutableStateOf(false) }
    var page by rememberSaveable { mutableIntStateOf(0) }
    // After Skip on Welcome: once the feeds are placed, go straight to the last page.
    var skipping by rememberSaveable { mutableStateOf(false) }
    val pos = remember { Animatable(page.toFloat()) }
    val sheet = remember { Animatable(0f) }
    // Lede (owner, 22 Dec, opening-book mock-up): the icon becomes the book first, then the Night edition opening.
    val book = remember { !BriefStyle.paper }
    val openingEnd = NIGHT_END + if (book) BOOK_MS else 0f
    val opening = remember { Animatable(if (step == Step.OPENING) 0f else openingEnd) }
    // The Night opening handing over to Pick your style, and Pick your style's card growing into Welcome.
    val handover = remember { Animatable(0f) }
    val grow = remember { Animatable(if (step >= Step.TOUR) 1f else 0f) }
    var growFrom by remember { mutableStateOf<Rect?>(null) }
    val places = remember { PickerPlaces() }
    var origin by remember { mutableStateOf(Offset.Zero) }

    fun go(to: Int) {
        page = to
        scope.launch { pos.turnTo(style, to.toFloat()) }
    }
    fun openSheet() { scope.launch { sheet.turnTo(style, 1f, 900) } }
    fun afterPlace() {
        placeChosen = true
        val to = if (skipping) 2 else 1
        // Lede (owner, 22 Dec, as the mock-up): the sheet goes down over 0.8 s with Welcome still behind it; the
        // page starts turning 0.3 s in, so the first page is seen before the second.
        scope.launch { sheet.turnTo(style, 0f, 800) }
        scope.launch {
            if (style != StartStyle.Eink && LedeMotion.factor > 0f) kotlinx.coroutines.delay((300 * LedeMotion.factor).toLong())
            go(to)
        }
    }

    val ui = me.ash.reader.brief.tour.rememberTourUi(firstRun = true, onRestored = { if (placeChosen) go(1) else openSheet() })

    // The Night edition opening, then Pick your style.
    LaunchedEffect(step) {
        if (step == Step.OPENING) {
            withFrameNanos { }
            withFrameNanos { }
            if (LedeMotion.factor > 0f) {
                opening.animateTo(openingEnd, tween((openingEnd * LedeMotion.factor).toInt(), easing = LinearEasing))
                // The art grows, its edge becomes the cookie and it dissolves into the shape behind the cards;
                // the white wordmark glides to the top of the picker.
                handover.animateTo(1f, tween((1100 * LedeMotion.factor).toInt(), easing = EaseInOutCubic))
            }
            step = Step.PICK
        }
    }

    BackHandler(enabled = step >= Step.TOUR) {
        if (step == Step.LEAVING) return@BackHandler
        when {
            sheet.targetValue > 0f -> scope.launch { sheet.animateTo(0f, style.pageSpec(560)) }
            page > 0 -> go(page - 1)
            else -> step = Step.PICK
        }
    }

    Box(Modifier.fillMaxSize().background(if (startupDark()) NightNavy else Color(0xFFF4F6FB)).onGloballyPositioned { origin = it.positionInWindow() }) {
        val pickerShown = step == Step.OPENING || step == Step.PICK || grow.value < 1f
        if (pickerShown) Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (step >= Step.TOUR) fadeOutOf(grow.value) else 1f }) {
            StylePicker(
                onUse = { picked ->
                    if (step != Step.PICK) return@StylePicker
                    picked.apply(context)
                    styleName = picked.name
                    growFrom = places.card
                    step = Step.TOUR
                    scope.launch {
                        grow.snapTo(0f)
                        grow.animateTo(1f, picked.pageSpec(760))
                    }
                },
                onSkip = {
                    if (step != Step.PICK) return@StylePicker
                    StartStyle.Expressive.apply(context)
                    styleName = StartStyle.Expressive.name
                    growFrom = null
                    step = Step.TOUR
                    scope.launch { grow.snapTo(0f); grow.animateTo(1f, StartStyle.Expressive.pageSpec(560)) }
                },
                places = places,
                intro = { if (step == Step.OPENING) handover.value else 1f },
                markShown = step != Step.OPENING,
            )
        }
        if (step == Step.OPENING) {
            LookStage(
                StartupLook.Night, { opening.value }, { 0f }, StageMode.Startup, 0.dp, 0.dp,
                handover = { handover.value },
                shapeTarget = { places.shape?.let { (c, r) -> (c - origin) to r } },
                book = book,
            )
            // The white wordmark glides from the opening's middle to the top of Pick your style.
            HandoverMark({ handover.value }, places, { origin })
        }
        // Lede (owner, 15 Dec: as the approved mock-up): in Classic the Hold page sinks 60 dp as it fades (700 ms)
        // while the hand disc glides into the curves' origin.
        val sink = remember { Animatable(0f) }
        LaunchedEffect(step) {
            if (step == Step.LEAVING && style == StartStyle.Classic && LedeMotion.factor > 0f)
                sink.animateTo(1f, tween((700 * LedeMotion.factor).toInt(), easing = FastOutSlowInEasing))
        }
        if (step >= Step.TOUR) Box(
            Modifier.fillMaxSize().graphicsLayer {
                if (sink.value > 0f) { translationY = sink.value * 60.dp.toPx(); alpha = 1f - sink.value }
            }.graphicsLayer {
                val g = grow.value
                val from = growFrom
                if (from != null && g < 1f) {
                    val sx = mixf(from.width / size.width, 1f, g)
                    val sy = mixf(from.height / size.height, 1f, g)
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = sx; scaleY = sy
                    translationX = mixf(from.left - origin.x, 0f, g)
                    translationY = mixf(from.top - origin.y, 0f, g)
                    shape = RoundedCornerShape(24.dp * (1f - g) / sx.coerceAtLeast(.1f))
                    clip = true
                } else if (from == null && g < 1f) {
                    alpha = fadeInOf(g)
                    translationY = (1f - g) * 14.dp.toPx()
                }
            },
        ) {
                    StyleTour(
                        style, { pos.value }, ui,
                        TourNav(
                            onNext = {
                                LedeHaptics.tick()
                                when (page) {
                                    0 -> if (placeChosen) go(1) else openSheet()
                                    1 -> { ui.followPicked(); go(2) }
                                    else -> {
                                        finishFirstStart(context, style, restored = ui.restored == true)
                                        step = Step.LEAVING
                                    }
                                }
                            },
                            onBack = { if (page > 0) go(page - 1) },
                            onSkip = { skipping = true; if (placeChosen) go(2) else openSheet() },
                        ),
                    )
                    // "Where do your feeds live?": today's chooser, rising as a sheet over Welcome.
                    val shown = remember { androidx.compose.runtime.derivedStateOf { sheet.value > 0f } }
                    if (shown.value) FeedsSheet(style, { sheet.value }, onLocal = { afterPlace() }, onAdded = { afterPlace() })
        }
        // The style's bridge, first half, over the last tour page; at the split the app moves to Feeds and the
        // second half carries on over it from the same frame.
        if (step == Step.LEAVING) {
            val start = remember { TourHandoff.centre }
            val tourClock = remember { TourHandoff.clock }
            StartupScale {
                BridgeHalf(style, 0f, style.bridgeSplit(), start?.minus(origin), tourClock) {
                    StartupBridge.start(style, start, tourClock)
                    onNavigateToFeeds()
                }
            }
        }
    }
}

/** The notification request, held back on a first start until [finishFirstStart] (set by MainActivity). */
object NotificationAsk {
    var later: (() -> Unit)? = null

    fun ask() {
        later?.invoke()
        later = null
    }
}

/** The first start is done: noted at once (so the tour never comes back), and the style's defaults set. */
private fun finishFirstStart(context: Context, style: StartStyle, restored: Boolean) {
    val appContext = context.applicationContext
    // Lede (startup v2): after setup the app wears Frosted glass and the soft background (not in E-ink, and not over a
    // restored backup's own settings). The theme keeps following the system.
    if (!restored && style != StartStyle.Eink) {
        // Lede (owner, 23 Dec): glass is off by default after the first start (it was switched on to Frosted here).
        SoftBackgroundPrefs.set(appContext, SoftBackground.WholeApp)
    }
    // Lede (owner, 23 Dec): a new install's top card is Numbers (existing installs keep theirs).
    if (!restored) TopCard.set(appContext, TopCardLook.Numbers)
    // Lede (owner, 23 Dec): the notification request waits until the first start and its ending have played (it used
    // to come up over the opening).
    // Lede (owner, 24 Dec: "play it once after the first-run pages"): a new install then sees Everything Lede does,
    // once, and the notification request waits until that tour is closed (LedeTour.dismiss). Someone restoring a
    // backup knows the app: no tour, and the request after the ending as before.
    if (restored) Handler(Looper.getMainLooper()).postDelayed({ NotificationAsk.ask() }, 7000L)
    else LedeTour.planAfterFirstStart(appContext)
    val io = CoroutineScope(Dispatchers.IO)
    // Lede (owner, 23 Dec): Classic starts with its bar's horizontal padding at 12 (the rest of its bar defaults are
    // the look's own: a sliding pill on the chosen tab, icons only, the line along the top, 58 thick, no edge).
    if (!restored && style == StartStyle.Classic) {
        FlowFilterBarPaddingPreference.put(appContext, io, 12)
        FeedsFilterBarPaddingPreference.put(appContext, io, 12)
    }
    io.launch {
        appContext.dataStore.put(DataStoreKey.isFirstLaunch, false)
    }
}

/** Where the Night opening has its full mark and hands over to Pick your style (ms). */
internal const val NIGHT_END = 2600f

/**
 * The Night opening's white wordmark gliding from the middle to the top of Pick your style; in a light theme it
 * takes the picker's navy on the way (one mark, its colour changing; never dark on the navy sky).
 */
@Composable
private fun HandoverMark(h: () -> Float, places: PickerPlaces, origin: () -> Offset) {
    val dark = startupDark()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val w = constraints.maxWidth.toFloat()
        val hh = constraints.maxHeight.toFloat()
        val start = remember(w, hh) { nightMarkRect(w, hh, density.density) }
        val startH = with(density) { start.height.toDp() }
        @Composable
        fun Copy(light: Boolean, a: (Float) -> Float) {
            val base = MaterialTheme.colorScheme
            MaterialTheme(colorScheme = base.copy(surface = if (light) NightNavy else Color.White)) {
                Box(
                    Modifier.graphicsLayer {
                        val k = eIO(h())
                        val end = places.mark?.translate(-origin())
                        val s = if (end != null) mixf(1f, end.height / start.height, k) else 1f
                        transformOrigin = TransformOrigin(0f, 0f)
                        translationX = mixf(start.left, end?.left ?: start.left, k)
                        translationY = mixf(start.top, end?.top ?: start.top, k)
                        scaleX = s; scaleY = s
                        alpha = if (h() <= 0f) 0f else a(k)
                    },
                ) { LedeWordmark(startH, swish = true, showTag = false) }
            }
        }
        Copy(true) { k -> if (dark) 1f else 1f - k }
        if (!dark) Copy(false) { k -> k }
    }
}

/** The feeds chooser as a sheet: it rises over Welcome and slides down when a place is chosen. */
@Composable
private fun FeedsSheet(style: StartStyle, rise: () -> Float, onLocal: () -> Unit, onAdded: (Int) -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = rise() * .5f }.background(Color.Black))
        // E-ink: the sheet fades in and out (nothing slides on paper).
        Box(Modifier.fillMaxSize().graphicsLayer { if (style == StartStyle.Eink) alpha = rise() else translationY = (1f - rise()) * size.height }) {
            StartupScale { StartupTheme(style) {
                AccountChooserHost(firstRun = true, onLocal = onLocal, onAdded = onAdded, banner = feedsBanner(style, startupDark()))
            } }
        }
    }
}

/**
 * Lede (startup v2): the style's opening played over Feeds once the first start ends (the Startup page is gone by
 * then, so it runs over the app like the later starts' opening, and lands on the Feeds logo).
 */
object StartupBridge {
    var pending by mutableStateOf<StartStyle?>(null)
        private set

    internal var from: Offset? = null
        private set
    internal var tourClock = 0f
        private set

    internal fun start(style: StartStyle, from: Offset? = null, tourClock: Float = 0f) {
        this.from = from; this.tourClock = tourClock; pending = style
    }
    internal fun done() { pending = null }
}

/** Drawn by BriefRoot over the app while a bridge plays. */
@Composable
fun StartupBridgeHost() {
    val style = StartupBridge.pending ?: return
    androidx.compose.runtime.key(style) {
        BridgeOpening(style, onFinished = { StartupBridge.done() })
    }
}

/** The bridge's second half over the app, from the frame the first half stopped at. */
@Composable
private fun BridgeOpening(style: StartStyle, onFinished: () -> Unit) {
    StartupScale { BridgeHalf(style, style.bridgeSplit(), style.bridgeEnd(), StartupBridge.from, StartupBridge.tourClock, onFinished) }
}
