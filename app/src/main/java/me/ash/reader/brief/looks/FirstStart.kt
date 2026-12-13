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
import kotlinx.coroutines.launch
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.put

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
    val opening = remember { Animatable(if (step == Step.OPENING) 0f else NIGHT_END) }

    fun go(to: Int) {
        page = to
        scope.launch { pos.animateTo(to.toFloat(), style.pageSpec()) }
    }
    fun openSheet() { scope.launch { sheet.animateTo(1f, style.pageSpec(560)) } }
    fun afterPlace() {
        placeChosen = true
        val to = if (skipping) 2 else 1
        // The sheet slides down while Welcome turns into the next page.
        scope.launch { sheet.animateTo(0f, style.pageSpec(560)) }
        go(to)
    }

    val ui = me.ash.reader.brief.tour.rememberTourUi(firstRun = true, onRestored = { if (placeChosen) go(1) else openSheet() })

    // The Night edition opening, then Pick your style.
    LaunchedEffect(step) {
        if (step == Step.OPENING) {
            withFrameNanos { }
            withFrameNanos { }
            if (LedeMotion.factor > 0f) opening.animateTo(NIGHT_END, tween((NIGHT_END / LedeMotion.factor.coerceAtLeast(.25f)).toInt(), easing = LinearEasing))
            step = Step.PICK
        }
    }

    BackHandler(enabled = step == Step.TOUR) {
        when {
            sheet.targetValue > 0f -> scope.launch { sheet.animateTo(0f, style.pageSpec(560)) }
            page > 0 -> go(page - 1)
            else -> step = Step.PICK
        }
    }

    Box(Modifier.fillMaxSize().background(if (startupDark()) NightNavy else Color(0xFFF4F6FB))) {
        when (step) {
            Step.OPENING -> NightOpening({ opening.value })
            Step.PICK -> StylePicker(
                onUse = { picked ->
                    picked.apply(context)
                    styleName = picked.name
                    step = Step.TOUR
                },
                onSkip = {
                    StartStyle.Expressive.apply(context)
                    styleName = StartStyle.Expressive.name
                    step = Step.TOUR
                },
            )
            else -> {
                StyleTour(
                    style, { pos.value }, ui,
                    TourNav(
                        onNext = {
                            me.ash.reader.brief.ui.LedeHaptics.tick()
                            when (page) {
                                0 -> if (placeChosen) go(1) else openSheet()
                                1 -> { ui.followPicked(); go(2) }
                                else -> {
                                    finishFirstStart(context, style)
                                    step = Step.LEAVING
                                    StartupBridge.start(style)
                                    onNavigateToFeeds()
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
        }
    }
}

/** The first start is done: noted at once (so the tour never comes back), and the style's defaults set. */
private fun finishFirstStart(context: android.content.Context, style: StartStyle) {
    val appContext = context.applicationContext
    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
        appContext.dataStore.put(DataStoreKey.isFirstLaunch, false)
    }
}

/** Where the Night opening has its full mark and hands over to Pick your style (ms). */
internal const val NIGHT_END = 2600f

/** The Night edition opening: the feathered art, the white wordmark and its swish (the existing drawing). */
@Composable
internal fun NightOpening(ms: () -> Float, modifier: Modifier = Modifier) {
    LookStage(StartupLook.Night, ms, { 0f }, StageMode.Startup, androidx.compose.ui.unit.Dp(0f), androidx.compose.ui.unit.Dp(0f), modifier)
}

/** The feeds chooser as a sheet: it rises over Welcome and slides down when a place is chosen. */
@Composable
private fun FeedsSheet(style: StartStyle, rise: () -> Float, onLocal: () -> Unit, onAdded: (Int) -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = rise() * .5f }.background(Color.Black))
        Box(Modifier.fillMaxSize().graphicsLayer { translationY = (1f - rise()) * size.height }) {
            StartupTheme(style) {
                me.ash.reader.brief.accounts.AccountChooserHost(firstRun = true, onLocal = onLocal, onAdded = onAdded)
            }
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

    internal fun start(style: StartStyle) { pending = style }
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

/** The bridge per style (refined per style later): the style's later-start opening. */
@Composable
private fun BridgeOpening(style: StartStyle, onFinished: () -> Unit) {
    me.ash.reader.brief.splash.LedeSplash(onFinished = onFinished)
}
