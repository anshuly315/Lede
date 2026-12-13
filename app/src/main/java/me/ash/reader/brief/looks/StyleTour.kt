package me.ash.reader.brief.looks

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.tour.Interests
import me.ash.reader.brief.ui.GoogleSansFontFamily
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.RevealTitle

/**
 * Lede (startup v2): what a tour page shows and does. The behaviour (Restore, following the picked topics, the
 * terms) lives in BriefTour's [me.ash.reader.brief.tour.rememberTourUi]; the style only draws it.
 */
internal class StartTourUi(
    val firstRun: Boolean,
    val restoring: Boolean,
    val restored: Boolean?,
    val restoredWhat: String?,
    val chosen: Set<String>,
    val applied: Boolean,
    val onRestore: () -> Unit,
    val onToggle: (String) -> Unit,
    val onTerms: () -> Unit,
    val followPicked: () -> Unit,
    val summary: @Composable () -> Unit,
)

/** The tour's buttons: what Next, Back and Skip do on the page shown. */
internal class TourNav(val onNext: () -> Unit, val onBack: () -> Unit, val onSkip: () -> Unit)

/** The three pages: Welcome, Topics, Hold for more (with the terms on the first start). */
internal const val TOUR_PAGES = 3

/** Everything a page draws with: the style, the live tour position (0 Welcome … 2 Hold) and the idle clock. */
internal class TourFrame(
    val style: StartStyle,
    val pos: () -> Float,
    val clock: () -> Float,
    val ui: StartTourUi,
    val nav: TourNav,
    val preview: Boolean,
    val top: Dp,
    val bottom: Dp,
)

/**
 * Lede (startup v2, owner 14 Dec): the three tour pages in [style]. The shared pieces (wordmark, shape, progress
 * marks) are drawn once and glide with [pos]; each page's own text fades out in the first 45 % of a change and
 * the next page's fades in from 50 % with a 14 dp drift. [preview] draws it small and still for Pick your style.
 */
@Composable
internal fun StyleTour(
    style: StartStyle,
    pos: () -> Float,
    ui: StartTourUi,
    nav: TourNav,
    modifier: Modifier = Modifier,
    preview: Boolean = false,
) {
    val sys = WindowInsets.systemBars.asPaddingValues()
    val top = if (preview) 24.dp else sys.calculateTopPadding()
    val bottom = if (preview) 16.dp else sys.calculateBottomPadding()
    // The idle clock (the Expressive shape's turn); still in previews that are not in front, and in E-ink.
    val clock = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val moving = !preview && !style.still()
    if (moving) LaunchedEffect(Unit) {
        val start = withFrameMillis { it }
        while (true) withFrameMillis { clock.value = (it - start).toFloat() }
    }
    val frame = TourFrame(style, pos, { clock.value }, ui, nav, preview, top, bottom)
    StartupTheme(style) {
        Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            TourBackground(frame)
            Box(Modifier.fillMaxHeight().widthIn(max = 480.dp).fillMaxWidth().align(Alignment.TopCenter)) {
                TourShared(frame)
                for (i in 0 until TOUR_PAGES) TourPageSlot(frame, i)
            }
        }
    }
}

/** One page, composed only while it is (partly) on screen, with the page change's fade and drift. */
@Composable
private fun BoxScope.TourPageSlot(f: TourFrame, index: Int) {
    val near = remember { androidx.compose.runtime.derivedStateOf { kotlin.math.abs(f.pos() - index) < 1f } }
    if (!near.value) return
    Box(
        Modifier.fillMaxSize().graphicsLayer {
            val (a, drift) = pageShow(index, f.pos())
            alpha = a
            translationY = drift * 14.dp.toPx()
        },
    ) {
        TourPage(f, index)
    }
}

// ---- Per style ----

@Composable
private fun BoxScope.TourBackground(f: TourFrame) {
    when (f.style) {
        StartStyle.Expressive -> ExpressiveBackground(f)
        StartStyle.Classic -> ClassicBackground(f)
        else -> Unit
    }
}

@Composable
private fun BoxScope.TourShared(f: TourFrame) {
    when (f.style) {
        StartStyle.Expressive -> ExpressiveShared(f)
        StartStyle.Classic -> ClassicShared(f)
        else -> PlainShared(f)
    }
}

@Composable
private fun TourPage(f: TourFrame, index: Int) {
    when (f.style) {
        StartStyle.Expressive -> ExpressivePage(f, index)
        StartStyle.Classic -> ClassicPage(f, index)
        else -> PlainPage(f, index)
    }
}

// ---- The plain pages (until each style has its own) ----

@Composable
private fun BoxScope.PlainShared(f: TourFrame) {
    me.ash.reader.brief.brand.LedeWordmark(28.dp, swish = true, showTag = false, modifier = Modifier.padding(start = 24.dp, top = f.top + 16.dp))
    ProgressDashes(f, Modifier.align(Alignment.TopEnd).padding(end = 24.dp, top = f.top + 28.dp))
}

@Composable
private fun PlainPage(f: TourFrame, index: Int) {
    val scheme = MaterialTheme.colorScheme
    PageColumn(f, topGap = 72.dp) {
        val (title, body) = when (index) {
            0 -> "Read what matters." to "Your feeds, and the AI that sums them up, stay on this phone."
            1 -> "What do you read about?" to pickedLine(f.ui.chosen.size)
            else -> "Hold for more" to "Press and hold any story, folder or setting to see what else it can do."
        }
        Text(title, style = f.style.titleStyle(30f), color = scheme.onSurface)
        Spacer(Modifier.height(10.dp))
        Text(body, style = SansBody, color = LocalStylePalette.current.muted)
        Spacer(Modifier.height(20.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (index) {
                1 -> PlainTopics(f)
                2 -> Column { HoldDemoRows(f); Spacer(Modifier.height(16.dp)); InSettingsLine(f) }
            }
        }
        PageButtons(f, index)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlainTopics(f: TourFrame) {
    val context = LocalContext.current
    val all = remember { Interests.all(context) }
    val scheme = MaterialTheme.colorScheme
    FlowRow(Modifier.verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        all.take(Interests.FIRST + 6).forEach { interest ->
            val on = interest.key in f.ui.chosen
            val shape = RoundedCornerShape(f.style.buttonRadius())
            Text(
                topicName(interest),
                style = SansLabel.copy(fontSize = 14.sp), color = if (on) scheme.onPrimary else scheme.onSurface,
                modifier = Modifier.clip(shape).background(if (on) scheme.primary else scheme.surfaceContainerHigh)
                    .clickable { LedeHaptics.tick(); f.ui.onToggle(interest.key) }.padding(horizontal = 14.dp, vertical = 9.dp),
            )
        }
    }
}

// ---- Parts the styles share ----

/**
 * The real wordmark, drawn once at [height] and moved and scaled at draw time (no re-layout per frame), so it glides
 * between its places on the pages. [place] gets the mark's width, the box's width and the density, and gives its
 * top-left corner (px) and scale.
 */
@Composable
internal fun BoxScope.GlidingWordmark(height: Dp, alpha: () -> Float = { 1f }, place: (markW: Float, boxW: Float, density: Float) -> Pair<Offset, Float>) {
    Box(
        Modifier.matchParentSize().layout { m, c ->
            val p = m.measure(androidx.compose.ui.unit.Constraints())
            layout(c.maxWidth, c.maxHeight) {
                p.placeWithLayer(0, 0) {
                    val (o, s) = place(p.width.toFloat(), c.maxWidth.toFloat(), density)
                    translationX = o.x; translationY = o.y
                    scaleX = s; scaleY = s
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                    this.alpha = alpha()
                }
            }
        },
    ) {
        me.ash.reader.brief.brand.LedeWordmark(height, swish = true, showTag = false)
    }
}

internal fun topicName(interest: Interests.Interest): String = interest.name.replaceFirstChar { it.uppercase() }

internal fun pickedLine(n: Int): String = if (n == 0) "Pick a few. You can change this later." else "$n picked. You can change this later."

/** A page's column: inset for the system bars, [topGap] below the top for the shared header. */
@Composable
internal fun PageColumn(f: TourFrame, topGap: Dp, horizontal: Dp = 24.dp, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().padding(start = horizontal, end = horizontal, top = f.top + topGap, bottom = f.bottom + 16.dp), content = content)
}

/** Three progress marks (dashes): done in ink, the current one orange, the rest pale. They follow the tour position. */
@Composable
internal fun ProgressDashes(f: TourFrame, modifier: Modifier = Modifier, width: Dp = 18.dp) {
    val pal = LocalStylePalette.current
    val scheme = MaterialTheme.colorScheme
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(TOUR_PAGES) { i ->
            Box(
                Modifier.width(width).height(3.dp).clip(RoundedCornerShape(2.dp)).drawWithContent {
                    val p = f.pos()
                    val cur = (1f - kotlin.math.abs(p - i)).coerceIn(0f, 1f)
                    val done = (p - i).coerceIn(0f, 1f)
                    val base = androidx.compose.ui.graphics.lerp(pal.hairline, scheme.onSurface, done)
                    drawRect(androidx.compose.ui.graphics.lerp(base, pal.accent, cur))
                },
            )
        }
    }
}

/** The style's button: filled (primary) or outlined. */
@Composable
internal fun StyleButton(text: String, style: StartStyle, modifier: Modifier = Modifier, filled: Boolean = true, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(style.buttonRadius())
    Box(
        modifier.height(52.dp).clip(shape)
            .then(if (filled) Modifier.background(scheme.primary) else Modifier.border(if (style == StartStyle.Eink) 1.5.dp else 1.dp, if (style == StartStyle.Eink) scheme.onSurface else scheme.outlineVariant, shape))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = SansLabel.copy(fontSize = 16.sp), color = if (filled) scheme.onPrimary else scheme.onSurface, maxLines = 1)
    }
}

/** The page's main label: Next, Follow N topics, Agree and continue. */
internal fun nextLabel(style: StartStyle, index: Int, ui: StartTourUi): String {
    val n = ui.chosen.size
    return when {
        index == 2 -> if (ui.firstRun) "Agree and continue" else "Done"
        index == 1 && n > 0 && !ui.applied -> when (style) {
            StartStyle.Eink -> "Follow $n ${if (n == 1) "section" else "sections"}"
            StartStyle.Expressive -> "Next · $n picked"
            StartStyle.Classic -> "Follow $n ${if (n == 1) "topic" else "topics"}"
        }
        index == 0 && style == StartStyle.Expressive -> "Begin"
        style == StartStyle.Eink -> "Turn the page"
        else -> "Next"
    }
}

/** The buttons at the foot of a page: Restore (Welcome) or Back, then the main one. */
@Composable
internal fun PageButtons(f: TourFrame, index: Int) {
    val ui = f.ui
    if (index == 1 && ui.chosen.isNotEmpty() && !ui.applied && !f.preview) {
        Box(Modifier.padding(bottom = 10.dp)) { ui.summary() }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        val left = when {
            index == 0 && ui.restored != true -> if (ui.restoring) stringResource(R.string.tour_restoring) else stringResource(R.string.tour_restore)
            index > 0 -> "Back"
            else -> null
        }
        if (left != null) StyleButton(left, f.style, Modifier.weight(1f), filled = false) { if (index == 0) ui.onRestore() else f.nav.onBack() }
        StyleButton(nextLabel(f.style, index, ui), f.style, Modifier.weight(if (left != null) 2f else 1f)) { f.nav.onNext() }
    }
    RestoreLine(f, index)
}

/** Under Welcome's buttons while a backup is read, or after. */
@Composable
internal fun RestoreLine(f: TourFrame, index: Int) {
    val ui = f.ui
    if (index != 0 || !(ui.restoring || ui.restored != null)) return
    Text(
        when {
            ui.restoring -> stringResource(R.string.tour_restoring)
            ui.restored == true -> ui.restoredWhat ?: stringResource(R.string.tour_restore_done)
            else -> "That file isn't a Lede backup. Try another one."
        },
        style = MaterialTheme.typography.bodySmall,
        color = if (ui.restored == false) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
    )
}

/** The demo stories of Hold for more. */
internal val HOLD_STORIES = listOf("Rain returns to the north this weekend", "The quiet return of the paper map", "Five books to read this winter")

/**
 * Hold for more: three sample stories. Pressing one draws a ring that grows from the finger; holding it buzzes and
 * opens a small sample menu, as a story does in the lists. A tap does nothing (holds are never taps).
 */
@Composable
internal fun HoldDemoRows(f: TourFrame) {
    val scheme = MaterialTheme.colorScheme
    val pal = LocalStylePalette.current
    val radius = when (f.style) { StartStyle.Expressive -> 16.dp; else -> 0.dp }
    Column(verticalArrangement = Arrangement.spacedBy(if (f.style == StartStyle.Expressive) 4.dp else 0.dp)) {
        HOLD_STORIES.forEachIndexed { i, story ->
            var menu by remember { mutableStateOf(false) }
            val ring = remember { Animatable(0f) }
            var at by remember { mutableStateOf(Offset.Zero) }
            val scope = rememberCoroutineScope()
            val shape = RoundedCornerShape(radius)
            Box {
                Text(
                    story,
                    style = if (f.style == StartStyle.Expressive) SansBody.copy(fontWeight = FontWeight.Medium) else TextStyle(fontFamily = f.style.titleFamily(), fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 21.sp),
                    color = scheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                        .then(
                            when (f.style) {
                                StartStyle.Expressive -> Modifier.clip(shape).background(scheme.surfaceContainerHigh)
                                StartStyle.Classic -> Modifier.border(1.dp, pal.hairline, shape)
                                StartStyle.Eink -> Modifier.drawWithContent {
                                    drawContent()
                                    drawRect(scheme.onSurface, Offset(0f, size.height - 1.dp.toPx()), androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()))
                                }
                            }
                        )
                        .drawWithContent {
                            drawContent()
                            val r = ring.value
                            if (r > 0f && r < 1f) drawCircle(pal.accent.copy(alpha = (1f - r) * .9f), radius = 10.dp.toPx() + 30.dp.toPx() * r, center = at, style = Stroke(2.dp.toPx()))
                        }
                        .then(if (f.preview) Modifier else Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onPress = { o ->
                                    at = o
                                    val still = f.style.still()
                                    val job = scope.launch { if (!still) { ring.snapTo(0f); ring.animateTo(1f, tween(700)) } }
                                    tryAwaitRelease()
                                    job.cancel(); ring.snapTo(0f)
                                },
                                onLongPress = { LedeHaptics.reveal(); menu = true },
                            )
                        })
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                )
                if (!f.preview) DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) { HoldMenuItems { menu = false } }
            }
        }
    }
}

@Composable
private fun HoldMenuItems(close: () -> Unit) {
    listOf("Save for later", "Summarise", "Share", "Mark read").forEach { item ->
        DropdownMenuItem(text = { Text(item) }, onClick = close)
    }
}

/** "In Settings": the dotted Colour word; holding it fills its outline, as in Settings. */
@Composable
internal fun InSettingsLine(f: TourFrame) {
    val pal = LocalStylePalette.current
    val scheme = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    Column {
        Text("IN SETTINGS", style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 1.4.sp), color = pal.muted)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.padding(horizontal = 8.dp)) {
                RevealTitle("Colour", open, { if (!f.preview) open = !open }, style = SansLabel.copy(fontSize = 14.sp), color = scheme.onSurface)
            }
            Spacer(Modifier.width(12.dp))
            Text("Hold a dotted word for its hidden options", style = SansBody.copy(fontSize = 13.sp, lineHeight = 18.sp), color = pal.muted)
        }
    }
}

/** The terms line over Agree and continue (first start only). */
@Composable
internal fun TermsLine(f: TourFrame) {
    if (!f.ui.firstRun) return
    val pal = LocalStylePalette.current
    Text(
        buildAnnotatedString {
            append("By continuing you agree to Lede's ")
            withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)) { append("terms and privacy policy") }
            append(".")
        },
        style = SansBody.copy(fontSize = 12.5.sp, lineHeight = 17.sp), color = pal.muted, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(enabled = !f.preview) { f.ui.onTerms() }.padding(vertical = 8.dp),
    )
}

/** For Pick your style's previews: a tour that shows and does nothing. */
internal fun previewTourUi(): StartTourUi = StartTourUi(
    firstRun = true, restoring = false, restored = null, restoredWhat = null, chosen = emptySet(), applied = false,
    onRestore = {}, onToggle = {}, onTerms = {}, followPicked = {}, summary = {},
)

internal val previewNav = TourNav({}, {}, {})

/**
 * Help & info → Take the tour: the same three pages in the app's style, without the feeds chooser and the terms.
 * Done or Back on the first page closes it.
 */
@Composable
fun TourAgain(onDone: () -> Unit) {
    val style = remember { StartStyle.current() }
    val ui = me.ash.reader.brief.tour.rememberTourUi(firstRun = false, onRestored = {})
    val pos = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var page by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
    fun go(to: Int) { page = to; scope.launch { pos.animateTo(to.toFloat(), style.pageSpec()) } }
    androidx.activity.compose.BackHandler { if (page > 0) go(page - 1) else onDone() }
    StyleTour(
        style, { pos.value }, ui,
        TourNav(
            onNext = {
                when (page) {
                    1 -> { ui.followPicked(); go(2) }
                    2 -> onDone()
                    else -> go(page + 1)
                }
            },
            onBack = { if (page > 0) go(page - 1) else onDone() },
            onSkip = { go(2) },
        ),
    )
}
