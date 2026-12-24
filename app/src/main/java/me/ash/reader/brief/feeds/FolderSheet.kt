package me.ash.reader.brief.feeds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.brief.ui.SheetActions
import me.ash.reader.brief.ui.SheetDropDown
import me.ash.reader.brief.ui.SheetLine
import me.ash.reader.brief.ui.SheetTapRow
import me.ash.reader.domain.model.group.Group

/**
 * Lede (owner, 24 Dec: "in the folder option more you had proposed no repeats do that too"): how a folder's "More"
 * page was opened. From the folder's long-press box, which already has Colour and Icon, the page leaves them out.
 * Opened on its own (Saved, YouTube and Podcasts have no box; nor has any folder while the hold menu is off) it is
 * the only place for them, so it keeps them.
 */
object FolderMore {
    var fromCard by mutableStateOf(false)
}

/**
 * The rest of a folder's "More" page, in the feed sheet's pieces ([FeedSheetMix]): the three things it sets for every
 * feed in it on one line (each asks before it applies), AI titles as three segments, a drop-down to move its feeds
 * to another folder (which also asks first; it was a grid of boxes), then Clear articles and Delete.
 */
@Composable
fun FolderSheetMix(
    groupId: String?,
    onFullContent: () -> Unit,
    onBrowser: () -> Unit,
    onNotification: () -> Unit,
    /** The folders its feeds can move to. Empty: no line (the account cannot move feeds, or there is no other folder). */
    others: List<Group>,
    onMoveTo: (Group) -> Unit,
    clear: Pair<String, () -> Unit>,
    remove: Pair<String, () -> Unit>?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetTapRow(
            listOf(
                Triple(Icons.AutoMirrored.Outlined.Article, stringResource(R.string.sheet_full_content), onFullContent),
                Triple(Icons.Outlined.OpenInBrowser, stringResource(R.string.sheet_browser), onBrowser),
                Triple(Icons.Outlined.Notifications, stringResource(R.string.sheet_notify), onNotification),
            )
        )
        Spacer(Modifier.height(4.dp))

        if (!groupId.isNullOrEmpty()) AiTitlesLine("group:$groupId")

        if (others.isNotEmpty()) {
            val label = stringResource(R.string.lede_t_move_feeds)
            SheetLine(label) {
                SheetDropDown(
                    value = stringResource(R.string.lede_t_pick_a_folder),
                    options = others.map { it.name },
                    chosen = -1, // nothing is chosen until a folder is picked, and then the page asks first
                    onPick = { i -> others.getOrNull(i)?.let(onMoveTo) },
                    said = label,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        SheetActions(clear, remove)
    }
}
