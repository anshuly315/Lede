package me.ash.reader.brief.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import me.ash.reader.BuildConfig
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.ui.ext.openURL
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.page.settings.SettingItem

/**
 * Lede (owner, 11 Dec): updates through Obtainium. The owner chose to keep Lede's source private and
 * publish builds as releases inside the private repository, so Obtainium reads them with the
 * owner's own GitHub token (Obtainium → Settings → GitHub → "GitHub access token"; it sends the
 * token with every GitHub request, asset downloads included). The row adds Lede to Obtainium with
 * its obtainium://add link, which opens Obtainium's Add app page with the address filled in.
 */
object Obtainium {
    const val PACKAGE = "dev.imranr.obtainium"
    const val REPO = "https://github.com/anshuly315/Lede"
    private const val GET = "https://github.com/ImranR98/Obtainium/releases/latest"
    /** GitHub's page for a new fine-grained token (pick only anshuly315/Lede, Contents: read-only). */
    const val NEW_TOKEN = "https://github.com/settings/personal-access-tokens/new"

    val nightly: Boolean get() = BuildConfig.APPLICATION_ID.endsWith(".nightly")

    fun installed(context: Context): Boolean =
        runCatching { context.packageManager.getPackageInfo(PACKAGE, 0); true }.getOrDefault(false)

    /** Opens Obtainium's Add app page for Lede, or Obtainium's download page when it isn't installed. */
    fun add(context: Context) {
        if (!installed(context)) {
            context.openURL(GET, OpenLinkPreference.AutoPreferCustomTabs)
            return
        }
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("obtainium://add/$REPO"))
                    .setPackage(PACKAGE)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure { context.showToast("Obtainium could not be opened") }
    }
}

/** The row in Help & info → Updates; opens the three steps. */
@Composable
fun ObtainiumSetting() {
    val context = LocalContext.current
    var sheet by remember { mutableStateOf(false) }
    SettingItem(
        title = "Update with Obtainium",
        desc = if (Obtainium.installed(context)) "Obtainium checks GitHub and installs new versions for you"
        else "Get Obtainium, then let it keep Lede up to date",
        icon = Icons.Outlined.Download,
        onClick = { sheet = true },
    ) {}
    if (sheet) ObtainiumSheet { sheet = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ObtainiumSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val state = me.ash.reader.brief.ui.rememberFullSheetState()
    val installed = remember { Obtainium.installed(context) }
    me.ash.reader.brief.motion.SheetDepth.Track()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            me.ash.reader.brief.ui.SheetTitle(
                "Update with Obtainium",
                "Lede's code is private, so Obtainium needs your GitHub token to see its releases. You do this once.",
            )
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (!installed) Step(0, "Install Obtainium", "From its GitHub page. Then come back here.", "Get Obtainium") {
                    Obtainium.add(context)
                }
                Step(1, "Make a GitHub token",
                    "Fine-grained token · Repository access: only anshuly315/Lede · Permissions: Contents, read-only. Copy it when GitHub shows it.",
                    "Make a token") {
                    context.openURL(Obtainium.NEW_TOKEN, OpenLinkPreference.AutoPreferCustomTabs)
                }
                Step(2, "Give it to Obtainium",
                    "In Obtainium: Settings → GitHub → GitHub access token. Paste it there.",
                    null) {}
                Step(3, "Add Lede",
                    "Opens Obtainium with Lede's address filled in. Tap Add." +
                        if (Obtainium.nightly) " This is Lede Nightly: switch on Include prereleases first." else "",
                    "Add Lede to Obtainium") {
                    Obtainium.add(context)
                }
                Text(
                    "Lede's own update check (above) can stay on or be turned off; Obtainium works either way.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Step(n: Int, title: String, body: String, button: String?, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.Top) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(28.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(if (n == 0) "•" else "$n", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.fillMaxWidth()) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (button != null) FilledTonalButton(onClick = onClick, modifier = Modifier.padding(top = 6.dp)) { Text(button) }
        }
    }
}
