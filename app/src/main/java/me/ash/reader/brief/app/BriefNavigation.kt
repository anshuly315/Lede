package me.ash.reader.brief.app

import me.ash.reader.brief.reading.screenSwitch
import androidx.compose.animation.ContentTransform
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import me.ash.reader.brief.ui.BackPreviewController
import me.ash.reader.brief.ui.BackPreviewPage
import me.ash.reader.brief.ui.FilterBarHost
import me.ash.reader.brief.ui.LocalBackPreviewLeavingPicture
import me.ash.reader.brief.ui.LocalBackPreviewPicture
import me.ash.reader.brief.ui.LocalBackStack
import me.ash.reader.brief.ui.LocalFilterBarHost
import me.ash.reader.brief.ui.LocalPageKey
import me.ash.reader.brief.ui.SharedFilterBar
import me.ash.reader.brief.ui.backPreviewPopTransform
import me.ash.reader.ui.page.nav3.key.Route
import androidx.compose.ui.unit.IntOffset
import androidx.navigation3.ui.NavDisplay
import me.ash.reader.brief.motion.HoldMenuHost
import me.ash.reader.brief.share.LocalNewspaperMaker
import me.ash.reader.brief.share.NewspaperHost
import me.ash.reader.brief.ui.adaptive.LedeListAlone
import me.ash.reader.brief.ui.adaptive.LedeWidth
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow
import me.ash.reader.brief.ui.adaptive.TabletLayout

/*
 * Brief You's additions to Read You's navigation (AppEntry), kept here so Read You's file only
 * needs a few calls: the back preview (Android's own predictive back animation between screens)
 * and the filter bar drawn once above every screen.
 */

/**
 * Same as Navigation 3's NavEntry, with the screen wrapped for the back preview and told its own
 * key (for the shared filter bar). Read You's AppEntry imports this one instead, so its screen
 * list stays exactly as it is.
 */
fun NavEntry(
    key: NavKey,
    metadata: Map<String, Any> = emptyMap(), // Lede: per-screen transitions (Discover, Front page)
    content: @Composable (NavKey) -> Unit,
): androidx.navigation3.runtime.NavEntry<NavKey> =
    androidx.navigation3.runtime.NavEntry(key, metadata = metadata) { entryKey ->
        BackPreviewPage(entryKey) {
            CompositionLocalProvider(LocalPageKey provides entryKey) { content(entryKey) }
        }
    }

/**
 * The transition between screens, put in front of Read You's with `?:` (so Read You's stays as the
 * fallback in its file). While the back preview runs: its transition, which draws nothing (the
 * back preview draws). Otherwise Brief You's overlapping switch ([screenSwitch]) instead of Read
 * You's shared axis, which faded the old screen out completely before the new one came in, through
 * the empty background (a dark flash). [forward] is true for opening a screen.
 */
fun backPreviewTransition(running: () -> Boolean, forward: Boolean = false): ContentTransform? =
    if (running()) backPreviewPopTransform() else screenSwitch(forward)

/**
 * Around the app's navigation: the back preview's controller and picture, the filter bar of
 * Feeds and the article list, drawn once above every screen, so screen animations (including the
 * back gesture) never move it, and the newspaper maker shared by the article screen and lists.
 */
@Composable
fun BriefNavigationHost(backStack: NavBackStack<NavKey>, content: @Composable () -> Unit) {
    val backPreviewPicture = rememberGraphicsLayer()
    val backPreviewLeavingPicture = rememberGraphicsLayer()
    val filterBarHost = remember { FilterBarHost() }
    val newspapers = me.ash.reader.brief.share.rememberNewspaperMaker()
    BackPreviewController(backStack)
    BriefShortcuts.Handler(backStack)
    CompositionLocalProvider(
        LocalBackStack provides backStack,
        LocalBackPreviewPicture provides backPreviewPicture,
        LocalBackPreviewLeavingPicture provides backPreviewLeavingPicture,
        LocalFilterBarHost provides filterBarHost,
        LocalNewspaperMaker provides newspapers,
    ) {
        HoldMenuHost { // Lede (Batch E): the hold menu over every screen and the bottom bar
        Box(modifier = Modifier.fillMaxSize()) {
            content()
            SharedFilterBar(
                host = filterBarHost,
                top = backStack.lastOrNull(),
                hasBar = { it == Route.Feeds || (it is Route.Reading && !(LedeListAlone.twoPanes && LedeListAlone.listHidden)) }, // Lede (owner, 13 Dec): the list's bar goes when the story is widened over the list, and comes back with it
                // Lede (adaptive UI): beside the rail, not over it (its fade washed out the rail's Settings).
                modifier = (if (backStack.lastOrNull() is Route.Reading && LedeListAlone.twoPanes) // Lede (emulator test, 9 Dec): beside a story, under the list only, not over the story's own bar
                    Modifier.align(Alignment.BottomStart).padding(start = me.ash.reader.brief.ui.adaptive.ledeRailWidth(onStartup = false))
                        .then(Modifier.width(LedeListAlone.listWidth ?: if (me.ash.reader.brief.ui.adaptive.ledeDeskLayout() == TabletLayout.ThreePanes) LedeWidth.ListPaneNarrow else me.ash.reader.brief.ui.adaptive.listPaneWidth(LocalLedeWindow.current))) // Lede (owner, 9 Dec): Three panes' list
                else Modifier.align(Alignment.BottomCenter)
                    .then(Modifier.padding(start = me.ash.reader.brief.ui.adaptive.ledeRailWidth(onStartup = backStack.lastOrNull() == Route.Startup)))),
            )
            // Takes a newspaper's picture off screen, at the screen's width.
            NewspaperHost(newspapers)
        }
        } // Lede (Batch E): hold menu host
    }
}


/**
 * Lede: Discover and the Front page open like Google Discover, as a sheet laid over Feeds: Discover
 * slides in from the right, the Front page rises from the bottom, and Feeds shrinks a little and
 * dims behind it; going back slides the page out the way it came.
 */
fun overlayPageTransitions(fromBottom: Boolean): Map<String, Any> {
    val spec = androidx.compose.animation.core.spring<IntOffset>(dampingRatio = 1f, stiffness = 380f)
    val fade = androidx.compose.animation.core.tween<Float>(320)
    fun enter() = if (fromBottom) androidx.compose.animation.slideInVertically(spec) { it } else androidx.compose.animation.slideInHorizontally(spec) { it }
    fun exit() = if (fromBottom) androidx.compose.animation.slideOutVertically(spec) { it } else androidx.compose.animation.slideOutHorizontally(spec) { it }
    val behindOut = androidx.compose.animation.scaleOut(fade, targetScale = 0.94f) + androidx.compose.animation.fadeOut(fade, targetAlpha = 0.55f)
    val behindIn = androidx.compose.animation.scaleIn(fade, initialScale = 0.94f) + androidx.compose.animation.fadeIn(fade, initialAlpha = 0.55f)
    return NavDisplay.transitionSpec {
        ContentTransform(enter(), behindOut, targetContentZIndex = 1f)
    } + NavDisplay.popTransitionSpec {
        ContentTransform(behindIn, exit(), targetContentZIndex = -1f)
    }
}
