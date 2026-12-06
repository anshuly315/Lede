package me.ash.reader.brief.ui.style

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.ui.page.home.flow.ArticleItem
import me.ash.reader.ui.page.settings.color.flow.generateArticleWithFeedPreview

/**
 * Lede: List defaults' preview, one article drawn with the current choices. It stays pinned at the
 * top while the settings under it scroll, so every change shows at once.
 */
@Composable
fun PinnedArticlePreview(behind: Color) {
    val preview = generateArticleWithFeedPreview()
    val article = preview.article
    Box(Modifier.fillMaxWidth().background(behind).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Box(
            Modifier.fillMaxWidth().heightIn(min = 72.dp, max = 190.dp) // Lede (6 Dec evening): as tall as the chosen layout needs (Social was cut off)
                .clip(RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card))
                .background(MaterialTheme.colorScheme.surface)
                .clipToBounds(),
        ) {
            ArticleItem(
                modifier = Modifier,
                feedName = preview.feed.name,
                feedIconUrl = preview.feed.icon,
                title = article.title,
                shortDescription = article.shortDescription,
                timeString = article.dateString,
                imgData = R.drawable.animation,
                isStarred = article.isStarred,
                isUnread = article.isUnread,
                onClick = {},
                onLongClick = null,
            )
        }
    }
}
