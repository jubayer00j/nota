package app.nota.feature.reminders

import app.nota.data.reminders.PendingReminderRecord

/**
 * Decides when a staged reminder draft should ROUTE the user back
 * into its note (v1.0.1) — the
 * [app.nota.feature.editor.PendingInsertResumer] pattern applied
 * to [app.nota.data.reminders.PendingReminderStore].
 *
 * The nav shell feeds it every (locked, record, account, current
 * route) change; [onState] returns the note id to navigate to, or
 * null:
 *
 * - NEVER while locked (nothing surfaces before a successful
 *   unlock; the record predates the lock and says nothing about
 *   note content, but the routing itself is an unlocked-session
 *   act);
 * - NEVER for a record staged by another account (the shell
 *   clears those instead — the note lives in another library);
 * - NEVER when the user is already inside that note's editor (the
 *   editor consumes the record itself and reopens the dialog);
 * - EXACTLY ONCE per record per unlocked session: if the user
 *   backs out of the routed editor without the dialog reopening,
 *   the shell does not yank them back in. A NEW record (a
 *   different id) fires again immediately; a fresh unlock re-arms
 *   the same record.
 *
 * One instance lives for one unlocked session (the nav shell is
 * only composed while unlocked), which is what makes "once per
 * unlock" structural rather than timestamped.
 */
class PendingReminderResumer {

    /** Id of the record already surfaced this session. */
    private var surfacedRecordId: String? = null

    /**
     * @param currentNoteId the note id of the current route when
     *   the user is inside a note editor, else null.
     * @return the note id to route to, or null for no routing.
     */
    fun onState(
        locked: Boolean,
        record: PendingReminderRecord?,
        currentAccountId: String,
        currentNoteId: String?,
    ): String? {
        if (locked) {
            // A fresh unlock may surface the record again.
            surfacedRecordId = null
            return null
        }
        if (record == null) {
            surfacedRecordId = null
            return null
        }
        if (record.accountId != currentAccountId) return null
        if (currentNoteId == record.noteId) return null
        if (surfacedRecordId == record.id) return null
        surfacedRecordId = record.id
        return record.noteId
    }
}
