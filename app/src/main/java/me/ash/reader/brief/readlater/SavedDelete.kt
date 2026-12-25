package me.ash.reader.brief.readlater

import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.motion.ledeToast
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.domain.model.article.ArticleWithFeed

/**
 * Lede (owner, 24 Dec: "a way to delete a single saved article"): a saved page could only leave with every other
 * page of the Saved list ("Clear articles"). The story's hold menu now ends with "Delete this saved page", for a page
 * of the Saved or For you list only. It asks once more in the same place ("Tap again to delete"), since a deleted
 * page is gone for good; closing the menu instead deletes nothing.
 */
object SavedDelete {
    /** Whether the menu offers it: only for a page of the Saved or For you list. */
    fun offered(articleWithFeed: ArticleWithFeed): Boolean = ReadLater.isSavedFeed(articleWithFeed.feed)

    /** The two taps: the first only arms it, the second deletes. */
    fun deletesOn(tap: Int): Boolean = tap >= 2

    /** Deletes the page and says so; the list follows by itself. Outlives the menu that asked. */
    fun run(context: Context, articleId: String) {
        val app = context.applicationContext
        MainScope().launch {
            val gone = runCatching {
                EntryPointAccessors.fromApplication(app, ReadLaterEntryPoint::class.java).readLater().delete(articleId)
            }.getOrDefault(false)
            if (gone) ledeToast(app, app.getString(R.string.lede_t_saved_page_deleted))
        }
    }
}

@Composable
fun SavedDeleteMenuItem(articleWithFeed: ArticleWithFeed, iconSize: DpSize, onItemClick: (() -> Unit)?) {
    if (!SavedDelete.offered(articleWithFeed)) return
    val context = LocalContext.current
    var taps by remember(articleWithFeed.article.id) { mutableStateOf(0) }
    val label = stringResource(if (taps == 0) R.string.lede_t_delete_this_saved_page else R.string.lede_t_tap_again_to_delete)
    val red = MaterialTheme.colorScheme.error
    HorizontalDivider()
    DropdownMenuItem(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }, // "Tap again to delete" is spoken when it comes
        text = { Text(label, color = red) },
        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(iconSize), tint = red) },
        onClick = {
            taps++
            if (SavedDelete.deletesOn(taps)) {
                SavedDelete.run(context, articleWithFeed.article.id)
                onItemClick?.invoke()
            } else LedeHaptics.tap()
        },
    )
}
