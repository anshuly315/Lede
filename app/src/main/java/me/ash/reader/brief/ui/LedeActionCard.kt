package me.ash.reader.brief.ui

import me.ash.reader.ui.page.settings.LocalSwitchLabel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.search.searchHighlight
import me.ash.reader.brief.ui.adaptive.LedeWidth
import me.ash.reader.brief.ui.adaptive.ledeWideCap
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout

/*
 * Lede (owner, 12 Dec): the card look of Refresh & accounts and Backup & move. A section is a heading
 * and one short caption; each setting is its own card: a tinted 48 dp icon tile, the title and one
 * line, and the action on the right (a round tonal icon button, a switch, or a pill showing the
 * current value). The card follows the look: tonal fill and large corners on Expressive, an outline
 * and no fill on Classic, frosted on Glass, a square ink outline on E-ink.
 */

private object ActionCardLook {
    val expressive get() = BriefStyle.design == DesignStyle.Expressive
    val paper get() = BriefStyle.paper
    val glass get() = BriefStyle.glass && !BriefStyle.paper
    val classic get() = !paper && !expressive && !glass
}

/** The heading of a group of action cards: the section's name and one short line. */
@Composable
fun LedeCardSection(title: String, caption: String? = null, modifier: Modifier = Modifier) {
    Column(modifier.ledeWideCap(LedeWidth.Form).fillMaxWidth().searchHighlight(title).padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 10.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        if (!caption.isNullOrBlank()) Text(
            caption,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

/** Cards of one section, 16 dp from the sides and 10 dp apart. */
@Composable
fun LedeCardColumn(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    // Lede (owner, 21 Dec, note 19, board 1 B): in Classic the rows were boxes inside boxes; now one outlined card
    // holds the section and thin lines part its rows.
    if (ActionCardLook.classic) {
        val c = MaterialTheme.colorScheme
        val tops = remember { mutableListOf<Int>() }
        val line = c.outlineVariant
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, c.outlineVariant),
            modifier = modifier.ledeWideCap(LedeWidth.Form).fillMaxWidth().padding(horizontal = 16.dp),
        ) {
            CompositionLocalProvider(LocalGroupedRow provides true) {
                Layout(
                    content = content,
                    modifier = Modifier.drawWithContent {
                        drawContent()
                        val inset = 76.dp.toPx() // under the words, not the icon
                        tops.forEach { y -> drawLine(line, Offset(inset, y.toFloat()), Offset(size.width, y.toFloat()), 1.dp.toPx()) }
                    },
                ) { measurables, constraints ->
                    val ps = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
                    val h = ps.sumOf { it.height }
                    layout(constraints.maxWidth, h) {
                        tops.clear()
                        var y = 0
                        ps.forEachIndexed { i, p ->
                            if (i > 0 && p.height > 0) tops += y
                            p.placeRelative(0, y); y += p.height
                        }
                    }
                }
            }
        }
        return
    }
    Column(
        modifier.ledeWideCap(LedeWidth.Form).fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { content() }
}

/** True for a row inside Classic's one-card section: it draws no box of its own. */
private val LocalGroupedRow = androidx.compose.runtime.staticCompositionLocalOf { false }

/** The card's shape in the current look. */
@Composable
private fun cardShape(): Shape = RoundedCornerShape(
    when {
        ActionCardLook.paper -> 2.dp
        ActionCardLook.expressive -> Corner.Card
        else -> 12.dp
    }
)

/**
 * One setting as a card. [onClick] is the setting's own action (the whole card stays tappable);
 * [action] is drawn on the right. [tint] colours the icon tile; [titleColor] is for a red row.
 */
@Composable
fun LedeActionCard(
    icon: ImageVector,
    title: String,
    desc: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    descLines: Int = Int.MAX_VALUE, // Lede (owner, 21 Dec, note 19): explanations were cut off at two lines; now whole
    action: (@Composable () -> Unit)? = null,
) {
    val c = MaterialTheme.colorScheme
    val shape = cardShape()
    val grouped = LocalGroupedRow.current
    val (fill, border) = when {
        grouped -> Color.Transparent to null
        ActionCardLook.paper -> Color.Transparent to BorderStroke(1.dp, c.onSurface)
        ActionCardLook.glass -> lookCardFill(c.surfaceContainerHigh)
        ActionCardLook.expressive -> c.surfaceContainer to null
        else -> Color.Transparent to BorderStroke(1.dp, c.outlineVariant)
    }
    Surface(
        color = fill,
        contentColor = c.onSurface,
        shape = if (grouped) RoundedCornerShape(0.dp) else shape,
        border = border,
        modifier = modifier.fillMaxWidth().searchHighlight(title),
    ) {
        Row(
            Modifier.fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .heightIn(min = 76.dp)
                .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActionIconTile(icon, tint)
            Spacer(Modifier.width(14.dp))
            WordsAndAction(
                words = {
                    Column {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = titleColor,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!desc.isNullOrBlank()) Text(
                            desc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.onSurfaceVariant,
                            maxLines = descLines,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                },
                action = action?.let { act -> { CompositionLocalProvider(LocalSwitchLabel provides title) { act() } } }, // its switch is named after the card
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** The least width a card's words keep beside its action. */
private val WordsBeside = 108.dp

/**
 * A card's words with the [action] on their right, or under them when it is so wide (two buttons, a long value, large
 * type) that they would stand in a thin column and be cut (owner, 25 Dec: "Export starred a…"): less than [WordsBeside],
 * or less than three quarters of the action's own width.
 */
@Composable
private fun WordsAndAction(words: @Composable () -> Unit, action: (@Composable () -> Unit)?, modifier: Modifier = Modifier) {
    Layout(contents = listOf(words, { if (action != null) Row(verticalAlignment = Alignment.CenterVertically) { action() } }), modifier = modifier) { (said, acts), limits ->
        val free = limits.copy(minWidth = 0, minHeight = 0)
        val act = acts.firstOrNull()?.measure(free)
        val beside = limits.maxWidth - (act?.let { it.width + 10.dp.roundToPx() } ?: 0)
        val under = act != null && beside < maxOf(WordsBeside.roundToPx(), act.width * 3 / 4)
        val text = said.first().measure(free.copy(maxWidth = if (under) limits.maxWidth else beside))
        val gap = if (under) 10.dp.roundToPx() else 0
        val height = if (act == null) text.height else if (under) text.height + gap + act.height else maxOf(text.height, act.height)
        layout(limits.maxWidth, height) {
            text.placeRelative(0, if (under) 0 else (height - text.height) / 2)
            act?.placeRelative(limits.maxWidth - act.width, if (under) text.height + gap else (height - act.height) / 2)
        }
    }
}

/** The 48 dp icon tile on the left of a card. */
@Composable
private fun ActionIconTile(icon: ImageVector, tint: Color) {
    val c = MaterialTheme.colorScheme
    val paper = ActionCardLook.paper
    val shape = when {
        paper -> RoundedCornerShape(2.dp)
        ActionCardLook.expressive -> RoundedCornerShape(16.dp)
        else -> CircleShape
    }
    Box(
        Modifier.size(48.dp).clip(shape)
            .then(if (paper) Modifier.border(1.dp, c.onSurface, shape) else Modifier.background(tint.copy(alpha = LedeAlpha.Tint))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (paper) c.onSurface else readableOn(tint, c.surfaceContainer, 3f), modifier = Modifier.size(24.dp))
    }
}

/** A card's round 48 dp tonal button (import, export, restore, connect). */
@Composable
fun LedeCardButton(icon: ImageVector, description: String, onClick: () -> Unit, enabled: Boolean = true) {
    // Lede (owner, 21 Dec, note 19, board 1 B): every row had an icon on both sides; now the row's icon stays on the
    // left and the button says what it does. [icon] is kept so callers need not change.
    val label = description.removeSuffix(" now")
    val pad = PaddingValues(horizontal = 16.dp)
    if (ActionCardLook.paper) {
        OutlinedButton(
            onClick = onClick, enabled = enabled, contentPadding = pad,
            shape = RoundedCornerShape(2.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface),
        ) { Text(label, maxLines = 1) }
    } else {
        FilledTonalButton(onClick = onClick, enabled = enabled, contentPadding = pad, shape = ledeButtonShape()) {
            Text(label, maxLines = 1)
        }
    }
}

/** A card's tonal drop-down pill showing the current value (Refresh every, Keep read articles…). */
@Composable
fun LedeValuePill(value: String, onClick: () -> Unit) {
    val paper = ActionCardLook.paper
    val shape = if (paper) RoundedCornerShape(2.dp) else Corner.Full
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (paper) Color.Transparent else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (paper) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSecondaryContainer,
        border = if (paper) BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface) else null,
    ) {
        Row(Modifier.heightIn(min = 40.dp).padding(start = 14.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(value, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 200.dp)) // Lede (25 Dec): a long value whole; the card puts it under its words
            Icon(Icons.Rounded.ArrowDropDown, null, modifier = Modifier.size(20.dp))
        }
    }
}

/** A small fold row ("Why Android may refresh a little late"): collapsed by default, opens to [text]. */
@Composable
fun LedeFoldNote(title: String, text: String) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.ledeWideCap(LedeWidth.Form).fillMaxWidth().padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(if (ActionCardLook.paper) 2.dp else 12.dp))
            .clickable { open = !open }
            .foldsOpen(open) { open = !open }
            .padding(horizontal = 8.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary.takeUnless { ActionCardLook.paper } ?: MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp).rotate(if (open) 180f else 0f))
        }
        AnimatedVisibility(open) {
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        }
    }
}
