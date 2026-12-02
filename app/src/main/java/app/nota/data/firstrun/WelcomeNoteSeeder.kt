package app.nota.data.firstrun

import androidx.room.withTransaction
import app.nota.data.db.DatabaseProvider
import app.nota.data.db.NotaDatabase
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
 *   library can never be seeded after the fact. A restore whose
 *   archive held NO notes is the one exception to that signal —
 *   it moves neither the generation nor the count — so
 *   applyBackup also records a restore marker beside the
 *   database file, and a sync cycle that merges an existing
 *   Drive archive (even an empty one that changes nothing)
 *   records a sync marker the same way. A marked library never
 *   seeds (Codex R5, R6).
 *
 * One deliberate deferral: while Drive SYNC mode is on (a
 * device-global choice), an empty local library may be about to
 * be filled by a pull. A startup sync cycle needs no stored
 * grant to get one going: it can request consent and pull an
 * existing archive for the signed-in account, and its
 * ensureAccess writes the grant flag itself once it holds a
 * token — so the deferral keys on the MODE alone, never on the
 * grant (Codex R4). Seeding while a pull may be coming would
 * inject the welcome note into the synced library and push it
 * to the cloud copy, so the check returns WITHOUT latching the
 * flag: once the pull lands, the generation check above settles
 * the question permanently; if sync is turned off again, a
 * later launch may still seed.
 *
 * A second deferral of the same shape (Codex R7): while the
 * guest→account copy offer for the active account is still
 * unanswered AND the guest library holds notes, an accept —
 * possibly launches away — would copy the user's prior notes
 * into this empty account library, and a seed planted meanwhile
 * would end up sitting among them. The check mirrors
 * GuestMovePolicy.shouldOffer exactly (guest notes present, no
 * recorded outcome for the account) and likewise returns
 * WITHOUT latching: an accept settles it through the
 * generation, a decline frees a later launch to seed.
 *
 * The sync deferral applies to signed-in accounts only (Codex
 * R8): the guest library can never be a sync target — a cycle
 * returns immediately while signed out — so a guest is never
 * made to wait on the device-global mode. While sync stays on
 * the deferral is unconditional (Codex R9, resolved by R11): a
 * recorded sync base was considered as an exception for the
 * push-only first sync (Drive held no archive; this library
 * became it), but a past push proves nothing about the remote
 * NOW — another device can add notes to the archive at any
 * time, and seeding on stale evidence would plant ahead of
 * that pull and let the merge carry the seed into the other
 * device's library. No local witness can settle a remote fact,
 * so the never-inject rule wins: the deferral lasts until the
 * first completed cycle settles the question itself (a merge
 * sets the synced marker; pulled notes set the generation) or
 * sync is turned off. The cost is bounded and accepted: a
 * brand-new account that enables sync before writing anything
 * is treated as a synced library and gets no seed.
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
        if (provider.libraryRestored(accountId) || provider.librarySynced(accountId)) {
            // This library came from elsewhere: a backup restore
            // landed in it, or a sync cycle merged an existing
            // Drive archive into it — including the notes-empty
            // cases, which move neither the generation (its
            // triggers fire per row; a zero-row wipe fires none)
            // nor the count (Codex R5, R6). Both events record a
            // marker beside the database file; a library from
            // elsewhere is not a fresh install, so settle the
            // question for good.
            preferences.setWelcomeSeedDone(accountId)
            return
        }
        if (accountId != NotaDatabase.GUEST_ACCOUNT &&
            preferences.driveBackupModeNow() == PreferencesRepository.DRIVE_MODE_SYNC
        ) {
            // Sync-mode deferral (see the class doc): do not
            // latch — the pull, or sync being turned off, settles
            // this on a later launch. Signed-in accounts only
            // (Codex R8): a sync cycle cannot run for the guest
            // library at all (it returns immediately signed out),
            // so the guest seed must not wait on a mode it can
            // never act on. The deferral is unconditional while
            // sync is on (Codex R9/R11, see the class doc): no
            // local record can prove a pull is not coming, because
            // another device can add an archive — or notes to it —
            // at any time.
            return
        }
        if (accountId != NotaDatabase.GUEST_ACCOUNT &&
            preferences.getGuestMoveOutcome(accountId) == null &&
            guestNoteCount() > 0
        ) {
            // Guest-move deferral (Codex R7, see the class doc):
            // the guest→account copy offer for this account is
            // still unanswered and the guest library holds notes
            // an accept would copy in. Do not latch — the accept
            // lands notes (the generation settles it), and a
            // decline frees a later launch to seed.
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
        //
        // The restore/sync markers are re-read INSIDE the
        // transaction (Codex R10): an empty restore or a no-op
        // merge completing between the checks above and this
        // transaction moves neither note signal, but it does set
        // its marker — and a library that gained a marker in the
        // meantime is spoken for, so the plant is skipped (the
        // latch below still applies: the marker settles the
        // question permanently, exactly as the early check does).
        val noteDao = db.noteDao()
        val content = WelcomeNote.contentFor(locale)
        val pinnedRepository = NoteRepository(provider.pinnedTo(db, accountId))
        db.withTransaction {
            val fresh = !provider.libraryRestored(accountId) &&
                !provider.librarySynced(accountId) &&
                noteDao.getLibraryStampRow().writeGeneration == 0L &&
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

    /** Notes in the GUEST library, read the way the guest-move
     *  offer reads them (GuestLibraryTransfer.guestNoteCount):
     *  through an additional handle on the guest database. Only
     *  called for a signed-in account whose move offer is still
     *  unanswered. A read failure reads as zero — the same
     *  failure semantics as the offer's own evaluation, which
     *  would show no offer (and allow no accept) either. */
    private suspend fun guestNoteCount(): Int = runCatching {
        val guest = provider.openAdditional(NotaDatabase.GUEST_ACCOUNT)
        try {
            guest.noteDao().countAll()
        } finally {
            provider.closeAdditional(guest)
        }
    }.getOrDefault(0)
}
