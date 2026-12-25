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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.shadow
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.tour.Interests
import me.ash.reader.brief.ui.GoogleSansFontFamily
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.RevealTitle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import me.ash.reader.brief.brand.LedeWordmark
import me.ash.reader.brief.ui.style.LedeMotion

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
) = StartupScale { StyleTourPages(style, pos, ui, nav, modifier, preview) }

@Composable
private fun StyleTourPages(style: StartStyle, pos: () -> Float, ui: StartTourUi, nav: TourNav, modifier: Modifier, preview: Boolean) {
    val sys = WindowInsets.systemBars.asPaddingValues()
    val top = if (preview) 24.dp else sys.calculateTopPadding()
    val bottom = if (preview) 16.dp else sys.calculateBottomPadding()
    // The status and navigation bar icons follow the style's page (dark icons on light pages, light at night).
    if (!preview) LookSystemBars(!startupDark())
    // The idle clock (the Expressive shape's turn); still in previews that are not in front, and in E-ink.
    val clock = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val moving = !preview && !style.still() && LedeMotion.factor > 0f // Lede (polish 11): still with Motion off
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
            translationY = if (f.style == StartStyle.Eink) 0f else drift * 14.dp.toPx() // E-ink: a soft fade, nothing moves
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
        StartStyle.Eink -> Unit
    }
}

@Composable
private fun BoxScope.TourShared(f: TourFrame) {
    when (f.style) {
        StartStyle.Expressive -> ExpressiveShared(f)
        StartStyle.Classic -> ClassicShared(f)
        StartStyle.Eink -> EinkShared(f)
    }
}

@Composable
private fun TourPage(f: TourFrame, index: Int) {
    when (f.style) {
        StartStyle.Expressive -> ExpressivePage(f, index)
        StartStyle.Classic -> ClassicPage(f, index)
        StartStyle.Eink -> EinkPage(f, index)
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
            val p = m.measure(Constraints())
            layout(c.maxWidth, c.maxHeight) {
                p.placeWithLayer(0, 0) {
                    val (o, s) = place(p.width.toFloat(), c.maxWidth.toFloat(), density)
                    translationX = o.x; translationY = o.y
                    scaleX = s; scaleY = s
                    transformOrigin = TransformOrigin(0f, 0f)
                    this.alpha = alpha()
                }
            }
        },
    ) {
        LedeWordmark(height, swish = true, showTag = false)
    }
}

internal fun topicName(interest: Interests.Interest): String = interest.name.replaceFirstChar { it.uppercase() }

internal fun pickedLine(n: Int): String = if (n == 0) "Pick a few. You can change this later." else "$n picked. You can change this later."

/**
 * A page's column: inset for the system bars, [topGap] below the top for the shared header.
 * Lede (26 Dec, TalkBack): the page that comes in says its number, so a turn is heard as well as seen. The name sits here and
 * not on the whole screen: a named page lying over the header keeps Skip from a screen reader.
 */
@Composable
internal fun PageColumn(f: TourFrame, page: Int, topGap: Dp, horizontal: Dp = 24.dp, content: @Composable ColumnScope.() -> Unit) {
    val name = stringResource(R.string.lede_t_document_page_n, page + 1, TOUR_PAGES)
    Column(
        Modifier.fillMaxSize().padding(start = horizontal, end = horizontal, top = f.top + topGap, bottom = f.bottom + 16.dp)
            .then(if (f.preview) Modifier else Modifier.semantics { isTraversalGroup = true; paneTitle = name }),
        content = content,
    )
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
internal fun StyleButton(text: String, style: StartStyle, modifier: Modifier = Modifier, filled: Boolean = true, height: Dp = 52.dp, pad: Dp = 0.dp, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(style.buttonRadius())
    Box(
        modifier.height(height).clip(shape)
            .then(if (filled) Modifier.background(scheme.primary) else Modifier.border(if (style == StartStyle.Eink) 1.5.dp else 1.dp, if (style == StartStyle.Eink) scheme.onSurface else scheme.outlineVariant, shape))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = pad),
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
        val snug = f.style == StartStyle.Classic // the mock-up: Restore / Back as wide as its word, the main button the rest
        if (left != null) StyleButton(left, f.style, if (snug) Modifier else Modifier.weight(1f), filled = false, pad = if (snug) 21.dp else 0.dp) { if (index == 0) ui.onRestore() else f.nav.onBack() }
        StyleButton(nextLabel(f.style, index, ui), f.style, Modifier.weight(if (left != null && !snug) 2f else 1f)) { f.nav.onNext() }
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
 * Hold for more: three sample stories, drawn in the style's own rows. Pressing one draws the orange ring at the
 * finger; holding it buzzes and opens the style's own small menu beside it (owner, 22 Dec, as the approved mock-up).
 * Once, when the page arrives, the second story shows it by itself: the ring, then the menu, then both go.
 * A tap does nothing (holds are never taps).
 */
@Composable
internal fun HoldDemoRows(f: TourFrame) {
    val scheme = MaterialTheme.colorScheme
    val pal = LocalStylePalette.current
    val orange = if (pal.dark) OrangeLight else Orange
    val scope = rememberCoroutineScope()
    val ring = remember { Animatable(0f) }
    var ringRow by remember { mutableStateOf(-1) }
    var ringAt by remember { mutableStateOf<Offset?>(null) }
    var menuRow by remember { mutableStateOf(-1) }
    var auto by remember { mutableStateOf(false) }
    val still = f.style.still()
    fun clear() { menuRow = -1; ringRow = -1; auto = false; scope.launch { ring.snapTo(0f) } }
    if (!f.preview) LaunchedEffect(Unit) {
        androidx.compose.runtime.snapshotFlow { f.pos() >= 1.98f }.first { it }
        kotlinx.coroutines.delay(400)
        if (ringRow >= 0 || menuRow >= 0) return@LaunchedEffect
        auto = true; ringAt = null; ringRow = 1
        if (still) ring.snapTo(1f) else ring.animateTo(1f, tween(500))
        if (!auto) return@LaunchedEffect
        menuRow = 1
        kotlinx.coroutines.delay(2400)
        if (auto) clear()
    }
    val n = HOLD_STORIES.size
    Column(verticalArrangement = Arrangement.spacedBy(when (f.style) { StartStyle.Expressive -> 3.dp; StartStyle.Classic -> 8.dp; StartStyle.Eink -> 0.dp })) {
        HOLD_STORIES.forEachIndexed { i, story ->
            Box {
                Text(
                    story,
                    style = if (f.style == StartStyle.Eink) TextStyle(fontFamily = f.style.titleFamily(), fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp) else SansBody.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                    color = scheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                        .then(
                            when (f.style) {
                                StartStyle.Expressive -> Modifier.clip(me.ash.reader.brief.ui.groupShape(i, n, 24.dp, 6.dp)).background(scheme.surfaceContainerHigh)
                                StartStyle.Classic -> Modifier.border(1.dp, pal.hairline)
                                StartStyle.Eink -> Modifier.drawWithContent {
                                    drawContent()
                                    drawRect(scheme.onSurface, Offset.Zero, Size(size.width, 1.dp.toPx()))
                                    if (i == n - 1) drawRect(scheme.onSurface, Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx()))
                                }
                            }
                        )
                        .drawWithContent {
                            drawContent()
                            val p = ring.value
                            if (ringRow == i && p > 0f) {
                                // Lede (owner, 23 Dec): the ring was larger than the row (Classic) and cut by it (Expressive);
                                // it is 26 dp now and sits on the row's middle line, at the finger.
                                val r = 13.dp.toPx() * (.6f + .4f * p)
                                val edge = r + 5.dp.toPx()
                                val c = Offset((ringAt?.x ?: (size.width * .52f)).coerceIn(edge, (size.width - edge).coerceAtLeast(edge)), size.height / 2f)
                                drawCircle(orange.copy(alpha = .15f * p), r + 4.dp.toPx(), c)
                                drawCircle(orange.copy(alpha = p), r, c, style = Stroke(2.dp.toPx()))
                            }
                        }
                        .then(if (f.preview) Modifier else Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onPress = { o ->
                                    auto = false; menuRow = -1; ringAt = o; ringRow = i
                                    val job = scope.launch { ring.snapTo(if (still) 1f else 0f); if (!still) ring.animateTo(1f, tween(320)) }
                                    tryAwaitRelease()
                                    if (menuRow != i) { job.cancel(); ring.snapTo(0f); ringRow = -1 }
                                },
                                onLongPress = { LedeHaptics.reveal(); menuRow = i },
                            )
                        })
                        .padding(horizontal = when (f.style) { StartStyle.Expressive -> 16.dp; StartStyle.Classic -> 14.dp; StartStyle.Eink -> 0.dp }, vertical = if (f.style == StartStyle.Classic) 12.dp else 13.5.dp),
                )
                if (!f.preview && menuRow == i) {
                    val d = LocalDensity.current
                    Popup(
                        offset = with(d) { IntOffset(120.dp.roundToPx(), 44.dp.roundToPx()) },
                        onDismissRequest = { clear() },
                        properties = PopupProperties(focusable = !auto),
                    ) { HoldMenu(f.style, still) { clear() } }
                }
            }
        }
    }
}

/** The sample menu in the style's own look: a soft white card (Expressive, Classic) or paper with an ink edge and a hard shadow (E-ink). */
@Composable
private fun HoldMenu(style: StartStyle, still: Boolean, close: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val pal = LocalStylePalette.current
    val show = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { show.animateTo(1f, tween(260)) }
    val eink = style == StartStyle.Eink
    val shape = RoundedCornerShape(when (style) { StartStyle.Expressive -> 18.dp; StartStyle.Classic -> 14.dp; StartStyle.Eink -> 2.dp })
    val fill = if (eink) scheme.surface else if (pal.dark) scheme.surfaceContainerHighest else Color.White
    val line = if (eink) scheme.onSurface.copy(alpha = .2f) else pal.hairline.copy(alpha = .6f)
    Box(Modifier.padding(start = 2.dp, top = 2.dp, end = 14.dp, bottom = 22.dp).graphicsLayer { alpha = show.value; translationY = (1f - show.value) * 10.dp.toPx(); val k = .94f + .06f * show.value; scaleX = k; scaleY = k }) {
        if (eink) Box(Modifier.matchParentSize().offset(4.dp, 4.dp).background(scheme.onSurface, shape))
        Column(
            Modifier.width(176.dp)
                .then(if (eink) Modifier else Modifier.shadow(14.dp, shape, ambientColor = Color(0x660E244D), spotColor = Color(0x660E244D)))
                .clip(shape).background(fill)
                .then(if (eink) Modifier.border(1.5.dp, scheme.onSurface, shape) else if (style == StartStyle.Classic) Modifier.border(1.dp, pal.hairline, shape) else Modifier),
        ) {
            listOf("Save for later", "Summarise", "Share", "Mark read").forEachIndexed { i, item ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(line))
                Text(item, style = SansBody.copy(fontSize = 14.sp), color = scheme.onSurface, modifier = Modifier.fillMaxWidth().clickable(onClick = close).padding(horizontal = 14.dp, vertical = 10.dp))
            }
        }
    }
}

/** "In Settings": the dotted Colour word; holding it fills its outline, as in Settings. */
@Composable
internal fun InSettingsLine(f: TourFrame) {
    val pal = LocalStylePalette.current
    val scheme = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    Column {
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_in_settings), style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 1.4.sp), color = pal.muted)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.padding(horizontal = 8.dp)) {
                RevealTitle("Colour", open, { if (!f.preview) open = !open }, style = SansLabel.copy(fontSize = 14.sp), color = scheme.onSurface)
            }
            Spacer(Modifier.width(12.dp))
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_hold_a_dotted_word_for_its), style = SansBody.copy(fontSize = 13.sp, lineHeight = 18.sp), color = pal.muted)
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
    fun go(to: Int) { page = to; scope.launch { pos.turnTo(style, to.toFloat()) } }
    BackHandler { if (page > 0) go(page - 1) else onDone() }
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
