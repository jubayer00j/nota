package app.nota.feature.reminders

import app.nota.data.reminders.AlarmToneMode
import app.nota.data.reminders.PendingReminderRecord
import app.nota.data.reminders.ReminderAlertType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * v1.0.1: the return-routing decisions for a staged reminder
 * draft, unit-proven (the nav shell's wiring is a thin
 * LaunchedEffect over these). Mirrors the PendingInsertResumer
 * test contract: never while locked, never for another account,
 * never when already in the note, exactly once per record per
 * unlock.
 */
class PendingReminderResumerTest {

    private fun record(
        id: String = "draft-1",
        accountId: String = "guest",
        noteId: String = "note-1",
    ) = PendingReminderRecord(
        id = id,
        accountId = accountId,
        noteId = noteId,
        alertType = ReminderAlertType.NOTIFICATION,
        dateMillis = null,
        hour = 9,
        minute = 0,
        repeatChoice = "NONE",
        toneMode = AlarmToneMode.SYSTEM,
        stagedAtMillis = 1L,
    )

    @Test
    fun routesToTheRecordNote_whenUnlockedAndElsewhere() {
        val resumer = PendingReminderResumer()
        assertEquals(
            "note-1",
            resumer.onState(
                locked = false,
                record = record(),
                currentAccountId = "guest",
                currentNoteId = null,
            ),
        )
    }

    @Test
    fun neverRoutesWhileLocked_andReArmsAfterUnlock() {
        val resumer = PendingReminderResumer()
        assertNull(
            resumer.onState(
                locked = true,
                record = record(),
                currentAccountId = "guest",
                currentNoteId = null,
            ),
        )
        // The locked call re-arms: the same record routes once
        // the session is unlocked.
        assertEquals(
            "note-1",
            resumer.onState(
                locked = false,
                record = record(),
                currentAccountId = "guest",
                currentNoteId = null,
            ),
        )
    }

    @Test
    fun neverRoutesForAnotherAccount() {
        val resumer = PendingReminderResumer()
        assertNull(
            resumer.onState(
                locked = false,
                record = record(accountId = "someone-else"),
                currentAccountId = "guest",
                currentNoteId = null,
            ),
        )
    }

    @Test
    fun neverRoutesWhenAlreadyInsideTheNote() {
        val resumer = PendingReminderResumer()
        assertNull(
            resumer.onState(
                locked = false,
                record = record(),
                currentAccountId = "guest",
                currentNoteId = "note-1",
            ),
        )
    }

    @Test
    fun routesExactlyOncePerRecordPerUnlock() {
        val resumer = PendingReminderResumer()
        val draft = record()
        assertEquals(
            "note-1",
            resumer.onState(false, draft, "guest", null),
        )
        // The user backed out of the routed editor: no second yank.
        assertNull(resumer.onState(false, draft, "guest", null))
        // A fresh lock/unlock cycle re-arms the same record.
        assertNull(resumer.onState(true, draft, "guest", null))
        assertEquals(
            "note-1",
            resumer.onState(false, draft, "guest", null),
        )
    }

    @Test
    fun aNewRecordRoutesImmediately() {
        val resumer = PendingReminderResumer()
        assertEquals(
            "note-1",
            resumer.onState(false, record(id = "draft-1"), "guest", null),
        )
        assertEquals(
            "note-1",
            resumer.onState(false, record(id = "draft-2"), "guest", null),
        )
    }

    @Test
    fun noRecord_noRoute_andClearsTheSurfacedMark() {
        val resumer = PendingReminderResumer()
        val draft = record()
        assertEquals(
            "note-1",
            resumer.onState(false, draft, "guest", null),
        )
        assertNull(resumer.onState(false, null, "guest", null))
        // The record is gone and (hypothetically) back: treated
        // as a fresh surface, not a repeat.
        assertEquals(
            "note-1",
            resumer.onState(false, draft, "guest", null),
        )
    }
}
