package me.ash.reader.brief.ui.style

import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BrandingWatermark
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Recommend
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.SwipeRight
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Subject
import androidx.compose.material.icons.outlined.WebAsset
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen // Lede (9 Dec)
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.page.settings.SettingItem

/**
 * Lede: small extras most people never need, kept out of the usual screens. Unlocked by tapping the
 * version seven times in About, like Android's developer options; the row then shows at the bottom
 * of About. Add a minor setting here rather than in Colour & style.
 */
/**
 * Lede (owner, 19 Dec, settings board): Advanced settings (seven taps on the version in Help & info) is the index of
 * every hidden option. The options themselves stay where they are, opened by holding their heading (owner's rule);
 * each row here opens that page with the group already open. Below: tools for testing, and Hide Advanced settings.
 * The dialogs left here from before 9 Dec (their buttons had moved away) are gone.
 */
@Composable
fun HiddenSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    BriefStyle.init(context)
    val backStack = me.ash.reader.brief.ui.LocalBackStack.current
    @Suppress("UNCHECKED_CAST")
    fun go(route: me.ash.reader.ui.page.nav3.key.Route) { (backStack as? MutableList<Any>)?.add(route) }
    /** Opens [route] with the hold group that holds [key] open, as the settings search does. */
    fun open(route: me.ash.reader.ui.page.nav3.key.Route, key: String) {
        me.ash.reader.brief.search.SettingsSearch.target = key
        go(route)
    }
    val expandTitle = stringResource(me.ash.reader.R.string.always_expand)

    @Suppress("DEPRECATION")
    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(me.ash.reader.R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            me.ash.reader.brief.ui.LedeSettingsPage(gap = 12.dp) {
                item { DisplayText(text = stringResource(me.ash.reader.R.string.hidden_settings), desc = "") }
                item {
                    me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Hidden options")
                    SettingGroup {
                        // (title, where it lives, how many, route, a key inside the group)
                        listOfNotNull(
                            // Lede (review, 24 Dec): six rows since Triage cards moved out on 21 Dec (it still said 7); in E-ink
                            // the one row that is left there, under the name it has there.
                            if (BriefStyle.paper) HiddenGroup("Start-up", "Color & style \u203a hold Design style", 1, me.ash.reader.ui.page.nav3.key.Route.ColorAndStyle, "Motion level")
                            else HiddenGroup("Motion", "Color & style \u203a hold Design style", 6, me.ash.reader.ui.page.nav3.key.Route.ColorAndStyle, "Motion level"),
                            // Lede (owner, 24 Dec: "Hide it in E-ink"): paper has no glass, and the group led nowhere there.
                            if (BriefStyle.paper) null else HiddenGroup("Glass", "Color & style \u203a hold Glass", 2, me.ash.reader.ui.page.nav3.key.Route.ColorAndStyle, "Glass looks and fine-tuning"),
                            HiddenGroup("Bottom bar", "Bar & buttons \u203a hold the bar's heading", 6, me.ash.reader.ui.page.nav3.key.Route.BottomBar, "Sliding tabs"),
                            HiddenGroup("Lists", "Lists \u203a hold Layouts", 4, me.ash.reader.ui.page.nav3.key.Route.FlowPageStyle, "Uneven layouts"),
                            HiddenGroup("Feeds page", "Feeds page \u203a hold Feeds page", 13, me.ash.reader.ui.page.nav3.key.Route.FeedsPageStyle, "Feeds page layout"),
                            HiddenGroup("Add feeds", "Start & alerts \u203a hold On start", 2, me.ash.reader.ui.page.nav3.key.Route.Notifications, "Add feeds: order of More topics"),
                            HiddenGroup("Reading & video", "Reading \u203a hold its heading", 5, me.ash.reader.ui.page.nav3.key.Route.ReadingPageStyle, "Reopen the last article"),
                            HiddenGroup("AI", "AI \u203a hold Summaries", 3, me.ash.reader.ui.page.nav3.key.Route.AiModel, "Where the AI summary shows"),
                        ).forEach { g ->
                            SettingItem(title = "${g.title} \u00b7 ${g.count}", desc = g.where, onClick = { open(g.route, g.key) }) {}
                        }
                    }
                }
                item { // Lede (owner, 19 Dec, board 1): the keys get their own group
                    me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Keys")
                    SettingGroup {
                        me.ash.reader.brief.ui.style.PodcastIndexKeyRow()
                        me.ash.reader.brief.discover.RedditKeyRow()
                    }
                    // Lede (owner, 19 Dec, plan step 2): addresses of the owner's own services; blank = as before.
                    me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Your own services")
                    SettingGroup {
                        me.ash.reader.brief.discover.OwnServices.Kind.entries.forEach { me.ash.reader.brief.discover.OwnServiceRow(it) }
                    }
                }
                item {
                    me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "For testing")
                    SettingGroup {
                        SettingItem(title = "Play the opening", desc = "Your design's opening, as on a start", onClick = {
                            me.ash.reader.brief.splash.OpeningPrefs.replay = me.ash.reader.brief.splash.OpeningPrefs.replay + 1
                        }) {}
                        // Lede (owner, 22 Dec): the icon-becomes-the-book opening otherwise plays only on the first start and after an update.
                        SettingItem(title = "Play the update opening", desc = "The icon becomes the book, as on the first start and after an update", onClick = {
                            me.ash.reader.brief.splash.OpeningPrefs.playUpdateOnce()
                        }) {}
                    }
                    me.ash.reader.brief.perf.PerfLogButton() // moved from Help & info (Nightly only)
                }
                item {
                    SettingGroup {
                        SettingItem(title = "Hide Advanced settings", desc = "Takes this page out of Settings; your changes stay. Tap the version in Help & info seven times to bring it back", onClick = {
                            me.ash.reader.brief.ui.LedeAdvanced.set(context, false)
                            onBack()
                        }) {}
                    }
                }
            }
        },
    )
    @Suppress("UNUSED_VARIABLE") val unused = expandTitle
}

private data class HiddenGroup(val title: String, val where: String, val count: Int, val route: me.ash.reader.ui.page.nav3.key.Route, val key: String)
