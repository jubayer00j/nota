package app.nota.data.reminders

import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * One in-progress reminder edit, staged by the reminder dialog
 * immediately before it hands the user to an external activity —
 * the system ringtone picker, the audio-file picker, or the
 * exact-alarm settings screen (v1.0.1).
 *
 * Why this exists (the v1.0.0 device bug): with App Lock's
 * "Lock after = Immediately" (timeout 0), leaving for the ringtone
 * picker re-locks the app — the picker is a full-screen external
 * activity, so the process backgrounds and
 * [app.nota.data.security.AppLockManager] engages on return.
 * MainActivity then swaps the whole nav shell for the lock screen,
 * which destroys the NavController, the editor composition and
 * every `remember` the dialog held: the picked tone's result was
 * orphaned with its disposed launcher registration, and after
 * unlocking the user landed on a fresh shell at the notes list
 * with the half-set reminder simply gone. It reproduced on every
 * attempt.
 *
 * This is the [app.nota.data.attachments.PendingInsertStore] /
 * ExportSaveStore pattern applied to the reminder dialog: the
 * dialog stages a full snapshot of its in-progress values BEFORE
 * the detour; the tone pickers themselves are launched from
 * MainActivity (see
 * [app.nota.feature.reminders.ReminderTonePickStore]) so their
 * results survive the same swap; and after an unlock the nav
 * shell routes back into the note (PendingReminderResumer), where
 * the editor reopens the dialog seeded from this record.
 *
 * The record carries NO note content — only reminder settings
 * (times, repeat, tone) and the note's id. The tone URI/name are
 * the user's own media identifiers, not note text.
 */
data class PendingReminderRecord(
    val id: String = UUID.randomUUID().toString(),
    val accountId: String,
    val noteId: String,
    /** [ReminderAlertType] value (NOTIFICATION / PHONE_ALARM). */
    val alertType: String,
    /** The date picker's selected day (UTC-midnight millis), or
     *  null if the picker state had none. */
    val dateMillis: Long?,
    val hour: Int,
    val minute: Int,
    /** The dialog's repeat choice name: NONE / DAILY / WEEKLY /
     *  CUSTOM (the dialog's own enum, stored by name). */
    val repeatChoice: String,
    /** Day-of-week values (1 = Monday .. 7 = Sunday) for CUSTOM. */
    val customDays: List<Int> = emptyList(),
    /** [AlarmToneMode] value. */
    val toneMode: String,
    val toneUri: String? = null,
    val toneName: String? = null,
    val toneVibrate: Boolean = true,
    val stagedAtMillis: Long = System.currentTimeMillis(),
) {
    fun toJson(): String = JSONObject()
        .put("id", id)
        .put("accountId", accountId)
        .put("noteId", noteId)
        .put("alertType", alertType)
        .put("dateMillis", dateMillis ?: JSONObject.NULL)
        .put("hour", hour)
        .put("minute", minute)
        .put("repeatChoice", repeatChoice)
        .put("customDays", JSONArray(customDays))
        .put("toneMode", toneMode)
        .put("toneUri", toneUri ?: JSONObject.NULL)
        .put("toneName", toneName ?: JSONObject.NULL)
        .put("toneVibrate", toneVibrate)
        .put("stagedAtMillis", stagedAtMillis)
        .toString()

    companion object {
        fun parse(json: String): PendingReminderRecord? = try {
            val obj = JSONObject(json)
            val days = obj.optJSONArray("customDays")
            PendingReminderRecord(
                id = obj.getString("id"),
                accountId = obj.getString("accountId"),
                noteId = obj.getString("noteId"),
                alertType = obj.getString("alertType"),
                dateMillis = if (obj.isNull("dateMillis")) {
                    null
                } else {
                    obj.optLong("dateMillis")
                },
                hour = obj.optInt("hour", 0),
                minute = obj.optInt("minute", 0),
                repeatChoice = obj.optString("repeatChoice", "NONE"),
                customDays = if (days == null) {
                    emptyList()
                } else {
                    (0 until days.length()).map { days.optInt(it) }
                },
                toneMode = obj.optString("toneMode", AlarmToneMode.SYSTEM),
                toneUri = if (obj.isNull("toneUri")) {
                    null
                } else {
                    obj.optString("toneUri", "").takeIf { it.isNotEmpty() }
                },
                toneName = if (obj.isNull("toneName")) {
                    null
                } else {
                    obj.optString("toneName", "").takeIf { it.isNotEmpty() }
                },
                toneVibrate = obj.optBoolean("toneVibrate", true),
                stagedAtMillis = obj.optLong("stagedAtMillis", 0L),
            )
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * File-backed holder for the one in-flight reminder edit (v1.0.1).
 * Follows the [app.nota.data.attachments.PendingInsertStore]
 * pattern — an app-scoped holder whose state outlives the app-lock
 * gate's composition swap — and persists to disk, because the
 * failure mode includes the process dying inside the picker on a
 * low-memory device.
 *
 * Writes are synchronous ([stage] / [clear] complete before
 * returning) so a record staged immediately before a picker launch
 * is durable even if the process dies inside the picker. At most
 * one reminder edit is ever in flight (the dialog is modal), so a
 * single record suffices; staging a new one replaces the old.
 */
class PendingReminderStore(private val dir: File) {

    constructor(context: android.content.Context) : this(context.filesDir)

    private val file = File(dir, FILE_NAME)

    private val _state = MutableStateFlow<PendingReminderRecord?>(readFromDisk())
    val state: StateFlow<PendingReminderRecord?> = _state.asStateFlow()

    fun peek(): PendingReminderRecord? = _state.value

    @Synchronized
    fun stage(record: PendingReminderRecord) {
        writeToDisk(record)
        _state.value = record
    }

    @Synchronized
    fun clear() {
        file.delete()
        _state.value = null
    }

    /** Clears only when the staged record is still [id] — a newer
     *  staged edit is never retired by a stale consumer. */
    @Synchronized
    fun clearIf(id: String) {
        if (_state.value?.id == id) clear()
    }

    /** Clears only when the staged record belongs to [noteId] —
     *  the dialog/editor close paths retire their own note's draft
     *  without touching another note's. */
    @Synchronized
    fun clearForNote(noteId: String) {
        if (_state.value?.noteId == noteId) clear()
    }

    private fun readFromDisk(): PendingReminderRecord? = try {
        if (file.isFile) {
            PendingReminderRecord.parse(file.readText())
        } else {
            null
        }
    } catch (e: Exception) {
        null
    }

    private fun writeToDisk(record: PendingReminderRecord) {
        // Write-then-rename so a process death mid-write can never
        // leave a torn record behind: the reader sees the old
        // record or the new one, never half of either.
        val temp = File(dir, "$FILE_NAME.tmp")
        temp.writeText(record.toJson())
        if (!temp.renameTo(file)) {
            file.writeText(record.toJson())
            temp.delete()
        }
    }

    companion object {
        const val FILE_NAME = "pending_reminder.json"
    }
}
