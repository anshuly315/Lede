package me.ash.reader.brief.feeds.add

import me.ash.reader.ui.component.base.NamedRadioButton
import me.ash.reader.brief.ui.plainMessage
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import me.ash.reader.brief.discover.TelegramFeed
import me.ash.reader.brief.ui.ledeButtonShape
import android.text.format.DateUtils
import me.ash.reader.brief.ui.InWindowAlertDialog
import me.ash.reader.ui.component.base.RYAsyncImage

/**
 * Lede (owner, 19 Dec, step 6, telegram-batch2-mockup, "use your picks"): a public channel's card (its
 * picture, size, description, pace and newest posts, read once from t.me/s/name when opened) and the
 * "Keep posts" choice (all / pictures or videos / links / text, plus words). Public channels only: no
 * sign-in, never joins, never sends.
 */
internal object TelegramInfoCache {
    val infos = mutableStateMapOf<String, TelegramFeed.ChannelInfo>()
    val failed = mutableStateMapOf<String, String>()
}

/** The channel's name in a Telegram result's address (`t.me/s/name`), or null. */
internal fun telegramChannelOf(e: FeedCatalogue.Entry): String? =
    if (e.kind == FeedCatalogue.Kind.Telegram || e.url.contains("t.me/s/")) TelegramFeed.channelOf(e.url.substringBefore('#')) else null

@Composable
private fun rememberChannelInfo(name: String): Pair<TelegramFeed.ChannelInfo?, String?> {
    val info = TelegramInfoCache.infos[name.lowercase()]
    val failed = TelegramInfoCache.failed[name.lowercase()]
    LaunchedEffect(name) {
        if (info != null || failed != null) return@LaunchedEffect
        runCatching { TelegramFeed.channelInfo(name) }
            .onSuccess { TelegramInfoCache.infos[name.lowercase()] = it }
            .onFailure { TelegramInfoCache.failed[name.lowercase()] = it.plainMessage("Couldn't read the channel") }
    }
    return info to failed
}

/** A channel row for result lists: picture, name, size and pace; tap for its card, ＋ follows every post. */
@Composable
internal fun TelegramChannelRow(e: FeedCatalogue.Entry, a: AddFeedsActions) {
    val name = telegramChannelOf(e) ?: return SourceItem(e, a, card = false)
    val (info, failed) = rememberChannelInfo(name)
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clip(AddLook.r(12)).clickable { open = true }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChannelPicture(info, name, 44)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(info?.title ?: e.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                when {
                    failed != null -> "@$name · $failed"
                    info == null -> "@$name · " + e.desc.take(60)
                    else -> listOfNotNull("@$name", info.subscribers, TelegramFeed.pace(info.perWeek)).joinToString(" · ")
                },
                style = MaterialTheme.typography.bodySmall, color = if (failed != null) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (failed == null) TextButton(onClick = { a.follow(TelegramFeed.addressOf(listOf(name)), info?.title ?: "@$name") }, shape = ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_follow_2)) }
    }
    if (open) TelegramChannelCard(name, a) { open = false }
}

@Composable
private fun ChannelPicture(info: TelegramFeed.ChannelInfo?, name: String, size: Int) {
    if (info?.photo != null) RYAsyncImage(
        modifier = Modifier.size(size.dp).clip(CircleShape), data = info.photo, contentScale = ContentScale.Crop,
    ) else Box(Modifier.size(size.dp).clip(CircleShape).background(Color(0xFF229ED9)), contentAlignment = Alignment.Center) {
        Text((info?.title ?: name).take(1).uppercase(), color = Color.White, style = MaterialTheme.typography.titleMedium)
    }
}

/** The channel's card, with Keep posts… and Follow. */
@Composable
internal fun TelegramChannelCard(name: String, a: AddFeedsActions, onDismiss: () -> Unit) {
    val (info, failed) = rememberChannelInfo(name)
    var keepFor by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ChannelPicture(info, name, 56)
                    Column(Modifier.padding(start = 14.dp)) {
                        Text(info?.title ?: "@$name", style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(listOfNotNull("@$name", info?.subscribers?.let { "$it subscribers" }).joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                when {
                    failed != null -> Text("$failed. Only public channels can be followed.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(top = 14.dp))
                    info == null -> LoadingRows(2)
                    else -> {
                        if (info.about.isNotBlank()) Text(info.about, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp))
                        Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp)) {
                            Text(
                                (TelegramFeed.pace(info.perWeek)?.let { "About ${it.removePrefix("~")}" } ?: "Posts").uppercase(),
                                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f),
                            )
                            info.posts.firstOrNull()?.publishedDate?.let { d ->
                                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_last_post) + DateUtils.getRelativeTimeSpanString(d.time).toString().lowercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (info.posts.isEmpty()) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_no_posts_on_its_public_page), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        info.posts.take(3).forEach { p ->
                            Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                                Column(Modifier.padding(10.dp)) {
                                    Text(p.title.orEmpty(), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    p.publishedDate?.let { d -> Text(DateUtils.getRelativeTimeSpanString(d.time).toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss, shape = ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_close)) }
                    if (failed == null) {
                        Spacer(Modifier.width(6.dp))
                        OutlinedButton(onClick = { keepFor = true }, shape = ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_keep_posts)) }
                        Spacer(Modifier.width(6.dp))
                        Button(onClick = { a.follow(TelegramFeed.addressOf(listOf(name)), info?.title ?: "@$name"); onDismiss() }, shape = ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_follow_2)) }
                    }
                }
            }
        }
    }
    if (keepFor) KeepPostsDialog(listOf(name), a, title = info?.title) { followed -> keepFor = false; if (followed) onDismiss() }
}

/** Which posts to keep (and, optionally, words), then Follow. */
@Composable
internal fun KeepPostsDialog(channels: List<String>, a: AddFeedsActions, title: String? = null, onDone: (followed: Boolean) -> Unit) {
    var keep by remember { mutableStateOf(TelegramFeed.Keep.All) }
    var words by remember { mutableStateOf("") }
    InWindowAlertDialog(
        onDismissRequest = { onDone(false) },
        title = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_keep_posts_2)) },
        text = {
            Column {
                TelegramFeed.Keep.entries.forEach { k ->
                    Row(Modifier.fillMaxWidth().clip(AddLook.r(8)).clickable { keep = k }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        NamedRadioButton(selected = keep == k, label = k.label, onClick = { keep = k })
                        Text(k.label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                OutlinedTextField(
                    value = words, onValueChange = { words = it }, singleLine = true,
                    label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_and_mentioning_any_of_optional)) },
                    placeholder = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_words_hashtag_leave_out)) },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                )
            }
        },
        confirmButton = {
            Button(shape = ledeButtonShape(), onClick = {
                val parsed = TelegramFeed.wordsOf(words)
                val label = title ?: channels.take(3).joinToString(", ") { "@$it" }
                val suffix = listOfNotNull(
                    keep.takeIf { it != TelegramFeed.Keep.All }?.let { when (it) { TelegramFeed.Keep.Media -> "pictures and videos"; TelegramFeed.Keep.Links -> "links"; else -> "text" } },
                    words.trim().takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                a.follow(TelegramFeed.addressOf(channels, parsed, keep), if (suffix.isBlank()) label else "$label: $suffix")
                onDone(true)
            }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_follow)) }
        },
        dismissButton = { TextButton(onClick = { onDone(false) }, shape = ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) } },
    )
}
