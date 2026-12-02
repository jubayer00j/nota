package app.nota.feature.reminders

import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * v1.0.1: the hand-off slot for the reminder dialog's two tone
 * pickers (the system ringtone picker and the audio-file picker),
 * held outside every composition — the ExportSaveStore pattern.
 *
 * Why: MainActivity registers the picker launchers once, at
 * activity level, because App Lock can re-lock while a picker is
 * open: the lock gate stops composing the nav shell entirely,
 * which disposes a dialog-owned rememberLauncherForActivityResult
 * registration before the result returns, and a pending result
 * under a disposed registration is orphaned — on v1.0.0 the
 * picked alarm tone (and the whole in-progress reminder) silently
 * vanished that way. The activity-level registration survives the
 * lock; this slot carries the launch call and the picked result
 * across the same boundary.
 *
 * In-memory only: a process death mid-picker drops the pending
 * pick — the dialog's DRAFT still survives that (see
 * [app.nota.data.reminders.PendingReminderStore]), only the tone
 * choice made inside the dead picker is lost, exactly like the
 * export save's posture.
 */
object ReminderTonePickStore {

    /** Which picker an outcome (or a cancellation) belongs to. */
    enum class Kind { RINGTONE, CUSTOM_FILE }

    /**
     * One delivered picker outcome, stamped with the note whose
     * reminder it belongs to and the delivery time — a dialog only
     * ever applies outcomes for its own note, and a fresh
     * (non-restored) dialog only applies outcomes delivered during
     * its own session.
     */
    sealed interface Outcome {
        val noteId: String
        val deliveredAtMillis: Long

        /** A tone was picked in the system ringtone picker. */
        data class RingtonePicked(
            override val noteId: String,
            override val deliveredAtMillis: Long,
            val uri: String,
            val displayName: String?,
        ) : Outcome

        /** The ringtone picker's "Silent" choice: 1.x falls back
         *  to the system default tone. */
        data class RingtoneSilent(
            override val noteId: String,
            override val deliveredAtMillis: Long,
        ) : Outcome

        /** An audio file was picked (persistable read permission
         *  already taken by the activity-level handler). */
        data class CustomFilePicked(
            override val noteId: String,
            override val deliveredAtMillis: Long,
            val uri: String,
            val displayName: String?,
        ) : Outcome

        /** The picker was dismissed without a choice. */
        data class Cancelled(
            override val noteId: String,
            override val deliveredAtMillis: Long,
            val kind: Kind,
        ) : Outcome
    }

    /** Installed by MainActivity once its launchers exist. */
    @Volatile
    var ringtoneLauncher: ((Intent) -> Unit)? = null

    /** Installed by MainActivity once its launchers exist. */
    @Volatile
    var customFileLauncher: ((Array<String>) -> Unit)? = null

    /** The note the in-flight pick belongs to, stamped onto the
     *  outcome by MainActivity's result handlers. */
    @Volatile
    private var inFlightNoteId: String? = null

    private val _outcome = MutableStateFlow<Outcome?>(null)
    val outcome: StateFlow<Outcome?> = _outcome.asStateFlow()

    /**
     * Hands [intent] to the activity-level ringtone launcher;
     * false when none is installed (no live activity) or the
     * launch itself failed, in which case the caller unstages its
     * draft and carries on as before.
     */
    fun launchRingtonePicker(noteId: String, intent: Intent): Boolean {
        val launcher = ringtoneLauncher ?: return false
        inFlightNoteId = noteId
        return runCatching {
            launcher(intent)
            true
        }.getOrDefault(false)
    }

    /** Same hand-off for the audio-file picker (audio only). */
    fun launchCustomFilePicker(noteId: String): Boolean {
        val launcher = customFileLauncher ?: return false
        inFlightNoteId = noteId
        return runCatching {
            launcher(arrayOf("audio/*"))
            true
        }.getOrDefault(false)
    }

    /** The note the in-flight pick was launched for, if any. */
    fun pendingNoteId(): String? = inFlightNoteId

    /** Called by MainActivity's result handlers. A newer delivery
     *  replaces an unconsumed older one — at most one pick is
     *  ever in flight. */
    fun deliver(outcome: Outcome) {
        _outcome.value = outcome
    }

    /** Atomically removes and returns the pending outcome, if
     *  any — exactly one consumer ever applies a pick. */
    @Synchronized
    fun takeOutcome(): Outcome? {
        val current = _outcome.value
        _outcome.value = null
        return current
    }
}
