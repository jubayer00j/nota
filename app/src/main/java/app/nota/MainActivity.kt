package app.nota

import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.fragment.app.FragmentActivity
import app.nota.data.db.DatabaseProvider
import app.nota.data.preferences.PreferencesRepository
import app.nota.data.security.AppLockManager
import app.nota.data.security.AppLockMethod
import app.nota.data.security.ScreenshotProtectionPolicy
import app.nota.feature.lock.CredentialSetupForm
import app.nota.feature.export.ExportSaveStore
import app.nota.feature.export.NoteExportDelivery
import app.nota.feature.reminders.AlarmTonePlatform
import app.nota.feature.reminders.ReminderTonePickStore
import app.nota.feature.lock.LegacyFingerprintPromptHost
import app.nota.feature.lock.LockScreen
import app.nota.notes.R
import app.nota.ui.navigation.NotaNavShell
import app.nota.ui.theme.NotaSpacing
import app.nota.ui.theme.NotaTheme
import app.nota.ui.theme.SystemBarAppearance
import app.nota.ui.theme.resolveDarkTheme
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

/**
 * Phase 2a: FragmentActivity (was ComponentActivity) — BiometricPrompt
 * requires a FragmentActivity host. It extends ComponentActivity, so
 * setContent, enableEdgeToEdge and Koin's Activity inject all behave
 * exactly as before.
 */
class MainActivity : FragmentActivity() {

    // Koin singles (registered in AppModule). Obtained via Koin's Activity
    // inject — Koin is started in NotaApplication.onCreate, which runs
    // before any activity is created, so this can never resolve too early.
    private val preferencesRepository: PreferencesRepository by inject()
    private val appLockManager: AppLockManager by inject()
    private val databaseProvider: DatabaseProvider by inject()
    private val pendingNoteOpenStore: app.nota.data.reminders.PendingNoteOpenStore by inject()

    /**
     * Per-note Export #1: the export Save flow's file-picker
     * launcher, registered once here at activity level (see
     * ExportSaveStore) so its result survives an App Lock
     * relock that disposes the whole nav shell mid-picker.
     */
    private val exportSaveLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result -> onExportSaveResult(result) }

    private fun onExportSaveResult(result: ActivityResult) {
        val uri = result.data?.data
        val artifact = ExportSaveStore.take()
        if (result.resultCode != RESULT_OK || uri == null) return
        if (artifact == null) {
            Toast.makeText(
                this,
                "Export was interrupted — nothing was written.",
                Toast.LENGTH_LONG,
            ).show()
            return
        }
        lifecycleScope.launch {
            val failure = withContext(Dispatchers.IO) {
                runCatching {
                    NoteExportDelivery.writeTo(
                        this@MainActivity,
                        uri,
                        artifact,
                    )
                }.exceptionOrNull()
            }
            Toast.makeText(
                this@MainActivity,
                if (failure == null) {
                    "Saved ${artifact.fileName}"
                } else {
                    "Couldn't save the export."
                },
                Toast.LENGTH_LONG,
            ).show()
        }
    }
    /**
     * v1.0.1: the reminder dialog's tone pickers, registered once
     * here at activity level (see ReminderTonePickStore) so their
     * results survive an App Lock re-lock that disposes the whole
     * nav shell — dialog included — while a picker is open. On
     * v1.0.0 the dialog owned these registrations and the picked
     * tone (with the whole in-progress reminder) was lost.
     */
    private val reminderRingtoneLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result -> onReminderRingtoneResult(result) }

    private val reminderCustomToneLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> onReminderCustomToneResult(uri) }

    private fun onReminderRingtoneResult(result: ActivityResult) {
        val noteId = ReminderTonePickStore.pendingNoteId() ?: return
        val now = System.currentTimeMillis()
        if (result.resultCode != RESULT_OK) {
            ReminderTonePickStore.deliver(
                ReminderTonePickStore.Outcome.Cancelled(
                    noteId, now, ReminderTonePickStore.Kind.RINGTONE,
                ),
            )
            return
        }
        @Suppress("DEPRECATION")
        val picked: Uri? =
            result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        if (picked == null) {
            // The picker's "Silent" choice (shown only when the
            // caller allows it; handled for completeness).
            ReminderTonePickStore.deliver(
                ReminderTonePickStore.Outcome.RingtoneSilent(noteId, now),
            )
        } else {
            ReminderTonePickStore.deliver(
                ReminderTonePickStore.Outcome.RingtonePicked(
                    noteId,
                    now,
                    picked.toString(),
                    AlarmTonePlatform.toneDisplayName(this, picked.toString()),
                ),
            )
        }
    }

    private fun onReminderCustomToneResult(uri: Uri?) {
        val noteId = ReminderTonePickStore.pendingNoteId() ?: return
        val now = System.currentTimeMillis()
        if (uri == null) {
            ReminderTonePickStore.deliver(
                ReminderTonePickStore.Outcome.Cancelled(
                    noteId, now, ReminderTonePickStore.Kind.CUSTOM_FILE,
                ),
            )
            return
        }
        // The persistable grant is taken here, at delivery time:
        // it must not depend on the dialog (the consumer) still
        // being composed when the result lands.
        runCatching {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        ReminderTonePickStore.deliver(
            ReminderTonePickStore.Outcome.CustomFilePicked(
                noteId,
                now,
                uri.toString(),
                AlarmTonePlatform.toneDisplayName(this, uri.toString()),
            ),
        )
    }

    private val captureIntake: app.nota.data.capture.CaptureIntake by inject()

    /**
     * Phase 5.1: a reminder notification's tap lands here with the
     * note id as an extra. The request is parked in
     * [app.nota.data.reminders.PendingNoteOpenStore] (tagged with the
     * account active right now); the nav shell consumes it once the
     * app is unlocked, so App Lock and the note's own lock gate apply
     * exactly as for any other open.
     */
    private fun captureNoteOpenIntent(intent: Intent?) {
        val noteId = intent?.getStringExtra(
            app.nota.data.reminders.PendingNoteOpenStore.EXTRA_NOTE_ID,
        ) ?: return
        pendingNoteOpenStore.request(noteId, databaseProvider.accountId.value)
    }

    /**
     * Phase 5.2: every system door lands here — the note-open extra
     * above (notification + pinned-note taps), shares
     * (ACTION_SEND / SEND_MULTIPLE) and the launcher-shortcut / QS
     * tile door intents. Doors and shares are STAGED in
     * PendingCaptureStore stamped with the account active right now;
     * the nav shell delivers them only once the app is unlocked, so
     * nothing is created or shown behind App Lock. Share image bytes
     * are copied by [captureIntake] immediately — the sender's URI
     * grant does not survive a relock or a process death.
     */
    private fun captureSystemIntent(intent: Intent?) {
        if (intent == null) return
        captureNoteOpenIntent(intent)
        val accountId = databaseProvider.accountId.value
        if (app.nota.data.capture.ShareIntents.isShare(intent)) {
            captureIntake.stageShare(intent, accountId)
            return
        }
        val door = app.nota.data.capture.CaptureIntents.doorFrom(intent)
        if (door != null) {
            captureIntake.stageDoor(
                door,
                app.nota.data.capture.CaptureIntents.sourceFrom(intent),
                accountId,
            )
        }
    }

    override fun onDestroy() {
        ExportSaveStore.launcher = null
        ReminderTonePickStore.ringtoneLauncher = null
        ReminderTonePickStore.customFileLauncher = null
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureSystemIntent(intent)
    }

    /**
     * Recents masking (Phase 2a, Codex PR #7 P1): the system captures the
     * Recents thumbnail as the app backgrounds — before the re-lock rule
     * can engage on the next start. When the user has opted into
     * screenshot protection, mask the window with FLAG_SECURE on the
     * way out so the thumbnail can never retain note content; on
     * return, the mask stays only while locked, so screenshots work
     * normally in an unlocked session.
     *
     * v0.38.0: the mask is the user's choice, not an App Lock
     * given — ScreenshotProtectionPolicy holds the whole decision
     * (protection off by default = the flag is never set; on =
     * exactly the Phase 2a behaviour above).
     */
    override fun onPause() {
        if (ScreenshotProtectionPolicy.secureOnPause(appLockManager.settings.value)) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        val manager = appLockManager
        if (ScreenshotProtectionPolicy.secureWhileResumed(manager.settings.value, manager.isLocked.value)) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        captureSystemIntent(intent)
        ExportSaveStore.launcher = { intent ->
            exportSaveLauncher.launch(intent)
        }
        ReminderTonePickStore.ringtoneLauncher = { intent ->
            reminderRingtoneLauncher.launch(intent)
        }
        ReminderTonePickStore.customFileLauncher = { types ->
            reminderCustomToneLauncher.launch(types)
        }
        enableEdgeToEdge()
        setContent {
            // Phase 1a: theme choices are persisted in DataStore and
            // observed here. Both default to false — static pine & paper
            // is the default theme; dynamic colour is opt-in.
            val dynamicColour by preferencesRepository.dynamicColour
                .collectAsState(initial = false)
            val oledBlack by preferencesRepository.oledBlack
                .collectAsState(initial = false)
            // Phase 6 extras (PR #45): the theme choice — "system"
            // (the default; behaviour identical to before PR #45),
            // "light" or "dark" — resolves against the live system
            // state through the pure mapping in the theme layer.
            // selectScheme keeps deciding OLED / dynamic colour
            // exactly as before.
            val themeMode by preferencesRepository.themeMode
                .collectAsState(initial = PreferencesRepository.THEME_MODE_SYSTEM)
            val startOnToday by preferencesRepository.startOnToday
                .collectAsState(initial = false)
            NotaTheme(
                darkTheme = resolveDarkTheme(themeMode, isSystemInDarkTheme()),
                dynamicColor = dynamicColour,
                oledBlack = oledBlack,
            ) {
                // Ask Aurora (v0.26.0), Part 3: keep the system bars'
                // icon appearance in step with the RESOLVED theme —
                // enableEdgeToEdge() alone applies it once, from the
                // system state at creation, so a pinned theme mode
                // left the icons invisible against the app background.
                SystemBarAppearance()
                // Phase 2a App Lock gate: until the persisted lock state
                // has loaded (ready), show only the brand mark — notes
                // must never flash on a locked cold start. While locked,
                // the nav shell is not composed at all.
                val lockReady by appLockManager.ready.collectAsState()
                val lockSettings by appLockManager.settings.collectAsState()
                val isLocked by appLockManager.isLocked.collectAsState()
                val lockUnreadable by appLockManager.settingsUnreadable.collectAsState()
                // v0.38.0: keep the window mask in step with the
                // resumed-state decision WHILE the session runs, not
                // only at pause/resume boundaries — flipping the
                // screenshot-protection switch in Settings (or
                // unlocking) must unmask the window immediately,
                // without an app restart or a background cycle.
                // onPause/onResume above keep owning the
                // backgrounding edge (the Recents thumbnail) — so
                // this reconciliation runs ONLY while resumed
                // (Codex PR #69 R1): a recomposition landing while
                // paused (a collected flow emitting as the app
                // backgrounds) must not clear the mask onPause just
                // set before the system captures the Recents
                // snapshot; isLocked is still false at that point,
                // so the resumed-state decision would read "clear".
                SideEffect {
                    if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        if (ScreenshotProtectionPolicy.secureWhileResumed(lockSettings, isLocked)) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    }
                }
                when {
                    !lockReady -> Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painterResource(R.drawable.ic_nota_mark),
                            contentDescription = null,
                            modifier = Modifier.size(72.dp),
                        )
                    }
                    // Fail closed (Codex PR #7): an unreadable settings
                    // store must never read as "App Lock off". Phase 6
                    // polish: the screen now offers the recovery —
                    // set up App Lock again (see below).
                    lockUnreadable -> UnreadableSettingsScreen(appLockManager)
                    lockSettings.isEnabled && isLocked -> LockScreen()
                    else -> {
                        // Phase 3a: the shell is KEYED by account. A
                        // sign-in/out swaps the active database (see
                        // DatabaseProvider); keying disposes every
                        // ViewModel + flow collector in the old shell
                        // and composes a fresh one against the new
                        // account's database, so nothing from the
                        // previous library can linger on screen.
                        val accountId by databaseProvider.accountId
                            .collectAsState()
                        key(accountId) {
                            NotaNavShell(startOnToday = startOnToday)
                        }
                    }
                }
                // Phase 2.7: the legacy (API < 28) fingerprint
                // prompt's Compose host — composed once at the root
                // so its dialog can present over the lock screen,
                // Settings and the per-note surfaces alike. It
                // renders nothing unless a framework prompt request
                // is active (never on API 28+, where AndroidX is
                // the executor).
                LegacyFingerprintPromptHost()
            }
        }
    }
}

/**
 * Phase 6 polish (residual (a)): the fail-closed screen for an
 * unreadable settings store. Two roads lead here: a transient read
 * failure (a restart genuinely helps — the copy still says so) and a
 * CORRUPTION REPAIR, where the damaged file was replaced and the App
 * Lock credential that lived in it is unrecoverable — no restart
 * brings it back. For that road this screen is the recovery: set up
 * App Lock again, right here. The setup write is what clears the
 * repair marker in the store (PreferencesRepository); once it lands,
 * the manager leaves this state and the user unlocks with the new
 * credential. Notes are never at risk in either road — only the
 * settings file was damaged.
 */
@Composable
private fun UnreadableSettingsScreen(appLockManager: AppLockManager) {
    val scope = rememberCoroutineScope()
    var chooseMethodOpen by remember { mutableStateOf(false) }
    var setupMethod by remember { mutableStateOf<AppLockMethod?>(null) }
    var setupBusy by remember { mutableStateOf(false) }
    var setupError by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().padding(NotaSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(64.dp))
        Image(
            painterResource(R.drawable.ic_nota_mark),
            contentDescription = null,
            modifier = Modifier.size(72.dp),
        )
        Spacer(Modifier.height(NotaSpacing.md))
        Text(
            "Nota couldn't read its settings, so it stays locked.",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(NotaSpacing.xs))
        Text(
            "The settings file on this device was damaged and had to be " +
                "repaired. An App Lock credential saved in it can't be " +
                "recovered — set up App Lock again to keep using Nota. " +
                "Your notes are not affected.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(NotaSpacing.md))
        Button(onClick = { chooseMethodOpen = true }) {
            Text("Set up App Lock again")
        }
        Spacer(Modifier.height(NotaSpacing.sm))
        Text(
            "If you never used App Lock, restarting the app may clear " +
                "a temporary read error instead.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }

    // Method chooser + credential setup: the same forms Settings
    // uses (CredentialSetupForm), hosted here because the nav shell
    // — Settings included — is never composed in this state.
    if (chooseMethodOpen) {
        AlertDialog(
            onDismissRequest = { chooseMethodOpen = false },
            title = { Text("Set up App Lock") },
            text = {
                Column {
                    Text("Choose how you'll unlock Nota. You can add the other methods later.")
                    AppLockMethod.entries.forEach { method ->
                        TextButton(
                            onClick = {
                                chooseMethodOpen = false
                                setupError = null
                                setupMethod = method
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(method.label) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { chooseMethodOpen = false }) { Text("Cancel") }
            },
        )
    }
    val activeSetupMethod = setupMethod
    if (activeSetupMethod != null) {
        Dialog(onDismissRequest = { if (!setupBusy) setupMethod = null }) {
            Surface(shape = RoundedCornerShape(16.dp)) {
                Column {
                    CredentialSetupForm(
                        method = activeSetupMethod,
                        busy = setupBusy,
                        onComplete = { canonicalSecret ->
                            // One save at a time (the Phase 2.9 J1
                            // rule): the derivation takes seconds on
                            // a slow device and the form must not be
                            // able to fire a second one into it.
                            if (!setupBusy) {
                                setupBusy = true
                                setupError = null
                                scope.launch {
                                    try {
                                        appLockManager.setCredential(
                                            activeSetupMethod,
                                            canonicalSecret,
                                        )
                                        setupMethod = null
                                    } catch (e: Exception) {
                                        setupError =
                                            "Couldn't save the " +
                                                "${activeSetupMethod.label.lowercase()} — please try again."
                                    } finally {
                                        setupBusy = false
                                    }
                                }
                            }
                        },
                        onCancel = { setupMethod = null },
                    )
                    if (setupError != null) {
                        Text(
                            setupError!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(
                                start = NotaSpacing.md,
                                end = NotaSpacing.md,
                                bottom = NotaSpacing.md,
                            ),
                        )
                    }
                }
            }
        }
    }
}
