package me.ash.reader.brief.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle

/*
 * Lede (owner, 24 Dec, mock-up "the mix"): a sheet's short controls. One tap where there are two or three choices
 * (a switch box, a row of segments), a drop-down where the list is long. Each is 48 dp tall, so it is a full touch
 * target, and each follows the look: round in Expressive, the look's small corner in Classic, nearly square with ink
 * lines in E-ink.
 */

/** The height of every control here: a full touch target. */
val SheetControlHeight = 48.dp

/** The outline of a segment row and of a drop-down box. */
private fun controlShape(): Shape =
    if (BriefStyle.paper || BriefStyle.design == DesignStyle.Classic) RoundedCornerShape(Corner.Small) else Corner.Full

/** The chosen segment's shape, drawn 3 dp inside [controlShape]. */
private fun segmentShape(): Shape =
    if (BriefStyle.paper) RoundedCornerShape(2.dp) else if (BriefStyle.design == DesignStyle.Classic) RoundedCornerShape(4.dp) else Corner.Full

/**
 * A setting that is on or off, as a box with its icon and name on one line: lit when on. It is a switch to a screen
 * reader. [iconOn] is the filled form of [icon], shown while on, so the state does not rest on colour alone.
 */
@Composable
fun SheetToggle(
    icon: ImageVector,
    iconOn: ImageVector,
    label: String,
    on: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val shape = RoundedCornerShape(Corner.Small)
    val container by animateColorAsState(if (on) scheme.primaryContainer else scheme.surfaceContainerHigh, label = "sheetToggle")
    val lit by animateColorAsState(if (on) scheme.onPrimaryContainer else scheme.onSurfaceVariant, label = "sheetToggleInk")
    val ink = if (paper) SelectedLook.content(on) else lit
    Row(
        modifier
            .heightIn(min = SheetControlHeight)
            // E-ink keeps to ink and paper: the shared selected look (a hairline when off, grey with an ink ring when on).
            .then(if (paper) Modifier.selectedLookClip(on, shape) else Modifier.clip(shape).background(container))
            .toggleable(value = on, role = Role.Switch, onValueChange = { LedeHaptics.tap(); onClick() })
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (on) iconOn else icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The same box for something that only acts (a folder's "for every feed in it", which asks before it applies):
 * no on or off, so it is a button to a screen reader and never lit.
 */
@Composable
fun SheetTap(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelLarge,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(Corner.Small)
    Row(
        modifier
            .heightIn(min = SheetControlHeight)
            .then(if (BriefStyle.paper) Modifier.selectedLookClip(false, shape) else Modifier.clip(shape).background(scheme.surfaceContainerHigh))
            .clickable(role = Role.Button) { LedeHaptics.tap(); onClick() }
            .padding(horizontal = SheetTapPad),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(SheetTapIcon))
        Spacer(Modifier.width(SheetTapGap))
        // Two lines only as a last resort (very large type on a narrow phone): better than words cut short.
        Text(label, style = style, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
    }
}

private val SheetTapPad = 6.dp
private val SheetTapIcon = 20.dp
private val SheetTapGap = 6.dp

/**
 * A line of [SheetTap]s that shares the width by what each one's words need, so a short name ("Notify") gives room
 * to a long one ("Full content") and none is cut on a narrow phone. When even that is too tight, the type steps down
 * one size. (24 Dec: three equal boxes at 360 dp showed "In brow…" and "Not…".)
 */
@Composable
fun SheetTapRow(items: List<Triple<ImageVector, String, () -> Unit>>, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val large = MaterialTheme.typography.labelLarge
    val small = MaterialTheme.typography.labelMedium
    val gap = 8.dp
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val around = with(LocalDensity.current) { (SheetTapPad * 2 + SheetTapIcon + SheetTapGap).toPx() }
        val room = constraints.maxWidth - with(LocalDensity.current) { gap.toPx() } * (items.size - 1)
        val labels = items.map { it.second }
        val (style, needs) = remember(labels, room, large, small) {
            fun widths(of: TextStyle) = labels.map { measurer.measure(it, of, maxLines = 1).size.width + around }
            val big = widths(large)
            if (big.sum() <= room) large to big else small to widths(small)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            items.forEachIndexed { i, (icon, label, onClick) -> SheetTap(icon, label, onClick, Modifier.weight(needs[i].coerceAtLeast(1f)), style) }
        }
    }
}

/** One line of a sheet: what it sets on the left, its control filling the rest. The names line up down the sheet. */
@Composable
fun SheetLine(label: String, modifier: Modifier = Modifier, control: @Composable () -> Unit) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(88.dp).padding(end = 8.dp),
        )
        Box(Modifier.weight(1f)) { control() }
    }
}

/**
 * Two or three choices side by side, one tap each, the chosen one in the shared selected look. [said] is what a
 * screen reader says for each (the short word on screen may not be enough on its own: "App" for "Same as the app").
 */
@Composable
fun SheetSegments(
    options: List<String>,
    chosen: Int,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    said: List<String> = options,
) {
    val scheme = MaterialTheme.colorScheme
    val outer = controlShape()
    val inner = segmentShape()
    Row(
        modifier
            .fillMaxWidth()
            .height(SheetControlHeight)
            .border(1.dp, if (BriefStyle.paper) scheme.onSurface else scheme.outlineVariant, outer)
            .selectableGroup(),
    ) {
        options.forEachIndexed { i, name ->
            val on = i == chosen
            val spoken = said.getOrElse(i) { name }.takeIf { it != name } // Lede (25 Dec, TalkBack): read "On, On" with both
            // The whole cell answers a tap (48 dp tall); the chosen look is drawn a little inside it.
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(outer)
                    .selectable(selected = on, role = Role.RadioButton, onClick = { LedeHaptics.tap(); if (!on) onPick(i) })
                    .then(if (spoken != null) Modifier.semantics { contentDescription = spoken } else Modifier)
                    .padding(3.dp)
                    .selectedLook(on, inner, hairline = false),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = SelectedLook.weight(on),
                    color = SelectedLook.content(on),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (spoken != null) Modifier.clearAndSetSemantics {} else Modifier,
                )
            }
        }
    }
}

/**
 * A long list as a drop-down: a box showing the current [value], and Lede's menu with every option, the chosen one
 * ticked. [extra] is one more action under a divider (a new folder). [said] names the box for a screen reader
 * ("Folder"), which then hears "Folder, Technology". With nothing chosen ([chosen] outside the list) [value] is a
 * quiet prompt ("Pick a folder").
 */
@Composable
fun SheetDropDown(
    value: String,
    options: List<String>,
    chosen: Int,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    said: String? = null,
    extra: Pair<String, () -> Unit>? = null,
    extraIcon: ImageVector? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = controlShape()
    var open by remember { mutableStateOf(false) }
    val prompt = chosen !in options.indices
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(SheetControlHeight)
                .clip(shape)
                .border(1.dp, if (BriefStyle.paper) scheme.onSurface else scheme.outlineVariant, shape)
                .clickable(role = Role.DropdownList) { LedeHaptics.tap(); open = true }
                .semantics { if (said != null) contentDescription = said } // the value is read from its own text
                .padding(start = 16.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (prompt) FontWeight.Normal else FontWeight.SemiBold,
                color = if (prompt) scheme.onSurfaceVariant else scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        }
        BriefDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEachIndexed { i, name ->
                val on = i == chosen
                DropdownMenuItem(
                    text = { Text(name, fontWeight = SelectedLook.weight(on), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    trailingIcon = if (on) {
                        { Icon(Icons.Outlined.Check, contentDescription = null, tint = SelectedLook.ring(true), modifier = Modifier.size(20.dp)) }
                    } else null,
                    onClick = { open = false; if (!on) onPick(i) },
                    modifier = Modifier.semantics { selected = on },
                )
            }
            if (extra != null) {
                if (options.isNotEmpty()) HorizontalDivider(Modifier.padding(vertical = 4.dp), color = scheme.outlineVariant)
                DropdownMenuItem(
                    text = { Text(extra.first, fontWeight = SelectedLook.weight(false), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = extraIcon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(20.dp)) } },
                    onClick = { open = false; extra.second() },
                )
            }
        }
    }
}
