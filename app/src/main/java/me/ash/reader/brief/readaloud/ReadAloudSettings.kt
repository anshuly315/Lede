package me.ash.reader.brief.readaloud

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import me.ash.reader.R
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.brief.ui.style.LookSlider
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.theme.palette.onLight

@HiltViewModel
class ReadAloudSettingsViewModel @Inject constructor(val tts: TextToSpeechManager) : ViewModel()

/**
 * Lede: Settings → Read aloud. The speech engine, the language (or worked out from each article),
 * the voice, speed and pitch, a sleep timer, and a sentence to try it all with.
 */
@Composable
fun ReadAloudSettingsPage(onBack: () -> Unit, viewModel: ReadAloudSettingsViewModel = hiltViewModel()) {
    val tts = viewModel.tts
    val speed by tts.speed.collectAsState()
    val pitch by tts.pitch.collectAsState()
    val sleepAt by tts.sleepAt.collectAsState()
    var refresh by remember { mutableIntStateOf(0) }
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(refresh) { tts.whenConnected { ready = true } }
    var dialog by remember { mutableStateOf<String?>(null) }
    var sample by remember { mutableStateOf("Hello, this is how articles will sound when Lede reads them to you.") }

    val engines = remember(ready, refresh) { if (ready) tts.engines() else emptyList() }
    val languages = remember(ready, refresh) { if (ready) tts.languages() else emptyList() }
    val voices = remember(ready, refresh, dialog) { if (ready) tts.voices(tts.language) else emptyList() }
    val engineName = engines.firstOrNull { it.first == tts.engine }?.second ?: "Phone default"
    val languageName = tts.language?.let { Locale.forLanguageTag(it).displayName } ?: "From each article"
    val voiceName = tts.voiceName ?: "Default for the language"

    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = MaterialTheme.colorScheme.onSurface, onClick = onBack)
        },
        content = {
            androidx.compose.foundation.lazy.LazyColumn {
                item { DisplayText(text = "Read aloud", desc = "") }
                item { // Lede: Piper voices (roadmap item 15)
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Lede voices")
                    PiperVoicesSection(onTry = { tts.readPlainText("Hello, this is how articles will sound when Lede reads them to you.", title = "Read aloud test") })
                    Spacer(Modifier.height(20.dp))
                }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Phone's speech engine")
                    SettingGroup {
                        SettingItem(title = "Speech engine", desc = engineName, icon = Icons.Outlined.Mic, onClick = { dialog = "engine" }) {}
                        SettingItem(title = "Language", desc = languageName, icon = Icons.Outlined.Language, onClick = { dialog = "language" }) {}
                        SettingItem(
                            title = "Voice",
                            desc = if (tts.language == null) "Pick a language first to choose a voice" else voiceName,
                            icon = Icons.Outlined.RecordVoiceOver,
                            onClick = { if (tts.language != null) dialog = "voice" },
                        ) {}
                    }
                    Spacer(Modifier.height(20.dp))
                }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Sound")
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        LookSlider(
                            icon = Icons.Outlined.Speed, label = "Speed", value = speed, range = 0.8f..2f, steps = 5,
                            format = { TextToSpeechManager.speedLabel(it) },
                            onChange = { tts.setSpeed(it) },
                        )
                        LookSlider(
                            icon = Icons.Outlined.GraphicEq, label = "Pitch", value = pitch, range = 0.5f..2f, steps = 14,
                            format = { "%.1f".format(it) },
                            onChange = { tts.setPitch(it) },
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Sleep timer")
                    SettingGroup {
                        SettingItem(
                            title = "Stop reading after",
                            desc = sleepAt?.let { "On, stops at " + android.text.format.DateFormat.getTimeFormat(androidx.compose.ui.platform.LocalContext.current).format(java.util.Date(it)) } ?: "Off",
                            icon = Icons.Outlined.Bedtime,
                            onClick = { dialog = "sleep" },
                        ) {}
                    }
                    Spacer(Modifier.height(20.dp))
                }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Try it")
                    Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(sample, { sample = it }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Small), minLines = 2)
                        Button(onClick = { tts.readPlainText(sample, title = "Read aloud test") }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.AutoMirrored.Outlined.VolumeUp, null)
                            Spacer(Modifier.padding(4.dp))
                            Text("Play")
                        }
                        Text(
                            "Voices come from the speech engine on your phone. To add languages or better voices, install them in the engine's own settings (for Google, the Speech Recognition & Synthesis app).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                item {
                    Spacer(Modifier.height(24.dp))
                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        },
    )

    RadioDialog(
        visible = dialog == "engine",
        title = "Speech engine",
        options = (listOf<Pair<String?, String>>(null to "Phone default") + engines).map { (pkg, name) ->
            RadioDialogOption(text = name, selected = tts.engine == pkg) { tts.setEngine(pkg); ready = false; refresh++ }
        },
    ) { dialog = null }
    RadioDialog(
        visible = dialog == "language",
        title = "Language",
        // Lede: English, Hindi, Spanish, Portuguese, French and German first; the rest under "All languages".
        options = listOf(RadioDialogOption(text = "From each article", selected = tts.language == null, desc = "Works out each article's language") { tts.setLanguage(null); refresh++ }) +
            me.ash.reader.brief.ai.LedeLanguages.shortFirst(languages.filter { me.ash.reader.brief.ai.LedeLanguages.isShort(it.toLanguageTag()) }) { it.toLanguageTag() }
                .map { l -> RadioDialogOption(text = l.displayName, selected = tts.language == l.toLanguageTag()) { tts.setLanguage(l.toLanguageTag()); refresh++ } } +
            listOfNotNull(
                tts.language?.takeIf { !me.ash.reader.brief.ai.LedeLanguages.isShort(it) }?.let { RadioDialogOption(text = Locale.forLanguageTag(it).displayName, selected = true) {} },
                RadioDialogOption(text = "All languages…", desc = "Every language your speech engine has") { dialog = "language_all" },
            ),
    ) { if (dialog == "language") dialog = null }
    RadioDialog(
        visible = dialog == "language_all",
        title = "All languages",
        options = languages.map { l -> RadioDialogOption(text = l.displayName, selected = tts.language == l.toLanguageTag()) { tts.setLanguage(l.toLanguageTag()); refresh++ } },
    ) { if (dialog == "language_all") dialog = null }
    RadioDialog(
        visible = dialog == "voice",
        title = "Voice",
        options = listOf(RadioDialogOption(text = "Default for the language", selected = tts.voiceName == null) { tts.setVoice(null); refresh++ }) +
            voices.mapIndexed { i, v ->
                RadioDialogOption(
                    text = "Voice ${i + 1}",
                    selected = tts.voiceName == v.name,
                    desc = (if (v.isNetworkConnectionRequired) "Needs internet" else "Works offline") + " · " + v.name,
                ) { tts.setVoice(v.name); refresh++ }
            },
    ) { dialog = null }
    RadioDialog(
        visible = dialog == "sleep",
        title = "Stop reading after",
        options = listOf(0, 10, 15, 30, 45, 60).map { m ->
            RadioDialogOption(text = if (m == 0) "Off" else "$m minutes", selected = (m == 0 && sleepAt == null)) { tts.setSleepTimer(m) }
        },
    ) { dialog = null }
}
