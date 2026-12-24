package me.ash.reader.brief.ui.style

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import me.ash.reader.brief.ui.LedeSettingsPage
import me.ash.reader.brief.ui.glass.GlassPreview

/** Lede: Color & style → Glass, as a page of its own (the switch, presets, fine-tuning, where it shows). */
@Composable
fun GlassPage(onBack: () -> Unit) {
    @Suppress("DEPRECATION")
    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            LedeSettingsPage(gap = 6.dp) { // Brief You (Lede, 6 Dec evening): fills the page
                item { DisplayText(text = stringResource(R.string.glass_effect), desc = "") }
                // Lede (owner, 12 Dec): E-ink has no glass, so the page only says so (the glass settings are kept for the other looks).
                if (BriefStyle.paper) item {
                    Text(
                        "Glass is off in E-ink. Pick Classic or Expressive in Color & style to use it.",
                        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                }
                // Lede (owner, 6 Dec evening): the big preview stays pinned at the top while the settings scroll.
                if (!BriefStyle.paper) stickyHeader {
                    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
                        GlassPreview(Modifier.padding(horizontal = 24.dp).fillMaxWidth())
                        Spacer(Modifier.height(16.dp))
                    }
                }
                if (!BriefStyle.paper) item { StyleOptionsSections() }
                item {
                    Spacer(Modifier.height(24.dp))
                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        },
    )
}
