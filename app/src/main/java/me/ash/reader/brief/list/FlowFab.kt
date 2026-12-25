package me.ash.reader.brief.list

import androidx.compose.material.icons.outlined.Style
import me.ash.reader.brief.tour.hintText
import me.ash.reader.brief.tour.BriefHints
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.ui.platform.LocalContext
import me.ash.reader.brief.ui.FloatingBarGap
import me.ash.reader.brief.ui.glass.BriefGlass
import me.ash.reader.brief.ui.glass.GlassOrSurface
import me.ash.reader.brief.ui.style.LedeMotion

private val FabOrigin = TransformOrigin(.5f, 1f)

/**
 * The floating pill at the bottom of the Unread list: AI gist and Triage. It follows the app's
 * accent colors (primary container), is fully rounded, and slides away while you scroll down.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FlowActionsFab(
    visible: Boolean,
    onGist: () -> Unit,
    onTriage: () -> Unit,
    modifier: Modifier = Modifier,
    /** Lede (Batch E): while you scroll down the list the pill docks onto the bottom bar, icons only. */
    docked: Boolean = false,
) {
    // Lede: the dock, after Zenith's PlayerDock (github.com/rezapranata089-bit/Zenith, GPL-3.0): a
    // springy sink onto the bar with the labels folding away; it lifts back when you scroll up.
    val dock by androidx.compose.animation.core.animateFloatAsState(
        if (docked) 1f else 0f,
        androidx.compose.animation.core.spring(dampingRatio = LedeMotion.bounce(0.62f), stiffness = 380f),
        label = "fabDock",
    )
    AnimatedVisibility(
        visible = visible,
        // Brief You: no fade or shrink while glass is on (a fading pill over glass leaves a ghost).
        enter =
            if (me.ash.reader.brief.ui.glass.glassActive()) EnterTransition.None else
            scaleIn(
                transformOrigin = FabOrigin,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            ) + fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
        exit =
            if (me.ash.reader.brief.ui.glass.glassActive()) ExitTransition.None else
            scaleOut(
                transformOrigin = FabOrigin,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
        modifier = modifier,
    ) {
        val haptic = LocalHapticFeedback.current
        val tipContext = LocalContext.current
        val content = MaterialTheme.colorScheme.onPrimaryContainer
        Box(Modifier.graphicsLayer {
            // Lede (5 Dec feedback): docked, it rests just above the bar (a 4 dp gap), never over or under its icons.
            translationY = dock * (FloatingBarGap + 4.dp).toPx() // Lede (7 Dec): same docked spot as before; the resting spot moved up
        }) {
        // Lede: glass like the bar under it, when glass is on.
        GlassOrSurface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = if (me.ash.reader.brief.ui.glass.glassActive()) me.ash.reader.brief.ui.glass.barContentColor() else content,
            tonalElevation = 3.dp,
            shadowElevation = (6f + 4f * dock).dp, // Lede: stands out more while docked
            enabled = BriefGlass.fabGlass, // Lede: Glass → Where the glass shows
        ) {
            Row(Modifier.clip(CircleShape), verticalAlignment = Alignment.CenterVertically) { // Lede (design system): press ripples stay inside the pill, also on glass
                FabSegment(
                    icon = Icons.Outlined.AutoAwesome,
                    label = stringResource(R.string.flow_fab_gist),
                    docked = docked,
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    BriefHints.firstUse(tipContext, BriefHints.UNREAD_TRIAGE, "Triage, beside it, swipes through these one card at a time.") // Lede (owner, 23 Dec): said on first use
                    onGist()
                }
                VerticalDivider(modifier = Modifier.height(if (docked) 14.dp else 24.dp), color = content.copy(alpha = 0.25f))
                FabSegment(icon = Icons.Outlined.Style, label = stringResource(R.string.triage), docked = docked) {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    BriefHints.firstUse(tipContext, BriefHints.UNREAD_TRIAGE, "AI gist, beside it, sums up the newest.")
                    onTriage()
                }
            }
        }
        }
    }
}

@Composable
private fun FabSegment(icon: ImageVector, label: String, docked: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = if (docked) 12.dp else 20.dp, vertical = if (docked) 7.dp else 16.dp), // Lede: small while docked (owner, 5 Dec)
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label.takeIf { docked }, modifier = Modifier.size(if (docked) 16.dp else 22.dp))
        // Lede (Batch E): the label folds away while docked.
        AnimatedVisibility(
            visible = !docked,
            enter = androidx.compose.animation.expandHorizontally() + fadeIn(),
            exit = androidx.compose.animation.shrinkHorizontally() + fadeOut(),
        ) {
            Row {
                Spacer(Modifier.width(8.dp))
                Text(text = label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
            }
        }
    }
}
