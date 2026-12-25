package me.ash.reader.brief.ui.style

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.search.searchHighlight
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.pickOne
import me.ash.reader.brief.ui.rowTitle

/** What the small drawings are drawn in: the look's own colours; ink and paper greys in E-ink. */
class PictureInk(
    val main: Color, val soft: Color, val pale: Color, val line: Color, val strong: Color,
    val warm: Color, val fresh: Color, val card: Color,
)

/** One choice of a setting: a small drawing of what it does and its name under it. */
class PictureChoice(val name: String, val on: Boolean, val draw: DrawScope.(PictureInk) -> Unit, val pick: () -> Unit)

/**
 * Lede (owner, 26 Dec, mock-up: "layout options don't have any meaning without a preview"): a setting picked by picture.
 * The drawings are made on a grid of [grid] units and grow with the tile; the chosen one has the app's ring and a bold name.
 */
@Composable
fun PictureChoices(title: String, choices: List<PictureChoice>, grid: Size, modifier: Modifier = Modifier, line: String? = null) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val ink = PictureInk(
        main = if (paper) scheme.onSurface else scheme.primary,
        soft = if (paper) scheme.surfaceContainerHighest else scheme.secondaryContainer,
        pale = scheme.surfaceContainer,
        line = scheme.outline.copy(alpha = 0.75f),
        strong = scheme.onSurfaceVariant,
        warm = if (paper) scheme.onSurface else scheme.tertiary,
        fresh = if (paper) scheme.outline else Color(0xFF4F9F6B),
        card = scheme.surface,
    )
    Column(modifier.fillMaxWidth().searchHighlight(title).padding(start = 20.dp, end = 16.dp, top = 11.dp, bottom = 11.dp)) {
        Text(title, style = MaterialTheme.typography.rowTitle)
        if (line != null) Text(line, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth().padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            val shape = RoundedCornerShape(Corner.Small)
            choices.forEach { c ->
                Column(Modifier.weight(1f).pickOne(c.on, c.pick), horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(
                        Modifier.fillMaxWidth().aspectRatio(grid.width / grid.height).clip(shape).background(ink.card)
                            .border(if (c.on) 2.dp else 1.dp, if (c.on) ink.main else scheme.outlineVariant, shape),
                    ) { scale(size.width / grid.width, Offset.Zero) { c.draw(this, ink) } }
                    Text(
                        c.name, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
                        fontWeight = if (c.on) FontWeight.Bold else FontWeight.Medium,
                        color = if (c.on) scheme.onSurface else scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 5.dp, bottom = 2.dp),
                    )
                }
            }
        }
    }
}

private fun DrawScope.bar(x: Float, y: Float, w: Float, h: Float, c: Color, r: Float = 1.5f) =
    drawRoundRect(c, Offset(x, y), Size(w, h), CornerRadius(r))

private fun DrawScope.mark(x: Float, y: Float, w: Float, h: Float, c: Color) = drawPath(
    Path().apply { moveTo(x, y); lineTo(x + w, y); lineTo(x + w, y + h); lineTo(x + w / 2f, y + h * .74f); lineTo(x, y + h); close() }, c,
)

/** The drawings for the Feeds page's layout, Saved's look, and the tablet layouts. */
internal object FeedsPictures {
    val Phone = Size(64f, 74f)
    val Row = Size(100f, 44f)
    val Wide = Size(100f, 62f)

    val standard: DrawScope.(PictureInk) -> Unit = { k ->
        bar(5f, 6f, 54f, 14f, k.soft, 3f)
        for (y in listOf(28f, 39f, 50f, 61f)) {
            drawPath(Path().apply { moveTo(7f, y - 2f); lineTo(9.4f, y + .4f); lineTo(7f, y + 2.8f) }, k.strong, style = Stroke(1.3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            bar(13f, y - 2.2f, 5f, 5f, k.main, 1f); bar(22f, y - 1f, 22f, 3f, k.line); bar(52f, y - 1f, 6f, 3f, k.warm)
        }
    }
    val compact: DrawScope.(PictureInk) -> Unit = { k ->
        bar(5f, 5f, 18f, 3f, k.main)
        for (y in listOf(12f, 18f, 24f)) { bar(9f, y, 3f, 3f, k.line); bar(15f, y, 30f, 2.6f, k.line) }
        bar(5f, 33f, 22f, 3f, k.main)
        for (y in listOf(40f, 46f, 52f)) { bar(9f, y, 3f, 3f, k.line); bar(15f, y, 26f, 2.6f, k.line) }
        bar(5f, 61f, 16f, 3f, k.main); bar(9f, 68f, 3f, 3f, k.line); bar(15f, 68f, 30f, 2.6f, k.line)
    }
    val tiles: DrawScope.(PictureInk) -> Unit = { k ->
        for (i in 0..1) for (j in 0..2) {
            bar(5f + i * 28, 6f + j * 22, 26f, 19f, k.soft, 3f); bar(8f + i * 28, 9f + j * 22, 14f, 2.8f, k.strong)
            listOf(k.main, k.warm, k.fresh).forEachIndexed { n, c -> bar(8f + i * 28 + n * 6, 17f + j * 22, 4.4f, 4.4f, c, 2.2f) }
        }
    }
    val chips: DrawScope.(PictureInk) -> Unit = { k ->
        bar(5f, 7f, 16f, 8f, k.main, 4f); bar(23f, 7f, 15f, 8f, k.soft, 4f); bar(40f, 7f, 19f, 8f, k.soft, 4f)
        for (y in listOf(25f, 36f, 47f, 58f)) { bar(6f, y, 6f, 6f, k.line, 3f); bar(16f, y + 1.6f, 34f, 3f, k.line) }
    }
    val savedCard: DrawScope.(PictureInk) -> Unit = { k ->
        bar(8f, 6f, 84f, 32f, k.soft, 5f); mark(15f, 12f, 7f, 11f, k.main); bar(27f, 13f, 26f, 3.4f, k.strong)
        for (x in listOf(15f, 36f, 57f)) bar(x, 28f, 18f, 6f, k.card, 3f)
    }
    val savedRow: DrawScope.(PictureInk) -> Unit = { k ->
        mark(10f, 9f, 6f, 9f, k.main); bar(21f, 12f, 24f, 3.4f, k.strong); bar(82f, 12f, 9f, 3.4f, k.warm)
        for (y in listOf(25f, 34f)) { bar(10f, y, 6f, 5f, k.soft, 1f); bar(21f, y + 1f, 42f, 3f, k.line) }
    }
    val threePanes: DrawScope.(PictureInk) -> Unit = { k ->
        bar(4f, 5f, 22f, 52f, k.soft, 3f); bar(29f, 5f, 28f, 52f, k.pale, 3f)
        for (y in listOf(10f, 20f, 30f, 40f, 49f)) bar(33f, y, 20f, 3f, k.line)
        bar(63f, 9f, 30f, 4f, k.strong); bar(63f, 16f, 30f, 14f, k.main, 2f)
        for (y in listOf(34f, 39f, 44f, 49f)) bar(63f, y, 28f, 2.4f, k.line)
    }
    val sidebarCards: DrawScope.(PictureInk) -> Unit = { k ->
        bar(4f, 5f, 22f, 52f, k.soft, 3f)
        for (i in 0..1) for (j in 0..1) {
            bar(30f + i * 34, 5f + j * 27, 31f, 25f, k.pale, 3f); bar(32f + i * 34, 7f + j * 27, 27f, 12f, k.main, 2f); bar(32f + i * 34, 22f + j * 27, 20f, 3f, k.strong)
        }
    }
    val listAbove: DrawScope.(PictureInk) -> Unit = { k ->
        for (y in listOf(8f, 15f, 22f)) { bar(6f, y, 60f, 3f, k.line); bar(82f, y, 12f, 3f, k.soft) }
        bar(4f, 30f, 92f, .8f, k.strong, 0f); bar(6f, 35f, 40f, 4f, k.strong)
        for (y in listOf(43f, 48f, 53f)) bar(6f, y, 84f, 2.6f, k.line)
    }
    val railClassic: DrawScope.(PictureInk) -> Unit = { k ->
        bar(4f, 5f, 7f, 52f, k.soft, 2f); bar(14f, 5f, 22f, 52f, k.pale, 3f); bar(39f, 5f, 24f, 52f, k.pale, 3f); bar(69f, 9f, 24f, 4f, k.strong)
        for (y in listOf(17f, 23f, 29f, 35f)) bar(69f, y, 22f, 2.6f, k.line)
    }
    val sideColumn: DrawScope.(PictureInk) -> Unit = { k ->
        bar(5f, 5f, 58f, 52f, k.pale, 3f)
        for (y in listOf(11f, 20f, 29f, 38f, 47f)) { bar(9f, y, 5f, 5f, k.main, 1f); bar(18f, y + 1f, 30f, 3f, k.line) }
        for (y in listOf(5f, 23f, 41f)) bar(67f, y, 28f, 15f, k.soft, 3f)
    }
    val oneColumn: DrawScope.(PictureInk) -> Unit = { k ->
        bar(26f, 5f, 48f, 52f, k.pale, 3f)
        for (y in listOf(11f, 20f, 29f, 38f, 47f)) { bar(30f, y, 5f, 5f, k.main, 1f); bar(39f, y + 1f, 28f, 3f, k.line) }
    }
}
