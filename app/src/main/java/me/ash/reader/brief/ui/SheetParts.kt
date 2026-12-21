package me.ash.reader.brief.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

/*
 * Pieces every Brief You sheet is built from, so they all look and move alike: the head (title,
 * a muted line, the divider), a joined list of choices, a joined row of buttons, and a value with
 * − and + around it.
 */

/**
 * The state every Brief You sheet uses: opens fully, no half-way stop (Material 3 1.5 replaces
 * the old rememberModalBottomSheetState(skipPartiallyExpanded = true) with this).
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun rememberFullSheetState(): androidx.compose.material3.SheetState =
    androidx.compose.material3.rememberBottomSheetState(
        initialValue = androidx.compose.material3.SheetValue.Hidden,
        enabledValues =
            setOf(androidx.compose.material3.SheetValue.Hidden, androidx.compose.material3.SheetValue.Expanded),
    )

/**
 * A slider in the app's style (Material 3 1.5's state-based slider, used like the old one: the
 * value comes in, changes go out).
 */
@Composable
fun BriefSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val state = androidx.compose.runtime.remember(steps, valueRange) { androidx.compose.material3.SliderState(value, steps, valueRange) }
    state.value = value
    // Lede: drawn in the current look, so every slider in the app matches it.
    // Classic: a thin straight line with a small round handle, like Smart RSS. Expressive: a
    // slim rounded track with a short pill handle (Material's own is much bulkier). Glass: a
    // see-through track with a light rim and a white glass handle. E-ink: an ink line on a
    // hairline, with a square ink handle.
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    val paper = me.ash.reader.brief.ui.style.BriefStyle.paper
    val glass = !paper && me.ash.reader.brief.ui.glass.glassActive()
    val classic = !paper && !glass && me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
    val dark = scheme.surface.luminance() < 0.5f
    val active = if (paper) scheme.onSurface else scheme.primary
    val inactive = when {
        paper -> scheme.onSurface.copy(alpha = 0.25f)
        glass -> androidx.compose.ui.graphics.Color.White.copy(alpha = if (dark) 0.14f else 0.5f)
        classic -> scheme.outlineVariant
        else -> scheme.secondaryContainer
    }
    val trackHeight = when { paper -> 2.dp; classic -> 2.dp; glass -> 10.dp; else -> 8.dp }
    val trackShape = if (classic || paper) androidx.compose.ui.graphics.RectangleShape else CircleShape
    val rim = if (glass) androidx.compose.ui.graphics.Color.White.copy(alpha = if (dark) 0.35f else 0.8f) else null
    // Lede (9 Dec): a light tick at each stop of a stepped slider, and at the two ends of a smooth one.
    val lastStop = androidx.compose.runtime.remember(steps, valueRange) { intArrayOf(Int.MIN_VALUE) }
    val ticking: (Float) -> Unit = { v ->
        val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
        val stop = if (steps > 0) Math.round((v - valueRange.start) / span * (steps + 1))
            else when { v <= valueRange.start -> -1; v >= valueRange.endInclusive -> 1; else -> 0 }
        if (lastStop[0] != Int.MIN_VALUE && stop != lastStop[0] && (steps > 0 || stop != 0)) me.ash.reader.brief.ui.LedeHaptics.tick()
        lastStop[0] = stop
        onValueChange(v)
    }
    androidx.compose.material3.Slider(
        state = state,
        onValueChange = ticking,
        modifier = modifier,
        onValueChangeFinished = onValueChangeFinished,
        thumb = { _: androidx.compose.material3.SliderState ->
            when {
                paper -> androidx.compose.foundation.layout.Box(Modifier.size(14.dp).background(active))
                glass -> androidx.compose.foundation.layout.Box(
                    Modifier.size(22.dp)
                        .shadow(3.dp, CircleShape)
                        .background(androidx.compose.ui.graphics.Color.White, CircleShape)
                        .border(1.dp, active.copy(alpha = 0.6f), CircleShape)
                )
                classic -> androidx.compose.foundation.layout.Box(Modifier.size(14.dp).background(active, CircleShape))
                else -> androidx.compose.foundation.layout.Box(Modifier.width(5.dp).height(28.dp).background(active, CircleShape))
            }
        },
        track = { sliderState: androidx.compose.material3.SliderState ->
            val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
            val fraction = ((sliderState.value - valueRange.start) / span).coerceIn(0f, 1f)
            androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(trackHeight)) {
            androidx.compose.foundation.layout.Box(
                Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .clip(trackShape)
                    .background(inactive)
                    .then(if (rim != null) Modifier.border(0.8.dp, rim, trackShape) else Modifier)
            ) {
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .fillMaxWidth(fraction)
                        .height(trackHeight)
                        .background(active)
                )
            }
            // Lede (owner, 11 Dec): a faint mark at each stop of a stepped slider, the same in every look: dots on the
            // rounded tracks (Expressive, Glass), short ticks across the line (Classic, E-ink).
            if (steps > 0) androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
                val w = size.width; val h = size.height; val dp = 1.dp.toPx()
                for (i in 1..steps) {
                    val x = i / (steps + 1f) * w
                    val on = x <= fraction * w
                    if (classic || paper) drawLine(if (on) active else inactive, Offset(x, h / 2 - 4 * dp), Offset(x, h / 2 + 4 * dp), dp)
                    else drawCircle(if (on) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f) else active.copy(alpha = 0.55f), 1.5f * dp, Offset(x, h / 2))
                }
            }
            }
        },
    )
}

/** A sheet's head without an icon: the title, an optional muted line, then the divider. */
@Composable
fun SheetTitle(title: String, hint: String? = null) {
    Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
    if (hint != null) {
        Text(
            hint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
    Spacer(Modifier.height(12.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Spacer(Modifier.height(14.dp))
}

/**
 * One row of a joined list of choices: the chosen one filled in the accent tone with a tick, the
 * others plain. [shape] comes from [groupShape].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChoiceRow(
    title: String,
    selected: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    subtitle: String? = null,
    titleStyle: TextStyle? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    // Lede (owner, 9 Dec): the shared selected look (Selected.kt): soft fill, 2 dp ring, bold title and a
    // primary tick at the end; it was a solid primaryContainer fill that swallowed the row's own colour dots.
    val container by animateColorAsState(if (selected) (if (me.ash.reader.brief.ui.style.BriefStyle.paper) scheme.surfaceContainerHighest else scheme.secondaryContainer) else scheme.surfaceContainerHigh, effects, label = "choice")
    val content = SelectedLook.content(selected)
    val press = rememberPressFeel(rest = 0.dp, held = 0.dp, squeezeTo = 0.98f)
    Surface(
        onClick = onClick,
        shape = shape,
        color = container,
        contentColor = content,
        border = if (selected) androidx.compose.foundation.BorderStroke(SelectedLook.Ring, SelectedLook.ring(true)) else null,
        interactionSource = press.interaction,
        modifier = with(press) { Modifier.fillMaxWidth().squeeze() },
    ) {
        Row(
            modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(14.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge.merge(titleStyle).copy(fontWeight = SelectedLook.weight(selected)),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected) content.copy(alpha = 0.85f) else scheme.onSurfaceVariant,
                        maxLines = 5, // Lede: full descriptions (owner, 9 Dec: were cut off)
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (selected) {
                Spacer(Modifier.width(12.dp))
                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(22.dp), tint = SelectedLook.ring(true))
            }
        }
    }
}

/**
 * A joined row of [count] buttons, one of them [selected] (−1 for none), like the sleep timer's:
 * the chosen one filled in the accent colour. [item] draws a button's label.
 */
@Composable
fun JoinedChoices(
    count: Int,
    selected: Int,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    item: @Composable RowScope.(index: Int, on: Boolean) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Group.Gap)) {
        repeat(count) { i ->
            val on = i == selected
            val outer = 26.dp
            val inner = 10.dp
            // Lede (owner, 12 Dec): E-ink draws the row nearly square in the shared selected look (ink ring on the
            // chosen one, a hairline on the others); the other looks keep the rounded joined row.
            // Lede (owner, 21 Dec, board 5 pick A): Classic too, so its sheets have one control shape (the tiles' own).
            val classic = me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
            val paper = me.ash.reader.brief.ui.style.BriefStyle.paper || classic
            val shape =
                if (paper) RoundedCornerShape(if (classic && !me.ash.reader.brief.ui.style.BriefStyle.paper) Corner.Small else Corner.Inner)
                else RoundedCornerShape(
                    topStart = if (i == 0) outer else inner,
                    bottomStart = if (i == 0) outer else inner,
                    topEnd = if (i == count - 1) outer else inner,
                    bottomEnd = if (i == count - 1) outer else inner,
                )
            val container by animateColorAsState(if (paper) SelectedLook.fill(on) else if (on) scheme.primary else scheme.surfaceContainerHigh, label = "joined")
            val content by animateColorAsState(if (paper) SelectedLook.content(on) else if (on) scheme.onPrimary else scheme.onSurface, label = "joinedText")
            val press = rememberPressFeel(rest = 0.dp, held = 0.dp, squeezeTo = 0.94f)
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onPick(i)
                },
                shape = shape,
                color = container,
                contentColor = content,
                border = if (paper) androidx.compose.foundation.BorderStroke(if (on) SelectedLook.Ring else SelectedLook.Hairline, SelectedLook.ring(on)) else null,
                interactionSource = press.interaction,
                modifier = with(press) { Modifier.weight(1f).height(52.dp).squeeze() },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item(i, on)
                }
            }
        }
    }
}

/** A label for [JoinedChoices]: bolder on the chosen one. */
@Composable
fun JoinedLabel(text: String, on: Boolean, style: TextStyle? = null) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge.merge(style),
        fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * A value shown large in a pill, with − and + to step it (a new value rolls in from the side it
 * moved to). The buttons fade when there is no step left that way.
 */
@Composable
fun ValueStepper(
    value: Float,
    label: (Float) -> String,
    canDown: Boolean,
    canUp: Boolean,
    onDown: () -> Unit,
    onUp: () -> Unit,
    downDescription: String,
    upDescription: String,
    /** Tapping the number (a number sheet starts typing then). */
    onValueClick: (() -> Unit)? = null,
    /** Shown in the pill in place of the number while it is being typed. */
    editor: (@Composable () -> Unit)? = null,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StepButton(Icons.Outlined.Remove, downDescription, canDown, onDown)
        val pill = Modifier.weight(1f).height(72.dp)
        val pillContent: @Composable () -> Unit = {
            Box(contentAlignment = Alignment.Center) {
                if (editor != null) editor()
                else AnimatedContent(
                    targetState = value,
                    transitionSpec = {
                        val up = targetState > initialState
                        (fadeIn() + scaleIn(initialScale = 0.7f) + slideInVertically { if (up) it else -it }) togetherWith
                            (fadeOut() + scaleOut(targetScale = 0.7f) + slideOutVertically { if (up) -it / 2 else it / 2 })
                    },
                    label = "stepper",
                ) {
                    Text(label(it), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Medium, maxLines = 1)
                }
            }
        }
        if (onValueClick != null && editor == null) {
            Surface(
                onClick = onValueClick,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = pill,
                content = pillContent,
            )
        } else {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = pill,
                content = pillContent,
            )
        }
        StepButton(Icons.Outlined.Add, upDescription, canUp, onUp)
    }
}

@Composable
private fun StepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val press = rememberPressFeel(rest = 0.dp, held = 0.dp, squeezeTo = 0.9f)
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(Corner.Small),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        interactionSource = press.interaction,
        modifier = with(press) { Modifier.size(56.dp).squeeze() },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = description,
                modifier = Modifier.size(24.dp),
                tint = if (enabled) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.38f),
            )
        }
    }
}
