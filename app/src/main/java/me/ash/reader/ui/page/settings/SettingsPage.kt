package me.ash.reader.ui.page.settings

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
import androidx.compose.foundation.layout.windowInsetsPadding // Brief You
import androidx.compose.foundation.rememberScrollState // Brief You
import androidx.compose.foundation.verticalScroll // Brief You
import androidx.compose.foundation.layout.fillMaxSize // Brief You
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

@Composable
fun SettingsPage(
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
    navigateToRoute: (me.ash.reader.ui.page.nav3.key.Route) -> Unit = {}, // Brief You: from the settings search
) {
    val context = LocalContext.current
    val newVersion = LocalNewVersionNumber.current
    val skipVersion = LocalSkipVersionNumber.current
    val currentVersion by remember { mutableStateOf(context.getCurrentVersion()) }
    var searchQuery by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") } // Brief You

    // Lede: the Settings header from the owner's placeholders: no top bar, the banner runs under the status bar.
    androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface) {
        run {
            // Brief You: swiping right (from the Feeds page's Starred tab you came in the same way) goes back to the Feeds page.
            var swiped by remember { mutableStateOf(0f) }
            // Brief You (Lede, owner, 6 Dec evening): one page, no scrolling: the header, then the entries filling the rest.
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { swiped = 0f },
                        onDragEnd = { if (swiped > 72.dp.toPx()) onBack(); swiped = 0f },
                        onDragCancel = { swiped = 0f },
                    ) { _, drag -> swiped += drag }
                }
            ) {
                me.ash.reader.brief.ui.SettingsHeader(stringResource(R.string.settings), onBack, searchQuery, { searchQuery = it }) // Lede: the search bar sits in the header
                if (newVersion.whetherNeedUpdate(currentVersion, skipVersion)) {
                    Banner(
                        modifier = Modifier.zIndex(1f),
                        title = stringResource(R.string.get_new_updates),
                        desc = stringResource(R.string.get_new_updates_desc, newVersion.toString()),
                        icon = Icons.Outlined.Lightbulb,
                        action = { Icon(imageVector = Icons.Rounded.Close, contentDescription = stringResource(R.string.close)) },
                    ) { updateViewModel.showDialog() }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                // Brief You: search the settings; while something is typed, the matches replace the sections.
                if (searchQuery.isNotBlank()) {
                    androidx.compose.foundation.layout.Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        me.ash.reader.brief.search.SettingsSearchResults(searchQuery, navigateToRoute) // Brief You
                        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                    }
                } else {
                    // Lede: the settings home as tiles filling the page (see FlatSettingsHome)
                    me.ash.reader.brief.ui.FlatSettingsHome(
                        modifier = Modifier.weight(1f).windowInsetsPadding(WindowInsets.navigationBars),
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
            }
        }
    }

    UpdateDialog()
}
