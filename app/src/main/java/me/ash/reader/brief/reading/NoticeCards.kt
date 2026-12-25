package me.ash.reader.brief.reading

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.text.format.Formatter
import me.ash.reader.R
import me.ash.reader.brief.documents.DocumentActivity
import me.ash.reader.brief.documents.DocumentFiles
import me.ash.reader.brief.feeds.PageStories
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.Group
import me.ash.reader.brief.ui.groupShape
import me.ash.reader.brief.ui.openOrSay
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle

/** Filled in Expressive; an outline in Classic and an ink line in E-ink, as every card of theirs. */
@Composable
internal fun noticeFill(): Color =
    if (BriefStyle.paper || BriefStyle.design == DesignStyle.Classic) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer

@Composable
internal fun noticeEdge(): BorderStroke? = when {
    BriefStyle.paper -> BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface)
    BriefStyle.design == DesignStyle.Classic -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    else -> null
}

private val LAST_DAY = Regex("(?i)\\b(last|end|closing|due)\\b|deadline|अंतिम")

/** What the list said of a notice, as a small table: its number, its dates, its department. */
@Composable
fun NoticeFacts(facts: List<Notice.Fact>, modifier: Modifier = Modifier) {
    if (facts.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(Corner.Card), color = noticeFill(), border = noticeEdge(), modifier = modifier.fillMaxWidth()) {
        Column {
            facts.forEachIndexed { i, fact ->
                if (i > 0) HorizontalDivider(color = if (BriefStyle.paper) scheme.onSurface else scheme.outlineVariant)
                // The day it closes is what most readers look for.
                val weight = if (LAST_DAY.containsMatchIn(fact.name)) FontWeight.Bold else null
                val line = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).semantics(mergeDescendants = true) {}
                if (fact.name.isBlank() || fact.words.length > 90) Column(line) {
                    if (fact.name.isNotBlank()) Text(fact.name, style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                    Text(fact.words, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface, fontWeight = weight)
                } else Row(line, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(fact.name, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, modifier = Modifier.weight(0.4f))
                    Text(fact.words, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface, fontWeight = weight, modifier = Modifier.weight(0.6f))
                }
            }
        }
    }
}

/** The papers of a notice, a button each: a PDF opens in Lede, anything else where links open. */
@Composable
fun NoticePapers(papers: List<Notice.Paper>, title: String, modifier: Modifier = Modifier) {
    if (papers.isEmpty()) return
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val scheme = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Group.Gap)) {
        papers.forEachIndexed { i, paper ->
            val pdf = PageStories.isPaper(paper.link)
            val type = if (pdf) "PDF" else PageStories.documentType(paper.link)
            val name = paper.name.removeSuffix("($type)").trim()
            // Known once it has been opened before.
            val size = remember(paper.link) { if (pdf) runCatching { DocumentFiles.of(context).kept(paper.link)?.length() }.getOrNull() else null }
            Surface(
                onClick = {
                    if (pdf) DocumentActivity.open(context, paper.link, if (name == paper.name) name else title)
                    else context.openOrSay { uri.openUri(paper.link) }
                },
                shape = groupShape(i, papers.size), color = noticeFill(), border = noticeEdge(), modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (pdf) Icons.Outlined.PictureAsPdf else if (type != null) Icons.Outlined.Description else Icons.Outlined.Language, null, tint = scheme.primary)
                    Column(Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface, maxLines = 4, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOfNotNull(type ?: stringResource(R.string.lede_t_notice_page), size?.let { Formatter.formatShortFileSize(context, it) }).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                        )
                    }
                    Icon(if (pdf) Icons.AutoMirrored.Outlined.KeyboardArrowRight else Icons.AutoMirrored.Outlined.OpenInNew, null, tint = scheme.onSurfaceVariant)
                }
            }
        }
    }
}
