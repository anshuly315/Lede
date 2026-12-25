package me.ash.reader.brief.tour

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import me.ash.reader.brief.brand.LedeWordmark
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import me.ash.reader.R

/**
 * Lede (owner, 23 Dec: "build the tour", after the feature-tour mock-up he compared with the old cards): Everything
 * Lede does, as nine pages. Each page shows the feature working in a small moving picture, says what it is for in
 * two short lines, and wears the look in use (Classic, Expressive or E-ink, light or dark) instead of the old
 * cards' fixed white, navy and orange.
 *
 * What is the same as the old cards: Back goes to the page before and closes from the first, a swipe changes the
 * page, the marks at the bottom can be tapped, "Show me" opens the place a page is about, and a short window puts
 * the picture beside the words. What is different: nine pages for eight (the Front page and Discover each have
 * their own, and so does fetching the full article), the demos, and the last page's words, which no longer say
 * that nothing leaves the phone: an online AI, when the reader chooses one, does send the story to it.
 *
 * The stories and outlets in the demos are made up. In E-ink, and when motion is switched off, each demo is a
 * still picture of its finished state.
 */
@Composable
fun LedeTourPages(onShowMe: (LedeTour.Target) -> Unit, onClose: () -> Unit) {
    val ink = tourInk()
    val pager = rememberPagerState { tourPages.size }
    val scope = rememberCoroutineScope()
    BackHandler { if (pager.currentPage > 0) scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } else onClose() }
    val short = LocalLedeWindow.current.isShort
    val tour = stringResource(R.string.lede_t_everything_lede_does)
    CompositionLocalProvider(LocalContentColor provides ink.ink) {
        Box(
            // Lede (25 Dec, TalkBack): the tour lies over the app. As one big button it read all its words in one go; as a
            // pane with a name each piece is read by itself, and the page underneath stays covered.
            Modifier.fillMaxSize().semantics { isTraversalGroup = true; paneTitle = tour }.background(ink.bg).pointerInput(Unit) {},
        ) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                val last = pager.currentPage == tourPages.lastIndex
                Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 4.dp).height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Lede (owner, 23 Dec: "lede word at the top, curved lines not there"): the app's own wordmark, with its waves.
                    LedeWordmark(height = 26.dp, swish = false, showTag = false)
                    Spacer(Modifier.weight(1f))
                    if (!last) TextButton(onClick = onClose) {
                        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_skip), color = ink.link, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, textDecoration = if (ink.paper) TextDecoration.Underline else null)
                    }
                }
                HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { i ->
                    TourPageBody(ink, tourPages[i], on = pager.currentPage == i, short = short, onShowMe = onShowMe)
                }
                Row(Modifier.fillMaxWidth().padding(start = 26.dp, end = 22.dp, top = 6.dp, bottom = 20.dp).height(58.dp), verticalAlignment = Alignment.CenterVertically) {
                    // One mark per page, the current one longer; a tap goes to that page.
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        repeat(tourPages.size) { i ->
                            val here = i == pager.currentPage
                            val w by animateDpAsState(if (here) 28.dp else 13.dp, label = "tourMark")
                            Box(
                                Modifier
                                    // Lede (audit, 24 Dec, accessibility): each mark says which page it opens and whether it is the
                                    // one shown; a screen reader was offered nine buttons with no name.
                                    .semantics { contentDescription = "Page ${i + 1} of ${tourPages.size}"; selected = here; role = Role.Tab }
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { scope.launch { pager.animateScrollToPage(i) } }
                                    .padding(vertical = 14.dp).width(w).height(4.dp)
                                    .clip(RoundedCornerShape(if (ink.paper) 0.dp else 2.dp))
                                    .background(if (here) ink.mark else ink.line),
                            )
                        }
                    }
                    Button(
                        onClick = {
                            LedeHaptics.tick()
                            if (last) onClose() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                        },
                        shape = me.ash.reader.brief.ui.ledeButtonShape(CircleShape),
                        colors = ButtonDefaults.buttonColors(containerColor = ink.button, contentColor = ink.onButton),
                        contentPadding = PaddingValues(horizontal = if (last) 24.dp else 0.dp),
                        modifier = Modifier.animateContentSize().height(58.dp).then(if (last) Modifier else Modifier.width(58.dp)),
                    ) {
                        if (last) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_get_started), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        else Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next")
                    }
                }
            }
        }
    }
}

/** The colours, corners and type the tour takes from the look in use. */
private class TourInk(
    val bg: Color, val ink: Color, val soft: Color, val card: Color, val line: Color, val demo: Brush,
    /** The second line of each headline. */
    val line2: Color,
    /** The mark of the page showing. */
    val mark: Color,
    val button: Color, val onButton: Color,
    /** Skip and Show me. */
    val link: Color,
    /** Inside the demos: rules beside lines, the chosen chip, the voice's bars. */
    val rule: Color, val onRule: Color,
    /** Small orange marks: a kicker, the ring of a tap. */
    val warm: Color,
    val r: Dp, val head: FontFamily, val paper: Boolean, val dark: Boolean, val still: Boolean,
) {
    val cardShape get() = RoundedCornerShape(r * 0.6f)
    val edge get() = if (paper) 1.5.dp else 1.dp
    fun headline(sp: Float) = TextStyle(fontFamily = head, fontWeight = FontWeight.SemiBold, fontSize = sp.sp, lineHeight = (sp * 1.25f).sp, color = ink)
    /** Where a demo is in its loop (0..1); a still demo stays at [stillAt]. */
    fun at(ms: Long, period: Int, stillAt: Float) = if (still) stillAt else (ms % period) / period.toFloat()
}

@Composable
private fun tourInk(): TourInk {
    val s = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val expressive = !me.ash.reader.brief.ui.plainTitles
    val dark = s.surface.luminance() < 0.5f
    // Lede (owner, 23 Dec: "more lede colors in the tour ... changed as per the style of course"): the page and its
    // cards come from the theme, so light and dark fit; the colour comes from Lede's own navy, blue and orange,
    // spent differently by each look. Classic is quiet: a blue second line, a navy button, orange only for the
    // small marks. Expressive is warm: an orange second line and button on a blue-to-orange picture. E-ink is
    // ink, with orange for the second line alone. Text colours are picked to stay readable on their ground.
    val navy = Color(0xFF0E244D)
    val orange = if (dark) Color(0xFFFF9A4D) else Color(0xFFF25200)
    val blue = if (dark) Color(0xFF8DB4FF) else Color(0xFF1D5FD6)
    return TourInk(
        bg = s.surface, ink = s.onSurface, soft = s.onSurfaceVariant,
        card = if (paper) s.surface else if (dark) s.surfaceContainerHigh else s.surfaceContainerLowest,
        line = if (paper) s.outline else s.outlineVariant,
        demo = when {
            paper -> SolidColor(s.surface)
            expressive -> Brush.linearGradient(if (dark) listOf(Color(0xFF16306B), Color(0xFF8A3A12)) else listOf(Color(0xFFD6E4FF), Color(0xFFFFDDC6)))
            else -> SolidColor(if (dark) Color(0xFF141B2B) else Color(0xFFEEF2FA))
        },
        line2 = if (paper || expressive) orange else blue,
        mark = if (paper) s.onSurface else orange,
        button = when { paper -> s.onSurface; expressive -> if (dark) orange else Color(0xFFC84400); else -> if (dark) Color.White else navy },
        onButton = when { paper -> s.surface; dark -> navy; else -> Color.White },
        link = if (paper) s.onSurface else blue,
        rule = if (paper) s.onSurface else blue,
        onRule = when { paper -> s.surface; dark -> navy; else -> Color.White },
        warm = orange,
        r = if (paper) 0.dp else if (expressive) 28.dp else 14.dp,
        head = if (expressive) FontFamily.Default else FontFamily.Serif,
        paper = paper, dark = dark,
        still = paper || LedeMotion.factor == 0f,
    )
}

private class TourPage(
    val line1: String, val line2: String, val text: String, val target: LedeTour.Target? = null,
    val demo: @Composable (TourInk, Boolean) -> Unit,
)

private val tourPages = listOf(
    TourPage("The gist,", "before you read.", "Lede sums up each story, and your whole morning, on the phone itself, so you can decide what deserves your time.") { ink, on -> GistDemo(ink, on) },
    TourPage("One story,", "every source.", "The Front page gathers the day across your feeds, shows who covers each story and sets their reports side by side.", LedeTour.Target.Briefing) { ink, on -> FrontDemo(ink, on) },
    TourPage("Beyond your feeds,", "on your topics.", "Discover brings stories from across the web on the topics you pick. Any search can be kept as a feed.", LedeTour.Target.ForYou) { ink, on -> DiscoverDemo(ink, on) },
    TourPage("A full inbox,", "sorted in seconds.", "Triage deals your unread stories one at a time: right to mark one read, left to star it, up to open it.") { ink, on -> TriageDemo(ink, on) },
    TourPage("Press and hold,", "find more.", "Stories, folders and settings all open a small menu when you hold them. The extra options stay out of the way until then.") { ink, on -> HoldDemo(ink, on) },
    TourPage("Hands busy?", "Listen instead.", "Any story can be read aloud, and it keeps playing while you do something else.") { ink, on -> ListenDemo(ink, on) },
    TourPage("Half a story?", "Get all of it.", "When a feed only sends the first lines, Lede fetches the full article and shows it in the same clean page.") { ink, on -> FullDemo(ink, on) },
    TourPage("Three looks,", "one app.", "Classic is light and quiet, Expressive has colour and motion, and E-ink is plain ink for paper-like screens. Change any time.") { ink, on -> LooksDemo(ink, on) },
    TourPage("Your reading", "stays yours.", "No account, no ads, no analytics. Summaries are made on this phone unless you choose an online AI, and one backup file moves everything to a new phone.") { ink, on -> YoursDemo(ink, on) },
)

@Composable
private fun TourPageBody(ink: TourInk, page: TourPage, on: Boolean, short: Boolean, onShowMe: (LedeTour.Target) -> Unit) {
    val shape = RoundedCornerShape(ink.r)
    // Every demo is drawn on the same 324 x 340 dp board and shrunk to fit the box it gets.
    @Composable fun demo(modifier: Modifier) = BoxWithConstraints(
        // Lede (26 Dec, TalkBack): a demo is a moving picture. Its made-up words were read out before the page's own.
        modifier.clip(shape).background(ink.demo).border(ink.edge, ink.line, shape).clearAndSetSemantics {}, contentAlignment = Alignment.Center,
    ) {
        val fit = minOf(maxWidth / 324.dp, maxHeight / 340.dp).coerceAtMost(1.15f)
        Box(Modifier.requiredSize(324.dp, 340.dp).graphicsLayer { scaleX = fit; scaleY = fit }) { page.demo(ink, on) }
    }
    @Composable fun words(modifier: Modifier) = Column(modifier) {
        Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
            Text(page.line1, style = ink.headline(30f).copy(lineHeight = 34.sp, letterSpacing = (-0.3).sp))
            // The second line in the look's own colour (orange in E-ink, where the accent is ink).
            Text(page.line2, style = ink.headline(30f).copy(lineHeight = 34.sp, letterSpacing = (-0.3).sp, color = ink.line2))
        }
        Text(page.text, fontSize = 16.sp, lineHeight = 23.sp, color = ink.soft, modifier = Modifier.padding(top = 12.dp))
        page.target?.let { target ->
            Text(
                "Show me", color = ink.link, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                textDecoration = if (ink.paper) TextDecoration.Underline else null,
                modifier = Modifier.padding(top = 2.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) { onShowMe(target) }.padding(vertical = 8.dp),
            )
        }
    }
    // The page that comes in says its headline, so a turn is heard as well as seen.
    val shown = Modifier.fillMaxSize().semantics { isTraversalGroup = true; if (on) paneTitle = "${page.line1} ${page.line2}" }
    if (short) Row(shown) {
        demo(Modifier.padding(start = 18.dp, top = 6.dp, bottom = 6.dp).weight(0.42f).fillMaxHeight())
        words(Modifier.weight(0.58f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp))
    } else Column(shown) {
        // The picture takes what the words leave, up to 400 dp.
        demo(Modifier.padding(horizontal = 18.dp).fillMaxWidth().weight(1f, fill = false).height(400.dp))
        words(Modifier.padding(start = 26.dp, end = 26.dp, top = 22.dp, bottom = 4.dp))
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// The demos. Each loops while its page is the one showing and starts over when the page comes back.

/** Milliseconds since this page became the one showing; 0 while it is not. */
@Composable
private fun tourMillis(on: Boolean, ink: TourInk): Long {
    val ms by produceState(0L, on, ink.still) {
        value = 0L
        if (!on || ink.still) return@produceState
        val start = withFrameNanos { it }
        while (true) withFrameNanos { value = (it - start) / 1_000_000L }
    }
    return ms
}

/** 0 before [a], 1 after [b], eased between. */
private fun seg(t: Float, a: Float, b: Float): Float {
    val x = ((t - a) / (b - a)).coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

@Composable
private fun TourCard(ink: TourInk, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) =
    Box(modifier.clip(ink.cardShape).background(ink.card).border(ink.edge, ink.line, ink.cardShape), content = content)

/** Grey lines standing for text; [widths] in percent. */
@Composable
private fun TourBars(ink: TourInk, widths: List<Int>, modifier: Modifier = Modifier) = Column(modifier) {
    widths.forEach { w ->
        Box(Modifier.padding(top = 9.dp).fillMaxWidth(w / 100f).height(7.dp).clip(RoundedCornerShape(if (ink.paper) 0.dp else 4.dp)).background(if (ink.paper) ink.soft.copy(alpha = 0.55f) else ink.line))
    }
}

/** A line with a rule down its left side, as the app's own summaries have. */
@Composable
private fun TourRuleLine(ink: TourInk, text: AnnotatedString, sp: Float, modifier: Modifier = Modifier) = Text(
    text, fontSize = sp.sp, lineHeight = (sp * 1.38f).sp, color = ink.ink,
    modifier = modifier.padding(bottom = 7.dp).drawBehind { drawRect(ink.rule, size = Size(3.dp.toPx(), size.height)) }.padding(start = 11.dp, top = 4.dp, bottom = 4.dp),
)

@Composable
private fun TourChip(ink: TourInk, text: String, modifier: Modifier = Modifier, on: Boolean = false, sp: Float = 12.5f, padH: Dp = 11.dp, padV: Dp = 6.dp) = Text(
    text, fontSize = sp.sp, fontWeight = FontWeight.SemiBold, color = if (on) ink.onRule else ink.soft, maxLines = 1,
    modifier = modifier.clip(ink.cardShape).background(if (on) ink.rule else ink.card).border(ink.edge, if (on) ink.rule else ink.line, ink.cardShape).padding(horizontal = padH, vertical = padV),
)

/** 1: a story's lines fold away and its gist takes their place. */
@Composable
private fun GistDemo(ink: TourInk, on: Boolean) {
    val t = ink.at(tourMillis(on, ink), 6000, 0.7f)
    val bars = (1f - seg(t, 0.25f, 0.40f) + seg(t, 0.94f, 1f)).coerceIn(0f, 1f)
    val gist = seg(t, 0.35f, 0.48f) * (1f - seg(t, 0.90f, 0.98f))
    TourCard(ink, Modifier.offset(22.dp, 26.dp).size(280.dp, 288.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_rain_returns_to_the_north_this), style = ink.headline(17f))
            TourBars(ink, listOf(96, 88, 70), Modifier.graphicsLayer { alpha = bars; scaleY = 0.2f + 0.8f * bars; transformOrigin = TransformOrigin(0f, 0f) })
        }
        Column(Modifier.offset(16.dp, 104.dp).width(248.dp).graphicsLayer { alpha = gist; translationY = (1f - gist) * 10.dp.toPx() }) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_the_gist), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = ink.warm, modifier = Modifier.padding(bottom = 8.dp))
            listOf("Heavy rain from Friday night.", "Trains may run late on Saturday.", "Clear again by Monday.").forEach { TourRuleLine(ink, AnnotatedString(it), 13.5f) }
        }
    }
}

/** 2: one story, its three sources, and "Where sources differ" setting them side by side. */
@Composable
private fun FrontDemo(ink: TourInk, on: Boolean) {
    val t = ink.at(tourMillis(on, ink), 7000, 0.7f)
    val filled = seg(t, 0.16f, 0.20f) * (1f - seg(t, 0.94f, 1f))
    val out = 1f - seg(t, 0.93f, 1f)
    val ring = if (t < 0.09f || t > 0.25f) 0f else if (t < 0.16f) (t - 0.09f) / 0.07f else 1f - (t - 0.16f) / 0.09f
    val ringScale = if (t < 0.16f) 0.3f + 0.7f * ((t - 0.09f) / 0.07f).coerceIn(0f, 1f) else 1f + 0.6f * ((t - 0.16f) / 0.09f).coerceIn(0f, 1f)
    val bold = SpanStyle(fontWeight = FontWeight.Bold)
    val lines = listOf(
        buildAnnotatedString { withStyle(bold) { append("All agree") }; append(" both landed. "); withStyle(SpanStyle(color = ink.soft, fontSize = 11.sp)) { append("[1][2][3]") } },
        buildAnnotatedString { withStyle(bold) { append("Daily Post") }; append(" says Tuesday; "); withStyle(bold) { append("The Courier") }; append(" gives no day.") },
        buildAnnotatedString { withStyle(bold) { append("Only Science Wire") }; append(" reports the cost.") },
    )
    // Seen on the phone: at 304 dp the third line was cut off at the card's foot, so the card is taller and its gaps tighter.
    TourCard(ink, Modifier.offset(18.dp, 10.dp).size(288.dp, 322.dp)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 13.dp)) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_developing_3_sources), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = ink.warm)
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_rocket_lands_both_its_stages_on), style = ink.headline(17f), modifier = Modifier.padding(top = 5.dp))
            Row(Modifier.padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Daily Post", "The Courier", "Science Wire").forEach { TourChip(ink, it, sp = 10.5f, padH = 6.dp, padV = 3.dp) }
            }
            val buttonShape = RoundedCornerShape(ink.r * 0.5f)
            Text(
                "Where sources differ", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = lerp(ink.rule, ink.onRule, filled),
                modifier = Modifier.padding(top = 9.dp)
                    .drawBehind { if (ring > 0f) drawCircle(ink.warm.copy(alpha = ring.coerceIn(0f, 1f)), radius = 15.dp.toPx() * ringScale, style = Stroke(2.5.dp.toPx())) }
                    .clip(buttonShape).background(ink.rule.copy(alpha = filled)).border(1.5.dp, ink.rule, buttonShape)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
            Spacer(Modifier.height(9.dp))
            lines.forEachIndexed { i, line ->
                val a = seg(t, 0.24f + 0.12f * i, 0.30f + 0.12f * i) * out
                TourRuleLine(ink, line, 12.5f, Modifier.graphicsLayer { alpha = a; translationY = (1f - a) * 8.dp.toPx() })
            }
        }
    }
}

private class DiscoverSet(val topic: String, val from: Color, val to: Color, val title: String, val sub: String, val second: String)
private val discoverSets = listOf(
    DiscoverSet("Space", Color(0xFF1B2550), Color(0xFF5B4B9A), "A second moon, for a few months", "A small asteroid will circle Earth until spring.", "What the new telescope saw first"),
    DiscoverSet("Sleep", Color(0xFF2F4A6B), Color(0xFF9BB7D4), "Why a regular bedtime matters", "A year of sleep diaries points to timing, not hours.", "Naps: how long is too long?"),
    DiscoverSet("Baking", Color(0xFFB9793B), Color(0xFFF1D29A), "Bread without the wait", "A wetter dough needs far less kneading.", "Five flours worth keeping"),
)

/** 3: three topics, and the stories each brings in turn. */
@Composable
private fun DiscoverDemo(ink: TourInk, on: Boolean) {
    val t = ink.at(tourMillis(on, ink), 9000, 0.1f)
    val which = (t * 3f).toInt().coerceIn(0, 2)
    val p = t * 3f - which
    val a = if (ink.still) 1f else seg(p, 0f, 0.12f) * (1f - seg(p, 0.90f, 1f))
    val set = discoverSets[which]
    Row(Modifier.offset(18.dp, 16.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        discoverSets.forEachIndexed { i, s -> TourChip(ink, s.topic, on = i == which, padH = 12.dp) }
    }
    Column(Modifier.offset(18.dp, 62.dp).width(288.dp).graphicsLayer { alpha = a; translationY = (1f - a) * 8.dp.toPx() }) {
        TourCard(ink, Modifier.fillMaxWidth()) {
            Column {
                Box(Modifier.fillMaxWidth().height(92.dp).background(Brush.linearGradient(listOf(set.from, set.to))).drawBehind {
                    if (which == 0) drawCircle(Color.White.copy(alpha = 0.55f), radius = 6.dp.toPx(), center = Offset(size.width * 0.78f, size.height * 0.34f))
                })
                Text(set.title, style = ink.headline(15f), modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp))
                Text(set.sub, fontSize = 12.5.sp, lineHeight = 17.sp, color = ink.soft, modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 3.dp, bottom = 11.dp))
            }
        }
        Spacer(Modifier.height(9.dp))
        TourCard(ink, Modifier.fillMaxWidth()) { Text(set.second, style = ink.headline(14f), modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) }
    }
}

/** 4: the top card goes right (read), the next one left (star), as Triage's own gestures do. */
@Composable
private fun TriageDemo(ink: TourInk, on: Boolean) {
    val t = ink.at(tourMillis(on, ink), 6000, 0.6f)
    var tx = 0f; var turn = 0f; var fade = 1f; var scale = 1f
    when {
        t < 0.18f -> {}
        t < 0.36f -> { val k = (t - 0.18f) / 0.18f; tx = 150f * k; turn = 12f * k; fade = 1f - k }
        t < 0.52f -> { val k = seg(t, 0.37f, 0.52f); fade = k; scale = 0.94f + 0.06f * k }
        t < 0.68f -> {}
        t < 0.88f -> { val k = (t - 0.68f) / 0.20f; tx = -150f * k; turn = -12f * k; fade = 1f - k }
        else -> fade = 0f
    }
    TourCard(ink, Modifier.offset(54.dp, 50.dp).size(216.dp, 230.dp).graphicsLayer { scaleX = 0.94f; scaleY = 0.94f; translationY = 14.dp.toPx(); alpha = 0.7f }) {
        Column(Modifier.padding(16.dp)) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_five_books_to_read_this_winter), style = ink.headline(16f)); TourBars(ink, listOf(90, 60)) }
    }
    TourCard(ink, Modifier.offset(54.dp, 50.dp).size(216.dp, 230.dp).graphicsLayer { translationX = tx.dp.toPx(); rotationZ = turn; alpha = fade; scaleX = scale; scaleY = scale }) {
        Column(Modifier.padding(16.dp)) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_the_quiet_return_of_the_paper), style = ink.headline(16f)); TourBars(ink, listOf(95, 85, 90, 55)) }
    }
    val right = 0.45f + 0.55f * seg(t, 0.18f, 0.28f) * (1f - seg(t, 0.40f, 0.50f))
    val left = 0.45f + 0.55f * seg(t, 0.68f, 0.78f) * (1f - seg(t, 0.92f, 1f))
    Box(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, bottom = 18.dp)) {
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_star), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = ink.warm.copy(alpha = left), modifier = Modifier.align(Alignment.BottomStart))
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_read), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = ink.rule.copy(alpha = right), modifier = Modifier.align(Alignment.BottomEnd))
    }
}

/** 5: a story is held, and its menu opens. */
@Composable
private fun HoldDemo(ink: TourInk, on: Boolean) {
    val t = ink.at(tourMillis(on, ink), 5000, 0.6f)
    listOf("Rain returns to the north" to 30, "The quiet return of the paper map" to 92, "Five books to read this winter" to 154).forEach { (title, top) ->
        TourCard(ink, Modifier.offset(22.dp, top.dp).size(280.dp, 52.dp)) {
            Text(title, fontFamily = ink.head, fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 16.dp))
        }
    }
    val ringA = if (t < 0.10f || t > 0.40f) 0f else if (t < 0.25f) (t - 0.10f) / 0.15f else 1f - (t - 0.25f) / 0.15f
    val ringS = if (t < 0.25f) 0.3f + 0.7f * ((t - 0.10f) / 0.15f).coerceIn(0f, 1f) else 1f + 0.5f * ((t - 0.25f) / 0.15f).coerceIn(0f, 1f)
    Box(Modifier.offset(150.dp, 104.dp).size(30.dp).drawBehind {
        if (ringA > 0f) drawCircle(ink.warm.copy(alpha = ringA.coerceIn(0f, 1f)), radius = size.minDimension / 2f * ringS, style = Stroke(2.5.dp.toPx()))
    })
    val menu = seg(t, 0.32f, 0.42f) * (1f - seg(t, 0.88f, 1f))
    TourCard(ink, Modifier.offset(130.dp, 140.dp).width(170.dp).graphicsLayer { alpha = menu; val s = 0.9f + 0.1f * menu; scaleX = s; scaleY = s; transformOrigin = TransformOrigin(0f, 0f) }) {
        Column(Modifier.padding(vertical = 6.dp)) {
            listOf("Save for later", "Summarise", "Share", "Mark read").forEach { Text(it, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)) }
        }
    }
}

/** 6: a voice's bars rising and falling over a "Reading aloud" bar. */
@Composable
private fun ListenDemo(ink: TourInk, on: Boolean) {
    val ms = tourMillis(on, ink)
    Row(Modifier.offset(40.dp, 90.dp).size(244.dp, 110.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        repeat(17) { i ->
            val k = if (ink.still) 0.5f + 0.5f * kotlin.math.sin(i * 1.3f) else {
                val x = ((ms + (i * 137 % 900) * 2) % 2200) / 1100f
                seg(if (x < 1f) x else 2f - x, 0f, 1f)
            }
            Box(Modifier.width(7.dp).height((14f + 82f * k).dp).clip(RoundedCornerShape(if (ink.paper) 0.dp else 4.dp)).background(ink.rule))
        }
    }
    TourCard(ink, Modifier.offset(60.dp, 236.dp).size(204.dp, 54.dp)) {
        Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_reading_aloud), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
    }
}

/** 7: two lines of a story, then the rest of it arriving. */
@Composable
private fun FullDemo(ink: TourInk, on: Boolean) {
    val t = ink.at(tourMillis(on, ink), 6000, 0.7f)
    val grow = seg(t, 0.25f, 0.50f) * (1f - seg(t, 0.90f, 1f))
    val tag = (1f - seg(t, 0.25f, 0.35f) + seg(t, 0.97f, 1f)).coerceIn(0f, 1f)
    TourCard(ink, Modifier.offset(22.dp, 24.dp).size(280.dp, 292.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_the_quiet_return_of_the_paper), style = ink.headline(16f))
            TourBars(ink, listOf(95, 80))
            Box(Modifier.fillMaxWidth().height((190f * grow).dp).clipToBounds().graphicsLayer { alpha = grow }) {
                Column(Modifier.wrapContentHeight(align = Alignment.Top, unbounded = true)) {
                    Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(70.dp).clip(RoundedCornerShape(if (ink.paper) 0.dp else 8.dp)).background(ink.line.copy(alpha = 0.6f)))
                    TourBars(ink, listOf(96, 90, 94, 85, 92, 60))
                }
            }
        }
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_fetch_full_article), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = ink.rule.copy(alpha = tag), modifier = Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 12.dp))
    }
}

/** 8: the three looks as three small phones, each stepping forward in turn. */
@Composable
private fun LooksDemo(ink: TourInk, on: Boolean) {
    val t = ink.at(tourMillis(on, ink), 6000, 0.5f)
    val frame = if (ink.dark) ink.ink else Color(0xFF111111)
    @Composable fun phone(at: Int, left: Int, shape: RoundedCornerShape, fill: Brush, word: Color, serif: Boolean, lines: @Composable ColumnScope.() -> Unit) {
        val tt = (t - at / 3f + 1f) % 1f
        val lift = if (ink.still) 0f else seg(tt, 0.05f, 0.12f) * (1f - seg(tt, 0.28f, 0.36f))
        Column(
            Modifier.offset(left.dp, 40.dp).size(96.dp, 200.dp)
                .graphicsLayer { translationY = -12.dp.toPx() * lift; val s = 1f + 0.06f * lift; scaleX = s; scaleY = s }
                .clip(shape).background(fill).border(3.dp, frame, shape).padding(horizontal = 9.dp, vertical = 11.dp),
        ) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_lede), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = word, fontFamily = if (serif) FontFamily.Serif else FontFamily.Default)
            lines()
        }
    }
    phone(0, 14, RoundedCornerShape(14.dp), SolidColor(Color(0xFFF7F8FC)), Color(0xFF10203F), true) {
        listOf(1f, 0.7f, 1f, 0.5f).forEach { Box(Modifier.padding(top = 8.dp).fillMaxWidth(it).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFCBD3E6))) }
    }
    phone(1, 114, RoundedCornerShape(22.dp), Brush.linearGradient(listOf(Color(0xFFE6E4FF), Color(0xFFFFE9DC))), Color(0xFF1B1B2A), false) {
        repeat(3) { Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(16.dp).clip(RoundedCornerShape(8.dp)).background(Color.White)) }
    }
    phone(2, 214, RoundedCornerShape(4.dp), SolidColor(Color(0xFFF2EEE6)), Color(0xFF111111), true) {
        repeat(5) { Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(3.dp).background(Color(0xFF111111))) }
    }
    Row(Modifier.offset(14.dp, 268.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf("Classic", "Expressive", "E-ink").forEach { Text(it, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.width(96.dp)) }
    }
}

/** 9: a phone with a lock, and what Lede does without. */
@Composable
private fun YoursDemo(ink: TourInk, on: Boolean) {
    val ms = tourMillis(on, ink)
    val t = ink.at(ms, 6000, 0.7f)
    val pulse = if (ink.still) 1f else (ms % 2600) / 2600f
    Box(Modifier.offset(94.dp, 18.dp).size(136.dp, 206.dp).graphicsLayer { val s = 0.9f + 0.22f * pulse; scaleX = s; scaleY = s; alpha = 0.8f * (1f - pulse) }.border(2.dp, ink.rule, RoundedCornerShape(if (ink.paper) 6.dp else 30.dp)))
    Box(Modifier.offset(112.dp, 36.dp).size(100.dp, 170.dp).border(4.dp, ink.ink, RoundedCornerShape(if (ink.paper) 4.dp else 18.dp)), contentAlignment = Alignment.Center) {
        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(40.dp))
    }
    Row(Modifier.offset(0.dp, 246.dp).width(324.dp), horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally)) {
        listOf("No account", "No ads", "No analytics").forEachIndexed { i, word ->
            val a = seg(t, 0.08f + 0.14f * i, 0.16f + 0.14f * i) * (1f - seg(t, 0.94f, 1f))
            TourChip(ink, word, Modifier.graphicsLayer { alpha = a; translationY = (1f - a) * 8.dp.toPx() })
        }
    }
}
