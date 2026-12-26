package me.ash.reader.brief.discover

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.search.SettingsLazyColumn
import me.ash.reader.brief.ui.Button
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.InWindowAlertDialog
import me.ash.reader.brief.ui.OutlinedButton
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.brief.ui.SheetDropDown
import me.ash.reader.brief.ui.SheetLine
import me.ash.reader.brief.ui.TextButton
import me.ash.reader.brief.ui.ledeButtonShape
import me.ash.reader.brief.ui.openOrSay
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.service.AccountService
import me.ash.reader.domain.service.LocalRssService
import me.ash.reader.domain.service.RssService
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.theme.palette.onLight

/*
 * Lede (owner, 26 Dec, "use both services together"): what the reader sees of how Reddit is read (RedditRoutes): the note and the
 * "Read through" line in a subreddit's sheet, the box for a free Redlisten key, and a page with the month's checks and every
 * subreddit. Nothing here asks a service by itself but the key box's Test button.
 */

/** "1 January": when a new month's free checks begin (the service counts in UTC). */
private fun nextMonth(now: Long): String =
    SimpleDateFormat("d MMMM", Locale.ENGLISH).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(RedlistenBudget.monthEnds(now)))

private fun thisMonth(now: Long): String =
    SimpleDateFormat("MMMM", Locale.ENGLISH).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(now))

/** "3 hours", "2 days": how far apart two looks are. */
internal fun apart(ms: Long): String {
    val hours = ((ms + 30 * 60_000L) / (60 * 60_000L)).coerceAtLeast(1)
    return if (hours < 48) "$hours hours".replace(Regex("^1 hours$"), "hour") else "${(hours + 12) / 24} days"
}

/** "8 November". */
private fun day(at: Long): String = SimpleDateFormat("d MMMM", Locale.ENGLISH).format(Date(at))

/** "12 min ago", "3 h ago". */
internal fun since(at: Long, now: Long): String = ((now - at) / 60_000L).let { m ->
    when { m < 1 -> "just now"; m < 60 -> "$m min ago"; m < 48 * 60 -> "${m / 60} h ago"; else -> "${m / (24 * 60)} days ago" }
}

private fun count(use: Redlisten.Use, now: Long) = String.format(Locale.ENGLISH, "%,d of %,d free checks used in %s.", use.used.coerceAtMost(use.limit), use.limit, thisMonth(now))

/** "12 of 1,000 free checks used in December.", where the checks can be spent; or that the key doesn't work. */
internal fun redlistenCount(now: Long): String = if (Redlisten.turnedDown) "Redlisten didn't accept your key." else count(Redlisten.useNow(now), now)

/** The free checks in a line or two for the page and the key box; the second part is a warning, or null. */
internal fun checksInWords(use: Redlisten.Use, busy: Int, gap: Long, now: Long): Pair<String, String?> {
    val count = count(use, now)
    val share = when (busy) {
        0 -> " No subreddit needs them now."
        1 -> " One busy subreddit uses them: Lede looks at it every ${apart(gap)}."
        else -> " $busy busy subreddits share them: Lede looks at each every ${apart(gap)}."
    }
    return when {
        use.left <= 0 || use.restUntil > now + 60 * 60_000L ->
            count to "This month's free checks are used up. Until ${nextMonth(now)} your subreddits are read through Open RSS, which brings only the newest posts of busy ones."
        use.share >= RedlistenBudget.WARN -> count + share to "Most of this month's checks are used. Lede looks less often, so that the rest lasts until ${nextMonth(now)}."
        else -> count + share to null
    }
}

@Composable
private fun open(address: String): () -> Unit {
    val context = LocalContext.current
    return { context.openOrSay { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(address)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
}

/** The box for a Redlisten key: what it is for, where to get one, a field, and Test, which reads one page with it. */
@Composable
fun RedlistenKeyDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    Redlisten.init(context)
    val scope = rememberCoroutineScope()
    var value by remember { mutableStateOf("") } // the key that is saved is never shown again
    var result by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var testing by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    InWindowAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.lede_t_reddit_free_key)) },
        text = {
            val focus = LocalFocusManager.current // the box's own: it is a window of its own, and the page behind it has another
            Column(Modifier.verticalScroll(rememberScrollState())) { // over the keyboard there isn't room for all of it
                Text(stringResource(R.string.lede_t_reddit_key_what), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.lede_t_reddit_key_steps), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                OutlinedButton(onClick = open(Redlisten.SITE), shape = ledeButtonShape(), modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) { Text(stringResource(R.string.lede_t_reddit_open_redlisten)) }
                OutlinedTextField(
                    value = value, onValueChange = { value = it; result = null },
                    label = { Text(stringResource(if (Redlisten.hasKey) R.string.lede_t_reddit_key_new else R.string.lede_t_reddit_key)) },
                    supportingText = { Text(stringResource(R.string.lede_t_reddit_key_kept)) },
                    singleLine = true, visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = { focus.clearFocus(); testing = true; scope.launch { result = Redlisten.test(value); testing = false } }, // the keyboard goes: the answer stood behind it
                    enabled = value.isNotBlank() && !testing, shape = ledeButtonShape(), modifier = Modifier.padding(top = 8.dp),
                ) { Text(stringResource(if (testing) R.string.lede_t_reddit_testing else R.string.lede_t_reddit_test)) }
                result?.let { (ok, line) ->
                    Text((if (ok) "✓ " else "") + line, style = MaterialTheme.typography.bodySmall, color = if (BriefStyle.paper) scheme.onSurface else if (ok) scheme.primary else scheme.error, modifier = Modifier.padding(top = 6.dp))
                }
            }
        },
        confirmButton = {
            if (Redlisten.hasKey) TextButton(onClick = { Redlisten.set(context, ""); onDismiss() }) { Text(stringResource(R.string.lede_t_remove)) }
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.lede_t_cancel)) }
            Button(onClick = { Redlisten.set(context, value); onDismiss() }, enabled = value.isNotBlank(), shape = ledeButtonShape()) { Text(stringResource(R.string.lede_t_save)) }
        },
    )
}

/** What is wrong, in a few words, and in a sentence. */
private fun titleOf(trouble: RedditRoutes.Trouble): Int = when (trouble) {
    RedditRoutes.Trouble.Misses -> R.string.lede_t_reddit_missed
    RedditRoutes.Trouble.Stuck -> R.string.lede_t_reddit_stuck
    RedditRoutes.Trouble.Down -> R.string.lede_t_reddit_down
}

private fun inWords(trouble: RedditRoutes.Trouble, reading: RedditRoutes.Reading): String = when (trouble) {
    RedditRoutes.Trouble.Misses -> "${reading.name} posts faster than Open RSS brings them."
    RedditRoutes.Trouble.Stuck -> "Its copy of ${reading.name} is from ${day(reading.made)}, and it has made no newer one."
    RedditRoutes.Trouble.Down -> "It has trouble with ${reading.name}. Lede tries again by itself."
}

/** In a subreddit's own sheet, above its options: posts are being missed, and what can be done about it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RedditFeedNotice(feed: Feed?) {
    val context = LocalContext.current
    val url = feed?.url ?: return
    Redlisten.init(context)
    RedditRoutes.version // read again after every look
    val reading = RedditRoutes.reading(context, url) ?: return
    val trouble = reading.trouble ?: return
    if (reading.kept || RedditKey.configured || RedditRoutes.Choice.Redlisten !in reading.offers) return
    val now = System.currentTimeMillis()
    var keyBox by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val (more, button) = when {
        Redlisten.turnedDown -> "Redlisten, which could read it, didn't accept your key." to stringResource(R.string.lede_t_reddit_change_key)
        !Redlisten.hasKey -> "With a free key of your own, Lede reads it through Redlisten, 50 posts at a time." to stringResource(R.string.lede_t_reddit_add_free_key)
        !Redlisten.ready(now) -> "This month's free checks are used up. From ${nextMonth(now)} on Lede reads it through Redlisten again." to null
        reading.choice == RedditRoutes.Choice.OpenRss -> "Set Read through to Automatic, and your key is used for it." to null
        else -> "From the next refresh on, Lede reads it through Redlisten, 50 posts at a time." to null
    }
    val line = inWords(trouble, reading) + " " + more
    // As quiet as the sheet's own controls: their fill, and in E-ink a hairline.
    Surface(
        shape = RoundedCornerShape(Corner.Small), color = if (BriefStyle.paper) Color.Transparent else scheme.surfaceContainerHigh,
        border = if (BriefStyle.paper) BorderStroke(1.dp, scheme.outline) else null, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
    ) {
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Info, null, Modifier.size(20.dp), tint = if (BriefStyle.paper) scheme.onSurface else scheme.primary)
                Text(stringResource(titleOf(trouble)), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface, modifier = Modifier.padding(start = 8.dp))
            }
            Text(line, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            FlowRow(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (button != null) Button(onClick = { keyBox = true }, shape = ledeButtonShape()) { Text(button) }
                TextButton(onClick = { RedditRoutes.keepAsItIs(context, url) }) { Text(stringResource(R.string.lede_t_reddit_keep)) }
            }
        }
    }
    if (keyBox) RedlistenKeyDialog { keyBox = false }
}

/** In a subreddit's own sheet: which service reads it, Automatic or one of the two by hand, and when it did last. */
@Composable
fun RedditReadThroughLine(url: String) {
    val context = LocalContext.current
    Redlisten.init(context)
    RedditRoutes.version
    val reading = RedditRoutes.reading(context, url) ?: return
    if (RedditKey.configured || reading.offers.size < 3) return // the app key reads everything, or there is only one service for it
    val label = stringResource(R.string.lede_t_reddit_read_through)
    var keyBox by remember { mutableStateOf(false) }
    SheetLine(label) {
        SheetDropDown(
            value = reading.choice.label,
            options = reading.offers.map { it.label },
            chosen = reading.offers.indexOf(reading.choice),
            onPick = { i ->
                val pick = reading.offers.getOrNull(i) ?: return@SheetDropDown
                RedditRoutes.choose(context, url, pick)
                if (pick == RedditRoutes.Choice.Redlisten && !Redlisten.hasKey) keyBox = true // it needs one
            },
            said = label,
        )
    }
    Text( // under the drop-down, past the names of the sheet's lines
        readingInWords(reading, System.currentTimeMillis()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 88.dp, bottom = 4.dp),
    )
    if (keyBox) RedlistenKeyDialog { keyBox = false }
}

/** Under a subreddit's name in Add feeds: that its posts are from an old copy, and when Lede looks again. */
@Composable
fun RedditOldCopyLine(url: String) {
    val context = LocalContext.current
    RedditRoutes.version // read again after every look
    val now = System.currentTimeMillis()
    val reading = RedditRoutes.reading(context, url)?.takeIf { it.old(now) } ?: return
    Text(
        oldCopyInWords(reading, now), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
    )
}

/** Under the reason why a subreddit's posts didn't come, in Add feeds: the way to a free key, for someone who has none. */
@Composable
fun RedditKeyOffer(url: String) {
    val context = LocalContext.current
    Redlisten.init(context)
    RedditRoutes.version
    val reading = RedditRoutes.reading(context, url)?.takeIf { it.trouble != null && RedditRoutes.Choice.Redlisten in it.offers } ?: return
    if (Redlisten.hasKey || RedditKey.configured) return
    var keyBox by remember { mutableStateOf(false) }
    Text(
        "With a free key of your own, Lede reads ${reading.name} through Redlisten.", style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
    )
    OutlinedButton(onClick = { keyBox = true }, shape = ledeButtonShape(), modifier = Modifier.padding(top = 8.dp)) { Text(stringResource(R.string.lede_t_reddit_add_free_key)) }
    if (keyBox) RedlistenKeyDialog { keyBox = false }
}

internal fun oldCopyInWords(reading: RedditRoutes.Reading, now: Long): String =
    "Open RSS's copy of ${reading.name} is from ${day(reading.made)}." +
        if (reading.next > now) " Lede looks again at ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(reading.next))}." else ""

/** Settings › Advanced › Keys, and Communities: the way to the page. */
@Composable
fun RedditRow(onOpen: () -> Unit) {
    val context = LocalContext.current
    Redlisten.init(context)
    SettingItem(
        title = stringResource(R.string.lede_t_reddit),
        desc = stringResource(if (Redlisten.hasKey) R.string.lede_t_reddit_row_key else R.string.lede_t_reddit_row),
        icon = Icons.Outlined.Forum,
        onClick = onOpen,
    ) {}
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RedditViewModel @Inject constructor(accountService: AccountService, rssService: RssService) : ViewModel() {
    /** The open account's subreddits, by name. [server]: the account is on a server, which reads its feeds itself. */
    class Followed(val feeds: List<Feed>, val server: Boolean)

    /** Null while they are looked up. */
    val followed: StateFlow<Followed?> =
        accountService.currentAccountFlow.filterNotNull().flatMapLatest { account ->
            val service = rssService.get(account.type.id)
            if (service !is LocalRssService) flowOf(Followed(emptyList(), server = true))
            else service.pullFeeds().map { groups -> Followed(groups.flatMap { it.feeds }.filter { RedditFeed.handles(it.url) }.sortedBy { it.name.lowercase() }, server = false) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/** How Lede reads Reddit: the month's free checks, each subreddit with the service that reads it, and the keys. */
@Suppress("DEPRECATION") // RYScaffold, like every other settings page
@Composable
fun RedditPage(onBack: () -> Unit, viewModel: RedditViewModel = hiltViewModel()) = RedditPage(onBack, viewModel.followed.collectAsStateValue())

@Suppress("DEPRECATION")
@Composable
internal fun RedditPage(onBack: () -> Unit, followed: RedditViewModel.Followed?) {
    val context = LocalContext.current
    Redlisten.init(context)
    RedditKey.init(context)
    RedditRoutes.version
    val now = System.currentTimeMillis()
    var keyBox by remember { mutableStateOf(false) }
    var pick by remember { mutableStateOf<Feed?>(null) }
    val readings = followed?.feeds.orEmpty().map { it to RedditRoutes.reading(context, it.url) }
    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = MaterialTheme.colorScheme.onSurface, onClick = onBack)
        },
        content = {
            SettingsLazyColumn {
                item {
                    DisplayText(text = stringResource(R.string.lede_t_reddit), desc = "")
                    Text(
                        stringResource(if (RedditKey.configured) R.string.lede_t_reddit_how_app_key else R.string.lede_t_reddit_how),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.lede_t_reddit_free_checks))
                    if (Redlisten.hasKey) ChecksCard(readings.count { (_, r) -> r?.choice == RedditRoutes.Choice.Redlisten || (r?.choice == RedditRoutes.Choice.Automatic && r.busy) }, now)
                    SettingGroup {
                        SettingItem(
                            title = stringResource(R.string.lede_t_reddit_redlisten_key),
                            desc = stringResource(when { Redlisten.turnedDown -> R.string.lede_t_reddit_key_refused; Redlisten.hasKey -> R.string.lede_t_reddit_key_added; else -> R.string.lede_t_reddit_key_none }),
                            icon = Icons.Outlined.Key,
                            onClick = { keyBox = true },
                        ) {}
                    }
                }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.lede_t_reddit_yours))
                    if (followed != null && followed.feeds.isEmpty()) Text(
                        stringResource(if (followed.server) R.string.lede_t_reddit_server else R.string.lede_t_reddit_none_yet),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    ) else SettingGroup {
                        readings.forEach { (feed, reading) ->
                            SettingItem(
                                title = feed.name, desc = readingInWords(reading, now), autoIcon = false,
                                enabled = reading != null && reading.offers.size > 2 && !RedditKey.configured,
                                onClick = { pick = feed },
                            ) { if (reading != null) Text(reading.choice.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.lede_t_reddit_services))
                    SettingGroup {
                        SettingItem(title = "Open RSS", desc = stringResource(R.string.lede_t_reddit_open_rss_line), icon = Icons.Outlined.Public, onClick = open("https://openrss.org")) {}
                        SettingItem(title = "Redlisten", desc = stringResource(R.string.lede_t_reddit_redlisten_line), icon = Icons.Outlined.Public, onClick = open("https://redlisten.com")) {}
                        RedditKeyRow()
                    }
                    Spacer(Modifier.height(24.dp))
                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        },
    )
    if (keyBox) RedlistenKeyDialog { keyBox = false }
    val feed = pick
    val reading = feed?.let { RedditRoutes.reading(context, it.url) }
    RadioDialog(
        visible = feed != null && reading != null,
        title = stringResource(R.string.lede_t_reddit_read_through),
        options = reading?.offers.orEmpty().map { choice ->
            RadioDialogOption(text = choice.label, selected = choice == reading?.choice) {
                feed?.let { RedditRoutes.choose(context, it.url, choice) }
                if (choice == RedditRoutes.Choice.Redlisten && !Redlisten.hasKey) keyBox = true
                pick = null
            }
        },
        onDismissRequest = { pick = null },
    )
}

/** "Open RSS · 12 min ago", "Redlisten · 2 h ago, next 14:20", with "misses some posts" or "a copy from 8 November" where it is so. */
internal fun readingInWords(reading: RedditRoutes.Reading?, now: Long): String {
    if (reading == null) return "Can only be read with a Reddit app key"
    val next = if (reading.next > now + 60_000L) DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(reading.next)).let { ", next $it" } else ""
    val by = reading.by ?: return when {
        reading.trouble == RedditRoutes.Trouble.Down -> "Open RSS can't read it just now$next"
        next.isNotEmpty() -> "No posts yet$next"
        else -> "Not read yet"
    }
    return by.label + " · " + since(reading.at, now) + next + when {
        reading.old(now) -> " · a copy from ${day(reading.made)}"
        reading.trouble == RedditRoutes.Trouble.Down -> " · can't be read just now"
        reading.trouble == RedditRoutes.Trouble.Misses -> " · misses some posts"
        reading.flood && by == RedditRoutes.Service.Redlisten -> " · only its newest 50 each time"
        else -> ""
    }
}

/** The month's checks: a bar and a sentence, and a warning when they run low. */
@Composable
private fun ChecksCard(busy: Int, now: Long) {
    val use = Redlisten.useNow(now)
    val scheme = MaterialTheme.colorScheme
    val (line, warning) = checksInWords(use, busy, RedditRoutes.gap(now), now)
    val alert = if (BriefStyle.paper) scheme.onSurface else scheme.error // E-ink keeps to ink
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
        Box(Modifier.fillMaxWidth().height(8.dp).clip(Corner.Pill).background(scheme.surfaceContainerHighest).clearAndSetSemantics { }) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(use.share).background(if (warning != null) alert else scheme.primary))
        }
        Text(line, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface, modifier = Modifier.padding(top = 8.dp))
        if (warning != null) Text(warning, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = alert, modifier = Modifier.padding(top = 4.dp))
    }
}
