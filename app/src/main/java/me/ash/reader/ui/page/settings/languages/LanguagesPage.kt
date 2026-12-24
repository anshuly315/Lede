package me.ash.reader.ui.page.settings.languages

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Language
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LanguagesPreference
import me.ash.reader.infrastructure.preference.LocalLanguages
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.ui.component.base.Banner
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.ext.openURL
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.theme.palette.onLight
import java.util.Locale
import androidx.compose.material3.Text
import dagger.hilt.android.EntryPointAccessors
import me.ash.reader.brief.ai.LanguagesDependencies
import me.ash.reader.brief.ai.LedeLanguages
import me.ash.reader.brief.ai.TranslationPrefs
import me.ash.reader.brief.ui.LedeSettingsPage
import me.ash.reader.brief.ui.LocalBackStack
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.page.nav3.key.Route

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagesPage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val currentLocale = me.ash.reader.brief.ui.ledeLocale()

    val languages = LocalLanguages.current.run {
        if (toLocale() == currentLocale) this
        else LanguagesPreference.default
    }

    val scope = rememberCoroutineScope()
    var pickLanguage by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    // Lede (6 Dec): the AI's and the translation's languages live here too.
    val summarizer = androidx.compose.runtime.remember { EntryPointAccessors.fromApplication(context.applicationContext, LanguagesDependencies::class.java).summarizer() }
    val aiLanguage by summarizer.summaryLanguage.collectAsState()
    var translateTo by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(TranslationPrefs.language(context)) }
    var pickAi by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var pickTranslate by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    // Lede (owner, 6 Dec): the lists show the preferred languages; "More languages…" opens the rest.
    var allLanguages by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var reopen by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    fun more(which: String) = RadioDialogOption(text = "More languages…") { allLanguages = true; reopen = which }

    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack
            )
        },
        content = {
            RadioDialog(
                visible = pickLanguage,
                title = "App language",
                options = (if (allLanguages) LanguagesPreference.values else LanguagesPreference.values.filter { it == languages || it == LanguagesPreference.UseDeviceLanguages || runCatching { it.toLocale()?.language in LedeLanguages.SHORT }.getOrDefault(false) }).map {
                    RadioDialogOption(text = it.toDesc(), selected = it == languages) { it.put(context, scope) }
                } + listOfNotNull(more("app").takeIf { !allLanguages }),
            ) { pickLanguage = reopen == "app"; reopen = ""; if (!pickLanguage) allLanguages = false }
            RadioDialog( // Lede (6 Dec)
                visible = pickAi,
                title = "AI writing language",
                options = (listOf("" to "Same as the article") + (if (allLanguages) LedeLanguages.ALL else LedeLanguages.SHORT + LedeLanguages.ALL.filter { LedeLanguages.englishName(it) == aiLanguage }).distinct().map { LedeLanguages.englishName(it) to LedeLanguages.label(it) })
                    .map { (value, label) -> RadioDialogOption(text = label, selected = aiLanguage == value) { summarizer.setSummaryLanguage(value) } } + listOfNotNull(more("ai").takeIf { !allLanguages }),
            ) { pickAi = reopen == "ai"; reopen = ""; if (!pickAi) allLanguages = false }
            RadioDialog( // Lede (6 Dec)
                visible = pickTranslate,
                title = "Translation language",
                options = (listOf(TranslationPrefs.phoneLanguage()) + (if (allLanguages) LedeLanguages.ALL else LedeLanguages.SHORT + translateTo)).distinct().map { tag ->
                    RadioDialogOption(
                        text = TranslationPrefs.ownName(tag),
                        desc = TranslationPrefs.displayName(tag).takeIf { it != TranslationPrefs.ownName(tag) },
                        selected = translateTo == tag,
                    ) { TranslationPrefs.setLanguage(context, tag); translateTo = tag }
                } + listOfNotNull(more("translate").takeIf { !allLanguages }),
            ) { pickTranslate = reopen == "translate"; reopen = ""; if (!pickTranslate) allLanguages = false }
            LedeSettingsPage(gap = 8.dp) { // Brief You (Lede, 6 Dec evening): fills the page
                item(key = languages.value) {
                    DisplayText(text = stringResource(R.string.languages), desc = "")
                    // Lede: learning (the Read You translation banner is gone; Lede has no translation site).
                    val backStack = LocalBackStack.current
                    // Lede: one short page: the app's language as one row (the list opens in a dialog),
                    // then learning.
                    // Lede (owner, 6 Dec, after Smart RSS's Language settings): the app's language, the
                    // language the AI writes in, and the language articles are translated into.
                    // Lede (owner, 6 Dec): one card with the three languages, each named in the row and its
                    // choice underneath, so the page fits one screen (no headings above single rows, no note card).
                    SettingGroup {
                        SettingItem(
                            title = "App language",
                            desc = languages.toDesc(),
                            icon = Icons.Outlined.Language,
                            onClick = { pickLanguage = true },
                        ) {}
                        SettingItem(
                            title = "AI writes in",
                            desc = aiLanguage.ifBlank { "Same as the article" } + " · summaries, gists and answers",
                            icon = Icons.Outlined.AutoAwesome,
                            onClick = { pickAi = true },
                        ) {}
                        SettingItem(
                            title = "Translate into",
                            desc = TranslationPrefs.displayName(translateTo) + " · a tap on Translate; hold it for English or another",
                            icon = Icons.Outlined.Translate,
                            onClick = { pickTranslate = true },
                        ) {}
                    }
                    Text(
                        "How well a language works depends on the AI model.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Learning")
                    SettingGroup {
                        SettingItem(
                            title = "Saved words",
                            desc = "Words kept while learning a language",
                            icon = Icons.Outlined.Bookmarks,
                            onClick = { (backStack as? MutableList<Any>)?.add(Route.SavedWords) },
                        ) {}
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
    )
}
