package me.ash.reader.ui.page.settings.languages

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
                options = LanguagesPreference.values.map {
                    me.ash.reader.ui.component.base.RadioDialogOption(text = it.toDesc(), selected = it == languages) { it.put(context, scope) }
                },
            ) { pickLanguage = false }
            LazyColumn {
                item(key = languages.value) {
                    DisplayText(text = stringResource(R.string.languages), desc = "")
                    // Lede: learning (the Read You translation banner is gone; Lede has no translation site).
                    val backStack = me.ash.reader.brief.ui.LocalBackStack.current
                    // Lede: one short page: the app's language as one row (the list opens in a dialog),
                    // then learning.
                    me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "App language")
                    me.ash.reader.brief.ui.SettingGroup {
                        SettingItem(
                            title = "Language",
                            desc = languages.toDesc(),
                            icon = Icons.Outlined.Language,
                            onClick = { pickLanguage = true },
                        ) {}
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
