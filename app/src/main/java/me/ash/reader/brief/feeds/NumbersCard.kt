package me.ash.reader.brief.feeds

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Style
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.LedeIcon
import me.ash.reader.brief.ui.style.BriefStyle
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Lede (owner, 20 Dec, docs/DESIGN-ADDITIONS.md item 1): the fourth top card look, "Numbers". No artwork:
 * the count in serif and one sentence naming the busiest folder. A solid raised surface with a hairline,
 * never glass (it is content). A tap opens the list, as on the other looks.
 */
@Composable
fun NumbersCard(
    count: Int,
    what: String,
    busiest: String?,
    busiestCount: Int,
    modifier: Modifier = Modifier,
    /** Lede (owner, 23 Dec): shown under the sentence while the count is held ("12 new since last refresh"). */
    extra: String? = null,
    /** Lede (owner, 23 Dec): hold the arrow and it turns into these two, as on the art card. */
    onGist: (() -> Unit)? = null,
    onTriage: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(Corner.Banner)
    val haptic = LocalHapticFeedback.current
    var showExtra by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    var held by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val canHold = onGist != null || onTriage != null
    val tap = { LedeHaptics.tap(); onClick() }
    val flip = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); held = !held }
    Surface(
        shape = shape,
        color = if (BriefStyle.paper) scheme.surface else scheme.surfaceContainerLow,
        border = BorderStroke(1.dp, if (BriefStyle.paper) scheme.onSurface else scheme.outlineVariant),
        modifier = modifier.fillMaxWidth().clip(shape).clickable(role = Role.Button) { tap() },
    ) {
        Row(Modifier.padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "$count $what",
                    style = MaterialTheme.typography.headlineMedium.merge(
                        fontFamily = if (BriefStyle.paper) null else FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp, fontFeatureSettings = "tnum",
                    ),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    // Hold only, never a tap: a tap on the count still opens the list like the rest of the card.
                    modifier = if (extra != null) Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onLongPress = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); showExtra = !showExtra },
                            onTap = { tap() },
                        )
                    } else Modifier,
                )
                Text(
                    when {
                        count == 0 -> "You're all caught up"
                        busiest != null && busiestCount > 0 -> "Most of it in $busiest, $busiestCount waiting"
                        else -> "Across your folders"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
                if (extra != null && showExtra) Text(
                    extra,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurface,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            if (held && canHold) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onGist != null) NumbersRoundAction(Icons.Outlined.AutoAwesome, androidx.compose.ui.res.stringResource(me.ash.reader.R.string.shortcut_gist), flip) { held = false; onGist() }
                    if (onTriage != null) NumbersRoundAction(Icons.Outlined.Style, androidx.compose.ui.res.stringResource(me.ash.reader.R.string.triage), flip) { held = false; onTriage() }
                }
            } else {
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(LedeIcon.Bar)
                        .then(if (canHold) Modifier.pointerInput(Unit) { detectTapGestures(onLongPress = { flip() }, onTap = { tap() }) } else Modifier),
                )
            }
        }
    }
}

/** One of the two small round buttons the arrow turns into; a hold on it brings the arrow back. Plain, like the card. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NumbersRoundAction(icon: ImageVector, label: String, onHold: () -> Unit, onTap: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val round = if (BriefStyle.paper) RoundedCornerShape(0.dp) else CircleShape
    Box(
        Modifier
            .size(36.dp)
            .clip(round)
            .border(if (BriefStyle.paper) 1.5.dp else 1.dp, if (BriefStyle.paper) scheme.onSurface else scheme.outline, round)
            .combinedClickable(role = Role.Button, onLongClick = onHold, onClick = { LedeHaptics.tap(); onTap() }),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = scheme.onSurface, modifier = Modifier.size(18.dp))
    }
}
