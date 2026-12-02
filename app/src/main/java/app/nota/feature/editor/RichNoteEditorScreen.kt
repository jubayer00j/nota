package app.nota.feature.editor

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatColorReset
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.ui.geometry.Offset
import androidx.compose.material.icons.filled.Edit
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.nota.data.ai.AiErrorKind
import app.nota.data.ai.AiException
import app.nota.data.ai.AiService
import app.nota.data.ai.AiSummaryHtml
import app.nota.data.ai.AiSummaryOutcome
import app.nota.data.ai.AiTagOutcome
import app.nota.data.chart.ChartData
import app.nota.data.chart.ChartParser
import app.nota.data.chart.ChartSerializer
import app.nota.data.attachments.PendingInsertKind
import app.nota.data.attachments.PendingInsertMode
import app.nota.data.attachments.PendingInsertRecord
import app.nota.data.attachments.PendingInsertStore
import app.nota.data.db.DatabaseProvider
import app.nota.data.preferences.PreferencesRepository
import app.nota.data.reminders.PendingReminderRecord
import app.nota.data.reminders.PendingReminderStore
import app.nota.data.reminders.ReminderNotificationText
import app.nota.data.reminders.ReminderRepeat
import app.nota.feature.capture.NotePinShortcut
import app.nota.feature.chart.CHART_BLOCK_EDIT_TAG
import app.nota.feature.chart.ChartEditorDialog
import app.nota.feature.chart.ChartView
import app.nota.feature.export.ExportFormat
import app.nota.feature.export.NoteExport
import app.nota.feature.export.NoteExportDelivery
import app.nota.feature.export.NoteExportDialog
import app.nota.feature.export.ExportSaveStore
import app.nota.feature.reminders.ReminderDialog
import org.koin.compose.koinInject
import app.nota.data.db.AttachmentEntity
import app.nota.data.db.NoteLinkTarget
import app.nota.data.html.CodeSegment
import app.nota.data.html.ChartSegment
import app.nota.data.html.DividerSegment
import app.nota.data.html.DocSegment
import app.nota.data.html.AudioSegment
import app.nota.data.html.FileSegment
import app.nota.data.html.ImageSegment
import app.nota.data.html.NoteDocument
import app.nota.data.html.OpaqueSegment
import app.nota.data.html.OutlineEntry
import app.nota.data.html.QuoteSegment
import app.nota.data.html.TaskTree
import app.nota.data.html.TableCellSpan
import app.nota.data.html.TableSegment
import app.nota.data.html.TaskItem
import app.nota.data.html.TaskListSegment
import app.nota.data.html.TextSegment
import app.nota.data.security.AppLockManager
import app.nota.data.security.NoteLockRecord
import app.nota.data.text.PlainTextCodec
import app.nota.feature.lock.LockNoteDialog
import app.nota.feature.lock.ManageLockDialog
import app.nota.feature.lock.NoteLockGate
import app.nota.ui.theme.LocalNotaDarkTheme
import app.nota.ui.theme.notaEditorBody
import app.nota.ui.theme.NotaSpacing
import coil3.compose.AsyncImage
import com.mohamedrejeb.richeditor.annotation.ExperimentalRichTextApi
import com.mohamedrejeb.richeditor.model.HeadingStyle
import com.mohamedrejeb.richeditor.model.RichSpanStyle
import com.mohamedrejeb.richeditor.model.RichTextState
import com.mohamedrejeb.richeditor.ui.BasicRichTextEditor
import java.text.SimpleDateFormat
import java.time.ZoneId
import java.util.Base64
import java.util.Date
import kotlin.math.roundToInt
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel

/**
 * One row of the editor's working document (stable id across recompositions).
 * Internal (not private) since Phase 6 (PR #43): the version-history
 * preview renders stored HTML through the same read pipeline.
 */
internal data class UiSegment(val id: String, val segment: DocSegment)

/**
 * Phase 3.8: one live block-drag session. [fromIndex] is the
 * dragged segment's index in the working list; [grabOffsetPx] is
 * where inside the block (below its top, list-viewport px) the
 * finger claimed it — the ghost's top is always the pointer Y
 * minus this; [blockHeightPx] is the block's laid-out height at
 * the claim: the placeholder slot holds exactly this height for
 * the whole session.
 */
private data class BlockDragSession(
    val segmentId: String,
    val fromIndex: Int,
    val grabOffsetPx: Float,
    val blockHeightPx: Int,
)

internal fun newUiId(): String = UUID.randomUUID().toString()

/** A copy of the list with the element at [from] moved to [to] (Phase 3.5, D4 drag reorder). */
private fun <T> List<T>.moved(from: Int, to: Int): List<T> =
    toMutableList().apply { add(to, removeAt(from)) }

/**
 * Phase 3.7 origin, Phase 3.8 role: how far a dragged block's
 * leading edge must push past a neighbour's near edge before
 * that neighbour counts as PASSED for the insertion target (see
 * updateDragTarget). A small constant — big enough to read as
 * intent, small enough that reordering even the tallest blocks
 * is a flick, not a haul. It is also the target's hysteresis:
 * once an edge has passed, the finger must retreat the full
 * overshoot to un-pass it, so a parked finger cannot flicker
 * the landing line back and forth across a boundary.
 */
private val BLOCK_SWAP_OVERSHOOT = 24.dp

/**
 * The Phase 1c rich editor — route `note/{noteId}` (unchanged from 1b).
 *
 * The stored HTML is split by [NoteDocument] (the SPIKE-REPORT guard):
 * text-shaped runs are edited with Compose Rich Editor states; tables,
 * task lists, images, charts, quotes, code blocks and dividers are block
 * islands with their own small editors, so nothing the library would
 * mangle ever passes through it. Autosave persists through the VM every
 * ~1.5 s when dirty; the app bar shows the save state. Focus mode fades
 * the chrome while typing; the outline sheet jumps by heading; [[
 * autocomplete inserts literal [[Title]] text (1.x-compatible), resolved
 * into backlink edges by the repository on save.
 */
/**
 * Performance chapter 2 test seams: construction/work counters
 * the F1/F2 pins assert on. Production code only increments;
 * tests read and reset. (richStateConstructions counts states
 * BUILT by richStateFor — cache hits are not constructions.)
 */
internal object EditorPerfProbe {
    @Volatile var syncSegmentsCalls: Int = 0
    @Volatile var richStateConstructions: Int = 0
    fun reset() {
        syncSegmentsCalls = 0
        richStateConstructions = 0
    }
}

/** The footer stats line's text for a note's plain text. */
internal fun docStatsText(plain: String): String {
    val words = plain.split(Regex("\\s+")).count { it.isNotEmpty() }
    val minutes = maxOf(1, (words + 199) / 200)
    return "$words words · $minutes min read"
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalRichTextApi::class)
@Composable
fun RichNoteEditorScreen(
    noteId: String,
    onBack: () -> Unit = {},
    onOpenNote: (String) -> Unit = {},
    // Beginner AI Setup #1 (F6): where the no-key notice's
    // "Open AI settings" action goes (Settings → AI features).
    onOpenAiSettings: () -> Unit = {},
    // Editor Refinement #2 (fix round): a note created this very
    // moment (New note, quick capture, voice) opens IN the editor —
    // there is nothing to read yet, the user came to write. Only an
    // existing note opens for reading. Set by the navigation layer
    // for creation flows only.
    startInEdit: Boolean = false,
    viewModel: RichNoteEditorViewModel = koinViewModel(),
    // Phase 3.6 (G2): the durable picker-insert record + the account
    // seam, injected so UI tests can substitute a temp-dir store.
    pendingInsertStore: PendingInsertStore = koinInject(),
    // v1.0.1: the durable reminder-dialog draft, same seam shape.
    pendingReminderStore: PendingReminderStore = koinInject(),
    // v1.0.1 round 2: the reminder dialog's outcome collector
    // reads the live App Lock state through this manager (see
    // ReminderDialog's isAppLocked seam).
    appLockManager: AppLockManager = koinInject(),
    databaseProvider: DatabaseProvider = koinInject(),
    // Phase 4.1: the BYOK AI orchestration (Summarize / Suggest tags).
    aiService: AiService = koinInject(),
    // Phase 6 (PR #43): the Writing typography preferences — the
    // body style below is derived from them live, so a slider move
    // in Settings re-types every open note surface (editor, read
    // view, version previews) with no restart.
    preferencesRepository: PreferencesRepository = koinInject(),
) {
    LaunchedEffect(noteId) { viewModel.load(noteId) }
    val writingFontSize by preferencesRepository.writingFontSize
        .collectAsState(initial = PreferencesRepository.WRITING_FONT_SIZE_DEFAULT)
    val writingLineHeight by preferencesRepository.writingLineHeight
        .collectAsState(initial = PreferencesRepository.WRITING_LINE_HEIGHT_DEFAULT)
    val editorBodyStyle = notaEditorBody(writingFontSize, writingLineHeight)
    val note by viewModel.note.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val existingTags by viewModel.tagNames.collectAsState()
    val libraryTagNames by viewModel.libraryTagNames.collectAsState()
    val attachments by viewModel.attachments.collectAsState()
    val linkedFrom by viewModel.linkedFrom.collectAsState()
    val links by viewModel.links.collectAsState()
    val linkableNotes by viewModel.linkableNotes.collectAsState()
    val saveState by viewModel.saveState.collectAsState()
    val reminder by viewModel.reminder.collectAsState()
    // Phase 2b lock session state.
    val sessionActive by viewModel.sessionActive.collectAsState()
    val sessionHtml by viewModel.sessionHtml.collectAsState()
    val lockError by viewModel.lockError.collectAsState()
    // Phase 2.5 (F3): live lockout deadline + in-flight flag for the gate.
    val lockoutUntilMillis by viewModel.lockoutUntilMillis.collectAsState()
    val unlockInProgress by viewModel.unlockInProgress.collectAsState()
    var showLockDialog by remember { mutableStateOf(false) }
    var showManageLock by remember { mutableStateOf(false) }
    var lockDialogError by remember { mutableStateOf<String?>(null) }
    var manageFeedback by remember { mutableStateOf<String?>(null) }

    var initializedFor by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var tagsCsv by remember { mutableStateOf("") }
    var folderId by remember { mutableStateOf<String?>(null) }
    var segments by remember { mutableStateOf<List<UiSegment>>(emptyList()) }
    val textStates = remember { mutableMapOf<String, RichTextState>() }
    // Phase 3.8 (Codex finding 3, PR #21): table-cell / task-item
    // field text, hoisted ABOVE the block editors (the textStates
    // pattern). A block's editor composes in two places over a
    // drag — its list slot, then the session GHOST, then the slot
    // again — and a remember() inside the field does not survive
    // that move: the field re-seeded from the stored HTML through
    // a trimming projection, and a later edit wrote the trimmed
    // text back (silent loss of the user's boundary spaces). The
    // state lives here, keyed by block position, so slot and ghost
    // share the very same field state and a remount is a non-event.
    val cellTextStates = remember { mutableMapOf<String, MutableState<String>>() }
    // Phase 6 (rich table cells): the per-cell RICH states — the
    // cellTextStates hoist one level up, because a table cell is a
    // small rich document now, not a plain-text field. Same keys
    // ("<blockId>-<row>-<col>"), same eviction discipline:
    // structural table ops evict BOTH maps together.
    val cellRichStates = remember { mutableMapOf<String, RichTextState>() }
    var activeSegmentId by remember { mutableStateOf<String?>(null) }
    var focusMode by remember { mutableStateOf(false) }
    var docStats by remember { mutableStateOf("") }
    // Performance chapter 2 (F1): the autosave tick's change
    // signal. Rich-text edits never flow through a callback —
    // they land in the hoisted RichTextStates and are only read
    // back at sync time — so dirtiness is OBSERVED: a snapshot
    // flow per composed text state (SegmentDirtyEffect) flips
    // [contentDirty], block content changes go through
    // updateBlock which flips it too, structural mutations
    // (insertBlock / removeBlock / insertBlockAtCaret and the
    // attachment-panel block drop) flip it directly at the
    // mutation site (Codex PR #54 R1: they assign segments
    // without passing through either channel), and the cheap
    // metadata fields (title, folder, tags) are compared
    // against last-synced mirrors. Conversions and the drag
    // commit skip the flag: they persistNow() on the spot.
    // persistNow clears the flag and refreshes the mirrors at
    // call time (snapshot semantics: a later edit re-marks).
    var contentDirty by remember { mutableStateOf(false) }
    var lastSyncedTitle by remember { mutableStateOf<String?>(null) }
    var lastSyncedFolderId by remember { mutableStateOf<String?>(null) }
    var lastSyncedTagsCsv by remember { mutableStateOf("") }

    var menuExpanded by remember { mutableStateOf(false) }
    var insertMenuExpanded by remember { mutableStateOf(false) }
    // PR #50: the "Turn into" strip's expanded state, hoisted
    // like the insert menu's so picking a target (in the toolbar
    // call below) collapses it from the screen's side.
    var turnIntoExpanded by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var linkUrl by remember { mutableStateOf("") }
    // Phase 6 (Editor Refinement #1): the link dialog's honesty
    // state (A10) — true when it was opened on an existing link, in
    // which case linkUrl starts prefilled and Remove link is
    // offered. Plus the two new insert dialogs: table size (A3)
    // and image-from-URL (A6) with its inline-error flag.
    var linkDialogExisting by remember { mutableStateOf(false) }
    var showTableDialog by remember { mutableStateOf(false) }
    // Charts PR-B: the insert-chart dialog (the chart editor,
    // seeded with the default chart; edit opens from the block).
    var showChartInsertDialog by remember { mutableStateOf(false) }
    // PR #51: the one-active-playback controller every audio row
    // in this note shares, in read and edit mode alike; released
    // with the screen so a player can never outlive the note. The
    // recorder sheet's visibility is NOT a remember here (Codex
    // R2 fix): it lives in the ViewModel's recording session, so
    // a configuration change that recreates this screen reopens
    // the sheet on the still-live take.
    val showAudioRecorder = viewModel.recordingSession.sheetVisible
    val audioPlayback = remember { AudioPlaybackController() }
    DisposableEffect(Unit) {
        onDispose { audioPlayback.release() }
    }
    var showImageUrlDialog by remember { mutableStateOf(false) }
    var imageUrl by remember { mutableStateOf("") }
    var imageUrlError by remember { mutableStateOf(false) }
    var showOutline by remember { mutableStateOf(false) }
    var outlineItems by remember { mutableStateOf<List<OutlineEntry>>(emptyList()) }
    var showTemplateDialog by remember { mutableStateOf(false) }
    // Per-note Export #1: the export dialog + its in-flight build flag.
    var showExportDialog by remember { mutableStateOf(false) }
    // Phase 6 (PR #43): the version-history dialog.
    var showVersionHistory by remember { mutableStateOf(false) }
    var exportBusy by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    // v1.0.1: a reminder draft restored after an App Lock re-lock
    // interrupted one of the dialog's external detours (see
    // PendingReminderStore) — non-null only for the dialog session
    // it reopens; a menu-opened dialog always starts from the
    // stored reminder instead.
    var restoredReminderDraft by remember {
        mutableStateOf<PendingReminderRecord?>(null)
    }
    var templateName by remember { mutableStateOf("") }
    var insertImageOnPick by remember { mutableStateOf(false) }
    // Phase 3.5 (D4): the toolbar's file action inserts the picked
    // file AT THE CARET; the attachments section's Add file only
    // imports (mirrors the image flags' split of duties).
    var insertFileOnPick by remember { mutableStateOf(false) }
    // Phase 3.5 (D4): after a caret split-insert, the segment after
    // the block takes the caret at its start (applied once composed).
    var pendingCaretFocusId by remember { mutableStateOf<String?>(null) }
    // Phase 6 (Editor Refinement #2): after a "Make text" conversion,
    // the caret goes to the start of the converted paragraph INSIDE
    // a (possibly merged) text segment — (segment id, paragraph
    // ordinal), resolved through the state's paragraph ranges once
    // the editor has composed, the pendingCaretFocusId pattern one
    // level down.
    var pendingFocusParagraph by remember { mutableStateOf<Pair<String, Int>?>(null) }
    val segmentFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    // Phase 3.8: the drag SESSION state (see BlockDragGesture.kt).
    // While a session is live the document NEVER reorders and
    // neighbours never animate: the dragged block's content rides
    // a ghost overlay positioned by translation only, its list
    // slot renders as an empty placeholder of the same height,
    // and the only thing tracked is the insertion target. The
    // drop commits exactly one reorder + persist.
    var dragSession by remember { mutableStateOf<BlockDragSession?>(null) }
    // The pointer's current Y in list-viewport coordinates. Read
    // ONLY inside the ghost's graphicsLayer (a draw-phase read —
    // moving the finger never recomposes anything) and by the
    // session bookkeeping functions, never during composition.
    var dragPointerY by remember { mutableFloatStateOf(0f) }
    // The insertion target: an index into the COLLAPSED list (the
    // document with the dragged segment lifted out). The origin
    // position — a no-op drop — is the dragged segment's own index.
    var dragTargetIndex by remember { mutableIntStateOf(0) }
    // The segment index a surface down landed on, stashed by the
    // hit-test for the session start that follows a claim (the
    // pendingCaretFocusId pattern — hit-test and claim are two
    // calls for the same down, with no interleaving down between).
    var pendingDragIndex by remember { mutableIntStateOf(-1) }
    // Phase 3.8 (Codex review, PR #21): the ids of neighbours the
    // ghost has PASSED, accumulated across the whole session.
    // The target counts passed neighbours, but layoutInfo only
    // describes VISIBLE rows — on a long note under auto-scroll a
    // passed row scrolls out of the viewport and would stop
    // counting, walking the target backward while the finger
    // never moved. So crossings are remembered by identity: a
    // visible row joins its set when the edge condition holds
    // and leaves it when it visibly stops holding; an off-screen
    // row keeps its membership (it can only un-pass by sweeping
    // back past the ghost's edge, which makes it visible again
    // first). Plain mutable sets, not snapshot state — read and
    // written only inside the session bookkeeping, never during
    // composition.
    val passedAboveIds = remember { mutableSetOf<String>() }
    val passedBelowIds = remember { mutableSetOf<String>() }
    // The landing line's Y (list-viewport px), computed by the
    // session bookkeeping and held as state so the overlay can
    // read it INSIDE the line's graphicsLayer — a draw-phase
    // read. Computing it during composition instead would
    // subscribe the overlay to layoutInfo, and every auto-scroll
    // tick would recompose the ghost (Codex review, PR #21).
    val landingLineY = remember { mutableStateOf<Float?>(null) }
    // Phase 3.6 (G4): true while a two-finger image pinch is live —
    // the list must not scroll under it.
    var imagePinchActive by remember { mutableStateOf(false) }
    // Phase 3.6 (G2): while a picker insert's flush is in flight the
    // editor is frozen (barrier at the end of the Scaffold body) —
    // edits landing between the snapshot and the picker launch are
    // in neither the flushed body nor the staged record, and a
    // process death in the picker would lose them.
    var pickerFlushPending by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    // Phase 3.6 (G3): read mode. A note opens for READING (Noma
    // parity); ✓/back in edit mode returns here, not out of the
    // note. The mode is ephemeral UI state, never persisted.
    // Phase 6 (Editor Refinement #2): entering edit mode is
    // deliberate — the pencil is the ONLY door in an existing note.
    // Read mode used to treat every tap (body, title, blocks, the
    // empty area below) as a door into edit mode, which also made
    // its text unselectable: the press that starts a copy was
    // consumed as a tap. Read content is now genuinely read-only
    // and selectable. The one exception is a brand-new note
    // ([startInEdit]): it opens in the editor directly.
    var editing by remember { mutableStateOf(startInEdit) }
    val density = LocalDensity.current
    val view = LocalView.current

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val bringIntoView = remember { BringIntoViewRequester() }
    // Phase 1.5 fix 2: focus target for "tap below the last block".
    val trailingFocusRequester = remember { FocusRequester() }
    // Phase 6 (Editor Refinement #2): the task-list item whose field
    // currently holds focus, as (segment id, item path) — the
    // target of the toolbar's "Make text" action. Set when a task
    // item field gains focus (the TableBlock selected-cell pattern),
    // cleared when a text/quote editor takes focus instead.
    var focusedTaskItem by remember { mutableStateOf<Pair<String, List<Int>>?>(null) }
    // Phase 6 (rich table cells): the table cell currently holding
    // focus, as (segment id, row, column). While a cell is focused
    // the formatting toolbar routes to the CELL's rich state (see
    // toolbarState below) and its block-style row hides — a cell
    // holds inline formatting and paragraphs, never headings or
    // note-level lists. Set when a cell field gains focus, cleared
    // when a text/quote editor or a task item takes focus instead.
    var focusedTableCell by remember { mutableStateOf<Triple<String, Int, Int>?>(null) }

    val current = note
    // Phase 2b: a locked note initialises from the SESSION's decrypted
    // body only — the stored contentHtml is an envelope and must never
    // reach the editor. While gated, the session has not started and
    // no segments are built at all.
    // Performance chapter 2 (F4): the screen seeds from the
    // ViewModel's SINGLE parse of the note (or of the session's
    // decrypted body) — it no longer parses the stored HTML again
    // here in composition.
    val seedSegments = if (current?.locked == true) {
        viewModel.sessionSegments
    } else {
        viewModel.loadedSegments
    }
    if (current != null && seedSegments != null && initializedFor != current.id) {
        initializedFor = current.id
        title = current.title
        folderId = current.folderId
        segments = NoteDocument.ensureTrailingTextSegment(
            seedSegments,
        ).map { UiSegment(newUiId(), it) }
        // F1: the stats line is seeded from the parse's own plain
        // text, so opening a note shows its counts immediately —
        // no syncSegments pass is needed (or paid) for it.
        docStats = docStatsText(NoteDocument.plainText(seedSegments))
        lastSyncedTitle = current.title
        lastSyncedFolderId = current.folderId
    }
    var tagsSeeded by remember { mutableStateOf(false) }
    if (!tagsSeeded && existingTags.isNotEmpty()) {
        tagsCsv = existingTags.joinToString(", ")
        lastSyncedTagsCsv = tagsCsv
        tagsSeeded = true
    }

    fun richStateFor(ui: UiSegment): RichTextState {
        textStates[ui.id]?.let { return it }
        EditorPerfProbe.richStateConstructions++
        val state = RichTextState()
        when (val s = ui.segment) {
            is TextSegment -> state.setHtml(s.html)
            is QuoteSegment -> state.setHtml(s.innerHtml)
            else -> Unit
        }
        textStates[ui.id] = state
        return state
    }

    fun syncSegments(): List<DocSegment> {
        EditorPerfProbe.syncSegmentsCalls++
        return segments.map { ui ->
            when (val s = ui.segment) {
                is TextSegment -> TextSegment(textStates[ui.id]?.toHtml() ?: s.html)
                is QuoteSegment -> QuoteSegment(textStates[ui.id]?.toHtml() ?: s.innerHtml)
                else -> s
            }
        }
    }

    /** F1: [synced] lets the autosave tick hand over the ONE
     *  syncSegments pass it already made, so a dirty tick
     *  serialises exactly once end to end. Every other caller
     *  syncs here. Either way the dirty flag and the metadata
     *  mirrors are refreshed at call time.
     *
     *  Codex PR #54 R8: the footer stats are also recomputed
     *  HERE, from the very segments being persisted. Content-
     *  changing callers that persist on the spot (block
     *  conversions, the AI-summary insert, the Done flush) clear
     *  the dirty flag as they go, so the dirty-gated tick never
     *  refreshes the stats afterwards and the footer kept the
     *  pre-action counts until the next edit or reopen. One
     *  plainText pass on an explicit action is cheap; the tick
     *  hands over its [synced] pass, so a dirty tick still pays
     *  exactly one pass for stats — now paid inside here. */
    fun persistNow(synced: List<DocSegment>? = null, then: () -> Unit = {}) {
        val toPersist = synced ?: syncSegments()
        docStats = docStatsText(NoteDocument.plainText(toPersist))
        contentDirty = false
        lastSyncedTitle = title
        lastSyncedFolderId = folderId
        lastSyncedTagsCsv = tagsCsv
        viewModel.persist(title, toPersist, folderId, tagsCsv, then)
    }

    /**
     * Phase 6 (PR #43): re-seeds the working document from a row
     * the VM just restored — the editor's buffer must show the
     * restored title + content, not the pre-restore text. Every
     * hoisted editor state goes with the old segments (they are
     * keyed by segment/cell identity), and focus routes reset:
     * the caret lands wherever the fresh composition puts it.
     */
    fun reloadAfterRestore(restored: app.nota.data.db.NoteEntity) {
        textStates.clear()
        cellRichStates.clear()
        cellTextStates.clear()
        activeSegmentId = null
        focusedTableCell = null
        focusedTaskItem = null
        title = restored.title
        folderId = restored.folderId
        // F4: the VM parsed the restored row once already (its
        // baseline came from the same parse); re-seed from it.
        val reseeded = NoteDocument.ensureTrailingTextSegment(
            viewModel.restoredSegments ?: NoteDocument.parse(restored.contentHtml),
        )
        segments = reseeded.map { UiSegment(newUiId(), it) }
        // Codex PR #54 R4: the footer stats are recomputed here,
        // from the restored segments, exactly as the seed computes
        // them. Pre-F1 the unconditional autosave tick refreshed
        // the stats within 1.5 s of a restore and masked the gap;
        // the F1 tick recomputes only on a DIRTY tick, and a
        // restore is not dirty (contentDirty is cleared below) —
        // without this line the footer keeps showing the previous
        // version's word count and read time until the next edit
        // or reopen.
        docStats = docStatsText(NoteDocument.plainText(reseeded))
        contentDirty = false
        lastSyncedTitle = restored.title
        lastSyncedFolderId = restored.folderId
    }

    fun updateBlock(id: String, segment: DocSegment) {
        // F1: block-level changes (read-mode task toggles above
        // all — they never enter edit mode) mark the document
        // dirty so the next tick persists them.
        contentDirty = true
        segments = segments.map { if (it.id == id) it.copy(segment = segment) else it }
    }

    // ---- Phase 4.1: AI actions (Summarize / Suggest tags) --------
    // User-initiated only, confirm-before-apply: the model's output
    // lands in a sheet/dialog and touches the note only on Insert /
    // Apply. The in-flight call is a Job the progress dialog's
    // Cancel button cancels (which also cancels the HTTP request).
    // With no key saved for the active provider the service throws
    // NO_KEY, whose message points at Settings → AI features —
    // the same dialog shows mapped provider errors in calm form.
    var aiJob by remember { mutableStateOf<Job?>(null) }
    var aiBusyLabel by remember { mutableStateOf<String?>(null) }
    var aiNotice by remember { mutableStateOf<String?>(null) }
    // Beginner AI Setup #1 (F6): whether the current notice is a
    // setup gap (no key / provider not finished) — only those
    // notices offer the "Open AI settings" way out.
    var aiNoticeNeedsSetup by remember { mutableStateOf(false) }
    var aiSummary by remember { mutableStateOf<AiSummaryOutcome?>(null) }
    var aiTags by remember { mutableStateOf<AiTagOutcome?>(null) }

    fun runAiAction(label: String, action: suspend () -> Unit) {
        aiBusyLabel = label
        aiJob = scope.launch {
            try {
                action()
            } catch (e: AiException) {
                aiNoticeNeedsSetup = e.kind == AiErrorKind.NO_KEY ||
                    e.kind == AiErrorKind.NOT_CONFIGURED
                aiNotice = e.displayMessage
            } catch (e: CancellationException) {
                // The user's Cancel — nothing to report. Rethrow so
                // the coroutine ends as cancelled, not completed.
                throw e
            } finally {
                aiBusyLabel = null
                aiJob = null
            }
        }
    }

    fun startSummarize() {
        runAiAction("Summarize") {
            aiSummary = aiService.summarize(
                title = title,
                plainText = NoteDocument.plainText(syncSegments()),
            )
        }
    }

    fun startSuggestTags() {
        runAiAction("Suggest tags") {
            aiTags = aiService.suggestTags(
                title = title,
                plainText = NoteDocument.plainText(syncSegments()),
                existingTagNames = libraryTagNames,
                currentTagNames = parseTagsCsv(tagsCsv),
            )
        }
    }

    /**
     * Phase 1.5 fix 2: the working document always ends with a text
     * segment to hold a caret below the last block. Re-applied after
     * structural edits only (insert/remove), never per keystroke.
     */
    fun ensureTrailing(list: List<UiSegment>): List<UiSegment> = when {
        list.isEmpty() -> listOf(UiSegment(newUiId(), TextSegment("")))
        list.last().segment is TextSegment -> list
        else -> list + UiSegment(newUiId(), TextSegment(""))
    }

    fun removeBlock(id: String) {
        // Codex P2 (PR #41): a removed block takes its focus routes
        // and hoisted cell states with it — a stale focused-cell
        // route would keep the toolbar aiming at an orphan state
        // whose edits go nowhere, and its map entry would linger.
        if (focusedTableCell?.first == id) focusedTableCell = null
        if (focusedTaskItem?.first == id) focusedTaskItem = null
        evictCellTextStates(cellTextStates, id)
        evictCellRichStates(cellRichStates, id)
        // Codex PR #54 R1: a structural removal bypasses
        // updateBlock and the dirty effect — flip the flag or
        // the F1 tick never autosaves it.
        contentDirty = true
        segments = ensureTrailing(segments.filterNot { it.id == id })
    }

    fun insertBlock(segment: DocSegment) {
        // Codex PR #54 R1: same structural-dirty rule as
        // removeBlock — the tick must see a pure insert.
        contentDirty = true
        val ui = UiSegment(newUiId(), segment)
        val activeIndex = segments.indexOfFirst { it.id == activeSegmentId }
        segments = ensureTrailing(
            if (activeIndex >= 0) {
                segments.toMutableList().apply { add(activeIndex + 1, ui) }
            } else {
                segments + ui
            },
        )
    }

    /**
     * Phase 3.5 (D4): inserts [block] AT the caret of the active text
     * or quote segment, splitting the segment there — the pre-3.5
     * insert path always landed attachment blocks at the very end of
     * the note. When the active segment is itself a block (or nothing
     * is active, or its state was never created) this falls back to
     * [insertBlock]'s after-the-active-segment placement. Empty split
     * halves are dropped by the segment-type emptiness rules; the
     * surviving left half keeps the active segment's id, with its
     * live state re-seeded to exactly the left HTML; the caret lands
     * at the start of the segment after the block (via
     * [pendingCaretFocusId]).
     */
    fun insertBlockAtCaret(block: DocSegment) {
        val activeIndex = segments.indexOfFirst { it.id == activeSegmentId }
        val active = segments.getOrNull(activeIndex)
        val activeSegment = active?.segment
        val state = active?.let { textStates[it.id] }
        if (active == null || state == null ||
            (activeSegment !is TextSegment && activeSegment !is QuoteSegment)
        ) {
            insertBlock(block)
            return
        }
        // Codex PR #54 R1: the split path below assigns segments
        // directly (twice, when a caret segment is minted) —
        // dirty once here so both assignments are covered. (The
        // fallback above delegates to insertBlock, which dirties
        // itself.)
        contentDirty = true
        val isQuote = activeSegment is QuoteSegment
        val split = splitHtmlAtCaret(state)
        fun sideKept(html: String): Boolean = if (isQuote) {
            PlainTextCodec.htmlToText(html).isNotBlank()
        } else {
            !NoteDocument.isEmptyTextSegment(TextSegment(html))
        }
        val blockUi = UiSegment(newUiId(), block)
        val rebuilt = mutableListOf<UiSegment>()
        rebuilt += segments.subList(0, activeIndex)
        if (sideKept(split.leftHtml)) {
            state.setHtml(split.leftHtml)
            rebuilt += UiSegment(
                active.id,
                if (isQuote) QuoteSegment(split.leftHtml) else TextSegment(split.leftHtml),
            )
        } else {
            textStates.remove(active.id)
            segmentFocusRequesters.remove(active.id)
        }
        rebuilt += blockUi
        var focusId: String? = null
        if (sideKept(split.rightHtml)) {
            val rightUi = UiSegment(
                newUiId(),
                if (isQuote) QuoteSegment(split.rightHtml) else TextSegment(split.rightHtml),
            )
            rebuilt += rightUi
            focusId = rightUi.id
        }
        rebuilt += segments.subList(activeIndex + 1, segments.size)
        segments = ensureTrailing(rebuilt)
        if (focusId == null) {
            // No right half (the caret sat at the end of the text).
            // The caret belongs DIRECTLY after the inserted block:
            // if the segment immediately after it is text/quote,
            // focus that; otherwise the next content is another
            // block, so create a caret segment between the two
            // blocks rather than letting typing resume at some
            // later text segment (the trailing tail always exists,
            // so a plain "next text anywhere" lookup would skip
            // past the intervening block). The fresh segment is
            // empty mid-document text — it serialises to nothing
            // until typed in. (Codex, PR #18, two rounds.)
            val blockIndex = segments.indexOfFirst { it.id == blockUi.id }
            val next = segments.getOrNull(blockIndex + 1)
            focusId = if (next?.segment is TextSegment || next?.segment is QuoteSegment) {
                next.id
            } else {
                val caretUi = UiSegment(newUiId(), TextSegment(""))
                segments = ensureTrailing(
                    segments.toMutableList().also { it.add(blockIndex + 1, caretUi) },
                )
                caretUi.id
            }
        }
        if (focusId != null) {
            activeSegmentId = focusId
            pendingCaretFocusId = focusId
        }
    }

    /**
     * Phase 6 (Editor Refinement #2): re-wrap conversion output as
     * working segments. The pure conversions report, per output
     * segment, which INPUT segment it derives from
     * ([NoteDocument.ParagraphConversion.sourceIndices]); the FIRST
     * output deriving from an input keeps that input's id — its
     * live state and field keys stay attached — and every other
     * output is minted fresh.
     */
    fun rewrapConversion(conversion: NoteDocument.ParagraphConversion): List<UiSegment> {
        val inputIds = segments.map { it.id }
        val used = mutableSetOf<String>()
        return conversion.segments.mapIndexed { index, segment ->
            val sourceId = conversion.sourceIndices.getOrNull(index)
                ?.let { inputIds.getOrNull(it) }
            if (sourceId != null && used.add(sourceId)) {
                UiSegment(sourceId, segment)
            } else {
                UiSegment(newUiId(), segment)
            }
        }
    }

    /** Drops the live text state of every working segment whose id
     *  did not survive a rebuild — a state keyed to a dead segment
     *  would otherwise linger (and its focus requester with it). */
    fun dropDeadTextStates(rebuilt: List<UiSegment>) {
        val alive = rebuilt.map { it.id }.toSet()
        textStates.keys.removeAll { it !in alive }
        segmentFocusRequesters.keys.removeAll { it !in alive }
    }

    /**
     * Phase 6 (Editor Refinement #2): "Make task" — the caret's
     * paragraph of the active text segment becomes a task item.
     * The split parts come from the editor state's own range
     * serialisation ([paragraphPartsAtCaret]); the segment surgery
     * is [NoteDocument.paragraphToTask]'s. Afterwards the caret
     * lands at the start of the first text segment AFTER the task
     * list (the insertBlockAtCaret focus discipline).
     */
    fun makeTaskAtCaret() {
        val activeIndex = segments.indexOfFirst { it.id == activeSegmentId }
        val active = segments.getOrNull(activeIndex) ?: return
        if (active.segment !is TextSegment) return
        val state = textStates[active.id] ?: return
        val parts = paragraphPartsAtCaret(state) ?: return
        // The conversion consumes the LIVE document (the active
        // segment's state is its source of truth, via syncSegments)
        // — the same HTML the parts were cut from.
        val conversion = NoteDocument.paragraphToTask(
            syncSegments(), activeIndex,
            parts.beforeHtml, parts.paragraphHtml, parts.afterHtml,
        ) ?: return
        val rebuilt = rewrapConversion(conversion)
        val taskUi = rebuilt[conversion.convertedIndex]
        // The task list at the conversion point was created or
        // extended: its item indices shifted, so its field states
        // are evicted (the TaskListBlock discipline) and re-seed
        // from the segments.
        evictCellTextStates(cellTextStates, taskUi.id)
        // A text half that kept the active id needs its live state
        // re-seeded to exactly that half's HTML: before the task
        // list it is the before-half, after it the after-half.
        val survivor = rebuilt.firstOrNull { it.id == active.id && it.segment is TextSegment }
        if (survivor != null) {
            val survivorIndex = rebuilt.indexOf(survivor)
            state.setHtml(
                if (survivorIndex < conversion.convertedIndex) {
                    parts.beforeHtml
                } else {
                    parts.afterHtml
                },
            )
        }
        dropDeadTextStates(rebuilt)
        segments = ensureTrailing(rebuilt)
        val taskIndex = segments.indexOfFirst { it.id == taskUi.id }
        val follower = segments.subList(taskIndex + 1, segments.size)
            .firstOrNull { it.segment is TextSegment || it.segment is QuoteSegment }
        if (follower != null) {
            activeSegmentId = follower.id
            pendingCaretFocusId = follower.id
        }
        persistNow()
    }

    /**
     * Phase 6 (Editor Refinement #2): "Make text" — the focused task
     * item becomes plain paragraph(s) again, through
     * [NoteDocument.taskItemToText]. The text segment the paragraph
     * lands in is re-seeded from the merged HTML (when it already
     * had a live state) and takes the caret at the converted
     * paragraph's start.
     */
    fun makeTextFromFocusedTaskItem() {
        val (blockId, itemPath) = focusedTaskItem ?: return
        // Phase 6 (nested checklists): "Make text" converts a
        // TOP-LEVEL item only, and only one with no children —
        // converting a parent would orphan its subtree, and the
        // document-level conversion has no nested form (outdent
        // first, then convert).
        if (itemPath.size != 1) return
        val itemIndex = itemPath.single()
        val blockIndex = segments.indexOfFirst { it.id == blockId }
        val block = segments.getOrNull(blockIndex) ?: return
        if (block.segment !is TaskListSegment) return
        val focusedItem = (block.segment as TaskListSegment)
            .items.getOrNull(itemIndex) ?: return
        if (focusedItem.children.isNotEmpty()) return
        val conversion = NoteDocument.taskItemToText(
            syncSegments(), blockIndex, itemIndex,
        ) ?: return
        val rebuilt = rewrapConversion(conversion)
        val textUi = rebuilt[conversion.convertedIndex]
        // Every task list in the output had its items shifted by
        // the split: evict their field states (and the source
        // block's, when its id did not survive at all).
        rebuilt.forEach { ui ->
            if (ui.segment is TaskListSegment) {
                evictCellTextStates(cellTextStates, ui.id)
            }
        }
        if (rebuilt.none { it.id == blockId }) {
            evictCellTextStates(cellTextStates, blockId)
        }
        dropDeadTextStates(rebuilt)
        textStates[textUi.id]?.setHtml((textUi.segment as TextSegment).html)
        segments = ensureTrailing(rebuilt)
        focusedTaskItem = null
        activeSegmentId = textUi.id
        pendingFocusParagraph = textUi.id to conversion.convertedOrdinal
        persistNow()
    }

    /**
     * PR #50: the shared tail of the two caret-split "Turn into"
     * conversions (quote, code) — [makeTaskAtCaret]'s discipline:
     * rebuild the segment ids through the conversion contract, a
     * surviving text half re-seeded from the caret parts (the half
     * that kept the active segment's id IS the still-mounted
     * editor), dead states dropped, the trailing text segment
     * guaranteed, then persist. Where the caret lands afterwards is
     * each conversion's one difference, expressed by [focus].
     */
    fun applyCaretBlockConversion(
        conversion: NoteDocument.ParagraphConversion,
        active: UiSegment,
        parts: ParagraphParts,
        focus: (List<UiSegment>) -> Unit,
    ) {
        val rebuilt = rewrapConversion(conversion)
        val survivor = rebuilt.firstOrNull {
            it.id == active.id && it.segment is TextSegment
        }
        if (survivor != null) {
            val survivorIndex = rebuilt.indexOf(survivor)
            textStates[survivor.id]?.setHtml(
                if (survivorIndex < conversion.convertedIndex) {
                    parts.beforeHtml
                } else {
                    parts.afterHtml
                },
            )
        }
        dropDeadTextStates(rebuilt)
        val ensured = ensureTrailing(rebuilt)
        segments = ensured
        focus(ensured)
        persistNow()
    }

    /**
     * PR #50 ("Turn into" -> Quote): the caret's paragraph (or
     * heading) becomes a quote block. The caret follows INTO the
     * quote — a quote is a text-bearing field with a focus
     * requester, unlike a task list, so the split-insert focus
     * pattern applies directly.
     */
    fun makeQuoteAtCaret() {
        val active = segments.firstOrNull { it.id == activeSegmentId } ?: return
        if (active.segment !is TextSegment) return
        val state = textStates[active.id] ?: return
        val parts = paragraphPartsAtCaret(state) ?: return
        val activeIndex = segments.indexOfFirst { it.id == active.id }
        if (activeIndex < 0) return
        val conversion = NoteDocument.paragraphToQuote(
            syncSegments(), activeIndex,
            parts.beforeHtml, parts.paragraphHtml, parts.afterHtml,
        ) ?: return
        applyCaretBlockConversion(conversion, active, parts) { ensured ->
            val quoteUi = ensured[conversion.convertedIndex]
            activeSegmentId = quoteUi.id
            pendingCaretFocusId = quoteUi.id
        }
    }

    /**
     * PR #50 ("Turn into" -> Code block): the caret's paragraph (or
     * heading) becomes a code block holding its plain text. A code
     * field cannot take a focus requester (its editor is a plain
     * text field), so the caret follows Make task's discipline:
     * the first text/quote segment after the converted block.
     */
    fun makeCodeAtCaret() {
        val active = segments.firstOrNull { it.id == activeSegmentId } ?: return
        if (active.segment !is TextSegment) return
        val state = textStates[active.id] ?: return
        val parts = paragraphPartsAtCaret(state) ?: return
        val activeIndex = segments.indexOfFirst { it.id == active.id }
        if (activeIndex < 0) return
        val conversion = NoteDocument.paragraphToCode(
            syncSegments(), activeIndex,
            parts.beforeHtml, parts.paragraphHtml, parts.afterHtml,
        ) ?: return
        applyCaretBlockConversion(conversion, active, parts) { ensured ->
            val follower = ensured.drop(conversion.convertedIndex + 1)
                .firstOrNull { it.segment is TextSegment || it.segment is QuoteSegment }
            if (follower != null) {
                activeSegmentId = follower.id
                pendingCaretFocusId = follower.id
            }
        }
    }

    /**
     * PR #50 ("Turn into" -> Paragraph) for the ACTIVE quote or
     * code block: the whole segment becomes a text segment through
     * [convert] ([NoteDocument.quoteToText] /
     * [NoteDocument.codeToText]), mirroring
     * [makeTextFromFocusedTaskItem]'s landing — the converted
     * segment keeps its identity (its source index is its own), its
     * editor state is re-seeded with the converted HTML (a quote's
     * live state still holds the pre-conversion fragment until
     * told; a code block has no state and seeds fresh), and the
     * caret lands at the start of the converted paragraph.
     */
    fun makeTextFromBlock(
        convert: (List<DocSegment>, Int) -> NoteDocument.ParagraphConversion?,
    ) {
        val activeIndex = segments.indexOfFirst { it.id == activeSegmentId }
        if (activeIndex < 0) return
        val conversion = convert(syncSegments(), activeIndex) ?: return
        val rebuilt = rewrapConversion(conversion)
        val textUi = rebuilt[conversion.convertedIndex]
        dropDeadTextStates(rebuilt)
        textStates[textUi.id]?.setHtml((textUi.segment as TextSegment).html)
        segments = ensureTrailing(rebuilt)
        focusedTaskItem = null
        activeSegmentId = textUi.id
        pendingFocusParagraph = textUi.id to conversion.convertedOrdinal
        persistNow()
    }

    /** Phase 3.6 (G1): a small tick when a dragged block locks into
     *  a new slot — the landing is felt as well as seen. Phase 3.8:
     *  fired when the session's insertion TARGET changes (there
     *  are no mid-drag swaps anymore), so the tick rate is the
     *  target-change rate. */
    fun hapticTick() {
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    /**
     * Segment rows currently laid out, as (segment index, layout
     * info) pairs in document order. The title/meta/attachments
     * rows share the list, but their keys are not segment ids, so
     * they never appear here — a block moves among segments only.
     * All geometry below comes from this layout info (exact laid-
     * out quantities), never from the semantics tree.
     */
    fun visibleSegmentItems(): List<Pair<Int, LazyListItemInfo>> {
        val indexByKey = segments.mapIndexed { i, ui -> ui.id to i }.toMap()
        return listState.layoutInfo.visibleItemsInfo.mapNotNull { info ->
            indexByKey[info.key]?.let { it to info }
        }
    }

    /**
     * Phase 3.8 hit-test for the surface gesture (see
     * BlockDragGesture.kt): is [position] (list-viewport
     * coordinates) on a DRAGGABLE segment — anything but a plain
     * text segment, whose long press is text selection? On a hit
     * the segment index is stashed in [pendingDragIndex] for
     * [beginDragSession]; the geometry itself is re-read there,
     * at claim time, so a hair of list movement during the press
     * cannot stale it.
     */
    fun dragHitTest(position: Offset): Boolean {
        if (!editing) return false
        val hit = visibleSegmentItems().firstOrNull { (index, info) ->
            segments[index].segment !is TextSegment &&
                position.y >= info.offset && position.y < info.offset + info.size
        } ?: return false
        pendingDragIndex = hit.first
        return true
    }

    /**
     * Phase 3.8: the landing line's Y (list-viewport coordinates)
     * for insertion target [target], or null when the boundary
     * cannot be placed from the visible rows. At the origin
     * target the line caps the dragged block's own slot; elsewhere
     * it sits in the gap above the segment that would follow the
     * dropped block — or below the last visible segment when the
     * target is past it. Called ONLY from [updateDragTarget]
     * (event/auto-scroll callbacks), never from composition —
     * see [landingLineY].
     */
    fun computeLandingLineY(target: Int): Float? {
        val session = dragSession ?: return null
        val spacingPx = with(density) { NotaSpacing.sm.toPx() }
        val items = visibleSegmentItems().toMap()
        val from = session.fromIndex
        if (target == from) {
            return items[from]?.let { it.offset - spacingPx / 2f }
        }
        // The collapsed item that would sit AT [target] after the
        // drop is the segment now at [target] (above the gap) or
        // [target] + 1 (below it).
        val following = if (target < from) target else target + 1
        items[following]?.let { return it.offset - spacingPx / 2f }
        // The target is past every visible segment: the line
        // trails the last visible one instead.
        val lastVisible = visibleSegmentItems()
            .lastOrNull { (index, _) -> index != from } ?: return null
        return lastVisible.second.offset + lastVisible.second.size + spacingPx / 2f
    }

    /**
     * Phase 3.8: recompute the insertion target for the live
     * session — called on every drag move and every auto-scroll
     * step. The rule is the 3.7 edge rule, re-targeted: the
     * document does not move, so instead of swapping, a neighbour
     * counts as PASSED once the ghost's leading edge has pushed
     * [BLOCK_SWAP_OVERSHOOT] past the neighbour's near edge —
     * ghost bottom vs the near edge of each block below, ghost
     * top vs the far edge of each block above, all read from the
     * list's own layoutInfo (exact laid-out offsets and sizes).
     * The target is the origin index, minus the blocks passed
     * above, plus the blocks passed below. Passed-ness is
     * accumulated BY SEGMENT ID across the session (see
     * [passedBelowIds]) so rows that scroll out of the viewport
     * under auto-scroll keep counting.
     *
     * Because the thresholds sit on the ghost's EDGES, the rule
     * is grab-point independent: at rest both edges sit inside
     * the block's own slot, nothing counts as passed, and the
     * target is the origin for any grab — including a deep grab
     * on a tall block over a short neighbour, where a
     * pointer/centre rule would retarget before the finger has
     * moved at all. Travel stays the short flick 3.7 shipped
     * (spacing + overshoot), whatever either block's height, and
     * the overshoot doubles as the hysteresis: un-passing needs
     * the full overshoot in retreat.
     *
     * The trailing caret tail clamps the target exactly as the
     * 3.7 swap guard did: the block may pass a real closing
     * paragraph (the commit restores the caret tail below it)
     * but never the empty caret segment itself.
     *
     * Every call also refreshes [landingLineY] — computed here,
     * in event/auto-scroll callbacks rather than composition, so
     * the overlay never subscribes to layoutInfo (see the state's
     * doc).
     */
    fun updateDragTarget() {
        val session = dragSession ?: return
        val overshootPx = with(density) { BLOCK_SWAP_OVERSHOOT.toPx() }
        val ghostTop = dragPointerY - session.grabOffsetPx
        val ghostBottom = ghostTop + session.blockHeightPx
        for ((index, info) in visibleSegmentItems()) {
            if (index == session.fromIndex) continue
            val id = segments[index].id
            if (index < session.fromIndex) {
                if (info.offset + info.size - overshootPx > ghostTop) {
                    passedAboveIds += id
                } else {
                    passedAboveIds -= id
                }
            } else {
                if (info.offset + overshootPx < ghostBottom) {
                    passedBelowIds += id
                } else {
                    passedBelowIds -= id
                }
            }
        }
        val collapsedCount = segments.size - 1
        val last = segments.lastOrNull()?.segment
        val maxTarget = if (last is TextSegment &&
            NoteDocument.isEmptyTextSegment(last)
        ) {
            collapsedCount - 1
        } else {
            collapsedCount
        }
        val newTarget = (session.fromIndex - passedAboveIds.size +
            passedBelowIds.size).coerceIn(0, maxTarget)
        if (newTarget != dragTargetIndex) {
            dragTargetIndex = newTarget
            hapticTick()
        }
        landingLineY.value = computeLandingLineY(newTarget)
    }

    /**
     * Phase 3.8: a surface long press claimed the block at
     * [pendingDragIndex] — open the session. The target starts at
     * the origin (a no-op drop), and any focus a block child (a
     * table cell) raised on the press is cleared: the session owns
     * the finger now, and a same-frame text selection/cursor must
     * not survive into it. Together with the surface gesture's
     * Initial-pass claim this is what makes a cell long press a
     * drag, always — a TAP still focuses and edits the cell.
     */
    fun beginDragSession(downPosition: Offset) {
        val index = pendingDragIndex
        val ui = segments.getOrNull(index) ?: return
        val info = listState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.key == ui.id } ?: return
        dragSession = BlockDragSession(
            segmentId = ui.id,
            fromIndex = index,
            grabOffsetPx = (downPosition.y - info.offset)
                .coerceIn(0f, info.size.toFloat()),
            blockHeightPx = info.size,
        )
        dragPointerY = downPosition.y
        dragTargetIndex = index
        passedAboveIds.clear()
        passedBelowIds.clear()
        focusManager.clearFocus()
        updateDragTarget()
    }

    /**
     * Phase 3.8: the finger lifted — commit the session with
     * EXACTLY ONE reorder (and one persist) when the target
     * differs from the origin. A no-move drop changes nothing and
     * persists nothing.
     */
    fun commitDragSession() {
        val session = dragSession ?: return
        dragSession = null
        landingLineY.value = null
        passedAboveIds.clear()
        passedBelowIds.clear()
        val from = segments.indexOfFirst { it.id == session.segmentId }
        if (from < 0) return
        // The list cannot change during a session, so [from] is
        // the session's origin and the target is already a valid
        // collapsed index; the coerce is belt-and-braces only.
        val target = dragTargetIndex.coerceIn(0, segments.size - 1)
        if (target == from) return
        segments = ensureTrailing(segments.moved(from, target))
        persistNow()
    }

    /**
     * Phase 3.8: the gesture was cancelled (the framework took
     * the pointer). The document was never touched during the
     * session, so there is nothing to undo and nothing to
     * persist — the session simply evaporates.
     */
    fun cancelDragSession() {
        dragSession = null
        landingLineY.value = null
        passedAboveIds.clear()
        passedBelowIds.clear()
    }

    // --- Phase 3.6 (G3): read ⇄ edit mode transitions ----------------

    /** Enters edit mode. Phase 6 (Editor Refinement #2): the pencil
     *  in the app bar is the ONLY caller — read mode has no tap
     *  doors left, so no caret target is carried across the flip. */
    fun enterEdit() {
        editing = true
    }

    /** ✓ / back in edit mode: flush and return to reading the SAME
     *  note — never out to the list. */
    fun exitToRead() {
        persistNow()
        editing = false
    }

    /** Retires a still-staged picker record for this note (Phase 3.6,
     *  G2) — see [leaveNote]. */
    fun retirePendingInsert() {
        pendingInsertStore.peek()
            ?.takeIf { it.noteId == noteId }
            ?.let { pendingInsertStore.clearIf(it.id) }
    }

    /** Leaves the note. If a picker insert is still staged for this
     *  note (its picker never returned a result — the durable record
     *  outlived its usefulness the moment the user walks away), retire
     *  it so a later launch doesn't route back into a finished visit. */
    fun leaveNote() {
        retirePendingInsert()
        persistNow(then = onBack)
    }

    val activeState: RichTextState? = activeSegmentId?.let { textStates[it] }

    // Phase 6 (rich table cells): the state the formatting toolbar
    // (and the link dialog) acts on — the focused CELL's rich state
    // while a cell holds focus, otherwise the active text segment's
    // state, exactly as before.
    val focusedCellState: RichTextState? = focusedTableCell?.let { (blockId, r, c) ->
        cellRichStates["$blockId-$r-$c"]
    }
    val toolbarState: RichTextState? = focusedCellState ?: activeState
    // Phase 6 (Editor Refinement #3): caret geometry per rich
    // field — the entry key is the segment id for text/quote
    // editors, the cell key for table cells — captured from the
    // editors' own layout callbacks (see EditorFieldGeometry).
    // The [[ suggestion popup anchors to the edited field's entry.
    val fieldGeometries = remember { mutableMapOf<String, EditorFieldGeometry>() }

    // Dictation seam (Phase 5): the active editor's insert-at-caret.
    LaunchedEffect(activeSegmentId) {
        viewModel.textInserter = { text ->
            textStates[activeSegmentId]?.let { st -> st.replaceTextRange(st.selection, text) }
        }
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.textInserter = null }
    }

    // Phase 5.4 dictation: one speech session per editor instance
    // (the screen is keyed by note id in the nav graph, so leaving a
    // note disposes its session — a transcript can never leak across
    // notes, and no recogniser runs behind the app). The mic is
    // offered only when the probe says a recogniser can actually
    // run; committed finals are inserted at the caret in order,
    // exactly once each, with 1.x's join rule (one space unless the
    // character before the caret is whitespace or a block start).
    val speechContext = LocalContext.current
    val speechEngine = remember(noteId) {
        app.nota.feature.voice.AndroidSpeechEngine(speechContext, preferencesRepository)
    }
    app.nota.feature.voice.rememberSpeechPermissionRequester(speechEngine)
    val speechController = remember(noteId) {
        app.nota.feature.voice.SpeechSessionController(speechEngine, scope)
    }
    var speechAvailable by remember(noteId) { mutableStateOf(false) }
    val speechSnapshot by speechController.snapshot.collectAsState()
    LaunchedEffect(speechController) {
        speechAvailable = app.nota.feature.voice.VoiceProbeUi.fromProbe(
            runCatching { speechEngine.probe() }.getOrNull(),
        ) is app.nota.feature.voice.VoiceAvailability.Available
    }
    DisposableEffect(speechController) {
        onDispose { speechController.cancel() }
    }
    // Phase 5.4 fix (Codex PR #31): leaving edit mode must end
    // dictation too. The toolbar and status strip unmount in read
    // mode, so a session left running here would keep recording
    // invisibly, with no way to stop it. Both exit paths — the ✓
    // button and the BackHandler — funnel through editing = false
    // (exitToRead), so keying on `editing` covers both. Entering
    // edit mode never starts anything.
    LaunchedEffect(editing) {
        if (!editing) speechController.cancel()
    }
    var insertedDictationSegments by remember(noteId) { mutableIntStateOf(0) }
    LaunchedEffect(speechSnapshot.committed) {
        val committed = speechSnapshot.committed
        while (insertedDictationSegments < committed.size) {
            // No caret right now (edit mode left mid-session): the
            // segment stays pending and drains when the next final
            // lands with a caret present.
            val st = activeState ?: break
            val segment = committed[insertedDictationSegments]
            insertedDictationSegments += 1
            val text = st.annotatedString.text
            val caret = st.selection.end.coerceIn(0, text.length)
            val beforeChar = if (caret > 0) text.substring(caret - 1, caret) else ""
            val insertion = app.nota.feature.voice.SpeechText
                .dictationInsertionText(beforeChar, segment)
            if (insertion.isNotEmpty()) {
                viewModel.insertDictatedText(insertion)
            }
        }
    }
    fun toggleDictation() {
        when (speechSnapshot.state) {
            app.nota.feature.voice.SpeechSessionState.LISTENING ->
                speechController.stop()
            app.nota.feature.voice.SpeechSessionState.IDLE,
            app.nota.feature.voice.SpeechSessionState.ERROR,
            -> speechController.start(Locale.getDefault().toLanguageTag())
            else -> Unit
        }
    }

    // Autosave tick + stats refresh.
    // Performance chapter 2 (F1): the tick is CHANGE-AWARE. It
    // used to sync (serialise every text state), derive stats and
    // call persist every 1.5 s forever — in read mode too — so a
    // huge note paid several whole-document serialisations per
    // tick whether or not anything had changed, and the cost
    // grew with every state ever built. Now an idle tick does
    // literally nothing: no sync, no stats, no persist call. A
    // dirty tick syncs ONCE and hands that single pass to
    // persistNow (which hands it to the VM, whose change check
    // is a segment comparison — no second serialisation).
    LaunchedEffect(initializedFor) {
        if (initializedFor == null) return@LaunchedEffect
        while (true) {
            delay(1500)
            if (segments.isEmpty()) continue
            val metadataDirty = title != lastSyncedTitle ||
                folderId != lastSyncedFolderId ||
                tagsCsv != lastSyncedTagsCsv
            if (!contentDirty && !metadataDirty) continue
            val synced = syncSegments()
            // R8: persistNow recomputes the footer stats from
            // this same pass — no second plainText walk here.
            persistNow(synced)
        }
    }

    // Typewriter scrolling: keep the active segment in view as the caret moves.
    LaunchedEffect(activeState?.selection) {
        if (activeSegmentId != null) {
            runCatching { bringIntoView.bringIntoView() }
        }
    }

    // Phase 3.5 (D4): after a caret split-insert, the caret goes to
    // the start of the segment following the inserted block.
    LaunchedEffect(pendingCaretFocusId) {
        val id = pendingCaretFocusId ?: return@LaunchedEffect
        val ui = segments.firstOrNull { it.id == id }
        if (ui != null) {
            val st = richStateFor(ui)
            st.selection = TextRange(0)
            runCatching { segmentFocusRequesters[id]?.requestFocus() }
        }
        pendingCaretFocusId = null
    }

    // Phase 6 (Editor Refinement #2): the "Make text" caret — the
    // start of the converted paragraph inside its (possibly merged)
    // text segment, resolved through the segment state's own
    // paragraph ranges. An ordinal past the end (the range model
    // and the HTML leaf count disagreeing on an exotic shape)
    // clamps to the last paragraph rather than losing the focus.
    LaunchedEffect(pendingFocusParagraph) {
        val (id, ordinal) = pendingFocusParagraph ?: return@LaunchedEffect
        val ui = segments.firstOrNull { it.id == id }
        if (ui != null) {
            val st = richStateFor(ui)
            val ranges = st.annotatedString.paragraphStyles
            val start = when {
                ranges.isEmpty() -> 0
                ordinal in ranges.indices -> ranges[ordinal].start
                else -> ranges.last().start
            }
            st.selection = TextRange(start)
            runCatching { segmentFocusRequesters[id]?.requestFocus() }
        }
        pendingFocusParagraph = null
    }

    // Phase 3.6 (G1) origin, Phase 3.8 form: auto-scroll while a
    // drag session rides the viewport's edge — the finger can hold
    // still at the edge while the document walks beneath it. In
    // the session model there is no translation to glue: the
    // pointer Y is a viewport quantity and does not change when
    // the list scrolls; what changes is the geometry the target
    // is computed from, so each consumed step simply recomputes
    // the target against the fresh layout. The step grows with
    // how deep into the edge zone the GHOST's visual edge sits;
    // the ghost itself never leaves the finger.
    LaunchedEffect(dragSession?.segmentId) {
        val session = dragSession ?: return@LaunchedEffect
        val zonePx = with(density) { 72.dp.toPx() }
        val maxStepPx = with(density) { 14.dp.toPx() }
        while (true) {
            delay(16)
            if (dragSession?.segmentId != session.segmentId) break
            val info = listState.layoutInfo
            val top = dragPointerY - session.grabOffsetPx
            val bottom = top + session.blockHeightPx
            val step = when {
                top < info.viewportStartOffset + zonePx ->
                    -maxStepPx * ((info.viewportStartOffset + zonePx - top) / zonePx)
                        .coerceIn(0.25f, 1f)
                bottom > info.viewportEndOffset - zonePx ->
                    maxStepPx * ((bottom - (info.viewportEndOffset - zonePx)) / zonePx)
                        .coerceIn(0.25f, 1f)
                else -> 0f
            }
            if (step != 0f) {
                val consumed = listState.scrollBy(step)
                if (consumed != 0f) {
                    updateDragTarget()
                }
            }
        }
    }

    // Phase 3.6 (G3): back in edit mode returns to reading the same
    // note; back in read mode leaves to the list, as before.
    BackHandler(enabled = editing) { exitToRead() }
    BackHandler(enabled = !editing) { leaveNote() }

    // --- Phase 3.6 (G2): picker inserts that survive leaving --------
    //
    // Pre-3.6 the pickers' intent lived in `remember` flags inside
    // this composition. Both the app-lock swap (Lock-after =
    // Immediately relocks when the picker backgrounds the app; the
    // whole nav shell is destroyed, note route and all) and process
    // death in the picker destroyed those flags AND the route back:
    // the file landed in the note (on a later manual reopen, when the
    // registry finally delivered the held result — import-only, the
    // insert intent gone), but the user was left at the notes list.
    // Now the intent is staged durably BEFORE launch and consumed
    // from the record, not from composition memory.

    /** Stages the durable record for a picker about to launch, then
     *  runs [onStaged] — the picker launch itself. The working
     *  document is flushed first AND the staging waits for the
     *  flush: persist is asynchronous, so staging on the caller's
     *  timeline would let a process death in the picker resurrect
     *  the pre-flush body, losing the very edits the staged index,
     *  anchor and caret describe (Codex P2, PR #19). Every persist
     *  path invokes its completion callback (including the
     *  no-change and no-session-key branches), so [onStaged] always
     *  runs exactly once. */
    fun stagePendingInsert(
        kind: PendingInsertKind,
        mode: PendingInsertMode,
        onStaged: () -> Unit,
    ) {
        val activeIndex = segments.indexOfFirst { it.id == activeSegmentId }
        val activeUi = segments.getOrNull(activeIndex)
        val activeSegment = activeUi?.segment
        val textLike = activeSegment is TextSegment || activeSegment is QuoteSegment
        val anchor: String
        val caret: Int
        val caretEnd: Int
        if (mode == PendingInsertMode.INSERT_AT_CARET && activeUi != null && textLike) {
            val state = textStates[activeUi.id]
            // The anchor identifies the target segment after a
            // rebuild; only its DIGEST is staged (the record is a
            // plaintext file — a locked note's words must not sit
            // in it. Codex P1, PR #19).
            anchor = (state?.annotatedString?.text ?: "").take(INSERT_ANCHOR_CHARS)
            caret = state?.selection?.start ?: 0
            caretEnd = state?.selection?.end ?: caret
        } else {
            anchor = ""
            caret = 0
            caretEnd = 0
        }
        val record = PendingInsertRecord(
            accountId = databaseProvider.accountId.value,
            noteId = noteId,
            kind = kind,
            mode = mode,
            segmentIndex = if (mode == PendingInsertMode.INSERT_AT_CARET) {
                activeIndex
            } else {
                -1
            },
            segmentAnchorHash = PendingInsertRecord.anchorHash(anchor),
            segmentAnchorLength = anchor.length,
            caretOffset = caret,
            caretEndOffset = caretEnd,
        )
        // Stage only once the flush has landed (see the doc above):
        // the record and the picker both belong after the write.
        // Freeze input first: from here to the picker launch the
        // snapshot below is the document of record (see
        // pickerFlushPending).
        pickerFlushPending = true
        focusManager.clearFocus()
        persistNow {
            pendingInsertStore.stage(record)
            pickerFlushPending = false
            onStaged()
        }
    }

    /** Inserts [block] at the caret target a staged record saved:
     *  resolve the target segment against the CURRENT list, put the
     *  caret back where the user left it, then run the ordinary
     *  Phase 3.5 caret split-insert. Unresolvable targets degrade to
     *  the ordinary caret insert rather than losing the block. */
    fun insertBlockAtRecordTarget(record: PendingInsertRecord, block: DocSegment) {
        val candidates = segments.map { ui ->
            val textLike = ui.segment is TextSegment || ui.segment is QuoteSegment
            val text = textStates[ui.id]?.annotatedString?.text
                ?: when (val s = ui.segment) {
                    is TextSegment -> PlainTextCodec.htmlToText(s.html)
                    is QuoteSegment -> PlainTextCodec.htmlToText(s.innerHtml)
                    else -> ""
                }
            textLike to text
        }
        val targetIndex = resolveInsertTargetIndex(record, candidates)
        val target = targetIndex?.let { segments.getOrNull(it) }
        if (target == null) {
            insertBlockAtCaret(block)
            return
        }
        activeSegmentId = target.id
        // Restore the SELECTION, not just the caret: Phase 3.5's
        // caret insert deletes a selected range (insert-over-
        // selection), and the round trip must not silently degrade
        // that into an insert-at-start (Codex, PR #19).
        val length = textStates[target.id]?.annotatedString?.text?.length ?: 0
        val start = record.caretOffset.coerceIn(0, length)
        val end = record.selectionEnd.coerceIn(0, length)
        richStateFor(target).selection =
            TextRange(minOf(start, end), maxOf(start, end))
        insertBlockAtCaret(block)
    }

    /** The single funnel every picker result passes through. The
     *  staged record (never a composition flag) decides whether the
     *  pick becomes a block at the saved caret; a cancel simply
     *  retires the record — the user is already back in the note. */
    fun handlePicked(kind: PendingInsertKind, uri: Uri?) {
        val record = pendingInsertStore.peek()
            ?.takeIf { it.noteId == noteId && it.kind == kind }
        if (record != null) pendingInsertStore.clearIf(record.id)
        if (uri == null) return
        val insert = record?.mode == PendingInsertMode.INSERT_AT_CARET ||
            (record == null && when (kind) {
                PendingInsertKind.IMAGE -> insertImageOnPick
                PendingInsertKind.FILE -> insertFileOnPick
            })
        when (kind) {
            PendingInsertKind.IMAGE -> viewModel.importImage(uri) { attachment ->
                insertImageOnPick = false
                if (attachment != null && insert) {
                    val block = ImageSegment(
                        NoteDocument.ATTACHMENT_SRC_PREFIX + attachment.id,
                        attachment.fileName,
                    )
                    // Phase 3.5 (D4): at the caret, not the note's end.
                    if (record != null) {
                        insertBlockAtRecordTarget(record, block)
                    } else {
                        insertBlockAtCaret(block)
                    }
                }
            }
            PendingInsertKind.FILE -> viewModel.importFile(uri) { attachment ->
                insertFileOnPick = false
                if (attachment != null && insert) {
                    val block = FileSegment(
                        attachmentId = attachment.id,
                        fileName = attachment.fileName,
                        mimeType = attachment.mimeType,
                    )
                    if (record != null) {
                        insertBlockAtRecordTarget(record, block)
                    } else {
                        insertBlockAtCaret(block)
                    }
                }
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? -> handlePicked(PendingInsertKind.IMAGE, uri) }
    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? -> handlePicked(PendingInsertKind.FILE, uri) }

    // Per-note Export #1: build the artifact from the LIVE document
    // (syncSegments — unsaved edits included), resolving attachment
    // images to data URLs off the main thread, then hand it to the
    // share sheet or stash it for the file picker.
    fun deliverExport(format: ExportFormat, save: Boolean) {
        if (exportBusy) return
        exportBusy = true
        val liveSegments = syncSegments()
        val liveTitle = title
        val liveAttachments = attachments
        scope.launch {
            try {
                val artifact = withContext(Dispatchers.IO) {
                    val resolved = HashMap<String, String>()
                    var readImageBytes = 0L
                    // Plain text never embeds images (named placeholders
                    // only, and the text converter never consults the
                    // resolver), so skip the attachment reads entirely.
                    if (format != ExportFormat.TEXT) {
                        for (id in NoteExport.collectAttachmentIds(liveSegments)) {
                            val entity = liveAttachments.firstOrNull { it.id == id }
                                ?: continue
                            val dataUrl = runCatching {
                                val file = viewModel.attachmentFile(entity)
                                // Never even read a file the export
                                // budget would refuse (see NoteExport's
                                // embedding budget): one huge photo
                                // must not spike memory only to be
                                // rejected after the fact.
                                if (!file.exists() ||
                                    file.length() >
                                        NoteExport.MAX_SINGLE_IMAGE_BYTES ||
                                    readImageBytes + file.length() >
                                        NoteExport.MAX_EMBEDDED_IMAGE_BYTES
                                ) {
                                    null
                                } else {
                                    readImageBytes += file.length()
                                    "data:${entity.mimeType};base64," +
                                        Base64.getEncoder()
                                            .encodeToString(file.readBytes())
                                }
                            }.getOrNull()
                            if (dataUrl != null) resolved[id] = dataUrl
                        }
                    }
                    NoteExport.build(liveTitle, liveSegments, format) { id ->
                        resolved[id]
                    }
                }
                exportBusy = false
                showExportDialog = false
                if (save) {
                    // The picker launcher and its result live at
                    // activity level (see ExportSaveStore): App
                    // Lock can dispose this whole composition
                    // while the system picker is open.
                    ExportSaveStore.stage(artifact)
                    val launched = ExportSaveStore.launch(
                        NoteExportDelivery.createDocumentIntent(artifact),
                    )
                    if (!launched) {
                        ExportSaveStore.take()
                        Toast.makeText(
                            context,
                            "Couldn't open the file picker.",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                } else {
                    runCatching { NoteExportDelivery.share(context, artifact) }
                        .onFailure {
                            Toast.makeText(
                                context,
                                "Couldn't share the export.",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                exportBusy = false
                Toast.makeText(context, "Export failed.", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Phase 6 (Editor Refinement #3): [[ backlink autocomplete,
    // derived from the rich state actually being edited — the
    // focused table cell's state while a cell holds focus,
    // otherwise the active text segment's state. The chip-strip
    // version only ever saw the text segment; the caret popup
    // serves both. [linkFieldKey] names the same field in
    // [fieldGeometries].
    val linkEditState: RichTextState? = focusedCellState ?: activeState
    val linkFieldKey: String? = focusedTableCell?.let { (blockId, r, c) ->
        "$blockId-$r-$c"
    } ?: activeSegmentId
    val linkTrigger: Pair<Int, String>? = run {
        val st = linkEditState
        if (st == null || !st.selection.collapsed) {
            null
        } else {
            val text = st.annotatedString.text
            val caret = st.selection.end.coerceIn(0, text.length)
            LinkSuggestions.triggerAt(text, caret)?.let { it.start to it.query }
        }
    }
    val linkSuggestions = if (linkTrigger != null) {
        linkableNotes.filter {
            it.id != noteId && it.title.contains(linkTrigger.second, ignoreCase = true)
        }.take(6)
    } else {
        emptyList()
    }
    // The suggestion popup never competes with a modal: any
    // dialog or sheet this screen can raise hides it.
    val modalOpen = showLinkDialog || showTableDialog || showChartInsertDialog ||
        showImageUrlDialog || showOutline || showTemplateDialog ||
        showExportDialog || showVersionHistory || showReminderDialog || showLockDialog ||
        showManageLock || aiSummary != null || aiTags != null || aiBusyLabel != null

    val chromeAlpha = if (focusMode && activeSegmentId != null) 0.35f else 1f
    val saveLabel = when (val s = saveState) {
        SaveState.Editing -> "Editing…"
        SaveState.Saving -> "Saving…"
        is SaveState.Saved -> if (s.atMillis > 0) {
            "Saved " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(s.atMillis))
        } else {
            "Saved"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.alpha(chromeAlpha),
                title = {
                    Column {
                        Text("Note")
                        Text(
                            saveLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    // Phase 3.6 (G3): in edit mode the back arrow
                    // returns to reading this note; in read mode it
                    // leaves to the list.
                    IconButton(
                        onClick = { if (editing) exitToRead() else leaveNote() },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Phase 3.6 (G3): while the per-note lock gate is
                    // up there is no note to read or edit yet — the
                    // mode actions appear only once the gate passes.
                    val gated = current?.locked == true && !sessionActive
                    if (!gated) {
                        if (editing) {
                            IconButton(onClick = { exitToRead() }) {
                                Icon(Icons.Filled.Check, contentDescription = "Done editing")
                            }
                        } else {
                            IconButton(onClick = { enterEdit() }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit note")
                            }
                        }
                    }
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(if (current?.pinned == true) "Unpin" else "Pin") },
                            leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null) },
                            onClick = { viewModel.togglePinned(); menuExpanded = false },
                        )
                        DropdownMenuItem(
                            text = { Text(if (current?.favourite == true) "Remove from favourites" else "Add to favourites") },
                            leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null) },
                            onClick = { viewModel.toggleFavourite(); menuExpanded = false },
                        )
                        DropdownMenuItem(
                            text = { Text("Outline") },
                            onClick = {
                                outlineItems = NoteDocument.headings(syncSegments())
                                showOutline = true
                                menuExpanded = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(if (focusMode) "Focus mode: on" else "Focus mode: off") },
                            onClick = { focusMode = !focusMode; menuExpanded = false },
                        )
                        // Phase 4.1: the two BYOK AI actions — edit
                        // mode only; they run on the unlocked
                        // content the editor already holds.
                        if (editing) {
                            DropdownMenuItem(
                                text = { Text("Summarize") },
                                leadingIcon = {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                                },
                                onClick = { menuExpanded = false; startSummarize() },
                            )
                            DropdownMenuItem(
                                text = { Text("Suggest tags") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Sell, contentDescription = null)
                                },
                                onClick = { menuExpanded = false; startSuggestTags() },
                            )
                        }
                        if (current?.locked != true) {
                            DropdownMenuItem(
                                text = { Text("Save as template") },
                                onClick = {
                                    templateName = title.ifBlank { "Untitled template" }
                                    showTemplateDialog = true
                                    menuExpanded = false
                                },
                            )
                        }
                        // Per-note Export #1: export lives only here,
                        // inside the editor — and only with the note's
                        // content on screen, never behind the lock
                        // gate (1.x likewise exports the open note;
                        // there is deliberately no list-menu entry).
                        if (!gated) {
                            DropdownMenuItem(
                                text = { Text("Export note…") },
                                leadingIcon = {
                                    Icon(Icons.Filled.IosShare, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    showExportDialog = true
                                },
                            )
                        }
                        // Phase 6 (PR #43): the version-history
                        // entry — beside Export, in view and edit
                        // modes, for an unlocked note with content
                        // on screen. Locked notes have no history
                        // (locking purges it and locked notes never
                        // snapshot), so a locked note gets no entry.
                        // Opening while editing flushes the pending
                        // save first (1.x host rule), so a restore's
                        // force-snapshot keeps the text just typed.
                        if (!gated && current?.locked != true) {
                            DropdownMenuItem(
                                text = { Text("Version history") },
                                leadingIcon = {
                                    Icon(Icons.Filled.History, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    if (editing) {
                                        persistNow { showVersionHistory = true }
                                    } else {
                                        showVersionHistory = true
                                    }
                                },
                            )
                        }
                        // Phase 2b per-note lock actions.
                        if (current?.locked == true) {
                            DropdownMenuItem(
                                text = { Text("Manage lock…") },
                                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                                onClick = { showManageLock = true; menuExpanded = false },
                            )
                        } else if (current != null) {
                            DropdownMenuItem(
                                text = { Text("Lock note…") },
                                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                                onClick = {
                                    lockDialogError = null
                                    showLockDialog = true
                                    menuExpanded = false
                                },
                            )
                        }
                        // Phase 5.1: the note's reminder. Works even
                        // while the lock gate is up — setting one needs
                        // only the note's id + title, never its content.
                        if (current != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (reminder != null) {
                                            // PR #53: the repeat label
                                            // rides along when the
                                            // reminder repeats.
                                            "Reminder · " + ReminderNotificationText
                                                .formatReminderTime(reminder!!.triggerAt) +
                                                (ReminderRepeat.repeatLabel(
                                                    reminder!!.repeatRule,
                                                    reminder!!.triggerAt,
                                                    ZoneId.systemDefault(),
                                                )?.let { " · $it" } ?: "")
                                        } else {
                                            "Set reminder"
                                        },
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Alarm, contentDescription = null)
                                },
                                onClick = {
                                    restoredReminderDraft = null
                                    showReminderDialog = true
                                    menuExpanded = false
                                },
                            )
                        }
                        // Phase 5.2: pin this note to the home
                        // screen. Like the reminder above it needs
                        // only the note's id, title and lock state —
                        // a locked note pins under a generic label
                        // and opens through its lock gate, so it
                        // works while the gate is up too.
                        if (current != null) {
                            DropdownMenuItem(
                                text = { Text("Pin to home screen") },
                                leadingIcon = {
                                    Icon(Icons.Filled.AddToHomeScreen, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    val result = NotePinShortcut.requestPin(
                                        context,
                                        current.id,
                                        current.title,
                                        current.locked,
                                    )
                                    if (result == NotePinShortcut.Result.Unsupported) {
                                        Toast.makeText(
                                            context,
                                            "Your launcher doesn't support pinned shortcuts",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Archive") },
                            leadingIcon = { Icon(Icons.Filled.Archive, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                retirePendingInsert()
                                persistNow { viewModel.archive(onBack) }
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Move to trash") },
                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                retirePendingInsert()
                                persistNow { viewModel.delete(onBack) }
                            },
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (current == null) {
            Column(Modifier.fillMaxSize().padding(padding).padding(NotaSpacing.lg)) {
                Text("Loading note…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Scaffold
        }
        if (current.locked && !sessionActive) {
            // Phase 2b gate: no editor content exists in this branch —
            // only the title, the lock affordance and the credential
            // prompt for the methods this note actually has.
            val record = NoteLockRecord.parse(current.lockRecordJson)
            if (record != null) {
                NoteLockGate(
                    noteTitle = current.title,
                    record = record,
                    error = lockError,
                    onBack = onBack,
                    onSubmitCredential = { method, secret ->
                        viewModel.unlockWithCredential(method, secret)
                    },
                    biometricCipherProvider = { viewModel.biometricUnlockCipher() },
                    onBiometricUnlock = { authorised -> viewModel.unlockWithBiometric(authorised) },
                    modifier = Modifier.padding(padding),
                    lockoutUntilMillis = lockoutUntilMillis,
                    unlockInProgress = unlockInProgress,
                )
            } else {
                Column(Modifier.fillMaxSize().padding(padding).padding(NotaSpacing.lg)) {
                    Text(
                        "This note is locked, but its lock record is unreadable.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return@Scaffold
        }
        // Phase 3.8: one segment-editor body, two hosts — the
        // segment's list slot in normal flow, and the drag ghost
        // overlay while a session holds the segment. Factoring the
        // call keeps the ghost a pixel-exact copy of the slot it
        // left. (The rail stays a visual affordance; the drag
        // gesture itself lives on the surface, below.)
        val segmentEditor: @Composable (UiSegment, Int) -> Unit = { ui, index ->
            val isBlock = ui.segment !is TextSegment && ui.segment !is QuoteSegment
            SegmentEditor(
                ui = ui,
                isActive = ui.id == activeSegmentId,
                isTrailingCaret = index == segments.lastIndex &&
                    ui.segment is TextSegment,
                // Phase 6 (Editor Refinement #1): "Start writing…"
                // belongs to the note's FIRST text segment only —
                // later empty segments are working space, not the
                // start of the note (see SegmentEditor). First
                // TEXT segment, not document index 0 (Codex PR #34
                // P3): a note that starts with a block — an image
                // inserted into an empty note — has its first text
                // segment at index 1 and must still show it.
                showBodyPlaceholder = ui.segment is TextSegment &&
                    segments.take(index).none { it.segment is TextSegment },
                trailingFocusRequester = trailingFocusRequester,
                focusRequester = segmentFocusRequesters
                    .getOrPut(ui.id) { FocusRequester() },
                stateFor = { richStateFor(ui) },
                onStateDirty = { contentDirty = true },
                cellTextStates = cellTextStates,
                cellRichStates = cellRichStates,
                fieldGeometries = fieldGeometries,
                onFocus = {
                    activeSegmentId = ui.id
                    // Phase 6 (Editor Refinement #2): a text/quote
                    // editor taking focus ends any task-item focus —
                    // the toolbar's conversion action follows the
                    // caret, and the caret just moved. It also ends
                    // any table-cell focus (rich table cells): the
                    // toolbar routes back to this editor's state.
                    focusedTaskItem = null
                    focusedTableCell = null
                },
                onTaskItemFocus = { path ->
                    // A null path clears the task focus (an item
                    // was removed from under it — Codex P2, PR #41).
                    focusedTaskItem = path?.let { ui.id to it }
                    if (path != null) focusedTableCell = null
                },
                onTableCellFocus = { r, c ->
                    focusedTableCell = Triple(ui.id, r, c)
                    focusedTaskItem = null
                },
                onTableCellFocusCleared = {
                    // Only this block's route clears (a structural
                    // op in ANOTHER table must not drop it).
                    if (focusedTableCell?.first == ui.id) focusedTableCell = null
                },
                onChange = { updateBlock(ui.id, it) },
                onRemove = { removeBlock(ui.id) },
                attachments = attachments,
                fileFor = { viewModel.attachmentFile(it) },
                audioPlayback = audioPlayback,
                bringIntoView = bringIntoView,
                onPinchingChange = { imagePinchActive = it },
                bodyStyle = editorBodyStyle,
                dragHandleModifier = if (isBlock) Modifier else null,
            )
        }
        Column(Modifier.fillMaxSize().padding(padding).imePadding()) {
            // Phase 3.8: the drag surface wraps the list — it
            // hit-tests every down, claims block long presses in
            // the Initial pass, and hosts the session overlays
            // (landing line + ghost) above the list. The box and
            // the list share one origin, so surface coordinates
            // ARE list-viewport coordinates throughout.
            Box(
                Modifier.fillMaxWidth().weight(1f)
                    .blockDragSurface(
                        key = editing,
                        hitTest = { position -> dragHitTest(position) },
                        onSessionStart = { down -> beginDragSession(down) },
                        onSessionMove = { pointerY ->
                            dragPointerY = pointerY
                            updateDragTarget()
                        },
                        onSessionEnd = { commitDragSession() },
                        onSessionCancel = { cancelDragSession() },
                    ),
            ) {
            LazyColumn(
                state = listState,
                // Phase 3.5 (D4): while a block drag is live the list
                // itself must not start scrolling under the gesture.
                // Phase 3.6 (G4): the same while an image pinch is live.
                // (Auto-scroll during a drag is programmatic scrollBy,
                // which userScrollEnabled does not gate.)
                userScrollEnabled = dragSession == null && !imagePinchActive,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(NotaSpacing.md),
                verticalArrangement = Arrangement.spacedBy(NotaSpacing.sm),
            ) {
                item(key = "title") {
                    Column {
                        if (editing) {
                            TextField(
                                value = title,
                                onValueChange = { title = it },
                                placeholder = { Text("Title") },
                                textStyle = MaterialTheme.typography.titleLarge,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            // Phase 3.6 (G3): the read-mode title is
                            // text, not a field. Phase 6 (Editor
                            // Refinement #2): selectable like the
                            // body, and no longer a door into edit
                            // mode — the pencil is the only door.
                            SelectionContainer {
                                Text(
                                    title.ifBlank { "Untitled note" },
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(vertical = NotaSpacing.xs),
                                )
                            }
                        }
                        if (docStats.isNotEmpty()) {
                            Text(
                                docStats,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                item(key = "meta") {
                    if (editing) {
                        NoteMetaRow(
                            folders = folders,
                            folderId = folderId,
                            onFolderSelected = { folderId = it },
                            tags = parseTagsCsv(tagsCsv),
                            onTagsChanged = { tagsCsv = it.joinToString(", ") },
                        )
                    } else {
                        // Phase 3.6 (G3): read mode shows the folder /
                        // tags as plain context, no editors. The item
                        // stays present so segment list indices (the
                        // outline's scroll targets) are mode-stable.
                        val folderName = folders.firstOrNull { it.id == folderId }?.name
                        val tagList = parseTagsCsv(tagsCsv)
                        if (folderName != null || tagList.isNotEmpty()) {
                            SelectionContainer {
                                Text(
                                    listOfNotNull(
                                        folderName,
                                        tagList.takeIf { it.isNotEmpty() }
                                            ?.joinToString(" · ") { "#$it" },
                                    ).joinToString("  "),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                itemsIndexed(segments, key = { _, ui -> ui.id }) { index, ui ->
                    if (!editing) {
                        // Phase 3.6 (G3): the read rendering of the
                        // same segment — static rich text / blocks,
                        // toggleable task checkboxes, tappable links.
                        // Phase 6 (Editor Refinement #2): wrapped in
                        // a SelectionContainer so the text selects
                        // and copies natively, and NO tap here enters
                        // edit mode — the pencil is the only door.
                        SelectionContainer {
                            SegmentReadView(
                                ui = ui,
                                onChange = { updateBlock(ui.id, it) },
                                attachments = attachments,
                                fileFor = { viewModel.attachmentFile(it) },
                                audioPlayback = audioPlayback,
                                bodyStyle = editorBodyStyle,
                            )
                        }
                        return@itemsIndexed
                    }
                    // Phase 3.6 (G1): EVERY block type drags — and so
                    // does a quote — by long-press on the block itself;
                    // only plain text segments are exempt, because
                    // their long-press is text selection. In 3.8 the
                    // gesture lives on the surface wrapping this list
                    // (see BlockDragGesture.kt), and a live session
                    // changes exactly one thing here: the dragged
                    // segment's slot renders as an EMPTY PLACEHOLDER
                    // holding the block's height, while its content
                    // rides the ghost overlay. The document under the
                    // finger does not reorder, animate or recompose
                    // for the whole session — the drop is the single
                    // moment anything moves.
                    val session = dragSession
                    if (session != null && session.segmentId == ui.id) {
                        Box(
                            Modifier.fillMaxWidth()
                                .height(with(density) { session.blockHeightPx.toDp() }),
                        )
                        return@itemsIndexed
                    }
                    segmentEditor(ui, index)
                }
                if (segments.lastOrNull()?.segment is TextSegment) {
                    // Phase 1.5 fix 2: the empty area below the last
                    // block fills the rest of the viewport, and a tap
                    // in EDIT mode drops the caret at the very end of
                    // the document. Phase 6 (Editor Refinement #2)
                    // retires the Phase 2.8 (E1) tap-anywhere growth
                    // for good: the tap NEVER appends empty
                    // paragraphs, wherever in the area it lands — the
                    // caret goes to the end of the last text segment,
                    // exactly the Phase 1.5 behaviour. In read mode
                    // the area is inert space (no tap doors remain).
                    item(key = "below-blocks") {
                        if (!editing) {
                            Box(Modifier.fillMaxWidth().height(96.dp))
                            return@item
                        }
                        val density = LocalDensity.current
                        val layoutInfo = listState.layoutInfo
                        val tailInfo = layoutInfo.visibleItemsInfo
                            .firstOrNull { it.key == "below-blocks" }
                        val tailHeight = if (
                            tailInfo != null && layoutInfo.viewportSize.height > 0
                        ) {
                            val remainingPx =
                                layoutInfo.viewportSize.height - tailInfo.offset
                            with(density) {
                                val minPx = 96.dp.roundToPx()
                                if (layoutInfo.viewportSize.height <= minPx) {
                                    96.dp
                                } else {
                                    remainingPx.coerceIn(
                                        minPx,
                                        layoutInfo.viewportSize.height,
                                    ).toDp()
                                }
                            }
                        } else {
                            96.dp
                        }
                        Box(
                            Modifier.fillMaxWidth().height(tailHeight)
                                .pointerInput(segments) {
                                    detectTapGestures {
                                        val ui = segments.lastOrNull()
                                            ?: return@detectTapGestures
                                        val state = richStateFor(ui)
                                        activeSegmentId = ui.id
                                        state.selection = TextRange(
                                            state.annotatedString.text.length,
                                        )
                                        runCatching {
                                            trailingFocusRequester.requestFocus()
                                        }
                                    }
                                },
                        )
                    }
                }
                item(key = "attachments") {
                    AttachmentsSection(
                        attachments = attachments,
                        readOnly = !editing,
                        onAddImage = {
                            // Phase 3.6 (G2): stage durably BEFORE the
                            // picker opens — the return route and the
                            // import intent must survive the lock swap
                            // and process death alike.
                            stagePendingInsert(
                                PendingInsertKind.IMAGE,
                                PendingInsertMode.IMPORT_ONLY,
                            ) {
                                imagePicker.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly,
                                    ),
                                )
                            }
                        },
                        onAddFile = {
                            stagePendingInsert(
                                PendingInsertKind.FILE,
                                PendingInsertMode.IMPORT_ONLY,
                            ) {
                                filePicker.launch(arrayOf("*/*"))
                            }
                        },
                        onInsertImage = { attachment ->
                            // Phase 3.5 (D4): at the caret, not appended.
                            insertBlockAtCaret(
                                ImageSegment(
                                    NoteDocument.ATTACHMENT_SRC_PREFIX + attachment.id,
                                    attachment.fileName,
                                ),
                            )
                        },
                        onInsertFile = { attachment ->
                            insertBlockAtCaret(
                                FileSegment(
                                    attachmentId = attachment.id,
                                    fileName = attachment.fileName,
                                    mimeType = attachment.mimeType,
                                ),
                            )
                        },
                        onDelete = { attachment ->
                            // Drop any embedded block for this
                            // attachment from the working segments too
                            // (Codex F7; Phase 3.5 extends it to file
                            // blocks) so autosave cannot resurrect it;
                            // the VM strips it from the stored document.
                            val targetSrc =
                                NoteDocument.ATTACHMENT_SRC_PREFIX + attachment.id
                            // Codex PR #54 R1: this structural drop
                            // assigns segments directly — dirty it
                            // so the F1 tick persists the working
                            // copy too, not just the VM's strip.
                            contentDirty = true
                            segments = ensureTrailing(
                                segments.filterNot {
                                    (it.segment as? ImageSegment)?.src == targetSrc ||
                                        (it.segment as? FileSegment)?.attachmentId == attachment.id ||
                                        (it.segment as? AudioSegment)?.attachmentId == attachment.id
                                },
                            )
                            viewModel.deleteAttachment(attachment)
                        },
                    )
                }
                if (links.isNotEmpty()) {
                    item(key = "links") {
                        Column {
                            Text(
                                "Links",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(top = NotaSpacing.sm),
                            )
                            links.forEach { target ->
                                TextButton(
                                    onClick = {
                                        retirePendingInsert()
                                        persistNow { onOpenNote(target.id) }
                                    },
                                ) {
                                    Text(target.title.ifBlank { "Untitled note" })
                                }
                            }
                        }
                    }
                }
                if (linkedFrom.isNotEmpty()) {
                    item(key = "linked-from") {
                        Column {
                            Text(
                                "Linked from…",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(top = NotaSpacing.sm),
                            )
                            linkedFrom.forEach { source ->
                                TextButton(
                                    onClick = {
                                        retirePendingInsert()
                                        persistNow { onOpenNote(source.id) }
                                    },
                                ) {
                                    Text(source.title.ifBlank { "Untitled note" })
                                }
                            }
                        }
                    }
                }
            }
            // Phase 3.8: the session overlays, drawn above the
            // list inside the drag surface's box, in list-viewport
            // coordinates: first the landing line at the current
            // insertion target, then the GHOST — the dragged
            // block's own editor, composed once when the session
            // starts and afterwards moved ONLY by the graphicsLayer
            // translation below (a draw-phase read of the pointer
            // state, so the block's content never recomposes while
            // the finger moves). On drop the session state clears
            // and the real item composes in its committed place in
            // the same frame — the ghost snaps, never tweens, so
            // the settle can never fight the commit.
            val session = dragSession
            if (session != null) {
                val draggedUi = segments.firstOrNull { it.id == session.segmentId }
                if (draggedUi != null) {
                    // The landing line: its Y was computed by the
                    // session bookkeeping (updateDragTarget) and is
                    // read here INSIDE the graphicsLayer — a
                    // draw-phase read, so an auto-scroll tick moves
                    // the line without recomposing anything.
                    Box(
                        Modifier.fillMaxWidth()
                            .padding(horizontal = NotaSpacing.md)
                            .graphicsLayer {
                                val y = landingLineY.value
                                translationY = y ?: 0f
                                alpha = if (y == null) 0f else 1f
                            }
                            .height(3.dp)
                            .background(
                                MaterialTheme.colorScheme.primary,
                                RoundedCornerShape(2.dp),
                            ),
                    )
                    Box(
                        Modifier.fillMaxWidth()
                            .padding(horizontal = NotaSpacing.md)
                            .graphicsLayer {
                                translationY = dragPointerY - session.grabOffsetPx
                                alpha = 0.92f
                                shadowElevation = with(density) { 8.dp.toPx() }
                            },
                    ) {
                        segmentEditor(draggedUi, session.fromIndex)
                    }
                }
            }
            }
            // Phase 6 (Editor Refinement #3): the [[ suggestions
            // live in a caret-anchored popup now (the above-toolbar
            // chip strip is gone) — it floats over the editor at
            // the caret of the field being edited, text segment or
            // table cell, and follows it as typing continues. It
            // never shows during a block drag or over a modal.
            if (editing && linkTrigger != null && linkSuggestions.isNotEmpty() &&
                dragSession == null && !modalOpen
            ) {
                val st = linkEditState
                val geometry = linkFieldKey?.let { fieldGeometries[it] }
                if (st != null && geometry != null) {
                    LinkSuggestionPopup(
                        geometry = geometry,
                        caret = st.selection.end,
                        candidates = linkSuggestions,
                        onPick = { candidate ->
                            val caretNow = st.selection.end
                                .coerceIn(0, st.annotatedString.text.length)
                            st.replaceTextRange(
                                TextRange(linkTrigger.first, caretNow),
                                "[[${candidate.title}]] ",
                            )
                        },
                    )
                }
            }
            // Phase 5.4: the dictation status strip, directly above
            // the toolbar where the link suggestions also live —
            // "Listening…" + the live partial while dictating, or
            // the calm error line with a dismiss once it ends badly.
            if (editing && speechSnapshot.state !=
                app.nota.feature.voice.SpeechSessionState.IDLE
            ) {
                val speechError = speechSnapshot.errorKind?.takeIf {
                    speechSnapshot.state ==
                        app.nota.feature.voice.SpeechSessionState.ERROR
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = NotaSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when {
                            speechError != null ->
                                app.nota.feature.voice.SpeechErrorLines
                                    .line(speechError)
                            speechSnapshot.state ==
                                app.nota.feature.voice.SpeechSessionState
                                    .REQUESTING_PERMISSION ->
                                "Preparing the microphone…"
                            speechSnapshot.state ==
                                app.nota.feature.voice.SpeechSessionState
                                    .STOPPING ->
                                "Finishing…"
                            speechSnapshot.partial.isNotEmpty() ->
                                speechSnapshot.partial
                            else -> "Listening…"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (speechError != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontStyle = if (speechError == null &&
                            speechSnapshot.partial.isNotEmpty()
                        ) {
                            androidx.compose.ui.text.font.FontStyle.Italic
                        } else {
                            androidx.compose.ui.text.font.FontStyle.Normal
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (speechError != null) {
                        IconButton(
                            onClick = {
                                speechController.reset()
                                insertedDictationSegments = 0
                            },
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Dismiss",
                            )
                        }
                    }
                }
            }
            if (editing) {
                // PR #50: the "Turn into" targets for this frame,
                // replacing Refinement #2's single Make task / Make
                // text action. A focused task item wins — the caret
                // is in its field, not in a text state — and a
                // top-level childless item offers Paragraph. An
                // active quote or code block offers Paragraph. In a
                // text segment, a plain paragraph offers Task list +
                // Quote + Code block and a heading offers Quote +
                // Code block (never Task list: the task rule stays
                // plain-paragraph-only). A list item offers nothing,
                // and quote <-> code direct is deliberately not
                // offered (it routes via Paragraph).
                val focusedTask = focusedTaskItem
                val activeUi = segments.firstOrNull { it.id == activeSegmentId }
                // Phase 6 (nested checklists): the Paragraph offer
                // applies only to a TOP-LEVEL item with no
                // children (see makeTextFromFocusedTaskItem).
                val focusedTaskModel = focusedTask?.let { (blockId, path) ->
                    segments.firstOrNull { it.id == blockId }
                        ?.segment as? TaskListSegment
                }?.let { list ->
                    focusedTask?.second?.let { path -> TaskTree.itemAt(list.items, path) }
                }
                val makeTextAvailable = focusedTask != null &&
                    focusedTask.second.size == 1 &&
                    focusedTaskModel != null &&
                    focusedTaskModel.children.isEmpty()
                val turnIntoTargets: List<TurnIntoTarget> = when {
                    focusedCellState != null -> emptyList()
                    makeTextAvailable -> listOf(TurnIntoTarget.Paragraph)
                    activeUi?.segment is QuoteSegment && activeState != null ->
                        listOf(TurnIntoTarget.Paragraph)
                    activeUi?.segment is CodeSegment ->
                        listOf(TurnIntoTarget.Paragraph)
                    activeUi?.segment is TextSegment && activeState != null &&
                        activeState!!.annotatedString.text.isNotEmpty() -> {
                        // Eligibility from the format state only —
                        // the same live reads the toolbar itself
                        // uses. Serialising the caret's paragraph
                        // here (toHtml during composition) keeps
                        // the editor state perpetually busy and the
                        // composition never idles; the click path
                        // re-validates against the real HTML via
                        // the NoteDocument conversions, so an exotic
                        // block can at worst no-op, never convert
                        // wrongly. A plain paragraph is exactly: no
                        // heading style, no list.
                        val format = activeState!!.toolbarFormatState()
                        when {
                            format.unorderedList || format.orderedList ->
                                emptyList()
                            format.heading == HeadingStyle.Normal -> listOf(
                                TurnIntoTarget.TaskList,
                                TurnIntoTarget.Quote,
                                TurnIntoTarget.CodeBlock,
                            )
                            else -> listOf(
                                TurnIntoTarget.Quote,
                                TurnIntoTarget.CodeBlock,
                            )
                        }
                    }
                    else -> emptyList()
                }
                // One pick handler for the toolbar's "Turn into"
                // button strip and the strip itself: picking a
                // target collapses the strip and runs the
                // conversion, which re-validates the caret's
                // context against the real HTML before touching
                // anything.
                val onTurnIntoPick: (TurnIntoTarget) -> Unit = { target ->
                    turnIntoExpanded = false
                    when (target) {
                        TurnIntoTarget.Paragraph -> when {
                            focusedTaskItem != null ->
                                makeTextFromFocusedTaskItem()
                            segments.firstOrNull { it.id == activeSegmentId }
                                ?.segment is QuoteSegment ->
                                makeTextFromBlock(NoteDocument::quoteToText)
                            segments.firstOrNull { it.id == activeSegmentId }
                                ?.segment is CodeSegment ->
                                makeTextFromBlock(NoteDocument::codeToText)
                            else -> Unit
                        }
                        TurnIntoTarget.TaskList -> makeTaskAtCaret()
                        TurnIntoTarget.Quote -> makeQuoteAtCaret()
                        TurnIntoTarget.CodeBlock -> makeCodeAtCaret()
                    }
                }
                EditorToolbar(
                    state = toolbarState,
                    blockStylesVisible = focusedCellState == null,
                    turnIntoTargets = turnIntoTargets,
                    turnIntoExpanded = turnIntoExpanded,
                    onTurnIntoExpandedChange = { turnIntoExpanded = it },
                    modifier = Modifier.alpha(chromeAlpha),
                    micVisible = speechAvailable && focusedCellState == null,
                    micListening = speechSnapshot.state ==
                        app.nota.feature.voice.SpeechSessionState.LISTENING,
                    micBusy = speechSnapshot.state ==
                        app.nota.feature.voice.SpeechSessionState
                            .REQUESTING_PERMISSION ||
                        speechSnapshot.state ==
                        app.nota.feature.voice.SpeechSessionState.STOPPING,
                    onMicClick = { toggleDictation() },
                    insertMenuExpanded = insertMenuExpanded,
                    onInsertMenuChange = { insertMenuExpanded = it },
                    onLinkRequest = {
                        // Phase 6 (Editor Refinement #1, A10): the
                        // dialog opens PREFILLED when the caret sits
                        // in an existing link, and knows it is an
                        // edit (Remove link is offered) rather than a
                        // fresh insert.
                        val existing = toolbarState?.toolbarFormatState()?.linkUrl
                        linkUrl = existing ?: ""
                        linkDialogExisting = existing != null
                        showLinkDialog = true
                    },
                    onInsertTableRequest = { showTableDialog = true },
                    onInsertChartRequest = { showChartInsertDialog = true },
                    onInsertImageUrl = {
                        imageUrl = ""
                        imageUrlError = false
                        showImageUrlDialog = true
                    },
                    onInsertImage = {
                        insertImageOnPick = true
                        // Phase 3.6 (G2): the durable record is staged
                        // before the picker opens (see handlePicked).
                        stagePendingInsert(
                            PendingInsertKind.IMAGE,
                            PendingInsertMode.INSERT_AT_CARET,
                        ) {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        }
                    },
                    onInsertFile = {
                        insertFileOnPick = true
                        stagePendingInsert(
                            PendingInsertKind.FILE,
                            PendingInsertMode.INSERT_AT_CARET,
                        ) {
                            filePicker.launch(arrayOf("*/*"))
                        }
                    },
                    onRecordAudioRequest = {
                        // PR #51 fix (Codex R3): dictation and the
                        // recorder must never fight over the
                        // microphone — simultaneous capture clients
                        // can silence each other. Stop an active
                        // dictation session first, with the same
                        // stop the toolbar mic button performs,
                        // before the recorder sheet opens.
                        if (speechSnapshot.state ==
                            app.nota.feature.voice.SpeechSessionState.LISTENING
                        ) {
                            speechController.stop()
                        }
                        viewModel.showAudioRecorder()
                    },
                    onInsertBlock = { insertBlock(it) },
                )
                if (turnIntoExpanded && turnIntoTargets.isNotEmpty()) {
                    TurnIntoStrip(
                        targets = turnIntoTargets,
                        modifier = Modifier.alpha(chromeAlpha),
                        onPick = onTurnIntoPick,
                    )
                }
            }
        }
        if (pickerFlushPending) {
            // Input freeze while a picker insert's flush is in
            // flight: swallow every gesture until the callback
            // stages the record and launches the picker (the
            // keyboard is already dismissed — focus was cleared
            // when the flush began).
            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        while (true) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                            if (event.changes.none { it.pressed }) break
                        }
                    }
                },
            )
        }
    }

    if (showLinkDialog) {
        // Phase 6 (Editor Refinement #1, A10): one dialog, honest
        // about which job it is doing. Opened on an existing link it
        // is an EDIT — the field starts with that link's URL (see
        // onLinkRequest), Save rewrites the link in place via the
        // library's updateLink, and Remove link unwraps it keeping
        // the text. Opened anywhere else it is the original insert.
        AlertDialog(
            onDismissRequest = { showLinkDialog = false },
            title = { Text(if (linkDialogExisting) "Edit link" else "Insert link") },
            text = {
                OutlinedTextField(
                    value = linkUrl,
                    onValueChange = { linkUrl = it },
                    label = { Text("URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val st = toolbarState
                    val url = linkUrl.trim()
                    if (st != null && url.isNotEmpty()) {
                        when {
                            linkDialogExisting -> st.updateLink(url)
                            st.selection.collapsed -> st.addLink(text = url, url = url)
                            else -> st.addLinkToSelection(url)
                        }
                    }
                    linkUrl = ""
                    showLinkDialog = false
                }) { Text(if (linkDialogExisting) "Save" else "Insert") }
            },
            dismissButton = {
                Row {
                    if (linkDialogExisting) {
                        TextButton(onClick = {
                            toolbarState?.removeLink()
                            linkUrl = ""
                            showLinkDialog = false
                        }) { Text("Remove link") }
                    }
                    TextButton(onClick = { showLinkDialog = false }) { Text("Cancel") }
                }
            },
        )
    }

    if (showTableDialog) {
        TableInsertDialog(
            onDismiss = { showTableDialog = false },
            onInsert = { rows, cols, headerRow ->
                showTableDialog = false
                // The insert menu's placement is unchanged: the new
                // table lands after the active segment, exactly
                // where the old fixed 2×2 insert put it.
                insertBlock(TableOps.newTable(rows, cols, headerRow))
            },
        )
    }

    if (showChartInsertDialog) {
        // Charts PR-B: insert a chart. The dialog is seeded with
        // 1.x's default chart; on Insert the model is serialised
        // (the serialiser normalises, so the stored div is valid
        // v2 1.x can read) and lands at the caret through the same
        // insertBlockAtCaret funnel as every other caret insert.
        // Cancel inserts nothing.
        ChartEditorDialog(
            initial = ChartSerializer.defaultChart(),
            editing = false,
            onDismiss = { showChartInsertDialog = false },
            onSave = { data ->
                showChartInsertDialog = false
                insertBlockAtCaret(
                    ChartSegment(
                        payload = "",
                        rawHtml = ChartSerializer.serialize(data),
                    ),
                )
            },
        )
    }

    // PR #51 fix (Codex R3): backgrounding the app mid-take
    // pauses the recording session (the ViewModel intent no-ops
    // unless a take is RECORDING). Since Android 9 a backgrounded
    // app with no foreground service is denied real microphone
    // input, so a take left running across a Home press or a
    // screen lock would capture silence — and Stop would save
    // that silence as a good recording. The observer lives HERE,
    // in the screen's unconditional composition, not in the
    // recorder sheet: a dismissed sheet leaves a live take
    // recording in the session, and that take must pause on
    // backgrounding too. It keys on the lifecycle's ON_PAUSE —
    // never on composition disposal, which a rotation also causes
    // and which the R2 fix proved must not touch the take.
    // Resuming stays manual, from the sheet's Resume control.
    val audioLifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(audioLifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.pauseAudioRecordingIfRecording()
            }
        }
        audioLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { audioLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // PR #51 fix (Codex R4): deliver a finished import's outcome
    // from ViewModel state. The import runs in the ViewModel and
    // can complete while THIS composition is dead (a rotation
    // right after Stop): its outcome waits in the ViewModel's
    // pendingAudioInsert / audioImportError, and whichever
    // composition is live — including the recreated screen, whose
    // segments were seeded from the saved note — delivers it
    // here, through its own insertBlockAtCaret, exactly once:
    // delivery consumes the state, so a recomposition sees null
    // and inserts nothing. A failed import's message toasts from
    // the live composition the same way. After a mid-import
    // recreation the block lands at this screen's caret rather
    // than the original one — accepted residue: the recording is
    // never lost, only its position may shift.
    val pendingAudioInsert by viewModel.pendingAudioInsert.collectAsState()
    LaunchedEffect(pendingAudioInsert) {
        val insert = viewModel.consumePendingAudioInsert()
            ?: return@LaunchedEffect
        insertBlockAtCaret(
            AudioSegment(
                attachmentId = insert.attachmentId,
                durationMillis = insert.durationMillis,
                displayName = insert.displayName,
            ),
        )
    }
    val audioImportError by viewModel.audioImportError.collectAsState()
    LaunchedEffect(audioImportError) {
        val message = viewModel.consumeAudioImportError()
            ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    if (showAudioRecorder) {
        // PR #51: record a voice note. The take lives in the
        // ViewModel's recording session — the sheet only renders
        // it — so a rotation mid-recording loses nothing: the
        // sheet reopens on the live take and Stop still finalises
        // it. Stop hands the finished take to the ViewModel's
        // import; the outcome (the audio block at the caret, or
        // the honest failure toast) is delivered from ViewModel
        // state by the effects above — never through a callback
        // captured by this composition (Codex R4) — and the
        // session closes out in the ViewModel. Cancel inside the
        // sheet discards the take through the session's explicit
        // cancel; a dismissal only hides the sheet and leaves a
        // live take recording (reopen it from the insert menu).
        AudioRecorderSheet(
            session = viewModel.recordingSession,
            onDismiss = { viewModel.dismissAudioRecorderSheet() },
            onCancel = { viewModel.cancelAudioRecording() },
            onSave = { file, displayName, durationMs ->
                viewModel.importAudioFile(file, displayName, durationMs)
            },
        )
    }

    if (showImageUrlDialog) {
        // Phase 6 (Editor Refinement #1, A6): image from URL. The
        // URL is validated by parseRemoteImageUrl; an invalid one
        // shows the inline error and inserts NOTHING. A valid one
        // becomes a remote ImageSegment at the caret through the
        // same insertBlockAtCaret funnel the photo picker's insert
        // ends in (Phase 3.5 discipline) — no attachment is created
        // for a remote image.
        AlertDialog(
            onDismissRequest = { showImageUrlDialog = false },
            title = { Text("Image from URL") },
            text = {
                Column {
                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = {
                            imageUrl = it
                            imageUrlError = false
                        },
                        label = { Text("Image URL") },
                        singleLine = true,
                        isError = imageUrlError,
                        modifier = Modifier.fillMaxWidth().testTag("imageUrlField"),
                    )
                    if (imageUrlError) {
                        Text(
                            "Enter a valid http(s) image URL",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = parseRemoteImageUrl(imageUrl)
                    if (parsed == null) {
                        imageUrlError = true
                    } else {
                        showImageUrlDialog = false
                        insertBlockAtCaret(ImageSegment(src = parsed))
                    }
                }) { Text("Insert") }
            },
            dismissButton = {
                TextButton(onClick = { showImageUrlDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showOutline) {
        ModalBottomSheet(
            onDismissRequest = { showOutline = false },
            sheetState = rememberModalBottomSheetState(),
        ) {
            Column(Modifier.fillMaxWidth().padding(NotaSpacing.md)) {
                Text("Outline", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(NotaSpacing.sm))
                if (outlineItems.isEmpty()) {
                    Text(
                        "No headings in this note yet.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                outlineItems.forEach { entry ->
                    TextButton(
                        onClick = {
                            showOutline = false
                            scope.launch {
                                listState.animateScrollToItem(1 + entry.segmentIndex)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            entry.title,
                            modifier = Modifier.fillMaxWidth()
                                .padding(start = ((entry.level - 1) * 16).dp),
                        )
                    }
                }
                Spacer(Modifier.height(NotaSpacing.md))
            }
        }
    }

    // Phase 4.1 AI action surfaces (see AiActionSheets.kt):
    // progress-with-cancel while a call is in flight, the no-key /
    // error notice, and the two confirm-before-apply result
    // surfaces. Insert and Apply are the only paths by which model
    // output ever reaches the note.
    if (aiBusyLabel != null) {
        AiProgressDialog(label = aiBusyLabel!!, onCancel = { aiJob?.cancel() })
    }
    aiNotice?.let { message ->
        AiNoticeDialog(
            message = message,
            onDismiss = { aiNotice = null },
            onOpenSettings = if (aiNoticeNeedsSetup) {
                {
                    aiNotice = null
                    onOpenAiSettings()
                }
            } else {
                null
            },
        )
    }
    aiSummary?.let { outcome ->
        AiSummarySheet(
            summary = outcome.summary,
            truncated = outcome.truncated,
            onInsertAtTop = {
                segments = ensureTrailing(
                    listOf(
                        UiSegment(newUiId(), TextSegment(AiSummaryHtml.toHtml(outcome.summary))),
                    ) + segments,
                )
                persistNow()
                aiSummary = null
            },
            onCopy = {
                clipboard.setText(AnnotatedString(outcome.summary))
                aiSummary = null
            },
            onDismiss = { aiSummary = null },
        )
    }
    aiTags?.let { outcome ->
        AiTagsDialog(
            tags = outcome.tags,
            truncated = outcome.truncated,
            onApply = { chosen ->
                val merged = (parseTagsCsv(tagsCsv) + chosen)
                    .distinctBy { it.trim().lowercase() }
                tagsCsv = merged.joinToString(", ")
                persistNow()
                aiTags = null
            },
            onDismiss = { aiTags = null },
        )
    }

    if (showTemplateDialog) {
        AlertDialog(
            onDismissRequest = { showTemplateDialog = false },
            title = { Text("Save as template") },
            text = {
                OutlinedTextField(
                    value = templateName,
                    onValueChange = { templateName = it },
                    label = { Text("Template name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.saveAsTemplate(templateName, title, syncSegments())
                    showTemplateDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showTemplateDialog = false }) { Text("Cancel") }
            },
        )
    }

    // Per-note Export #1: format choice + delivery (Share… / Save
    // file), built from the live document by deliverExport.
    if (showExportDialog) {
        NoteExportDialog(
            noteTitle = title,
            busy = exportBusy,
            onDismiss = { if (!exportBusy) showExportDialog = false },
            onShare = { format -> deliverExport(format, save = false) },
            onSave = { format -> deliverExport(format, save = true) },
        )
    }

    // Phase 6 (PR #43): version history. The restore hands the
    // restored row back so the working buffer re-seeds from it
    // (reloadAfterRestore), in whichever mode the dialog was
    // opened from.
    if (showVersionHistory) {
        val noteForHistory = current
        if (noteForHistory != null) {
            VersionHistoryDialog(
                viewModel = viewModel,
                noteId = noteForHistory.id,
                noteTitle = noteForHistory.title,
                bodyStyle = editorBodyStyle,
                attachments = attachments,
                fileFor = { viewModel.attachmentFile(it) },
                onRestored = { restored -> reloadAfterRestore(restored) },
                onDismiss = { showVersionHistory = false },
            )
        }
    }

    // v1.0.1: reopen the reminder dialog from a staged draft when
    // this editor (re)composes with one for its note — the return
    // half of the detour survival (see PendingReminderStore). The
    // nav shell's resumer routes here when the editor wasn't open;
    // when it already is, this effect is the consumer. A
    // per-note-locked note keeps the record staged until its own
    // session unlocks — the dialog never opens over the note's
    // lock gate. Consuming clears the record: the dialog owns the
    // edit from here and re-stages before any further detour.
    val pendingReminder by pendingReminderStore.state.collectAsState()
    LaunchedEffect(
        pendingReminder, current?.id, sessionActive, showReminderDialog,
    ) {
        val record = pendingReminder ?: return@LaunchedEffect
        if (showReminderDialog) return@LaunchedEffect
        val noteNow = current ?: return@LaunchedEffect
        if (record.noteId != noteNow.id) return@LaunchedEffect
        if (record.accountId != databaseProvider.accountId.value) {
            return@LaunchedEffect
        }
        if (noteNow.locked && !sessionActive) return@LaunchedEffect
        restoredReminderDraft = record
        showReminderDialog = true
        pendingReminderStore.clearIf(record.id)
    }

    if (showReminderDialog) {
        val noteForReminder = current
        if (noteForReminder != null) {
            ReminderDialog(
                noteTitle = noteForReminder.title,
                existing = reminder,
                onDismiss = {
                    showReminderDialog = false
                    restoredReminderDraft = null
                    // Every close path (Cancel, back, and the
                    // dismiss that follows Save / Delete) retires
                    // the staged draft: the edit session is over.
                    pendingReminderStore.clearForNote(noteForReminder.id)
                },
                onSave = { triggerAt, alertType, tone, repeatRule ->
                    viewModel.setReminder(triggerAt, alertType, tone, repeatRule)
                },
                onRemove = if (reminder != null) {
                    { viewModel.removeReminder() }
                } else {
                    null
                },
                noteId = noteForReminder.id,
                accountId = databaseProvider.accountId.value,
                restoredDraft = restoredReminderDraft,
                onStageDraft = { record -> pendingReminderStore.stage(record) },
                onClearDraft = {
                    pendingReminderStore.clearForNote(noteForReminder.id)
                },
                isAppLocked = { appLockManager.isLocked.value },
            )
        }
    }

    if (showLockDialog) {
        LockNoteDialog(
            error = lockDialogError,
            onDismiss = { showLockDialog = false },
            onLock = { method, canonical, biometric, cipher ->
                // Flush pending edits through the normal persist first,
                // so the seal covers the latest stored body; then lock
                // and leave — reopening the note now shows the gate.
                persistNow {
                    viewModel.lockCurrentNote(method, canonical, biometric, cipher) { error ->
                        if (error == null) {
                            showLockDialog = false
                            onBack()
                        } else {
                            lockDialogError = error
                        }
                    }
                }
            },
        )
    }

    if (showManageLock) {
        val manageRecord = current?.let { NoteLockRecord.parse(it.lockRecordJson) }
        if (manageRecord != null) {
            ManageLockDialog(
                record = manageRecord,
                feedback = manageFeedback,
                onDismiss = { showManageLock = false },
                onSetSlot = { method, canonical ->
                    viewModel.setLockSlot(method, canonical) { error ->
                        manageFeedback = error
                    }
                },
                onRemoveSlot = { method ->
                    viewModel.removeLockSlot(method) { removed ->
                        manageFeedback = if (removed) {
                            null
                        } else {
                            "That credential couldn't be removed."
                        }
                    }
                },
                onSetBiometric = { enabled, cipher ->
                    viewModel.setLockBiometric(enabled, cipher) { ok ->
                        manageFeedback = if (ok) {
                            null
                        } else {
                            "Fingerprint unlock couldn't be updated on this device."
                        }
                    }
                },
                onRemoveLock = {
                    showManageLock = false
                    viewModel.removeCurrentLock { onBack() }
                },
            )
        }
    }
}

@OptIn(ExperimentalRichTextApi::class)
@Composable
private fun SegmentEditor(
    ui: UiSegment,
    isActive: Boolean,
    isTrailingCaret: Boolean = false,
    // Phase 6 (Editor Refinement #1): true only for the note's
    // first text segment — an empty body there shows the
    // "Start writing…" placeholder (1.x parity; the foundation
    // editor has no placeholder slot, so it is an overlay that is
    // never part of the document and can never be serialised).
    showBodyPlaceholder: Boolean = false,
    trailingFocusRequester: FocusRequester? = null,
    // Phase 3.5 (D4): per-segment focus requester (caret placement
    // after a split-insert) and the block drag handle's gesture
    // modifier (null for text/quote segments, which never drag).
    focusRequester: FocusRequester? = null,
    dragHandleModifier: Modifier? = null,
    stateFor: () -> RichTextState,
    // Performance chapter 2 (F1): fired when this segment's
    // rich-text state actually changes (see SegmentDirtyEffect).
    onStateDirty: () -> Unit = {},
    // Phase 3.8 (Codex finding 3): the screen-owned cell/item field
    // text states, hoisted above this editor so the list slot and
    // the drag ghost share them (see the screen's declaration).
    cellTextStates: MutableMap<String, MutableState<String>>,
    // Phase 6 (rich table cells): the screen-owned per-cell rich
    // states (the same hoist) + the cell-focus hook the toolbar
    // routing keys on.
    cellRichStates: MutableMap<String, RichTextState>,
    // Phase 6 (Editor Refinement #3): the screen-owned caret
    // geometry map (the [[ popup's anchor source).
    fieldGeometries: MutableMap<String, EditorFieldGeometry>,
    onTableCellFocus: (Int, Int) -> Unit = { _, _ -> },
    onTableCellFocusCleared: () -> Unit = {},
    onFocus: () -> Unit,
    // Phase 6 (Editor Refinement #2): a task item field gained
    // focus — the screen records it as the "Make text" target.
    onTaskItemFocus: (List<Int>?) -> Unit = {},
    onChange: (DocSegment) -> Unit,
    onRemove: () -> Unit,
    attachments: List<AttachmentEntity>,
    fileFor: (AttachmentEntity) -> java.io.File,
    // PR #51: the note's shared one-active-playback controller.
    audioPlayback: AudioPlaybackController,
    bringIntoView: BringIntoViewRequester,
    // Phase 3.6 (G4): lets the screen suspend list scrolling while an
    // image pinch is live.
    onPinchingChange: (Boolean) -> Unit = {},
    // Phase 6 (PR #43): the Writing-preference body style — the
    // base every segment editor derives its ink from.
    bodyStyle: TextStyle,
) {
    val focusModifier = Modifier.onFocusChanged { if (it.isFocused) onFocus() }
    val activeModifier = if (isActive) Modifier.bringIntoViewRequester(bringIntoView) else Modifier
    // Phase 2a rider 1 (dark/OLED editor ink): BasicRichTextEditor is the
    // FOUNDATION variant — unlike the Material3 RichTextEditor used in the
    // spike, it applies no LocalContentColor/theme colour, so a textStyle
    // with Color.Unspecified falls back to the platform default BLACK for
    // every unstyled span. On paper that looked right; on the dark/OLED
    // schemes it rendered near-black ink on a black surface. Pin the base
    // colour to onSurface: unstyled body/headings/lists/quotes inherit it
    // (heading styles derive from this base style), while spans with an
    // explicit colour from the document HTML still win over the base.
    val editorTextStyle = bodyStyle.copy(color = MaterialTheme.colorScheme.onSurface)
    // Ask Aurora (v0.26.0), Part 2: the library's foundation editor
    // defaults its caret brush to solid black — on the dark schemes
    // the caret blended into the background and was hard to spot.
    // Pin the caret and the selection ink to the resolved theme's
    // accent (the pure mapping lives in EditorCursor.kt).
    val resolvedDark = LocalNotaDarkTheme.current
    val cursorBrush = SolidColor(editorCursorColor(resolvedDark))
    when (val segment = ui.segment) {
        is TextSegment -> {
            val state = stateFor()
            AutolinkEffect(state)
            SegmentDirtyEffect(state, onStateDirty)
            var editorModifier = Modifier.fillMaxWidth().then(focusModifier).then(activeModifier)
            if (focusRequester != null) {
                editorModifier = editorModifier.focusRequester(focusRequester)
            }
            if (isTrailingCaret) {
                // Phase 1.5 fix 2: the trailing caret segment is the tap
                // target below the last block — give it a real height and
                // the shared focus requester the tap area uses.
                if (trailingFocusRequester != null) {
                    editorModifier = editorModifier.focusRequester(trailingFocusRequester)
                }
                editorModifier = editorModifier.heightIn(min = 56.dp)
            }
            Box(Modifier.fillMaxWidth()) {
                CompositionLocalProvider(
                    LocalTextSelectionColors provides editorSelectionColors(resolvedDark),
                ) {
                BasicRichTextEditor(
                    state = state,
                    textStyle = editorTextStyle,
                    cursorBrush = cursorBrush,
                    modifier = editorModifier.onGloballyPositioned { coordinates ->
                        val geometry = fieldGeometries.geometryFor(ui.id)
                        geometry.windowPosition = coordinates.positionInWindow()
                        geometry.size = coordinates.size
                    },
                    onTextLayout = { result ->
                        fieldGeometries.geometryFor(ui.id).layout = result
                    },
                )
                }
                if (showBodyPlaceholder && state.annotatedString.text.isEmpty()) {
                    Text(
                        "Start writing…",
                        style = editorTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        is QuoteSegment -> {
            val state = stateFor()
            AutolinkEffect(state)
            SegmentDirtyEffect(state, onStateDirty)
            Row(Modifier.fillMaxWidth().then(focusModifier)) {
                Box(
                    Modifier.width(3.dp).heightIn(min = 48.dp)
                        .background(MaterialTheme.colorScheme.primary),
                )
                Spacer(Modifier.width(NotaSpacing.sm))
                CompositionLocalProvider(
                    LocalTextSelectionColors provides editorSelectionColors(resolvedDark),
                ) {
                BasicRichTextEditor(
                    state = state,
                    textStyle = editorTextStyle,
                    cursorBrush = cursorBrush,
                    modifier = Modifier.weight(1f).then(
                        if (focusRequester != null) {
                            Modifier.focusRequester(focusRequester)
                        } else {
                            Modifier
                        },
                    ).onGloballyPositioned { coordinates ->
                        val geometry = fieldGeometries.geometryFor(ui.id)
                        geometry.windowPosition = coordinates.positionInWindow()
                        geometry.size = coordinates.size
                    },
                    onTextLayout = { result ->
                        fieldGeometries.geometryFor(ui.id).layout = result
                    },
                )
                }
                // Phase 6 (Editor Refinement #1 fix): every block
                // must be deletable — a quote previously had NO
                // removal path at all (its onRemove went unwired,
                // and emptying the text leaves a quote segment that
                // round-trips forever). The ✕ sits inline at the end
                // of the quote's own row, the DividerSegment pattern,
                // and flows through the same removeBlock as every
                // other block's remove affordance.
                IconButton(onClick = onRemove) {
                    Icon(Icons.Filled.Close, contentDescription = "Remove quote")
                }
            }
        }
        else -> {
            // Phase 3.5 (D4): every block gets a drag rail — an
            // explicit handle that long-press-drags the block among
            // the note's segments. It sits OUTSIDE the block card, so
            // it never fights text selection (blocks hold none, apart
            // from the code field, whose own gestures stay inside the
            // card) or the image width handle inside the image card.
            Row(Modifier.fillMaxWidth()) {
                if (dragHandleModifier != null) {
                    Box(
                        dragHandleModifier.width(24.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Icon(
                            Icons.Filled.DragHandle,
                            contentDescription = "Drag to move block",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = NotaSpacing.sm).size(20.dp),
                        )
                    }
                }
                Box(Modifier.weight(1f)) {
                    when (segment) {
                        is TableSegment -> TableBlock(
                            ui.id, segment, cellTextStates, cellRichStates,
                            fieldGeometries,
                            onChange, onRemove, onTableCellFocus,
                            onTableCellFocusCleared,
                        )
                        is TaskListSegment -> TaskListBlock(
                            ui.id, segment, cellTextStates, onChange, onRemove, onTaskItemFocus,
                        )
                        is ImageSegment -> ImageBlock(
                            segment, attachments, fileFor, onChange, onRemove, onPinchingChange,
                        )
                        is FileSegment -> FileBlock(segment, attachments, onRemove)
                        is AudioSegment -> AudioBlock(
                            segment, attachments, fileFor, audioPlayback, onRemove,
                        )
                        is ChartSegment -> BlockShell(onRemove) {
                            // Charts PR-A/PR-B: the chart RENDERS
                            // from a parse of its stored div. In
                            // edit mode, tapping a PARSEABLE chart
                            // opens the chart editor seeded from
                            // that parse; Save replaces the
                            // segment's stored HTML with the
                            // serialised edit through onChange — a
                            // normal block edit (dirty state and
                            // autosave follow the existing paths) —
                            // and Cancel leaves the bytes untouched.
                            // A legacy v1 chart saves back as v2,
                            // matching 1.x. A block with NO
                            // recognisable chart payload is never
                            // editable and never re-serialised: it
                            // keeps the honest static label.
                            val chartData = remember(segment.rawHtml) {
                                ChartParser.parse(segment.rawHtml)
                            }
                            var chartEditing by remember {
                                mutableStateOf<ChartData?>(null)
                            }
                            if (chartData != null) {
                                Column(
                                    Modifier.fillMaxWidth()
                                        .clickable { chartEditing = chartData }
                                        .testTag(CHART_BLOCK_EDIT_TAG),
                                ) {
                                    // Charts polish: interactive =
                                    // false — the tap here belongs
                                    // to tap-to-edit, so the canvas
                                    // takes no tap handling of its
                                    // own (the entrance animation
                                    // still plays).
                                    ChartView(chartData, interactive = false)
                                    Text(
                                        "Tap to edit chart",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                Text(
                                    "Chart — preserved as-is.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            chartEditing?.let { seed ->
                                ChartEditorDialog(
                                    initial = seed,
                                    editing = true,
                                    onDismiss = { chartEditing = null },
                                    onSave = { data ->
                                        chartEditing = null
                                        onChange(
                                            ChartSegment(
                                                payload = "",
                                                rawHtml = ChartSerializer.serialize(data),
                                            ),
                                        )
                                    },
                                )
                            }
                        }
                        // Phase 6 (Editor Refinement #1 fix): the
                        // code field previously rendered BARE — its
                        // onRemove went unwired, so a code block could
                        // never be removed once inserted (Jubayer's
                        // device-test bug; his ruling: every block is
                        // deletable). It now renders inside BlockShell,
                        // the exact shell File/Chart/Opaque use, whose
                        // ✕ ("Remove block") flows through removeBlock.
                        // The field itself — monospace style, minLines,
                        // focus modifier, write-through — is unchanged.
                        is CodeSegment -> BlockShell(onRemove) {
                            OutlinedTextField(
                                value = segment.text,
                                onValueChange = { onChange(CodeSegment(it)) },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                ),
                                modifier = Modifier.fillMaxWidth().then(focusModifier),
                                minLines = 2,
                            )
                        }
                        DividerSegment -> Row(verticalAlignment = Alignment.CenterVertically) {
                            HorizontalDivider(Modifier.weight(1f))
                            IconButton(onClick = onRemove) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove divider")
                            }
                        }
                        is OpaqueSegment -> BlockShell(onRemove) {
                            Text(
                                "Preserved block — kept exactly as stored.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}

/**
 * Phase 3.6 (G3): the READ rendering of one segment. Task
 * checkboxes stay toggleable (a toggle is a state change, not an
 * edit session — Noma parity). Everything else is a static
 * rendering.
 *
 * Performance chapter 2 (F2): text, quotes, table cells and task
 * rows no longer build a library [RichTextState] each — that
 * construction (HTML parse into the library's span tree plus its
 * editor machinery) was the per-block cost of opening a note in
 * read mode, the exact cost Noma's static read view removed.
 * They render as Compose [Text] over [NoteDocument.annotatedText],
 * a pure HTML-to-AnnotatedString conversion whose fidelity is
 * pinned against the library's own output in tests. Selection
 * still works (the caller wraps this view in a
 * SelectionContainer); links carry LinkAnnotation.Url and open
 * through the platform's default handler.
 *
 * Phase 6 (Editor Refinement #2): there are NO tap handlers here
 * any more. Read mode used to route every tap into edit mode,
 * which also made the text impossible to select or copy (the
 * selection press was consumed as a tap). The caller wraps this
 * view in a [SelectionContainer], so text and quotes select and
 * copy natively; the pencil in the app bar is the only door into
 * edit mode.
 */
@Composable
internal fun SegmentReadView(
    ui: UiSegment,
    onChange: (DocSegment) -> Unit,
    attachments: List<AttachmentEntity>,
    fileFor: (AttachmentEntity) -> java.io.File,
    // PR #51: the surface's shared one-active-playback controller
    // (the note screen's, or the version preview's own).
    audioPlayback: AudioPlaybackController,
    // Phase 6 (PR #43): the Writing-preference body style, threaded
    // from the screen (the read-mode title of truth for body size).
    bodyStyle: TextStyle,
) {
    val readTextStyle = bodyStyle.copy(color = MaterialTheme.colorScheme.onSurface)
    when (val segment = ui.segment) {
        is TextSegment -> {
            Text(
                text = remember(segment.html) { NoteDocument.annotatedText(segment.html) },
                style = readTextStyle,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        is QuoteSegment -> {
            Row(Modifier.fillMaxWidth()) {
                Box(
                    Modifier.width(3.dp).heightIn(min = 48.dp)
                        .background(MaterialTheme.colorScheme.primary),
                )
                Spacer(Modifier.width(NotaSpacing.sm))
                Text(
                    text = remember(segment.innerHtml) {
                        NoteDocument.annotatedText(segment.innerHtml)
                    },
                    style = readTextStyle,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        is TaskListSegment -> {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(NotaSpacing.sm)) {
                    // Phase 6 (nested checklists): children render
                    // in the same card, indented, with their own
                    // toggleable checkboxes (ReadTaskRows).
                    ReadTaskRows(
                        blockId = ui.id,
                        items = segment.items,
                        path = emptyList(),
                        depth = 0,
                        bodyStyle = bodyStyle,
                        onToggle = { itemPath, checked ->
                            onChange(
                                TaskListSegment(
                                    TaskTree.toggle(segment.items, itemPath, checked),
                                ),
                            )
                        },
                    )
                }
            }
        }
        is TableSegment -> {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(NotaSpacing.sm)) {
                    segment.rows.forEachIndexed { r, row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(NotaSpacing.sm)) {
                            row.forEach { cell ->
                                // Phase 6 (rich table cells): the
                                // cell renders RICH — the task-item
                                // pattern. Its stored HTML is a small
                                // rich document (bold, links, colours,
                                // paragraphs), not plain text to
                                // flatten. Header-row cells keep their
                                // bold base style.
                                Text(
                                    text = remember(cell) {
                                        NoteDocument.annotatedText(cell)
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (segment.headerRow && r == 0) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Normal
                                        },
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        if (r < segment.rows.lastIndex) {
                            Spacer(Modifier.height(NotaSpacing.xs))
                        }
                    }
                }
            }
        }
        is ImageSegment -> {
            val attachment = if (segment.src.startsWith(NoteDocument.ATTACHMENT_SRC_PREFIX)) {
                attachments.firstOrNull {
                    it.id == segment.src.removePrefix(NoteDocument.ATTACHMENT_SRC_PREFIX)
                }
            } else {
                null
            }
            val model: Any? = when {
                attachment != null -> fileFor(attachment)
                segment.src.isNotBlank() -> segment.src
                else -> null
            }
            Box(
                Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                if (model != null) {
                    AsyncImage(
                        model = model,
                        contentDescription = segment.alt,
                        modifier = Modifier
                            .fillMaxWidth(segment.widthPercent / 100f)
                            .heightIn(max = 320.dp),
                    )
                } else {
                    Text(
                        segment.alt.ifBlank { "Image" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        is FileSegment -> {
            val attachment = attachments.firstOrNull { it.id == segment.attachmentId }
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.padding(NotaSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.AttachFile, contentDescription = null)
                    Spacer(Modifier.width(NotaSpacing.sm))
                    Column {
                        Text(
                            attachment?.fileName ?: segment.fileName,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        val meta = listOfNotNull(
                            (attachment?.mimeType ?: segment.mimeType).ifBlank { null },
                            attachment?.let { "${it.sizeBytes / 1024} KB" },
                        ).joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Text(
                                meta,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        is AudioSegment -> {
            // PR #51: playback lives in read mode too — listening
            // never requires entering edit mode. No remove here:
            // removal stays edit-mode-only per the block rules.
            AudioBlock(segment, attachments, fileFor, audioPlayback)
        }
        is CodeSegment -> {
            Box(
                Modifier.fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(8.dp),
                    )
                    .padding(NotaSpacing.sm),
            ) {
                Text(
                    segment.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                )
            }
        }
        DividerSegment -> {
            Box(
                Modifier.fillMaxWidth().padding(vertical = NotaSpacing.xs),
            ) {
                HorizontalDivider(Modifier.fillMaxWidth())
            }
        }
        is ChartSegment -> {
            // Charts PR-A (read mode): render the chart from a
            // read-only parse of the preserved rawHtml. The stored
            // bytes stay untouched; a block with no recognisable
            // chart payload keeps the honest placeholder card.
            val chartData = remember(segment.rawHtml) {
                ChartParser.parse(segment.rawHtml)
            }
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (chartData != null) {
                    ChartView(chartData, Modifier.padding(NotaSpacing.sm))
                } else {
                    Text(
                        "Chart — preserved as-is.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(NotaSpacing.sm),
                    )
                }
            }
        }
        else -> {
            // Opaque segments: the same honest placeholder the edit
            // mode shows — preserved exactly as stored.
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "Preserved block — kept exactly as stored.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(NotaSpacing.sm),
                )
            }
        }
    }
}

/**
 * Phase 6 (nested checklists): the read view's task rows — one
 * row per item at every depth, indented 24dp per level, each with
 * its own toggleable checkbox and DONE styling, all inside the
 * parent card. Toggles route by PATH through [TaskTree].
 */
@OptIn(ExperimentalRichTextApi::class)
@Composable
private fun ReadTaskRows(
    blockId: String,
    items: List<TaskItem>,
    path: List<Int>,
    depth: Int,
    // Phase 6 (PR #43): the Writing-preference body style.
    bodyStyle: TextStyle,
    onToggle: (List<Int>, Boolean) -> Unit,
) {
    val readTextStyle = bodyStyle.copy(color = MaterialTheme.colorScheme.onSurface)
    items.forEachIndexed { index, item ->
        val itemPath = path + index
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = (if (item.checked) {
                Modifier.fillMaxWidth().background(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.09f),
                    RoundedCornerShape(8.dp),
                )
            } else {
                Modifier.fillMaxWidth()
            }).padding(start = (depth * 24).dp),
        ) {
            Checkbox(
                checked = item.checked,
                onCheckedChange = { checked -> onToggle(itemPath, checked) },
                colors = if (item.checked) {
                    doneCheckboxColors()
                } else {
                    CheckboxDefaults.colors()
                },
            )
            Text(
                text = remember(blockId, itemPath.joinToString("."), item.contentHtml) {
                    NoteDocument.annotatedText(item.contentHtml)
                },
                style = if (item.checked) {
                    readTextStyle.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    readTextStyle
                },
                modifier = Modifier.weight(1f),
            )
            if (item.checked) {
                DonePill()
                Spacer(Modifier.width(NotaSpacing.xs))
            }
        }
        ReadTaskRows(blockId, item.children, itemPath, depth + 1, bodyStyle, onToggle)
        // Codex P2 (PR #41): the item's trailing content renders
        // AFTER its child rows — the stored order (own -> children
        // -> trailing), as a continuation row under the item's text.
        if (item.contentAfterHtml.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .padding(start = (depth * 24).dp),
            ) {
                Spacer(Modifier.width(48.dp))
                Text(
                    text = remember(
                        blockId, itemPath.joinToString("."), item.contentAfterHtml,
                    ) { NoteDocument.annotatedText(item.contentAfterHtml) },
                    style = if (item.checked) {
                        readTextStyle.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        readTextStyle
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * Phase 3.5 (D4): an in-document file block. Name/size resolve live
 * from the attachments table when the row exists (it is the source
 * of truth); the segment's insert-time snapshot is the fallback, and
 * a missing row is called out instead of rendering a dead block.
 */
@Composable
private fun FileBlock(
    file: FileSegment,
    attachments: List<AttachmentEntity>,
    onRemove: () -> Unit,
) {
    val attachment = attachments.firstOrNull { it.id == file.attachmentId }
    BlockShell(onRemove = onRemove) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.AttachFile, contentDescription = null)
            Spacer(Modifier.width(NotaSpacing.sm))
            Column {
                Text(
                    attachment?.fileName ?: file.fileName,
                    style = MaterialTheme.typography.bodyMedium,
                )
                val meta = listOfNotNull(
                    (attachment?.mimeType ?: file.mimeType).ifBlank { null },
                    attachment?.let { "${it.sizeBytes / 1024} KB" },
                ).joinToString(" · ")
                if (meta.isNotEmpty()) {
                    Text(
                        meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (attachment == null) {
                    Text(
                        "Attachment not found on this device",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
internal fun BlockShell(onRemove: () -> Unit, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(NotaSpacing.sm),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) { content() }
            IconButton(onClick = onRemove) {
                Icon(Icons.Filled.Close, contentDescription = "Remove block")
            }
        }
    }
}

/**
 * A single-line cell/item field. Writing back through the segment
 * on every keystroke is fine, but rendering from the segment is
 * not: the plain-text projection trims and normalises, which would
 * eat spaces while typing. So the field's text state is HOISTED
 * into the screen-owned [cellTextStates] map, keyed by block
 * position and only seeded (losslessly — see
 * [app.nota.data.text.PlainTextCodec.htmlToCellText]) from the
 * stored content on first composition. The hoist matters beyond
 * typing: over a Phase 3.8 drag the block's editor composes in
 * its list slot, then in the session ghost, then in the slot
 * again — state held in a local remember() would be discarded at
 * the first move and the field would re-seed trimmed (Codex
 * finding 3, PR #21). In the hoisted map the same state object
 * serves every composition site, so a remount is a non-event.
 * The one event the hoist must NOT survive is a structural
 * edit to the block itself — see [evictCellTextStates].
 */

/**
 * Phase 3.8 follow-up (Codex P2, PR #21): the hoisted field
 * states are keyed by POSITION inside their block ("<block>-r-c"
 * for table cells, "<block>-item-i" for task items), so when a
 * block's structure changes — a task item or a table row/column
 * added or removed — the surviving keys no longer name the
 * fields they were seeded for. Worst case, a REMOVED item's
 * state outlives it: a fresh item added at the same index would
 * inherit the deleted text in its field, and a later edit would
 * write that text back into the document. The structural
 * handlers in TableBlock / TaskListBlock therefore evict the
 * block's entries before applying the change. Every field then
 * re-seeds losslessly from the segment — which the
 * per-keystroke write-through keeps in sync — so the eviction
 * is invisible except that stale text can no longer resurrect.
 * (Block ids are UUIDs, so the "<blockId>-" prefix cannot
 * collide with another block's keys.)
 */
private fun evictCellTextStates(
    cellTextStates: MutableMap<String, MutableState<String>>,
    blockId: String,
) {
    val prefix = "$blockId-"
    cellTextStates.keys.removeAll { it.startsWith(prefix) }
}

/** The rich-state twin of [evictCellTextStates] (rich table cells). */
private fun evictCellRichStates(
    cellRichStates: MutableMap<String, RichTextState>,
    blockId: String,
) {
    val prefix = "$blockId-"
    cellRichStates.keys.removeAll { it.startsWith(prefix) }
}

/**
 * Phase 6 (Editor Refinement #3): watches one rich state's TEXT
 * for the autolink triggers (see [AutoLink]) and linkifies the
 * token through the library's own range link application, so the
 * stored bytes are exactly the shape the link dialog writes.
 *
 * The flow is keyed on the plain text only: applying a link
 * changes spans, not text, so the linkify can never re-trigger
 * itself. Both editor hosts (the list slot and the drag ghost)
 * may collect the same state during a drag; the collectors run
 * sequentially on the main thread and the already-linked guard
 * in [applyAutolink] reads live state, so a second collector
 * always sees the first one's link and stands down.
 */
/**
 * Performance chapter 2 (F1): observes a rich-text state's
 * content and reports genuine changes. Emissions caused by
 * seeding (setHtml during state construction) are skipped —
 * the first emission after each (re)composition of the effect
 * is the seed. RichCellText (table cells) uses the same pattern
 * inline; segments needed it as a reusable effect because text
 * edits never pass through any callback the screen owns.
 */
@Composable
private fun SegmentDirtyEffect(state: RichTextState, onDirty: () -> Unit) {
    LaunchedEffect(state) {
        var seeded = false
        snapshotFlow { state.annotatedString }.collect {
            if (!seeded) {
                seeded = true
            } else {
                onDirty()
            }
        }
    }
}

@OptIn(ExperimentalRichTextApi::class)
@Composable
private fun AutolinkEffect(state: RichTextState) {
    LaunchedEffect(state) {
        var previous = state.annotatedString.text
        snapshotFlow { state.annotatedString.text }.collect { current ->
            if (current != previous) {
                val before = previous
                previous = current
                applyAutolink(state, before, current)
            }
        }
    }
}

/**
 * Applies one detected autolink trigger to [state]. Guards, per
 * the chapter audit: never inside an in-progress [[...]] trigger
 * (the user is writing a link query, and a URL-shaped query is
 * not prose), and never over a range that already carries a link
 * span. The link application itself neither moves the caret nor
 * alters text.
 */
@OptIn(ExperimentalRichTextApi::class)
private fun applyAutolink(state: RichTextState, previous: String, current: String) {
    val token = AutoLink.triggeredToken(previous, current) ?: return
    val caret = state.selection.end.coerceIn(0, current.length)
    // The [[ guard defers to the trigger derivation itself,
    // bounded to the caret's own paragraph (Codex P2, PR #42).
    // The library's text model joins paragraphs with a SPACE, so
    // a text-wide scan would let one stray "[[" in an earlier
    // paragraph silently disable autolinking everywhere after
    // it; the paragraph styles on the annotated string carry the
    // real boundaries.
    val paragraph = state.annotatedString.paragraphStyles
        .lastOrNull { caret >= it.start }
    val guardActive = if (paragraph != null) {
        LinkSuggestions.triggerAt(
            current.substring(
                paragraph.start,
                minOf(paragraph.end, current.length),
            ),
            caret - paragraph.start,
        ) != null
    } else {
        LinkSuggestions.triggerAt(current, caret) != null
    }
    if (guardActive) return
    for (i in token.range) {
        if (state.getRichSpanStyle(TextRange(i, i + 1)) is RichSpanStyle.Link) return
    }
    state.addLinkToTextRange(
        url = token.href,
        textRange = TextRange(token.range.first, token.range.last + 1),
    )
}

/**
 * Phase 6 (Editor Refinement #3): the caret-anchored [[
 * suggestion popup — a floating card listing the candidate
 * notes (title only, one line each), positioned by
 * [LinkPopupPositionProvider] from the edited field's live caret
 * rect: below the caret line when it fits, above otherwise, x
 * clamped to 16dp screen margins.
 *
 * The popup is deliberately NON-focusable: the editor keeps
 * focus and its caret while the popup is up, row taps still
 * land, and picking a candidate is a plain click — no dismiss
 * plumbing competes with the editor. Closing is driven by the
 * trigger state itself (type "]", delete back past "[[", move
 * the caret away) rather than by dismissal.
 */
@Composable
private fun LinkSuggestionPopup(
    geometry: EditorFieldGeometry,
    caret: Int,
    candidates: List<NoteLinkTarget>,
    onPick: (NoteLinkTarget) -> Unit,
) {
    val density = LocalDensity.current
    val marginPx = with(density) { 16.dp.roundToPx() }
    val gapPx = with(density) { 4.dp.roundToPx() }
    val caretState = rememberUpdatedState(caret)
    val provider = remember(geometry, marginPx, gapPx) {
        LinkPopupPositionProvider(
            anchorProvider = {
                geometry.caretRectInWindow(caretState.value)
                    ?: IntRect(0, 0, 0, 0)
            },
            marginPx = marginPx,
            gapPx = gapPx,
        )
    }
    Popup(
        popupPositionProvider = provider,
        onDismissRequest = {},
        properties = PopupProperties(focusable = false),
    ) {
        Card(
            Modifier.width(280.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        ) {
            Column(Modifier.padding(vertical = 4.dp)) {
                candidates.forEach { candidate ->
                    Text(
                        text = candidate.title.ifBlank { "Untitled note" },
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                            .clickable { onPick(candidate) }
                            .padding(
                                horizontal = NotaSpacing.md,
                                vertical = 10.dp,
                            ),
                    )
                }
            }
        }
    }
}

/**
 * Phase 6 (rich table cells): one table cell's rich editor. The
 * cell's [RichTextState] is hoisted into the screen-owned
 * [cellRichStates] map (the EditableCellText hoist, one level up):
 * seeded ONCE from the cell's stored HTML, shared by the list slot
 * and the drag ghost, and evicted with the block's other cell
 * states on any structural change.
 *
 * Write-back is change-only: a snapshot flow over the state's
 * annotated string skips the seed emission and reports only real
 * edits (typing, toolbar formatting, link changes), so a cell the
 * user never touched keeps its stored HTML byte-for-byte — the
 * rich library's setHtml -> toHtml round-trip is NOT byte-stable
 * for arbitrary imported markup, and it must never be allowed to
 * rewrite cells by itself. Enter inside a cell makes a paragraph
 * break INSIDE the cell (the 1.x cell shape); the cell editor is
 * not part of the note's segment list, so it can never split the
 * table block or the note.
 */
@OptIn(ExperimentalRichTextApi::class)
@Composable
private fun RichCellText(
    key: String,
    initialHtml: String,
    header: Boolean,
    cellRichStates: MutableMap<String, RichTextState>,
    // Phase 6 (Editor Refinement #3): this cell's caret geometry
    // entry (same hoisted-map pattern as the state) — the [[
    // popup anchors to it while the cell is being edited.
    fieldGeometries: MutableMap<String, EditorFieldGeometry>,
    modifier: Modifier = Modifier,
    onFocus: () -> Unit = {},
    onEdit: (String) -> Unit,
) {
    val state = cellRichStates.getOrPut(key) {
        RichTextState().apply { setHtml(initialHtml) }
    }
    // Codex P1 (PR #41): the collector must call the LATEST onEdit.
    // TableBlock's lambda maps over its captured table snapshot, so
    // the first-composed lambda would write a later cell edit from
    // stale rows and silently revert an earlier cell's edit (the
    // same hazard ImageBlock's rememberUpdatedState guards).
    val latestOnEdit by rememberUpdatedState(onEdit)
    LaunchedEffect(state) {
        var last = state.annotatedString
        snapshotFlow { state.annotatedString }.collect { current ->
            if (current != last) {
                last = current
                latestOnEdit(state.toHtml())
            }
        }
    }
    AutolinkEffect(state)
    val geometry = fieldGeometries.geometryFor(key)
    // Ask Aurora (v0.26.0), Part 2: the same caret/selection pinning
    // as the segment editors — the cell editor is a separate
    // composition of the same library field, with the same
    // black-caret default on dark schemes.
    val resolvedDark = LocalNotaDarkTheme.current
    CompositionLocalProvider(
        LocalTextSelectionColors provides editorSelectionColors(resolvedDark),
    ) {
    BasicRichTextEditor(
        state = state,
        cursorBrush = SolidColor(editorCursorColor(resolvedDark)),
        textStyle = MaterialTheme.typography.bodySmall.copy(
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = if (header) FontWeight.Bold else FontWeight.Normal,
        ),
        onTextLayout = { geometry.layout = it },
        modifier = modifier
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline,
                RoundedCornerShape(4.dp),
            )
            .padding(horizontal = 6.dp, vertical = 6.dp)
            // After the padding, so the captured origin is the
            // TEXT's origin (the layout result's coordinate space).
            .onGloballyPositioned { coordinates ->
                geometry.windowPosition = coordinates.positionInWindow()
                geometry.size = coordinates.size
            }
            .onFocusChanged { if (it.isFocused) onFocus() },
    )
    }
}
@Composable
private fun EditableCellText(
    key: String,
    initial: String,
    bodyStyle: Boolean,
    cellTextStates: MutableMap<String, MutableState<String>>,
    modifier: Modifier = Modifier,
    // Phase 6 (Editor Refinement #1): focus-gain hook — TableBlock
    // tracks its selected cell (the target of the at-cell row/column
    // operations) from it. Fires on gain only; losing focus to an
    // operation button must not clear the selection first.
    onFocus: () -> Unit = {},
    // Phase 6 (Editor Refinement #2): softened ink — a completed
    // task item's label (the Tinted Card look).
    dimmed: Boolean = false,
    onEdit: (String) -> Unit,
) {
    val textState = cellTextStates.getOrPut(key) { mutableStateOf(initial) }
    OutlinedTextField(
        value = textState.value,
        onValueChange = {
            textState.value = it
            onEdit(it)
        },
        singleLine = true,
        textStyle = (if (bodyStyle) {
            MaterialTheme.typography.bodyMedium
        } else {
            MaterialTheme.typography.bodySmall
        }).copy(
            color = if (dimmed) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                Color.Unspecified
            },
        ),
        modifier = modifier.onFocusChanged { if (it.isFocused) onFocus() },
    )
}

@Composable
private fun TableBlock(
    blockId: String,
    table: TableSegment,
    cellTextStates: MutableMap<String, MutableState<String>>,
    cellRichStates: MutableMap<String, RichTextState>,
    // Phase 6 (Editor Refinement #3): the caret geometry map the
    // [[ popup anchors to (a cell's entry is keyed by its cell key).
    fieldGeometries: MutableMap<String, EditorFieldGeometry>,
    onChange: (DocSegment) -> Unit,
    onRemove: () -> Unit,
    // Phase 6 (rich table cells): a cell field gained focus —
    // reported so the screen can route the formatting toolbar to
    // that cell's rich state.
    onCellFocus: (Int, Int) -> Unit = { _, _ -> },
    // Codex P2 (PR #41): a structural change evicts the cell
    // states — the screen's focused-cell route must clear with
    // them, or the toolbar keeps aiming at coordinates whose
    // state no longer exists.
    onCellFocusCleared: () -> Unit = {},
) {
    // Phase 6 (Editor Refinement #1, A3): the cell the at-cell
    // row/column operations act on — set when a cell field gains
    // focus, cleared after every structural change (the change
    // evicts the block's field states anyway, and a stale
    // coordinate would aim the next operation at shifted content).
    var selectedCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    // Structural ops evict BOTH hoisted cell maps together — the
    // positional keys would otherwise name shifted cells. The
    // screen's focused-cell toolbar route clears with them
    // (Codex P2, PR #41): its coordinates named a now-evicted
    // state, and tapping a cell again re-establishes the route
    // through the normal focus-gain report.
    fun evictCells() {
        evictCellTextStates(cellTextStates, blockId)
        evictCellRichStates(cellRichStates, blockId)
        onCellFocusCleared()
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(NotaSpacing.sm)) {
            table.rows.forEachIndexed { r, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(NotaSpacing.xs)) {
                    row.forEachIndexed { c, cell ->
                        RichCellText(
                            // Rich state is hoisted (see
                            // RichCellText): seeded once from the
                            // cell's stored HTML and shared between
                            // the list slot and the drag ghost; only
                            // an actual edit writes back, so an
                            // untouched cell keeps its stored bytes
                            // exactly.
                            key = "$blockId-$r-$c",
                            initialHtml = cell,
                            header = table.headerRow && r == 0,
                            cellRichStates = cellRichStates,
                            fieldGeometries = fieldGeometries,
                            modifier = Modifier.weight(1f),
                            onFocus = {
                                selectedCell = r to c
                                onCellFocus(r, c)
                            },
                            onEdit = { newHtml ->
                                val newRows = table.rows.mapIndexed { rr, rowCells ->
                                    if (rr == r) {
                                        rowCells.mapIndexed { cc, old ->
                                            if (cc == c) newHtml else old
                                        }
                                    } else {
                                        rowCells
                                    }
                                }
                                onChange(TableSegment(newRows, table.headerRow, table.cellSpans))
                            },
                        )
                    }
                }
                Spacer(Modifier.height(NotaSpacing.xs))
            }
            // Phase 6 (Editor Refinement #1, A3): operations AT the
            // selected cell — 1.x's contextual table bar, in the
            // footer idiom of this block. Every operation goes
            // through TableOps (contents and spans stay parallel)
            // and the same eviction discipline as the append/drop
            // handlers below, then clears the selection: the fields
            // re-seed after eviction, and a stale coordinate would
            // aim at shifted content.
            val sel = selectedCell
            if (sel != null) {
                val (sr, sc) = sel
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(NotaSpacing.xs),
                ) {
                    TextButton(onClick = {
                        evictCells()
                        onChange(TableOps.insertRow(table, sr))
                        selectedCell = null
                    }) { Text("Row above") }
                    TextButton(onClick = {
                        evictCells()
                        onChange(TableOps.insertRow(table, sr + 1))
                        selectedCell = null
                    }) { Text("Row below") }
                    TextButton(onClick = {
                        evictCells()
                        onChange(TableOps.insertColumn(table, TableOps.visualColumnOf(table, sr, sc)))
                        selectedCell = null
                    }) { Text("Col left") }
                    TextButton(onClick = {
                        evictCells()
                        onChange(
                            TableOps.insertColumn(
                                table,
                                TableOps.visualColumnOf(table, sr, sc) +
                                    TableOps.colSpanOf(table, sr, sc),
                            ),
                        )
                        selectedCell = null
                    }) { Text("Col right") }
                    if (table.rows.size > 1) {
                        TextButton(onClick = {
                            evictCells()
                            onChange(TableOps.deleteRow(table, sr))
                            selectedCell = null
                        }) { Text("Delete row") }
                    }
                    if (TableOps.visualColumns(table) > 1) {
                        TextButton(onClick = {
                            evictCells()
                            onChange(
                                TableOps.deleteColumn(
                                    table,
                                    TableOps.visualColumnOf(table, sr, sc),
                                ),
                            )
                            selectedCell = null
                        }) { Text("Delete col") }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(NotaSpacing.xs)) {
                TextButton(onClick = {
                    evictCells()
                    selectedCell = null
                    val cols = table.rows.firstOrNull()?.size ?: 1
                    val newSpans = if (table.cellSpans.isEmpty()) {
                        emptyList()
                    } else {
                        table.cellSpans + listOf(List(cols) { TableCellSpan() })
                    }
                    onChange(
                        TableSegment(table.rows + listOf(List(cols) { "" }), table.headerRow, newSpans),
                    )
                }) { Text("+ Row") }
                TextButton(onClick = {
                    evictCells()
                    selectedCell = null
                    onChange(
                        TableSegment(
                            table.rows.map { it + "" },
                            table.headerRow,
                            table.cellSpans.map { it + TableCellSpan() },
                        ),
                    )
                }) { Text("+ Col") }
                if (table.rows.size > 1) {
                    TextButton(onClick = {
                        evictCells()
                        selectedCell = null
                        // Through TableOps like "Delete row": a
                        // rowspan crossing the dropped row must
                        // shrink, not outlive it.
                        onChange(TableOps.deleteRow(table, table.rows.size - 1))
                    }) { Text("− Row") }
                }
                if (TableOps.visualColumns(table) > 1) {
                    TextButton(onClick = {
                        evictCells()
                        selectedCell = null
                        // Through TableOps like "Delete col": a
                        // trailing MERGED cell must shrink, not be
                        // dropped whole with its content.
                        onChange(
                            TableOps.deleteColumn(
                                table,
                                TableOps.visualColumns(table) - 1,
                            ),
                        )
                    }) { Text("− Col") }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onRemove) {
                    Icon(Icons.Filled.Close, contentDescription = "Remove table")
                }
            }
        }
    }
}

/**
 * Phase 6 (Editor Refinement #2): the completed-task treatment (the
 * "Tinted Card" look, picked from the design mock-up): a checked
 * row sits on a soft pine tint, its checkbox is filled pine, its
 * text softens to the variant colour, and a small DONE pill rides
 * at the row's end. Shared by the read view and the edit-mode task
 * list so a finished task reads identically in both. All colours
 * are theme tokens — primary IS the pine of the pine & paper
 * system — so the look follows light/dark/OLED schemes.
 */
@Composable
private fun DonePill() {
    Text(
        "DONE",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .background(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                RoundedCornerShape(50),
            )
            .padding(horizontal = NotaSpacing.sm, vertical = 2.dp),
    )
}

/** The filled-pine checkbox colours a completed task wears. */
@Composable
private fun doneCheckboxColors() = CheckboxDefaults.colors(
    checkedColor = MaterialTheme.colorScheme.primary,
    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
    checkmarkColor = MaterialTheme.colorScheme.onPrimary,
)

/** One rendered row of the task block: an item row, or the
 *  trailing-content row that follows an item's subtree. */
private sealed interface TaskBlockRow {
    data class Item(val flat: TaskTree.FlatItem) : TaskBlockRow
    data class Trailing(
        val path: List<Int>,
        val depth: Int,
        val item: TaskItem,
    ) : TaskBlockRow
}

/**
 * The task block's rows in reading order — an item, its children,
 * then its trailing content. Codex P2 (PR #41): the trailing
 * content is edited in its true position after the children,
 * never folded into the item's label field.
 */
private fun taskBlockRows(items: List<TaskItem>): List<TaskBlockRow> {
    val out = mutableListOf<TaskBlockRow>()
    fun walk(list: List<TaskItem>, prefix: List<Int>, depth: Int) {
        list.forEachIndexed { index, item ->
            val path = prefix + index
            out += TaskBlockRow.Item(TaskTree.FlatItem(path, depth, item))
            walk(item.children, path, depth + 1)
            if (item.contentAfterHtml.isNotBlank()) {
                out += TaskBlockRow.Trailing(path, depth, item)
            }
        }
    }
    walk(items, emptyList(), 0)
    return out
}

@Composable
private fun TaskListBlock(
    blockId: String,
    list: TaskListSegment,
    cellTextStates: MutableMap<String, MutableState<String>>,
    onChange: (DocSegment) -> Unit,
    onRemove: () -> Unit,
    // Phase 6 (Editor Refinement #2): an item field gained focus —
    // reported so the toolbar can offer "Make text" for that item.
    // Phase 6 (nested checklists): the report is the item's PATH in
    // the tree, not a flat index. A null report clears the focus
    // (the focused item was removed, or its path was rebased by a
    // removal — the block reports the new path then).
    onItemFocus: (List<Int>?) -> Unit = {},
) {
    // The focused item's path — the target of the footer's nesting
    // actions. Local to the block (the footer renders here); the
    // screen keeps its own copy for the toolbar's "Make text".
    var focusedPath by remember { mutableStateOf<List<Int>?>(null) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(NotaSpacing.sm)) {
            // Phase 6 (nested checklists): the tree renders
            // FLATTENED — one row per item at every depth, indented
            // 24dp per level, each with its own checkbox, label
            // field and remove; an item's trailing content gets
            // its own field row after its children. All mutations
            // go through TaskTree's path operations on the tree.
            taskBlockRows(list.items).forEach { taskRow ->
                if (taskRow is TaskBlockRow.Trailing) {
                    val tItem = taskRow.item
                    val tPath = taskRow.path
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                            .padding(start = (taskRow.depth * 24).dp),
                    ) {
                        Spacer(Modifier.width(48.dp))
                        EditableCellText(
                            key = "$blockId-item-${tPath.joinToString(".")}-after",
                            initial = PlainTextCodec.htmlToCellText(
                                tItem.contentAfterHtml,
                            ),
                            bodyStyle = true,
                            dimmed = tItem.checked,
                            cellTextStates = cellTextStates,
                            modifier = Modifier.weight(1f),
                            onFocus = {
                                focusedPath = tPath
                                onItemFocus(tPath)
                            },
                            onEdit = { newText ->
                                onChange(
                                    TaskListSegment(
                                        TaskTree.setAfterText(
                                            list.items, tPath, newText,
                                        ),
                                    ),
                                )
                            },
                        )
                    }
                    return@forEach
                }
                val flat = (taskRow as TaskBlockRow.Item).flat
                val item = flat.item
                val path = flat.path
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = (if (item.checked) {
                        Modifier.fillMaxWidth().background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.09f),
                            RoundedCornerShape(8.dp),
                        )
                    } else {
                        Modifier.fillMaxWidth()
                    }).padding(start = (flat.depth * 24).dp),
                ) {
                    Checkbox(
                        checked = item.checked,
                        onCheckedChange = { checked ->
                            onChange(
                                TaskListSegment(TaskTree.toggle(list.items, path, checked)),
                            )
                        },
                        colors = if (item.checked) {
                            doneCheckboxColors()
                        } else {
                            CheckboxDefaults.colors()
                        },
                    )
                    EditableCellText(
                        key = "$blockId-item-${path.joinToString(".")}",
                        // The label field shows the item's OWN
                        // leading content only — trailing content
                        // after its nested list has its own field
                        // row after the children (Codex P2, PR #41).
                        initial = PlainTextCodec.htmlToCellText(
                            item.contentHtml,
                        ),
                        bodyStyle = true,
                        dimmed = item.checked,
                        cellTextStates = cellTextStates,
                        modifier = Modifier.weight(1f),
                        onFocus = {
                            focusedPath = path
                            onItemFocus(path)
                        },
                        onEdit = { newText ->
                            onChange(
                                TaskListSegment(TaskTree.setText(list.items, path, newText)),
                            )
                        },
                    )
                    if (item.checked) {
                        DonePill()
                        Spacer(Modifier.width(NotaSpacing.xs))
                    }
                    IconButton(onClick = {
                        evictCellTextStates(cellTextStates, blockId)
                        // Codex P2 (PR #41): removing an item can
                        // stale the focused path — the focused item
                        // itself, a descendant of the removed item,
                        // or a later sibling whose index just
                        // shifted. Rebase (or clear) BOTH focus
                        // copies, or the footer actions and the
                        // toolbar's "Make text" would act on the
                        // wrong item.
                        val fpNow = focusedPath
                        if (fpNow != null) {
                            val rebased =
                                TaskTree.rebasePathAfterRemoval(fpNow, path)
                            if (rebased != fpNow) {
                                focusedPath = rebased
                                onItemFocus(rebased)
                            }
                        }
                        onChange(TaskListSegment(TaskTree.removeAt(list.items, path)))
                    }) {
                        Icon(Icons.Filled.Close, contentDescription = "Remove item")
                    }
                }
            }
            // Phase 6 (nested checklists): nesting actions for the
            // FOCUSED item, in the block footer's idiom — each shown
            // only when legal for that item (depth cap for growing,
            // a previous sibling for indent, a parent for outdent).
            val fp = focusedPath
            val focusedItem = fp?.let { TaskTree.itemAt(list.items, it) }
            if (fp != null && focusedItem != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(NotaSpacing.xs)) {
                    if (fp.size <= TaskTree.MAX_DEPTH_INDEX) {
                        TextButton(onClick = {
                            evictCellTextStates(cellTextStates, blockId)
                            onChange(TaskListSegment(TaskTree.addChild(list.items, fp)))
                        }) { Text("Add sub-item") }
                    }
                    if (TaskTree.canIndent(list.items, fp)) {
                        TextButton(onClick = {
                            // The item lands as the previous
                            // sibling's LAST child — compute its new
                            // path before the tree changes.
                            val prevPath = fp.dropLast(1) + (fp.last() - 1)
                            val prevChildCount = TaskTree.itemAt(list.items, prevPath)
                                ?.children?.size ?: 0
                            evictCellTextStates(cellTextStates, blockId)
                            onChange(TaskListSegment(TaskTree.indent(list.items, fp)))
                            val newPath = prevPath + prevChildCount
                            focusedPath = newPath
                            onItemFocus(newPath)
                        }) { Text("Indent") }
                    }
                    if (TaskTree.canOutdent(list.items, fp)) {
                        TextButton(onClick = {
                            evictCellTextStates(cellTextStates, blockId)
                            onChange(TaskListSegment(TaskTree.outdent(list.items, fp)))
                            // The item now sits directly after its
                            // former parent.
                            val newPath = fp.dropLast(2) + (fp[fp.size - 2] + 1)
                            focusedPath = newPath
                            onItemFocus(newPath)
                        }) { Text("Outdent") }
                    }
                }
            }
            Row {
                TextButton(onClick = {
                    evictCellTextStates(cellTextStates, blockId)
                    onChange(TaskListSegment(list.items + TaskItem("<p></p>", checked = false)))
                }) { Text("+ Item") }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onRemove) {
                    Icon(Icons.Filled.Close, contentDescription = "Remove task list")
                }
            }
        }
    }
}

@Composable
private fun ImageBlock(
    image: ImageSegment,
    attachments: List<AttachmentEntity>,
    fileFor: (AttachmentEntity) -> java.io.File,
    onChange: (DocSegment) -> Unit,
    onRemove: () -> Unit,
    // Phase 3.6 (G4): suspends list scrolling while a pinch is live.
    onPinchingChange: (Boolean) -> Unit = {},
) {
    val attachment = if (image.src.startsWith(NoteDocument.ATTACHMENT_SRC_PREFIX)) {
        attachments.firstOrNull {
            it.id == image.src.removePrefix(NoteDocument.ATTACHMENT_SRC_PREFIX)
        }
    } else {
        null
    }
    // Phase 1.5 fix 3: tap the image to select it; a drag handle then
    // sets the persisted display width (ImageSegment.widthPercent).
    var selected by remember { mutableStateOf(false) }
    var areaWidthPx by remember { mutableIntStateOf(0) }
    // Phase 3.6 (G4): the live width while a pinch is in flight —
    // rendered immediately, persisted only when the gesture ends.
    var liveWidthPercent by remember(image.src) { mutableStateOf<Int?>(null) }
    val displayWidthPercent = liveWidthPercent ?: image.widthPercent
    // The drag coroutine below is keyed by src only, so it must read the
    // LATEST segment through rememberUpdatedState — capturing `image`
    // directly would freeze the width at drag start and every delta
    // would recompute from the original width (Codex review, PR #6).
    val currentImage by rememberUpdatedState(image)
    // Phase 6 (Editor Refinement #1, B1): the edit-mode image wears
    // NO surfaceVariant card and NO always-on alt header any more —
    // it renders clean, exactly as read mode renders it, and the
    // chrome (selection border on the image itself, the existing
    // width row, remove) appears only while the block is selected.
    // The pinch gesture and the width drag handle below are
    // untouched, and how width persists (the width="N%" attribute)
    // does not change.
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val model: Any? = when {
            attachment != null -> fileFor(attachment)
            image.src.isNotBlank() -> image.src
            else -> null
        }
        if (model != null) {
                // The min height keeps a body on the block even
                // when the painter has no size (an unloadable
                // source lays out at zero height, and a
                // zero-height block could not be tapped, selected
                // or drag-grabbed — the old card's header masked
                // exactly that). A loadable image taller than the
                // floor is unaffected.
                Box(
                    Modifier.fillMaxWidth()
                        .heightIn(min = 96.dp)
                        .onSizeChanged { areaWidthPx = it.width }
                        .clickable { selected = !selected },
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = model,
                        contentDescription = image.alt,
                        modifier = Modifier
                            .fillMaxWidth(displayWidthPercent / 100f)
                            .heightIn(max = 320.dp)
                            .then(
                                if (selected) {
                                    Modifier.border(
                                        2.dp,
                                        MaterialTheme.colorScheme.primary,
                                        RoundedCornerShape(8.dp),
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            // Phase 3.6 (G4): pinch to resize, like
                            // the gallery — two fingers spread or
                            // squeeze and the width follows the span
                            // ratio (ImagePinchMath). The width is
                            // committed through onChange on release,
                            // persisting via the existing width="N%"
                            // attribute. A gesture stream another
                            // handler already claimed (a block drag's
                            // long press consumes the first finger's
                            // changes) never starts a pinch.
                            .pointerInput(image.src) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    var pinching = false
                                    var startSpan = 0f
                                    var startPercent = 0
                                    var liveWidth: Int? = null
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val pressed =
                                                event.changes.filter { it.pressed }
                                            if (pressed.isEmpty()) break
                                            if (pressed.size >= 2) {
                                                val span = (
                                                    pressed[0].position -
                                                        pressed[1].position
                                                    ).getDistance()
                                                if (!pinching) {
                                                    if (pressed.any { it.isConsumed }) {
                                                        // Someone else owns
                                                        // this stream.
                                                        break
                                                    }
                                                    pinching = true
                                                    startSpan = span
                                                    startPercent =
                                                        currentImage.widthPercent
                                                    onPinchingChange(true)
                                                } else {
                                                    pressed.forEach { it.consume() }
                                                    val next = ImagePinchMath
                                                        .widthPercent(
                                                            startPercent,
                                                            startSpan,
                                                            span,
                                                        )
                                                    if (next != liveWidth) {
                                                        liveWidth = next
                                                        liveWidthPercent = next
                                                    }
                                                }
                                            } else if (pinching) {
                                                // Down to one finger: over.
                                                break
                                            }
                                        }
                                    } finally {
                                        if (pinching) {
                                            onPinchingChange(false)
                                            val finalWidth = liveWidth
                                            liveWidthPercent = null
                                            if (finalWidth != null &&
                                                finalWidth != currentImage.widthPercent
                                            ) {
                                                onChange(
                                                    currentImage.copy(
                                                        widthPercent = finalWidth,
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                    )
                }
                if (selected) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(top = NotaSpacing.xs),
                    ) {
                        Text(
                            "Width $displayWidthPercent% — pinch or drag to resize",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            Modifier.size(width = 56.dp, height = 28.dp)
                                .background(
                                    MaterialTheme.colorScheme.primary,
                                    RoundedCornerShape(14.dp),
                                )
                                .pointerInput(image.src) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        if (areaWidthPx > 0) {
                                            val base = currentImage
                                            val delta =
                                                (dragAmount.x / areaWidthPx * 100).roundToInt()
                                            val next = (base.widthPercent + delta)
                                                .coerceIn(
                                                    NoteDocument.IMAGE_MIN_WIDTH_PERCENT,
                                                    NoteDocument.IMAGE_MAX_WIDTH_PERCENT,
                                                )
                                            if (next != base.widthPercent) {
                                                onChange(base.copy(widthPercent = next))
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.DragHandle,
                                contentDescription = "Drag to resize image",
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                        IconButton(onClick = onRemove) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove image")
                        }
                    }
                }
        } else {
            // No renderable source (a blank src with no matching
            // attachment): keep a slim, removable placeholder row
            // rather than the old card header's remove button.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Image unavailable",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onRemove) {
                    Icon(Icons.Filled.Close, contentDescription = "Remove image")
                }
            }
        }
    }
}

@Composable
private fun AttachmentsSection(
    attachments: List<AttachmentEntity>,
    onAddImage: () -> Unit,
    onAddFile: () -> Unit,
    onInsertImage: (AttachmentEntity) -> Unit,
    onInsertFile: (AttachmentEntity) -> Unit,
    onDelete: (AttachmentEntity) -> Unit,
    // Phase 3.6 (G3): read mode lists the attachments but offers no
    // insert / add / delete actions — those are edits.
    readOnly: Boolean = false,
) {
    Column(Modifier.padding(top = NotaSpacing.sm)) {
        Text("Attachments", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(NotaSpacing.xs))
        if (attachments.isEmpty()) {
            Text(
                "No attachments yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        attachments.forEach { attachment ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (attachment.mimeType.startsWith("image/")) Icons.Filled.Image else Icons.Filled.AttachFile,
                    contentDescription = null,
                )
                Spacer(Modifier.width(NotaSpacing.sm))
                Column(Modifier.weight(1f)) {
                    Text(attachment.fileName, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "${attachment.mimeType} · ${attachment.sizeBytes / 1024} KB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!readOnly) {
                    if (attachment.mimeType.startsWith("image/")) {
                        TextButton(onClick = { onInsertImage(attachment) }) { Text("Insert") }
                    } else {
                        // Phase 3.5 (D4): files insert as document blocks
                        // at the caret, like images.
                        TextButton(onClick = { onInsertFile(attachment) }) { Text("Insert") }
                    }
                    IconButton(onClick = { onDelete(attachment) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete attachment")
                    }
                }
            }
        }
        if (!readOnly) {
            Row(horizontalArrangement = Arrangement.spacedBy(NotaSpacing.sm)) {
                TextButton(onClick = onAddImage) { Text("Add image") }
                TextButton(onClick = onAddFile) { Text("Add file") }
            }
        }
    }
}

/**
 * Phase 6 (Editor Refinement #1, A2): the text-colour palette,
 * copied VERBATIM from Noma 1.x's `TEXT_COLORS` (note-editor.tsx).
 * The hexes ARE the shared HTML format (a span's `color:` style),
 * so both apps render the same note identically — do not invent
 * values here. 1.x's remaining entry is "Default" (null), the
 * clear action, which the toolbar renders as its own menu row.
 * (Order and names are 1.x's too.)
 */
internal val TEXT_COLOR_SWATCHES: List<Pair<String, Long>> = listOf(
    "Ink" to 0xFF1F1B16,
    "Slate" to 0xFF4B5563,
    "Red" to 0xFFB3261E,
    "Amber" to 0xFFB45309,
    "Green" to 0xFF15803D,
    "Blue" to 0xFF1D4ED8,
    "Violet" to 0xFF6D28D9,
)

/**
 * Ditto for highlight/background colour — 1.x's `BG_COLORS`,
 * stored the same way (a span's `background:` style). 1.x's clear
 * entry is "None" (null), rendered as the menu's own row.
 */
internal val HIGHLIGHT_COLOR_SWATCHES: List<Pair<String, Long>> = listOf(
    "Sand" to 0xFFF4EAD9,
    "Rose" to 0xFFFBE0E0,
    "Peach" to 0xFFFDE4CF,
    "Lemon" to 0xFFFBF1C7,
    "Mint" to 0xFFDCF3E4,
    "Sky" to 0xFFDDE9FB,
    "Lilac" to 0xFFE8E0FB,
)

/**
 * Phase 6 (Editor Refinement #1, A6): the Image-from-URL dialog's
 * gate. Returns the trimmed URL when it is an absolute http(s) URL
 * with something after the scheme and no whitespace; null for
 * anything else (blank, scheme-less, another scheme, a bare
 * scheme) — the dialog shows its inline error and inserts nothing.
 */
internal fun parseRemoteImageUrl(raw: String): String? {
    val url = raw.trim()
    if (url.isEmpty() || url.any { it.isWhitespace() }) return null
    val schemeLength = when {
        url.startsWith("https://", ignoreCase = true) -> "https://".length
        url.startsWith("http://", ignoreCase = true) -> "http://".length
        else -> return null
    }
    return if (url.length > schemeLength) url else null
}

/** Phase 3.6 (G2): how much of the target segment's plain text a
 *  staged picker record keeps as its identity anchor. */
private const val INSERT_ANCHOR_CHARS = 60

/**
 * Phase 2.8 (E2): selected treatment for the toolbar's icon buttons —
 * a primaryContainer pill (theme-derived, so it reads on light, dark
 * and OLED schemes alike); unselected keeps the stock appearance.
 */
@Composable
private fun toolbarIconColors(selected: Boolean) =
    if (selected) {
        IconButtonDefaults.iconButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    } else {
        IconButtonDefaults.iconButtonColors()
    }

/** A colour swatch; the selected one wears a primary ring. */
@Composable
private fun Swatch(argb: Long, selected: Boolean) {
    Box(
        Modifier.size(26.dp).then(
            if (selected) {
                Modifier.border(
                    2.dp,
                    MaterialTheme.colorScheme.primary,
                    RoundedCornerShape(6.dp),
                )
            } else {
                Modifier
            },
        ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(18.dp)
                .background(Color(argb), RoundedCornerShape(4.dp)),
        )
    }
}

/**
 * Phase 6 (Editor Refinement #1, A3): the insert-table dialog —
 * 1.x's shape (Rows / Columns number fields with its caps, an
 * "Include header row" checkbox, 3×3 with header as the defaults)
 * in Nota's dialog idiom. Dimensions are clamped by
 * [TableOps.newTable] on insert, so out-of-range input can never
 * mint an oversized table.
 */
@Composable
private fun TableInsertDialog(
    onDismiss: () -> Unit,
    onInsert: (rows: Int, cols: Int, headerRow: Boolean) -> Unit,
) {
    var rowsText by remember { mutableStateOf("3") }
    var colsText by remember { mutableStateOf("3") }
    var headerRow by remember { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert table") },
        text = {
            Column {
                OutlinedTextField(
                    value = rowsText,
                    onValueChange = { rowsText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Rows (max ${TableOps.MAX_ROWS})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("tableRowsField"),
                )
                Spacer(Modifier.height(NotaSpacing.sm))
                OutlinedTextField(
                    value = colsText,
                    onValueChange = { colsText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Columns (max ${TableOps.MAX_COLS})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("tableColsField"),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = headerRow, onCheckedChange = { headerRow = it })
                    Text("Include header row")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onInsert(
                    rowsText.toIntOrNull() ?: 3,
                    colsText.toIntOrNull() ?: 3,
                    headerRow,
                )
            }) { Text("Insert") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

/**
 * PR #50: one "Turn into" conversion target. The screen computes
 * which targets the caret's context offers; [label] is the strip
 * button's text.
 */
internal enum class TurnIntoTarget(val label: String) {
    Paragraph("Paragraph"),
    TaskList("Task list"),
    Quote("Quote"),
    CodeBlock("Code block"),
}

/**
 * PR #50: the expanded "Turn into" strip — a second toolbar row
 * under the formatting toolbar holding one button per offered
 * target. An inline row, NOT a popup menu, on purpose: popup menu
 * content is unreachable by the repo's Robolectric UI harness
 * (proven on PR #34, where menu items timed out under two query
 * styles), and this menu's offering is behaviour the UI tests
 * must pin. Mirrors the toolbar row's scroll/padding idiom.
 */
@Composable
private fun TurnIntoStrip(
    targets: List<TurnIntoTarget>,
    modifier: Modifier = Modifier,
    onPick: (TurnIntoTarget) -> Unit,
) {
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            .padding(horizontal = NotaSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        targets.forEach { target ->
            ToolbarButton(target.label, enabled = true) { onPick(target) }
        }
    }
}

@OptIn(ExperimentalRichTextApi::class)
@Composable
private fun EditorToolbar(
    state: RichTextState?,
    modifier: Modifier = Modifier,
    micVisible: Boolean = false,
    micListening: Boolean = false,
    micBusy: Boolean = false,
    onMicClick: () -> Unit = {},
    insertMenuExpanded: Boolean,
    onInsertMenuChange: (Boolean) -> Unit,
    // Phase 6 (rich table cells): false while a TABLE CELL holds
    // focus — the block-style row (headings, note-level lists) has
    // no meaning inside a cell, so it hides; the inline row keeps
    // acting, on the cell's state.
    blockStylesVisible: Boolean = true,
    // PR #50: the "Turn into" conversion menu — the targets the
    // caret's context offers (empty = no menu), the strip's
    // expanded state (hoisted; picking a target in the strip
    // collapses it). Replaces Refinement #2's single Make task /
    // Make text action. The strip itself renders under the
    // toolbar at the call site (see TurnIntoStrip).
    turnIntoTargets: List<TurnIntoTarget> = emptyList(),
    turnIntoExpanded: Boolean = false,
    onTurnIntoExpandedChange: (Boolean) -> Unit = {},
    onLinkRequest: () -> Unit,
    onInsertImage: () -> Unit,
    onInsertImageUrl: () -> Unit,
    onInsertFile: () -> Unit,
    // PR #51: opens the audio recorder sheet.
    onRecordAudioRequest: () -> Unit = {},
    onInsertTableRequest: () -> Unit,
    onInsertChartRequest: () -> Unit = {},
    onInsertBlock: (DocSegment) -> Unit,
) {
    val enabled = state != null
    // Phase 2.8 (E2): the live formatting picture at the caret/
    // selection, derived from the editor state itself — moving the
    // caret into bold text lights Bold without any click (see
    // ToolbarState.kt). Null state -> nothing selected, all disabled.
    val format = state?.toolbarFormatState()
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            .padding(horizontal = NotaSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Phase 5.4: the dictation mic leads the toolbar — 1.x puts
        // its mic in the editor toolbar too. It renders ONLY when
        // the availability probe passed (never a dead button);
        // listening wears the selected pill, the in-between states
        // show a spinner and take no taps.
        if (micVisible) {
            IconButton(
                onClick = onMicClick,
                enabled = enabled && !micBusy,
                colors = toolbarIconColors(micListening),
            ) {
                if (micBusy) {
                    androidx.compose.material3.CircularProgressIndicator(
                        Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        Icons.Filled.Mic,
                        contentDescription = if (micListening) {
                            "Stop dictation"
                        } else {
                            "Dictate"
                        },
                    )
                }
            }
        }
        ToolbarButton("B", enabled, selected = format?.bold == true, bold = true) {
            state?.toggleSpanStyle(SpanStyle(fontWeight = FontWeight.Bold))
        }
        ToolbarButton("I", enabled, selected = format?.italic == true, italic = true) {
            state?.toggleSpanStyle(SpanStyle(fontStyle = FontStyle.Italic))
        }
        ToolbarButton("U", enabled, selected = format?.underline == true, underline = true) {
            state?.toggleSpanStyle(SpanStyle(textDecoration = TextDecoration.Underline))
        }
        ToolbarButton("S", enabled, selected = format?.strikethrough == true, strike = true) {
            state?.toggleSpanStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
        }
        ToolbarButton("code", enabled, selected = format?.code == true) {
            state?.toggleCodeSpan()
        }
        if (blockStylesVisible) {
        ToolbarButton("H1", enabled, selected = format?.heading == HeadingStyle.H1) {
            state?.setHeadingStyle(HeadingStyle.H1)
        }
        ToolbarButton("H2", enabled, selected = format?.heading == HeadingStyle.H2) {
            state?.setHeadingStyle(HeadingStyle.H2)
        }
        ToolbarButton("H3", enabled, selected = format?.heading == HeadingStyle.H3) {
            state?.setHeadingStyle(HeadingStyle.H3)
        }
        ToolbarButton("¶", enabled, selected = format?.heading == HeadingStyle.Normal) {
            state?.setHeadingStyle(HeadingStyle.Normal)
        }
        IconButton(
            onClick = { state?.toggleUnorderedList() },
            enabled = enabled,
            colors = toolbarIconColors(format?.unorderedList == true),
        ) {
            Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = "Bullet list")
        }
        IconButton(
            onClick = { state?.toggleOrderedList() },
            enabled = enabled,
            colors = toolbarIconColors(format?.orderedList == true),
        ) {
            Icon(Icons.Filled.FormatListNumbered, contentDescription = "Numbered list")
        }
        }
        // PR #50: the "Turn into" entry — a text button in the
        // toolbar's own idiom, present only when the caret's
        // context offers at least one target; tapping it toggles
        // the target strip under the toolbar. It is not gated on
        // [enabled]: a focused task item or code block has no
        // RichTextState, so [state] can be null there.
        if (turnIntoTargets.isNotEmpty()) {
            ToolbarButton("Turn into", enabled = true) {
                onTurnIntoExpandedChange(!turnIntoExpanded)
            }
        }
        IconButton(
            onClick = onLinkRequest,
            enabled = enabled,
            colors = toolbarIconColors(format?.link == true),
        ) {
            Icon(Icons.Filled.Link, contentDescription = "Insert link")
        }
        // Phase 6 (Editor Refinement #1, A2): 1.x's colour palettes
        // replace the 3-swatch stub and the one fixed yellow. Each
        // menu holds 1.x's colours (TEXT_COLOR_SWATCHES /
        // HIGHLIGHT_COLOR_SWATCHES — verbatim hexes) plus its clear
        // entry ("Default" / "None"). Applying goes through the
        // same toggleSpanStyle the old swatches used: tapping the
        // ACTIVE colour also clears it, and the clear entries
        // toggle the active colour off explicitly — or, for a
        // MIXED-colour selection (no single active colour), clear
        // the field across the whole selection via
        // clearTextColorInSelection / clearHighlightInSelection
        // (Codex PR #34 P2).
        var textColorMenuExpanded by remember { mutableStateOf(false) }
        Box {
            IconButton(
                onClick = { textColorMenuExpanded = true },
                enabled = enabled,
                colors = toolbarIconColors(
                    format?.textColor != null || format?.textColorMixed == true,
                ),
            ) {
                Icon(Icons.Filled.FormatColorText, contentDescription = "Text colour")
            }
            DropdownMenu(
                expanded = textColorMenuExpanded,
                onDismissRequest = { textColorMenuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text("Default") },
                    leadingIcon = {
                        Icon(Icons.Filled.FormatColorReset, contentDescription = null)
                    },
                    trailingIcon = {
                        // The check means "no colour in play" —
                        // a MIXED selection has colour in play, so
                        // it must not wear the check (Codex P2).
                        if (format?.textColor == null &&
                            format?.textColorMixed != true
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                        }
                    },
                    onClick = {
                        textColorMenuExpanded = false
                        val current = format?.textColor
                        if (current != null) {
                            state?.toggleSpanStyle(SpanStyle(color = current))
                        } else if (format?.textColorMixed == true) {
                            state?.clearTextColorInSelection()
                        }
                    },
                )
                TEXT_COLOR_SWATCHES.forEach { (name, argb) ->
                    val color = Color(argb)
                    DropdownMenuItem(
                        text = { Text(name) },
                        leadingIcon = {
                            Swatch(argb, selected = format?.textColor == color)
                        },
                        onClick = {
                            textColorMenuExpanded = false
                            state?.toggleSpanStyle(SpanStyle(color = color))
                        },
                    )
                }
            }
        }
        var highlightMenuExpanded by remember { mutableStateOf(false) }
        Box {
            IconButton(
                onClick = { highlightMenuExpanded = true },
                enabled = enabled,
                colors = toolbarIconColors(
                    format?.highlightColor != null || format?.highlightMixed == true,
                ),
            ) {
                Icon(Icons.Filled.FormatColorFill, contentDescription = "Highlight colour")
            }
            DropdownMenu(
                expanded = highlightMenuExpanded,
                onDismissRequest = { highlightMenuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text("None") },
                    leadingIcon = {
                        Icon(Icons.Filled.FormatColorReset, contentDescription = null)
                    },
                    trailingIcon = {
                        if (format?.highlightColor == null &&
                            format?.highlightMixed != true
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                        }
                    },
                    onClick = {
                        highlightMenuExpanded = false
                        val current = format?.highlightColor
                        if (current != null) {
                            state?.toggleSpanStyle(SpanStyle(background = current))
                        } else if (format?.highlightMixed == true) {
                            state?.clearHighlightInSelection()
                        }
                    },
                )
                HIGHLIGHT_COLOR_SWATCHES.forEach { (name, argb) ->
                    val color = Color(argb)
                    DropdownMenuItem(
                        text = { Text(name) },
                        leadingIcon = {
                            Swatch(argb, selected = format?.highlightColor == color)
                        },
                        onClick = {
                            highlightMenuExpanded = false
                            state?.toggleSpanStyle(SpanStyle(background = color))
                        },
                    )
                }
            }
        }
        Box {
            IconButton(onClick = { onInsertMenuChange(true) }) {
                Icon(Icons.Filled.Add, contentDescription = "Insert block")
            }
            DropdownMenu(
                expanded = insertMenuExpanded,
                onDismissRequest = { onInsertMenuChange(false) },
            ) {
                DropdownMenuItem(
                    text = { Text("Image…") },
                    leadingIcon = { Icon(Icons.Filled.Image, contentDescription = null) },
                    onClick = { onInsertMenuChange(false); onInsertImage() },
                )
                DropdownMenuItem(
                    text = { Text("Image from URL…") },
                    leadingIcon = { Icon(Icons.Filled.Language, contentDescription = null) },
                    onClick = { onInsertMenuChange(false); onInsertImageUrl() },
                )
                DropdownMenuItem(
                    text = { Text("File attachment…") },
                    leadingIcon = { Icon(Icons.Filled.AttachFile, contentDescription = null) },
                    onClick = { onInsertMenuChange(false); onInsertFile() },
                )
                DropdownMenuItem(
                    text = { Text("Record audio…") },
                    leadingIcon = { Icon(Icons.Filled.Mic, contentDescription = null) },
                    onClick = { onInsertMenuChange(false); onRecordAudioRequest() },
                )
                DropdownMenuItem(
                    text = { Text("Table…") },
                    onClick = { onInsertMenuChange(false); onInsertTableRequest() },
                )
                DropdownMenuItem(
                    text = { Text("Chart…") },
                    onClick = { onInsertMenuChange(false); onInsertChartRequest() },
                )
                DropdownMenuItem(
                    text = { Text("Task list") },
                    onClick = {
                        onInsertMenuChange(false)
                        onInsertBlock(TaskListSegment(listOf(TaskItem("<p></p>", checked = false))))
                    },
                )
                DropdownMenuItem(
                    text = { Text("Quote") },
                    onClick = { onInsertMenuChange(false); onInsertBlock(QuoteSegment("<p></p>")) },
                )
                DropdownMenuItem(
                    text = { Text("Code block") },
                    onClick = { onInsertMenuChange(false); onInsertBlock(CodeSegment("")) },
                )
                DropdownMenuItem(
                    text = { Text("Divider") },
                    onClick = { onInsertMenuChange(false); onInsertBlock(DividerSegment) },
                )
                DropdownMenuItem(
                    text = { Text("Text") },
                    onClick = { onInsertMenuChange(false); onInsertBlock(TextSegment("")) },
                )
            }
        }
    }
}

@Composable
private fun ToolbarButton(
    label: String,
    enabled: Boolean,
    selected: Boolean = false,
    bold: Boolean = false,
    italic: Boolean = false,
    underline: Boolean = false,
    strike: Boolean = false,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        // Phase 2.8 (E2): the selected treatment — a filled
        // primaryContainer pill in the pine & paper system, visible
        // on light, dark and OLED schemes.
        colors = if (selected) {
            ButtonDefaults.textButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        } else {
            ButtonDefaults.textButtonColors()
        },
    ) {
        Text(
            label,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            textDecoration = when {
                underline -> TextDecoration.Underline
                strike -> TextDecoration.LineThrough
                else -> TextDecoration.None
            },
        )
    }
}
