package me.ash.reader.brief.eink

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ash.reader.domain.model.article.ArticleWithFeed

/**
 * Lede: the E-ink look's list (roadmap item 17). Rows are split by hairline rules instead of cards,
 * and the first story of the list is a newspaper-style hero: the picture full width, the feed in
 * small capitals, a big serif headline and the opening lines.
 */
object PaperList {
    val on: Boolean get() = me.ash.reader.brief.ui.style.BriefStyle.paper
}

/** A hairline rule between rows. */
@Composable
fun PaperRule() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
        modifier = Modifier.padding(horizontal = 24.dp),
    )
}

/** The hero for the first story. */
@Composable
fun PaperHero(item: ArticleWithFeed, onClick: () -> Unit) {
    val a = item.article
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        a.img?.takeIf { it.isNotBlank() }?.let { img ->
            me.ash.reader.ui.component.base.RYAsyncImage(
                // Lede (phone test, 9 Dec): 200 dp tall on a phone as before; elsewhere the phone's shape (about 16:9), so a
                // narrow pane doesn't cut the sides off and a wide list isn't a thin strip.
                modifier = Modifier.fillMaxWidth().then(
                    if (me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current.isCompact && !me.ash.reader.brief.ui.adaptive.LedeListAlone.twoPanes) Modifier.height(200.dp)
                    else Modifier.heightIn(max = 360.dp).aspectRatio(16f / 9f)
                ),
                data = img,
                contentScale = ContentScale.Crop,
            )
        }
        Text(
            item.feed.name.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            a.title,
            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
        if (a.shortDescription.isNotBlank()) {
            Text(
                a.shortDescription,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Serif),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
    HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 24.dp))
}
