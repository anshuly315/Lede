@file:OptIn(ExperimentalFoundationApi::class)

package me.ash.reader.brief.feeds

import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.outlined.KeyboardArrowDown // Lede: Outlined
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.IconButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import me.ash.reader.domain.model.feed.Feed
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark // Lede: the saved mark is Filled
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.flowOf
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.repository.ArticleDao
import me.ash.reader.brief.backup.ledePrefs
import android.content.Context
import kotlinx.coroutines.Dispatchers
import me.ash.reader.brief.reading.FeedContent
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.webview.LedeYouTube
import me.ash.reader.domain.repository.GroupDao
import me.ash.reader.ui.component.base.RYAsyncImage

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SavedCardDependencies {
    fun articleDao(): ArticleDao
    fun groupDao(): GroupDao
}

/** Lede: the account's Saved folder, found whatever the Starred / Unread / All filter shows. */
@Composable
fun rememberSavedGroup(accountId: Int?): Group? {
    val context = LocalContext.current
    var group by androidx.compose.runtime.remember(accountId) { androidx.compose.runtime.mutableStateOf<Group?>(null) }
    androidx.compose.runtime.LaunchedEffect(accountId) {
        if (accountId == null) return@LaunchedEffect
        val dao = EntryPointAccessors.fromApplication(context.applicationContext, SavedCardDependencies::class.java).groupDao()
        group = kotlinx.coroutines.withContext(Dispatchers.IO) { runCatching { dao.queryAll(accountId).firstOrNull { isSavedGroup(it) } }.getOrNull() }
    }
    return group
}

/** Lede: the folder that holds what you save (Discover stories, pages shared into Lede). */
fun isSavedGroup(group: Group): Boolean = group.name.equals("Saved", ignoreCase = true) || group.id.endsWith("lede_saved_group")

/** Lede (owner's pick, 5 Dec): the two quiet looks of the Saved folder. */
enum class SavedStyle(val label: String, val desc: String) {
    Bookmark("Bookmark card", "After the folders, with a chip for each part"),
    Slim("Slim row", "Above the folders; opens to show what you saved"),
}

object SavedPrefs {
    private const val FILE = "lede_saved"
    private var ready = false
    var style by mutableStateOf(SavedStyle.Bookmark)
        private set
    /** The slim row's state: closed until you open it, then remembered. */
    var open by mutableStateOf(false)
        private set

    fun init(context: Context) {
        if (ready) return
        val p = context.applicationContext.ledePrefs(FILE)
        style = SavedStyle.entries.firstOrNull { it.name == p.getString("style", null) } ?: SavedStyle.Bookmark
        open = p.getBoolean("open", false)
        ready = true
    }

    fun setStyle(context: Context, value: SavedStyle) {
        style = value
        context.applicationContext.ledePrefs(FILE).edit().putString("style", value.name).apply()
    }

    fun setOpen(context: Context, value: Boolean) {
        open = value
        context.applicationContext.ledePrefs(FILE).edit().putBoolean("open", value).apply()
    }
}

private val Rust = Color(0xFFB4643A)

/** "SV2": a bookmark-edged card after the folders; the title opens all of Saved, a chip opens its part. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavedBookmarkCard(
    group: Group,
    parts: List<Feed>,
    onOpen: () -> Unit,
    onOpenPart: (Feed) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Lede (owner, 26 Dec): in the Feeds page preview the chips stand beside the name, on one line. */
    sample: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.5f
    // Lede (owner, 8 Dec): no colour in E-ink: ink and paper greys.
    val paper = BriefStyle.paper
    val rust = if (paper) scheme.onSurface else Rust
    val ink = if (paper) scheme.onSurface else if (dark) Color(0xFFFFCFA8) else Color(0xFF7A3E0E)
    val chip = if (paper) scheme.surfaceContainerHigh else if (dark) Color(0xFF3A2A1D) else Color(0xFFF6DCC4)
    val shape = RoundedCornerShape(Corner.Small) // Lede: follows Classic and E-ink
    Column(
        modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, rust.copy(alpha = 0.55f), shape)
            .drawBehind { drawRect(rust, size = Size(6.dp.toPx(), size.height)) }
            .combinedClickable(onClick = onOpen, onLongClick = onLongClick)
            .padding(start = 18.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Bookmark, contentDescription = null, tint = rust, modifier = Modifier.size(20.dp))
            Text(group.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = ink, modifier = (if (sample) Modifier else Modifier.weight(1f)).padding(start = 10.dp))
            if (sample) parts.forEach { Text("${it.name} ${it.important}", style = MaterialTheme.typography.labelMedium, color = ink, modifier = Modifier.padding(start = 8.dp).clip(Corner.Full).background(chip).padding(horizontal = 10.dp, vertical = 3.dp)) }
            val n = if (sample) 0 else parts.sumOf { it.important }
            if (n > 0) Text("$n", style = MaterialTheme.typography.labelMedium, color = ink)
        }
        if (parts.isNotEmpty() && !sample) {
            FlowRow(Modifier.padding(top = 8.dp, start = 30.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                parts.forEach { feed ->
                    Text(
                        feed.name + if (feed.important > 0) " ${feed.important}" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clip(Corner.Full).background(chip).clickable { onOpenPart(feed) }.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

/** "SC1": one slim row above the folders; the arrow shows the newest saved stories. */
@Composable
fun SavedSlimRow(
    group: Group,
    unread: Int,
    onOpen: () -> Unit,
    onOpenArticle: (String) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Lede (owner, 26 Dec): in the Feeds page preview it stays closed. */
    sample: Boolean = false,
) {
    val context = LocalContext.current
    SavedPrefs.init(context)
    val open = SavedPrefs.open && !sample
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(Corner.row(18.dp))) // Lede: follows Classic and E-ink
            .background(scheme.surfaceContainerHigh)
    ) {
        Row(
            Modifier.fillMaxWidth().combinedClickable(onClick = onOpen, onLongClick = onLongClick).padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Bookmark, contentDescription = null, tint = if (BriefStyle.paper) MaterialTheme.colorScheme.onSurface else Rust, modifier = Modifier.size(20.dp))
            Text(group.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 10.dp))
            if (unread > 0) Text("$unread", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            IconButton(onClick = { SavedPrefs.setOpen(context, !open) }) {
                Icon(
                    if (open) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    contentDescription = if (open) "Close Saved" else "Show saved stories",
                    tint = scheme.onSurfaceVariant,
                )
            }
        }
        AnimatedVisibility(visible = open) { SavedStrip(group, onOpenArticle) }
    }
}

/** The newest saved stories as pictures that scroll sideways. */
@Composable
private fun SavedStrip(group: Group, onOpenArticle: (String) -> Unit) {
    val context = LocalContext.current
    val dao = remember { EntryPointAccessors.fromApplication(context.applicationContext, SavedCardDependencies::class.java).articleDao() }
    val articles by remember(group.id) { runCatching { dao.flowLatestInGroup(group.accountId, group.id, 20) }.getOrElse { flowOf(emptyList()) } }
        .collectAsState(initial = emptyList())
    val scheme = MaterialTheme.colorScheme
    if (articles.isEmpty()) {
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_nothing_saved_yet), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 44.dp, bottom = 12.dp))
        return
    }
    LazyRow(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(articles, key = { it.id }) { a ->
            Column(Modifier.width(104.dp).clip(RoundedCornerShape(Corner.row(12.dp, eink = 2.dp))).clickable { onOpenArticle(a.id) }) {
                val picture = FeedContent.listImage(a.img, a.link) ?: LedeYouTube.thumbnail(a.link)
                if (picture != null) {
                    RYAsyncImage(
                        modifier = Modifier.fillMaxWidth().height(62.dp).clip(RoundedCornerShape(Corner.row(10.dp, eink = 2.dp))),
                        data = picture,
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Box(Modifier.fillMaxWidth().height(62.dp).clip(RoundedCornerShape(Corner.row(10.dp, eink = 2.dp))).background(scheme.surface), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Bookmark, contentDescription = null, tint = (if (BriefStyle.paper) MaterialTheme.colorScheme.onSurface else Rust).copy(alpha = 0.6f))
                    }
                }
                Text(
                    a.title.replace(Regex("<[^>]+>"), "").trim(), // some feeds send HTML in titles
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}
