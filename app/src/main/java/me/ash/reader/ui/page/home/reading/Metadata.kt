package me.ash.reader.ui.page.home.reading

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.ash.reader.infrastructure.preference.LocalReadingFonts
import me.ash.reader.infrastructure.preference.LocalReadingTitleAlign
import me.ash.reader.infrastructure.preference.LocalReadingTitleBold
import me.ash.reader.infrastructure.preference.LocalReadingTitleUpperCase
import me.ash.reader.ui.ext.formatAsString
import me.ash.reader.ui.ext.requiresBidi
import me.ash.reader.brief.ui.applyTextDirection // Brief You
import java.util.Date
import androidx.compose.foundation.layout.Spacer
import me.ash.reader.brief.reading.EditionKicker
import me.ash.reader.brief.reading.EditionRuleAndByline
import me.ash.reader.brief.reading.LedeDateLine
import me.ash.reader.brief.reading.LedeSourceLine

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Metadata(
    feedName: String,
    title: String,
    publishedDate: Date,
    modifier: Modifier = Modifier,
    author: String? = null,
    readingMinutes: Int? = null, // Brief You
    compact: Boolean = false, // Lede (25 Dec): a notice, whose title is often a whole sentence
) {
    val context = LocalContext.current
    val titleBold = LocalReadingTitleBold.current
    val titleUpperCase = LocalReadingTitleUpperCase.current
    val titleAlign = LocalReadingTitleAlign.current.toTextAlign()
    val dateString =
        remember(publishedDate) { publishedDate.formatAsString(context, atHourMinute = true) }
    val fontFamily = LocalReadingFonts.current.asFontFamily(context)

    val titleUpperCaseString by remember { derivedStateOf { title.uppercase() } }


    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(12.dp)
    ) {
        // Lede (owner, 9 Dec, as in the agreed mock-up): the source (feed icon, feed name · author) above
        // the headline, then the headline, then one line with the date and time · reading time.
        // Lede (owner, 21 Dec, design round 3): Classic and E-ink open with the edition header; Expressive keeps its chips.
        val edition = me.ash.reader.brief.reading.editionLook()
        if (edition) EditionKicker(feedName, readingMinutes, titleAlign)
        else LedeSourceLine(feedName, author, titleAlign)
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = if (titleUpperCase.value) titleUpperCaseString else title,
            color = MaterialTheme.colorScheme.onSurface,
            style =
                (if (!compact) MaterialTheme.typography.headlineLarge else if (title.length > 60) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium)
                    .merge(
                        fontFamily = fontFamily,
                        fontWeight = if (titleBold.value) FontWeight.Bold else FontWeight.Medium,
                    )
                    .applyTextDirection(requiresBidi = title.requiresBidi()),
            textAlign = titleAlign,
        )
        if (edition) EditionRuleAndByline(feedName, author, publishedDate, titleAlign)
        else {
            Spacer(Modifier.padding(top = 10.dp))
            LedeDateLine(dateString, readingMinutes, titleAlign)
        }
    }
}
