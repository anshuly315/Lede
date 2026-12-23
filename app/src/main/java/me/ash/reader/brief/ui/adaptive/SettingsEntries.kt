package me.ash.reader.brief.ui.adaptive

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import me.ash.reader.brief.ai.AiSettingsPage
import me.ash.reader.brief.filters.FiltersPage
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.nav3.key.Route
import me.ash.reader.ui.page.settings.accounts.AccountDetailsPage
import me.ash.reader.ui.page.settings.accounts.AccountViewModel
import me.ash.reader.ui.page.settings.accounts.AccountsPage
import me.ash.reader.ui.page.settings.accounts.AddAccountsPage
import me.ash.reader.ui.page.settings.color.ColorAndStylePage
import me.ash.reader.ui.page.settings.color.DarkThemePage
import me.ash.reader.ui.page.settings.color.feeds.FeedsPageStylePage
import me.ash.reader.ui.page.settings.color.flow.FlowPageStylePage
import me.ash.reader.ui.page.settings.color.reading.BoldCharactersPage
import me.ash.reader.ui.page.settings.color.reading.ReadingImagePage
import me.ash.reader.ui.page.settings.color.reading.ReadingStylePage
import me.ash.reader.ui.page.settings.color.reading.ReadingTextPage
import me.ash.reader.ui.page.settings.color.reading.ReadingTitlePage
import me.ash.reader.ui.page.settings.color.reading.ReadingVideoPage
import me.ash.reader.ui.page.settings.interaction.InteractionPage
import me.ash.reader.ui.page.settings.languages.LanguagesPage
import me.ash.reader.ui.page.settings.tips.LicenseListPage
import me.ash.reader.ui.page.settings.tips.TipsAndSupportPage
import me.ash.reader.ui.page.settings.troubleshooting.TroubleshootingPage

/*
 * Lede (adaptive UI, phase 3): the settings pages of AppEntry's screen list, moved here unchanged so
 * the same list serves two places: the app's own back stack (every window, as before) and the right
 * pane of Settings in two panes on Expanded windows, which has a small back stack of its own.
 */

/** Where a settings page goes: [add] opens a page on top, [onBack] leaves, [toFeeds] goes to the Feeds page. */
class SettingsNav(
    val add: (NavKey) -> Unit,
    val onBack: () -> Unit,
    val toFeeds: () -> Unit,
)

/**
 * The entry for [key] if it is a settings page, else null. [entry] wraps the page (the app's stack
 * uses Brief You's NavEntry with the back preview; the settings pane a plain one).
 */
fun settingsEntry(
    key: NavKey,
    nav: SettingsNav,
    entry: (NavKey, @Composable (NavKey) -> Unit) -> NavEntry<NavKey>,
): NavEntry<NavKey>? {
    val onBack = nav.onBack
    return when (key) {
        Route.Accounts ->
            entry(key) {
                // Lede: with only the local account, "Feeds & sync" opens its settings directly.
                val accountsVm = hiltViewModel<AccountViewModel>()
                val accountList = accountsVm.accounts.collectAsStateValue(initial = null)
                val only = accountList?.singleOrNull()
                if (only != null) {
                    androidx.compose.runtime.LaunchedEffect(only.id) { only.id?.let { accountsVm.initData(it) } }
                    AccountDetailsPage(viewModel = accountsVm, onBack = onBack, navigateToFeeds = nav.toFeeds, navigateToAddAccount = { nav.add(Route.AddAccounts) })
                } else if (accountList != null) AccountsPage(
                    onBack = onBack,
                    navigateToAddAccount = { nav.add(Route.AddAccounts) },
                    navigateToAccountDetails = { nav.add(Route.AccountDetails(it)) },
                )
            }
        is Route.AccountDetails ->
            entry(key) {
                AccountDetailsPage(
                    viewModel = hiltViewModel<AccountViewModel>().also { it.initData(key.accountId) },
                    onBack = onBack,
                    navigateToFeeds = nav.toFeeds,
                )
            }
        Route.BackupMove -> entry(key) { me.ash.reader.ui.page.settings.accounts.BackupMovePage(onBack = onBack) } // Lede (owner, 12 Dec)
        Route.AddAccounts ->
            entry(key) {
                AddAccountsPage(onBack = onBack, navigateToAccountDetails = { nav.add(Route.AccountDetails(it)) })
            }
        Route.ColorAndStyle ->
            entry(key) {
                ColorAndStylePage(
                    onBack = onBack,
                    navigateToDarkTheme = { nav.add(Route.DarkTheme) },
                    navigateToFeedsPageStyle = { nav.add(Route.FeedsPageStyle) },
                    navigateToFlowPageStyle = { nav.add(Route.FlowPageStyle) },
                    navigateToBottomBar = { nav.add(Route.BottomBar) }, // Brief You
                    navigateToReadingPageStyle = { nav.add(Route.ReadingPageStyle) },
                )
            }
        Route.DarkTheme -> entry(key) { DarkThemePage(onBack = onBack) }
        Route.FeedsPageStyle -> entry(key) { FeedsPageStylePage(onBack = onBack) }
        Route.FlowPageStyle -> entry(key) { FlowPageStylePage(onBack = onBack) }
        Route.BottomBar -> entry(key) { me.ash.reader.brief.ui.style.BottomBarPage(onBack = onBack) } // Brief You
        Route.ReadingPageStyle ->
            entry(key) {
                ReadingStylePage(
                    onBack = onBack,
                    navigateToReadingBoldCharacters = { nav.add(Route.ReadingBoldCharacters) },
                    navigateToReadingPageTitle = { nav.add(Route.ReadingPageTitle) },
                    navigateToReadingPageText = { nav.add(Route.ReadingPageText) },
                    navigateToReadingPageImage = { nav.add(Route.ReadingPageImage) },
                    navigateToReadingPageVideo = { nav.add(Route.ReadingPageVideo) },
                )
            }
        Route.ReadingBoldCharacters -> entry(key) { BoldCharactersPage(onBack = onBack) }
        Route.ReadingPageTitle -> entry(key) { ReadingTitlePage(onBack = onBack) }
        Route.ReadingPageText -> entry(key) { ReadingTextPage(onBack = onBack) }
        Route.ReadingPageImage -> entry(key) { ReadingImagePage(onBack = onBack) }
        Route.ReadingPageVideo -> entry(key) { ReadingVideoPage(onBack = onBack) }
        Route.Interaction -> entry(key) { InteractionPage(onBack = onBack) }
        Route.ReadAloud -> entry(key) { me.ash.reader.brief.readaloud.ReadAloudSettingsPage(onBack = onBack) } // Lede
        Route.Widgets -> entry(key) { me.ash.reader.ui.widget.WidgetsSettingsPage(onBack = onBack) } // Lede (10 Dec)
        Route.Notifications -> entry(key) { me.ash.reader.brief.notifications.NotificationsPage(onBack = onBack, onOpenNotifications = { nav.add(Route.NotificationAlerts) }, onOpenTriage = { nav.add(Route.TriageSettings) }) } // Brief You (Lede)
        Route.NotificationAlerts -> entry(key) { me.ash.reader.brief.notifications.AlertsPage(onBack = onBack) } // Lede (12 Dec)
        Route.TriageSettings -> entry(key) { me.ash.reader.brief.triage.TriageSettingsPage(onBack = onBack) } // Lede (24 Dec, pick 13)
        Route.AiActions -> entry(key) { me.ash.reader.brief.ai.AiActionsPage(onBack = onBack) } // Lede
        Route.BriefingPrompts -> entry(key) { AiSettingsPage(onBack = onBack, only = "prompts") } // Lede
        Route.Glass -> entry(key) { me.ash.reader.brief.ui.style.GlassPage(onBack = onBack) } // Lede
        Route.Opening -> entry(key) { me.ash.reader.brief.splash.OpeningPage(onBack = onBack) } // Lede
        Route.HiddenSettings -> entry(key) { me.ash.reader.brief.ui.style.HiddenSettingsPage(onBack = onBack) } // Lede
        Route.SavedWords -> entry(key) { me.ash.reader.brief.ai.SavedWordsPage(onBack = onBack) } // Lede
        Route.Languages -> entry(key) { LanguagesPage(onBack = onBack) }
        Route.AiModel -> entry(key) { AiSettingsPage(onBack = onBack) } // Brief You
        Route.Filters -> entry(key) { FiltersPage(onBack = onBack) } // Brief You
        Route.ReadingStats -> entry(key) { me.ash.reader.brief.stats.ReadingStatsPage(onBack = onBack) } // Brief You
        Route.Troubleshooting -> entry(key) { TroubleshootingPage(onBack = onBack) }
        Route.TipsAndSupport ->
            entry(key) {
                TipsAndSupportPage(
                    onBack = onBack,
                    navigateToLicenseList = { nav.add(Route.LicenseList) },
                    navigateToAiModel = { nav.add(Route.AiModel) }, // Brief You
                    navigateToHidden = { nav.add(Route.HiddenSettings) }, // Lede
                    navigateToPrivacy = { nav.add(Route.PrivacyPolicy) }, // Lede
                )
            }
        Route.LicenseList -> entry(key) { LicenseListPage(onBack = onBack) }
        Route.PrivacyPolicy -> entry(key) { me.ash.reader.brief.about.PrivacyPolicyPage(onBack = onBack) } // Lede
        else -> null
    }
}
