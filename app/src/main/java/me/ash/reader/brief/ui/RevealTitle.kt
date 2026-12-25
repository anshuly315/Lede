package me.ash.reader.brief.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import me.ash.reader.brief.search.searchHighlight

/**
 * Lede (owner, 9 Dec): the one way to show hidden options. The WORD that names them (a section title
 * or a row's title) sits in a small pill with a dotted outline. A long hold on the word unfolds the
 * options (rising buzz); holding again folds them. A tap never reveals anything: [onTap], when given,
 * is the row's normal action. While held the dotted outline fills into a solid one; while [open] the
 * pill stays solid with a soft fill, and holding to fold empties it back to dotted.
 * E-ink: ink outline, light grey fill when open, no fill animation.
 * Small pills still get a 48 dp touch target (Compose widens small pointer targets).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RevealTitle(
    text: String,
    open: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    maxLines: Int = 2,
    onTap: (() -> Unit)? = null,
) {
    val paper = BriefStyle.paper
    val scheme = MaterialTheme.colorScheme
    val line = if (paper) scheme.onSurface else scheme.primary
    val fillColor = if (paper) scheme.surfaceContainerHighest else scheme.secondaryContainer
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val progress = remember { Animatable(if (open) 1f else 0f) }
    val timeout = LocalViewConfiguration.current.longPressTimeoutMillis.toInt().coerceAtLeast(200)
    LaunchedEffect(open, pressed) {
        val rest = if (open) 1f else 0f
        when {
            paper || LedeMotion.still || LedeMotion.factor <= 0f -> progress.snapTo(rest)
            pressed -> progress.animateTo(1f - rest, tween(timeout, easing = LinearEasing))
            else -> progress.animateTo(rest, tween((180 * LedeMotion.factor).toInt()))
        }
    }
    Text(
        text = text,
        color = color,
        style = style,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier =
            modifier
                .combinedClickable(
                    interactionSource = source,
                    indication = null,
                    hapticFeedbackEnabled = false,
                    onLongClick = { LedeHaptics.reveal(); onToggle() },
                    onClick = { onTap?.invoke() },
                )
                .drawBehind {
                    val w = 1.5.dp.toPx()
                    val r = size.height / 2f
                    val rect = RoundRect(-6.dp.toPx(), -2.dp.toPx(), size.width + 6.dp.toPx(), size.height + 2.dp.toPx(), CornerRadius(r.coerceAtMost(14.dp.toPx())))
                    val path = Path().apply { addRoundRect(rect) }
                    val p = progress.value
                    if (p > 0f) drawPath(path, fillColor.copy(alpha = fillColor.alpha * p))
                    if (p < 1f) drawPath(path, line.copy(alpha = 0.6f), style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx()))))
                    if (p > 0f) {
                        val measure = PathMeasure().apply { setPath(path, false) }
                        val part = Path()
                        measure.getSegment(0f, measure.length * p, part, true)
                        drawPath(part, line, style = Stroke(w, cap = StrokeCap.Round))
                    }
                }
                .padding(horizontal = 0.dp),
    )
}

/** A section title (like Subtitle) that holds hidden options: the same dotted pill, same long hold. */
@Composable
fun RevealSubtitle(text: String, open: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    // Lede (owner, 24 Dec): the held heading's touch area is 48 dp tall (it was cut off at 44). The row is 48 dp
    // whatever the text's own height, with the words in the middle; 12 dp of padding still measured 46 on the phone.
    Box(
        modifier.padding(start = 24.dp, end = 24.dp).searchHighlight(text).heightIn(min = 48.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        RevealTitle(
            text = text,
            open = open,
            onToggle = onToggle,
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = TextUnit(0.6f, TextUnitType.Sp)),
            maxLines = 1,
        )
    }
}
