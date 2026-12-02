package app.nota.data.reminders

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * v1.0.1: the staged reminder draft must survive process death —
 * that is the whole point of it (an App Lock re-lock during a
 * tone-picker detour disposes the dialog; on a low-memory device
 * the process can die in the picker too). Survival is proven the
 * only way it can happen on device: a brand-new store instance
 * over the same directory sees exactly what the previous instance
 * staged.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PendingReminderStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun record(
        id: String = "draft-1",
        accountId: String = "guest",
        noteId: String = "note-1",
    ) = PendingReminderRecord(
        id = id,
        accountId = accountId,
        noteId = noteId,
        alertType = ReminderAlertType.PHONE_ALARM,
        dateMillis = 1_799_913_600_000L,
        hour = 7,
        minute = 30,
        repeatChoice = "CUSTOM",
        customDays = listOf(1, 3, 5),
        toneMode = AlarmToneMode.CUSTOM,
        toneUri = "content://media/external/audio/media/42",
        toneName = "Morning Bell.mp3",
        toneVibrate = false,
        stagedAtMillis = 123_456L,
    )

    @Test
    fun stagedRecord_survivesNewInstanceOverSameDirectory() {
        val dir = tempFolder.newFolder("files")
        PendingReminderStore(dir).stage(record())

        val restored = PendingReminderStore(dir).peek()
        assertEquals(record(), restored)
    }

    @Test
    fun stagedRecord_withNullablesAndDefaults_roundTrips() {
        val dir = tempFolder.newFolder("files")
        val minimal = PendingReminderRecord(
            id = "draft-2",
            accountId = "guest",
            noteId = "note-9",
            alertType = ReminderAlertType.NOTIFICATION,
            dateMillis = null,
            hour = 21,
            minute = 5,
            repeatChoice = "NONE",
            toneMode = AlarmToneMode.SYSTEM,
            stagedAtMillis = 7L,
        )
        PendingReminderStore(dir).stage(minimal)

        assertEquals(minimal, PendingReminderStore(dir).peek())
    }

    @Test
    fun stage_replacesThePreviousRecord() {
        val dir = tempFolder.newFolder("files")
        val store = PendingReminderStore(dir)
        store.stage(record(id = "draft-1"))
        store.stage(record(id = "draft-2", noteId = "note-2"))

        assertEquals("draft-2", store.peek()?.id)
        assertEquals("draft-2", PendingReminderStore(dir).peek()?.id)
    }

    @Test
    fun clear_removesTheRecordAndTheFile() {
        val dir = tempFolder.newFolder("files")
        val store = PendingReminderStore(dir)
        store.stage(record())
        store.clear()

        assertNull(store.peek())
        assertNull(PendingReminderStore(dir).peek())
    }

    @Test
    fun clearIf_onlyClearsTheMatchingRecord() {
        val dir = tempFolder.newFolder("files")
        val store = PendingReminderStore(dir)
        store.stage(record(id = "draft-1"))

        store.clearIf("someone-else")
        assertEquals("draft-1", store.peek()?.id)

        store.clearIf("draft-1")
        assertNull(store.peek())
    }

    @Test
    fun clearForNote_onlyClearsThatNotesRecord() {
        val dir = tempFolder.newFolder("files")
        val store = PendingReminderStore(dir)
        store.stage(record(noteId = "note-1"))

        store.clearForNote("note-2")
        assertEquals("note-1", store.peek()?.noteId)

        store.clearForNote("note-1")
        assertNull(store.peek())
    }

    @Test
    fun corruptFile_readsAsNoRecord() {
        val dir = tempFolder.newFolder("files")
        File(dir, PendingReminderStore.FILE_NAME).writeText("{not json")
        assertNull(PendingReminderStore(dir).peek())
    }

    @Test
    fun recordJson_roundTripsThroughParse() {
        val parsed = PendingReminderRecord.parse(record().toJson())
        assertEquals(record(), parsed)
    }
}
