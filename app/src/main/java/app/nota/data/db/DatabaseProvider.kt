package app.nota.data.db

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Owns the ACTIVE account's [NotaDatabase] (Phase 3a).
 *
 * Until Phase 3 the app had exactly one database (guest) and every
 * repository captured its DAOs at construction. Accounts change that:
 * the database is a function of who is signed in, and it can change at
 * runtime. Every data-layer class now resolves its DAOs through this
 * provider at call time (`provider.current.noteDao()`), never captures
 * them, so a switch is a single atomic swap here.
 *
 * The swap protocol is deliberately boring:
 * 1. Build the target database (cheap — Room opens lazily).
 * 2. Publish it (volatile write) and update [accountId].
 * 3. Close the previous instance.
 * In-flight DAO calls on the old instance finish against it (Room
 * close does not abort running queries); new calls land on the new
 * database. The UI shell is keyed by [accountId] in MainActivity, so
 * every ViewModel and flow collector is recreated against the new
 * database immediately after a switch — no collector can keep reading
 * the previous account's rows (the isolation invariant the account
 * tests pin).
 *
 * The guest database file is NEVER renamed, moved or deleted by
 * switching: signing in leaves `nota_guest` byte-for-byte untouched on
 * disk, which is what makes the guest library sacred (spec §3 + the
 * Phase 3 brief: Jubayer's real restored library lives there).
 */
class DatabaseProvider(
    context: Context,
    initialAccountId: String = NotaDatabase.GUEST_ACCOUNT,
    initialDatabase: NotaDatabase? = null,
) {
    private val appContext: Context = context.applicationContext

    /**
     * First-run polish: per account, whether the database FILE
     * already existed when this process first built that account's
     * database (constructor for the initial account, [switchTo] for
     * later ones; the first record wins). [NotaDatabase.build] only
     * constructs the Room instance — the file is created lazily at
     * first DAO access, after construction — so a record taken at
     * build time is the truth about the file's age: a fresh
     * install's file cannot exist yet, while ANY upgraded install's
     * file (including a pre-v9 library whose write generation was
     * initialised to zero by its migration, with its history
     * already gone) necessarily does. The welcome seeder treats
     * "file already existed" as proof the library is not a fresh
     * install.
     *
     * The record is backed by a persisted birth marker (Codex R2):
     * a build that finds NO database file writes an empty
     * `firstrun_born_<database name>` marker beside it, at build
     * time — before any seeder runs. A later process whose library
     * file now exists (created by the first process, which may
     * have died before its seeder concluded) still reads the
     * marker and knows the library was born fresh; a pre-existing
     * file WITHOUT a marker can only be an upgraded install's.
     * The marker name deliberately does not start with `nota_`, so
     * [existingAccountIds]' directory scan never mistakes it for
     * an account. Accounts never built in this process and without
     * a marker read as existed (fail closed — freshness must be
     * proven, not assumed).
     */
    private val databaseFileExistedAtBuild =
        java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    init {
        if (initialDatabase != null) {
            // A prebuilt database handed over (the forDatabase test
            // seam; [pinnedTo]): treated as newly created in THIS
            // provider's own map. Freshness decisions are only ever
            // read from the live provider, never from a pinned copy.
            databaseFileExistedAtBuild[initialAccountId] = false
        } else {
            recordDatabaseFileExistence(initialAccountId)
        }
    }

    private fun bornMarkerFile(accountId: String): java.io.File {
        val dbFile = appContext.getDatabasePath(NotaDatabase.databaseName(accountId))
        return java.io.File(dbFile.parentFile, "firstrun_born_" + dbFile.name)
    }

    private fun restoredMarkerFile(accountId: String): java.io.File {
        val dbFile = appContext.getDatabasePath(NotaDatabase.databaseName(accountId))
        return java.io.File(dbFile.parentFile, "firstrun_restored_" + dbFile.name)
    }

    /** Records that a backup restore was applied to [accountId]'s
     *  database (called by BackupRepository.applyBackup on every
     *  successful apply, whatever the archive held). The welcome
     *  seeder reads it through [libraryRestored]: a notes-empty
     *  restore moves neither the notes write generation (its
     *  triggers fire per row, and a zero-row wipe fires none) nor
     *  the note count, so without this marker a restored library
     *  could still look fresh (Codex R5). Same placement and
     *  naming rules as the birth marker: beside the database
     *  file, never prefixed `nota_`. */
    fun markLibraryRestored(accountId: String) {
        runCatching {
            val marker = restoredMarkerFile(accountId)
            marker.parentFile?.mkdirs()
            marker.createNewFile()
        }
    }

    /** Whether a backup restore has ever been applied to
     *  [accountId]'s current database file. */
    fun libraryRestored(accountId: String): Boolean =
        restoredMarkerFile(accountId).exists()

    private fun syncedMarkerFile(accountId: String): java.io.File {
        val dbFile = appContext.getDatabasePath(NotaDatabase.databaseName(accountId))
        return java.io.File(dbFile.parentFile, "firstrun_synced_" + dbFile.name)
    }

    /** Records that [accountId]'s library has merged an existing
     *  Drive archive in a sync cycle (called by DriveRepository
     *  where it saves the post-merge base state) — including a
     *  valid EMPTY archive that changed nothing locally, which
     *  moves neither the write generation nor the note count
     *  (Codex R6). The welcome seeder reads it through
     *  [librarySynced]: a synced library is not a fresh install. */
    fun markLibrarySynced(accountId: String) {
        runCatching {
            val marker = syncedMarkerFile(accountId)
            marker.parentFile?.mkdirs()
            marker.createNewFile()
        }
    }

    /** Whether [accountId]'s library has ever merged an existing
     *  Drive archive in a sync cycle. */
    fun librarySynced(accountId: String): Boolean =
        syncedMarkerFile(accountId).exists()

    private fun recordDatabaseFileExistence(accountId: String) {
        databaseFileExistedAtBuild.computeIfAbsent(accountId) {
            val dbFile = appContext.getDatabasePath(NotaDatabase.databaseName(accountId))
            when {
                // Born fresh in the seeder era, proven by the
                // marker an earlier build persisted.
                bornMarkerFile(accountId).exists() -> false
                // A file with no birth marker predates the seeder:
                // an upgraded install.
                dbFile.exists() -> true
                // No file, no marker: genuinely new — claim the
                // birth NOW, at build time, so the fact survives
                // this process dying before the seeder runs. A
                // failed marker write fails closed (the account
                // reads as pre-existing next time).
                else -> {
                    runCatching {
                        val marker = bornMarkerFile(accountId)
                        marker.parentFile?.mkdirs()
                        marker.createNewFile()
                        // A restored marker can only belong to a
                        // previous, deleted incarnation of this
                        // database file — the new one starts clean.
                        restoredMarkerFile(accountId).delete()
                        syncedMarkerFile(accountId).delete()
                    }
                    false
                }
            }
        }
    }

    /** Whether [accountId]'s database file already existed when
     *  this process first built it (see the map above). True for
     *  accounts this process never built and that carry no birth
     *  marker. */
    fun databaseFileExistedAtBuild(accountId: String): Boolean =
        databaseFileExistedAtBuild[accountId] ?: !bornMarkerFile(accountId).exists()

    @Volatile
    var current: NotaDatabase =
        initialDatabase ?: NotaDatabase.build(appContext, initialAccountId)
        private set

    private val _accountId = MutableStateFlow(initialAccountId)

    /** The account whose database is active: [NotaDatabase.GUEST_ACCOUNT] or a Firebase uid. */
    val accountId: StateFlow<String> = _accountId.asStateFlow()

    val isGuest: Boolean get() = _accountId.value == NotaDatabase.GUEST_ACCOUNT

    /**
     * Switches the active database to [accountId]'s. Returns false when
     * already there (no rebuild, no close). Synchronised so two rapid
     * sign-in/sign-out taps can never interleave a half-swapped state.
     *
     * A switch closes the previous [current] instance, so a caller
     * that must keep writing to one account across a possible switch
     * holds a dedicated handle instead of [current] (see
     * [openDedicatedOnSameFileAs]): the import engine runs its whole
     * write phase on one, so no switch can close its handle mid-write.
     * That is the guarantee the R6-F3 switch mutex approximated for
     * captured handles — at the cost of stalling a switch for the
     * length of a note write, image conversion included (Codex
     * R8-F1/F2) — so the mutex is retired: with the engine on a
     * dedicated handle, nothing needs to hold a switch off.
     */
    @Synchronized
    fun switchTo(accountId: String): Boolean {
        if (accountId == _accountId.value) return false
        recordDatabaseFileExistence(accountId)
        val next = NotaDatabase.build(appContext, accountId)
        val previous = current
        current = next
        _accountId.value = accountId
        previous.close()
        return true
    }

    /**
     * Opens an ADDITIONAL database (e.g. the guest library while an
     * account is active, for the guest→account copy). The caller owns
     * the returned instance and must close it via [closeAdditional].
     * Asking for the active account returns [current] instead (never a
     * second handle on the live database) — never close that one.
     */
    fun openAdditional(accountId: String): NotaDatabase =
        if (accountId == _accountId.value) current
        else {
            recordDatabaseFileExistence(accountId)
            NotaDatabase.build(appContext, accountId)
        }

    /**
     * Opens a DEDICATED handle on [accountId]'s database file —
     * always a fresh instance, even for the active account (unlike
     * [openAdditional], which returns [current] for the active
     * account). The caller owns it and must close it via
     * [closeAdditional]. A dedicated handle survives a switch,
     * because [switchTo] only ever closes [current]; SQLite
     * serializes the two connections on the same file. (The import
     * engine's finish ran on one for Codex R7-F2; since R8 the whole
     * import run uses [openDedicatedOnSameFileAs] instead.)
     */
    fun openDedicated(accountId: String): NotaDatabase {
        recordDatabaseFileExistence(accountId)
        return NotaDatabase.build(appContext, accountId)
    }

    /**
     * Opens a DEDICATED handle on the same database FILE as [db] —
     * a fresh instance, never [db] itself and never [current]. The
     * caller owns it and must close it via [closeAdditional].
     * Anchoring on the handle rather than an account id keeps the
     * new instance on exactly the file [db] writes to.
     *
     * [switchTo] only ever closes [current], so the returned handle
     * survives any account switch. The import engine runs its whole
     * write phase on one (Codex R8-F1/F2): no switch can close it
     * mid-note, an away-and-back switch cannot hand back a closed
     * instance the way an account-id check can, and no lock has to
     * be held across slow work (image conversion) to protect it.
     */
    fun openDedicatedOnSameFileAs(db: NotaDatabase): NotaDatabase =
        NotaDatabase.build(
            appContext,
            // The inverse of NotaDatabase.databaseName's scheme:
            // "nota_guest" -> "guest" (GUEST_ACCOUNT), "nota_<uid>"
            // -> "<uid>". Every database NotaDatabase.build makes is
            // file-backed, so the name is never null in practice.
            checkNotNull(db.openHelper.databaseName) {
                "A dedicated sibling needs a named (file-backed) database."
            }.removePrefix("nota_"),
        )

    /** Closes [db] only when it is an additional instance from
     *  [openAdditional] — closing [current] would break the app. */
    fun closeAdditional(db: NotaDatabase) {
        if (db !== current) db.close()
    }

    /**
     * A lightweight provider PINNED to [db] for [accountId]: its
     * [current] is exactly that instance, whatever the live
     * provider switches to afterwards. The welcome seeder plants
     * through a pinned copy so its insert lands in the library it
     * checked — or nowhere, if a switch closed that instance in
     * the meantime — and can never be redirected into another
     * account's library (the import engine's dedicated-handle
     * discipline, at wrapper weight: no new database instance is
     * built, and the pinned copy is never closed by anyone).
     */
    fun pinnedTo(db: NotaDatabase, accountId: String): DatabaseProvider =
        DatabaseProvider(appContext, accountId, db)

    /**
     * Account ids that have a database file on this device (guest
     * first). Discovered from the databases directory — Room database
     * files are `nota_guest` / `nota_<uid>` (plus SQLite sidecars,
     * filtered out). Used by the cross-account attachment sweep: files
     * under the shared attachments/ root belong to whichever account's
     * rows reference them, and one account's housekeeping must never
     * delete another account's binaries.
     */
    fun existingAccountIds(): List<String> {
        val dir = appContext.getDatabasePath(
            NotaDatabase.databaseName(NotaDatabase.GUEST_ACCOUNT),
        ).parentFile ?: return listOf(NotaDatabase.GUEST_ACCOUNT)
        val suffixes = dir.listFiles()
            ?.map { it.name }
            ?.filter { name ->
                name.startsWith("nota_") &&
                    !name.endsWith("-wal") && !name.endsWith("-shm") &&
                    !name.endsWith("-journal")
            }
            ?.map { it.removePrefix("nota_") }
            ?.distinct()
            ?: emptyList()
        val accounts = suffixes.map { suffix ->
            if (suffix == "guest") NotaDatabase.GUEST_ACCOUNT else suffix
        }
        return (listOf(NotaDatabase.GUEST_ACCOUNT) + accounts).distinct()
    }

    /**
     * The union of attachment localPaths across EVERY account database
     * on the device — the keep-set for the shared attachments/ file
     * sweep. EVERY database, the active one included, is read through
     * a dedicated handle opened for this call only: reading through
     * [current] would race an account switch — [switchTo] closes the
     * previous [current] and Room cancels its in-flight DAO
     * coroutines, which aborted the import run's finish when a switch
     * landed mid-scan (Codex R8 loop, storm regression). A dedicated
     * handle is never closed by a switch, so the scan always runs to
     * completion.
     */
    suspend fun allAttachmentLocalPaths(): Set<String> {
        val paths = mutableSetOf<String>()
        for (account in existingAccountIds()) {
            val db = openDedicated(account)
            try {
                paths += db.attachmentDao().getAll().map { it.localPath }
            } finally {
                closeAdditional(db)
            }
        }
        return paths
    }

    companion object {
        /** Test seam: a provider whose [current] is a prebuilt database
         *  (Robolectric tests build in-memory/temporary databases and
         *  hand them over). Production code never uses this.
         *
         *  The hand-over also runs [installLibraryMeta]: production
         *  installs the write-generation machinery (counter row +
         *  notes triggers) through the `NotaDatabase.build` callback
         *  on create and on every open, but a prebuilt database never
         *  saw that callback — Room creates the `library_meta` table
         *  from the entity, yet cannot express its seed row or the
         *  triggers. Without the install the generation silently
         *  freezes at zero, and since R7 made the generation the
         *  whole library stamp, every stamp-gated mechanism in the
         *  harness (corpus cache, reconcile gate) froze with it —
         *  13 failures across the five stamp-dependent Robolectric
         *  classes in gate 43465738840, while production's sole
         *  construction path was never affected. The install is
         *  idempotent and is the same one the callback runs. */
        fun forDatabase(context: Context, db: NotaDatabase): DatabaseProvider {
            installLibraryMeta(db.openHelper.writableDatabase)
            return DatabaseProvider(context, NotaDatabase.GUEST_ACCOUNT, db)
        }
    }
}
