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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import me.ash.reader.brief.ui.Corner

/**
 * Lede: List defaults' preview: two articles drawn with the current choices (owner, 7 Dec: one
 * wasn't enough to show Social, Audio, Video and Pictures), side by side for Pictures. It stays pinned
 * at the top while the settings under it scroll, so every change shows at once.
 */
@Composable
fun PinnedArticlePreview(behind: Color) {
    val preview = generateArticleWithFeedPreview()
    val article = preview.article
    val pictures = BriefLook.mode == ListMode.Pictures
    @Composable
    fun one(i: Int, modifier: Modifier) {
        ArticleItem(
            modifier = modifier,
            feedName = preview.feed.name,
            feedIconUrl = preview.feed.icon,
            title = if (i == 0) article.title else "A second story, to show how the list runs on",
            shortDescription = if (i == 0) article.shortDescription else "Two rows show the spacing between stories and how each layout repeats.",
            timeString = article.dateString,
            imgData = R.drawable.animation,
            articleId = "lede-preview-$i", // Lede (8 Dec): so the Audio layout draws its row here too
            isStarred = i == 0 && article.isStarred,
            isUnread = i == 1,
            onClick = {},
            onLongClick = null,
        )
    }
    Box(Modifier.fillMaxWidth().background(behind).padding(start = 16.dp, end = 16.dp, top = 8.dp)) {
        Box(
            Modifier.fillMaxWidth().heightIn(max = 300.dp)
                .clip(RoundedCornerShape(Corner.Card))
                .background(MaterialTheme.colorScheme.surface)
                .clipToBounds(),
        ) {
            if (pictures) Row {
                one(0, Modifier.weight(1f)); one(1, Modifier.weight(1f))
            } else Column {
                one(0, Modifier); one(1, Modifier)
            }
        }
    }
}
