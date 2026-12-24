package me.ash.reader.brief.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.domain.model.general.Version
import me.ash.reader.infrastructure.preference.LocalNewVersionNumber
import me.ash.reader.ui.ext.getCurrentVersion
import me.ash.reader.ui.ext.isGitHub
import me.ash.reader.brief.brand.LedeOrange
import me.ash.reader.brief.tour.WhatsNew
import me.ash.reader.brief.update.UpdateTray

/**
 * Lede (owner, 21 Dec, footer board: V2 + V3 + V4 + V7): the Settings home ends with Lede's own card instead of a
 * lone Help & info row. The app icon, the version and a status dot (green: up to date; orange: an update is ready),
 * then What's new and Help. When an update is ready the main button becomes Update (the same notes and download as
 * the Feeds page's update card) and Help moves to a chevron. The card follows the design like the tiles above it.
 */
@Composable
fun SettingsFooter(onHelp: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val expressive = !paper && BriefStyle.design == DesignStyle.Expressive
    val glass = BriefStyle.glass && !paper
    val current = remember { context.getCurrentVersion() }
    val newVersion = LocalNewVersionNumber.current
    val ready = isGitHub && newVersion > current
    var tray by remember { mutableStateOf(false) }

    val (glassFill, glassBorder) = lookCardFill()
    val fill = when {
        paper -> scheme.surface
        glass -> glassFill
        expressive -> scheme.surfaceContainerHigh
        else -> Color.Transparent
    }
    val border = when {
        paper -> BorderStroke(1.5.dp, scheme.onSurface)
        glass -> glassBorder
        expressive -> null
        else -> BorderStroke(1.dp, scheme.outlineVariant)
    }
    val shape = RoundedCornerShape(if (paper) 2.dp else if (expressive || glass) 24.dp else 12.dp)
    val help = { LedeHaptics.tap(); onHelp() }

    Surface(onClick = help, color = fill, border = border, shape = shape, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            // V2: the app icon (ink on E-ink).
            if (paper) Image(
                painterResource(R.drawable.ic_launcher_monochrome), contentDescription = null,
                colorFilter = ColorFilter.tint(scheme.onSurface),
                modifier = Modifier.size(40.dp),
            ) else Image(
                painterResource(R.drawable.ic_launcher_pure), contentDescription = null,
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Lede $current", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                // V3: the status dot.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val dot = when {
                        paper -> scheme.onSurface
                        ready -> LedeOrange
                        else -> Color(0xFF2E9E4F)
                    }
                    Box(Modifier.size(7.dp).clip(CircleShape).background(dot))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (ready) "$newVersion is ready" else "Up to date",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (paper) scheme.onSurface else if (ready) LedeOrange else scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            val mainLabel = if (ready) "Update" else "Help"
            val main: () -> Unit = if (ready) ({ LedeHaptics.tap(); tray = true }) else help
            // V4: What's new as a quiet text button (V7: not while an update is waiting; its notes are in Update).
            if (!ready) TextButton(onClick = { LedeHaptics.tap(); WhatsNew.open() }, shape = ledeButtonShape()) {
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_what_s_new), maxLines = 1)
            }
            when {
                paper -> OutlinedButton(onClick = main, shape = RoundedCornerShape(2.dp), border = BorderStroke(1.5.dp, scheme.onSurface)) {
                    Text(mainLabel.uppercase(), color = scheme.onSurface, maxLines = 1)
                }
                expressive && !glass -> Button(onClick = main, shape = ledeButtonShape()) { Text(mainLabel, maxLines = 1) }
                glass -> FilledTonalButton(onClick = main, shape = ledeButtonShape()) { Text(mainLabel, maxLines = 1) }
                else -> OutlinedButton(onClick = main, shape = ledeButtonShape()) { Text(mainLabel, maxLines = 1) }
            }
            // V7: with an update waiting, Help moves to a chevron.
            if (ready) IconButton(onClick = help) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Help & info", tint = scheme.onSurfaceVariant)
            } else Spacer(Modifier.width(6.dp))
        }
    }
    if (tray) UpdateTray(newVersion.toString()) { tray = false }
}
