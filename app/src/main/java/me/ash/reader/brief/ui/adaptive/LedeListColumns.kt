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

/*
 * Lede (adaptive UI, phase 3): two columns of stories in one pane on Medium windows (600–839 dp),
 * the owner's pick. It rides on the list's own pairing (the way the Pictures layout puts two stories
 * to a row), so the list stays one LazyColumn: paging, scroll position, sticky day headers, swipe
 * actions and scroll-to-mark-read work as before. Each story keeps its layout's own row look and its
 * own side margins, so the gap between the columns is two margins wide.
 */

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
