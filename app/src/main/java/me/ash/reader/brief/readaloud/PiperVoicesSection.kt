package me.ash.reader.brief.readaloud

import android.content.Context
import android.media.MediaPlayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import java.util.Locale
import me.ash.reader.brief.motion.SheetDepth
import me.ash.reader.brief.ui.BriefCircularProgress
import me.ash.reader.brief.ui.BriefLinearProgress
import me.ash.reader.brief.ui.FilledTonalButton
import me.ash.reader.brief.ui.Group
import me.ash.reader.brief.ui.JoinedChoices
import me.ash.reader.brief.ui.JoinedLabel
import me.ash.reader.brief.ui.SheetTitle

/** Lede: plays a voice's short sample from the app (nothing is downloaded to hear it). */
object VoiceSample {
    var playing by mutableStateOf<String?>(null)
        private set
    private var player: MediaPlayer? = null

    fun toggle(context: Context, v: PiperVoices.Voice) {
        if (playing == v.id) return stop()
        stop()
        val asset = PiperVoices.sampleAsset(context, v) ?: return
        runCatching {
            val fd = context.assets.openFd(asset)
            player = MediaPlayer().apply {
                setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                fd.close()
                // Lede (audit, 25 Dec): inside this block a bare stop() is the player's own, which left the button on
                // "Stop" after the sample had ended (seen on the emulator). The sample's stop() puts it back.
                setOnCompletionListener { this@VoiceSample.stop() }
                setOnErrorListener { _, _, _ -> this@VoiceSample.stop(); true }
                prepare()
                start()
            }
            playing = v.id
        }.onFailure { stop() }
    }

    fun stop() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        playing = null
    }
}

/**
 * Lede: Settings → Read aloud → Lede voice, as a sheet (after AstraRead's voice packs): Studio voices
 * (Kokoro, the most natural, several languages), Quick narrators (Kitten, small and fast) and Lede
 * voices (Piper, one download each). Every voice has a person's name, its accent and voice, a line
 * about how it sounds and a play button for its sample, so it can be heard before anything is
 * downloaded. [onTry] reads a test sentence with the picked voice.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedeVoicesSheet(onTry: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    PiperVoices.init(context)
    var tick by remember { mutableIntStateOf(0) } // re-reads what is on disk after a download or delete
    val selected = PiperVoices.selected
    val toast: (String) -> Unit = { me.ash.reader.brief.motion.ledeToast(context, it) }
    val scheme = MaterialTheme.colorScheme
    DisposableEffect(Unit) { onDispose { VoiceSample.stop() } }
    val tabs = listOf("Natural", "Light", "Classic") // Lede (owner, 6 Dec): what each pack is for (was Studio / Quick / Lede)
    var tab by rememberSaveable {
        mutableStateOf(when (PiperVoices.all.firstOrNull { it.id == selected }?.engine) {
            PiperVoices.Engine.Kitten -> 1; PiperVoices.Engine.Piper -> 2; else -> 0
        })
    }
    SheetDepth.Track() // Lede (8 Dec motion batch): the page steps back
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = me.ash.reader.brief.ui.rememberFullSheetState()) {
        Column(
            Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            SheetTitle("Lede's voices", "Voices that run on your phone and work offline once downloaded. Tap ▶ to hear one, tap a name to choose it.")
            if (tick < 0) return@Column // reading tick redraws the list after a download or delete
            JoinedChoices(count = tabs.size, selected = tab, onPick = { tab = it; VoiceSample.stop() }) { i, on ->
                JoinedLabel(tabs[i], on)
            }
            Text(
                when (tab) { 0 -> "Most lifelike, in eight languages: download one voice or all of them"; 1 -> "Small and fast: one light pack, English"; else -> "Downloaded one voice at a time" },
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp),
            )
            Spacer(Modifier.height(10.dp))

            @Composable
            fun VoiceRows(list: List<PiperVoices.Voice>, packReady: Boolean) {
                Column(verticalArrangement = Arrangement.spacedBy(Group.Gap)) {
                    list.forEachIndexed { i, v ->
                        val downloaded = PiperVoices.isDownloaded(context, v)
                        val progress = PiperVoices.progressOf(v)
                        val on = selected == v.id
                        val pick: () -> Unit = {
                            when {
                                downloaded -> { PiperVoices.select(context, v.id); tick++ }
                                v.engine == PiperVoices.Engine.Kitten -> toast("Download the narrators above first")
                                progress == null -> {
                                    toast("Downloading ${v.name} (about ${PiperVoices.downloadMb(context, v)})…")
                                    PiperVoices.download(context, v) { ok ->
                                        tick++
                                        if (ok) { PiperVoices.select(context, v.id); toast("${v.name} is ready") } else toast("Couldn't download ${v.name}")
                                    }
                                }
                            }
                        }
                        Surface(
                            shape = me.ash.reader.brief.ui.groupShape(i, list.size),
                            color = if (on) scheme.primaryContainer else scheme.surfaceContainerHigh,
                            contentColor = if (on) scheme.onPrimaryContainer else scheme.onSurface,
                            onClick = pick,
                        ) {
                            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                val playingThis = VoiceSample.playing == v.id
                                IconButton(onClick = { VoiceSample.toggle(context, v) }, enabled = PiperVoices.sampleAsset(context, v) != null) {
                                    Icon(if (playingThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = if (playingThis) "Stop" else "Hear ${v.name}")
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(v.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        v.line,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (on) scheme.onPrimaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant,
                                    )
                                }
                                when {
                                    on -> Icon(Icons.Outlined.Check, contentDescription = "In use", modifier = Modifier.padding(end = 12.dp))
                                    v.engine == PiperVoices.Engine.Kitten -> if (packReady) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_use), style = MaterialTheme.typography.labelLarge, color = scheme.primary, modifier = Modifier.padding(end = 12.dp))
                                    progress != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                                        BriefCircularProgress(progress = { progress }, modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                                        IconButton(onClick = { PiperVoices.cancel(v); tick++ }) { Icon(Icons.Outlined.Close, contentDescription = "Stop download") }
                                    }
                                    downloaded -> IconButton(onClick = { PiperVoices.delete(context, v); if (on) PiperVoices.select(context, null); tick++ }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove ${v.name}")
                                    }
                                    else -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 10.dp)) {
                                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(PiperVoices.downloadMb(context, v), style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            @Composable
            fun PackCard(pack: PiperVoices.Pack) {
                val ready = PiperVoices.isPackDownloaded(context, pack.id)
                val progress = PiperVoices.progress[pack.id]
                Surface(shape = me.ash.reader.brief.ui.groupShape(0, 1), color = scheme.surfaceContainer) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(pack.title, style = MaterialTheme.typography.titleMedium)
                        Text(pack.desc, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            when {
                                progress != null -> {
                                    BriefLinearProgress(progress = { progress }, modifier = Modifier.weight(1f))
                                    Text(" ${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                                    TextButton(onClick = { PiperVoices.cancelPack(pack.id); tick++ }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_stop)) }
                                }
                                ready -> {
                                    Text("Downloaded · ${pack.sizeMb} MB", style = MaterialTheme.typography.labelLarge, color = scheme.primary, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { PiperVoices.deletePack(context, pack.id); tick++ }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_remove)) }
                                }
                                else -> {
                                    Text("About ${pack.sizeMb} MB, best on Wi-Fi", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                    FilledTonalButton(onClick = {
                                        PiperVoices.downloadPack(context, pack.id) { ok -> tick++; toast(if (ok) "${pack.title} are ready" else "Couldn't download ${pack.title}") }
                                    }) {
                                        Icon(Icons.Outlined.Download, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_download))
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            // Lede (owner, 5 Dec): Studio voices one at a time, or all of them.
            @Composable
            fun StudioCard(pack: PiperVoices.Pack) {
                val all = PiperVoices.isPackDownloaded(context, pack.id)
                val core = PiperVoices.isStudioCoreReady(context)
                val progress = PiperVoices.progress[pack.id]
                val mine = PiperVoices.studioVoices(context).size
                Surface(shape = me.ash.reader.brief.ui.groupShape(0, 1), color = scheme.surfaceContainer) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(pack.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "The most natural voices, in six languages. Download only the ones you want: the first takes about ${PiperVoices.studioCoreMb + 1} MB (a shared part all of them use), each one after that about 0.5 MB. Best on newer phones.",
                            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            when {
                                progress != null -> {
                                    BriefLinearProgress(progress = { progress }, modifier = Modifier.weight(1f))
                                    Text(" ${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                                    TextButton(onClick = { PiperVoices.cancelPack(pack.id); tick++ }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_stop)) }
                                }
                                all -> {
                                    Text("All downloaded · ${pack.sizeMb} MB", style = MaterialTheme.typography.labelLarge, color = scheme.primary, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { PiperVoices.deletePack(context, pack.id); tick++ }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_remove_all)) }
                                }
                                else -> {
                                    Text(
                                        if (core) "$mine downloaded" else "Tap a voice's size to get it",
                                        style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f),
                                    )
                                    if (core) TextButton(onClick = { PiperVoices.deletePack(context, pack.id); tick++ }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_remove)) }
                                    TextButton(onClick = {
                                        PiperVoices.downloadPack(context, pack.id) { ok -> tick++; toast(if (ok) "${pack.title} are ready" else "Couldn't download ${pack.title}") }
                                    }) { Text("Get all · ${pack.sizeMb} MB") }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            @Composable
            fun Heading(text: String) {
                Text(text, style = MaterialTheme.typography.labelLarge, color = scheme.primary, modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 8.dp))
            }

            when (tab) {
                0 -> {
                    val pack = PiperVoices.pack(PiperVoices.KOKORO)!!
                    StudioCard(pack)
                    val ready = PiperVoices.isPackDownloaded(context, pack.id)
                    PiperVoices.kokoroVoices.groupBy { it.accent }.forEach { (accent, list) ->
                        Heading(accent)
                        VoiceRows(list, ready)
                        Spacer(Modifier.height(8.dp))
                    }
                }
                1 -> {
                    val pack = PiperVoices.pack(PiperVoices.KITTEN)!!
                    PackCard(pack)
                    VoiceRows(PiperVoices.kittenVoices, PiperVoices.isPackDownloaded(context, pack.id))
                }
                else -> {
                    Text(
                        "One download per voice, English only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
                    )
                    VoiceRows(PiperVoices.piperVoices, true)
                }
            }
            if (PiperVoices.active(context) != null) {
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(onClick = onTry, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_try_the_voice_in_use))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Voice credits: Kokoro-82M (Apache-2.0); Kitten TTS (Apache-2.0); Piper: " +
                    PiperVoices.piperVoices.joinToString("; ") { "${it.name}: ${it.license}" },
                style = MaterialTheme.typography.labelSmall,
                color = scheme.outline,
            )
        }
    }
}


/** Lede (owner, 5 Dec): Settings → Read aloud → Downloaded voices: each with its size, to delete. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadedVoicesSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val list = remember(tick) { PiperVoices.downloaded(context) }
    val scheme = MaterialTheme.colorScheme
    fun mb(b: Long) = if (b >= 10_000_000) "${b / 1_000_000} MB" else String.format(Locale.US, "%.1f MB", b / 1_000_000.0)
    SheetDepth.Track() // Lede (8 Dec motion batch): the page steps back
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp).verticalScroll(rememberScrollState())) {
            SheetTitle(
                "Downloaded voices",
                if (list.isEmpty()) "No voices downloaded." else "${mb(list.sumOf { it.bytes })} in all. Delete what you don't use; you can download it again later.",
            )
            Column(verticalArrangement = Arrangement.spacedBy(Group.Gap)) {
                list.forEachIndexed { i, d ->
                    Surface(shape = me.ash.reader.brief.ui.groupShape(i, list.size), color = scheme.surfaceContainerHigh) {
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(d.title, style = MaterialTheme.typography.titleMedium)
                                Text("${mb(d.bytes)} · ${d.line}", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 2)
                            }
                            IconButton(onClick = { d.remove(context); tick++ }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${d.title}")
                            }
                        }
                    }
                }
            }
        }
    }
}
