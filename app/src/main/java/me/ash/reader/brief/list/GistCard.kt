package me.ash.reader.brief.list

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.ash.reader.brief.ai.GistLine
import me.ash.reader.brief.ai.SummaryViewModel
import me.ash.reader.brief.motion.shimmer
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.domain.data.FilterState
import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.IntSize

/**
 * Lede (owner, 12 Dec, "Brief You ideas" phase 2): the gist card at the top of the Unread list. It grows
 * out of the spark in the top bar (from the top end, its corners settling from round to the card's),
 * pushing the list down: "THE GIST OF N", one line written by the AI, then Read the gist and Triage N.
 * The spark's ✕ or scrolling the list folds it back. E-ink: it just appears and goes.
 */
@Composable
fun GistCard(
    visible: Boolean,
    filter: FilterState,
    onReadGist: () -> Unit,
    onTriage: () -> Unit,
    onAiSettings: () -> Unit,
    /** Lede (12 Dec fixes): how many cards Triage will run on (not the gist's capped count). */
    triageCount: Int = 0,
) {
    val instant = BriefStyle.paper || LedeMotion.factor <= 0f
    val spec = spring<IntSize>(dampingRatio = LedeMotion.bounce(0.8f), stiffness = Spring.StiffnessMediumLow)
    val fromSpark = TransformOrigin(1f, 0f) // the spark sits at the top bar's end
    AnimatedVisibility(
        visible = visible,
        enter = if (instant) EnterTransition.None else
            expandVertically(spec, expandFrom = Alignment.Top) +
                scaleIn(spring(dampingRatio = LedeMotion.bounce(0.75f), stiffness = Spring.StiffnessMediumLow), initialScale = 0.15f, transformOrigin = fromSpark) +
                fadeIn(),
        exit = if (instant) ExitTransition.None else
            shrinkVertically(spec, shrinkTowards = Alignment.Top) +
                scaleOut(targetScale = 0.15f, transformOrigin = fromSpark) + fadeOut(),
    ) {
        // The corners start as the spark's circle and settle into the card's.
        val corner by animateDpAsState(
            if (transition.targetState == EnterExitState.Visible) Corner.Card else 40.dp,
            if (instant) androidx.compose.animation.core.snap() else spring(dampingRatio = LedeMotion.bounce(0.8f), stiffness = Spring.StiffnessMediumLow),
            label = "gistCorner",
        )
        GistCardBody(filter, RoundedCornerShape(corner), onReadGist, onTriage, onAiSettings, triageCount)
    }
}

@Composable
private fun GistCardBody(
    filter: FilterState,
    shape: RoundedCornerShape,
    onReadGist: () -> Unit,
    onTriage: () -> Unit,
    onAiSettings: () -> Unit,
    triageCount: Int,
) {
    // Its own view model (keyed), so the gist sheet's conversation is not disturbed.
    val vm: SummaryViewModel = hiltViewModel(key = "lede_gist_card")
    // Lede (12 Dec fixes, g): opening the card only counts the articles; the AI writes only after Write the gist.
    LaunchedEffect(filter) { vm.prepareLine(filter) }
    val line by vm.line.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    val (fill, border) = me.ash.reader.brief.ui.lookCardFill(scheme.surfaceContainerHigh)
    val count = when (val l = line) {
        is GistLine.Ready -> l.count
        is GistLine.Writing -> l.count
        is GistLine.Done -> l.count
        else -> 0
    }
    Surface(
        color = fill,
        border = border,
        shape = shape,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp),
                    tint = if (BriefStyle.paper) scheme.onSurface else scheme.primary,
                )
                Text(
                    if (count > 0) "THE GIST OF $count" else "THE GIST",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = if (BriefStyle.paper) scheme.onSurface else scheme.primary,
                )
            }
            when (val l = line) {
                GistLine.NeedsModel -> {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_no_ai_model_is_set_up), style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = onAiSettings, contentPadding = PaddingValues(0.dp)) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_set_up_ai)) }
                }
                is GistLine.Error -> Text(l.message, style = MaterialTheme.typography.bodyLarge, color = scheme.error)
                is GistLine.Ready -> Text(
                    "The AI writes the gist only when you ask.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
                is GistLine.Done -> Text(l.text, style = MaterialTheme.typography.bodyLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
                is GistLine.Writing ->
                    if (l.text.isBlank()) {
                        // Shimmering lines while the model writes.
                        Column(Modifier.fillMaxWidth().shimmer(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.fillMaxWidth().height(14.dp).background(scheme.onSurface.copy(alpha = 0.10f), RoundedCornerShape(6.dp)))
                            Box(Modifier.fillMaxWidth(0.6f).height(14.dp).background(scheme.onSurface.copy(alpha = 0.10f), RoundedCornerShape(6.dp)))
                        }
                    } else Text(l.text, style = MaterialTheme.typography.bodyLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
                null -> {}
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (val l = line) {
                    // Written: open The Lede page with it (no second AI call).
                    is GistLine.Done -> if (l.count > 0) Button(onClick = onReadGist, shape = Corner.Pill) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_read_the_gist), modifier = Modifier.padding(start = 8.dp))
                    }
                    // Not written yet (or it failed): only this button asks the AI.
                    is GistLine.Ready, is GistLine.Error, is GistLine.Writing -> Button(
                        onClick = { vm.writeLine() },
                        enabled = l !is GistLine.Writing,
                        shape = Corner.Pill,
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(if (l is GistLine.Writing) "Writing…" else "Write the gist", modifier = Modifier.padding(start = 8.dp))
                    }
                    GistLine.NeedsModel, null -> {}
                }
                OutlinedButton(onClick = onTriage, shape = Corner.Pill) {
                    Icon(Icons.Outlined.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(if (triageCount > 0) "Triage $triageCount" else "Triage", modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}
