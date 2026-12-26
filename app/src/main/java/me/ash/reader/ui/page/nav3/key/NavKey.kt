package me.ash.reader.ui.page.nav3.key

import androidx.compose.runtime.saveable.Saver
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface Route : NavKey {
    // Startup
    @Serializable data object Startup : Route

    // Home
    @Serializable data object Feeds : Route

    //    @Serializable data object Flow : Route

    @Serializable
    data class Reading(val articleId: String?) : Route {
        companion object {
            val Saver = Saver<Reading, String>(save = { it.articleId }, restore = { Reading(it) })
        }
    }

    // Settings
    @Serializable data object Settings : Route

    // Accounts
    @Serializable data object Accounts : Route

    @Serializable data class AccountDetails(val accountId: Int) : Route

    @Serializable data object AddAccounts : Route

    // Color & Style
    @Serializable data object ColorAndStyle : Route

    @Serializable data object DarkTheme : Route

    @Serializable data object FeedsPageStyle : Route

    @Serializable data object FlowPageStyle : Route

    @Serializable data object ReadingPageStyle : Route

    @Serializable data object ReadingBoldCharacters : Route

    @Serializable data object ReadingPageTitle : Route

    @Serializable data object ReadingPageText : Route

    @Serializable data object ReadingPageImage : Route

    @Serializable data object ReadingPageVideo : Route

    // Interaction
    @Serializable data object Interaction : Route

    @Serializable data object ReadAloud : Route // Lede
    @Serializable data object Widgets : Route // Lede (10 Dec): Settings → Widgets
    @Serializable data object Notifications : Route // Brief You (Lede): from Brief You's Notifications page
    @Serializable data object NotificationAlerts : Route // Lede (12 Dec): Notifications, a page of its own
    @Serializable data object TriageSettings : Route // Lede (owner, 24 Dec, pick 13): Triage's settings, a page of their own

    @Serializable data object AiActions : Route // Lede

    @Serializable data object BriefingPrompts : Route // Lede

    @Serializable data object Glass : Route // Lede
    @Serializable data object Opening : Route // Lede (6 Dec evening): Advanced → Opening animation
    @Serializable data object HiddenSettings : Route // Lede: unlocked from About
    @Serializable data object Reddit : Route // Lede (owner, 26 Dec): how subreddits are read, and the free checks
    @Serializable data object BackupMove : Route // Lede (owner, 12 Dec): Backup & move, split from Feeds & sync

    @Serializable data object SavedWords : Route // Lede

    // Languages
    @Serializable data object Languages : Route

    // AI model (Read You+) // Brief You
    @Serializable data object AiModel : Route

    @Serializable data object Filters : Route
    @Serializable data object ForYou : Route // Brief You

    @Serializable data object Briefing : Route // Lede
    @Serializable data object BottomBar : Route // Brief You

    @Serializable data object ReadingStats : Route // Brief You

    // Troubleshooting
    @Serializable data object Troubleshooting : Route

    // Tips & Support
    @Serializable data object TipsAndSupport : Route

    @Serializable data object LicenseList : Route
    @Serializable data object PrivacyPolicy : Route // Lede
}
