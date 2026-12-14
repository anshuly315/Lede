package me.ash.reader.ui.page.home.feeds

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import me.ash.reader.domain.model.general.Filter
import me.ash.reader.ui.component.base.Banner
import me.ash.reader.brief.ui.pressNudge // Brief You

@Composable
fun FeedsBanner(
    modifier: Modifier = Modifier,
    filter: Filter,
    desc: String? = null,
    /** Lede (owner, 14 Dec): the line a hold on the count reveals ("Busiest: …"); null = nothing to reveal. */
    extra: String? = null,
    onClick: () -> Unit = {},
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current // Brief You
    // Lede (owner, 14 Dec): the card keeps its words and its tap; it gains artwork per style (day and night), a solid
    // icon tile that pops and plays the art once when tapped, and a second line shown by holding the count.
    var pulse by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var showExtra by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val background = me.ash.reader.brief.ui.bannerContainer()
    Banner(
        modifier = modifier,
        title = filter.toName(),
        desc = desc,
        backgroundColor = background,
        icon = {
            me.ash.reader.brief.feeds.FeedsBannerIcon(filter.iconOutline) { pulse++ }
            androidx.compose.foundation.layout.Spacer(Modifier.width(16.dp))
        },
        art = { me.ash.reader.brief.feeds.FeedsBannerArt(pulse) },
        extra = extra?.takeIf { showExtra },
        onDescHold = if (extra != null) ({ haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); showExtra = !showExtra }) else null,
        action = {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.pressNudge(), // Brief You: nudges toward the page while held
            )
        },
        onClick = { // Brief You: a tap you can feel, like the app's other openers
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.ContextClick) // Brief You
            onClick() // Brief You
        } // Brief You
    )
}
