package me.ash.reader.brief.ui.style

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ash.reader.R
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.feeds.FeedsLayoutPrefs
import me.ash.reader.brief.feeds.TopCard
import me.ash.reader.brief.list.ListLook
import me.ash.reader.brief.list.ListShapes
import me.ash.reader.brief.list.ListVideo
import me.ash.reader.brief.motion.LedeToast
import me.ash.reader.brief.motion.MotionExtras
import me.ash.reader.brief.motion.TabMarks
import me.ash.reader.brief.reading.ArticleButtons
import me.ash.reader.brief.reading.ReaderHero
import me.ash.reader.brief.search.searchHighlight
import me.ash.reader.brief.splash.OpeningPrefs
import me.ash.reader.brief.ui.Button
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.FeedDensity
import me.ash.reader.brief.ui.LedeButtons
import me.ash.reader.brief.ui.GlassPiece
import me.ash.reader.brief.ui.InWindowAlertDialog
import me.ash.reader.brief.ui.LedeAdvanced
import me.ash.reader.brief.ui.SettingsHeaderPrefs
import me.ash.reader.brief.ui.SoftBackgroundPrefs
import me.ash.reader.brief.ui.TextButton
import me.ash.reader.brief.ui.adaptive.LedeAdaptivePrefs
import me.ash.reader.brief.ui.adaptive.LedeDeskPrefs
import me.ash.reader.brief.ui.glass.BriefGlass
import me.ash.reader.brief.ui.ledeButtonShape
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.dataStore

/**
 * Lede (owner, 26 Dec: "a button to get back default settings of the particular style back to how it is when its freshly
 * installed"): the style in use looks as it does on a new install again.
 *
 * Its own list, picture and font choices go back, and so does what all three styles share (colours, sizes, the bar, glass
 * and motion: Lede keeps one set of those). What stays: the style itself, what the other two keep for themselves, a list
 * with a look of its own, colours the reader mixed, and everything that is not about looks. Undo puts every value back.
 */
object LookReset {
    /** What was there before, for Undo; kept only as long as the line with Undo shows. */
    class Before internal constructor(internal val files: Map<String, Map<String, Any?>>, internal val store: Map<String, Any>)

    // Every look file (SettingsFiles.looks) stands in one of these three; a test fails when a new one is in none.
    /** Emptied: nothing but the look, one value for all three styles. */
    internal val emptied = setOf(
        "brief_glass", "lede_settings_header", "lede_top_card", "lede_feeds_layout", "lede_feed_density", "lede_list_shapes",
        "lede_motion_extras", "lede_buttons", "lede_briefing_look", "lede_glass_piece", "lede_soft_background",
        "lede_reader_hero", "lede_motion", "lede_desk", "lede_adaptive",
    )
    /** Emptied but for what [stays] names. */
    internal val sorted = setOf("brief_style", "brief_look", "lede_tab_marks", "lede_list_look", "lede_opening", "lede_advanced", "lede_classic_calm", "lede_article_buttons")
    /** Not touched: a mark that something was done once, the reader's own mixed colours, a card's fold, the AI summary's place, the buzz. */
    internal val left = setOf("lede_look_pairs", "lede_colours", "lede_colour_card", "lede_summary_box", "lede_haptics")

    /** Whether [key] of [file] is not part of [look]'s look: another style's own, or not about looks at all. */
    internal fun stays(file: String, key: String, look: String): Boolean = when (file) {
        "brief_style" -> key in setOf("design", "paper", "hidden_unlocked", "opening_version") || key.endsWith("Dec") ||
            ((key.startsWith("list_") || key.startsWith("font_")) && !key.endsWith("_$look")) || (key.startsWith("paper_") && look != "Eink")
        "brief_look" -> key.endsWith("Dec") || (key.startsWith("mode_") && key != "mode_" + look.lowercase()) || (key == "mode" && look != "Expressive")
        "lede_tab_marks" -> !key.startsWith(look.lowercase() + ".")
        "lede_list_look" -> key != ListLook.ALL
        "lede_opening" -> key != "kind"
        "lede_advanced" -> key != "settingsStep"
        "lede_classic_calm" -> look != DesignStyle.Classic.name
        "lede_article_buttons" -> key.endsWith("Dec") || key == "readGone"
        else -> false
    }

    /** Read You's own settings that are about looks. Not here: what opens first, swipes, links, language, sorting, the renderer. */
    internal val storeNames = setOf(
        DataStoreKey.themeIndex, DataStoreKey.customPrimaryColor, DataStoreKey.darkTheme, DataStoreKey.amoledDarkTheme, DataStoreKey.basicFonts,
        DataStoreKey.feedsFilterBarStyle, DataStoreKey.feedsFilterBarPadding, DataStoreKey.feedsFilterBarTonalElevation,
        DataStoreKey.feedsTopBarTonalElevation, DataStoreKey.feedsGroupListTonalElevation,
        DataStoreKey.flowFilterBarStyle, DataStoreKey.flowFilterBarPadding, DataStoreKey.flowFilterBarTonalElevation, DataStoreKey.flowTopBarTonalElevation,
        DataStoreKey.flowArticleListFeedIcon, DataStoreKey.flowArticleListFeedName, DataStoreKey.flowArticleListImage, DataStoreKey.flowArticleListDesc,
        DataStoreKey.flowArticleListTime, DataStoreKey.flowArticleListDateStickyHeader, DataStoreKey.flowArticleListTonalElevation, DataStoreKey.flowArticleListReadIndicator,
        DataStoreKey.readingBoldCharacters, DataStoreKey.readingPageTonalElevation, DataStoreKey.readingTextFontSize, DataStoreKey.readingTextLineHeight,
        DataStoreKey.readingTextLetterSpacing, DataStoreKey.readingTextHorizontalPadding, DataStoreKey.readingTextBold, DataStoreKey.readingTextAlign,
        DataStoreKey.readingTitleAlign, DataStoreKey.readingSubheadAlign, DataStoreKey.readingTheme, DataStoreKey.readingFonts, DataStoreKey.readingAutoHideToolbar,
        DataStoreKey.readingTitleBold, DataStoreKey.readingSubheadBold, DataStoreKey.readingTitleUpperCase, DataStoreKey.readingSubheadUpperCase,
        DataStoreKey.readingImageMaximize, DataStoreKey.readingImageHorizontalPadding, DataStoreKey.readingImageRoundedCorners,
        DataStoreKey.readingVideoRoundedCorners, DataStoreKey.readingVideoHorizontalPadding, DataStoreKey.readingVideoMaximize,
    )

    suspend fun toOwnLook(context: Context): Before = withContext(Dispatchers.Main) {
        val app = context.applicationContext
        BriefStyle.init(app)
        val look = BriefStyle.lookInUse
        val files = (emptied + sorted).associateWith { app.ledePrefs(it).all.toMap() }
        val store = app.dataStore.data.first().asMap().filterKeys { it.name in storeNames }.mapKeys { it.key.name }
        for ((file, was) in files) app.ledePrefs(file).edit { was.keys.filterNot { stays(file, it, look) }.forEach { remove(it) } }
        app.dataStore.edit { s -> s.asMap().keys.filter { it.name in storeNames }.forEach { s.remove(it) } }
        readAgain(app)
        BriefStyle.ownLists(app) // what its list shows: the same table a first start uses
        Before(files, store)
    }

    @Suppress("UNCHECKED_CAST")
    suspend fun undo(context: Context, before: Before) = withContext(Dispatchers.Main) {
        val app = context.applicationContext
        for ((file, was) in before.files) app.ledePrefs(file).edit { clear(); was.forEach { (k, v) -> putAny(k, v) } }
        app.dataStore.edit { s ->
            s.asMap().keys.filter { it.name in storeNames }.forEach { s.remove(it) }
            before.store.forEach { (name, v) -> (DataStoreKey.keys[name]?.key as? Preferences.Key<Any>)?.let { s[it] = v } }
        }
        readAgain(app)
    }

    @Suppress("UNCHECKED_CAST")
    private fun SharedPreferences.Editor.putAny(k: String, v: Any?) {
        when (v) {
            is Boolean -> putBoolean(k, v); is Int -> putInt(k, v); is Long -> putLong(k, v); is Float -> putFloat(k, v); is String -> putString(k, v)
            is Set<*> -> putStringSet(k, v as Set<String>)
        }
    }

    /** The app keeps each of these in memory once read; they are read again here, so the change shows at once. */
    private fun readAgain(app: Context) {
        ClassicCalm.readAgain(app); BriefStyle.readAgain(app); BriefLook.reload(app); BriefGlass.readAgain(app); GlassPiece.readAgain(app)
        SettingsHeaderPrefs.readAgain(app); LedeAdvanced.readAgain(app); TopCard.readAgain(app); FeedsLayoutPrefs.readAgain(app); FeedDensity.readAgain(app)
        MotionExtras.readAgain(app); ListShapes.readAgain(app); ListVideo.readAgain(app); ListLook.readAgain(app); LedeMotion.readAgain(app)
        ArticleButtons.readAgain(app); LedeButtons.readAgain(app); TabMarks.readAgain(app); SoftBackgroundPrefs.readAgain(app)
        ReaderHero.readAgain(app); OpeningPrefs.readAgain(app); LedeDeskPrefs.readAgain(app); LedeAdaptivePrefs.readAgain(app)
    }
}

/** Colour & style's last row: back to the style's own look. It is named after the style in use and asks first; Undo follows. */
@Composable
fun OwnLookButton() {
    val context = LocalContext.current
    var ask by remember { mutableStateOf(false) }
    val (name, title) = when {
        BriefStyle.paper -> "E-ink" to "Back to E-ink's own look"
        BriefStyle.design == DesignStyle.Classic -> "Classic" to "Back to Classic's own look"
        else -> "Expressive" to "Back to Expressive's own look"
    }
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(Corner.Card)
    Column(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().searchHighlight(title).clip(shape).border(1.dp, scheme.outlineVariant, shape)
            .clickable(role = Role.Button) { ask = true }.padding(horizontal = 20.dp, vertical = 13.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Replay, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = scheme.primary)
        }
        Text("As Lede looks when new. Asks first", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
    }
    if (ask) InWindowAlertDialog(
        onDismissRequest = { ask = false },
        title = { Text("$title?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Its lists, pictures and fonts go back to how they are when Lede is new.")
                val others = listOf("Classic", "Expressive", "E-ink").filter { it != name }
                Text(buildAnnotatedString {
                    append("So do the ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("colours, sizes, bar, glass and motion") }
                    append(". All three styles share these, so ${others[0]} and ${others[1]} get them too.")
                })
                Text("Feeds, stories, stars, accounts and AI stay as they are. So does a list you gave a look of its own.")
            }
        },
        confirmButton = {
            Button(shape = ledeButtonShape(), onClick = {
                ask = false
                val app = context.applicationContext
                CoroutineScope(Dispatchers.Main).launch { // not the page's own: it goes on if the page is left
                    val before = LookReset.toOwnLook(app)
                    LedeToast.showWithAction("$name is back to its own look", "Undo") { CoroutineScope(Dispatchers.Main).launch { LookReset.undo(app, before) } }
                }
            }) { Text("Put back") }
        },
        dismissButton = { TextButton(onClick = { ask = false }) { Text(stringResource(R.string.cancel)) } },
    )
}
