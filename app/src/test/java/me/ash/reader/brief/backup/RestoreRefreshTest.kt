package me.ash.reader.brief.backup

import me.ash.reader.brief.backup.BackupService.Part
import me.ash.reader.brief.backup.BackupService.RestoreResult
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lede (owner, 24 Dec: "one automatic refresh after a restore"): a refresh is started only when the restore really
 * brought feeds. A restore whose feeds part failed, or that had no feeds part, starts nothing.
 */
class RestoreRefreshTest {
    @Test fun feedsRestored_askForARefresh() {
        assertTrue(RestoreResult(restored = listOf(Part.Filters, Part.Subscriptions, Part.Settings), failed = emptyList()).broughtFeeds)
    }

    @Test fun feedsFailed_orNotInTheFile_askForNone() {
        assertFalse(RestoreResult(restored = listOf(Part.Settings), failed = listOf(Part.Subscriptions)).broughtFeeds)
        assertFalse(RestoreResult(restored = listOf(Part.Filters, Part.Settings), failed = emptyList()).broughtFeeds)
        assertFalse(RestoreResult(restored = emptyList(), failed = emptyList()).broughtFeeds)
    }
}
