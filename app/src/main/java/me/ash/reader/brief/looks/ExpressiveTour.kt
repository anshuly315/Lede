package me.ash.reader.brief.looks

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.TouchApp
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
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
import kotlin.math.abs

// Lede (startup v2, owner 14 Dec): the Expressive tour. A soft lilac and peach page (deep violet at night), the small
// wordmark top left, Skip top right, three progress bars, and one coloured shape in the middle that turns and changes
// form (cookie → sun → clover, one turn in 6 s) with the page's icon upright inside. Between pages it moves up a
// little and changes colour; its size stays nearly the same (176 dp on Welcome, 144 dp on Topics and Hold).

/** The shape's size (dp) and its centre's height below the top inset (dp), on Welcome and from Topics on. */
private const val SHAPE_WELCOME = 176f
private const val SHAPE_LATER = 144f
private const val SHAPE_Y_WELCOME = 188f // Lede (owner, 15 Dec): as the approved mock-up (was 172)
private const val SHAPE_Y_LATER = 130f // Lede (owner, 15 Dec): as the approved mock-up (was 118)

/** The page icon inside the shape. */
private val PAGE_ICONS: List<ImageVector> = listOf(Icons.AutoMirrored.Outlined.Article, Icons.Outlined.Apps, Icons.Outlined.TouchApp)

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
        drawRect(Brush.verticalGradient(listOf(Color(0xFFF3EDFB), Color(0xFFFAF6FB), Color(0xFFF7F1F6))))
        drawRect(Brush.radialGradient(listOf(Color(0x66FFD9C4), Color(0x00FFD9C4)), center = Offset(w * .95f, h * .12f), radius = w * .9f))
        drawRect(Brush.radialGradient(listOf(Color(0x55D8CCFF), Color(0x00D8CCFF)), center = Offset(w * .05f, h * .45f), radius = w * .8f))
    } else {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF1B1538), Color(0xFF15112A), Color(0xFF110E22))))
        drawRect(Brush.radialGradient(listOf(Color(0x553D2C8C), Color(0x003D2C8C)), center = Offset(w * .5f, h * .2f), radius = w * .9f))
        drawRect(Brush.radialGradient(listOf(Color(0x332D5BD8), Color(0x002D5BD8)), center = Offset(w * .9f, h * .75f), radius = w * .8f))
    }
}

@Composable
internal fun BoxScope.ExpressiveShared(f: TourFrame) {
    val scheme = MaterialTheme.colorScheme
    val pal = LocalStylePalette.current
    // The three progress bars along the top.
    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = f.top + 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(TOUR_PAGES) { i ->
            Box(
                Modifier.weight(1f).height(4.dp).clip(CircleShape).background(pal.hairline).drawFill { (f.pos() - i + 1f).coerceIn(0f, 1f) to scheme.primary },
            )
        }
    }
    LedeWordmark(26.dp, swish = true, showTag = false, modifier = Modifier.padding(start = 24.dp, top = f.top + 26.dp))
    // Skip, until the last page.
    Text(
        stringResource(R.string.tour_skip),
        style = SansLabel.copy(fontSize = 14.sp), color = scheme.primary,
        modifier = Modifier.align(Alignment.TopEnd).padding(end = 14.dp, top = f.top + 22.dp)
            .graphicsLayer { alpha = (2f - f.pos() * 1.6f).coerceIn(0f, 1f) }
            .clip(RoundedCornerShape(50)).clickable(enabled = !f.preview) { f.nav.onSkip() }.padding(horizontal = 10.dp, vertical = 6.dp),
    )
    // The shape, drawn once for all pages.
    var at by remember { mutableStateOf(Offset.Zero) }
    Canvas(Modifier.matchParentSize().onGloballyPositioned { at = it.positionInWindow() }) {
        val (c, s) = expressiveShapeAt(f.pos(), f.top.toPx(), size.width, density)
        drawExpressiveShape(c, s * .36f, f.clock(), colours = expressiveColoursAt(f.pos()))
        // Where the bridge picks the shape up when the tour ends.
        if (!f.preview) { TourHandoff.centre = c + at; TourHandoff.clock = f.clock() }
    }
    // The page's icon, upright inside the shape; the next page's icon fades in as the old one fades out.
    PAGE_ICONS.forEachIndexed { i, icon ->
        Box(
            Modifier.matchParentSize().graphicsLayer {
                val p = f.pos()
                val dd = abs(p - i)
                alpha = if (dd >= 1f) 0f else if (p >= i) 1f - eIO(seg(dd, 0f, .6f)) else eIO(seg(1f - dd, .4f, 1f))
                val (c, _) = expressiveShapeAt(p, f.top.toPx(), size.width, density)
                translationX = c.x - size.width / 2f
                translationY = c.y - 28.dp.toPx()
                val k = .86f + .14f * alpha
                scaleX = k; scaleY = k
            },
            contentAlignment = Alignment.TopCenter,
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(56.dp))
        }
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
    val gap = if (index == 0) (SHAPE_Y_WELCOME + SHAPE_WELCOME * .62f).dp else (SHAPE_Y_LATER + SHAPE_LATER * .6f).dp
    PageColumn(f, topGap = gap) {
        val (title, body) = when (index) {
            0 -> "Welcome to Lede" to "Your feeds, and the AI that sums them up, stay on this phone."
            1 -> "What do you read about?" to pickedLine(f.ui.chosen.size)
            else -> "Hold for more" to "Press and hold any story, folder or setting to see what else it can do."
        }
        Text(title, style = StartStyle.Expressive.titleStyle(if (index == 0) 30f else 28f), color = scheme.onSurface, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Text(body, style = SansBody, color = pal.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(if (index == 1) 16.dp else 22.dp))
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
                StyleButton(nextLabel(StartStyle.Expressive, 0, f.ui), StartStyle.Expressive, Modifier.fillMaxWidth()) { f.nav.onNext() }
                RestoreLine(f, 0)
            }
            else -> {
                if (index == 1 && f.ui.chosen.isNotEmpty() && !f.ui.applied && !f.preview) Box(Modifier.padding(bottom = 8.dp)) { f.ui.summary() }
                if (index == 2) TermsLine(f)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextLink("Back") { f.nav.onBack() }
                    StyleButton(nextLabel(StartStyle.Expressive, index, f.ui), StartStyle.Expressive, Modifier.weight(1f)) { f.nav.onNext() }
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
                Modifier.fillMaxWidth().clip(groupShape(i, points.size, 24.dp, 6.dp)).background(scheme.surfaceContainerHigh).padding(horizontal = 18.dp, vertical = 17.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(pal.accent))
                Spacer(Modifier.width(16.dp))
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
        val tileH = 82.dp
        val gap = 8.dp
        val rows = ((maxHeight - 36.dp + gap) / (tileH + gap)).toInt().coerceIn(1, 6)
        val shown = if (expanded) all else ordered.take(rows * 3)
        Column {
            LazyVerticalGrid(GridCells.Fixed(3), Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap), userScrollEnabled = expanded) {
                items(shown.size, key = { shown[it].key }) { i ->
                    val interest = shown[i]
                    val on = interest.key in chosen
                    val shape = RoundedCornerShape(18.dp)
                    Column(
                        Modifier.height(tileH)
                            .then(if (on) Modifier.shadow(8.dp, shape, ambientColor = scheme.primary, spotColor = scheme.primary) else Modifier)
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
