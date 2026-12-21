package me.ash.reader.brief.readlater

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.ui.ext.openURL

/**
 * Lede (owner, 21 Dec, board 4 item 2): a saved page whose site refused the fetch has no text, so the reader was an
 * empty page (seen on the phone with a New York Times link). The reader now says why and offers the page itself.
 * The list opens such a page directly; this card is for every other way in (the Front page, Up next, a shortcut).
 */
@Composable
fun LinkOnlyCard(articleWithFeed: ArticleWithFeed?) {
    val a = articleWithFeed ?: return
    if (!ReadLater.isLinkOnly(a.feed, a.article)) return
    val context = LocalContext.current
    val site = runCatching { java.net.URI(a.article.link).host.removePrefix("www.") }.getOrNull() ?: "The site"
    val paper = me.ash.reader.brief.ui.style.BriefStyle.paper
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card)
    androidx.compose.material3.Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = shape,
        color = if (paper) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (paper) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface) else null,
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Lede couldn't load this page", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                "$site didn't let Lede fetch the text, so only the link was saved. It opens here over Lede, as the site shows it; your own sign-in to the site works there.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            me.ash.reader.brief.ui.Button(onClick = { context.openURL(a.article.link, OpenLinkPreference.CustomTabs) }) { Text("Open the page") }
        }
    }
}
