package me.ash.reader.brief.about

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.util.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.ext.getCurrentVersion
import me.ash.reader.ui.ext.openURL
import me.ash.reader.ui.theme.palette.onLight
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import me.ash.reader.brief.motion.SheetDepth
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.SheetTitle
import me.ash.reader.brief.ui.style.BriefStyle

/**
 * Lede (owner, 10 Dec): the Licences page, rebuilt after Smart RSS's (a Flutter app, so Flutter's
 * licence page: the app's card on top, then every package with its licence, each opening its full
 * text). Lede's version has three parts:
 *  1. Lede itself (GPL-3.0, text bundled) and where it comes from (Read You, Brief You).
 *  2. Things bundled with Lede that Gradle does not know about: fonts, icons, catalogues, motion,
 *     the voice engine. Their texts are in assets/licenses; add a row for every new file there.
 *  3. Every library, from AboutLibraries' build-time data, searchable and filterable by licence.
 * Before this, only part 3 was shown and the bundled licences were never reachable in the app.
 */
private data class Credit(val title: String, val by: String, val licence: String, val url: String?, val text: () -> String)

/** One open row: its title, a line under it and the licence text(s) to show. */
private data class Open(val title: String, val line: String, val url: String?, val text: String)

private fun Context.asset(name: String): String =
    runCatching { assets.open("licenses/$name").bufferedReader().use { it.readText() } }.getOrDefault("")

private const val OFL_FONTS =
    "Alegreya, Atkinson Hyperlegible, Google Sans Flex, IBM Plex Sans, Inter, Jost, Lato, Lexend, Literata, Lora, " +
        "Manrope, Merriweather, Newsreader, Noto Sans, Noto Serif, Nunito Sans, Old Standard, Playfair Display, PT Serif, " +
        "Source Serif 4, UnifrakturMaguntia and Vollkorn"

private fun origins(context: Context) = listOf(
    Credit("Read You", "Ashinch and contributors", "GPL-3.0", "https://github.com/ReadYouApp/ReadYou") { context.asset("Lede-GPL-3.0.txt") },
    Credit("Brief You", "Humorist2601, built on Read You", "GPL-3.0", "https://github.com/Humorist2601/BriefYou") { context.asset("Lede-GPL-3.0.txt") },
)

private fun bundled(context: Context) = listOf(
    Credit("Fonts", "$OFL_FONTS. From github.com/google/fonts", "OFL-1.1", "https://openfontlicense.org") {
        listOf("Literata-OFL.txt", "Merriweather-OFL.txt", "OldStandard-OFL.txt", "PlayfairDisplay-OFL.txt", "UnifrakturMaguntia-OFL.txt")
            .joinToString("\n\n") { context.asset(it) }
    },
    Credit("Roboto and Roboto Slab", "Google", "Apache-2.0", "https://github.com/googlefonts/roboto-3-classic") { context.asset("Roboto-Apache.txt") },
    Credit("Ubuntu font", "Canonical", "Ubuntu Font Licence 1.0", null) { context.asset("Ubuntu-UFL.txt") },
    Credit("Fluent Emoji", "Microsoft · the topic icons in Add feeds", "MIT", "https://github.com/microsoft/fluentui-emoji") { context.asset("FluentUIEmoji-MIT.txt") },
    Credit("Fluent UI System Icons", "Microsoft · the source buttons' icons", "MIT", "https://github.com/microsoft/fluentui-system-icons") { context.asset("FluentUISystemIcons-MIT.txt") },
    Credit("Simple Icons", "The YouTube, Reddit and Bluesky marks (the marks belong to their owners)", "CC0-1.0", "https://github.com/simple-icons/simple-icons") {
        "Simple Icons is released under CC0 1.0 Universal (public domain dedication). The brands shown remain the property of their owners."
    },
    Credit("Service logos", "Miniflux, CommaFeed, Fusion, Tiny Tiny RSS, FeedFerret", "Mixed", null) { context.asset("ServiceLogos.txt") },
    Credit("NewsBlur catalogue and interests", "Samuel Clay · popular feeds and first-run interests", "MIT", "https://github.com/samuelclay/NewsBlur") {
        context.asset("NewsBlur-catalogue-MIT.txt") + "\n\n" + context.asset("Interests-NewsBlur.txt")
    },
    Credit("Country feed lists", "Plenary · awesome-rss-feeds", "CC0-1.0", "https://github.com/plenaryapp/awesome-rss-feeds") {
        "awesome-rss-feeds is released under CC0 1.0 Universal (public domain dedication)."
    },
    Credit("Motion", "Timings and curves from iOS animation libraries, rewritten in Compose", "MIT", "https://github.com/roberthein/fantastic-ios-animation") { context.asset("MotionLibraries-MIT.txt") },
    Credit("Shimmer", "Facebook · the loading shimmer", "BSD", "https://github.com/facebookarchive/shimmer-android") { context.asset("Shimmer-BSD.txt") },
    Credit("sherpa-onnx", "k2-fsa · the read-aloud voice engine", "Apache-2.0", "https://github.com/k2-fsa/sherpa-onnx") { context.asset("Roboto-Apache.txt") },
    Credit("Readability", "Mozilla · finds the story on a saved page (version 0.6.0)", "Apache-2.0", "https://github.com/mozilla/readability") { context.asset("Roboto-Apache.txt") },
    Credit("eSpeak NG data", "Pronunciation data for the voices", "GPL-3.0", "https://github.com/espeak-ng/espeak-ng") { context.asset("Lede-GPL-3.0.txt") },
)

/** The short licence name shown on a chip: the SPDX id when there is one. */
private fun Library.licenceLabel(): String =
    licenses.joinToString(", ") { it.spdxId?.takeIf(String::isNotBlank) ?: it.name }.ifBlank { "Unknown" }

private fun Library.by(): String =
    organization?.name?.takeIf { it.isNotBlank() }
        ?: developers.mapNotNull { it.name?.takeIf(String::isNotBlank) }.joinToString(", ")

@Composable
fun LicensesPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val libs by produceState<Result<Libs>?>(null) {
        value = withContext(Dispatchers.IO) { runCatching { Libs.Builder().withContext(context).build() } }
    }
    val version = remember { runCatching { context.getCurrentVersion().toString() }.getOrDefault("") }
    var query by rememberSaveable { mutableStateOf("") }
    var licenceFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var open by remember { mutableStateOf<Open?>(null) }
    val origins = remember { origins(context) }
    val bundled = remember { bundled(context) }

    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            val libraries = libs?.getOrNull()?.libraries.orEmpty().sortedBy { it.name.lowercase() }
            // The licence chips: the commonest first, with how many libraries use each.
            val counts = remember(libraries) {
                libraries.groupingBy { it.licenceLabel() }.eachCount().entries.sortedByDescending { it.value }.map { it.key to it.value }
            }
            val shown = remember(libraries, query, licenceFilter) {
                libraries.filter { lib ->
                    (licenceFilter == null || lib.licenceLabel() == licenceFilter) &&
                        (query.isBlank() || lib.name.contains(query, true) || lib.uniqueId.contains(query, true) || lib.by().contains(query, true))
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = WindowInsets(0, 0, 0, 24).add(WindowInsets.navigationBars).asPaddingValues(),
            ) {
                item { DisplayText(text = stringResource(R.string.open_source_licenses), desc = "") }
                item {
                    LedeCard(version) {
                        open = Open("Lede", "GNU General Public License 3.0", "https://www.gnu.org/licenses/gpl-3.0.html", context.asset("Lede-GPL-3.0.txt"))
                    }
                }
                item { Section("Where Lede comes from") }
                itemsIndexed(origins, key = { _, c -> "o" + c.title }) { i, c ->
                    CreditRow(c.title, c.by, c.licence, me.ash.reader.brief.ui.groupShape(i, origins.size)) {
                        open = Open(c.title, c.by + " · " + c.licence, c.url, c.text())
                    }
                }
                item { Section("Bundled with Lede") }
                itemsIndexed(bundled, key = { _, c -> "b" + c.title }) { i, c ->
                    CreditRow(c.title, c.by, c.licence, me.ash.reader.brief.ui.groupShape(i, bundled.size)) {
                        open = Open(c.title, c.by + " · " + c.licence, c.url, c.text())
                    }
                }
                item { Section(if (libraries.isEmpty()) "Libraries" else "Libraries · ${libraries.size}") }
                val loaded = libs
                when {
                    loaded == null -> Unit
                    libraries.isEmpty() -> item {
                        Text(
                            "The library list could not be loaded on this build.",
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    else -> {
                        item {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                                placeholder = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_search_libraries)) },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = if (query.isNotEmpty()) ({
                                    IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.clear)) }
                                }) else null,
                                singleLine = true,
                                shape = RoundedCornerShape(Corner.Small),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            )
                        }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                counts.forEach { (name, n) ->
                                    item(key = name) {
                                        FilterChip(
                                            selected = licenceFilter == name,
                                            onClick = { licenceFilter = if (licenceFilter == name) null else name },
                                            label = { Text("$name · $n", maxLines = 1) },
                                        )
                                    }
                                }
                            }
                        }
                        if (shown.isEmpty()) item {
                            Text(
                                "No library matches.",
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        itemsIndexed(shown, key = { _, lib -> "l" + lib.uniqueId }) { i, lib ->
                            val line = listOfNotNull(lib.by().takeIf(String::isNotBlank), lib.artifactVersion).joinToString(" · ")
                            CreditRow(lib.name, line.ifBlank { lib.uniqueId }, lib.licenceLabel(), me.ash.reader.brief.ui.groupShape(i, shown.size)) {
                                val text = lib.licenses.joinToString("\n\n") { l ->
                                    l.licenseContent?.takeIf(String::isNotBlank) ?: (l.name + (l.url?.let { "\n$it" } ?: ""))
                                }
                                open = Open(lib.name, line + " · " + lib.licenceLabel(), lib.website ?: lib.scm?.url, text)
                            }
                        }
                    }
                }
            }
        },
    )

    open?.let { o -> LicenceSheet(o) { open = null } }
}

@Composable
private fun Section(text: String) {
    Subtitle(modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 4.dp), text = text)
}

/** Lede's own card at the top, as on Flutter's licence page: badge, name, version, licence. */
@Composable
private fun LedeCard(version: String, onRead: () -> Unit) {
    Surface(
        modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
        shape = RoundedCornerShape(Corner.Tile),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.lede_hero_art),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(Corner.IconTile)),
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_lede), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                if (version.isNotBlank()) Text("Version $version", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "Free software under the GNU GPL 3.0. You may use, study, share and change it under the same licence.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                FilledTonalButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = onRead, modifier = Modifier.padding(top = 8.dp)) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_read_the_licence)) }
            }
        }
    }
}

/** A row in a joined group, like Settings: title, a muted line, and the licence as a small pill. */
@Composable
private fun CreditRow(title: String, line: String, licence: String, shape: RoundedCornerShape, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 1.dp).fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            Modifier.clickable { LedeHaptics.tap(); onClick() }.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (line.isNotBlank()) Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            Surface(
                shape = Corner.Full,
                color = MaterialTheme.colorScheme.secondaryContainer,
                // Lede: E-ink has no tonal fills, so the pill gets a hairline outline there.
                border = if (BriefStyle.paper) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
            ) {
                Text(
                    licence,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp).widthIn(max = 168.dp),
                )
            }
        }
    }
}

/** The full licence text in a sheet, split into paragraphs so long texts (GPL) scroll smoothly. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LicenceSheet(o: Open, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val state = me.ash.reader.brief.ui.rememberFullSheetState()
    SheetDepth.Track()
    // Lede: licence files wrap at ~70 characters; join those single line breaks so the text reflows to the
    // sheet's width (blank lines still separate paragraphs).
    val paragraphs = remember(o) {
        o.text.trim().split(Regex("\\n\\s*\\n"))
            .map { p -> p.lines().joinToString(" ") { it.trim() }.replace(Regex(" {2,}"), " ").trim() }
            .filter { it.isNotBlank() }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding()) {
            SheetTitle(o.title, o.line)
            if (o.url != null) {
                FilledTonalButton(
                    shape = me.ash.reader.brief.ui.ledeButtonShape(),
                    onClick = { context.openURL(o.url, OpenLinkPreference.AutoPreferCustomTabs) },
                    modifier = Modifier.padding(bottom = 8.dp),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_open_website))
                }
            }
            LazyColumn(
                state = rememberLazyListState(),
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                itemsIndexed(paragraphs) { _, p ->
                    Text(
                        p,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
