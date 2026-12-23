package me.ash.reader.brief.looks

import androidx.compose.material.icons.rounded.Check
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ash.reader.R
import me.ash.reader.brief.brand.LedeWordmark
import me.ash.reader.brief.tour.Interests
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.groupShape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

// Lede (startup v2, owner 14 Dec): the Expressive tour. A soft lilac and peach page (deep violet at night), the small
// wordmark top left, Skip top right, three progress bars, and one coloured shape in the middle that turns and changes
// form (cookie → sun → clover, one turn in 6 s) with the page's icon upright inside. Between pages it moves up a
// little and changes colour; its size stays nearly the same (176 dp on Welcome, 144 dp on Topics and Hold).

/** The shape's size (dp) and its centre's height below the top inset (dp), on Welcome and from Topics on. */
private const val SHAPE_WELCOME = 148f // Lede (owner, 23 Dec): a little smaller, and the title under it, so the topics get more room
private const val SHAPE_LATER = 148f // the same size and place on every page; it only changes form and colour
// Lede (owner, 22 Dec): the mock-up's 188 and 130 are measured from the top of its 780 tall phone, whose status bar is
// 24; below the bar that is 164 and 106 (the app had them 24 lower, which squeezed everything under the shape).
private const val SHAPE_Y_WELCOME = 134f
private const val SHAPE_Y_LATER = 134f

/** Where a page's title starts below the top inset (dp): the mock-up's 318 and 216, less its 24 status bar. */
private const val TITLE_Y_WELCOME = 228f
private const val TITLE_Y_LATER = 228f

/** The hand of Hold for more (Material's touch hand without its arcs), on a 24 unit grid; its fingertip is at 11.5, 7.5. */
internal val HAND_PATH: Path by lazy {
    PathParser().parsePathString("M18.84 15.87l-4.54-2.26c-.17-.07-.35-.11-.54-.11H13v-6c0-.83-.67-1.5-1.5-1.5S10 6.67 10 7.5v10.74l-3.43-.72c-.08-.01-.15-.03-.24-.03-.31 0-.59.13-.79.33l-.79.8 4.94 4.94c.27.27.65.44 1.06.44h6.79c.75 0 1.33-.55 1.44-1.28l.75-5.27c.01-.07.02-.14.02-.2 0-.62-.38-1.16-.91-1.38z").toPath()
}

/** One stroke of a page picture: a rounded box (a box with no height is a line), and how much it is filled. */
private class IconPiece(val x: Float, val y: Float, val w: Float, val h: Float, val r: Float, val fill: Float)

// Welcome: a page and its three lines. Topics: four tiles, the last one round and filled. Hold: all four meet at the fingertip.
private val ICON_PAGE = listOf(IconPiece(66f, 70f, 68f, 62f, 10f, 0f), IconPiece(78f, 88f, 44f, .1f, 0f, 0f), IconPiece(78f, 102f, 44f, .1f, 0f, 0f), IconPiece(78f, 116f, 26f, .1f, 0f, 0f))
private val ICON_TILES = listOf(IconPiece(68f, 68f, 27f, 27f, 8f, 0f), IconPiece(105f, 68f, 27f, 27f, 8f, 0f), IconPiece(68f, 105f, 27f, 27f, 8f, 0f), IconPiece(105f, 105f, 27f, 27f, 13.5f, 1f))
private val ICON_TIP = List(4) { IconPiece(90.3f, 73.3f, 16f, 16f, 8f, 0f) }

/**
 * The page's picture inside the shape: thick white lines with round ends on the shape's own 200 unit grid.
 * Lede (owner, 23 Dec): the pictures turn into each other instead of one fading out and the next fading in. The
 * page's frame and three lines become the four tiles; the tiles then draw together into a ring at the fingertip
 * while the hand grows out of that point. On Hold the hand presses every 1.6 s, two rings going out from its tip.
 */
private fun DrawScope.drawPageIcons(c: Offset, size: Float, pos: Float, t: Float) {
    val u = size / 200f
    fun at(x: Float, y: Float) = Offset(c.x + (x - 100f) * u, c.y + (y - 100f) * u)
    val line = Stroke(7f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val q = pos.coerceIn(0f, 2f)
    val k = eIO(if (q <= 1f) q else q - 1f)
    val from = if (q <= 1f) ICON_PAGE else ICON_TILES
    val to = if (q <= 1f) ICON_TILES else ICON_TIP
    // The pieces: gone by the time the hand is whole.
    val pieces = if (q <= 1f) 1f else 1f - seg(k, .55f, .95f)
    if (pieces > 0f) for (i in 0..3) {
        val a = from[i]; val b = to[i]
        val o = at(mixf(a.x, b.x, k), mixf(a.y, b.y, k))
        val sz = Size(mixf(a.w, b.w, k) * u, mixf(a.h, b.h, k) * u)
        val r = CornerRadius(mixf(a.r, b.r, k) * u)
        val fill = mixf(a.fill, b.fill, k)
        if (fill > .01f) drawRoundRect(Color.White.copy(alpha = pieces * fill), o, sz, r)
        drawRoundRect(Color.White.copy(alpha = pieces), o, sz, r, style = line)
    }
    // The hand, growing out of its fingertip.
    if (q > 1f) {
        val a = seg(k, .3f, .85f)
        if (a > 0f) {
            val grow = mixf(.25f, 1f, eOut(seg(k, .3f, 1f)))
            val hp = (t % 1600f) / 1600f
            val press = if (k >= 1f) sin(PI.toFloat() * minOf(1f, hp / .35f)) else 0f
            val tip = at(98.3f, 81.3f)
            if (t > 0f && k >= 1f) {
                val r1 = eOut(seg(hp, .12f, .75f))
                if (hp > .12f) drawCircle(Color.White.copy(alpha = (1f - r1) * .9f), (8f + 26f * r1) * u, tip, style = Stroke(3f * u))
                val r2 = eOut(seg(hp, .3f, .95f))
                if (hp > .3f) drawCircle(Color.White.copy(alpha = (1f - r2) * .6f), (8f + 26f * r2) * u, tip, style = Stroke(2f * u))
            }
            val hk = 3.4f * (1f - .05f * press) * u
            val o = at(59.2f, 55.8f + 3f * press)
            scale(grow, tip) {
                withTransform({ translate(o.x, o.y); scale(hk, hk, Offset.Zero) }) { drawPath(HAND_PATH, Color.White.copy(alpha = a)) }
            }
        }
    }
}

/** The shape's centre and size (px) at tour position [p]. */
internal fun expressiveShapeAt(p: Float, top: Float, width: Float, d: Float): Pair<Offset, Float> {
    val k = eIO(p.coerceIn(0f, 1f))
    return Offset(width / 2f, top + mixf(SHAPE_Y_WELCOME, SHAPE_Y_LATER, k) * d) to mixf(SHAPE_WELCOME, SHAPE_LATER, k) * d
}

/** The shape's colours at tour position [p]: one pair per page, blended between. */
internal fun expressiveColoursAt(p: Float): Pair<Color, Color> {
    val q = p.coerceIn(0f, 2f)
    val i = q.toInt().coerceAtMost(1)
    val f = q - i
    return lerp(FORM_COLOURS[i].first, FORM_COLOURS[i + 1].first, f) to lerp(FORM_COLOURS[i].second, FORM_COLOURS[i + 1].second, f)
}

@Composable
internal fun BoxScope.ExpressiveBackground(f: TourFrame) {
    val dark = LocalStylePalette.current.dark
    Canvas(Modifier.matchParentSize()) { drawExpressiveSky(dark) }
}

/** Expressive's page: soft lilac into peach by day; deep violet with a soft violet and blue glow at night. */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawExpressiveSky(dark: Boolean) {
    val w = size.width; val h = size.height
    if (!dark) {
        // Lede (owner, 22 Dec, as the mock-up): soft lilac with three patches of colour, clearly there.
        drawRect(Brush.verticalGradient(0f to Color(0xFFF3EFFC), .6f to Color(0xFFFBF9FF), 1f to Color(0xFFFBF9FF)))
        drawExpressivePatches(false, 1f)
    } else {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF1B1538), Color(0xFF15112A), Color(0xFF110E22))))
        drawRect(Brush.radialGradient(listOf(Color(0x553D2C8C), Color(0x003D2C8C)), center = Offset(w * .5f, h * .2f), radius = w * .9f))
        drawRect(Brush.radialGradient(listOf(Color(0x332D5BD8), Color(0x002D5BD8)), center = Offset(w * .9f, h * .75f), radius = w * .8f))
    }
}

/**
 * The three soft patches of colour on Expressive's light page (the mock-up's glow): violet at the top left, orange
 * at the right, blue at the foot. [alpha] fades them (Pick your style shows them only behind Expressive).
 */
internal fun DrawScope.drawExpressivePatches(dark: Boolean, alpha: Float) {
    if (alpha <= 0f || dark) return
    val u = size.width / 360f
    fun patch(colour: Color, a: Float, cx: Float, cy: Float, rx: Float, ry: Float) {
        val centre = Offset(size.width * cx, size.height * cy)
        scale(1f, ry / rx, centre) {
            drawCircle(Brush.radialGradient(0f to colour.copy(alpha = a * alpha), .7f to colour.copy(alpha = 0f), center = centre, radius = rx * u), rx * u, centre)
        }
    }
    patch(Color(0xFF7C5CFF), .22f, .08f, .06f, 280f, 240f)
    patch(Color(0xFFFF8A2A), .20f, 1f, .34f, 300f, 260f)
    patch(Color(0xFF2D5BD8), .14f, .2f, 1f, 300f, 260f)
}

@Composable
internal fun BoxScope.ExpressiveShared(f: TourFrame) {
    val scheme = MaterialTheme.colorScheme
    val pal = LocalStylePalette.current
    // The three progress bars along the top.
    Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = f.top + 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(TOUR_PAGES) { i ->
            Box(
                Modifier.weight(1f).height(6.dp).clip(CircleShape).background(pal.hairline).drawFill { (f.pos() - i + 1f).coerceIn(0f, 1f) to scheme.primary },
            )
        }
    }
    LedeWordmark(32.dp, swish = true, showTag = false, modifier = Modifier.padding(start = 22.dp, top = f.top + 28.dp))
    // Skip, until the last page.
    Text(
        stringResource(R.string.tour_skip),
        style = SansLabel.copy(fontSize = 15.sp), color = scheme.primary,
        modifier = Modifier.align(Alignment.TopEnd).padding(end = 12.dp, top = f.top + 26.dp)
            .graphicsLayer { alpha = (2f - f.pos() * 1.6f).coerceIn(0f, 1f) }
            .clip(RoundedCornerShape(50)).clickable(enabled = !f.preview) { f.nav.onSkip() }.padding(horizontal = 10.dp, vertical = 6.dp),
    )
    // The shape, drawn once for all pages.
    var at by remember { mutableStateOf(Offset.Zero) }
    Canvas(Modifier.matchParentSize().onGloballyPositioned { at = it.positionInWindow() }) {
        val (c, s) = expressiveShapeAt(f.pos(), f.top.toPx(), size.width, density)
        drawExpressiveShape(c, s * .36f, f.clock(), colours = expressiveColoursAt(f.pos()))
        // The page's picture, upright inside the shape; the next page's fades in as the old one fades out.
        drawPageIcons(c, s, f.pos(), f.clock())
        // Where the bridge picks the shape up when the tour ends.
        if (!f.preview) { TourHandoff.centre = c + at; TourHandoff.clock = f.clock() }
    }
}

/** A fill from the left, its share and colour read at draw time. */
private fun Modifier.drawFill(part: () -> Pair<Float, Color>): Modifier = this.drawWithContent {
    drawContent()
    val (k, c) = part()
    if (k > 0f) drawRect(c, size = androidx.compose.ui.geometry.Size(size.width * k, size.height))
}

@Composable
internal fun ExpressivePage(f: TourFrame, index: Int) {
    val scheme = MaterialTheme.colorScheme
    val pal = LocalStylePalette.current
    val gap = if (index == 0) TITLE_Y_WELCOME.dp else TITLE_Y_LATER.dp
    PageColumn(f, topGap = gap) {
        val (title, body) = when (index) {
            0 -> "Welcome to Lede" to "Your feeds, and the AI that sums them up, stay on this phone."
            1 -> "What do you read about?" to pickedLine(f.ui.chosen.size)
            else -> "Hold for more" to "Press and hold any story, folder or setting to see what else it can do."
        }
        Text(title, style = StartStyle.Expressive.titleStyle(26f).copy(fontWeight = FontWeight.Bold), color = scheme.onSurface, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Text(body, style = SansBody.copy(fontSize = 13.5.sp, lineHeight = 19.sp), color = pal.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(if (index == 1) 16.dp else if (index == 0) 28.dp else 22.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (index) {
                0 -> JoinedPoints()
                1 -> ExpressiveTiles(f)
                else -> Column { ExpressiveHoldRows(f); Spacer(Modifier.height(18.dp)); InSettingsLine(f) }
            }
        }
        when (index) {
            0 -> {
                if (f.ui.restored != true) Text(
                    buildAnnotatedString {
                        append("Coming from another phone? ")
                        withStyle(SpanStyle(color = scheme.primary, fontWeight = FontWeight.SemiBold)) { append(if (f.ui.restoring) stringResource(R.string.tour_restoring) else stringResource(R.string.tour_restore)) }
                    },
                    style = SansBody.copy(fontSize = 13.5.sp), color = pal.muted, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).clickable(enabled = !f.preview) { f.ui.onRestore() }.padding(vertical = 10.dp),
                )
                StyleButton(nextLabel(StartStyle.Expressive, 0, f.ui), StartStyle.Expressive, Modifier.fillMaxWidth(), height = 56.dp) { f.nav.onNext() }
                RestoreLine(f, 0)
            }
            else -> {
                if (index == 1 && f.ui.chosen.isNotEmpty() && !f.ui.applied && !f.preview) Box(Modifier.padding(bottom = 8.dp)) { f.ui.summary() }
                if (index == 2) TermsLine(f)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextLink("Back") { f.nav.onBack() }
                    StyleButton(nextLabel(StartStyle.Expressive, index, f.ui), StartStyle.Expressive, Modifier.weight(1f), height = 56.dp) { f.nav.onNext() }
                }
            }
        }
    }
}

@Composable
private fun TextLink(text: String, onClick: () -> Unit) {
    Text(
        text, style = SansLabel.copy(fontSize = 15.sp), color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 14.dp),
    )
}

/** Welcome's two points on joined tonal cards. */
@Composable
private fun JoinedPoints() {
    val scheme = MaterialTheme.colorScheme
    val pal = LocalStylePalette.current
    val points = listOf("Pick what you read about", "Hold things for more")
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        points.forEachIndexed { i, text ->
            Row(
                Modifier.fillMaxWidth().clip(groupShape(i, points.size, 24.dp, 6.dp)).background(scheme.surfaceContainerHigh).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // The mock-up's soft peach square with the orange point in it.
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(12.dp)).background(if (pal.dark) Color(0xFF3A2416) else Color(0xFFFFE2D2)), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(pal.accent))
                }
                Spacer(Modifier.width(14.dp))
                Text(text, style = SansLabel.copy(fontWeight = FontWeight.Medium), color = scheme.onSurface)
            }
        }
    }
}

/** Hold for more's stories on joined tonal rows (the shared demo rows draw the press ring and the menu). */
@Composable
private fun ExpressiveHoldRows(f: TourFrame) = HoldDemoRows(f)

/** Topics: 3-D tiles (the topic's Fluent emoji picture) in a grid; picked tiles fill with the primary container and a ring. */
@Composable
private fun ExpressiveTiles(f: TourFrame) {
    val context = LocalContext.current
    val all = remember { Interests.all(context) }
    val scheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    val chosen = f.ui.chosen
    val ordered = remember(expanded) { (all.take(Interests.FIRST) + all.drop(Interests.FIRST).filter { it.key in chosen } + all.drop(Interests.FIRST)).distinct() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Lede (owner, 23 Dec): "A little of everything" was cut short in a small tile. It is a wide row of its own
        // above the grid now, its whole name showing; the other topics are smaller tiles under it, so more of them fit.
        val tileH = 72.dp
        val wideH = 48.dp
        val gap = 8.dp
        val rows = ((maxHeight - 36.dp - wideH) / (tileH + gap)).toInt().coerceIn(1, 6)
        val shown = if (expanded) all else ordered.take(rows * 3 + 1)
        Column {
            LazyVerticalGrid(GridCells.Fixed(3), Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap), userScrollEnabled = expanded) {
                items(shown.size, key = { shown[it].key }, span = { androidx.compose.foundation.lazy.grid.GridItemSpan(if (shown[it].key == Interests.MIX) maxLineSpan else 1) }) { i ->
                    val interest = shown[i]
                    val on = interest.key in chosen
                    val shape = RoundedCornerShape(24.dp)
                    if (interest.key == Interests.MIX) {
                        Row(
                            Modifier.height(wideH)
                                .clip(shape)
                                .background(if (on) scheme.primaryContainer else scheme.surfaceContainerHigh)
                                .border(if (on) 2.dp else 0.dp, if (on) scheme.primary else Color.Transparent, shape)
                                .clickable(enabled = !f.preview) { LedeHaptics.tick(); f.ui.onToggle(interest.key) }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Image(painterResource(topicEmoji(interest.key)), null, Modifier.size(28.dp))
                            Text(
                                topicName(interest), style = SansLabel.copy(fontSize = 14.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium),
                                color = if (on) scheme.onPrimaryContainer else scheme.onSurface, maxLines = 1, modifier = Modifier.padding(start = 10.dp),
                            )
                        }
                        return@items
                    }
                    // Lede (owner, 24 Dec: "build the startup changes"): a topic that has one of Lede's drawn covers (the
                    // ones Add feeds shows) wears it here too, its name in white along the foot; the rest keep their
                    // 3-D picture tile. A picked cover gets the ring and a tick.
                    val cover = topicCover(interest.key)
                    if (cover != null) {
                        Box(
                            Modifier.height(tileH)
                                .clip(shape)
                                .border(if (on) 2.5.dp else 0.dp, if (on) scheme.primary else Color.Transparent, shape)
                                .clickable(enabled = !f.preview) { LedeHaptics.tick(); f.ui.onToggle(interest.key) },
                        ) {
                            Image(
                                painterResource(cover), null, Modifier.fillMaxSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop, alignment = Alignment.TopCenter,
                            )
                            Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color(0xE6060A18))))
                            Text(
                                topicName(interest), style = SansLabel.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                                color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 6.dp, vertical = 7.dp),
                            )
                            if (on) Box(
                                Modifier.align(Alignment.TopEnd).padding(6.dp).size(18.dp).clip(androidx.compose.foundation.shape.CircleShape).background(scheme.primary),
                                contentAlignment = Alignment.Center,
                            ) { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Check, null, Modifier.size(13.dp), tint = scheme.onPrimary) }
                        }
                        return@items
                    }
                    Column(
                        Modifier.height(tileH)
                            .clip(shape)
                            .background(if (on) scheme.primaryContainer else scheme.surfaceContainerHigh)
                            .border(if (on) 2.dp else 0.dp, if (on) scheme.primary else Color.Transparent, shape)
                            .clickable(enabled = !f.preview) { LedeHaptics.tick(); f.ui.onToggle(interest.key) }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Image(painterResource(topicEmoji(interest.key)), null, Modifier.size(32.dp))
                        Text(
                            topicName(interest), style = SansLabel.copy(fontSize = 12.5.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium),
                            color = if (on) scheme.onPrimaryContainer else scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
            if (!expanded && all.size > shown.size) Text(
                "All topics", style = SansLabel.copy(fontSize = 14.sp), color = scheme.primary,
                modifier = Modifier.align(Alignment.End).clip(RoundedCornerShape(50)).clickable(enabled = !f.preview) { expanded = true }.padding(horizontal = 8.dp, vertical = 8.dp),
            )
        }
    }
}

/** Lede's drawn cover for a topic (tools/covers/lit, as in Add feeds), where there is one. */
private fun topicCover(key: String): Int? = when (key) {
    "technology" -> R.drawable.topic_tech
    "science" -> R.drawable.topic_science
    "psychology & mental health" -> R.drawable.topic_mind
    "finance", "economics", "business" -> R.drawable.topic_money
    "food & cooking" -> R.drawable.topic_food
    "travel" -> R.drawable.topic_travel
    "sports" -> R.drawable.topic_sport
    "health & fitness", "wellness & self-care" -> R.drawable.topic_health
    "news & politics" -> R.drawable.topic_world
    "books & reading" -> R.drawable.topic_books
    "film & television", "entertainment" -> R.drawable.topic_movies
    "music" -> R.drawable.topic_music
    "gaming" -> R.drawable.topic_gaming
    "space & astronomy" -> R.drawable.topic_space
    else -> null
}

/** The topic's 3-D picture (the Fluent emoji Add feeds uses). */
internal fun topicEmoji(key: String): Int = when (key) {
    Interests.MIX -> R.drawable.emoji3d_uplifting
    "technology" -> R.drawable.emoji3d_tech
    "data science & analytics" -> R.drawable.emoji3d_programming
    "science" -> R.drawable.emoji3d_science
    "psychology & mental health", "wellness & self-care", "relationships & dating", "parenting" -> R.drawable.emoji3d_health
    "finance", "economics", "real estate", "business", "career & job market" -> R.drawable.emoji3d_money
    "cryptocurrency & web3" -> R.drawable.emoji3d_crypto
    "entrepreneurship & startups" -> R.drawable.emoji3d_startups
    "food & cooking" -> R.drawable.emoji3d_food
    "travel" -> R.drawable.emoji3d_travel
    "sports", "automotive" -> R.drawable.emoji3d_sport
    "health & fitness" -> R.drawable.emoji3d_fitness
    "news & politics", "law & legal", "military & defense" -> R.drawable.emoji3d_politics
    "books & reading", "education", "history", "philosophy", "religion & spirituality" -> R.drawable.emoji3d_books
    "film & television", "entertainment", "true crime" -> R.drawable.emoji3d_movies
    "anime & manga" -> R.drawable.emoji3d_comics
    "comedy & humor", "internet culture & social media" -> R.drawable.emoji3d_humor
    "music" -> R.drawable.emoji3d_music
    "gaming" -> R.drawable.emoji3d_gaming
    "photography" -> R.drawable.emoji3d_photography
    "space & astronomy" -> R.drawable.emoji3d_space
    "agriculture", "environment & sustainability", "weather & climate", "pets & animals" -> R.drawable.emoji3d_planet
    "architecture", "home & garden", "lifestyle", "diy & crafts", "hobbies & collections" -> R.drawable.emoji3d_home
    "arts & culture", "design" -> R.drawable.emoji3d_arts
    "fashion & beauty" -> R.drawable.emoji3d_fashion
    "productivity & organization" -> R.drawable.emoji3d_focus
    else -> R.drawable.emoji3d_world
}
