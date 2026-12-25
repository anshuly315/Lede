package me.ash.reader.brief.eink

import me.ash.reader.brief.reading.shownSummary
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ash.reader.domain.model.article.ArticleWithFeed
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt
import androidx.compose.ui.unit.Constraints
import me.ash.reader.brief.ui.adaptive.LedeListAlone
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.brief.ui.style.ListMode
import me.ash.reader.ui.component.base.RYAsyncImage

/**
 * Lede: the E-ink look's list (roadmap item 17). Rows are split by hairline rules instead of cards,
 * and the first story of the list is a newspaper-style hero: the picture full width, the feed in
 * small capitals, a big serif headline and the opening lines.
 */
object PaperList {
    val on: Boolean get() = BriefStyle.paper

    /**
     * Lede (owner, 23 Dec): Classic's Text layout is the same newspaper list, drawn calmer: a lead headline, then
     * rows between hairlines, in Classic's own serif and tones, with no picture.
     */
    fun calm(mode: ListMode): Boolean =
        !on && BriefStyle.design == DesignStyle.Classic &&
            mode == ListMode.Text

    /** The newspaper list: E-ink always, Classic in its Text layout. */
    fun news(mode: ListMode): Boolean = on || calm(mode)
}

/** A hairline rule between rows ([calm]: Classic's, in its outline tone). */
@Composable
fun PaperRule(calm: Boolean = false) {
    HorizontalDivider(
        thickness = if (calm) 1.dp else 0.5.dp,
        color = if (calm) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
        modifier = Modifier.padding(horizontal = 24.dp),
    )
}

/**
 * Lede (owner, 23 Dec, the approved mock-up): E-ink on a foldable or tablet. Under the lead story the stories go
 * in columns like a newspaper page, read across: three on a wide list, two on a narrower one, with a rule between
 * the columns and under each row of them.
 */
@Composable
fun PaperColumns(cells: List<@Composable (Modifier) -> Unit>) {
    val ink = MaterialTheme.colorScheme.onSurface
    val lines = androidx.compose.runtime.remember { IntArray(64) }
    val drawn = androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    Layout(
        content = { cells.forEach { cell -> Box { cell(Modifier.fillMaxWidth()) } } },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).drawBehind {
            drawn.intValue // redrawn when the layout changes
            val n = lines[0]; val rows = lines[1]; val col = size.width / n.coerceAtLeast(1)
            val w = 1.dp.toPx()
            for (c in 1 until n) drawLine(ink, Offset(col * c, 8.dp.toPx()), Offset(col * c, size.height - 8.dp.toPx()), w)
            for (r in 0 until rows) { val y = lines[2 + r].toFloat(); drawLine(ink, Offset(12.dp.toPx(), y), Offset(size.width - 12.dp.toPx(), y), w) }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val n = when { width >= 720.dp.roundToPx() -> 3; width >= 460.dp.roundToPx() -> 2; else -> 1 }
        val colW = width / n
        val cell = constraints.copy(minWidth = colW, maxWidth = colW, minHeight = 0, maxHeight = Constraints.Infinity)
        val placeables = measurables.map { it.measure(cell) }
        val rowHeights = placeables.chunked(n).map { row -> row.maxOf { it.height } }
        var y = 0
        lines[0] = n; lines[1] = minOf(rowHeights.size, 60)
        rowHeights.forEachIndexed { r, h -> y += h; if (r < 60) lines[2 + r] = y }
        drawn.intValue++
        layout(width, y) {
            var top = 0
            placeables.chunked(n).forEachIndexed { r, row ->
                row.forEachIndexed { c, pl -> pl.placeRelative(c * colW, top) }
                top += rowHeights[r]
            }
        }
    }
}

/**
 * Lede (25 Dec): a picture as wide as it is let, 16:9, but never taller than [max]. Full width, a height limit and
 * aspectRatio() together cannot all hold on a wide list: the picture was drawn at its full 16:9 height out of a 360 dp
 * space, over the date above and the headline below.
 */
internal fun Modifier.pictureUpTo(max: Dp, ratio: Float = 16f / 9f): Modifier = layout { measurable, constraints ->
    val w = constraints.maxWidth
    val h = minOf((w / ratio).roundToInt(), max.roundToPx())
    val p = measurable.measure(Constraints.fixed(w, h))
    layout(w, h) { p.place(0, 0) }
}

/** The hero for the first story. */
@Composable
fun PaperHero(item: ArticleWithFeed, calm: Boolean = false, picture: Boolean = true, onClick: () -> Unit) {
    val a = item.article
    if (calm) { CalmHero(item, picture, onClick); return }
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        a.img?.takeIf { it.isNotBlank() }?.let { img ->
            RYAsyncImage(
                // Lede (phone test, 9 Dec): 200 dp tall on a phone as before; elsewhere the phone's shape (about 16:9), so a
                // narrow pane doesn't cut the sides off and a wide list isn't a thin strip.
                modifier = Modifier.fillMaxWidth().then(
                    if (LocalLedeWindow.current.isCompact && !LedeListAlone.twoPanes) Modifier.height(200.dp)
                    else Modifier.pictureUpTo(360.dp)
                ),
                data = img,
                contentScale = ContentScale.Crop,
            )
        }
        Text(
            item.feed.name.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            a.title,
            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
        if (a.shortDescription.isNotBlank()) {
            Text(
                a.shortDescription.shownSummary(),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Serif),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
    HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 24.dp))
}

/** Lede (owner, 23 Dec): the lead story of Classic's newspaper list: its serif, a step larger, shown in full; a hairline under it. */
@Composable
private fun CalmHero(item: ArticleWithFeed, picture: Boolean, onClick: () -> Unit) {
    val a = item.article
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp).padding(top = 8.dp, bottom = 14.dp)) {
        if (picture) a.img?.takeIf { it.isNotBlank() }?.let { img ->
            RYAsyncImage(
                modifier = Modifier.padding(bottom = 12.dp).fillMaxWidth().pictureUpTo(360.dp)
                    .clip(RoundedCornerShape(8.dp)),
                data = img,
                contentScale = ContentScale.Crop,
            )
        }
        Text(item.feed.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            a.title,
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 4.dp),
        )
        if (a.shortDescription.isNotBlank()) {
            Text(
                a.shortDescription.shownSummary(),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(horizontal = 24.dp))
}
