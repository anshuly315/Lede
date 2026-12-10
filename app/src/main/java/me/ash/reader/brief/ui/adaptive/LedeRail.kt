package me.ash.reader.brief.ui.adaptive

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import me.ash.reader.brief.app.LedeOverlay

/*
 * Lede (adaptive UI, phase 3): the navigation rail on Expanded windows (840 dp and up), the owner's
 * pick. It sits to the left of everything else, so Discover, the Front page and Settings slide in to
 * its right and the rail stays. Feeds closes whatever page is open and goes back to the Feeds list.
 * Advanced settings → Lists and Feeds page → "Navigation rail on wide screens" turns it off.
 */

/** The window's start-side insets the rail takes, so the screens beside it don't pad them again. */
val LedeRailInsets: WindowInsets
    @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)

/** Whether the rail shows now: Expanded, switched on, and nothing full screen. */
@Composable
fun ledeRailShown(onStartup: Boolean): Boolean =
    LocalLedeWindow.current.isExpanded && LedeAdaptivePrefs.rail && !onStartup &&
        !me.ash.reader.brief.player.VideoWindow.fullscreen && !me.ash.reader.brief.player.VideoWindow.inPip

/** The width the rail takes now (0 when it isn't shown), for things laid over the whole window. */
@Composable
fun ledeRailWidth(onStartup: Boolean): androidx.compose.ui.unit.Dp =
    if (ledeDeskLayout(onStartup) != null) deskSidebarWidth() else // the tablet layouts' sidebar (owner, 9 Dec)
    if (ledeRailShown(onStartup)) LedeWidth.Rail + LedeRailInsets.asPaddingValues().calculateStartPadding(LocalLayoutDirection.current)
    else androidx.compose.ui.unit.Dp(0f)

@Composable
fun LedeRail(onFeeds: () -> Unit) {
    val g = me.ash.reader.brief.ui.LedeGestures
    val open = LedeOverlay.page.takeIf { LedeOverlay.progress > 0.5f || LedeOverlay.isOpen }
    // The start inset (status bar or camera cut-out on a phone on its side) is added to the rail's
    // width, not taken out of it, so the labels keep their 88 dp and don't wrap.
    val startInset = LedeRailInsets.asPaddingValues().calculateStartPadding(LocalLayoutDirection.current)
    NavigationRail(
        modifier = Modifier.width(LedeWidth.Rail + startInset).fillMaxHeight(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        windowInsets = LedeRailInsets,
    ) {
        RailItem("Feeds", Icons.Outlined.RssFeed, selected = open == null) {
            LedeOverlay.close()
            onFeeds()
        }
        if (!g.hideForYou) RailItem("Discover", Icons.Outlined.Explore, selected = open == LedeOverlay.Page.Discover) {
            onFeeds() // over a story list too: back to Feeds first, where the pages open (emulator test, 9 Dec)
            LedeOverlay.open(LedeOverlay.Page.Discover)
        }
        if (!g.hideBriefing) RailItem("Front page", Icons.Outlined.Newspaper, selected = open == LedeOverlay.Page.Front) {
            onFeeds() // over a story list too: back to Feeds first, where the pages open (emulator test, 9 Dec)
            LedeOverlay.open(LedeOverlay.Page.Front)
        }
        Spacer(Modifier.weight(1f))
        RailItem("Settings", Icons.Outlined.Settings, selected = open == LedeOverlay.Page.Settings) {
            onFeeds() // over a story list too: back to Feeds first, where the pages open (emulator test, 9 Dec)
            LedeOverlay.open(LedeOverlay.Page.Settings)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.RailItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    NavigationRailItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = label) },
        label = { Text(label) },
    )
}
