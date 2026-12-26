package me.ash.reader.brief.tour

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Interests
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TabletAndroid
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.brief.backup.ledePrefs
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.PaddingValues
import me.ash.reader.brief.brand.LogoAnchor
import me.ash.reader.brief.looks.EinkDoubleRule
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.style.DesignStyle

/**
 * Lede (owner, 9 Dec): What's new. It covers every release since the one the person last saw, newest first, so
 * skipped Nightlies are not lost. Up to five highlights show, each with an icon, one line and "Try it" (which
 * opens that feature); the rest sit behind "See all". It shows once per update, and only for a release with
 * highlights (a release of fixes alone never opens it). Help & info → What's new opens it again. A fresh
 * install gets the first-run tour and "What Lede can do" instead.
 *
 * To add a release: put a [Release] at the top of [releases] with a new id. Mark the notes worth showing with
 * `highlight = true`; leave them all false for a fixes-only release.
 */
object WhatsNew {
    data class Note(
        val title: String,
        val line: String,
        val icon: ImageVector? = null,
        val highlight: Boolean = false,
        val target: LedeTour.Target? = null,
    )

    /** [name] is what the heading shows (the id only tracks what was seen); older entries show "Nightly". */
    data class Release(val id: String, val date: String, val notes: List<Note>, val name: String = "Nightly")

    /** Newest first. */
    val releases: List<Release> = listOf(
        // Lede (owner, 26 Dec, evening): the app lock, the backup password, Pause and the second audit's repairs. An id
        // of its own: the morning's build (2113) has shown "1.1.0-26dec" already.
        Release("1.1.0-26dec-b", "26 Dec", name = "1.1.0", notes = listOf(
            Note("Lock Lede", "Lede can ask for the phone’s fingerprint, face or PIN when it opens. Settings › Startup & alerts.", Icons.Outlined.Lock, highlight = true),
            Note("A backup password", "Backups can be encrypted with a password of your own. Settings › Backup & move.", Icons.Outlined.Key, highlight = true),
            Note("Pause a feed or a folder", "Hold it and choose Pause: it is left out of refreshes until you switch it on again.", Icons.Outlined.PauseCircle, highlight = true),
            Note("Missing podcast episodes", "Shows whose episodes never arrived bring them with the next refresh."),
            Note("Stars and read marks, offline", "On a server account they are kept and sent once you are online again."),
            Note("Quieter alerts", "An alert no longer names stories your filters put away."),
            Note("Steadier", "A link no app can open, a story that is gone, or saving a picture offline no longer closes Lede."),
            Note("Triage’s undo", "Taking a card back leaves a star the story had before."),
            Note("Discover", "Save for later and Follow finish even when you leave the page at once."),
            Note("Long feeds on Android 10 and 11", "Feeds with a thousand stories refresh again."),
        )),
        Release("1.1.0-26dec", "26 Dec", name = "1.1.0", notes = listOf(
            Note("Subreddits work again", "Many can be followed without any account. A free key of your own brings the busy ones and the rest.", Icons.Outlined.Forum, highlight = true, target = LedeTour.Target.Subreddit),
            Note("Follow pages without a feed", "Paste the address of a notices, exam or news page in Add feeds, and Lede makes a feed from it.", Icons.Outlined.TravelExplore, highlight = true, target = LedeTour.Target.AddFeeds),
            Note("Hear about new notices", "Switch on “Tell me about new ones” as you follow a page.", Icons.Outlined.NotificationsActive, highlight = true),
            Note("Notices laid out as notices", "Date, department and number on top. A notice that is a PDF shows its pages right there.", Icons.Outlined.Newspaper, highlight = true),
            Note("A PDF viewer", "Zoom, find a word, go to a page, or read its words as text and listen to them.", Icons.Outlined.PictureAsPdf),
            Note("Openings that grow from the icon", "Classic’s and Expressive’s own openings begin as the app’s icon and build on it.", Icons.Outlined.Palette, highlight = true),
            Note("Old Hindi typing, readable", "PDFs typed in Kruti Dev or DevLys come out as real Hindi, for reading, listening and summaries."),
            Note("Back to a style’s own look", "One button at the end of Colour & style puts back how the style looks when new, and can be undone."),
            Note("Settings search, to the spot", "A result opens the setting itself and marks it, not only its page."),
            Note("See it before you choose it", "Feeds page options are picked by picture, the three article bars look like themselves, and big previews fold away."),
            Note("Communities", "Their own icons, pictures with the stories, and a choice of cards or rows."),
            Note("More sites open", "Pages that fill in by script, that wait for a button, or whose certificate came incomplete."),
            Note("Why a page won’t open", "Lede says in plain words what went wrong and what to try."),
            Note("Similar stories", "They stay in sight in tile layouts and beside an open story, and notices are never folded together."),
            Note("Recap and stats", "Bars, rings and small words stand out on their cards in every colour."),
            Note("Lists beside a story", "Tidier on tablets and folding phones in Classic and E-ink."),
            Note("Settings in full", "Descriptions are shorter and no longer cut off, and each AI action says what it gives you."),
            Note("TalkBack", "More buttons have names, pickers say which one is chosen, and a row’s name is read once."),
        )),
        Release("1.1.0-25dec", "25 Dec", name = "1.1.0", notes = listOf(
            Note("Updates from here", "Lede finds its new versions itself: a card on Feeds, or Check in Help & info.", Icons.Outlined.FileDownload, highlight = true, target = LedeTour.Target.HelpAndInfo),
            Note("Summaries without internet", "With the AI on your phone ready, Summarize works offline too, and says so.", Icons.Outlined.AutoAwesome, highlight = true),
            Note("Tidier options", "Hold a feed or a folder: a shorter sheet, with the common things one tap away.", Icons.Outlined.TouchApp, highlight = true),
            Note("Easier to read", "Clearer icons on the story bar, and readable chips on the Front page at night.", Icons.Outlined.Palette, highlight = true),
            Note("Lede's voices", "Read aloud starts with the first story, and the headphones on the story bar pause it."),
            Note("Backups bring your looks back", "Restore can also put Lede's looks back exactly as they were."),
            Note("Saved pages", "Hold one to delete just that page."),
            Note("Offline, in plain words", "A refresh or a page that can't be fetched says so and keeps what you have."),
            Note("A smaller app", "38 MB to download; it was 62."),
        )),
        // Lede (owner, 22-23 Dec): after an update the opening ends on this page before Feeds.
        Release("1.1.0-23dec", "23 Dec", name = "1.1.0", notes = listOf(
            Note("A new opening", "After an update the icon opens like a book into the night edition.", Icons.Outlined.AutoAwesome, highlight = true),
            Note("The first start, as designed", "Larger type, each style's own banner with a sun or moon, and Hold for more that shows itself.", Icons.Outlined.Palette, highlight = true),
            Note("E-ink that fades", "Pages change with a soft fade, and the masthead prints before your feeds come.", Icons.Outlined.Newspaper, highlight = true),
            Note("Bar sliders are back", "Bar & buttons: the bar's thickness, its distance from the bottom and the gaps.", Icons.Outlined.TouchApp, highlight = true),
            Note("Calmer defaults", "New installs start with glass off, Settings in the compact view and the Numbers top card."),
            Note("Date headings", "A date no longer shows above an empty stretch of the list."),
        )),
        // Lede (owner, 21 Dec): the heading said "Version 1.2-a" while the app was 1.1.0; it now shows the app's version.
        Release("1.1.0-21dec", "21 Dec", name = "1.1.0", notes = listOf(
            Note("Shorter feed names", "Rename a feed with a long name and AI offers shorter ones; long names end on a whole word.", Icons.Outlined.AutoAwesome, highlight = true),
            Note("A tidier Settings", "Clearer groups, and Lede's own card at the end with What's new and Help.", Icons.Outlined.Palette, highlight = true),
            Note("Choose how the chosen tab shows", "Bar & buttons: hold Look for a pill, a press, a tick on the top rule and more.", Icons.Outlined.TouchApp, highlight = true),
            Note("Counts that add up", "The top card and the unread line leave out Watch & listen, which keeps its own count.", Icons.Outlined.Newspaper, highlight = true),
            Note("Help & info, clearer", "Learn Lede, Help, Updates & storage: every row says what it does.", Icons.Outlined.Interests, highlight = true, target = LedeTour.Target.HelpAndInfo),
            Note("The AI button stays put", "It sits at the right end of the title, also when the title folds into the bar."),
            Note("Pictures and videos", "An article's picture opens at the top; upright videos show upright."),
            Note("Colours", "The colours card folds, and has a fourth blend from your wallpaper."),
            Note("Glass top card", "Frosted or clear, following your glass settings."),
            Note("Fewer crashes", "Sharing from some apps, and importing a file that isn't a feed list, no longer close Lede."),
            Note("Reddit without a key", "Shows what it needs instead of an empty list."),
        )),
        Release("1.2-a", "9 Dec", listOf(
            Note("Where your feeds live, simpler", "Three cards instead of tabs. On this phone is the one to start with.", Icons.Outlined.Cloud, highlight = true, target = LedeTour.Target.AddAccount),
            Note("Made for tablets and foldables", "A rail on the left, Settings in two panes and stories in two columns on wide screens.", Icons.Outlined.TabletAndroid, highlight = true),
            Note("Hold a dotted word in Settings", "Words with a dotted outline, like Colour or Look, unfold their hidden options.", Icons.Outlined.TouchApp, highlight = true, target = LedeTour.Target.ColorAndStyle),
            Note("Text size you can see", "The View menu shows two sample stories that change as you move the sliders.", Icons.Outlined.TextFields, highlight = true),
            Note("Add feeds helps you search", "Tap the empty search box for the link you copied, recent searches and popular topics.", Icons.Outlined.TravelExplore, highlight = true),
            Note("What Lede can do", "Every feature on one card each, in Help & info.", Icons.Outlined.AutoAwesome, target = LedeTour.Target.HelpAndInfo),
            Note("A calmer opening tour", "Three pages in your style: E-ink, Expressive or Classic."),
            Note("Starred articles export", "Markdown, CSV and JSON now sit on one line."),
            Note("Upright videos", "YouTube Shorts get a tall picture with the title beside it."),
            Note("One selected look", "Everything you pick shows the same ring and fill."),
        )),
        Release("1.1-c", "8 Dec", listOf(
            Note("Your feeds, wherever they live", "Keep them on this phone, or sign in to your own server or a reader service.", Icons.Outlined.Cloud, highlight = true, target = LedeTour.Target.AddAccount),
            Note("Topics, countries, interests", "Add feeds has topic pages and feeds by country.", Icons.Outlined.Interests, highlight = true),
            Note("Trending across your sites", "Swipe up at the end of your feeds for the Front page.", Icons.Outlined.Newspaper, highlight = true, target = LedeTour.Target.Briefing),
            Note("A quieter Discover", "One line for your topics and an options sheet.", Icons.Outlined.TravelExplore, highlight = true, target = LedeTour.Target.ForYou),
            Note("Expressive, Classic, E-ink", "Each style carries through shapes, motion, menus and fonts.", Icons.Outlined.Palette, highlight = true, target = LedeTour.Target.ColorAndStyle),
            Note("An online copy, and your stars", "Your phone's Google backup keeps the newest Lede backup.", Icons.Outlined.FileDownload),
        )),
    )

    /** The releases being shown, or empty when What's new is closed. */
    var shown by mutableStateOf<List<Release>>(emptyList())
        private set

    /** True when it opened by itself after an update (so the heading says "since you last opened Lede"). */
    var sinceLast by mutableStateOf(false)
        private set

    private const val SEEN = "whats_new_seen"

    /** Called once per launch. Returns true when it opened. */
    fun checkOnLaunch(context: Context, fresh: Boolean): Boolean {
        val p = context.applicationContext.ledePrefs("lede_tour")
        val seen = p.getString(SEEN, null)
        val newest = releases.first().id
        if (seen == newest) return false
        p.edit { putString(SEEN, newest) }
        if (fresh) return false
        val at = releases.indexOfFirst { it.id == seen }
        // Everything newer than the one last seen; when that one is too old to be listed, the last two.
        val unseen = if (at >= 0) releases.take(at) else releases.take(2)
        if (unseen.none { r -> r.notes.any { it.highlight } }) return false // fixes only: stay quiet
        sinceLast = true
        reopenAfterTry = false
        shown = unseen
        return true
    }

    /**
     * Lede (owner, 12 Dec): true after Try it in the What's new opened from Help & info. Back from the page it
     * opened brings What's new back (AppEntry watches the back stack), instead of leaving Help & info behind.
     * The What's new that opens by itself after an update keeps the old way (its page opens over Feeds).
     */
    var reopenAfterTry by mutableStateOf(false)

    /** The back-stack size with the Try it page on top; when the stack drops below it, What's new reopens. */
    var returnDepth = 0

    /** Help & info → What's new: the newest release. */
    fun open() { sinceLast = false; reopenAfterTry = false; returnDepth = 0; shown = releases.take(1) }

    fun dismiss() { shown = emptyList() }
}

/** Draws What's new over the app while it has releases to show. */
@Composable
fun WhatsNewHost() {
    val list = if (LogoAnchor.away) emptyList() else WhatsNew.shown
    val f = LedeMotion.factor
    AnimatedVisibility(
        visible = list.isNotEmpty(),
        enter = if (f <= 0f) fadeIn(androidx.compose.animation.core.snap()) else fadeIn() + slideInVertically { it / 12 },
        exit = if (f <= 0f) fadeOut(androidx.compose.animation.core.snap()) else fadeOut() + slideOutVertically { it / 12 },
    ) {
        val releases = remember(list.isNotEmpty()) { list }
        if (releases.isEmpty()) return@AnimatedVisibility
        BackHandler { WhatsNew.dismiss() }
        WhatsNewPage(releases, WhatsNew.sinceLast)
    }
}

@Composable
private fun WhatsNewPage(releases: List<WhatsNew.Release>, sinceLast: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val all = releases.flatMap { it.notes }
    val highlights = all.filter { it.highlight }.take(5)
    val rest = releases.map { r -> r to r.notes.filter { it !in highlights } }.filter { it.second.isNotEmpty() }
    val restCount = rest.sumOf { it.second.size }
    var seeAll by rememberSaveable { mutableStateOf(false) }
    val card = RoundedCornerShape(if (paper) 4.dp else if (BriefStyle.design == DesignStyle.Classic) 12.dp else 22.dp)
    Surface(color = scheme.surface, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (releases.size > 1) "${releases.size} updates" else "Version ${releases.first().name} · ${releases.first().date}",
                    style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { WhatsNew.dismiss() }) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().wrapContentWidth().widthIn(max = 640.dp).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            ) {
                if (paper) {
                    // E-ink: set as a newspaper page: a "Stop press" line between rules.
                    Column(Modifier.padding(start = 4.dp, end = 4.dp, bottom = 10.dp)) {
                        EinkDoubleRule()
                        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_stop_press), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 1.6.sp), color = scheme.onSurface, modifier = Modifier.padding(vertical = 6.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.onSurface))
                    }
                }
                Text(
                    "What’s new",
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp),
                    color = scheme.onSurface, modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                )
                Text(
                    if (sinceLast) "Since you last opened Lede." else "In this version of Lede.",
                    style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 18.dp),
                )
                highlights.forEachIndexed { i, n -> Highlight(n, i, card) }
                if (restCount > 0) {
                    TextButton(onClick = { LedeHaptics.tick(); seeAll = !seeAll }, modifier = Modifier.padding(top = 4.dp)) {
                        Text(if (seeAll) "Show less" else "See all $restCount more changes")
                    }
                    AnimatedVisibility(
                        visible = seeAll,
                        enter = if (f() <= 0f) fadeIn(androidx.compose.animation.core.snap()) else expandVertically() + fadeIn(),
                        exit = if (f() <= 0f) fadeOut(androidx.compose.animation.core.snap()) else shrinkVertically() + fadeOut(),
                    ) {
                        Column(Modifier.fillMaxWidth().clip(card).background(scheme.surfaceContainer).padding(horizontal = 18.dp, vertical = 10.dp)) {
                            rest.forEach { (r, notes) ->
                                Text(
                                    "Version ${r.name} · ${r.date}",
                                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = scheme.primary,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                                )
                                notes.forEach { n ->
                                    Row(Modifier.padding(vertical = 5.dp)) {
                                        Box(Modifier.padding(top = 8.dp, end = 12.dp).size(6.dp).clip(RoundedCornerShape(50)).background(scheme.onSurfaceVariant))
                                        Column {
                                            Text(n.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = scheme.onSurface)
                                            Text(n.line, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            Button(
                shape = me.ash.reader.brief.ui.ledeButtonShape(),
                onClick = { WhatsNew.dismiss() },
                modifier = Modifier.fillMaxWidth().wrapContentWidth().widthIn(max = 600.dp).fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp).height(52.dp),
            ) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_got_it)) }
        }
    }
}

private fun f() = LedeMotion.factor

/** One highlight: an icon tile, a title, one line and "Try it". Rises in, 60 ms after the one above it. */
@Composable
private fun Highlight(n: WhatsNew.Note, index: Int, shape: RoundedCornerShape) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val p = remember { Animatable(if (f() <= 0f) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (p.value < 1f) {
            kotlinx.coroutines.delay((120 + index * 60 * f()).toLong())
            p.animateTo(1f, androidx.compose.animation.core.tween((320 * f()).toInt(), easing = FastOutSlowInEasing))
        }
    }
    Row(
        Modifier.padding(bottom = 10.dp).fillMaxWidth()
            .graphicsLayer { alpha = p.value; translationY = if (paper) 0f else (1f - p.value) * 16.dp.toPx() }
            .clip(shape).background(scheme.surfaceContainer)
            .then(if (paper) Modifier.background(scheme.surface).border(1.dp, scheme.onSurface, shape) else Modifier)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(if (paper) 4.dp else 14.dp)).background(if (paper) scheme.surfaceContainerHighest else scheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(n.icon ?: Icons.Outlined.AutoAwesome, contentDescription = null, tint = if (paper) scheme.onSurface else scheme.onSecondaryContainer, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(n.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
            Text(n.line, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        }
        if (n.target != null) FilledTonalButton(
            shape = me.ash.reader.brief.ui.ledeButtonShape(),
            onClick = { LedeHaptics.tick(); WhatsNew.reopenAfterTry = !WhatsNew.sinceLast; WhatsNew.dismiss(); LedeTour.showMe = n.target },
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        ) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_try_it), maxLines = 1, softWrap = false) }
    }
}
