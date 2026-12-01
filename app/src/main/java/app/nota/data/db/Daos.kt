package app.nota.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Phase 6.1: the lightweight note projection every list-shaped surface
 * renders from. Deliberately NOT a [NoteEntity]: no contentHtml, no
 * lockEnvelope/lockRecordJson, and the plain text arrives pre-cut to a
 * snippet ([excerpt], 240 chars in SQL). A locked note's excerpt is
 * empty by construction (its stored plainText is empty under the seal),
 * so a row can never leak locked body text.
 */
data class NoteListRow(
    val id: String,
    val folderId: String?,
    val title: String,
    val excerpt: String,
    val createdAt: Long,
    val updatedAt: Long,
    val pinned: Boolean,
    val favourite: Boolean,
    val archived: Boolean,
    val trashedAt: Long?,
    val colorArgb: Int?,
    val dailyDate: String?,
    val locked: Boolean,
)

/** Phase 6.1: the (id, title, plainText) input of the semantic index's
 *  eligibility count — the only columns that check reads. */
data class NoteTextRow(
    val id: String,
    val title: String,
    val plainText: String,
)

/** Codex R32-F1: the import engine's dedupe seed — exactly the
 *  columns the seed reads (title, createdAt, folderId). The seed
 *  used to run a full-entity getAll(), materialising every note's
 *  contentHtml and plainText; a single oversized existing row can
 *  exceed Android's CursorWindow (2 MB) and crash the import before
 *  the first note is processed. This projection never touches the
 *  body columns. */
data class NoteDedupeRow(
    val title: String,
    val createdAt: Long,
    val folderId: String?,
)

/** Codex R32-F1, follow-on: the index rebuild's row — exactly the
 *  columns [app.nota.data.backup.rebuildLibraryIndexes] reads
 *  (id, title, plainText, locked, trashedAt, folderId). The
 *  rebuild used to load full entities too, so the same oversized
 *  row crashed the import at the finish even with the dedupe seed
 *  fixed. This projection never touches the body column
 *  (contentHtml).
 *
 *  Codex R45-F2: the plainText it carries is cut in SQL to
 *  [MAX_INDEX_PLAIN_TEXT_CHARS] characters (the same
 *  `substr(plainText, 1, N)` shape the Phase 6.1 list rows
 *  already use for their excerpts). The rebuild reads plainText
 *  only to build the FTS row and to scan for [[backlinks]], so a
 *  note whose stored plainText exceeds Android's ~2 MiB
 *  CursorWindow — reachable, because createRichNote stores it
 *  with no size cap and neither restore nor sync caps it — no
 *  longer aborts the whole rebuild after the caller's notes have
 *  committed. Body words past the cap are simply not indexed and
 *  backlinks past it are not resolved; the note itself stays, and
 *  its title (exact, never cut) stays searchable. 250,000 chars
 *  is at most ~1 MiB even at 4 bytes per char, so the row keeps
 *  headroom under the window alongside the title and ids. */
const val MAX_INDEX_PLAIN_TEXT_CHARS = 250_000

data class NoteIndexRow(
    val id: String,
    val title: String,
    val plainText: String,
    val locked: Boolean,
    val trashedAt: Long?,
    val folderId: String?,
)

/** Reading stats (v0.37.0): one note's stats input at projection
 *  weight — exactly the columns the stats calculator reads
 *  (creation/edit stamps, the lock flag, the stored word
 *  count). Fix round 2 (R2-F1): the projection used to carry
 *  the plain text, and one note over Android's ~2 MiB
 *  CursorWindow failed the whole stats load. Word totals now
 *  come from the stored `wordCount` column — maintained at
 *  every write, never derived from an unbounded read — so no
 *  body text crosses this query at all. A locked note's stored
 *  count is 0 by construction (its plainText is blanked under
 *  the seal), and the calculator additionally skips locked rows
 *  for word counts by flag, so stats never decrypt — and never
 *  need to. Trashed notes are filtered in SQL: they are
 *  excluded from every stat. Archived notes ride along — the
 *  stats semantics exclude trash only. */
data class NoteStatsRow(
    val createdAt: Long,
    /** The last CONTENT edit (see [NoteEntity.contentEditedAt]);
     *  null only for a row whose content edit was never recorded
     *  (pre-v10 rows are backfilled by MIGRATION_9_10, so in
     *  practice every row carries one) — the calculator treats
     *  null as "no recorded content edit", never as [updatedAt],
     *  or a metadata bump would count as writing again. */
    val contentEditedAt: Long?,
    val locked: Boolean,
    /** Stored word count (see [NoteEntity.wordCount]) — the
     *  stats' only word source. */
    val wordCount: Int,
)

/** Relink gap fix (v0.37.1): everything [app.nota.data.repository.NoteRepository.upsert]
 *  needs to know about the previously stored row — its title
 *  (rename detection), its stored word count (the fix-round-3
 *  reuse path), and whether the stored plain text equals the
 *  incoming text. The text comparison runs INSIDE SQLite
 *  (`plainText = :newText`), so only scalars cross the cursor:
 *  the old full-row `getById` read made every write to a note
 *  whose row exceeds Android's ~2 MiB CursorWindow fail —
 *  pinning a huge note was impossible even though nothing about
 *  the operation needs its body. */
data class NoteUpsertStateRow(
    val title: String,
    val wordCount: Int,
    /** 1 when the stored plainText equals the incoming text,
     *  0 when it differs (SQLite comparison result). */
    val textUnchanged: Int,
)

/** Performance chapter 2 (F3/F6): the library stamp — the
 *  invalidation key for the corpus cache and the semantic
 *  reconcile stamp gate, read on every search keystroke and
 *  every semantic reconcile. The stamp IS the notes write
 *  generation: schema v9's SQLite triggers on the notes table
 *  increment [writeGeneration] on EVERY insert, update or
 *  delete, whichever code path wrote (repository, SyncApplier,
 *  applyBackup, lock/unlock — see [LibraryMetaEntity]), so any
 *  write to the notes table moves the stamp and pure reads
 *  never do.
 *
 *  Equality is all any consumer needs — the corpus cache and
 *  the stamp gate only ever compare stamps — and the triggers
 *  make equality exact, including for an edit that swaps
 *  title/body text for different text of the SAME lengths
 *  with updatedAt unchanged (same-millisecond successive
 *  writes, or a sync/restore payload whose updatedAt ties
 *  the local row's): the counter moves on the write itself,
 *  which no aggregate over the rows could see.
 *
 *  The stamp is deliberately NOT an aggregate over the notes
 *  table (R7): the v9-era stamp also carried note count,
 *  edit-time sums and SUM(LENGTH(plainText)) — and LENGTH on
 *  TEXT counts characters, so SQLite scanned every note body
 *  on every stamp read, making even a corpus-cache hit cost
 *  O(total body size) per keystroke. No consumer ever read
 *  those components semantically (the corpus byte cap is
 *  enforced when the corpus is materialised, not from the
 *  stamp), so the stamp shrank to the one component that was
 *  doing the work, and reading it is a single-row lookup
 *  that never touches the notes table. */
data class LibraryStampRow(
    val writeGeneration: Long,
)

/** Search Quality Pass: one note's scoring haystacks at text
 *  weight — the search layer scores (and windows snippets from)
 *  exactly these columns, fetched for candidate ids only, or for
 *  the whole eligible corpus when the substring fallback runs. */
data class SearchTextRow(
    val id: String,
    val title: String,
    val plainText: String,
    val locked: Boolean,
)

/** Search Quality Pass: one (note, tag name) pair — the batch
 *  shape tag haystacks are assembled from. */
data class NoteTagNameRow(
    val noteId: String,
    val tagName: String,
)

/** Phase 6.1: a [[backlink]] edge endpoint at footer weight — the
 *  editor's Links / Linked-from lists render titles and open by id. */
data class NoteLinkRow(
    val id: String,
    val title: String,
    val updatedAt: Long,
)

/** Phase 6.1: a [[ ]] autocomplete target — id + title are all the
 *  suggestion list reads. */
data class NoteLinkTarget(
    val id: String,
    val title: String,
)

/** Codex R32-F1, follow-on: a [[ ]] link target at row weight —
 *  the rebuild's backlink loop reads id + locked only (see
 *  [app.nota.data.backup.rebuildLibraryIndexes]), so resolving a
 *  link to an oversized note must not load its full row. */
data class NoteLinkTargetRow(
    val id: String,
    val locked: Boolean,
)

@Dao
interface NoteDao {
    /** Phase 5.1: every note incl. trashed/archived — the reminder
     *  reconciler and the Reminders screen need trash state, which
     *  observeActive deliberately hides. */
    @Query("SELECT * FROM notes")
    fun observeAllNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE trashedAt IS NULL AND archived = 0 ORDER BY pinned DESC, updatedAt DESC")
    fun observeActive(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE trashedAt IS NULL AND archived = 1 ORDER BY updatedAt DESC")
    fun observeArchived(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE trashedAt IS NOT NULL ORDER BY trashedAt DESC")
    fun observeTrashed(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE folderId = :folderId AND trashedAt IS NULL AND archived = 0 ORDER BY pinned DESC, updatedAt DESC")
    fun observeByFolder(folderId: String): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT n.* FROM notes n
        JOIN note_tags nt ON nt.noteId = n.id
        WHERE nt.tagId = :tagId AND n.trashedAt IS NULL AND n.archived = 0
        ORDER BY n.pinned DESC, n.updatedAt DESC
        """,
    )
    fun observeByTag(tagId: String): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE favourite = 1 AND trashedAt IS NULL AND archived = 0 ORDER BY pinned DESC, updatedAt DESC")
    fun observeFavourites(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE dailyDate = :date ORDER BY createdAt ASC")
    fun observeDaily(date: String): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE dailyDate = :date LIMIT 1")
    suspend fun getDaily(date: String): NoteEntity?

    @Query("SELECT * FROM notes WHERE title = :title LIMIT 1")
    suspend fun getByTitle(title: String): NoteEntity?

    /** Codex R32-F1, follow-on: the rebuild's backlink loop at row
     *  weight — id + locked are all it reads (see
     *  [app.nota.data.backup.rebuildLibraryIndexes]). */
    @Query("SELECT id, locked FROM notes WHERE title = :title LIMIT 1")
    suspend fun getLinkTargetByTitle(title: String): NoteLinkTargetRow?

    @Query("SELECT * FROM notes WHERE id = :id")
    fun observeById(id: String): Flow<NoteEntity?>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: String): NoteEntity?

    /** Relink gap fix (v0.37.1): the upsert previous-row read at
     *  scalar weight — see [NoteUpsertStateRow]. The text
     *  equality is evaluated by SQLite; the stored body itself
     *  never crosses the cursor, so writing to a note whose row
     *  exceeds the ~2 MiB CursorWindow works. */
    @Query(
        "SELECT title, wordCount, (plainText = :newText) AS textUnchanged " +
            "FROM notes WHERE id = :id",
    )
    suspend fun getUpsertState(id: String, newText: String): NoteUpsertStateRow?

    /** Relink gap fix (v0.37.1): the rename path's candidate
     *  selection, in SQL — the ids of notes whose body CONTAINS
     *  the title text ([pattern] is a LIKE pattern built from
     *  the escaped title, see NoteRepository). A note that
     *  references `[[Title]]` necessarily contains the title
     *  text, so this is a superset of the true referrers; the
     *  exact [[...]] extraction still happens in Kotlin over
     *  bounded chunks and stays the authority. Locked and
     *  trashed notes are excluded here — the old in-memory scan
     *  skipped exactly those, untouched. Only ids cross the
     *  cursor, so a library containing a note whose row exceeds
     *  the CursorWindow no longer breaks every create/rename
     *  (the old full-entity getAll() materialised that row). */
    @Query(
        "SELECT id FROM notes WHERE id != :excludeId AND locked = 0 " +
            "AND trashedAt IS NULL AND plainText LIKE :pattern ESCAPE '\\'",
    )
    suspend fun getRelinkCandidateIds(pattern: String, excludeId: String): List<String>

    /** Relink gap fix (v0.37.1): a note's plain-text length in
     *  SQLite characters — the bound for the chunked candidate
     *  scan (SUBSTR offsets are 1-based character positions,
     *  the same shape as the v10 backfill's word-count reads). */
    @Query("SELECT LENGTH(plainText) FROM notes WHERE id = :id")
    suspend fun getPlainTextLength(id: String): Int?

    /** Relink gap fix (v0.37.1): one bounded slice of a note's
     *  plain text ([offset] is 1-based, SQLite SUBSTR
     *  semantics). A candidate note past the CursorWindow is
     *  scanned through these slices, so its [[...]] references
     *  are extracted without ever materialising its row. */
    @Query("SELECT SUBSTR(plainText, :offset, :size) FROM notes WHERE id = :id")
    suspend fun getPlainTextChunk(id: String, offset: Int, size: Int): String?

    /** Every note, for backlink re-resolution and the startup backfill. */
    @Query("SELECT * FROM notes")
    suspend fun getAll(): List<NoteEntity>

    /** Codex R32-F1: the import dedupe seed at row weight — the
     *  seed reads title, createdAt and folderId only (see
     *  NoteImportRepository.importNotes), so it must not load full
     *  entities. Same rows as [getAll], no body columns: an
     *  oversized existing row can exceed Android's CursorWindow
     *  (2 MB) and crash the import before the first note is
     *  processed. */
    @Query("SELECT title, createdAt, folderId FROM notes")
    suspend fun getAllDedupeRows(): List<NoteDedupeRow>

    /** Codex R32-F1, follow-on: the index rebuild at row weight —
     *  exactly the columns
     *  [app.nota.data.backup.rebuildLibraryIndexes] reads. Same
     *  rows as [getAll], no contentHtml: an oversized existing row
     *  can exceed Android's CursorWindow (2 MB) and crash the
     *  rebuild — and with it the import, restore or copy that
     *  called it. Codex R45-F2: the plainText is cut in SQL to
     *  [MAX_INDEX_PLAIN_TEXT_CHARS] — the rebuild only indexes
     *  and link-scans it, so the stored value's full length never
     *  crosses the cursor. */
    @Query(
        "SELECT id, title, substr(plainText, 1, " + MAX_INDEX_PLAIN_TEXT_CHARS + ") AS plainText, locked, trashedAt, folderId FROM notes",
    )
    suspend fun getAllIndexRows(): List<NoteIndexRow>

    /** Codex R45-F1: the ids of notes with this (title, createdAt)
     *  — the import engine's per-note dedupe recheck. A Merge
     *  restore or sync apply landing mid-import can add a twin
     *  after the run's one-time seed, so each note's write
     *  rechecks the database inside its own transaction instead
     *  of trusting the seed alone. Ids only, never entities: the
     *  caller filters its own run's ids in Kotlin. No trashedAt
     *  filter — dedupe counts notes in ANY state, like the seed. */
    @Query("SELECT id FROM notes WHERE title = :title AND createdAt = :createdAt")
    suspend fun findIdsByTitleAndCreatedAt(title: String, createdAt: Long): List<String>

    /** Codex R45-F1, unknown-date half: the ids of dateless notes
     *  with this title in this folder — the seeded key for a
     *  dateless note is (title, folder), and the folder is the
     *  RESOLVED folder id, i.e. the folder the note will actually
     *  land in. `IS` (not `=`) so a null folderId matches notes
     *  with no folder. */
    @Query("SELECT id FROM notes WHERE title = :title AND createdAt = 0 AND folderId IS :folderId")
    suspend fun findDatelessIdsByTitleAndFolder(title: String, folderId: String?): List<String>

    /** Every note, observed (Phase 4.4: the link graph's node metadata). */
    @Query("SELECT * FROM notes")
    fun observeAll(): Flow<List<NoteEntity>>

    /** Notes that can be the target of a [[backlink]] (not trashed/locked). */
    @Query("SELECT * FROM notes WHERE trashedAt IS NULL AND locked = 0 ORDER BY title COLLATE NOCASE ASC")
    fun observeLinkable(): Flow<List<NoteEntity>>

    @Query("DELETE FROM notes")
    suspend fun deleteAll()

    @Upsert
    suspend fun upsert(note: NoteEntity)

    @Delete
    suspend fun delete(note: NoteEntity)

    // Phase 2b: locked notes DO appear in search — their FTS row carries
    // the title only (plainText is empty under the seal, see
    // NoteRepository.upsert), so a body word can never match them, while a
    // title word finds the locked placeholder, exactly like 1.x.
    @Query(
        """
        SELECT n.* FROM notes n
        JOIN notes_fts f ON f.noteId = n.id
        WHERE notes_fts MATCH :query AND n.trashedAt IS NULL AND n.archived = 0
        ORDER BY n.updatedAt DESC
        """,
    )
    suspend fun searchFts(query: String): List<NoteEntity>

    // --- Phase 6.1: lightweight list rows --------------------------------
    // The list-shaped surfaces (notes list, Today, search) render title,
    // a <=3-line snippet, dates and flags only — yet the SELECT * queries
    // above materialise every note's full HTML body, full plain text and
    // lock columns on every emission. The row queries below project only
    // what those surfaces read; the excerpt is cut in SQL so even the
    // plain-text column crosses the cursor at snippet size. Locked notes
    // keep the seal trivially: their stored plainText is already empty,
    // and the excerpt can never contain body text the row did not hold.

    @Query(
        """
        SELECT id, folderId, title, substr(plainText, 1, 240) AS excerpt,
               createdAt, updatedAt, pinned, favourite, archived, trashedAt,
               colorArgb, dailyDate, locked
        FROM notes WHERE trashedAt IS NULL AND archived = 0
        ORDER BY pinned DESC, updatedAt DESC
        """,
    )
    fun observeActiveRows(): Flow<List<NoteListRow>>

    @Query(
        """
        SELECT id, folderId, title, substr(plainText, 1, 240) AS excerpt,
               createdAt, updatedAt, pinned, favourite, archived, trashedAt,
               colorArgb, dailyDate, locked
        FROM notes WHERE trashedAt IS NULL AND archived = 1
        ORDER BY updatedAt DESC
        """,
    )
    fun observeArchivedRows(): Flow<List<NoteListRow>>

    @Query(
        """
        SELECT id, folderId, title, substr(plainText, 1, 240) AS excerpt,
               createdAt, updatedAt, pinned, favourite, archived, trashedAt,
               colorArgb, dailyDate, locked
        FROM notes WHERE trashedAt IS NOT NULL
        ORDER BY trashedAt DESC
        """,
    )
    fun observeTrashedRows(): Flow<List<NoteListRow>>

    @Query(
        """
        SELECT id, folderId, title, substr(plainText, 1, 240) AS excerpt,
               createdAt, updatedAt, pinned, favourite, archived, trashedAt,
               colorArgb, dailyDate, locked
        FROM notes WHERE id = :id
        """,
    )
    suspend fun getRowById(id: String): NoteListRow?

    /** Search Quality Pass: [getRowById] for a candidate id set
     *  (the substring fallback's finds, which have no FTS row in
     *  the result list yet). */
    @Query(
        """
        SELECT id, folderId, title, substr(plainText, 1, 240) AS excerpt,
               createdAt, updatedAt, pinned, favourite, archived, trashedAt,
               colorArgb, dailyDate, locked
        FROM notes WHERE id IN (:ids)
        """,
    )
    suspend fun getRowsByIds(ids: List<String>): List<NoteListRow>

    /** FTS keyword search at row weight (Phase 6.1): same match and
     *  ordering as [searchFts], projected for the search screen. */
    @Query(
        """
        SELECT n.id, n.folderId, n.title, substr(n.plainText, 1, 240) AS excerpt,
               n.createdAt, n.updatedAt, n.pinned, n.favourite, n.archived,
               n.trashedAt, n.colorArgb, n.dailyDate, n.locked
        FROM notes n
        JOIN notes_fts f ON f.noteId = n.id
        WHERE notes_fts MATCH :query AND n.trashedAt IS NULL AND n.archived = 0
        ORDER BY n.updatedAt DESC
        """,
    )
    suspend fun searchFtsRows(query: String): List<NoteListRow>

    /** Change-signal query (Phase 6.1): the process-lifetime background
     *  triggers in NotaApplication use the active list purely as a
     *  "something changed" pulse and discard the payload. Observing ids
     *  keeps Room's invalidation semantics (an emission per notes-table
     *  write) while collapsing the per-emission cost to one small string
     *  per note — no bodies, no lock columns. */
    @Query("SELECT id FROM notes WHERE trashedAt IS NULL AND archived = 0")
    fun observeActiveIds(): Flow<List<String>>

    /** Semantic-index eligibility input (Phase 6.1): exactly the columns
     *  the eligibility + blank checks read, for notes that pass the
     *  lock/trash/archive gate in SQL. Replaces a full-entity getAll()
     *  on the indexer's status path. */
    @Query(
        "SELECT id, title, plainText FROM notes " +
            "WHERE locked = 0 AND trashedAt IS NULL AND archived = 0",
    )
    suspend fun getIndexCandidates(): List<NoteTextRow>

    /** Performance chapter 2 (F7): every note's link-scan input at
     *  text weight — the [[ ]] backfill reads titles and plain text
     *  only, and must not load full entities (contentHtml, lock
     *  envelopes) for a whole library on a cold start. */
    @Query("SELECT id, title, plainText FROM notes")
    suspend fun getAllNoteTexts(): List<NoteTextRow>

    /** Reading stats (v0.37.0): every untrashed note's stats
     *  input — see [NoteStatsRow]. One pass over the projection;
     *  the calculator derives days, streaks, periods and word
     *  totals from it in memory. The edited day comes from
     *  `contentEditedAt`, never `updatedAt` (fix round 1:
     *  metadata ops bump `updatedAt` without any writing), and
     *  word totals come from the stored `wordCount` column —
     *  never from the body (fix round 2: an unbounded plainText
     *  read fails the whole load past the CursorWindow limit). */
    @Query(
        "SELECT createdAt, contentEditedAt, locked, wordCount FROM notes " +
            "WHERE trashedAt IS NULL",
    )
    suspend fun getStatsRows(): List<NoteStatsRow>

    /** Performance chapter 2 (F3/F6): the library stamp — see
     *  [LibraryStampRow]. A single-row read of `library_meta`;
     *  the query never references the notes table, so a stamp
     *  check costs O(1) however large the library grows. The
     *  COALESCE keeps a database whose counter row was never
     *  seeded at zero. */
    @Query(
        "SELECT COALESCE((SELECT notesWriteGeneration FROM library_meta WHERE id = 1), 0) AS writeGeneration",
    )
    suspend fun getLibraryStampRow(): LibraryStampRow

    /** First-run polish: the raw note count, trashed and archived
     *  rows included — the welcome seeder's existence half of the
     *  freshness check (its other half is the write generation
     *  above, which also remembers notes that are already gone). */
    @Query("SELECT COUNT(*) FROM notes")
    suspend fun countAll(): Int

    /** Search Quality Pass: the scoring corpus for the substring
     *  fallback — every note keyword search may surface, with the
     *  text the scorer reads. Locked notes ride along (their
     *  stored plainText is already empty under the seal, and the
     *  scorer blanks it again by rule). */
    @Query(
        "SELECT id, title, plainText, locked FROM notes " +
            "WHERE trashedAt IS NULL AND archived = 0",
    )
    suspend fun getSearchTexts(): List<SearchTextRow>

    /** Search Quality Pass: scoring texts for a candidate id set
     *  (the FTS pass's hits), at the same weight as [getSearchTexts]. */
    @Query("SELECT id, title, plainText, locked FROM notes WHERE id IN (:ids)")
    suspend fun getSearchTexts(ids: List<String>): List<SearchTextRow>

    /** Search Quality Pass: ids of the notes filed in a folder —
     *  the set a folder rename/delete must re-index for search. */
    @Query("SELECT id FROM notes WHERE folderId = :folderId")
    suspend fun getIdsInFolder(folderId: String): List<String>

    /** [[ ]] autocomplete targets at (id, title) weight (Phase 6.1):
     *  same eligibility and ordering as [observeLinkable]. */
    @Query(
        "SELECT id, title FROM notes WHERE trashedAt IS NULL AND locked = 0 " +
            "ORDER BY title COLLATE NOCASE ASC",
    )
    fun observeLinkableTargets(): Flow<List<NoteLinkTarget>>
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders")
    suspend fun getAll(): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE id = :id")
    suspend fun getById(id: String): FolderEntity?

    /** Case-insensitive folder lookup (Codex R48-F1): the importer's
     *  run cache is seeded once, so a folder deleted after the seed
     *  leaves a dead id in it — re-resolving by name lets the note
     *  reuse a same-named folder another writer recreated, instead
     *  of creating a second folder that differs only by case.
     *  SQLite NOCASE folds ASCII only; a non-ASCII case-variant can
     *  still create a second row (never a crash — there is no unique
     *  index on folder names). */
    @Query("SELECT * FROM folders WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun getByNameIgnoreCase(name: String): FolderEntity?

    @Query("DELETE FROM folders")
    suspend fun deleteAll()

    @Upsert
    suspend fun upsert(folder: FolderEntity)

    @Delete
    suspend fun delete(folder: FolderEntity)
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun observeAll(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): TagEntity?

    /** Case-insensitive tag lookup (Codex R46-F2): the importer's
     *  run cache is seeded once, so a tag added by another writer
     *  after the seed is invisible to it — the exact lookup above
     *  misses a case-variant (`Foo` in the database, `foo` in the
     *  note), and creating it would leave two tags differing only
     *  by case. SQLite NOCASE folds ASCII only; a non-ASCII
     *  case-variant in the race window can still create a second
     *  row (never a crash — the unique index is BINARY, so
     *  case-variants do not conflict). */
    @Query("SELECT * FROM tags WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun getByNameIgnoreCase(name: String): TagEntity?

    @Query("SELECT * FROM tags")
    suspend fun getAllTags(): List<TagEntity>

    @Query("SELECT * FROM tags WHERE id = :id")
    suspend fun getById(id: String): TagEntity?

    @Query("DELETE FROM tags")
    suspend fun deleteAllTags()

    @Query("DELETE FROM note_tags")
    suspend fun deleteAllCrossRefs()

    @Upsert
    suspend fun upsert(tag: TagEntity)

    @Delete
    suspend fun delete(tag: TagEntity)

    @Query("SELECT t.* FROM tags t JOIN note_tags nt ON nt.tagId = t.id WHERE nt.noteId = :noteId ORDER BY t.name ASC")
    fun observeForNote(noteId: String): Flow<List<TagEntity>>

    /** Search Quality Pass: a note's tag names — the FTS row's
     *  tagsText and the scorer's tag haystack read the same list. */
    @Query(
        "SELECT t.name FROM tags t JOIN note_tags nt ON nt.tagId = t.id " +
            "WHERE nt.noteId = :noteId ORDER BY t.name ASC",
    )
    suspend fun getTagNamesForNote(noteId: String): List<String>

    /** Search Quality Pass: tag names for a candidate id set,
     *  one row per (note, tag) pair. */
    @Query(
        "SELECT nt.noteId AS noteId, t.name AS tagName FROM note_tags nt " +
            "JOIN tags t ON t.id = nt.tagId WHERE nt.noteId IN (:noteIds)",
    )
    suspend fun getTagNamesForNotes(noteIds: List<String>): List<NoteTagNameRow>

    /** Search Quality Pass: ids of the notes carrying a tag —
     *  the set a tag rename/delete must re-index for search. */
    @Query("SELECT noteId FROM note_tags WHERE tagId = :tagId")
    suspend fun getNoteIdsForTag(tagId: String): List<String>

    @Query("SELECT * FROM note_tags")
    fun observeAllCrossRefs(): Flow<List<NoteTagCrossRef>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun link(crossRef: NoteTagCrossRef)

    @Query("DELETE FROM note_tags WHERE noteId = :noteId AND tagId = :tagId")
    suspend fun unlink(noteId: String, tagId: String)

    @Query("DELETE FROM note_tags WHERE noteId = :noteId")
    suspend fun unlinkAllForNote(noteId: String)
}

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE noteId = :noteId ORDER BY createdAt ASC")
    fun observeForNote(noteId: String): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE noteId = :noteId ORDER BY createdAt ASC")
    suspend fun getForNote(noteId: String): List<AttachmentEntity>

    @Query("SELECT * FROM attachments")
    suspend fun getAll(): List<AttachmentEntity>

    @Query("SELECT * FROM attachments WHERE id = :id")
    suspend fun getById(id: String): AttachmentEntity?

    @Query("DELETE FROM attachments")
    suspend fun deleteAll()

    @Upsert
    suspend fun upsert(attachment: AttachmentEntity)

    @Delete
    suspend fun delete(attachment: AttachmentEntity)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE enabled = 1 ORDER BY triggerAt ASC")
    fun observeEnabled(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders")
    suspend fun getAll(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getById(id: String): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE noteId = :noteId")
    suspend fun getForNote(noteId: String): List<ReminderEntity>

    /** Phase 5.1: every reminder row (pending + spent), for the
     *  Reminders screen and the alarm reconciler. */
    @Query("SELECT * FROM reminders ORDER BY triggerAt ASC")
    fun observeAll(): Flow<List<ReminderEntity>>

    /** Phase 5.1: a note's reminder rows as they change (editor state). */
    @Query("SELECT * FROM reminders WHERE noteId = :noteId ORDER BY triggerAt ASC")
    fun observeForNote(noteId: String): Flow<List<ReminderEntity>>

    @Query("DELETE FROM reminders")
    suspend fun deleteAll()

    @Upsert
    suspend fun upsert(reminder: ReminderEntity)

    @Delete
    suspend fun delete(reminder: ReminderEntity)

    /** PR #53 (Codex R3, tightened R4, rule-guarded R6): the fire
     *  path's conditional advance — moves the trigger only while
     *  the row is still enabled AND still at [expectedTriggerAt],
     *  the trigger the caller read, AND still carrying
     *  [expectedRepeatRule], the rule the caller read (the IS
     *  comparison is null-safe). A reminder the user completed
     *  (or removed) after the caller's read is never resurrected
     *  by a stale snapshot, one they RESCHEDULED keeps the user's
     *  new time instead of being overwritten by the stale-derived
     *  next occurrence, and one whose RULE alone they edited
     *  (daily → weekly at the same time) keeps the user's rule —
     *  the stale-rule advance loses rather than landing an extra
     *  occurrence the new rule would never have produced.
     *  Returns the number of rows written: 1 = advanced, 0 = the
     *  row was completed, deleted, rescheduled, or re-ruled in
     *  between. */
    @Query("UPDATE reminders SET triggerAt = :triggerAt WHERE id = :id AND enabled = 1 AND triggerAt = :expectedTriggerAt AND repeatRule IS :expectedRepeatRule")
    suspend fun advanceTriggerIfEnabled(
        id: String,
        triggerAt: Long,
        expectedTriggerAt: Long,
        expectedRepeatRule: String?,
    ): Int

    /** PR #53 (Codex R3): the targeted spend — flips ONLY the
     *  enabled flag on the live row, so fields a concurrent edit
     *  changed after a caller's read survive the spend. */
    @Query("UPDATE reminders SET enabled = 0 WHERE id = :id")
    suspend fun spendById(id: String): Int
}

@Dao
interface NoteVersionDao {
    @Query("SELECT * FROM note_versions WHERE noteId = :noteId ORDER BY createdAt DESC")
    fun observeForNote(noteId: String): Flow<List<NoteVersionEntity>>

    /** Phase 3a: bulk read for the guest→account library copy. */
    @Query("SELECT * FROM note_versions")
    suspend fun getAll(): List<NoteVersionEntity>

    /** Phase 6 (PR #43): one version by id, for restore. */
    @Query("SELECT * FROM note_versions WHERE id = :id")
    suspend fun getById(id: String): NoteVersionEntity?

    /** Phase 6 (PR #43): a note's versions, newest first — the
     *  prune's input (1.x reads the rows and prunes in code too). */
    @Query("SELECT * FROM note_versions WHERE noteId = :noteId ORDER BY createdAt DESC")
    suspend fun getForNote(noteId: String): List<NoteVersionEntity>

    @Insert
    suspend fun insert(version: NoteVersionEntity)

    @Delete
    suspend fun delete(version: NoteVersionEntity)

    /** Phase 6 (PR #43): clearVersions — permanent deletion and
     *  locking wipe a note's history outright (1.x versions.ts). */
    @Query("DELETE FROM note_versions WHERE noteId = :noteId")
    suspend fun deleteForNote(noteId: String)
}

/** Keeps [NoteFtsEntity] in sync with note writes; called by the repository in the
 *  same transaction as the note upsert/delete. */
@Dao
interface NoteFtsDao {
    @Insert
    suspend fun insert(entry: NoteFtsEntity)

    @Query("DELETE FROM notes_fts WHERE noteId = :noteId")
    suspend fun deleteForNote(noteId: String)

    @Query("DELETE FROM notes_fts")
    suspend fun deleteAll()

    /** Codex R45-F2: one note's indexed row, without its stored
     *  entity — the stored row can exceed the CursorWindow, so
     *  searchFts (full entities) cannot prove an oversized note's
     *  FTS row exists. The plainText here is the indexed body,
     *  already bounded by the rebuild's projection cap. */
    @Query("SELECT noteId, title, plainText FROM notes_fts WHERE noteId = :noteId")
    suspend fun ftsRowForNote(noteId: String): NoteFtsRow?
}

/** Codex R45-F2: one note's FTS row at row weight — the indexed
 *  title and body, nothing else. */
data class NoteFtsRow(
    val noteId: String,
    val title: String,
    val plainText: String,
)

@Dao
interface SavedSearchDao {
    @Query("SELECT * FROM saved_searches ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SavedSearchEntity>>

    @Upsert
    suspend fun upsert(search: SavedSearchEntity)

    @Delete
    suspend fun delete(search: SavedSearchEntity)
}

/** Resolved [[backlink]] edges (Phase 1c); written only by NoteRepository. */
@Dao
interface NoteLinkDao {
    /** Notes that link TO [noteId] ("Linked from…"), newest first. */
    @Query(
        """
        SELECT n.* FROM notes n
        JOIN note_links l ON l.sourceId = n.id
        WHERE l.targetId = :noteId AND n.trashedAt IS NULL AND n.locked = 0
        ORDER BY n.updatedAt DESC
        """,
    )
    fun observeIncoming(noteId: String): Flow<List<NoteEntity>>

    /**
     * Notes that [noteId] links TO ("Links"), newest first. The target
     * side filters trash only: a locked target stays listed by title,
     * mirroring how the notes list shows locked notes (opening it
     * lands on its lock gate).
     */
    @Query(
        """
        SELECT n.* FROM notes n
        JOIN note_links l ON l.targetId = n.id
        WHERE l.sourceId = :noteId AND n.trashedAt IS NULL
        ORDER BY n.updatedAt DESC
        """,
    )
    fun observeOutgoing(noteId: String): Flow<List<NoteEntity>>

    /** [observeIncoming] at footer weight (Phase 6.1): same join, same
     *  filters, same order — (id, title, updatedAt) only. */
    @Query(
        """
        SELECT n.id, n.title, n.updatedAt FROM notes n
        JOIN note_links l ON l.sourceId = n.id
        WHERE l.targetId = :noteId AND n.trashedAt IS NULL AND n.locked = 0
        ORDER BY n.updatedAt DESC
        """,
    )
    fun observeIncomingRows(noteId: String): Flow<List<NoteLinkRow>>

    /** [observeOutgoing] at footer weight (Phase 6.1). */
    @Query(
        """
        SELECT n.id, n.title, n.updatedAt FROM notes n
        JOIN note_links l ON l.targetId = n.id
        WHERE l.sourceId = :noteId AND n.trashedAt IS NULL
        ORDER BY n.updatedAt DESC
        """,
    )
    fun observeOutgoingRows(noteId: String): Flow<List<NoteLinkRow>>

    /** Every stored edge (Phase 4.4: the link graph's raw material). */
    @Query("SELECT * FROM note_links")
    fun observeAll(): Flow<List<NoteLinkEntity>>

    @Query("SELECT COUNT(*) FROM note_links")
    suspend fun count(): Int

    @Query("DELETE FROM note_links WHERE sourceId = :sourceId")
    suspend fun deleteForSource(sourceId: String)

    /**
     * (Codex R53-F1): whether [sourceId] may gain an edge to a note
     * titled [title] — the source row still exists, is unlocked and
     * untrashed, and has no edge to any note of that title yet. One
     * indexed query: the import engine's per-note backlink step
     * checks each incoming linker this way, so a linker deleted,
     * trashed or locked after the run's linker snapshot — or a linker
     * that already links to this title — never breaks the note
     * transaction with a foreign-key violation or a duplicate edge.
     * Returns 1 when the edge may be created, 0 otherwise.
     */
    @Query(
        """
        SELECT COUNT(*) FROM notes n
        WHERE n.id = :sourceId AND n.locked = 0 AND n.trashedAt IS NULL
        AND NOT EXISTS (
            SELECT 1 FROM note_links l JOIN notes t ON t.id = l.targetId
            WHERE l.sourceId = :sourceId AND t.title = :title
        )
        """,
    )
    suspend fun canLinkToTitle(sourceId: String, title: String): Int

    @Query("DELETE FROM note_links")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(links: List<NoteLinkEntity>)
}

/**
 * Sync bookkeeping DAO (Phase 3c): tombstones + the key-value sync
 * state, both in the per-account database (see the entities' docs).
 */
@Dao
interface SyncDao {
    @Query("SELECT * FROM tombstones")
    suspend fun getTombstones(): List<TombstoneEntity>

    @Upsert
    suspend fun upsertTombstone(tombstone: TombstoneEntity)

    @Query("DELETE FROM tombstones")
    suspend fun deleteAllTombstones()

    @Query("DELETE FROM tombstones WHERE deletedAt < :cutoffMillis")
    suspend fun purgeTombstonesOlderThan(cutoffMillis: Long)

    @Query("SELECT value FROM sync_meta WHERE key = :key")
    suspend fun getMetaValue(key: String): String?

    @Upsert
    suspend fun putMeta(meta: SyncMetaEntity)
}
