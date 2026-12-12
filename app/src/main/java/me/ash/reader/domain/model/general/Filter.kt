package me.ash.reader.domain.model.general

import androidx.compose.material.icons.automirrored.outlined.Subject
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.filled.FiberManualRecord // Brief You (Lede)
import androidx.compose.material.icons.filled.Star // Brief You (Lede)
import androidx.compose.material.icons.automirrored.filled.Subject // Brief You (Lede)
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import me.ash.reader.R
import me.ash.reader.domain.model.general.Filter.Companion.All
import me.ash.reader.domain.model.general.Filter.Companion.Starred
import me.ash.reader.domain.model.general.Filter.Companion.Unread

/**
 * Indicates filter conditions.
 *
 * - [All]: all items
 * - [Unread]: unread items
 * - [Starred]: starred items
 */
class Filter private constructor(
    val index: Int,
    val iconOutline: ImageVector,
    val iconFilled: ImageVector,
) {

    fun isStarred(): Boolean = this == Starred
    fun isUnread(): Boolean = this == Unread
    fun isAll(): Boolean = this == All

    @Stable
    @Composable
    fun toName(): String = when (this) {
        Unread -> stringResource(R.string.unread)
        Starred -> stringResource(R.string.starred)
        else -> stringResource(R.string.all)
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Stable
    @Composable
    fun toDesc(important: Int): String = when (this) {
        Starred -> pluralStringResource(R.plurals.starred_desc, important, important)
        Unread -> pluralStringResource(R.plurals.unread_desc, important, important)
        else -> pluralStringResource(R.plurals.all_desc, important, important)
    }

    companion object {

        val Starred = Filter(
            index = 0,
            iconOutline = Icons.Outlined.StarOutline,
            iconFilled = Icons.Filled.Star, // Brief You (Lede): Filled when selected, Outlined otherwise
        )
        val Unread = Filter(
            index = 1,
            iconOutline = Icons.Outlined.FiberManualRecord,
            iconFilled = Icons.Filled.FiberManualRecord, // Brief You (Lede)
        )
        val All = Filter(
            index = 2,
            iconOutline = Icons.AutoMirrored.Outlined.Subject,
            iconFilled = Icons.AutoMirrored.Filled.Subject, // Brief You (Lede)
        )
        val values = listOf(Starred, Unread, All)
    }
}
