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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagesPage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val currentLocale = Locale.getDefault()

    val languages = LocalLanguages.current.run {
        if (toLocale() == currentLocale) this
        else LanguagesPreference.default
    }

    val scope = rememberCoroutineScope()
    var pickLanguage by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    // Lede (6 Dec): the AI's and the translation's languages live here too.
    val summarizer = androidx.compose.runtime.remember { dagger.hilt.android.EntryPointAccessors.fromApplication(context.applicationContext, me.ash.reader.brief.ai.LanguagesDependencies::class.java).summarizer() }
    val aiLanguage by summarizer.summaryLanguage.collectAsState()
    var translateTo by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(me.ash.reader.brief.ai.TranslationPrefs.language(context)) }
    var pickAi by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var pickTranslate by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    // Lede (owner, 6 Dec): the lists show the preferred languages; "More languages…" opens the rest.
    var allLanguages by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var reopen by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    fun more(which: String) = me.ash.reader.ui.component.base.RadioDialogOption(text = "More languages…") { allLanguages = true; reopen = which }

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
            me.ash.reader.ui.component.base.RadioDialog(
                visible = pickLanguage,
                title = "App language",
                options = (if (allLanguages) LanguagesPreference.values else LanguagesPreference.values.filter { it == languages || it == LanguagesPreference.UseDeviceLanguages || runCatching { it.toLocale()?.language in me.ash.reader.brief.ai.LedeLanguages.SHORT }.getOrDefault(false) }).map {
                    me.ash.reader.ui.component.base.RadioDialogOption(text = it.toDesc(), selected = it == languages) { it.put(context, scope) }
                } + listOfNotNull(more("app").takeIf { !allLanguages }),
            ) { pickLanguage = reopen == "app"; reopen = ""; if (!pickLanguage) allLanguages = false }
            me.ash.reader.ui.component.base.RadioDialog( // Lede (6 Dec)
                visible = pickAi,
                title = "AI writing language",
                options = (listOf("" to "Same as the article") + (if (allLanguages) me.ash.reader.brief.ai.LedeLanguages.ALL else me.ash.reader.brief.ai.LedeLanguages.SHORT + me.ash.reader.brief.ai.LedeLanguages.ALL.filter { me.ash.reader.brief.ai.LedeLanguages.englishName(it) == aiLanguage }).distinct().map { me.ash.reader.brief.ai.LedeLanguages.englishName(it) to me.ash.reader.brief.ai.LedeLanguages.label(it) })
                    .map { (value, label) -> me.ash.reader.ui.component.base.RadioDialogOption(text = label, selected = aiLanguage == value) { summarizer.setSummaryLanguage(value) } } + listOfNotNull(more("ai").takeIf { !allLanguages }),
            ) { pickAi = reopen == "ai"; reopen = ""; if (!pickAi) allLanguages = false }
            me.ash.reader.ui.component.base.RadioDialog( // Lede (6 Dec)
                visible = pickTranslate,
                title = "Translation language",
                options = (listOf(me.ash.reader.brief.ai.TranslationPrefs.phoneLanguage()) + (if (allLanguages) me.ash.reader.brief.ai.LedeLanguages.ALL else me.ash.reader.brief.ai.LedeLanguages.SHORT + translateTo)).distinct().map { tag ->
                    me.ash.reader.ui.component.base.RadioDialogOption(
                        text = me.ash.reader.brief.ai.TranslationPrefs.ownName(tag),
                        desc = me.ash.reader.brief.ai.TranslationPrefs.displayName(tag).takeIf { it != me.ash.reader.brief.ai.TranslationPrefs.ownName(tag) },
                        selected = translateTo == tag,
                    ) { me.ash.reader.brief.ai.TranslationPrefs.setLanguage(context, tag); translateTo = tag }
                } + listOfNotNull(more("translate").takeIf { !allLanguages }),
            ) { pickTranslate = reopen == "translate"; reopen = ""; if (!pickTranslate) allLanguages = false }
            LazyColumn {
                item(key = languages.value) {
                    DisplayText(text = stringResource(R.string.languages), desc = "")
                    // Lede: learning (the Read You translation banner is gone; Lede has no translation site).
                    val backStack = me.ash.reader.brief.ui.LocalBackStack.current
                    // Lede: one short page: the app's language as one row (the list opens in a dialog),
                    // then learning.
                    // Lede (owner, 6 Dec, after Smart RSS's Language settings): the app's language, the
                    // language the AI writes in, and the language articles are translated into.
                    me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "App language")
                    me.ash.reader.brief.ui.SettingGroup {
                        SettingItem(
                            title = languages.toDesc(),
                            desc = "Language used for the app's menus and buttons",
                            icon = Icons.Outlined.Language,
                            onClick = { pickLanguage = true },
                        ) {}
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "AI writing language")
                    me.ash.reader.brief.ui.SettingGroup {
                        SettingItem(
                            title = aiLanguage.ifBlank { "Same as the article" },
                            desc = "Language for summaries, gists and answers",
                            icon = Icons.Outlined.AutoAwesome,
                            onClick = { pickAi = true },
                        ) {}
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Translation language")
                    me.ash.reader.brief.ui.SettingGroup {
                        SettingItem(
                            title = me.ash.reader.brief.ai.TranslationPrefs.displayName(translateTo),
                            desc = "Articles are translated into this; the article menu also offers English and others",
                            icon = Icons.Outlined.Translate,
                            onClick = { pickTranslate = true },
                        ) {}
                    }
                    androidx.compose.material3.Surface(
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp).fillMaxWidth(),
                    ) {
                        androidx.compose.foundation.layout.Row(Modifier.padding(16.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            androidx.compose.material3.Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            androidx.compose.material3.Text(
                                "Which languages work well depends on the AI model and the translation engine.",
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 14.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Learning")
                    me.ash.reader.brief.ui.SettingGroup {
                        SettingItem(
                            title = "Saved words",
                            desc = "Words kept while learning a language",
                            icon = Icons.Outlined.Bookmarks,
                            onClick = { (backStack as? MutableList<Any>)?.add(me.ash.reader.ui.page.nav3.key.Route.SavedWords) },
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
