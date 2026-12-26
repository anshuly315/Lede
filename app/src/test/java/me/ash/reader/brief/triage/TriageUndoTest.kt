package me.ash.reader.brief.triage

import org.junit.Assert.assertEquals
import org.junit.Test

/** Lede (audit, 26 Dec, F66): taking a Triage card back puts the story as it was before the card. */
class TriageUndoTest {
    @Test fun aStarFromBeforeTriageStays() {
        assertEquals(false, takesStarBack(TriageAction.Save, wasStarred = true))
        assertEquals(true, takesStarBack(TriageAction.Save, wasStarred = false))
        assertEquals(false, takesStarBack(TriageAction.Read, wasStarred = false))
    }

    @Test fun onlyWhatWasUnreadBecomesUnreadAgain() {
        for (action in listOf(TriageAction.Read, TriageAction.Open, TriageAction.Save)) {
            assertEquals(action.name, true, makesUnreadAgain(action, wasUnread = true))
            assertEquals(action.name, false, makesUnreadAgain(action, wasUnread = false))
        }
        assertEquals(false, makesUnreadAgain(TriageAction.Skip, wasUnread = true))
    }
}
