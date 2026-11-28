package me.ash.reader.brief.readaloud

import androidx.compose.foundation.clickable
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
 * Lede: Settings → Read aloud → Lede voices. "Phone's speech engine" or one of the Piper voices;
 * a voice is downloaded the first time it is picked. [onTry] plays the English sample.
 */
@Composable
fun PiperVoicesSection(onTry: () -> Unit) {
    val context = LocalContext.current
    PiperVoices.init(context)
    var tick by remember { mutableIntStateOf(0) } // re-reads what is on disk after a download or delete
    if (tick < 0) return // reading tick redraws the list after a download or delete
    val selected = PiperVoices.selected
    val toast: (String) -> Unit = { android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_SHORT).show() }

    me.ash.reader.brief.ui.SettingGroup {
        Row(
            Modifier.fillMaxWidth().clickable { PiperVoices.select(context, null) }.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = selected == null, onClick = { PiperVoices.select(context, null) })
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Phone's speech engine", style = MaterialTheme.typography.titleMedium)
                Text("Any language your phone can speak (the settings below)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        PiperVoices.all.forEach { v ->
            val downloaded = PiperVoices.isDownloaded(context, v)
            val progress = PiperVoices.progress[v.id]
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
            Row(
                Modifier.fillMaxWidth().clickable { pick() }.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selected == v.id, enabled = downloaded, onClick = { pick() })
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("${v.name} · ${v.accent}", style = MaterialTheme.typography.titleMedium)
                    Text(v.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        (if (downloaded) "On this phone" else "${v.sizeMb} MB to download") + " · " + v.license,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                when {
                    progress != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(progress = { progress }, modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                        IconButton(onClick = { PiperVoices.cancel(v); tick++ }) { Icon(Icons.Outlined.Close, contentDescription = "Stop download") }
                    }
                    downloaded -> Row {
                        if (selected == v.id) IconButton(onClick = onTry) { Icon(Icons.Outlined.PlayArrow, contentDescription = "Try ${v.name}") }
                        IconButton(onClick = { PiperVoices.delete(context, v); if (selected == v.id) PiperVoices.select(context, null); tick++ }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove ${v.name}")
                        }
                    }
                    else -> IconButton(onClick = { pick() }) { Icon(Icons.Outlined.Download, contentDescription = "Download ${v.name}") }
                }
            }
        }
    }
    Text(
        "Lede voices are natural Piper voices that run on your phone, offline once downloaded. They speak English only; for other languages, choose the phone's speech engine. Speed works for both; pitch is for the phone's engine.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
    )
}
