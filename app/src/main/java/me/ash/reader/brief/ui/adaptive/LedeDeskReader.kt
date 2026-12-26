package me.ash.reader.brief.ui.adaptive

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.text.LocalBackgroundTextMeasurementExecutor
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation.ThreePaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import java.util.concurrent.Executor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.motion.ledeToast
import me.ash.reader.brief.reading.BriefReadingPage
import me.ash.reader.ui.component.reader.LocalTextContentWidth
import me.ash.reader.ui.component.reader.MediumContentWidth
import me.ash.reader.ui.page.adaptive.ArticleData
import me.ash.reader.ui.page.adaptive.ArticleListReaderViewModel
import me.ash.reader.ui.page.adaptive.NavigationAction
import me.ash.reader.ui.page.home.flow.FlowPage
import me.ash.reader.brief.app.LedeOverlay
import me.ash.reader.brief.reading.ArticleOrigin

/** Lede (audit, 26 Dec, F82): the story asked for is not on the phone any more: said, and [close] goes back to the list. */
@Composable
fun GoneStoryEffect(viewModel: ArticleListReaderViewModel, close: () -> Unit) {
    val context = LocalContext.current
    val closeNow by rememberUpdatedState(close)
    LaunchedEffect(viewModel) {
        viewModel.goneStory.collect {
            ledeToast(context, R.string.lede_t_story_gone)
            closeNow()
        }
    }
}

/**
 * Lede (adaptive UI, owner 9 Dec): Sidebar + cards and List above, story below. The same story list and
 * story as in two panes ([me.ash.reader.ui.page.adaptive.ArticleListReaderPage]), laid out by [DeskListStory].
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun DeskReaderPage(
    layout: TabletLayout,
    navigator: ThreePaneScaffoldNavigator<ArticleData>,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    viewModel: ArticleListReaderViewModel,
    textMeasureExecutor: Executor,
    onBack: () -> Unit,
    onNavigateToStylePage: () -> Unit,
    onNavigateToAiSettings: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val back = BackNavigationBehavior.PopUntilCurrentDestinationChange
    val open = navigator.currentDestination?.pane == ListDetailPaneScaffoldRole.Detail
    val contentKey = navigator.currentDestination?.contentKey
    var autoOpened = rememberSaveable { mutableStateOf("") }
    SideEffect { if (LedeWideList.alone != (layout == TabletLayout.SidebarCards)) LedeWideList.alone = layout == TabletLayout.SidebarCards }
    fun close() {
        if (LedeOverlay.articleFromPage || !navigator.canNavigateBack(back)) { onBack(); return }
        scope.launch { navigator.navigateBack(back) }.invokeOnCompletion { viewModel.clearReadingData() }
    }
    GoneStoryEffect(viewModel, ::close)
    CompositionLocalProvider(LocalDeskOpenId provides contentKey?.articleId.takeIf { open }) {
        DeskListStory(
            layout = layout,
            storyOpen = open,
            onClose = ::close,
            list = {
                CompositionLocalProvider(LocalBackgroundTextMeasurementExecutor provides textMeasureExecutor) {
                    FlowPage(
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        viewModel = viewModel,
                        onNavigateUp = onBack,
                        isTwoPane = false,
                        showFilterBar = !open, // the story has its own bar (List above) or lies over the list (cards)
                        navigateToArticle = { id, index ->
                            viewModel.openNow(id, index)
                            scope.launch {
                                navigator.navigateTo(pane = ListDetailPaneScaffoldRole.Detail, contentKey = ArticleData(articleId = id, listIndex = index))
                            }
                        },
                        // List above, story below: the first story opens underneath, once per list; the cards wait for a tap.
                        ledeAutoOpenFirst = { listKey ->
                            // Lede (owner, 21 Dec): a story opens only when tapped.
                            val go = false && layout == TabletLayout.ListAbove && listKey != autoOpened.value && !open &&
                                !LedeOverlay.articleFromPage
                            autoOpened.value = listKey
                            go
                        },
                    )
                }
            },
            story = {
                LaunchedEffect(contentKey) {
                    if (contentKey == null) { delay(100L); viewModel.clearReadingData() }
                    else viewModel.initData(articleId = contentKey.articleId, listIndex = contentKey.listIndex)
                }
                CompositionLocalProvider(LocalTextContentWidth provides MediumContentWidth) {
                    BriefReadingPage(
                        viewModel = viewModel,
                        navigationAction = NavigationAction.Close,
                        onLoadArticle = { id, index ->
                            ArticleOrigin.y = null
                            scope.launch { navigator.navigateTo(pane = ListDetailPaneScaffoldRole.Detail, contentKey = ArticleData(articleId = id, listIndex = index)) }
                        },
                        onNavAction = { if (it == NavigationAction.Close) close() },
                        onNavigateToStylePage = onNavigateToStylePage,
                        onNavigateToAiSettings = onNavigateToAiSettings,
                    )
                }
            },
        )
    }
}
