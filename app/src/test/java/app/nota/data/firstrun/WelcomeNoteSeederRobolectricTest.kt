package app.nota.data.firstrun

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import app.nota.data.attachments.AttachmentStore
import app.nota.data.auth.GuestMovePolicy
import app.nota.data.backup.BackupRepository
import app.nota.data.backup.RestoreMode
import app.nota.data.db.DatabaseProvider
import app.nota.data.db.FolderEntity
import app.nota.data.db.NotaDatabase
import app.nota.data.db.installLibraryMeta
import app.nota.data.preferences.PreferencesRepository
import app.nota.data.repository.NoteRepository
import app.nota.data.sync.SyncStore
import app.nota.data.templates.TemplateRepository
import java.io.File
import java.nio.file.Files
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * First-run polish: the welcome seed's planting rules.
 *
 * The seeder may plant exactly once per library, and only into a
 * library that is genuinely fresh — empty AND never written to
 * AND not an upgraded install (a pre-existing database file is
 * never fresh, which is what keeps a pre-v9 library that had
 * deleted all its notes — generation zeroed by its migration —
 * from being seeded). These tests pin the promises: (a) a fresh
 * empty database
 * gets the seed, as an ordinary searchable note; (b) a library
 * with notes, a library that HAD notes, and a library filled by
 * a real backup restore never do; (c) deleting the seed does not
 * resurrect it; (d) the seed's language follows the device
 * locale (Bengali for bn, English otherwise). The sync-armed
 * deferral is pinned too: while a sync pull may be about to fill
 * an empty library, nothing is planted and nothing is latched.
 *
 * Harness: in-memory Room per stack (the
 * NoteRepositoryRobolectricTest pattern; DatabaseProvider.forDatabase
 * installs the library-meta generation machinery a prebuilt
 * database otherwise lacks) plus a scratch preferences store per
 * test (the PreferencesScreenshotProtectionTest pattern), so no
 * state leaks between tests or into the app store.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WelcomeNoteSeederRobolectricTest {

    private val dbs = mutableListOf<NotaDatabase>()

    private companion object {
        const val TEST_UID = "uid-first-run-test"
    }

    @After
    fun tearDown() {
        dbs.forEach { it.close() }
    }

    private fun scratchPreferences(): PreferencesRepository {
        val dir = Files.createTempDirectory("nota-seed-prefs").toFile()
        val store = PreferenceDataStoreFactory.create(
            produceFile = { File(dir, "nota_preferences.preferences_pb") },
        )
        return PreferencesRepository(store)
    }

    private inner class Stack(locale: Locale = Locale.US) {
        val context = RuntimeEnvironment.getApplication()
        val db: NotaDatabase = Room.inMemoryDatabaseBuilder(context, NotaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
            .also { dbs += it }
        val provider: DatabaseProvider = DatabaseProvider.forDatabase(context, db)
        val repository = NoteRepository(provider)
        val preferences: PreferencesRepository = scratchPreferences()
        val seeder = WelcomeNoteSeeder(provider, preferences, locale)
        val backup = BackupRepository(
            context,
            provider,
            TemplateRepository(context),
            AttachmentStore(context, provider),
        )
    }

    /** A signed-in account's stack: same harness as [Stack], but
     *  the provider's active account is [TEST_UID] (the raw
     *  constructor + explicit installLibraryMeta are what
     *  forDatabase does for the guest). */
    private inner class AccountStack(locale: Locale = Locale.US) {
        val context = RuntimeEnvironment.getApplication()
        val db: NotaDatabase = Room.inMemoryDatabaseBuilder(context, NotaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
            .also { dbs += it }
        val provider: DatabaseProvider
        val preferences: PreferencesRepository = scratchPreferences()
        val seeder: WelcomeNoteSeeder

        init {
            installLibraryMeta(db.openHelper.writableDatabase)
            provider = DatabaseProvider(context, TEST_UID, db)
            seeder = WelcomeNoteSeeder(provider, preferences, locale)
        }
    }

    @Test
    fun freshEmptyDatabase_seedAppearsOnce_andIsAnOrdinarySearchableNote() = runBlocking {
        val stack = Stack()

        stack.seeder.seedIfFreshInstall()
        // A second run (the next process start) plants nothing more.
        stack.seeder.seedIfFreshInstall()

        val notes = stack.db.noteDao().getAll()
        assertEquals(1, notes.size)
        val seed = notes.single()
        assertEquals("Welcome to Nota", seed.title)
        assertTrue(seed.plainText.contains("You don't need an account to use it"))
        assertTrue(seed.plainText.contains("This note is yours."))
        // Ordinary in every field the app checks: not locked,
        // pinned, archived, trashed or a daily note.
        assertFalse(seed.locked)
        assertFalse(seed.pinned)
        assertFalse(seed.archived)
        assertEquals(null, seed.trashedAt)
        assertEquals(null, seed.dailyDate)
        assertEquals(null, seed.folderId)
        // Searchable like any note (its FTS row exists).
        assertEquals(
            listOf(seed.id),
            stack.repository.searchNotes("notebook").map { it.id },
        )
    }

    @Test
    fun existingNotes_noSeed() = runBlocking {
        val stack = Stack()
        val mine = stack.repository.createNote(title = "Mine", plainBody = "already here")

        stack.seeder.seedIfFreshInstall()

        val notes = stack.db.noteDao().getAll()
        assertEquals(listOf(mine.id), notes.map { it.id })
    }

    @Test
    fun libraryThatHadNotes_noSeed() = runBlocking {
        val stack = Stack()
        // A library whose only note was permanently deleted is
        // EMPTY but not fresh: the write generation remembers it.
        // This is the state a restore-then-delete (or any prior
        // use) leaves behind, and it must never gain a seed.
        val gone = stack.repository.createNote(title = "Gone", plainBody = "was here")
        stack.repository.deletePermanently(gone)
        assertEquals(0, stack.db.noteDao().countAll())

        stack.seeder.seedIfFreshInstall()

        assertEquals(0, stack.db.noteDao().countAll())
    }

    @Test
    fun restoredLibrary_noSeed() = runBlocking {
        // Export a real library, restore it into a fresh database
        // through the production restore path, then seed: the
        // restored library keeps exactly its own notes.
        val source = Stack()
        source.repository.createNote(title = "Real note", plainBody = "from the old phone")
        val exported = File.createTempFile("seed-restore", ".zip")
        source.backup.exportToFile(exported, null)

        val target = Stack()
        target.backup.restore(exported, null, RestoreMode.REPLACE)
        target.seeder.seedIfFreshInstall()

        val notes = target.db.noteDao().getAll()
        assertEquals(listOf("Real note"), notes.map { it.title })
    }

    @Test
    fun notesEmptyRestore_noSeed() = runBlocking {
        // Codex R5: an archive holding folders but NO notes. Its
        // REPLACE restore moves neither freshness signal — the
        // notes write generation is trigger-driven (a zero-row
        // wipe fires no trigger) and the note count stays 0 — so
        // only the restore marker keeps the seed out.
        val source = Stack()
        source.db.folderDao().upsert(
            FolderEntity(id = "folder-trips", name = "Trips", createdAt = 1L, updatedAt = 1L),
        )
        val exported = File.createTempFile("seed-restore-folders", ".zip")
        source.backup.exportToFile(exported, null)

        val target = Stack()
        target.backup.restore(exported, null, RestoreMode.REPLACE)
        assertEquals(listOf("Trips"), target.db.folderDao().getAll().map { it.name })
        assertEquals(0, target.db.noteDao().countAll())
        assertEquals(0L, target.db.noteDao().getLibraryStampRow().writeGeneration)

        target.seeder.seedIfFreshInstall()
        assertEquals(0, target.db.noteDao().countAll())
        assertTrue(target.preferences.isWelcomeSeedDone(NotaDatabase.GUEST_ACCOUNT))
    }

    @Test
    fun emptyArchiveRestore_noSeed() = runBlocking {
        // The limiting case of the same finding: an archive of a
        // library that held nothing at all restores to a state no
        // database signal can tell from fresh — the restore
        // marker is the only witness, and it suffices.
        val source = Stack()
        val exported = File.createTempFile("seed-restore-empty", ".zip")
        source.backup.exportToFile(exported, null)

        val target = Stack()
        target.backup.restore(exported, null, RestoreMode.REPLACE)
        target.seeder.seedIfFreshInstall()

        assertEquals(0, target.db.noteDao().countAll())
        assertTrue(target.preferences.isWelcomeSeedDone(NotaDatabase.GUEST_ACCOUNT))
    }

    @Test
    fun syncedEmptyLibrary_noSeed() = runBlocking {
        // Codex R6: a sync cycle that merged an existing but
        // EMPTY Drive archive changed nothing locally — the
        // generation and the count both stay at zero — yet the
        // library is a synced one. DriveRepository records the
        // sync marker where it saves the post-merge base state;
        // here the marker is placed the same way and the seeder
        // must treat the library as spoken for.
        val stack = Stack()
        stack.provider.markLibrarySynced(NotaDatabase.GUEST_ACCOUNT)

        stack.seeder.seedIfFreshInstall()

        assertEquals(0, stack.db.noteDao().countAll())
        assertTrue(stack.preferences.isWelcomeSeedDone(NotaDatabase.GUEST_ACCOUNT))
    }

    @Test
    fun pushOnlyFirstSync_seedStillPlants() = runBlocking {
        // Codex R9: sync mode on, but the first cycle already ran
        // and found no Drive archive — it pushed this (empty)
        // library up and recorded a base state. Nothing was ever
        // pulled, so the deferral must not starve a fresh account
        // of its seed while sync stays on.
        val stack = AccountStack()
        stack.preferences.setDriveBackupMode(PreferencesRepository.DRIVE_MODE_SYNC)
        SyncStore(stack.db).saveBaseState(SyncStore.BaseState(lastSyncAt = 1L))

        stack.seeder.seedIfFreshInstall()

        assertEquals(
            listOf("Welcome to Nota"),
            stack.db.noteDao().getAll().map { it.title },
        )
    }

    @Test
    fun guestLibrary_syncModeOn_stillSeeds() = runBlocking {        // Codex R8: the sync deferral guards libraries a sync
        // cycle could actually fill. The guest library is never
        // one — a cycle returns immediately while signed out — so
        // a device-global sync mode left on must not starve the
        // guest seed.
        val stack = Stack()
        stack.preferences.setDriveBackupMode(PreferencesRepository.DRIVE_MODE_SYNC)

        stack.seeder.seedIfFreshInstall()

        assertEquals(
            listOf("Welcome to Nota"),
            stack.db.noteDao().getAll().map { it.title },
        )
    }

    @Test
    fun guestMovePending_seedDeferredUntilDeclined() = runBlocking {
        // Codex R7: a signed-in account whose guest→account copy
        // offer is still unanswered, while the guest library holds
        // notes an accept would copy in. Seeding must wait: the
        // accept would land the user's prior notes around a seed
        // planted meanwhile. A decline frees the next check.
        val stack = AccountStack()

        // The guest library holds a note (written through an
        // additional handle on the same provider, as production
        // reads it).
        val guestDb = stack.provider.openAdditional(NotaDatabase.GUEST_ACCOUNT)
        try {
            NoteRepository(stack.provider.pinnedTo(guestDb, NotaDatabase.GUEST_ACCOUNT))
                .createNote(title = "Guest note", plainBody = "written before sign-in")
        } finally {
            stack.provider.closeAdditional(guestDb)
        }

        stack.seeder.seedIfFreshInstall()
        assertEquals(0, stack.db.noteDao().countAll())
        assertFalse(stack.preferences.isWelcomeSeedDone(TEST_UID))

        stack.preferences.setGuestMoveOutcome(TEST_UID, GuestMovePolicy.OUTCOME_DECLINED)
        stack.seeder.seedIfFreshInstall()
        assertEquals(
            listOf("Welcome to Nota"),
            stack.db.noteDao().getAll().map { it.title },
        )
    }

    @Test
    fun deletedSeed_doesNotResurrect() = runBlocking {
        val stack = Stack()
        stack.seeder.seedIfFreshInstall()
        val seed = stack.db.noteDao().getAll().single()

        stack.repository.deletePermanently(seed)
        stack.seeder.seedIfFreshInstall()

        assertEquals(0, stack.db.noteDao().countAll())
    }

    @Test
    fun bengaliLocale_bengaliSeed() = runBlocking {
        val stack = Stack(locale = Locale("bn"))

        stack.seeder.seedIfFreshInstall()

        val seed = stack.db.noteDao().getAll().single()
        assertEquals("Nota-তে স্বাগতম", seed.title)
        assertTrue(seed.plainText.contains("আপনার ফোনেরই একটি নোটবুক"))
        assertTrue(seed.plainText.contains("এই নোটটি এখন আপনার"))
    }

    @Test
    fun contentSelection_bengaliForBn_englishOtherwise() {
        assertEquals("Nota-তে স্বাগতম", WelcomeNote.contentFor(Locale("bn")).title)
        assertEquals("Welcome to Nota", WelcomeNote.contentFor(Locale.US).title)
        assertEquals("Welcome to Nota", WelcomeNote.contentFor(Locale.FRENCH).title)
    }

    @Test
    fun preExistingEmptyDatabaseFile_noSeed() = runBlocking {
        // Codex R1 (F1): the state MIGRATION_8_9 leaves behind for
        // a pre-v9 library whose notes were all permanently
        // deleted before the upgrade — a database FILE that
        // already exists, an empty notes table and a write
        // generation initialised to zero. Generation + count
        // alone would call this fresh; the file's age is the
        // surviving evidence that it is an upgraded install, and
        // it must never be seeded.
        val context = RuntimeEnvironment.getApplication()
        val account = "seedgate" + System.nanoTime()
        val earlier = NotaDatabase.build(context, account)
        assertEquals(0, earlier.noteDao().countAll())
        earlier.close()

        val provider = DatabaseProvider(context, account)
        assertTrue(provider.databaseFileExistedAtBuild(account))
        // Control: an account this process builds for the first
        // time, with no file on disk, records the opposite.
        val freshProvider = DatabaseProvider(context, "seedfresh" + System.nanoTime())
        assertFalse(freshProvider.databaseFileExistedAtBuild(freshProvider.accountId.value))

        val preferences = scratchPreferences()
        val seeder = WelcomeNoteSeeder(provider, preferences, Locale.US)
        seeder.seedIfFreshInstall()

        assertEquals(0, provider.current.noteDao().countAll())
        assertTrue(preferences.isWelcomeSeedDone(account))
        provider.current.close()
        freshProvider.current.close()
    }

    @Test
    fun killedFirstProcess_freshLibraryStillSeeds() = runBlocking {
        // Codex R2: the birth marker is written at BUILD time, so
        // a fresh install whose first process dies after another
        // startup task has created the database file — but before
        // the seeder ever concluded — is still provably fresh on
        // the next process start, and seeds then.
        val context = RuntimeEnvironment.getApplication()
        val account = "seedborn" + System.nanoTime()

        // Process 1: the provider builds the account (marker
        // written, no file yet), some startup task creates the
        // file, and the process "dies" (instance closed) with the
        // seeder never run.
        val first = DatabaseProvider(context, account)
        assertFalse(first.databaseFileExistedAtBuild(account))
        assertEquals(0, first.current.noteDao().countAll())
        first.current.close()

        // Process 2: the file now exists, but the marker proves
        // the birth — the library seeds as a fresh install should.
        val second = DatabaseProvider(context, account)
        assertFalse(second.databaseFileExistedAtBuild(account))
        val seeder = WelcomeNoteSeeder(second, scratchPreferences(), Locale.US)
        seeder.seedIfFreshInstall()
        assertEquals(
            listOf("Welcome to Nota"),
            second.current.noteDao().getAll().map { it.title },
        )
        second.current.close()
    }

    @Test
    fun syncArmed_seedDeferredUntilSyncOff() = runBlocking {
        // A SIGNED-IN account (the guest library is never a sync
        // target — Codex R8 — and has its own test below).
        val stack = AccountStack()
        // Sync MODE on is enough to defer — no Drive grant needed
        // (Codex R4): a startup sync cycle can request consent
        // and pull an existing archive into this empty library,
        // and ensureAccess writes the grant itself once it holds
        // a token. Nothing is planted and nothing is latched.
        stack.preferences.setDriveBackupMode(PreferencesRepository.DRIVE_MODE_SYNC)

        stack.seeder.seedIfFreshInstall()
        assertEquals(0, stack.db.noteDao().countAll())
        assertFalse(stack.preferences.isWelcomeSeedDone(TEST_UID))

        // Holding the grant as well changes nothing.
        stack.preferences.setDriveGrant(TEST_UID, true)
        stack.seeder.seedIfFreshInstall()
        assertEquals(0, stack.db.noteDao().countAll())
        assertFalse(stack.preferences.isWelcomeSeedDone(TEST_UID))

        // With sync off, the same still-fresh library seeds as usual.
        stack.preferences.setDriveBackupMode(PreferencesRepository.DRIVE_MODE_OFF)
        stack.seeder.seedIfFreshInstall()
        assertEquals(
            listOf("Welcome to Nota"),
            stack.db.noteDao().getAll().map { it.title },
        )
    }
}
