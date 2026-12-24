package me.ash.reader.ui.page.settings

import me.ash.reader.brief.ui.pinchToStep
import me.ash.reader.brief.ui.PinchStepPill
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding // Brief You
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome // Brief You
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalNewVersionNumber
import me.ash.reader.infrastructure.preference.LocalSkipVersionNumber
import me.ash.reader.infrastructure.preference.toDisplayName
import me.ash.reader.ui.component.base.Banner
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.ext.getCurrentVersion
import me.ash.reader.ui.page.settings.tips.UpdateDialog
import me.ash.reader.ui.page.settings.tips.UpdateViewModel
import me.ash.reader.ui.theme.palette.onLight
import java.util.Locale
import me.ash.reader.brief.ui.adaptive.ledeWideCap // Lede (adaptive UI, phase 3)
import androidx.compose.material3.Surface
import me.ash.reader.brief.search.SettingsSearchResults
import me.ash.reader.brief.tour.BriefHints
import me.ash.reader.brief.tour.HintLine
import me.ash.reader.brief.ui.FlatSettingsHome
import me.ash.reader.brief.ui.LedeAdvanced
import me.ash.reader.brief.ui.PinchStep
import me.ash.reader.brief.ui.SettingsGlassWash
import me.ash.reader.brief.ui.SettingsHeader
import me.ash.reader.brief.ui.SettingsStickySearch
import me.ash.reader.brief.ui.adaptive.LedeWidth
import me.ash.reader.ui.page.nav3.key.Route

@Composable
fun SettingsPage(
    asPage: Boolean = false, // Lede (8 Dec): laid over Feeds from the left; the overlay handles the swipe that closes it
    updateViewModel: UpdateViewModel = hiltViewModel(),
    onBack: () -> Unit,
    navigateToAccounts: () -> Unit,
    navigateToColorAndStyle: () -> Unit,
    navigateToInteraction: () -> Unit,
    navigateToLanguages: () -> Unit,
    navigateToAiModel: () -> Unit, // Brief You
    navigateToFilters: () -> Unit,
    navigateToTroubleshooting: () -> Unit,
    navigateToTipsAndSupport: () -> Unit,
    navigateToRoute: (Route) -> Unit = {}, // Brief You: from the settings search
) {
    val context = LocalContext.current
    val newVersion = LocalNewVersionNumber.current
    val skipVersion = LocalSkipVersionNumber.current
    val currentVersion by remember { mutableStateOf(context.getCurrentVersion()) }
    var searchQuery by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") } // Brief You

    // Lede: the Settings header from the owner's placeholders: no top bar, the banner runs under the status bar.
    Surface(color = MaterialTheme.colorScheme.surface) { // Lede (owner, 8 Dec): the page colour of the other settings pages; inverseOnSurface came out a muddy grey with some app colours
        run {
            // Brief You: swiping right (from the Feeds page's Starred tab you came in the same way) goes back to the Feeds page.
            var swiped by remember { mutableStateOf(0f) }
            val listState = androidx.compose.foundation.lazy.rememberLazyListState() // Lede (8 Dec): for the pinned search box
            Box {
            val ledeCtx = LocalContext.current
            SettingsGlassWash(Modifier.matchParentSize()) // Lede (owner, 9 Dec): the glass banner's wash behind the list
            LazyColumn(
                state = listState,
                modifier = (if (asPage) Modifier else Modifier.pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { swiped = 0f },
                        onDragEnd = { if (swiped > 72.dp.toPx()) onBack(); swiped = 0f },
                        onDragCancel = { swiped = 0f },
                    ) { _, drag -> swiped += drag }
                }).ledeWideCap(LedeWidth.Form) // Lede (adaptive UI, phase 3): capped and centred on wider windows
                    // Lede (owner, 12 Dec): one 4-step ladder: Compact + Flat, Title + Flat, Banner + List, Banner + Tiles
                    // Lede (owner, 19 Dec, pinch mock-up): the step is named and previewed while pinching, made on lifting,
                    // and the first and last looks resist.
                    .pinchToStep(
                        onStep = { d ->
                            val adv = LedeAdvanced
                            adv.setSettingsStep(ledeCtx, adv.settingsStep + d)
                            PinchStep.show(settingsStepNames[adv.settingsStep], adv.settingsStep, adv.STEPS)
                        },
                        commitOnRelease = true,
                        canStep = { d -> (LedeAdvanced.settingsStep + d) in 0 until LedeAdvanced.STEPS },
                        onPreview = { d, allowed ->
                            val adv = LedeAdvanced
                            val at = if (allowed) adv.settingsStep + d else adv.settingsStep
                            PinchStep.show(settingsStepNames[at], at, adv.STEPS)
                            if (!allowed) PinchStep.nudge()
                        },
                    )
            ) {
                item {
                    SettingsHeader(stringResource(R.string.settings), onBack, searchQuery, { searchQuery = it }) // Lede: the search bar sits in the header
                }
                item {
                    Box {
                        if (newVersion.whetherNeedUpdate(currentVersion, skipVersion)) {
                            Banner(
                                modifier = Modifier.zIndex(1f),
                                title = stringResource(R.string.get_new_updates),
                                desc = stringResource(
                                    R.string.get_new_updates_desc,
                                    newVersion.toString(),
                                ),
                                icon = Icons.Outlined.Lightbulb,
                                action = {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.close),
                                    )
                                },
                            ) {
                                updateViewModel.showDialog()
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                        // Banner(
                        //     title = stringResource(R.string.in_coding),
                        //     desc = stringResource(R.string.coming_soon),
                        //     icon = Icons.Outlined.Lightbulb,
                        // )
                    }
                }
                // Brief You: search the settings; while something is typed, the matches replace the sections.
                if (searchQuery.isNotBlank()) item { // Brief You
                    SettingsSearchResults(searchQuery, navigateToRoute) // Brief You
                } else item { // Lede: a flat settings home (see FlatSettingsHome)
                    // Lede (owner, 23 Dec): the Settings tip, as a line here where it applies (it was a bubble on Feeds).
                    HintLine(
                        BriefHints.HOME_SETTINGS,
                        me.ash.reader.brief.tour.hintText("Hold for more.", "Words with a dotted outline, like Look, unfold more options when you hold them."),
                        Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
                    )
                    FlatSettingsHome(
                        onColorAndStyle = navigateToColorAndStyle,
                        onInteraction = navigateToInteraction,
                        onLanguages = navigateToLanguages,
                        onAi = navigateToAiModel,
                        onFilters = navigateToFilters,
                        onAccounts = navigateToAccounts,
                        onTroubleshooting = navigateToTroubleshooting,
                        onTips = navigateToTipsAndSupport,
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
            if (searchQuery.isBlank()) SettingsStickySearch(listState, searchQuery, onBack) { searchQuery = it }
            PinchStepPill() // Lede (owner, 12 Dec): "Settings look N of 4" while pinching
            } // Lede: end of the box holding the list and the pinned search
        }
    }

    UpdateDialog()
}

/** Lede (owner, 19 Dec): the Settings pinch's four looks by name, for its pill. */
private val settingsStepNames = listOf("Compact", "Title", "List", "Tiles")
