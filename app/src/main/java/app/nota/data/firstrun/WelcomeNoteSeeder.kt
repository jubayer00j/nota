package app.nota.data.firstrun

import androidx.room.withTransaction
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
 * - the account's database must have been BORN in this build's
 *   era, proven by the persisted birth marker
 *   ([DatabaseProvider.databaseFileExistedAtBuild]): a build that
 *   finds no database file writes the marker at build time, so a
 *   fresh install stays provably fresh even if its first process
 *   dies before this seeder concludes, while any upgraded
 *   install's file — which necessarily predates the marker —
 *   marks it ineligible forever. That includes the one case the
 *   generation below cannot see: a library upgraded from schema 8
 *   or earlier whose notes were all permanently deleted before
 *   the upgrade, which MIGRATION_8_9 hands a write generation of
 *   zero and an empty table, exactly like a fresh install. The
 *   marker is the surviving evidence of that prior use;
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
 * The account is pinned for the whole operation, the import
 * engine's discipline (Codex R1): the (accountId, database) pair
 * is captured inside the provider's switch monitor — a tiny
 * non-suspending read, so the pair is consistent — every check
 * then reads the captured instance, and the plant goes through a
 * repository over [DatabaseProvider.pinnedTo], bound to that same
 * instance. A sign-in or sign-out landing mid-check therefore
 * cannot redirect the plant into another account's library: at
 * worst it closes the captured instance first, the plant fails,
 * and the caller's runCatching swallows it — that account is
 * simply considered again at the next process start.
 *
 * And the freshness reads + the plant are ATOMIC (Codex R3):
 * both run inside one Room transaction on the pinned database,
 * so a note the user creates concurrently either commits before
 * the reads (seen — no seed), commits after the plant (the seed
 * was legitimately first in an empty library), or collides with
 * the transaction and rolls the plant back, to be settled by the
 * generation at the next process start. The seed can never land
 * in a library that was already non-empty when it committed.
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
    private val preferences: PreferencesRepository,
    private val locale: Locale = Locale.getDefault(),
) {

    suspend fun seedIfFreshInstall() {
        // Capture the (account, database) pair atomically: both
        // are published under the switch monitor (switchTo is
        // @Synchronized), and this block never suspends, so the
        // pair can never straddle a switch.
        val (accountId, db) = synchronized(provider) {
            provider.accountId.value to provider.current
        }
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
        // Atomic freshness + plant (Codex R3, see the class doc):
        // the evidence reads and the insert share one transaction
        // on the pinned database, and the pinned repository's own
        // upsert transaction nests into it. Either outcome —
        // planted, or the library proved it has/had notes — is a
        // conclusion, so the flag latches when the transaction
        // returns; a rollback throws past the latch and the next
        // process start retries against settled evidence.
        val noteDao = db.noteDao()
        val content = WelcomeNote.contentFor(locale)
        val pinnedRepository = NoteRepository(provider.pinnedTo(db, accountId))
        db.withTransaction {
            val fresh = noteDao.getLibraryStampRow().writeGeneration == 0L &&
                noteDao.countAll() == 0
            if (fresh) {
                pinnedRepository.createRichNote(
                    title = content.title,
                    contentHtml = content.contentHtml,
                )
            }
        }
        preferences.setWelcomeSeedDone(accountId)
    }
}
