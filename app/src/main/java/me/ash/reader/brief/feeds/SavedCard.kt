package me.ash.reader.brief.feeds

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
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
import androidx.compose.ui.graphics.Brush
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

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SavedCardDependencies {
    fun articleDao(): ArticleDao
    fun groupDao(): me.ash.reader.domain.repository.GroupDao
}

/** Lede: the account's Saved folder, found whatever the Starred / Unread / All filter shows. */
@Composable
fun rememberSavedGroup(accountId: Int?): Group? {
    val context = LocalContext.current
    var group by androidx.compose.runtime.remember(accountId) { androidx.compose.runtime.mutableStateOf<Group?>(null) }
    androidx.compose.runtime.LaunchedEffect(accountId) {
        if (accountId == null) return@LaunchedEffect
        val dao = EntryPointAccessors.fromApplication(context.applicationContext, SavedCardDependencies::class.java).groupDao()
        group = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { dao.queryAll(accountId).firstOrNull { isSavedGroup(it) } }.getOrNull() }
    }
    return group
}

/** Lede: the folder that holds what you save (Discover stories, pages shared into Lede). */
fun isSavedGroup(group: Group): Boolean = group.name.equals("Saved", ignoreCase = true) || group.id.endsWith("lede_saved_group")

/**
 * Lede (owner's pick "SV1", 5 Dec): the Saved folder as a card of its own above the folders, in a
 * warm colour with a bookmark, its count, and its newest stories as pictures that scroll sideways.
 */
@Composable
fun SavedCard(
    group: Group,
    unread: Int,
    onOpen: () -> Unit,
    onOpenArticle: (String) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val dao = remember { EntryPointAccessors.fromApplication(context.applicationContext, SavedCardDependencies::class.java).articleDao() }
    val articles by remember(group.id) { runCatching { dao.flowLatestInGroup(group.accountId, group.id, 20) }.getOrElse { flowOf(emptyList()) } }
        .collectAsState(initial = emptyList())
    val today = remember { java.util.Calendar.getInstance().apply { set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0) }.timeInMillis }
    val addedToday = articles.count { it.date.time >= today }
    val scheme = MaterialTheme.colorScheme
    // Warm, whatever the app colour: the owner's pick was a warm card (SV1).
    val dark = scheme.surface.luminance() < 0.5f
    val warm = androidx.compose.ui.graphics.lerp(scheme.surfaceContainerHigh, androidx.compose.ui.graphics.Color(0xFFE0853A), if (dark) 0.42f else 0.30f)
    val ink = if (dark) androidx.compose.ui.graphics.Color(0xFFFFE3CC) else androidx.compose.ui.graphics.Color(0xFF5A2C0C)
    androidx.compose.foundation.layout.Box(
        modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(warm, androidx.compose.ui.graphics.lerp(warm, androidx.compose.ui.graphics.Color(0xFFB4643A), 0.25f))))
    ) {
        Column(Modifier.padding(vertical = 14.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .combinedClickableCompat(onOpen, onLongClick)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(androidx.compose.ui.graphics.Color(0xFFB4643A)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White)
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(group.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = ink)
                    val line = buildList {
                        add(if (unread > 0) "$unread to read" else if (articles.isEmpty()) "Nothing saved yet" else "All read")
                        if (addedToday > 0) add("$addedToday added today")
                    }.joinToString(" · ")
                    Text(line, style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.8f))
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Open Saved", tint = ink)
            }
            if (articles.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(articles, key = { it.id }) { a ->
                        Column(Modifier.width(104.dp).clip(RoundedCornerShape(12.dp)).clickable { onOpenArticle(a.id) }) {
                            val picture = me.ash.reader.brief.reading.FeedContent.listImage(a.img, a.link) ?: me.ash.reader.brief.webview.LedeYouTube.thumbnail(a.link)
                            if (picture != null) {
                                me.ash.reader.ui.component.base.RYAsyncImage(
                                    modifier = Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(12.dp)),
                                    data = picture,
                                    contentScale = ContentScale.Crop,
                                )
                            } else {
                                Box(Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(12.dp)).background(scheme.surface.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = ink.copy(alpha = 0.5f))
                                }
                            }
                            Text(
                                a.title.replace(Regex("<[^>]+>"), "").trim(), // some feeds send HTML in titles
                                style = MaterialTheme.typography.labelSmall,
                                color = ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableCompat(onClick: () -> Unit, onLongClick: () -> Unit): Modifier =
    this.then(Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick))
