package me.ash.reader.brief.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.ext.openURL
import me.ash.reader.ui.theme.palette.onLight
import androidx.compose.ui.platform.LocalResources
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.ui.page.settings.SettingItem

/**
 * Lede (owner, 10 Dec): the privacy policy, in Help & info. Kept in the app (not a web page) so it
 * reads offline and always matches the version installed. Update [PrivacyPolicy.sections] whenever
 * Lede starts talking to a new service.
 */
object PrivacyPolicy {
    const val UPDATED = "11 December 2026"

    const val SHORT =
        "Lede has no account, no ads, no analytics and no server of its own. What you read, save and set " +
            "stays on this phone. Lede only connects to the places you choose: your feeds' sites, the " +
            "services you sign in to, and the few listed below."

    data class Section(val title: String, val points: List<String>)

    val sections = listOf(
        Section(
            "What stays on your phone",
            listOf(
                "Your feeds and folders, articles, saved and starred items, reading history and reading stats.",
                "Your settings, filters, saved words, AI summaries and the AI models and voices you download.",
                "Passwords, tokens and AI keys for the services you add. Online AI keys are encrypted with the Android Keystore.",
                "The developer receives none of this. Lede has no server, no sign-up and no way to see what you read.",
            ),
        ),
        Section(
            "Your feeds",
            listOf(
                "To refresh, Lede asks each feed's site for its feed, and loads pictures, icons and full pages from those sites. " +
                    "Like any visit in a browser, a site sees your IP address and that Lede asked.",
                "Videos and their pictures load from YouTube when you open or show them; YouTube's own privacy policy applies.",
                "Links you open go to the in-app browser, Custom Tabs or your own browser, under that browser's policy.",
            ),
        ),
        Section(
            "Accounts and sync (only if you add one)",
            listOf(
                "If you use FreshRSS, Miniflux, BazQux, The Old Reader, CommaFeed, Fever, Google Reader or another service, " +
                    "Lede signs in to it with the details you typed and syncs your feeds and read state with it. " +
                    "The details are sent only to that service.",
            ),
        ),
        Section(
            "Finding feeds and Discover",
            listOf(
                "When you search in Add feeds, the words you type go to the directory being searched: Apple's iTunes Search " +
                    "and Podcast Index for podcasts, Bluesky for Bluesky accounts, and DuckDuckGo for sites.",
                "Discover and For you load Wikipedia's picture and article of the day and headlines from Google News.",
                "The starter feeds come from Lede's public GitHub repository.",
            ),
        ),
        Section(
            "AI",
            listOf(
                "On-device AI: the model and the reading voices are downloaded once from Hugging Face. After that, summaries " +
                    "and reading aloud happen on the phone and the article text does not leave it.",
                "Online AI is off unless you add your own key. Then the article text and your request are sent to the provider you " +
                    "picked (Google Gemini, OpenAI ChatGPT, Anthropic Claude or an address you typed), under that provider's terms. " +
                    "Lede never sees your key or the answers.",
            ),
        ),
        Section(
            "Backups (only if you turn them on)",
            listOf(
                "Cloud backup copies your feeds, settings and saved items to the Nextcloud or WebDAV " +
                    "server you sign in to. It goes straight to your own account; nobody else gets a copy.",
                "Exports (OPML, settings, saved articles) are files you save and share yourself.",
            ),
        ),
        Section(
            "Updates",
            listOf(
                "Lede can check GitHub for a newer version when it starts. GitHub sees your IP address, as with any visit. " +
                    "Turn it off in Help & info → Updates.",
            ),
        ),
        Section(
            "What Lede never does",
            listOf(
                "No ads, no analytics, no trackers and no fingerprinting.",
                "No automatic crash reports: if Lede crashes it shows the error on screen, and it goes nowhere unless you copy it into a bug report yourself.",
                "It does not read your contacts, location, photos or other apps, and nothing is sold or shared.",
                "Permissions: internet (feeds), notifications (new-article alerts you turn on), local network (servers at home), " +
                    "vibration (haptics) and foreground services (refreshing and playing podcasts or read-aloud).",
            ),
        ),
        Section(
            "Your choices",
            listOf(
                "Clear the cache and saved summaries in Help & info → Storage, remove accounts in Accounts, and switch off the update check, cloud backup or online AI at any time.",
                "Uninstalling Lede, or clearing its storage in Android's settings, deletes everything it kept.",
            ),
        ),
        Section(
            "Children",
            listOf("Lede is a general reading app and is not aimed at children. It collects nothing from anyone."),
        ),
        Section(
            "Changes",
            listOf("This page ships with the app. If what Lede connects to changes, this page changes in the same version and its date above is updated."),
        ),
    )
}

@Composable
fun PrivacyPolicyPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val localResources = LocalResources.current // Lede (audit, 24 Dec, Lint): text read this way follows a language or size change
    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = WindowInsets(0, 0, 0, 24).add(WindowInsets.navigationBars).asPaddingValues(),
            ) {
                item { DisplayText(text = "Privacy policy", desc = "Updated ${PrivacyPolicy.UPDATED}") }
                item {
                    // The short version first, in the app's card colour.
                    Surface(
                        modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                        shape = RoundedCornerShape(Corner.Card),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_in_short), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.height(4.dp))
                                Text(PrivacyPolicy.SHORT, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                items(PrivacyPolicy.sections, key = { it.title }) { section ->
                    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
                        Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = section.title)
                        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 2.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            section.points.forEach { point ->
                                Row {
                                    Text("•", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(16.dp))
                                    Text(point, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
                item {
                    Column(Modifier.padding(top = 20.dp)) {
                        SettingGroup {
                            SettingItem(
                                title = "Questions about privacy",
                                desc = "Ask on Lede's GitHub issue page",
                                icon = Icons.Outlined.BugReport,
                                onClick = { context.openURL(localResources.getString(R.string.issue_tracer_url), OpenLinkPreference.AutoPreferCustomTabs) },
                            ) {}
                        }
                    }
                }
            }
        },
    )
}
