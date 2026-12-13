package me.ash.reader.brief.ui.style

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalOpenLink
import me.ash.reader.infrastructure.preference.LocalOpenLinkSpecificBrowser
import me.ash.reader.infrastructure.preference.LocalSharedContent
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.infrastructure.preference.SharedContentPreference
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.ext.getBrowserAppList
import me.ash.reader.ui.page.settings.SettingItem

/**
 * Lede: YouTube, audio and video, external links and sharing. Moved from Gestures (they aren't
 * gestures) into Hidden settings.
 */
@Composable
fun MediaAndLinksSettings() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val openLink = LocalOpenLink.current
    val openLinkSpecificBrowser = LocalOpenLinkSpecificBrowser.current
    val sharedContent = LocalSharedContent.current
    val isOpenLinkSpecificBrowserItemEnabled = remember(openLink) { openLink == OpenLinkPreference.SpecificBrowser }
    var openLinkDialogVisible by remember { mutableStateOf(false) }
    var openLinkSpecificBrowserDialogVisible by remember { mutableStateOf(false) }
    var sharedContentDialogVisible by remember { mutableStateOf(false) }

        // Lede: YouTube feeds
        var ytPlayer by remember { mutableStateOf(me.ash.reader.brief.webview.LedeYouTube.player(context)) }
        var ytCards by remember { mutableStateOf(me.ash.reader.brief.webview.LedeYouTube.cards(context)) }
        Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "YouTube")
        me.ash.reader.brief.ui.SettingGroup {
            SettingItem(
                title = "Play YouTube in Lede",
                desc = "Play videos inside the article",
                onClick = { ytPlayer = !ytPlayer; me.ash.reader.brief.webview.LedeYouTube.setPlayer(context, ytPlayer) },
            ) {
                RYSwitch(activated = ytPlayer) { ytPlayer = !ytPlayer; me.ash.reader.brief.webview.LedeYouTube.setPlayer(context, ytPlayer) }
            }
            SettingItem(
                title = "Videos as cards",
                desc = "Big pictures in the article list",
                onClick = { ytCards = !ytCards; me.ash.reader.brief.webview.LedeYouTube.setCards(context, ytCards) },
            ) {
                RYSwitch(activated = ytCards) { ytCards = !ytCards; me.ash.reader.brief.webview.LedeYouTube.setCards(context, ytCards) }
            }
            // Lede (12 Dec): videos in lists start by themselves (option B; off by default)
            me.ash.reader.brief.list.ListVideo.init(context)
            val autoplay = me.ash.reader.brief.list.ListVideo.autoplay
            SettingItem(
                title = "Autoplay videos in lists",
                desc = "The video in the middle of the screen plays muted once you stop scrolling, on Wi-Fi only. Tap it for sound",
                enabled = ytPlayer,
                onClick = { if (ytPlayer) me.ash.reader.brief.list.ListVideo.setAutoplay(context, !autoplay) },
            ) {
                RYSwitch(activated = autoplay && ytPlayer, enable = ytPlayer) { me.ash.reader.brief.list.ListVideo.setAutoplay(context, !autoplay) }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        me.ash.reader.brief.player.PlayerSettings() // Brief You: Audio and video (podcasts, read aloud)

        Subtitle(
            modifier = Modifier.padding(horizontal = 24.dp),
            text = stringResource(R.string.external_links),
        )
        me.ash.reader.brief.ui.SettingGroup { // Brief You: the section as one joined card
        SettingItem(
            title = stringResource(R.string.initial_open_app),
            desc = openLink.toDesc(context),
            onClick = {
                openLinkDialogVisible = true
            },
        ) {}
        SettingItem(
            title = stringResource(R.string.open_link_specific_browser),
            desc = openLinkSpecificBrowser.toDesc(context),
            enabled = isOpenLinkSpecificBrowserItemEnabled,
            onClick = {

                if (isOpenLinkSpecificBrowserItemEnabled) {
                    openLinkSpecificBrowserDialogVisible = true
                }
            },
        ) {}
        } // Brief You
        Spacer(modifier = Modifier.height(24.dp))

        Subtitle(
            modifier = Modifier.padding(horizontal = 24.dp),
            text = stringResource(R.string.share),
        )
        me.ash.reader.brief.ui.SettingGroup { // Brief You: the section as one joined card
        SettingItem(
            title = stringResource(R.string.shared_content),
            desc = sharedContent.toDesc(context),
            onClick = {
                sharedContentDialogVisible = true
            },
        ) {}
        } // Brief You
        Spacer(modifier = Modifier.height(24.dp))

    RadioDialog(
        visible = openLinkDialogVisible,
        title = stringResource(R.string.initial_open_app),
        options = OpenLinkPreference.values.map {
            RadioDialogOption(
                text = it.toDesc(context),
                selected = it == openLink,
            ) {
                it.put(context, scope)
            }
        },
    ) {
        openLinkDialogVisible = false
    }

    val browserList = remember(context) {
        context.getBrowserAppList()
    }

    RadioDialog(
        visible = openLinkSpecificBrowserDialogVisible,
        title = stringResource(R.string.open_link_specific_browser),
        options = browserList.map {
            RadioDialogOption(
                text = it.loadLabel(context.packageManager).toString(),
                selected = it.activityInfo.packageName == openLinkSpecificBrowser.packageName,
            ) {
                openLinkSpecificBrowser.copy(packageName = it.activityInfo.packageName)
                    .put(context, scope)
            }
        },
        onDismissRequest = {
            openLinkSpecificBrowserDialogVisible = false
        }
    )

    RadioDialog(
        visible = sharedContentDialogVisible,
        title = stringResource(R.string.shared_content),
        options = SharedContentPreference.values.map {
            RadioDialogOption(
                text = it.toDesc(context),
                selected = it == sharedContent,
            ) {
                it.put(context, scope)
            }
        },
    ) {
        sharedContentDialogVisible = false
    }
}
