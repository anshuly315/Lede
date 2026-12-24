package me.ash.reader.brief.ui.adaptive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Constraints

/*
 * Lede (adaptive UI, phase 3): two columns of stories in one pane on Medium windows (600–839 dp),
 * the owner's pick. It rides on the list's own pairing (the way the Pictures layout puts two stories
 * to a row), so the list stays one LazyColumn: paging, scroll position, sticky day headers, swipe
 * actions and scroll-to-mark-read work as before. Each story keeps its layout's own row look and its
 * own side margins, so the gap between the columns is two margins wide.
 */

/**
 * Lede (owner, 21 Dec, grid mock-up B): two columns that fill. Each story goes under the column that is shorter so
 * far ([tiles] pairs each story with its rough height), so stories of different heights leave no holes.
 */
@Composable
fun StoryColumnsFilled(tiles: List<Pair<Float, @Composable (Modifier) -> Unit>>) = FilledColumns(tiles.map { it.second })

/** Lede (round 8): [StoryColumnsFilled]'s layout, with [gap] between the columns and between stories. */
@Composable
fun FilledColumns(tiles: List<@Composable (Modifier) -> Unit>, gap: Dp = 0.dp, modifier: Modifier = Modifier.fillMaxWidth()) {
    // Each story is measured at half the width and goes under the column that is shorter so far, by its real height
    // (the rough heights left holes where a guess was off).
    Layout(content = { tiles.forEach { tile -> Box { tile(Modifier.fillMaxWidth()) } } }, modifier = modifier) { measurables, constraints ->
        val w = constraints.maxWidth
        val g = gap.roundToPx()
        val half = (w - g) / 2
        val cell = constraints.copy(minWidth = half, maxWidth = half, minHeight = 0, maxHeight = Constraints.Infinity)
        val placeables = measurables.map { it.measure(cell) }
        // The split of the stories between the columns that ends most evenly (each column keeps the list's order), so
        // no hole is left above the next group; among equally even splits, the one nearest to filling the shorter
        // column first.
        val n = placeables.size
        val hs = placeables.map { it.height + g }
        fun ends(mask: Int): Pair<Int, Int> { var a = 0; var b = 0; for (i in 0 until n) if (mask shr i and 1 == 0) a += hs[i] else b += hs[i]; return a to b }
        var greedy = 0; run { var a = 0; var b = 0; for (i in 0 until n) if (a <= b) a += hs[i] else { b += hs[i]; greedy = greedy or (1 shl i) } }
        var best = greedy; var bestScore = Long.MAX_VALUE
        for (mask in 0 until (1 shl n) step 2) { // the first story always starts the left column
            val (a, b) = ends(mask)
            val score = kotlin.math.abs(a - b).toLong() * 64 + Integer.bitCount(mask xor greedy)
            if (score < bestScore) { bestScore = score; best = mask }
        }
        var hl = 0; var hr = 0
        val spots = placeables.mapIndexed { i, pl -> if (best shr i and 1 == 0) { val y = hl; hl += hs[i]; 0 to y } else { val y = hr; hr += hs[i]; w - half to y } }
        layout(w, (maxOf(hl, hr) - g).coerceAtLeast(0)) { placeables.forEachIndexed { i, pl -> pl.placeRelative(spots[i].first, spots[i].second) } }
    }
}

/** Two stories side by side, each half the width; an odd story out leaves the right half empty. */
@Composable
fun StoryColumnsRow(left: @Composable (Modifier) -> Unit, right: (@Composable (Modifier) -> Unit)?) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        left(Modifier.weight(1f))
        if (right != null) right(Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
    }
}

/**
 * Lede (adaptive UI, two-column pages): two cards side by side on Discover and the Front page,
 * top-aligned. Each card keeps its own side margin ([inner]); the cells overlap so the outer edges
 * line up with the full-width blocks above and below, and the cards are [gap] apart.
 * An odd card out leaves the right half empty.
 */
@Composable
fun PairedCardsRow(inner: Dp, left: @Composable () -> Unit, right: (@Composable () -> Unit)?, gap: Dp = 12.dp) {
    Layout(content = {
        Box { left() }
        Box { right?.invoke() }
    }) { measurables, constraints ->
        val w = constraints.maxWidth
        val m = inner.roundToPx()
        val cell = ((w - 2 * m - gap.roundToPx()) / 2 + 2 * m).coerceIn(0, w)
        val cellConstraints = constraints.copy(minWidth = cell, maxWidth = cell, minHeight = 0)
        val placeables = measurables.map { it.measure(cellConstraints) }
        val h = placeables.maxOf { it.height }
        layout(w, h) {
            placeables[0].place(0, 0)
            placeables[1].place(w - cell, 0)
        }
    }
}
