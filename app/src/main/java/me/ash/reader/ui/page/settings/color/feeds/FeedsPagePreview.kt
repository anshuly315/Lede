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

    Column(
        modifier = Modifier
            .animateContentSize()
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card)
            )
    ) {
        TopAppBar(
            // Lede (owner, 21 Dec): compact; no status-bar space inside the preview.
            windowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
            expandedHeight = 44.dp,
            // Lede (owner, 21 Dec): the preview follows the page's own settings: the logo or the name, as chosen below.
            title = {
                if (me.ash.reader.brief.ui.style.BriefStyle.showLogo) me.ash.reader.brief.brand.LedeWordmark(height = 24.dp, swish = true, showTag = false)
                else androidx.compose.material3.Text(stringResource(R.string.feeds_page).substringBefore(' '), style = MaterialTheme.typography.titleMedium)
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
        // Lede (owner, 21 Dec, note 8): the top card's place, named with its current look.
        if (!me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current.isShort) {
            val paper = me.ash.reader.brief.ui.style.BriefStyle.paper
            androidx.compose.foundation.layout.Box(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(30.dp)
                    .background(if (paper) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card))
                    .then(if (paper) Modifier.border(1.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card)) else Modifier),
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) {
                androidx.compose.material3.Text(
                    "Top card · " + me.ash.reader.brief.feeds.TopCard.look.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (paper) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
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
    }
}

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
