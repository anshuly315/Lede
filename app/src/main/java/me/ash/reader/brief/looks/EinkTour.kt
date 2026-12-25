package me.ash.reader.brief.looks

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import me.ash.reader.R
import me.ash.reader.brief.brand.LedeWordmark
import me.ash.reader.brief.tour.Interests
import me.ash.reader.brief.ui.GoogleSansFontFamily
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.NewsreaderFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.Image
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.Constraints
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import me.ash.reader.brief.brand.MAST_RATIO
import me.ash.reader.brief.ui.LedeText
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role

// Lede (startup v2, owner 14 Dec): the E-ink tour, a newspaper. Paper and ink only, square corners, no motion: pages
// step. Welcome is a front page whose picture is "Plate VIII", a small front page with a woodcut sun and a small
// Lede masthead; Topics a sections checklist under a slim header; Hold for more ruled rows. The folio counts pages.

private val sans = TextStyle(fontFamily = GoogleSansFontFamily)
private val serif = TextStyle(fontFamily = NewsreaderFontFamily)

@Composable
internal fun BoxScope.EinkShared(f: TourFrame) {
    val scheme = MaterialTheme.colorScheme
    // The slim header: the wordmark, the folio (or Restore on Welcome) and a double rule.
    Column(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = f.top + 14.dp)) {
        Row(Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically) {
            // Lede (owner, 23 Dec): the masthead Lede keeps its orange curves on the paper pages (navy letters by day).
            val dark = startupDark()
            val letters = remember(dark) { me.ash.reader.brief.brand.ledeMastLetters(if (dark) WarmWhite else Navy) }
            val waves = remember { me.ash.reader.brief.brand.ledeMastWaves(null) }
            Box(Modifier.height(29.dp).aspectRatio(MAST_RATIO)) {
                Image(letters, "Lede", Modifier.matchParentSize())
                Image(waves, null, Modifier.matchParentSize())
            }
            Spacer(Modifier.weight(1f))
            val page = (f.pos() + .5f).toInt().coerceIn(0, TOUR_PAGES - 1)
            if (page == 0 && f.ui.restored != true) Text(
                if (f.ui.restoring) stringResource(R.string.tour_restoring) else "Restore a backup",
                style = sans.copy(fontWeight = FontWeight.Medium, fontSize = 13.sp), color = scheme.onSurface,
                modifier = Modifier.clip(RoundedCornerShape(2.dp)).clickable(enabled = !f.preview, role = Role.Button) { f.ui.onRestore() }.padding(horizontal = 6.dp, vertical = 6.dp),
            ) else Text("Page ${page + 1} of $TOUR_PAGES", style = serif.copy(fontStyle = FontStyle.Italic, fontSize = 13.sp), color = scheme.onSurface)
        }
        Spacer(Modifier.height(8.dp))
        EinkDoubleRule()
    }
}

/** The newspaper double rule: 3 dp over 1 dp. */
@Composable
internal fun EinkDoubleRule(color: Color = MaterialTheme.colorScheme.onSurface) {
    Box(Modifier.fillMaxWidth().height(3.dp).background(color))
    Spacer(Modifier.height(3.dp))
    Box(Modifier.fillMaxWidth().height(1.dp).background(color))
}

/** The one colour on the paper pages: Lede's orange, a little lighter on the dark page. */
@Composable
private fun einkAccent(): Color = if (startupDark()) OrangeLight else Orange

@Composable
private fun Hairline() = Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.onSurface))

@Composable
private fun EinkKicker(text: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Text(text.uppercase(), style = sans.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = .14.em), color = color)
}

@Composable
internal fun EinkPage(f: TourFrame, index: Int) {
    when (index) {
        0 -> EinkWelcome(f)
        1 -> EinkTopics(f)
        else -> EinkHold(f)
    }
}

@Composable
private fun EinkWelcome(f: TourFrame) {
    val scheme = MaterialTheme.colorScheme
    val date = remember { SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(Date()).uppercase() }
    PageColumn(f, 0, topGap = 70.dp, horizontal = 22.dp) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                listOf("WELCOME", date, "YOUR EDITION").forEachIndexed { i, t ->
                    Text(t, style = sans.copy(fontWeight = FontWeight.Medium, fontSize = LedeText.Floor, letterSpacing = .08.em), color = scheme.onSurface, maxLines = 1)
                    if (i < 2) Spacer(Modifier.weight(1f))
                }
            }
            Hairline()
            Spacer(Modifier.height(12.dp))
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_all_your_news_on_one_calm), style = serif.copy(fontWeight = FontWeight.SemiBold, fontSize = 33.sp, lineHeight = 36.sp), color = scheme.onSurface)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                Column(Modifier.weight(1.05f)) {
                    PlateEight(Modifier.fillMaxWidth().aspectRatio(1f), live = !f.preview)
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_a_new_edition_every_morning_nothing), style = serif.copy(fontStyle = FontStyle.Italic, fontSize = 11.5.sp, lineHeight = 15.sp), color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                }
                Spacer(Modifier.width(12.dp))
                Box(Modifier.width(1.dp).fillMaxHeight().background(scheme.onSurface))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontSize = 40.sp, fontWeight = FontWeight.SemiBold)) { append("Y") }
                            append("our feeds, and the AI that sums them up, stay on this phone. Three quick pages and you are reading.")
                        },
                        style = serif.copy(fontSize = 15.sp, lineHeight = 21.sp), color = scheme.onSurface,
                    )
                    Spacer(Modifier.height(10.dp))
                    EinkKicker("Inside: 3 pages", einkAccent()) // the mock-up's orange accents (owner, 22 Dec)
                }
            }
            Spacer(Modifier.height(16.dp))
            EinkDoubleRule()
            Spacer(Modifier.height(10.dp))
            EinkKicker("In this edition")
            Spacer(Modifier.height(6.dp))
            Hairline()
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(vertical = 10.dp)) {
                listOf(Triple("I", "Pick your sections", "Topics you read about"), Triple("II", "Hold for more", "Long press does more"), Triple("III", "Your feeds", "Where they live")).forEachIndexed { i, (n, t, s) ->
                    if (i > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(scheme.onSurface))
                    Column(Modifier.weight(1f).padding(start = if (i == 0) 0.dp else 10.dp, end = 8.dp)) {
                        Text(n, style = serif.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.sp), color = einkAccent())
                        Text(t, style = serif.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, lineHeight = 17.sp), color = scheme.onSurface, modifier = Modifier.padding(top = 4.dp))
                        Text(s, style = sans.copy(fontSize = 11.5.sp, lineHeight = 15.sp), color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
            Hairline()
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Page 1 of $TOUR_PAGES", style = serif.copy(fontStyle = FontStyle.Italic, fontSize = 13.sp), color = scheme.onSurface) // the folio (the header holds Restore here)
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(R.string.tour_skip), style = sans.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp), color = scheme.onSurface,
                modifier = Modifier.clickable(enabled = !f.preview, role = Role.Button) { f.nav.onSkip() }.drawBehind {
                    drawRect(Orange, Offset(0f, size.height - 2.dp.toPx()), Size(size.width, 2.dp.toPx()))
                },
            )
        }
        StyleButton(nextLabel(StartStyle.Eink, 0, f.ui), StartStyle.Eink, Modifier.fillMaxWidth()) { f.nav.onNext() }
        RestoreLine(f, 0)
    }
}

/**
 * Welcome's picture, as the approved mock-up: a small front page being set. A sun and Lede masthead, a double rule,
 * then two columns of hatched pictures and solid lines that print in one after another, stay, clear and print again
 * (every 3.4 s). [live] off (the small preview) shows the whole page, still.
 */
@Composable
private fun PlateEight(modifier: Modifier, live: Boolean) {
    val ink = MaterialTheme.colorScheme.onSurface
    val clock = remember { androidx.compose.runtime.mutableFloatStateOf(-1f) }
    if (live) LaunchedEffect(Unit) {
        // By frames: E-ink turns the app's animations off, and this one is the page's own.
        val t0 = androidx.compose.runtime.withFrameNanos { it }
        while (true) clock.floatValue = (androidx.compose.runtime.withFrameNanos { it } - t0) / 1_000_000f
    }
    fun alphaOf(i: Int): Float {
        val t = clock.floatValue
        if (t < 0f) return .9f
        val p = t % 3400f
        return .1f + .8f * eIO(seg(p, 120f + i * 140f, 320f + i * 140f)) * (1f - eIO(seg(p, 2880f, 3280f)))
    }
    Box(modifier.border(1.dp, ink).padding(8.dp)) {
        Canvas(Modifier.matchParentSize()) {
            val u = size.width / 134f
            // The masthead's sun, the double rule, then the columns.
            drawPaperSun(Offset(18f * u, 2f * u), 40f * u, ink.copy(alpha = alphaOf(0)))
            drawRect(ink.copy(alpha = alphaOf(1)), Offset(0f, 27f * u), Size(size.width, 2.5f * u))
            drawRect(ink.copy(alpha = alphaOf(1)), Offset(0f, 32.5f * u), Size(size.width, 1f * u))
            drawPlateBody(0f, 40.5f * u, size.width, size.height - 40.5f * u, u, big = false, ink = ink, first = 2, alphaOf = ::alphaOf)
        }
        // The small masthead: Lede's letters only, in ink.
        Image(
            remember(ink) { me.ash.reader.brief.brand.ledeMastLetters(ink) }, "Lede",
            Modifier.fillMaxWidth().layout { m, c ->
                val uw = c.maxWidth / 134f
                val p = m.measure(Constraints.fixed((52f * uw).toInt(), (52f * uw / MAST_RATIO).toInt()))
                layout(c.maxWidth, (22f * uw).toInt()) { p.place((64f * uw).toInt(), (22f * uw).toInt() - p.height) }
            }.graphicsLayer { alpha = alphaOf(0) },
        )
    }
}

/**
 * The columns of the paper page the mock-up sets (small on Welcome, [big] at the end of the E-ink first start):
 * a wide column and a narrow one behind a rule, each a hatched picture over solid lines; the big page has a second
 * story under a hairline in each. Each piece takes its ink from [alphaOf], counted from [first], so they print one
 * after another. Returns nothing; draws inside ([x], [y]) [w] x [h], on the mock-up's unit [u].
 */
internal fun DrawScope.drawPlateBody(x: Float, y: Float, w: Float, h: Float, u: Float, big: Boolean, ink: Color, first: Int, alphaOf: (Int) -> Float) {
    val gap = (if (big) 14f else 7f) * u
    val c1w = (w - gap) * 1.6f / 2.6f
    val c2x = x + c1w + gap
    val c2w = w - c1w - gap * 2f
    val barH = (if (big) 6f else 4f) * u
    val margin = (if (big) 8f else 5f) * u
    var n = first
    fun picture(px: Float, py: Float, pw: Float, ph: Float): Float {
        val a = alphaOf(n++)
        clipRect(px, py, px + pw, py + ph) {
            val step = (if (big) 7f else 5f) * u
            var d = -ph
            while (d < pw) { drawLine(ink.copy(alpha = a), Offset(px + d, py + ph), Offset(px + d + ph, py), strokeWidth = (if (big) 2f else 1.5f) * u); d += step }
        }
        drawRect(ink.copy(alpha = a), Offset(px, py), Size(pw, ph), style = Stroke(1f * u))
        return py + ph
    }
    fun bars(px: Float, py0: Float, pw: Float, widths: List<Float>): Float {
        var py = py0
        widths.forEach { pct -> py += margin; drawRect(ink.copy(alpha = alphaOf(n++)), Offset(px, py), Size(pw * pct / 100f, barH)); py += barH }
        return py
    }
    fun hair(px: Float, py: Float, pw: Float): Float {
        drawRect(ink.copy(alpha = alphaOf(n++)), Offset(px, py + 14f * u), Size(pw, 1f * u))
        return py + 14f * u + 1f * u + 12f * u
    }
    // The wide column.
    var py = picture(x, y, c1w, (if (big) 120f else 44f) * u)
    py = bars(x, py, c1w, listOf(100f, 92f, 100f, 64f))
    if (big) {
        py = hair(x, py, c1w)
        py = picture(x, py, c1w, 56f * u)
        bars(x, py, c1w, listOf(100f, 96f, 100f, 70f))
    }
    // The narrow one, behind its rule.
    drawRect(ink.copy(alpha = .9f), Offset(c2x, y), Size(1f * u, h))
    val cx = c2x + gap
    py = picture(cx, y, c2w, (if (big) 70f else 24f) * u)
    py = bars(cx, py, c2w, listOf(100f, 80f, 100f, 90f, 55f))
    if (big) {
        py = hair(cx, py, c2w)
        bars(cx, py - margin + 0f, c2w, listOf(100f, 85f, 100f, 92f, 100f, 60f, 100f, 78f))
    }
}

/** Diagonal hatching inside [r], with its frame (E-ink's picture placeholder). */
internal fun DrawScope.drawHatch(r: Rect, ink: Color, step: Float) {
    clipRect(r.left, r.top, r.right, r.bottom) {
        var x = r.left - r.height
        while (x < r.right) {
            drawLine(ink.copy(alpha = .75f), Offset(x, r.bottom), Offset(x + r.height, r.top), strokeWidth = .8f * density)
            x += step
        }
    }
    drawRect(ink, r.topLeft, r.size, style = Stroke(1f * density))
}

/**
 * The mock-up's sun (owner, 23 Dec: the app drew a different one): seven rays fanning from the middle of the horizon,
 * a solid half disc over them, the horizon line and two short lines under it. Drawn [w] wide (its box is 2 : 1) with
 * its top left at [o].
 */
internal fun DrawScope.drawPaperSun(o: Offset, w: Float, ink: Color) {
    val k = w / 60f
    fun p(x: Float, y: Float) = Offset(o.x + x * k, o.y + y * k)
    for ((x, y) in listOf(30f to 4f, 16f to 7f, 44f to 7f, 5f to 14f, 55f to 14f, 1f to 22f, 59f to 22f)) drawLine(ink, p(30f, 24f), p(x, y), strokeWidth = 1.4f * k)
    drawArc(ink, 180f, 180f, true, p(20f, 14f), Size(20f * k, 20f * k))
    drawLine(ink, p(0f, 24f), p(60f, 24f), strokeWidth = 1.2f * k)
    drawLine(ink, p(8f, 27f), p(52f, 27f), strokeWidth = .9f * k)
    drawLine(ink, p(16f, 29.5f), p(44f, 29.5f), strokeWidth = .9f * k)
}

/** A woodcut sun on a horizon: a half disc with a ring of rays (ink only). */
internal fun DrawScope.drawWoodcutSun(c: Offset, r: Float, ink: Color, stroke: Float) {
    clipRect(top = 0f, bottom = c.y) {
        drawCircle(ink, r * .55f, c, style = Stroke(stroke))
        for (i in 0..12) {
            val a = PI.toFloat() + i / 12f * PI.toFloat()
            val ca = cos(a); val sa = sin(a)
            drawLine(ink, Offset(c.x + ca * r * .72f, c.y + sa * r * .72f), Offset(c.x + ca * r * (if (i % 2 == 0) 1.05f else .92f), c.y + sa * r * (if (i % 2 == 0) 1.05f else .92f)), strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
    drawLine(ink, Offset(c.x - r * 1.2f, c.y), Offset(c.x + r * 1.2f, c.y), strokeWidth = stroke)
}

@Composable
private fun EinkTitle(kicker: String, title: String) {
    EinkKicker(kicker)
    Spacer(Modifier.height(6.dp))
    Text(title, style = serif.copy(fontWeight = FontWeight.SemiBold, fontSize = 34.sp, lineHeight = 37.sp), color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun EinkTopics(f: TourFrame) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val all = remember { Interests.all(context) }
    var expanded by remember { mutableStateOf(false) }
    val chosen = f.ui.chosen
    PageColumn(f, 1, topGap = 70.dp, horizontal = 22.dp) {
        EinkTitle("Sections", "What do you read about?")
        Spacer(Modifier.height(6.dp))
        Text(pickedLine(chosen.size), style = sans.copy(fontSize = 13.5.sp), color = scheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val rowH = 40.dp
            val rows = ((maxHeight - 36.dp) / rowH).toInt().coerceIn(1, 14)
            val ordered = (all.take(Interests.FIRST) + all.drop(Interests.FIRST).filter { it.key in chosen } + all.drop(Interests.FIRST)).distinct()
            val shown = if (expanded) all else ordered.take(rows * 2)
            Column(Modifier.then(if (expanded) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
                shown.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        pair.forEach { interest ->
                            val on = interest.key in chosen
                            Row(
                                Modifier.weight(1f).height(rowH).drawBehind { drawRect(scheme.onSurface.copy(alpha = .35f), Offset(0f, size.height - 1f), Size(size.width, 1f)) }
                                    // Lede (audit, 24 Dec, accessibility): a picked topic is read out as picked (it only looked picked).
                                    .toggleable(value = on, enabled = !f.preview, role = Role.Checkbox) { LedeHaptics.tick(); f.ui.onToggle(interest.key) },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(topicName(interest), style = serif.copy(fontSize = 15.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal), color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Box(
                                    Modifier.size(18.dp).background(if (on) scheme.onSurface else Color.Transparent).border(1.5.dp, scheme.onSurface),
                                    contentAlignment = Alignment.Center,
                                ) { if (on) Icon(Icons.Rounded.Check, null, tint = scheme.surface, modifier = Modifier.size(14.dp)) }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                if (!expanded && all.size > shown.size) Text(
                    "All ${all.size} sections", style = sans.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp), color = scheme.onSurface,
                    modifier = Modifier.padding(top = 6.dp).clickable(enabled = !f.preview, role = Role.Button) { expanded = true }.padding(vertical = 8.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        PageButtons(f, 1)
    }
}

@Composable
private fun EinkHold(f: TourFrame) {
    val scheme = MaterialTheme.colorScheme
    PageColumn(f, 2, topGap = 70.dp, horizontal = 22.dp) {
        EinkTitle("Last tip", "Hold for more")
        Spacer(Modifier.height(8.dp))
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_press_and_hold_any_story_folder), style = serif.copy(fontSize = 15.sp, lineHeight = 21.sp), color = scheme.onSurface)
        Spacer(Modifier.height(14.dp))
        Hairline()
        Column(Modifier.weight(1f)) {
            HoldDemoRows(f)
            Spacer(Modifier.height(22.dp))
            InSettingsLine(f)
        }
        TermsLine(f)
        PageButtons(f, 2)
    }
}
