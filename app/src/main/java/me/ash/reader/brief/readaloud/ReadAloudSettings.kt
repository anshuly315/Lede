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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Memory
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
import androidx.compose.material3.SegmentedButton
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
 * Lede: Settings → Read aloud, in compact cards: who reads (a Lede voice or the phone's engine),
 * the phone engine's language and voice plus a second language with its own voice, speed and
 * pitch with a test button and sleep timer, and what to do when it doesn't work.
 */
@Composable
fun ReadAloudSettingsPage(onBack: () -> Unit, viewModel: ReadAloudSettingsViewModel = hiltViewModel()) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val tts = viewModel.tts
    val speed by tts.speed.collectAsState()
    val pitch by tts.pitch.collectAsState()
    val sleepAt by tts.sleepAt.collectAsState()
    var refresh by remember { mutableIntStateOf(0) }
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(refresh) { tts.whenConnected { ready = true } }
    var dialog by remember { mutableStateOf<String?>(null) }
    PiperVoices.init(context)
    val lede = PiperVoices.selected?.let { id -> PiperVoices.all.firstOrNull { it.id == id } }
    // Lede: the test sentence in the voice's own language.
    val sample = when (lede?.lang) {
        "es" -> "Hola, así sonarán los artículos cuando Lede te los lea."
        "fr" -> "Bonjour, voici comment Lede vous lira les articles."
        "hi" -> "नमस्ते, जब लीड आपको लेख पढ़कर सुनाएगा, तो वे ऐसे सुनाई देंगे।"
        "it" -> "Ciao, ecco come suoneranno gli articoli quando Lede te li leggerà."
        "pt" -> "Olá, é assim que os artigos vão soar quando o Lede os ler para você."
        else -> "Hello, this is how articles will sound when Lede reads them to you."
    }
    Pronunciation.init(context)
    VoiceEq.init(context)

    val engines = remember(ready, refresh) { if (ready) tts.engines() else emptyList() }
    val languages = remember(ready, refresh) { if (ready) tts.languages() else emptyList() }
    val voices = remember(ready, refresh, dialog) { if (ready) tts.voices(tts.language) else emptyList() }
    val secondVoices = remember(ready, refresh, dialog) { if (ready && tts.secondLanguage != null) tts.voices(tts.secondLanguage) else emptyList() }
    val engineName = engines.firstOrNull { it.first == tts.engine }?.second ?: "Phone default"
    fun languageName(tag: String?) = tag?.let { Locale.forLanguageTag(it).displayName } ?: "From each article"
    fun voiceLabel(list: List<android.speech.tts.Voice>, name: String?) =
        list.indexOfFirst { it.name == name }.takeIf { it >= 0 }?.let { "${voiceName(it)} · " + if (list[it].isNetworkConnectionRequired) "online" else "offline" } ?: "Default"

    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = MaterialTheme.colorScheme.onSurface, onClick = onBack)
        },
        content = {
            androidx.compose.foundation.lazy.LazyColumn {
                item { DisplayText(text = "Read aloud", desc = "") }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Who reads")
                    SettingGroup {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            androidx.compose.material3.SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = lede != null,
                                    onClick = {
                                        val have = PiperVoices.all.firstOrNull { PiperVoices.isDownloaded(context, it) }
                                        if (lede == null && have != null) PiperVoices.select(context, have.id) else if (lede == null) dialog = "lede"
                                    },
                                    shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(0, 2),
                                ) { Text("Lede voice") }
                                SegmentedButton(
                                    selected = lede == null,
                                    onClick = { PiperVoices.select(context, null) },
                                    shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(1, 2),
                                ) { Text("Phone's engine") }
                            }
                        }
                        SettingItem(
                            title = "Lede voice",
                            desc = lede?.let { "${it.name} · ${it.line}" } ?: "Natural voices that work offline: studio voices in six languages, quick narrators, Lede voices",
                            icon = Icons.Outlined.RecordVoiceOver,
                            onClick = { dialog = "lede" },
                        ) {}
                        SettingItem( // Lede (owner, 5 Dec)
                            title = "Downloaded voices",
                            desc = "See how much space each takes, and delete them",
                            icon = Icons.Outlined.DeleteOutline,
                            onClick = { dialog = "downloaded" },
                        ) {}
                    }
                    Spacer(Modifier.height(20.dp))
                }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = if (lede == null) "Phone's engine" else "Other languages")
                    SettingGroup {
                        SettingItem(
                            title = "Engine",
                            desc = if (lede == null) engineName else "$engineName reads articles that aren't in English",
                            icon = Icons.Outlined.Memory,
                            onClick = { dialog = "engine" },
                        ) {}
                        if (lede == null) {
                            SettingItem(title = "Language", desc = languageName(tts.language), icon = Icons.Outlined.Language, onClick = { dialog = "language" }) {}
                            SettingItem(
                                title = "Voice",
                                desc = if (tts.language == null) "Choose a language first" else voiceLabel(voices, tts.voiceName),
                                icon = Icons.Outlined.Mic,
                                enabled = tts.language != null,
                                onClick = { dialog = "voice" },
                            ) {}
                        }
                        SettingItem(
                            title = if (lede == null) "Second language" else "Your other language",
                            desc = tts.secondLanguage?.let { "${languageName(it)}: articles in it use its own voice" } ?: if (lede == null) "Off" else "Off: each article's language is worked out",
                            icon = Icons.Outlined.Translate,
                            onClick = { dialog = "second" },
                        ) {}
                        if (tts.secondLanguage != null) SettingItem(
                            title = "Its voice",
                            desc = voiceLabel(secondVoices, tts.secondVoiceName),
                            icon = Icons.Outlined.Mic,
                            onClick = { dialog = "second_voice" },
                        ) {}
                    }
                    Spacer(Modifier.height(20.dp))
                }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Sound")
                    SettingGroup {
                        Column(Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                            LookSlider(
                                icon = Icons.Outlined.Speed, label = "Speed", value = speed, range = 0.8f..2f, steps = 5,
                                format = { TextToSpeechManager.speedLabel(it) },
                                onChange = { tts.setSpeed(it) },
                            )
                            if (lede == null) LookSlider(
                                icon = Icons.Outlined.GraphicEq, label = "Pitch", value = pitch, range = 0.5f..2f, steps = 14,
                                format = { "%.1f".format(it) },
                                onChange = { tts.setPitch(it) },
                            )
                            androidx.compose.foundation.layout.Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                me.ash.reader.brief.ui.FilledTonalButton(onClick = { tts.readPlainText(sample, title = "Read aloud test") }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.PlayArrow, null)
                                    Spacer(Modifier.padding(3.dp))
                                    Text("Test", maxLines = 1)
                                }
                                androidx.compose.material3.OutlinedButton(onClick = { dialog = "sleep" }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.Bedtime, null)
                                    Spacer(Modifier.padding(3.dp))
                                    Text(
                                        sleepAt?.let { "Stops " + android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date(it)) } ?: "Sleep timer",
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
                item { // Lede: pronunciation rules and the equalizer, for every voice
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Fine-tuning")
                    SettingGroup {
                        SettingItem(
                            title = "Pronunciation",
                            desc = when (val n = Pronunciation.rules.size) { 0 -> "Teach the voices how to say names and words"; 1 -> "1 word"; else -> "$n words" },
                            icon = Icons.Outlined.RecordVoiceOver,
                            onClick = { dialog = "pronunciation" },
                        ) {}
                        SettingItem(
                            title = "Equalizer",
                            desc = if (VoiceEq.enabled) VoiceEq.preset.label else "Off",
                            icon = Icons.Outlined.GraphicEq,
                            onClick = { dialog = "eq" },
                        ) {}
                    }
                    Spacer(Modifier.height(20.dp))
                }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Not working?")
                    SettingGroup {
                        SettingItem(
                            title = "Phone's speech settings",
                            desc = "No sound, or a language is missing? Install voices for the engine here",
                            icon = Icons.Outlined.Settings,
                            onClick = {
                                runCatching { context.startActivity(android.content.Intent("com.android.settings.TTS_SETTINGS").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                    .onFailure {
                                        runCatching { context.startActivity(android.content.Intent(android.speech.tts.TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                    }
                            },
                        ) {}
                    }
                }
                item {
                    Spacer(Modifier.height(24.dp))
                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        },
    )

    if (dialog == "pronunciation") PronunciationSheet(onTry = { tts.readPlainText(it, title = "Pronunciation") }) { dialog = null }
    if (dialog == "eq") VoiceEqSheet(onTry = { tts.readPlainText(sample, title = "Read aloud test") }) { dialog = null }
    if (dialog == "downloaded") DownloadedVoicesSheet { dialog = null }
    if (dialog == "lede") LedeVoicesSheet(onTry = { tts.readPlainText(sample, title = "Read aloud test") }) { dialog = null }
    RadioDialog(
        visible = dialog == "engine",
        title = "Engine",
        options = (listOf<Pair<String?, String>>(null to "Phone default") + engines).map { (pkg, name) ->
            RadioDialogOption(text = name, selected = tts.engine == pkg) { tts.setEngine(pkg); ready = false; refresh++ }
        },
    ) { dialog = null }
    fun languageOptions(current: String?, first: RadioDialogOption, allKey: String, set: (String) -> Unit) =
        listOf(first) +
            me.ash.reader.brief.ai.LedeLanguages.shortFirst(languages.filter { me.ash.reader.brief.ai.LedeLanguages.isShort(it.toLanguageTag()) }) { it.toLanguageTag() }
                .map { l -> RadioDialogOption(text = l.displayName, selected = current == l.toLanguageTag()) { set(l.toLanguageTag()); refresh++ } } +
            listOfNotNull(
                current?.takeIf { !me.ash.reader.brief.ai.LedeLanguages.isShort(it) }?.let { RadioDialogOption(text = Locale.forLanguageTag(it).displayName, selected = true) {} },
                RadioDialogOption(text = "All languages…", desc = "Every language your engine has") { dialog = allKey },
            )
    RadioDialog(
        visible = dialog == "language",
        title = "Language",
        options = languageOptions(
            tts.language,
            RadioDialogOption(text = "From each article", selected = tts.language == null, desc = "Works out each article's language") { tts.setLanguage(null); refresh++ },
            "language_all",
        ) { tts.setLanguage(it) },
    ) { if (dialog == "language") dialog = null }
    RadioDialog(
        visible = dialog == "second",
        title = "Second language",
        description = "Articles found to be in this language are read with its own voice",
        options = languageOptions(
            tts.secondLanguage,
            RadioDialogOption(text = "Off", selected = tts.secondLanguage == null) { tts.setSecondLanguage(null); refresh++ },
            "second_all",
        ) { tts.setSecondLanguage(it) },
    ) { if (dialog == "second") dialog = null }
    RadioDialog(
        visible = dialog == "language_all" || dialog == "second_all",
        title = "All languages",
        options = languages.map { l ->
            val tag = l.toLanguageTag()
            val isSecond = dialog == "second_all"
            RadioDialogOption(text = l.displayName, selected = (if (isSecond) tts.secondLanguage else tts.language) == tag) {
                if (isSecond) tts.setSecondLanguage(tag) else tts.setLanguage(tag); refresh++
            }
        },
    ) { if (dialog == "language_all" || dialog == "second_all") dialog = null }
    RadioDialog(
        visible = dialog == "voice" || dialog == "second_voice",
        title = languageName(if (dialog == "second_voice") tts.secondLanguage else tts.language) + " voices",
        description = "Voices from $engineName. Tap one to hear it.",
        options = run {
            val second = dialog == "second_voice"
            val list = if (second) secondVoices else voices
            val current = if (second) tts.secondVoiceName else tts.voiceName
            val set: (String?) -> Unit = {
                if (second) tts.setSecondVoice(it) else tts.setVoice(it); refresh++
                if (lede == null && !second) tts.readPlainText(sample, title = "Read aloud test") // Lede: hear it straight away
            }
            listOf(RadioDialogOption(text = "Default", selected = current == null, desc = "The engine's usual voice for the language") { set(null) }) +
                list.mapIndexed { i, v -> RadioDialogOption(text = voiceName(i), selected = current == v.name, desc = voiceDesc(v)) { set(v.name) } }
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

/**
 * Lede: a person's name for each of the engine's voices (which have only codes): one per letter,
 * then the letter list again with a number.
 */
private val voiceNames = listOf(
    "Ava", "Ben", "Cleo", "Dev", "Esme", "Finn", "Gwen", "Hugo", "Isla", "Jai", "Kira", "Luca", "Maya",
    "Nico", "Opal", "Pierre", "Quinn", "Rosa", "Sami", "Tara", "Uma", "Vik", "Wren", "Xavi", "Yara", "Zane",
)
private fun voiceName(i: Int): String = voiceNames[i % voiceNames.size] + if (i >= voiceNames.size) " ${i / voiceNames.size + 1}" else ""


/** What can be told about an engine voice in plain words: offline or not, and its quality. */
private fun voiceDesc(v: android.speech.tts.Voice): String {
    val where = if (v.isNetworkConnectionRequired) "Needs internet" else "Works offline"
    val quality = when {
        v.quality >= android.speech.tts.Voice.QUALITY_VERY_HIGH -> "very high quality"
        v.quality >= android.speech.tts.Voice.QUALITY_HIGH -> "high quality"
        v.quality >= android.speech.tts.Voice.QUALITY_NORMAL -> "normal quality"
        else -> "basic quality"
    }
    val region = v.locale.displayCountry.takeIf { it.isNotBlank() }
    return listOfNotNull(where, quality, region).joinToString(" · ")
}
