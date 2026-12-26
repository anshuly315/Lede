package me.ash.reader.brief.search

import androidx.compose.ui.graphics.luminance
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import me.ash.reader.R
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.ui.page.nav3.key.Route
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import me.ash.reader.brief.ui.LedeDuration
import me.ash.reader.brief.ui.ScrollEdgeTicks
import me.ash.reader.brief.ui.style.BriefStyle

/**
 * Searching the settings from the Settings page. Picking a result opens the page it is on and
 * [target] holds the setting's name: the page scrolls down ([SettingsLazyColumn]) until the row
 * that has that name shows up, brings it into view and makes it blink ([searchHighlight]).
 */
object SettingsSearch {
    /** The name of the setting to show, or null. */
    var target by mutableStateOf<String?>(null)

    /** Whether a row with that name has appeared on the page. */
    var found by mutableStateOf(false)

    /** Lede (26 Dec): the row that brings [target] out, shown instead while the setting itself isn't there ("Star the picks" waits for "AI picks"). */
    var instead: String? = null

    /** A result was tapped: its page is about to open. */
    internal fun lookFor(result: Resolved) {
        found = false
        target = if (result.isPage) null else result.title
        instead = result.under
    }

    /** The page has looked everywhere and has no row of that name. */
    fun notHere() {
        target = instead
        instead = null
    }
}

/** A page's scrolling list that can scroll to the setting picked in the search. */
@Composable
fun SettingsLazyColumn(
    state: LazyListState = rememberLazyListState(), // Lede: so a page can follow its scrolling
    content: LazyListScope.() -> Unit,
) {
    val target = SettingsSearch.target
    LaunchedEffect(target) {
        if (target == null) return@LaunchedEffect
        delay(450) // the page is still sliding in
        var steps = 0
        var waits = 0
        // Lede (26 Dec): Backup & move draws most of its rows once it knows the account; it was given up on while it was still short.
        while (SettingsSearch.target == target && !SettingsSearch.found && steps < 40 && waits < 8) {
            if (state.canScrollForward) { state.animateScrollBy(650f); delay(80); steps++ } else { delay(100); waits++ }
        }
        // Not on this page (a setting inside a dialog, say): back to the top, and the row that leads to it if it has one.
        if (SettingsSearch.target == target && !SettingsSearch.found) {
            state.scrollToItem(0)
            SettingsSearch.notHere()
        }
    }
    DisposableEffect(Unit) { onDispose { SettingsSearch.found = false } }
    ScrollEdgeTicks(state) // Lede (9 Dec): a light tick at the top and bottom of every settings page
    LazyColumn(state = state, content = content)
}

/** For a setting's row: when the search picked it, it scrolls into view and blinks three times. */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.searchHighlight(title: String): Modifier = composed {
    val picked = SettingsSearch.target == title
    val flash = remember { Animatable(0f) }
    val bring = remember { BringIntoViewRequester() }
    val color = MaterialTheme.colorScheme.tertiaryContainer
    LaunchedEffect(picked) {
        if (!picked) return@LaunchedEffect
        SettingsSearch.found = true
        delay(200) // the page has laid itself out
        bring.bringIntoView()
        repeat(3) {
            flash.animateTo(1f, tween(LedeDuration.Standard))
            flash.animateTo(0f, tween(LedeDuration.Emphasized))
        }
        SettingsSearch.target = null
        SettingsSearch.instead = null
        SettingsSearch.found = false
    }
    this.bringIntoViewRequester(bring).drawBehind {
        if (flash.value > 0f) {
            drawRoundRect(
                color = color.copy(alpha = flash.value),
                cornerRadius = CornerRadius(16.dp.toPx()),
            )
        }
    }
}

internal class Resolved(val route: Route, val title: String, val desc: String, val path: String, val isPage: Boolean, words: String = "", val under: String? = null) {
    val haystack = "$title $desc $path $words".lowercase()
}

// Lede (owner, 12 Dec): settings that E-ink hides aren't offered by search while E-ink is on (the hand-written ones say
// themselves where they show, [SettingsIndex.Extra.shown]).
private val einkHiddenTitles = setOf(me.ash.reader.R.string.glass_effect_title)

/** Lede (26 Dec): settings of the generated list that are only there while another one is on; the search shows that one instead. */
private val outOf = mapOf(R.string.auto_backup_folder to R.string.auto_backup_title, R.string.auto_backup_keep to R.string.auto_backup_title, R.string.auto_backup_now to R.string.auto_backup_title)

internal fun resolve(context: Context): List<Resolved> {
    val paper = BriefStyle.paper
    return SettingsIndex.entries.filterNot { e -> paper && e.title in einkHiddenTitles }.map { e ->
        Resolved(
            e.route,
            context.getString(e.title),
            e.desc?.let { context.getString(it) } ?: "",
            // A page's own row shows where it is, a setting shows the pages leading to it.
            e.path.let { p -> (if (e.title == e.page) p.dropLast(1) else p).joinToString(" › ") { context.getString(it) } },
            e.title == e.page,
            under = outOf[e.title]?.let(context::getString),
        )
    } + SettingsIndex.extras.filter { x -> x.shown() } // Lede (26 Dec): what the look in use doesn't have isn't offered
        .map { x -> Resolved(x.route, x.title, "", x.path, x.isPage, x.words, x.under) } // Lede
}

private fun search(all: List<Resolved>, query: String): List<Resolved> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return emptyList()
    val words = q.split(Regex("\\s+"))
    return all.mapNotNull { r ->
        val title = r.title.lowercase()
        val rank =
            when {
                title.startsWith(q) -> 0
                title.contains(q) -> 1
                words.all { r.haystack.contains(it) } -> 2
                words.any { it.length >= 3 && r.haystack.contains(it) } -> 3 // Lede: a looser match comes last
                else -> return@mapNotNull null
            }
        rank to r
    }.sortedWith(compareBy({ it.first }, { it.second.isPage.not() })).map { it.second }.distinctBy { it.title to it.route }.take(40)
}

/** The search bar at the top of the Settings page. */
@Composable
fun SettingsSearchBar(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val searchFill = MaterialTheme.colorScheme.let { if (it.background.luminance() > 0.5f) it.surfaceContainer else it.surfaceContainerHigh }
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
        singleLine = true,
        shape = CircleShape,
        placeholder = { Text(stringResource(R.string.settings_search_hint)) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        colors =
            TextFieldDefaults.colors(
                // Lede (owner, 22 Dec: "match it"): by day the box takes the cards' colour, so it is no darker than they are.
                focusedContainerColor = searchFill,
                unfocusedContainerColor = searchFill,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
            ),
    )
}

/** The matching settings, each with the page it lives on; picking one opens that page. */
@Composable
fun SettingsSearchResults(query: String, onOpen: (Route) -> Unit) {
    val context = LocalContext.current
    val all = remember { resolve(context) }
    val matches = remember(query, all) { search(all, query) }
    if (matches.isEmpty()) {
        Text(
            text = stringResource(R.string.settings_search_empty),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        )
        return
    }
    // Lede (owner, 12 Dec, ideas board 7b): how many settings match, and the matching letters marked in each.
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val mark = if (paper) {
        SpanStyle(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline)
    } else {
        SpanStyle(color = scheme.primary, fontWeight = FontWeight.SemiBold) // Lede (12 Dec fixes): subtle: the letters in the app colour, no block behind
    }
    val words = remember(query) { query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() } }
    Text(
        text = if (matches.size == 1) "1 found" else "${matches.size} found",
        style = MaterialTheme.typography.labelLarge,
        color = if (paper) scheme.onSurface else scheme.primary,
        modifier = Modifier.padding(start = 28.dp, end = 24.dp, top = 4.dp, bottom = 8.dp),
    )
    SettingGroup {
        matches.forEach { r ->
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .clickable {
                            SettingsSearch.lookFor(r)
                            onOpen(r.route)
                        }
                        .padding(20.dp, 14.dp, 16.dp, 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = highlighted(r.title, words, mark),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp),
                    )
                    if (r.path.isNotEmpty()) {
                        Text(
                            text = highlighted(r.path, words, mark),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

/** Lede (12 Dec): [text] with every place one of [words] occurs (any case) drawn in [mark]. */
private fun highlighted(text: String, words: List<String>, mark: SpanStyle): AnnotatedString {
    val lower = text.lowercase()
    val hit = BooleanArray(text.length)
    for (w in words) {
        var i = lower.indexOf(w)
        while (i >= 0 && w.isNotEmpty()) {
            for (k in i until minOf(i + w.length, text.length)) hit[k] = true
            i = lower.indexOf(w, i + w.length)
        }
    }
    return androidx.compose.ui.text.buildAnnotatedString {
        append(text)
        var k = 0
        while (k < text.length) {
            if (!hit[k]) { k++; continue }
            val start = k
            while (k < text.length && hit[k]) k++
            addStyle(mark, start, k)
        }
    }
}
