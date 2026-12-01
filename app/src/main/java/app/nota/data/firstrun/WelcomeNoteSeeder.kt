package app.nota.data.firstrun

import app.nota.data.db.DatabaseProvider
import app.nota.data.preferences.PreferencesRepository
import app.nota.data.repository.NoteRepository
import java.util.Locale

/**
 * First-run polish: plants the [WelcomeNote] seed in a GENUINELY
 * fresh library — once, and only there.
 *
 * "Genuinely fresh" is decided from evidence the library itself
 * keeps, never from the note list merely looking empty:
 *
 * - the per-account done flag in preferences (device-local, never
 *   backed up — the same store as every other standing choice) is
 *   latched the first time this runs to a conclusion for an
 *   account, so a user who deletes the seed — or deletes every
 *   note — never sees it planted again;
 * - the account's database FILE must not have existed when this
 *   process first built it ([DatabaseProvider.databaseFileExistedAtBuild]).
 *   A fresh install's file cannot exist yet; any upgraded
 *   install's file necessarily does — including the one case the
 *   generation below cannot see: a library upgraded from schema 8
 *   or earlier whose notes were all permanently deleted before
 *   the upgrade, which MIGRATION_8_9 hands a write generation of
 *   zero and an empty table, exactly like a fresh install. The
 *   file's age is the surviving evidence of that prior use;
 * - the library write generation (schema v9's `library_meta`
 *   counter, bumped by SQLite triggers on ANY notes insert /
 *   update / delete) must still be zero, and the notes table must
 *   be empty. Any library that has — or ever had — notes fails
 *   this: a backup restore, a sync apply, an import and the
 *   guest→account copy all write notes, so a restored or synced
 *   library can never be seeded after the fact.
 *
 * One deliberate deferral: while Drive SYNC is armed for the
 * active account (sync mode on + this device holds the account's
 * grant), an empty local library may be moments away from a pull
 * that fills it. Seeding then would inject the welcome note into
 * the synced library and push it to the cloud copy, so the check
 * returns WITHOUT latching the flag: once the pull lands, the
 * generation check above settles the question permanently; if
 * sync is turned off again, a later launch may still seed.
 *
 * The whole check-and-plant runs inside `synchronized(provider)`
 * — the same monitor [DatabaseProvider.switchTo] holds — so the
 * account it checks is the account it plants into: no sign-in or
 * sign-out can swap the active database between the freshness
 * evidence and the insert (the repository resolves the provider's
 * current database at call time). The work inside is a handful of
 * fast reads and one small insert, so holding the switch off for
 * its duration is imperceptible.
 *
 * The seed itself is an ordinary note, created through
 * [NoteRepository.createRichNote] — same FTS row, same word
 * count, same everything as a note the user typed. Nothing about
 * the note is marked or special; only the preferences flag
 * remembers that seeding happened, and it lives outside the note.
 *
 * Runs once per process start from NotaApplication (the
 * backfillLinksIfNeeded pattern) against the ACTIVE account's
 * database — the one the DI graph seeded from the persisted
 * sign-in. A database first opened by an in-session account
 * switch is considered at the next process start, under the same
 * evidence rules.
 */
class WelcomeNoteSeeder(
    private val provider: DatabaseProvider,
    private val repository: NoteRepository,
    private val preferences: PreferencesRepository,
    private val locale: Locale = Locale.getDefault(),
) {

    suspend fun seedIfFreshInstall() {
        // Pin the account for the whole operation (see the class
        // doc): switchTo holds this same monitor, so the active
        // database cannot change under the check or the insert.
        synchronized(provider) {
            seedIfFreshInstallPinned()
        }
    }

    private suspend fun seedIfFreshInstallPinned() {
        val accountId = provider.accountId.value
        if (preferences.isWelcomeSeedDone(accountId)) return
        if (provider.databaseFileExistedAtBuild(accountId)) {
            // The file predates this build's first run in this
            // process: an upgraded install, never a fresh one.
            // Latch — it can never become eligible later.
            preferences.setWelcomeSeedDone(accountId)
            return
        }
        if (preferences.driveBackupModeNow() == PreferencesRepository.DRIVE_MODE_SYNC &&
            preferences.getDriveGrant(accountId)
        ) {
            // Sync-armed deferral (see the class doc): do not
            // latch — the pull, or sync being turned off, settles
            // this on a later launch.
            return
        }
        val noteDao = provider.current.noteDao()
        val hasOrHadNotes = noteDao.getLibraryStampRow().writeGeneration > 0 ||
            noteDao.countAll() > 0
        if (hasOrHadNotes) {
            preferences.setWelcomeSeedDone(accountId)
            return
        }
        val content = WelcomeNote.contentFor(locale)
        repository.createRichNote(title = content.title, contentHtml = content.contentHtml)
        preferences.setWelcomeSeedDone(accountId)
    }
}
