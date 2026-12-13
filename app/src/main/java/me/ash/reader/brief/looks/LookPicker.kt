package me.ash.reader.brief.looks

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.ui.GoogleSansFontFamily
import me.ash.reader.brief.ui.NewsreaderFontFamily
import me.ash.reader.brief.ui.style.BriefStyle
import kotlin.math.abs

/** The tour's pages, in order (the welcome page is the one Pick your look shows). */
internal val TOUR_KINDS = listOf(TourKind.Welcome, TourKind.Topics, TourKind.Calm, TourKind.Hold)

/**
 * Lede (owner, 12 Dec): Pick your look, the first start's screen after "Where do your feeds live?". A row of
 * three live previews (each look's welcome page) to swipe, a three-way switch under them that follows the
 * swipe, Skip and "Use <look>". [onUse] saves the look and plays its opening into the tour; [onSkip] keeps
 * today's opening and shows the tour in Signal line.
 */
@Composable
fun LookPicker(onUse: (StartupLook) -> Unit, onSkip: () -> Unit) {
    val looks = StartupLook.entries
    val pager = rememberPagerState(initialPage = looks.indexOf(StartupLook.Night)) { looks.size }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val paper = BriefStyle.paper
    val scheme = MaterialTheme.colorScheme
    val bg = if (paper) scheme.surface else Color(0xFFF7F8FB)
    LookSystemBars(bg.luminance() > .5f)
    val ink = if (paper) scheme.onSurface else Color(0xFF14213D)
    val muted = if (paper) scheme.onSurfaceVariant else Color(0xFF4A5878)
    val selected = looks[pager.currentPage.coerceIn(0, looks.lastIndex)]
    Box(Modifier.fillMaxSize().background(bg)) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(painterResource(R.drawable.lede_hero_art), null, Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)))
                Text(
                    "How should Lede welcome you?",
                    style = TextStyle(fontFamily = NewsreaderFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 31.sp),
                    color = ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp),
                )
                Text(
                    "Swipe to look. The tour and the opening follow it.",
                    style = TextStyle(fontFamily = GoogleSansFontFamily, fontSize = 13.5.sp),
                    color = muted, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp),
                )
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(vertical = 18.dp)) {
                // A card the shape of a phone, as tall as there is room for.
                val cardH = maxHeight
                val cardW = minOf(cardH * (360f / 780f), maxWidth * .62f)
                val h = cardW * (780f / 360f)
                HorizontalPager(
                    state = pager,
                    contentPadding = PaddingValues(horizontal = (maxWidth - cardW) / 2),
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) { page ->
                    val shape = RoundedCornerShape(24.dp)
                    val ring = animateColorAsState(if (page == pager.currentPage) (if (paper) ink else Orange) else Color.Transparent, label = "ring").value
                    Box(
                        Modifier.width(cardW).height(h)
                            .graphicsLayer {
                                val off = abs((pager.currentPage - page) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                                val s = 1f - .14f * off
                                scaleX = s; scaleY = s
                                alpha = 1f - .25f * off
                            }
                            .shadow(if (paper) 0.dp else 14.dp, shape)
                            .clip(shape)
                            .border(3.dp, ring, shape)
                            .clickable { scope.launch { pager.animateScrollToPage(page, animationSpec = tween(600, easing = EaseInOutCubic)) } },
                    ) {
                        LookPreview(looks[page], cardW)
                    }
                }
            }
            // The three-way switch, in step with the swipe.
            Row(
                Modifier.padding(horizontal = 24.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(if (paper) scheme.surfaceContainerHigh else Color(0xFFE9EDF5)).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                looks.forEachIndexed { i, look ->
                    val on = i == pager.currentPage
                    Box(
                        Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(18.dp))
                            .background(if (on) (if (paper) scheme.surface else Color.White) else Color.Transparent)
                            .clickable { scope.launch { pager.animateScrollToPage(i, animationSpec = tween(600, easing = EaseInOutCubic)) } },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(look.label, style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp), color = if (on) ink else muted, maxLines = 1)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(26.dp)).border(1.5.dp, if (paper) ink else Color(0xFFC9D3E6), RoundedCornerShape(26.dp))
                        .clickable { haptic.performHapticFeedback(HapticFeedbackType.ContextClick); onSkip() },
                    contentAlignment = Alignment.Center,
                ) { Text("Skip", style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp), color = ink) }
                Box(
                    Modifier.weight(2f).height(52.dp).clip(RoundedCornerShape(26.dp)).background(ink)
                        .clickable { haptic.performHapticFeedback(HapticFeedbackType.Confirm); onUse(selected) },
                    contentAlignment = Alignment.Center,
                ) { Text("Use ${selected.label}", style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp), color = if (paper) scheme.surface else Color.White, maxLines = 1) }
            }
        }
    }
}

/** A look's welcome page laid out on a 360 dp wide phone and scaled down to [width]. */
@Composable
private fun LookPreview(look: StartupLook, width: androidx.compose.ui.unit.Dp) {
    val pager = rememberPagerState { TOUR_KINDS.size }
    val ui = remember { previewUi() }
    Layout(content = {
        Box(Modifier.fillMaxSize()) { LookTourScreen(look, pager, TOUR_KINDS, { look.introEnd }, ui, preview = true) }
    }) { measurables, constraints ->
        val pw = 360.dp.roundToPx()
        val ph = 780.dp.roundToPx()
        val placeable = measurables.first().measure(Constraints.fixed(pw, ph))
        val s = width.toPx() / pw
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.placeWithLayer(0, 0) {
                scaleX = s; scaleY = s
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
}

/**
 * Lede (owner, 12 Dec): a look's opening on later starts (and its preview in Advanced settings). It plays the
 * look's opening, then ends in the middle: the mark grows about 6 % and everything fades, revealing Feeds.
 */
@Composable
fun LookOpening(look: StartupLook, onFinished: () -> Unit, modifier: Modifier = Modifier, preview: Boolean = false) {
    val clock = remember { Animatable(0f) }
    val total = STARTUP_HOLD + END_MS
    LaunchedEffect(Unit) {
        // Let the app's first heavy frames pass before the clock starts (as the other openings do).
        withFrameNanos { }
        withFrameNanos { }
        if (preview) {
            while (true) {
                clock.snapTo(0f)
                clock.animateTo(total, tween(total.toInt(), easing = LinearEasing))
                kotlinx.coroutines.delay(900)
            }
        }
        clock.animateTo(total, tween(total.toInt(), easing = LinearEasing))
        onFinished()
    }
    val sys = WindowInsets.systemBars.asPaddingValues()
    LookTheme(look) {
        if (!preview) LookSystemBars(MaterialTheme.colorScheme.surface.luminance() > .5f)
        LookStage(
            look, { clock.value }, { 0f }, StageMode.Startup,
            if (preview) 0.dp else sys.calculateTopPadding(), if (preview) 0.dp else sys.calculateBottomPadding(),
            modifier,
        )
    }
}
