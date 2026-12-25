package me.ash.reader.brief.reading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.brief.readlater.ReadLater
import me.ash.reader.brief.ui.OutlinedButton
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.infrastructure.preference.LocalReadingTextHorizontalPadding
import me.ash.reader.ui.page.adaptive.ReaderState

/**
 * Lede (25 Dec): a feed made from a page gives no more than the headline, as some others do. With the full article
 * switched off such a story was an empty page; it says so now, with the way back. [plays]: an episode or a video, whose
 * player is the story. (A saved page has a card of its own, [me.ash.reader.brief.readlater.LinkOnlyCard].)
 */
@Composable
fun OnlyHeadline(state: ReaderState, story: ArticleWithFeed?, plays: Boolean, onFull: () -> Unit) {
    val text = (state.content as? ReaderState.Description)?.content ?: return
    if (plays || story == null || story.article.id != state.articleId || ReadLater.isSavedFeed(story.feed)) return
    if (remember(text) { FeedContent.hasSomething(text) }) return
    Column(
        Modifier.fillMaxWidth().padding(horizontal = LocalReadingTextHorizontalPadding.current.dp).padding(top = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.lede_t_only_the_headline), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = onFull) { Text(stringResource(R.string.lede_t_open_the_full_article)) }
    }
}
