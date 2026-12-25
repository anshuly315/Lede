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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.RadioButtonChecked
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import me.ash.reader.R
import me.ash.reader.brief.tour.Interests
import me.ash.reader.brief.ui.GoogleSansFontFamily
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.NewsreaderFontFamily
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import me.ash.reader.brief.brand.MARK_H
import me.ash.reader.brief.brand.MARK_W
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role

// Lede (startup v2, owner 14 Dec): the Classic tour ("B + C"). A flat page: Skip top left and three dashes top right,
// an ink double rule, the big centred wordmark, NEWS, UNDERSTOOD., a full-width orange rule, then a large serif
// headline on the left. From Topics on the wordmark has glided to the top left and the pages are ruled: Topics is a
// ruled index of square cells, Hold for more square rows. Buttons have 10 dp corners. No circle, no rounded sheet.

// Lede (owner, 22 Dec): sizes and places are the approved mock-up's, measured below its 24 status bar: the mark 190
// wide at 80 on Welcome and 92 wide at 6 from Topics on.
private const val MARK_BIG = 76.7f
private const val MARK_SMALL = 37.2f
private const val MARK_Y_BIG = 80f
private const val MARK_Y_SMALL = 6f
private const val MARK_X_SMALL = 22f

/** Where the mark is at tour position [p]: its left and top (px) and its scale. */
private fun markAt(p: Float, top: Float, markW: Float, boxW: Float, d: Float): Pair<Offset, Float> {
    val k = eIO(p.coerceIn(0f, 1f))
    return Offset(mixf((boxW - markW) / 2f, MARK_X_SMALL * d, k), top + mixf(MARK_Y_BIG, MARK_Y_SMALL, k) * d) to mixf(1f, MARK_SMALL / MARK_BIG, k)
}

@Composable
internal fun BoxScope.ClassicBackground(f: TourFrame) {
    val dark = LocalStylePalette.current.dark
    Canvas(Modifier.matchParentSize()) {
        // Lede (owner, 22-23 Dec): as Expressive carries its shape and E-ink its newspaper, Classic carries the rings
        // of the circle behind its card: five fine rings round the point the wordmark's curves start from (the
        // second dashed, the fourth dotted). They are Welcome's, and fade as the mark goes to the top.
        run {
            val boxW = minOf(size.width, 480.dp.toPx())
            val markW = MARK_BIG * (MARK_W / MARK_H) * density
            val (o, s) = markAt(f.pos(), f.top.toPx(), markW, boxW, density)
            val fade = 1f - eIO(f.pos().coerceIn(0f, 1f))
            if (fade > 0f) {
                val u = size.width / 360f
                val c = Offset((size.width - boxW) / 2f + o.x + .8376f * markW * s, o.y + .457f * MARK_BIG * density * s)
                val line = if (dark) Color.White else Navy
                val radii = listOf(50f, 95f, 150f, 215f, 290f)
                val alphas = listOf(.2f, .2f, .13f, .16f, .07f)
                radii.forEachIndexed { i, r ->
                    val effect = when (i) {
                        1 -> PathEffect.dashPathEffect(floatArrayOf(2f * u, 7f * u))
                        3 -> PathEffect.dashPathEffect(floatArrayOf(.1f * u, 9f * u))
                        else -> null
                    }
                    drawCircle(line.copy(alpha = alphas[i] * fade * (if (dark) .6f else 1f)), r * u, c, style = Stroke((if (i == 3) 2.6f else 1.3f) * u, pathEffect = effect, cap = StrokeCap.Round))
                }
            }
        }
        if (dark) return@Canvas
        // The mock-up's three lights: a cool blue from the top right, white in the middle, and a warm orange one
        // that sits at the point the wordmark's curves start from and follows the mark to the top.
        val u = size.width / 360f
        fun light(colour: Color, a: Float, c: Offset, rx: Float, ry: Float, end: Float) = scale(1f, ry / rx, c) {
            drawCircle(Brush.radialGradient(0f to colour.copy(alpha = a), end to colour.copy(alpha = 0f), center = c, radius = rx * u), rx * u, c)
        }
        light(Color(0xFF2D7FF9), .16f, Offset(size.width * 1.1f, -size.height * .1f), 500f, 420f, .6f)
        light(Color.White, 1f, Offset(size.width * .5f, size.height * .4f), 520f, 420f, .7f)
        val boxW = minOf(size.width, 480.dp.toPx())
        val markW = MARK_BIG * (MARK_W / MARK_H) * density
        val (o, s) = markAt(f.pos(), f.top.toPx(), markW, boxW, density)
        val k = eIO(f.pos().coerceIn(0f, 1f))
        val c = Offset((size.width - boxW) / 2f + o.x + .8376f * markW * s, o.y + .457f * MARK_BIG * density * s)
        light(Color(0xFFFF8A2A), mixf(.22f, .2f, k), c, 380f, 380f, .6f)
    }
}

@Composable
internal fun BoxScope.ClassicShared(f: TourFrame) {
    GlidingWordmark(MARK_BIG.dp) { markW, boxW, d -> markAt(f.pos(), f.top.value * d, markW, boxW, d) }
    ProgressDashes(f, Modifier.align(Alignment.TopEnd).padding(end = 22.dp, top = f.top + 16.dp), width = 16.dp)
}

/** Classic's kicker: small orange capitals. */
@Composable
private fun Kicker(text: String) {
    Text(text.uppercase(), style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = .14.em), color = LocalStylePalette.current.kicker)
}

/** An ink rule [h] thick. */
@Composable
private fun Rule(h: Float = 1f, color: Color = LocalStylePalette.current.rule) {
    Box(Modifier.fillMaxWidth().height(h.dp).background(color))
}

@Composable
internal fun ClassicPage(f: TourFrame, index: Int) {
    when (index) {
        0 -> ClassicWelcome(f)
        1 -> ClassicTopics(f)
        else -> ClassicHold(f)
    }
}

@Composable
private fun ClassicWelcome(f: TourFrame) {
    val scheme = MaterialTheme.colorScheme
    val pal = LocalStylePalette.current
    Box {
        Text(
            stringResource(R.string.tour_skip), style = SansLabel.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium), color = pal.muted,
            modifier = Modifier.padding(start = 12.dp, top = f.top + 3.dp).clip(RoundedCornerShape(50)).clickable(enabled = !f.preview, role = Role.Button) { f.nav.onSkip() }.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
    PageColumn(f, 0, topGap = 52.dp, horizontal = 22.dp) {
        // The ink double rule over the masthead.
        Rule(2f, pal.rule); Spacer(Modifier.height(4.dp)); Rule(1f, pal.rule)
        Spacer(Modifier.height(113.dp)) // the wordmark sits here (drawn once, it glides)
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_news_understood), style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 2.sp), color = pal.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(14.dp))
        Rule(3f, pal.accent)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(27.dp))
            Kicker("Welcome to Lede")
            Spacer(Modifier.height(12.dp))
            Text(
                buildAnnotatedString {
                    append("Read what matters.\n")
                    withStyle(SpanStyle(color = pal.blue)) { append("Skip the rest.") }
                },
                style = TextStyle(fontFamily = NewsreaderFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 44.sp, lineHeight = 45.5.sp),
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(16.dp))
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_your_feeds_and_the_ai_that), style = SansBody.copy(fontSize = 15.sp, lineHeight = 21.75.sp), color = pal.muted)
            Spacer(Modifier.height(22.dp))
            Rule(1f, pal.hairline)
            listOf(Icons.AutoMirrored.Rounded.Sort to "Pick what you read about", Icons.Rounded.RadioButtonChecked to "Hold things for more").forEach { (icon, text) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, tint = pal.accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(14.dp))
                    Text(text, style = SansBody.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium), color = scheme.onSurface)
                }
                Rule(1f, pal.hairline)
            }
        }
        Spacer(Modifier.height(12.dp))
        PageButtons(f, 0)
    }
}

/** A page's kicker and 34 sp title; the ink rule under them sits 110 dp below the kicker whatever the title's length (the mock-up's 206). */
@Composable
private fun ClassicTitle(kicker: String, title: String, trailing: (@Composable BoxScope.() -> Unit)? = null) {
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().heightIn(min = 110.dp)) {
        Column(Modifier.padding(end = if (trailing != null) 76.dp else 0.dp)) {
            Kicker(kicker)
            Spacer(Modifier.height(8.dp))
            Text(title, style = TextStyle(fontFamily = NewsreaderFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 34.sp, lineHeight = 36.7.sp), color = scheme.onSurface)
            Spacer(Modifier.height(10.dp))
        }
        if (trailing != null) trailing()
    }
    Rule(2f)
}

@Composable
private fun ClassicTopics(f: TourFrame) {
    val scheme = MaterialTheme.colorScheme
    val pal = LocalStylePalette.current
    val context = LocalContext.current
    val all = remember { Interests.all(context) }
    var expanded by remember { mutableStateOf(false) }
    val chosen = f.ui.chosen
    PageColumn(f, 1, topGap = 72.dp, horizontal = 22.dp) {
        ClassicTitle("Your signal", "What do you read about?")
        Row(Modifier.fillMaxWidth().padding(top = 9.dp, bottom = 11.dp)) {
            Text("${chosen.size} picked", style = SansLabel.copy(fontSize = 12.5.sp), color = scheme.onSurface, modifier = Modifier.weight(1f))
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_change_this_any_time), style = SansBody.copy(fontSize = 12.5.sp), color = pal.muted)
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val cellH = 45.dp
            val rows = ((maxHeight - 36.dp) / cellH).toInt().coerceIn(1, 14)
            val ordered = (all.take(Interests.FIRST) + all.drop(Interests.FIRST).filter { it.key in chosen } + all.drop(Interests.FIRST)).distinct()
            val shown = if (expanded) all else ordered.take(rows * 2)
            Column(Modifier.then(if (expanded) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
                // The ruled index: square cells, a 4 dp colour bar per topic; a picked cell turns navy with a white tick.
                Column(Modifier.border(1.dp, pal.hairline)) {
                    shown.chunked(2).forEach { pair ->
                        Row {
                            pair.forEach { interest ->
                                val on = interest.key in chosen
                                Row(
                                    Modifier.weight(1f).height(cellH).border(.5.dp, pal.hairline)
                                        .background(if (on) scheme.primary else Color.Transparent)
                                        // Lede (audit, 24 Dec, accessibility): a picked topic is read out as picked (it only looked picked).
                                        .toggleable(value = on, enabled = !f.preview, role = Role.Checkbox) { LedeHaptics.tick(); f.ui.onToggle(interest.key) }
                                        .padding(start = 12.dp, end = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(Modifier.width(4.dp).height(18.dp).background(Interests.colour(interest, all.indexOf(interest))))
                                    Spacer(Modifier.width(10.dp))
                                    Text(topicName(interest), style = SansBody.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Medium), color = if (on) scheme.onPrimary else scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    if (on) Icon(Icons.Rounded.Check, null, tint = scheme.onPrimary, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                if (!expanded && all.size > shown.size) Text(
                    "+ ${all.size - shown.size} more", style = SansLabel.copy(fontSize = 14.sp), color = pal.blue,
                    modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(6.dp)).clickable(enabled = !f.preview, role = Role.Button) { expanded = true }.padding(vertical = 8.dp, horizontal = 2.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        PageButtons(f, 1)
    }
}

@Composable
private fun ClassicHold(f: TourFrame) {
    val scheme = MaterialTheme.colorScheme
    val pal = LocalStylePalette.current
    PageColumn(f, 2, topGap = 72.dp, horizontal = 22.dp) {
        ClassicTitle("One last thing", "Hold for more") {
            // The 64 dp tonal disc with the filled hand, at the side: the bridge's opening starts from it.
            val tint = scheme.onPrimaryContainer
            Box(
                Modifier.align(Alignment.TopEnd).offset(x = (-6).dp, y = 16.dp).size(64.dp).onGloballyPositioned { if (!f.preview) TourHandoff.centre = it.boundsInWindow().center }
                    .clip(CircleShape).background(scheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(34.dp)) { scale(size.width / 24f, Offset.Zero) { drawPath(HAND_PATH, tint) } }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_press_and_hold_any_story_folder), style = SansBody, color = pal.muted)
        Spacer(Modifier.height(22.dp))
        Column(Modifier.weight(1f)) {
            HoldDemoRows(f)
            Spacer(Modifier.height(20.dp))
            InSettingsLine(f)
        }
        TermsLine(f)
        PageButtons(f, 2)
    }
}
