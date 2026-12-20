package me.ash.reader.brief.feeds

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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

/**
 * Lede (owner, 20 Dec, docs/DESIGN-ADDITIONS.md item 1): the fourth top card look, "Numbers". No artwork:
 * the count in serif and one sentence naming the busiest folder. A solid raised surface with a hairline,
 * never glass (it is content). A tap opens the list, as on the other looks.
 */
@Composable
fun NumbersCard(count: Int, what: String, busiest: String?, busiestCount: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(Corner.Banner)
    Surface(
        shape = shape,
        color = if (BriefStyle.paper) scheme.surface else scheme.surfaceContainerLow,
        border = BorderStroke(1.dp, if (BriefStyle.paper) scheme.onSurface else scheme.outlineVariant),
        modifier = modifier.fillMaxWidth().clip(shape).clickable(role = Role.Button) { LedeHaptics.tap(); onClick() },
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
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(LedeIcon.Bar))
        }
    }
}
