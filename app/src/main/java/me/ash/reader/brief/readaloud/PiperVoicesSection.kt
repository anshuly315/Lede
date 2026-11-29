package me.ash.reader.brief.readaloud

import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Lede: Settings → Read aloud → Lede voice, as a sheet: each Piper voice with its accent and a short
 * description; a voice is downloaded the first time it is picked. [onTry] plays the sample.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun LedeVoicesSheet(onTry: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    PiperVoices.init(context)
    var tick by remember { mutableIntStateOf(0) } // re-reads what is on disk after a download or delete
    val selected = PiperVoices.selected
    val toast: (String) -> Unit = { android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_SHORT).show() }
    val scheme = MaterialTheme.colorScheme
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss, sheetState = me.ash.reader.brief.ui.rememberFullSheetState()) {
        Column(
            Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            me.ash.reader.brief.ui.SheetTitle("Lede voice", "Natural voices that run on your phone, offline once downloaded. They speak English only.")
            if (tick < 0) return@Column // reading tick redraws the list after a download or delete
            Column(verticalArrangement = Arrangement.spacedBy(me.ash.reader.brief.ui.Group.Gap)) {
                PiperVoices.all.forEachIndexed { i, v ->
                    val downloaded = PiperVoices.isDownloaded(context, v)
                    val progress = PiperVoices.progress[v.id]
                    val on = selected == v.id
                    val pick = {
                        if (downloaded) {
                            PiperVoices.select(context, v.id)
                        } else if (progress == null) {
                            toast("Downloading ${v.name} (about ${v.sizeMb} MB)…")
                            PiperVoices.download(context, v) { ok ->
                                tick++
                                if (ok) { PiperVoices.select(context, v.id); toast("${v.name} is ready") } else toast("Couldn't download ${v.name}")
                            }
                        }
                    }
                    Surface(
                        shape = me.ash.reader.brief.ui.groupShape(i, PiperVoices.all.size),
                        color = if (on) scheme.primaryContainer else scheme.surfaceContainerHigh,
                        contentColor = if (on) scheme.onPrimaryContainer else scheme.onSurface,
                        onClick = { pick() },
                    ) {
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(v.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${v.accent} · ${v.desc.replaceFirstChar { it.lowercase() }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (on) scheme.onPrimaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant,
                                )
                            }
                            when {
                                progress != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                                    me.ash.reader.brief.ui.BriefCircularProgress(progress = { progress }, modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                                    IconButton(onClick = { PiperVoices.cancel(v); tick++ }) { Icon(Icons.Outlined.Close, contentDescription = "Stop download") }
                                }
                                downloaded -> Row {
                                    if (on) IconButton(onClick = onTry) { Icon(Icons.Outlined.PlayArrow, contentDescription = "Try ${v.name}") }
                                    IconButton(onClick = { PiperVoices.delete(context, v); if (on) PiperVoices.select(context, null); tick++ }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove ${v.name}")
                                    }
                                }
                                else -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 10.dp)) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("${v.sizeMb} MB", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Voice credits: " + PiperVoices.all.joinToString("; ") { "${it.name}: ${it.license}" },
                style = MaterialTheme.typography.labelSmall,
                color = scheme.outline,
            )
        }
    }
}
