package me.ash.reader.brief.update

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import me.ash.reader.domain.model.general.Version
import me.ash.reader.infrastructure.preference.LocalNewVersionDownloadUrl
import me.ash.reader.infrastructure.preference.LocalNewVersionLog
import me.ash.reader.infrastructure.preference.LocalNewVersionSize
import me.ash.reader.ui.component.base.RYAsyncImage
import me.ash.reader.ui.ext.getCurrentVersion
import me.ash.reader.ui.ext.installLatestApk
import me.ash.reader.ui.ext.isGitHub
import me.ash.reader.brief.ui.openOrSay
import me.ash.reader.brief.backup.ledePrefs
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import me.ash.reader.brief.motion.SheetDepth
import me.ash.reader.brief.ui.BriefLinearProgress
import me.ash.reader.brief.ui.LedeDuration
import me.ash.reader.brief.ui.SheetTitle
import me.ash.reader.brief.ui.style.LedeMotion

/** Lede: which offered version the card was closed for (prefs `lede_update_card`). */
private object UpdateCardPrefs {
    private const val FILE = "lede_update_card"
    var dismissed by mutableStateOf<String?>(null)
        private set
    private var ready = false

    fun init(context: Context) {
        if (ready) return
        dismissed = context.applicationContext.ledePrefs(FILE).getString("dismissed", null)
        ready = true
    }

    fun dismiss(context: Context, version: String) {
        dismissed = version
        context.applicationContext.ledePrefs(FILE).edit { putString("dismissed", version) }
    }
}

/**
 * Lede (owner, 6 Dec; after GlassCast's UpdateBanner / UpdateTray, GPL-3.0): "Lede … is out · See what's
 * new" drops in at the top of Feeds when a newer release is out (GitHub build only, and only with Check for
 * updates on). Tap: the update's sheet. ✕ retires that version: the card won't come back for it on its own,
 * though Settings still offers it.
 */
@Composable
fun UpdateCard(newVersion: Version, current: Version, skip: Version) {
    val context = LocalContext.current
    UpdateCardPrefs.init(context)
    val name = newVersion.toString()
    val visible = isGitHub && UpdateCheck.onStart(context) && newVersion.whetherNeedUpdate(current, skip) && UpdateCardPrefs.dismissed != name
    var tray by remember { mutableStateOf(false) }
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(spring(dampingRatio = LedeMotion.bounce(0.7f), stiffness = 400f)) { -it } + fadeIn(tween(LedeDuration.Quick)), // Lede (polish 10): no bounce in Classic and E-ink
        exit = slideOutVertically(tween(LedeDuration.Quick)) { -it / 2 } + fadeOut(tween(LedeDuration.Quick)),
    ) {
        val shape = RoundedCornerShape(24.dp)
        Row(
            Modifier
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .shadow(10.dp, shape, clip = false)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable { tray = true }
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.SystemUpdate, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Lede $name is out", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_see_what_s_new), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            Box(Modifier.size(36.dp).clip(CircleShape).clickable { UpdateCardPrefs.dismiss(context, name) }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, contentDescription = "Not now", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
    }
    if (tray) UpdateTray(name) { tray = false }
}

/** A paragraph of the notes, or a picture in them. */
private sealed interface NoteBlock {
    data class Words(val text: String, val heading: Boolean) : NoteBlock
    data class Picture(val url: String) : NoteBlock
}

/** Markdown-ish release notes into paragraphs and pictures (`![…](…)` or `<img src="…">`). */
private fun noteBlocks(markdown: String): List<NoteBlock> {
    val picture = Regex("""!\[[^\]]*]\(([^)\s]+)[^)]*\)|<img[^>]*src="([^"]+)"[^>]*>""")
    val out = mutableListOf<NoteBlock>()
    markdown.lines().forEach { raw ->
        var rest = raw
        picture.findAll(raw).forEach { m ->
            val url = m.groupValues[1].ifBlank { m.groupValues[2] }
            if (url.isNotBlank()) out += NoteBlock.Picture(url)
            rest = rest.replace(m.value, "")
        }
        val line = rest.trim()
        if (line.isBlank()) return@forEach
        val heading = line.startsWith("#")
        val text = line.trimStart('#', ' ').replace(Regex("^[-*] "), "•  ").replace("**", "").replace("`", "")
        out += NoteBlock.Words(text, heading)
    }
    return out
}

/**
 * The update itself (after GlassCast's tray): what's new, with pictures from the notes, how big, and one
 * button that walks the whole way: Download (with its percent, in the background), then Install (Android
 * asks once to allow installs from Lede). The notes scroll; the status and the button stay underneath.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UpdateTray(version: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val localResources = LocalResources.current // Lede (audit, 24 Dec, Lint): text read this way follows a language or size change
    val notes = LocalNewVersionLog.current
    val size = LocalNewVersionSize.current
    val url = LocalNewVersionDownloadUrl.current
    val state by remember(context) { UpdateDownload.state(context) }.collectAsState(initial = UpdateDownload.State.Idle)
    val blocks = remember(notes) { noteBlocks(notes) }
    val uri = LocalUriHandler.current
    val releasePage = "${localResources.getString(me.ash.reader.R.string.releases_link)}/releases/latest"
    SheetDepth.Track() // Lede (8 Dec motion batch): the page steps back
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = me.ash.reader.brief.ui.rememberFullSheetState()) {
        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            SheetTitle("Lede $version", listOf(size.takeIf { it.isNotBlank() }, "you have ${context.getCurrentVersion()}").filterNotNull().joinToString(" · "))
            Column(
                Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (blocks.isEmpty()) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_no_notes_for_this_version), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                blocks.forEach { b ->
                    when (b) {
                        is NoteBlock.Words -> Text(
                            b.text,
                            style = if (b.heading) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                            fontWeight = if (b.heading) FontWeight.SemiBold else null,
                        )
                        is NoteBlock.Picture -> RYAsyncImage(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).clip(RoundedCornerShape(14.dp)),
                            data = b.url,
                            contentScale = ContentScale.Fit,
                        )
                    }
                }
            }
            Spacer(Modifier.padding(top = 12.dp))
            val downloading = state as? UpdateDownload.State.Downloading
            if (downloading != null) {
                Text(
                    downloading.percent?.let { "Downloading… $it%" } ?: "Downloading…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BriefLinearProgress(
                    progress = { (downloading.percent ?: 0) / 100f },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                )
            }
            Button(
                shape = me.ash.reader.brief.ui.ledeButtonShape(),
                enabled = downloading == null,
                onClick = {
                    when (state) {
                        UpdateDownload.State.Ready -> context.installLatestApk()
                        else -> if (url.isNotBlank()) UpdateDownload.start(context, url)
                        else context.openOrSay { uri.openUri(releasePage) }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            ) {
                Text(
                    when {
                        downloading != null -> "Downloading…"
                        state == UpdateDownload.State.Ready -> "Install"
                        else -> "Download and install"
                    }
                )
            }
            TextButton(
                onClick = { context.openOrSay { uri.openUri(releasePage) } },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_open_the_release_page)) }
        }
    }
}
