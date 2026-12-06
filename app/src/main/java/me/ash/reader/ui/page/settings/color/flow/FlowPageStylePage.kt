package me.ash.reader.ui.page.settings.color.flow

import kotlin.math.roundToInt // Brief You: the number sheet
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
// Brief You: an icon on every row
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.SwipeUp
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.*
import me.ash.reader.ui.component.base.*
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.theme.palette.onLight

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FlowPageStylePage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val filterBarStyle = LocalFlowFilterBarStyle.current
    val filterBarPadding = LocalFlowFilterBarPadding.current
    val filterBarTonalElevation = LocalFlowFilterBarTonalElevation.current
    val topBarTonalElevation = LocalFlowTopBarTonalElevation.current
    val articleListFeedIcon = LocalFlowArticleListFeedIcon.current
    val articleListFeedName = LocalFlowArticleListFeedName.current
    val articleListImage = LocalFlowArticleListImage.current
    val articleListDesc = LocalFlowArticleListDesc.current
    val articleListTime = LocalFlowArticleListTime.current
    val articleListStickyDate = LocalFlowArticleListDateStickyHeader.current
    val articleListTonalElevation = LocalFlowArticleListTonalElevation.current
    val articleListReadIndicator = LocalFlowArticleListReadIndicator.current
    val sortUnreadArticles = LocalSortUnreadArticles.current
    val groupListExpand = LocalFeedsGroupListExpand.current // Brief You

    val settings = LocalSettings.current
    val pullToSwitchFeed = settings.pullToSwitchFeed

    val scope = rememberCoroutineScope()

    var filterBarStyleDialogVisible by remember { mutableStateOf(false) }
    var filterBarPaddingDialogVisible by remember { mutableStateOf(false) }
    var filterBarTonalElevationDialogVisible by remember { mutableStateOf(false) }
    var topBarTonalElevationDialogVisible by remember { mutableStateOf(false) }
    var articleListTonalElevationDialogVisible by remember { mutableStateOf(false) }
    var articleListReadIndicatorDialogVisible by remember { mutableStateOf(false) }
    var showArticleListDescDialog by remember { mutableStateOf(false) }
    var showPullToLoadDialog by remember { mutableStateOf(false) }

    var showSortUnreadArticlesDialog by remember { mutableStateOf(false) }

    var filterBarPaddingValue: Int? by remember { mutableStateOf(filterBarPadding) }

    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack
            )
        },
        content = {
            me.ash.reader.brief.ui.LedeSettingsPage(gap = 6.dp) { // Brief You (Lede, owner, 6 Dec evening): fills the page; scrolls only if it must
                item {
                    DisplayText(text = "List defaults", desc = "") // Brief You: Lists (Lede: "List defaults" in Advanced settings; the View menu changes one list)
                }

                // Brief You (Lede): one article stays pinned while the settings scroll (owner, 5 Dec).
                stickyHeader {
                    me.ash.reader.brief.ui.style.PinnedArticlePreview(
                        MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface
                    )
                }

                // Brief You (Lede, owner, 6 Dec evening): one page with no scrolling: the layout tiles, spacing,
                // the sliders that apply to the chosen layout, then every switch as a tile with its icon and a
                // few words. (Always expand moved to Advanced settings → Lists and Feeds page.)
                item { me.ash.reader.brief.ui.style.DisplayModeTiles() }
                item { me.ash.reader.brief.ui.style.ListSpacingAndSliders() }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "On each story")
                    me.ash.reader.brief.ui.LedeTileGrid(columns = 3, tiles = listOf(
                        me.ash.reader.brief.ui.LedeTile(Icons.Outlined.RssFeed, "Feed icon", "The site's logo", articleListFeedIcon.value) { (!articleListFeedIcon).put(context, scope) },
                        me.ash.reader.brief.ui.LedeTile(Icons.Outlined.Sell, "Feed name", "The site's name", articleListFeedName.value) { (!articleListFeedName).put(context, scope) },
                        me.ash.reader.brief.ui.LedeTile(Icons.Outlined.CalendarToday, "Time", "When it was posted", articleListTime.value) { (!articleListTime).put(context, scope) },
                        me.ash.reader.brief.ui.LedeTile(Icons.Outlined.Notes, "Summary", articleListDesc.description(), articleListDesc != FlowArticleListDescPreference.NONE) { showArticleListDescDialog = true },
                        me.ash.reader.brief.ui.LedeTile(Icons.Outlined.Image, "Picture", "The story's picture", articleListImage.value) { (!articleListImage).put(context, scope) },
                    ))
                }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "List")
                    me.ash.reader.brief.ui.ListBehaviourTiles(
                        stickyDate = articleListStickyDate.value, onStickyDate = { (!articleListStickyDate).put(context, scope) },
                        greyOut = articleListReadIndicator != FlowArticleReadIndicatorPreference.None, greyOutDesc = articleListReadIndicator.description, onGreyOut = { articleListReadIndicatorDialogVisible = true },
                        oldestFirst = sortUnreadArticles == SortUnreadArticlesPreference.Earliest, onOldestFirst = { showSortUnreadArticlesDialog = true },
                        pullUp = pullToSwitchFeed != PullToLoadNextFeedPreference.None, pullUpDesc = pullToSwitchFeed.description(), onPullUp = { showPullToLoadDialog = true },
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
    )

    RadioDialog(
        visible = filterBarStyleDialogVisible,
        title = stringResource(R.string.style),
        options = FlowFilterBarStylePreference.values.map {
            RadioDialogOption(
                text = it.toDesc(context),
                selected = it == filterBarStyle,
            ) {
                it.put(context, scope)
            }
        }
    ) {
        filterBarStyleDialogVisible = false
    }

    // Brief You: number settings are a slider sheet (NumberSheet)
    if (filterBarPaddingDialogVisible) me.ash.reader.brief.ui.NumberSheet(
        title = stringResource(R.string.horizontal_padding),
        value = filterBarPadding.toFloat(),
        range = 0f..120f,
        step = 4f,
        default = FlowFilterBarPaddingPreference.default.toFloat(),
        suffix = "dp",
        onSave = { FlowFilterBarPaddingPreference.put(context, scope, it.roundToInt()) },
        onDismiss = { filterBarPaddingDialogVisible = false },
    )

    RadioDialog(
        visible = filterBarTonalElevationDialogVisible,
        title = stringResource(R.string.tonal_elevation),
        options = FlowFilterBarTonalElevationPreference.values.map {
            RadioDialogOption(
                text = it.toDesc(context),
                selected = it == filterBarTonalElevation,
            ) {
                it.put(context, scope)
            }
        }
    ) {
        filterBarTonalElevationDialogVisible = false
    }

    RadioDialog(
        visible = topBarTonalElevationDialogVisible,
        title = stringResource(R.string.tonal_elevation),
        options = FlowTopBarTonalElevationPreference.values.map {
            RadioDialogOption(
                text = it.toDesc(context),
                selected = it == topBarTonalElevation,
            ) {
                it.put(context, scope)
            }
        }
    ) {
        topBarTonalElevationDialogVisible = false
    }

    RadioDialog(
        visible = articleListTonalElevationDialogVisible,
        title = stringResource(R.string.tonal_elevation),
        options = FlowArticleListTonalElevationPreference.values.map {
            RadioDialogOption(
                text = it.toDesc(context),
                selected = it == articleListTonalElevation,
            ) {
                it.put(context, scope)
            }
        }
    ) {
        articleListTonalElevationDialogVisible = false
    }

    RadioDialog(
        visible = showArticleListDescDialog,
        title = stringResource(R.string.article_desc),
        options = FlowArticleListDescPreference.values.map {
            RadioDialogOption(
                text = it.description(),
                selected = it == articleListDesc,
            ) {
                it.put(context, scope)
            }
        },
        onDismissRequest = {
            showArticleListDescDialog = false
        }
    )

    RadioDialog(
        visible = articleListReadIndicatorDialogVisible,
        title = stringResource(id = R.string.grey_out_articles),
        options = FlowArticleReadIndicatorPreference.values.map {
            RadioDialogOption(
                text = it.description,
                selected = it == articleListReadIndicator
            ) {
                it.put(context, scope)
            }
        }
    ) {
        articleListReadIndicatorDialogVisible = false
    }

    RadioDialog(
        visible = showSortUnreadArticlesDialog,
        title = stringResource(R.string.sort_unread_articles),
        options = SortUnreadArticlesPreference.values.map {
            RadioDialogOption(
                text = it.description(),
                selected = it == sortUnreadArticles,
            ) {
                it.put(context, scope)
            }
        },
        onDismissRequest = {
            showSortUnreadArticlesDialog = false
        }
    )

    RadioDialog(
        visible = showPullToLoadDialog,
        title = stringResource(R.string.pull_from_bottom),
        options = PullToLoadNextFeedPreference.values.map {
            RadioDialogOption(
                text = it.description(),
                selected = it == pullToSwitchFeed,
            ) {
                it.put(context, scope)
            }
        },
        onDismissRequest = {
            showPullToLoadDialog = false
        }
    )
}
