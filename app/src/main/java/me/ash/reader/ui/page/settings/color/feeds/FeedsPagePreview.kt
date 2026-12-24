package me.ash.reader.ui.page.settings.color.feeds

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.border
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.general.Filter
import me.ash.reader.domain.model.group.Group
import me.ash.reader.infrastructure.preference.FeedsGroupListExpandPreference
import me.ash.reader.infrastructure.preference.FeedsTopBarTonalElevationPreference
import me.ash.reader.brief.ui.BriefFilterBar // Brief You
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.ext.surfaceColorAtElevation
import me.ash.reader.ui.page.home.feeds.FeedItem
import me.ash.reader.ui.page.home.feeds.GroupItem
import me.ash.reader.ui.page.home.feeds.GroupWithFeedsContainer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import me.ash.reader.brief.brand.LedeWordmark
import me.ash.reader.brief.feeds.TopCardPreview
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow
import me.ash.reader.brief.ui.style.BriefLook
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedsPagePreview(
    topBarTonalElevation: FeedsTopBarTonalElevationPreference,
    groupListExpand: FeedsGroupListExpandPreference,
    filterBarStyle: Int,
    filterBarFilled: Boolean,
    filterBarPadding: Dp,
    filterBarTonalElevation: Dp,
) {
    var filter by remember { mutableStateOf(Filter.Unread) }

    // Lede (owner, 24 Dec): "the preview is still big… it is supposed to be representative of it, not the whole thing
    // itself". It is drawn as a miniature now: the same pieces at three-quarter scale (a smaller density, so type,
    // icons and gaps all shrink together) inside an outlined "screen".
    // Later the same day: "it is not edge to edge here, and the bottom bar is touching the lower border". The screen
    // spans the page like the cards under it (it was a narrower box in the middle), and the bar has room below it:
    // on the real page the phone's gesture area gives that room, and a preview has none.
    val real = LocalDensity.current
    val mini = remember(real) { Density(real.density * MINI, real.fontScale) }
    // The strip this stands in clips at the full-size card corner, and the frame fills that strip, so its corners
    // must be that same size: at the miniature's smaller corner the strip cut the frame's corners off (Expressive, r142).
    val screen = RoundedCornerShape(Corner.Card / MINI)
    CompositionLocalProvider(LocalDensity provides mini) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clip(screen)
            .background(color = MaterialTheme.colorScheme.surface, shape = screen)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, screen)
    ) {
        TopAppBar(
            // Lede (owner, 21 Dec): compact; no status-bar space inside the preview.
            windowInsets = WindowInsets(0, 0, 0, 0),
            expandedHeight = 44.dp,
            // Lede (owner, 21 Dec): the preview follows the page's own settings: the logo or the name, as chosen below.
            title = {
                if (BriefStyle.showLogo) LedeWordmark(height = 24.dp, swish = true, showTag = false)
                else Text(stringResource(R.string.feeds_page).substringBefore(' '), style = MaterialTheme.typography.titleMedium)
            },
            navigationIcon = {
                FeedbackIconButton( // Lede (note 8): the Feeds page's own corner button
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.settings),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            },
            actions = {
                FeedbackIconButton(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.refresh),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
                FeedbackIconButton(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.subscribe),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }, colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(
                    topBarTonalElevation.value.dp
                ),
            )
        )
        // Lede (owner, 21 Dec, note 8; 23 Dec): the top card itself, in its chosen look (it was a pill naming the look).
        if (!LocalLedeWindow.current.isShort) TopCardPreview(filter)
        Spacer(modifier = Modifier.height(4.dp))
        GroupWithFeedsContainer {
            GroupItem(
                isExpanded = { groupListExpand.value },
                group = generateGroupPreview(),
            )
            FeedItemExpandSwitcher(
                isExpanded = groupListExpand.value
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        BriefFilterBar( // Brief You: the preview shows Brief You's bar
            filter = filter,
            filterBarStyle = filterBarStyle,
            filterBarFilled = filterBarFilled,
            filterBarPadding = filterBarPadding,
            filterBarTonalElevation = filterBarTonalElevation,
            filterOnClick = { filter = it }, // named: the bar's last parameter is now the AI button
        )
        // A floating bar (Expressive, or the compact bar) gets the room the gesture area gives it on the real page.
        // A docked bar (Classic, E-ink) sits on the bottom edge there, so it sits on the screen's edge here too.
        val docked = (BriefStyle.paper || BriefStyle.design == DesignStyle.Classic) && !BriefLook.compactBar
        if (!docked) Spacer(modifier = Modifier.height(18.dp))
    }
    }
}

/** How much smaller than life the preview is drawn. */
private const val MINI = 0.74f

@Stable
@Composable
fun FeedItemExpandSwitcher(isExpanded: Boolean) {
    FeedPreview(
        isExpanded = isExpanded
    )
}

@Stable
@Composable
fun FeedPreview(isExpanded: Boolean) {
    FeedItem(
        feed = generateFeedPreview(),
        isLastItem = { true },
        isExpanded = { isExpanded }
    )
}

@Stable
@Composable
fun generateFeedPreview(): Feed =
    Feed(
        id = "",
        name = stringResource(R.string.preview_feed_name),
        icon = "",
        accountId = 0,
        groupId = "",
        url = "",
        important = 100
    )

@Stable
@Composable
fun generateGroupPreview(): Group =
    Group(
        id = "",
        name = stringResource(R.string.defaults),
        accountId = 0,
    )
