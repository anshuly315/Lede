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
            LedeWordmark(26.dp, swish = true, showTag = false)
            Spacer(Modifier.weight(1f))
            val page = (f.pos() + .5f).toInt().coerceIn(0, TOUR_PAGES - 1)
            if (page == 0 && f.ui.restored != true) Text(
                if (f.ui.restoring) stringResource(R.string.tour_restoring) else "Restore a backup",
                style = sans.copy(fontWeight = FontWeight.Medium, fontSize = 13.sp), color = scheme.onSurface,
                modifier = Modifier.clip(RoundedCornerShape(2.dp)).clickable(enabled = !f.preview) { f.ui.onRestore() }.padding(horizontal = 6.dp, vertical = 6.dp),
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

@Composable
private fun Hairline() = Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.onSurface))

@Composable
private fun EinkKicker(text: String) {
    Text(text.uppercase(), style = sans.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = .14.em), color = MaterialTheme.colorScheme.onSurface)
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
    val date = remember { java.text.SimpleDateFormat("EEEE d MMMM", java.util.Locale.getDefault()).format(java.util.Date()).uppercase() }
    PageColumn(f, topGap = 70.dp, horizontal = 22.dp) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                listOf("WELCOME", date, "YOUR EDITION").forEachIndexed { i, t ->
                    Text(t, style = sans.copy(fontWeight = FontWeight.Medium, fontSize = me.ash.reader.brief.ui.LedeText.Floor, letterSpacing = .08.em), color = scheme.onSurface, maxLines = 1)
                    if (i < 2) Spacer(Modifier.weight(1f))
                }
            }
            Hairline()
            Spacer(Modifier.height(12.dp))
            Text("All your news on one calm front page.", style = serif.copy(fontWeight = FontWeight.SemiBold, fontSize = 31.sp, lineHeight = 34.sp), color = scheme.onSurface)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                Column(Modifier.weight(1.05f)) {
                    PlateEight(Modifier.fillMaxWidth().aspectRatio(.8f))
                    Text("Plate VIII. A new edition every morning. Nothing leaves this phone.", style = serif.copy(fontStyle = FontStyle.Italic, fontSize = 11.5.sp, lineHeight = 15.sp), color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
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
                    EinkKicker("Inside: 3 pages")
                }
            }
            Spacer(Modifier.height(16.dp))
            EinkKicker("In this edition")
            Spacer(Modifier.height(6.dp))
            Hairline()
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(vertical = 10.dp)) {
                listOf(Triple("I", "Pick your sections", "Topics you read about"), Triple("II", "Hold for more", "Long press does more"), Triple("III", "Your feeds", "Where they live")).forEachIndexed { i, (n, t, s) ->
                    if (i > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(scheme.onSurface))
                    Column(Modifier.weight(1f).padding(start = if (i == 0) 0.dp else 10.dp, end = 8.dp)) {
                        Text(n, style = sans.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = .14.em), color = scheme.onSurface)
                        Text(t, style = serif.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, lineHeight = 17.sp), color = scheme.onSurface, modifier = Modifier.padding(top = 4.dp))
                        Text(s, style = sans.copy(fontSize = 11.5.sp, lineHeight = 15.sp), color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
            Hairline()
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(R.string.tour_skip), style = sans.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp), color = scheme.onSurface,
                modifier = Modifier.clickable(enabled = !f.preview) { f.nav.onSkip() }.drawBehind {
                    drawRect(scheme.onSurface, Offset(0f, size.height - 1.5.dp.toPx()), Size(size.width, 1.5.dp.toPx()))
                },
            )
        }
        StyleButton(nextLabel(StartStyle.Eink, 0, f.ui), StartStyle.Eink, Modifier.fillMaxWidth()) { f.nav.onNext() }
        RestoreLine(f, 0)
    }
}

/**
 * "Plate VIII": a small front page drawn in ink: a woodcut sun beside a small Lede (letters only) masthead, a double
 * rule, a hatched picture and columns of lines.
 */
@Composable
private fun PlateEight(modifier: Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    Box(modifier.border(1.dp, ink).padding(8.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(26.dp, 16.dp)) { drawWoodcutSun(Offset(size.width / 2f, size.height * .95f), size.height * .55f, ink, 1f.dp.toPx()) }
                Spacer(Modifier.width(4.dp))
                // The small masthead: Lede's letters only, in ink.
                androidx.compose.foundation.Image(remember(ink) { me.ash.reader.brief.brand.ledeLettersVector(ink) }, "Lede", Modifier.height(18.dp).aspectRatio(me.ash.reader.brief.brand.MARK_W / me.ash.reader.brief.brand.MARK_H))
            }
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(2.dp).background(ink)); Spacer(Modifier.height(2.dp)); Box(Modifier.fillMaxWidth().height(.7.dp).background(ink))
            Spacer(Modifier.height(6.dp))
            Canvas(Modifier.fillMaxWidth().weight(1f)) {
                val w = size.width; val h = size.height
                val pic = Rect(0f, 0f, w * .58f, h * .55f)
                drawHatch(pic, ink, 3.dp.toPx())
                var y = 0f
                while (y < h * .55f) { drawRect(ink.copy(alpha = .7f), Offset(w * .64f, y), Size(w * .36f, .8.dp.toPx())); y += 4.dp.toPx() }
                y = h * .62f
                while (y < h) {
                    drawRect(ink.copy(alpha = .7f), Offset(0f, y), Size(w * .47f, .8.dp.toPx()))
                    drawRect(ink.copy(alpha = .7f), Offset(w * .53f, y), Size(w * .47f, .8.dp.toPx()))
                    y += 4.dp.toPx()
                }
            }
        }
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
    Text(title, style = serif.copy(fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 33.sp), color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun EinkTopics(f: TourFrame) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val all = remember { Interests.all(context) }
    var expanded by remember { mutableStateOf(false) }
    val chosen = f.ui.chosen
    PageColumn(f, topGap = 70.dp, horizontal = 22.dp) {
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
                                    .clickable(enabled = !f.preview) { LedeHaptics.tick(); f.ui.onToggle(interest.key) },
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
                    modifier = Modifier.padding(top = 6.dp).clickable(enabled = !f.preview) { expanded = true }.padding(vertical = 8.dp),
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
    PageColumn(f, topGap = 70.dp, horizontal = 22.dp) {
        EinkTitle("Last tip", "Hold for more")
        Spacer(Modifier.height(8.dp))
        Text("Press and hold any story, folder or setting to see what else it can do.", style = serif.copy(fontSize = 15.sp, lineHeight = 21.sp), color = scheme.onSurface)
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
