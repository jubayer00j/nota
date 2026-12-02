package app.nota.feature.reminders

import android.Manifest
import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.nota.data.db.ReminderEntity
import app.nota.data.reminders.AlarmToneMode
import app.nota.data.reminders.PendingReminderRecord
import app.nota.data.reminders.AlarmToneSettings
import app.nota.data.reminders.ReminderAlertType
import app.nota.data.reminders.ReminderNotificationText
import app.nota.data.reminders.ReminderRepeat
import app.nota.data.reminders.ReminderTriggerTimes
import app.nota.ui.theme.NotaSpacing
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** PR #53: the dialog's repeat selection (the stored form is
 *  [ReminderRepeat]'s encoding). */
private enum class RepeatChoice { NONE, DAILY, WEEKLY, CUSTOM }

/** 1.x's default for a new reminder: today, one hour from now,
 *  rounded to the hour. */
private fun defaultTriggerAt(nowMillis: Long): Long {
    val zone = ZoneId.systemDefault()
    val inAnHour = Instant.ofEpochMilli(nowMillis).atZone(zone).plusHours(1)
    return inAnHour.withMinute(0).withSecond(0).withNano(0).toInstant().toEpochMilli()
}

/**
 * Phase 5.1: the set/edit reminder dialog, mirroring 1.x's
 * reminder-dialog (src/components/noma/reminder-dialog.tsx): a date
 * picker + time picker (1.x has no presets), the two alert styles
 * ("Notification" / "Clock alarm"), Save / Delete / Cancel, past
 * times rejected with 1.x's plain message, and honest notices when
 * notifications are blocked or exact alarms aren't allowed — the
 * reminder always saves; only the promise changes.
 *
 * Platform work lives here, not in the repository: the POST_NOTIFICATIONS
 * request (API 33+, asked in context at first save), the Clock-app
 * hand-off (checked BEFORE saving as a phone-alarm — with no Clock
 * app the reminder is kept as a notification reminder and the user is
 * told), and the exact-alarm settings route.
 *
 * Phase 6 extras (PR #45): for Clock-alarm reminders the dialog also
 * carries 1.x's tone controls — the system ringtone picker, a custom
 * audio file (persistable read permission), a system-default reset,
 * a preview play/stop, and the vibrate switch. The tone fields are
 * per-reminder and device-local ([AlarmToneSettings]); a stored tone
 * that can no longer be read is reset to the system default with a
 * notice, on open and again at save time, exactly like 1.x.
 *
 * Phase 7 (PR #53): a Repeat row (None / Daily / Weekly / Custom
 * day chips — chips, not a menu, so the choice stays testable)
 * writes [ReminderRepeat]'s encoding through onSave; for Clock
 * alarms the hand-off carries EXTRA_DAYS and the representability
 * check follows the series' first ring.
 *
 * v1.0.1: the dialog survives an App Lock re-lock that lands
 * while one of its external detours is open (the tone pickers,
 * the exact-alarm settings screen). On v1.0.0 the re-lock
 * disposed the whole nav shell — this dialog's `remember` state
 * and its picker registrations with it — and the in-progress
 * reminder was lost. Now the dialog stages a full draft snapshot
 * ([PendingReminderRecord]) immediately before every detour, the
 * tone pickers launch through [ReminderTonePickStore]'s
 * activity-level launchers, and a reopened dialog seeds from
 * [restoredDraft] and applies any pick that landed meanwhile.
 * The new seams default to inert so plain compositions (and
 * tests) behave exactly as before.
 *
 * v1.0.1 round 2 (device follow-up — the first round's fix did
 * NOT survive the J7): two gaps the isolated tests could not
 * see. (1) The outcome collector below applied a pick — and
 * retired the staged draft via onClearDraft — even when the
 * pick had returned INTO the re-lock: the activity result is
 * dispatched while the pre-lock composition is still alive
 * (the lock flag is already set by then — AppLockManager's
 * maybeRelock runs on the process's onStart, before the
 * result is delivered — but the frame that swaps the shell
 * for the lock screen has not run yet), so the dying dialog
 * consumed the pick and cleared the draft during its own
 * teardown, and the post-unlock shell found nothing to route
 * or restore. The collector now refuses to consume while the
 * app is locked ([isAppLocked]): the outcome stays in the
 * slot, the draft stays staged, and the restored dialog
 * applies the pick after the unlock. (2) This dialog's
 * content column did not scroll: on a small screen (the J7's
 * ~640dp) the tall Clock-alarm variant clipped below the
 * fold and the tone controls were unreachable. The column
 * now scrolls (the ChartEditorDialog pattern).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderDialog(
    noteTitle: String,
    existing: ReminderEntity?,
    onDismiss: () -> Unit,
    onSave: (
        triggerAtMillis: Long,
        alertType: String,
        tone: AlarmToneSettings,
        repeatRule: String?,
    ) -> Unit,
    onRemove: (() -> Unit)?,
    // v1.0.1 detour-survival seams (see the class doc): the note
    // + account this edit belongs to, a staged draft to seed from
    // when reopening after a re-lock, and the staging callbacks
    // the host wires to PendingReminderStore.
    noteId: String = "",
    accountId: String = "",
    restoredDraft: PendingReminderRecord? = null,
    onStageDraft: (PendingReminderRecord) -> Unit = {},
    onClearDraft: () -> Unit = {},
    // v1.0.1 round 2: the live App Lock state, read by the
    // outcome collector at consumption time — a pick that
    // returns into a re-lock must not be consumed by this
    // (about-to-be-disposed) composition. Defaults to
    // never-locked so plain compositions (and tests) behave
    // exactly as before.
    isAppLocked: () -> Boolean = { false },
) {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    // v1.0.1: a restored draft is the user's own in-progress edit,
    // interrupted by a re-lock mid-detour — it wins over the
    // stored reminder for every field it carries.
    val draft = restoredDraft
    val initialTrigger = existing?.triggerAt ?: defaultTriggerAt(System.currentTimeMillis())
    val initialZoned = Instant.ofEpochMilli(initialTrigger).atZone(zone)

    var alertType by remember {
        mutableStateOf(
            draft?.alertType ?: existing?.alertType
                ?: ReminderAlertType.NOTIFICATION,
        )
    }
    // Repeat state (PR #53): pre-selected from the stored rule when
    // editing. Custom with no days chosen saves as None — a series
    // with no days could never ring.
    val initialSeries = remember { ReminderRepeat.parseSeries(existing?.repeatRule) }
    val initialRule = initialSeries?.rule
    var repeatChoice by remember {
        mutableStateOf(
            draft?.let { d ->
                RepeatChoice.entries.firstOrNull { it.name == d.repeatChoice }
                    ?: RepeatChoice.NONE
            } ?: when (initialRule) {
                null -> RepeatChoice.NONE
                ReminderRepeat.Rule.Daily -> RepeatChoice.DAILY
                ReminderRepeat.Rule.Weekly -> RepeatChoice.WEEKLY
                is ReminderRepeat.Rule.CustomDays -> RepeatChoice.CUSTOM
            },
        )
    }
    var customDays by remember {
        mutableStateOf(
            draft?.customDays?.toSet()
                ?: (initialRule as? ReminderRepeat.Rule.CustomDays)?.days
                ?: emptySet(),
        )
    }
    // Tone state (phone-alarm only; kept on the row either way so
    // switching alert styles back and forth loses nothing).
    var toneMode by remember {
        mutableStateOf(
            draft?.let { AlarmToneMode.resolve(it.toneMode) }
                ?: existing?.let { AlarmToneMode.resolve(it.alarmToneMode) }
                ?: AlarmToneMode.SYSTEM,
        )
    }
    var toneUri by remember {
        mutableStateOf(draft?.toneUri ?: existing?.alarmToneUri)
    }
    var toneName by remember {
        mutableStateOf(draft?.toneName ?: existing?.alarmToneName)
    }
    var toneVibrate by remember {
        mutableStateOf(draft?.toneVibrate ?: existing?.alarmVibrate ?: true)
    }
    var toneNotice by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    // DatePicker works in UTC midnights; the picked day is combined
    // with the picked local time below.
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = draft?.dateMillis
            ?: initialZoned.toLocalDate()
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    // PR #53 round 2: the picker's starting time is the series'
    // intended local time when the stored rule carries one — the
    // stored trigger itself may be a DST-gap resolution (03:00 for
    // a 02:30 series), which must not become the series' new
    // chosen time on a no-touch edit. The date still comes from
    // the stored trigger. v1.0.1: a restored draft's picked time
    // wins over both.
    val initialTime = draft?.let { LocalTime.of(it.hour, it.minute) }
        ?: initialSeries?.time ?: initialZoned.toLocalTime()
    var pickedHour by remember { mutableIntStateOf(initialTime.hour) }
    var pickedMinute by remember { mutableIntStateOf(initialTime.minute) }
    val timePickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = android.text.format.DateFormat.is24HourFormat(context),
    )

    // --- Tone preview + pickers (PR #45) --------------------------------
    val previewRingtone = remember { mutableStateOf<Ringtone?>(null) }
    var previewPlaying by remember { mutableStateOf(false) }

    fun stopTonePreview() {
        previewRingtone.value?.let { runCatching { it.stop() } }
        previewPlaying = false
    }

    fun toggleTonePreview() {
        if (previewPlaying) {
            stopTonePreview()
            return
        }
        val uri = toneUri ?: return
        val ringtone = runCatching {
            RingtoneManager.getRingtone(context, Uri.parse(uri))
        }.getOrNull() ?: return
        previewRingtone.value = ringtone
        if (runCatching { ringtone.play() }.isSuccess) {
            previewPlaying = true
        }
    }

    // The preview never outlives the dialog or the tone it plays.
    DisposableEffect(Unit) {
        onDispose {
            previewRingtone.value?.let { runCatching { it.stop() } }
        }
    }
    LaunchedEffect(toneUri) { stopTonePreview() }

    // --- Detour survival (v1.0.1) ----------------------------------
    // The draft snapshot staged before every external detour. The
    // id is stable across a restore (a reopened dialog continues
    // the same logical edit session) and across repeat stagings.
    val draftId = remember {
        draft?.id ?: java.util.UUID.randomUUID().toString()
    }

    fun currentDraft(): PendingReminderRecord = PendingReminderRecord(
        id = draftId,
        accountId = accountId,
        noteId = noteId,
        alertType = alertType,
        dateMillis = datePickerState.selectedDateMillis,
        hour = pickedHour,
        minute = pickedMinute,
        repeatChoice = repeatChoice.name,
        customDays = customDays.sorted(),
        toneMode = toneMode,
        toneUri = toneUri,
        toneName = toneName,
        toneVibrate = toneVibrate,
    )

    // Codex PR #73 round 2 (P2): a staged draft must never go
    // stale behind the live dialog. The tone detours retire
    // their draft when the outcome is consumed in place, but
    // the exact-alarm Settings trip has no result to consume:
    // if it returns WITHOUT a re-lock, this dialog is still the
    // live edit session, and values changed afterwards would
    // otherwise never reach the store — a later re-lock would
    // then restore the stale snapshot and discard the newer
    // edits. So staging goes through these wrappers, and while
    // a draft is outstanding every change to a drafted value
    // re-stages the snapshot (the refresh Codex asked for).
    var draftOutstanding by remember { mutableStateOf(false) }

    fun stageDraft() {
        onStageDraft(currentDraft())
        draftOutstanding = true
    }

    fun retireDraft() {
        draftOutstanding = false
        onClearDraft()
    }

    LaunchedEffect(
        alertType, datePickerState.selectedDateMillis, pickedHour,
        pickedMinute, repeatChoice, customDays, toneMode, toneUri,
        toneName, toneVibrate,
    ) {
        if (draftOutstanding) onStageDraft(currentDraft())
    }

    // The tone pickers are launched through ReminderTonePickStore
    // (activity-level launchers in MainActivity), NOT through a
    // dialog-owned rememberLauncherForActivityResult: an App Lock
    // re-lock while a picker is open disposes this composition —
    // registration and all — and orphans the result (the
    // ExportSaveStore lesson). Outcomes land in the store and are
    // applied here: live, in the fast path where no re-lock
    // happened, or on reopen after an unlock, where the restored
    // dialog also accepts the pick that was in flight when the
    // app locked. A fresh dialog only applies outcomes delivered
    // during its own session, so a stale slot entry can never
    // leak into an unrelated edit.
    val sessionStartMillis = remember { System.currentTimeMillis() }
    LaunchedEffect(Unit) {
        ReminderTonePickStore.outcome.collect { outcome ->
            if (outcome == null) return@collect
            if (outcome.noteId != noteId) return@collect
            // v1.0.1 round 2: the app has re-locked (or is in
            // the act of locking — the flag flips on the
            // process's onStart, before this result was
            // dispatched, while this composition is still
            // alive awaiting its teardown frame). Consuming
            // the pick here would apply it to a dying dialog
            // AND retire the staged draft, leaving the
            // post-unlock shell nothing to route or restore —
            // the v1.0.0 loss, one layer down. Leave the
            // outcome in the slot and the draft staged: the
            // restored dialog collects and applies the pick
            // after the unlock.
            if (isAppLocked()) return@collect
            if (draft == null &&
                outcome.deliveredAtMillis < sessionStartMillis
            ) {
                return@collect
            }
            val taken = ReminderTonePickStore.takeOutcome()
                ?: return@collect
            when (taken) {
                is ReminderTonePickStore.Outcome.RingtonePicked -> {
                    toneMode = AlarmToneMode.SYSTEM_PICKER
                    toneUri = taken.uri
                    toneName = taken.displayName ?: "Custom tone"
                    toneNotice = null
                }
                is ReminderTonePickStore.Outcome.RingtoneSilent -> {
                    // 1.x: picking "Silent" / nothing falls back
                    // to the system default.
                    toneMode = AlarmToneMode.SYSTEM
                    toneUri = null
                    toneName = null
                }
                is ReminderTonePickStore.Outcome.CustomFilePicked -> {
                    toneMode = AlarmToneMode.CUSTOM
                    toneUri = taken.uri
                    toneName = taken.displayName ?: "Custom tone"
                    toneNotice = null
                }
                is ReminderTonePickStore.Outcome.Cancelled -> Unit
            }
            // The detour completed in place — the staged draft
            // has done its job.
            retireDraft()
        }
    }

    // 1.x parity: on open, a stored tone that can no longer be read
    // resets to the system default with a plain notice. v1.0.1: a
    // restored draft's tone is checked the same way — it was
    // picked before the interruption and may have gone stale
    // since.
    LaunchedEffect(Unit) {
        val storedMode = draft?.toneMode ?: existing?.alarmToneMode
            ?: return@LaunchedEffect
        val uri = draft?.toneUri ?: existing?.alarmToneUri
            ?: return@LaunchedEffect
        if (AlarmToneMode.resolve(storedMode) == AlarmToneMode.SYSTEM) {
            return@LaunchedEffect
        }
        if (!AlarmTonePlatform.isToneAccessible(context, uri)) {
            toneMode = AlarmToneMode.SYSTEM
            toneUri = null
            toneName = null
            toneNotice = "The previously selected alarm tone is no longer " +
                "available, so the system default will be used."
        }
    }

    /** The tone as currently picked in the dialog (unvalidated). */
    fun pickedTone(): AlarmToneSettings = AlarmToneSettings(
        mode = toneMode, uri = toneUri, name = toneName, vibrate = toneVibrate,
    )

    /** The repeat rule as currently picked (null = one-shot). */
    fun pickedRule(): ReminderRepeat.Rule? = when (repeatChoice) {
        RepeatChoice.NONE -> null
        RepeatChoice.DAILY -> ReminderRepeat.Rule.Daily
        RepeatChoice.WEEKLY -> ReminderRepeat.Rule.Weekly
        RepeatChoice.CUSTOM ->
            if (customDays.isEmpty()) null
            else ReminderRepeat.Rule.CustomDays(customDays)
    }

    /** The picked rule's ISO day set, resolved against a trigger —
     *  the Clock-alarm checks and the EXTRA_DAYS hand-off use it.
     *  Null for a one-shot. */
    fun pickedRepeatDaysIso(triggerAt: Long): Set<Int>? =
        ReminderRepeat.daysIso(pickedRule(), triggerAt, zone)

    fun selectRepeatChoice(choice: RepeatChoice) {
        if (choice == RepeatChoice.CUSTOM && customDays.isEmpty()) {
            // Entering Custom pre-checks the picked date's weekday.
            val pickedDateMillis = datePickerState.selectedDateMillis
            val weekday = if (pickedDateMillis != null) {
                Instant.ofEpochMilli(pickedDateMillis)
                    .atZone(ZoneOffset.UTC).dayOfWeek
            } else {
                initialZoned.dayOfWeek
            }
            customDays = setOf(weekday.value)
        }
        repeatChoice = choice
    }

    fun computeTriggerAt(): Long {
        val dateMillis = datePickerState.selectedDateMillis ?: return initialTrigger
        val date = Instant.ofEpochMilli(dateMillis).atZone(ZoneOffset.UTC).toLocalDate()
        // Fix round (Jules P3): the DST rules are explicit in
        // ReminderTriggerTimes — a picked time inside a spring-forward
        // gap resolves to the moment the clocks land, not an hour on.
        return ReminderTriggerTimes.resolveEpochMillis(
            date, LocalTime.of(pickedHour, pickedMinute), zone,
        )
    }

    fun performSave(finalAlertType: String) {
        val triggerAt = computeTriggerAt()
        if (triggerAt <= System.currentTimeMillis()) {
            error = "Please choose a future date and time."
            return
        }
        if (finalAlertType == ReminderAlertType.PHONE_ALARM) {
            // 1.x re-validates the tone right before the hand-off: a
            // tone that went missing since the dialog opened falls
            // back to the system default, with a warning.
            var tone = pickedTone()
            val pickedUri = tone.uri
            if (pickedUri != null &&
                !AlarmTonePlatform.isToneAccessible(context, pickedUri)
            ) {
                Toast.makeText(
                    context,
                    "The selected alarm tone is no longer available, so the " +
                        "system default will be used.",
                    Toast.LENGTH_LONG,
                ).show()
                tone = AlarmToneSettings(vibrate = tone.vibrate)
                toneMode = AlarmToneMode.SYSTEM
                toneUri = null
                toneName = null
            }
            onSave(
                triggerAt, ReminderAlertType.PHONE_ALARM, tone,
                ReminderRepeat.encode(pickedRule(), LocalTime.of(pickedHour, pickedMinute)),
            )
            val intent = PhoneAlarmIntents.buildSetAlarmIntent(
                noteTitle, triggerAt, zone,
                vibrate = tone.vibrate,
                ringtoneUri = tone.uri,
                repeatDaysIso = pickedRepeatDaysIso(triggerAt),
                pickedTime = LocalTime.of(pickedHour, pickedMinute),
            )
            val opened = runCatching { context.startActivity(intent) }.isSuccess
            Toast.makeText(
                context,
                if (opened) {
                    "Reminder saved — confirm the alarm in your Clock app."
                } else {
                    "Reminder saved, but the Clock app couldn't be opened."
                },
                Toast.LENGTH_LONG,
            ).show()
        } else {
            onSave(
                triggerAt, ReminderAlertType.NOTIFICATION, pickedTone(),
                ReminderRepeat.encode(pickedRule(), LocalTime.of(pickedHour, pickedMinute)),
            )
        }
        onDismiss()
    }

    // The permission result saves either way (1.x: the reminder is
    // saved regardless; only the alert promise depends on it).
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { performSave(ReminderAlertType.NOTIFICATION) }

    fun requestPermissionThenSaveNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ReminderPermissions.notificationsGranted(context)
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            performSave(ReminderAlertType.NOTIFICATION)
        }
    }

    fun onSaveClicked() {
        val triggerAt = computeTriggerAt()
        if (triggerAt <= System.currentTimeMillis()) {
            error = "Please choose a future date and time."
            return
        }
        error = null
        if (alertType == ReminderAlertType.PHONE_ALARM &&
            !ClockAlarmDates.isRepresentable(
                triggerAt, System.currentTimeMillis(), zone,
                pickedRepeatDaysIso(triggerAt),
            )
        ) {
            // Fix round (Codex P2): the Clock app would ring at the
            // next occurrence of this time, not on the picked date —
            // never save a phone-alarm reminder that lies about its
            // day. The dialog shows the same warning above the fold.
            error = "A Clock alarm can't ring on that date — it would ring at " +
                "the next occurrence of the time instead. Choose Notification " +
                "for that date, or pick the nearer date for a Clock alarm."
            return
        }
        if (alertType == ReminderAlertType.PHONE_ALARM) {
            val intent = PhoneAlarmIntents.buildSetAlarmIntent(
                noteTitle, triggerAt, zone,
                repeatDaysIso = pickedRepeatDaysIso(triggerAt),
                pickedTime = LocalTime.of(pickedHour, pickedMinute),
            )
            if (PhoneAlarmIntents.canHandle(context, intent)) {
                performSave(ReminderAlertType.PHONE_ALARM)
            } else {
                // Brief rule: no Clock app → say so plainly and keep
                // the reminder as a notification reminder.
                Toast.makeText(
                    context,
                    "No alarm-clock app found — saved as a notification reminder instead.",
                    Toast.LENGTH_LONG,
                ).show()
                requestPermissionThenSaveNotification()
            }
        } else {
            requestPermissionThenSaveNotification()
        }
    }

    val notificationsGranted = ReminderPermissions.notificationsGranted(context)
    val exactAllowed = ReminderPermissions.exactAlarmsAllowed(context)
    val dateLabel = Instant.ofEpochMilli(
        datePickerState.selectedDateMillis ?: initialTrigger,
    ).atZone(ZoneOffset.UTC).toLocalDate()
        .format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault()))
    val timeLabel = LocalTime.of(pickedHour, pickedMinute)
        .format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))

    // Fix round (Codex P2): when "Clock alarm" is picked for a date
    // the Clock app cannot represent — it rings at the next
    // occurrence of the time (today if still ahead, else tomorrow),
    // as flagged by ClockAlarmDates — warn here in the dialog, and
    // block the phone-alarm save in onSaveClicked.
    val nowForClockCheck = System.currentTimeMillis()
    val pickedTriggerAt = computeTriggerAt()
    // PR #53: with a repeat picked, representability is about the
    // series' first ring landing on the picked date.
    val pickedRepeatDays = pickedRepeatDaysIso(pickedTriggerAt)
    val clockAlarmMisdated = alertType == ReminderAlertType.PHONE_ALARM &&
        pickedTriggerAt > nowForClockCheck &&
        !ClockAlarmDates.isRepresentable(
            pickedTriggerAt, nowForClockCheck, zone, pickedRepeatDays,
        )
    val clockAlarmNextLabel = if (clockAlarmMisdated) {
        Instant.ofEpochMilli(
            if (pickedRepeatDays != null) {
                ClockAlarmDates.nextOccurrenceMillis(
                    LocalTime.of(pickedHour, pickedMinute), nowForClockCheck,
                    zone, pickedRepeatDays,
                )
            } else {
                ClockAlarmDates.nextOccurrenceMillis(
                    LocalTime.of(pickedHour, pickedMinute), nowForClockCheck, zone,
                )
            },
        ).atZone(zone).format(
            DateTimeFormatter.ofPattern("EEE, d MMM 'at' h:mm a", Locale.getDefault()),
        )
    } else {
        null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Set Reminder" else "Edit Reminder") },
        text = {
            // v1.0.1 round 2: the content scrolls. Without a
            // scrollable ancestor the tall Clock-alarm variant
            // is clipped at the window's edge on small screens
            // and everything below the fold (tone controls,
            // vibrate, warnings) is unreachable — the dialog
            // itself never scrolls its text slot.
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    "For note: \"${noteTitle.ifBlank { ReminderNotificationText.UNTITLED }}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(NotaSpacing.md))
                Row {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f),
                    ) { Text(dateLabel) }
                    Spacer(Modifier.padding(horizontal = NotaSpacing.sm))
                    OutlinedButton(
                        onClick = {
                            timePickerState.hour = pickedHour
                            timePickerState.minute = pickedMinute
                            showTimePicker = true
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(timeLabel) }
                }
                Spacer(Modifier.height(NotaSpacing.md))
                Text("Alert style", style = MaterialTheme.typography.titleSmall)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .clickable { alertType = ReminderAlertType.NOTIFICATION },
                ) {
                    RadioButton(
                        selected = alertType == ReminderAlertType.NOTIFICATION,
                        onClick = { alertType = ReminderAlertType.NOTIFICATION },
                    )
                    Text("Notification")
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .clickable { alertType = ReminderAlertType.PHONE_ALARM },
                ) {
                    RadioButton(
                        selected = alertType == ReminderAlertType.PHONE_ALARM,
                        onClick = { alertType = ReminderAlertType.PHONE_ALARM },
                    )
                    Text("Clock alarm")
                }
                Spacer(Modifier.height(NotaSpacing.md))
                Text("Repeat", style = MaterialTheme.typography.titleSmall)
                Row {
                    FilterChip(
                        selected = repeatChoice == RepeatChoice.NONE,
                        onClick = { selectRepeatChoice(RepeatChoice.NONE) },
                        label = { Text("None") },
                    )
                    Spacer(Modifier.padding(horizontal = NotaSpacing.sm))
                    FilterChip(
                        selected = repeatChoice == RepeatChoice.DAILY,
                        onClick = { selectRepeatChoice(RepeatChoice.DAILY) },
                        label = { Text("Daily") },
                    )
                    Spacer(Modifier.padding(horizontal = NotaSpacing.sm))
                    FilterChip(
                        selected = repeatChoice == RepeatChoice.WEEKLY,
                        onClick = { selectRepeatChoice(RepeatChoice.WEEKLY) },
                        label = { Text("Weekly") },
                    )
                    Spacer(Modifier.padding(horizontal = NotaSpacing.sm))
                    FilterChip(
                        selected = repeatChoice == RepeatChoice.CUSTOM,
                        onClick = { selectRepeatChoice(RepeatChoice.CUSTOM) },
                        label = { Text("Custom") },
                    )
                }
                if (repeatChoice == RepeatChoice.CUSTOM) {
                    val weekDays = listOf(
                        DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                        DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY,
                        DayOfWeek.SUNDAY,
                    )
                    Row {
                        weekDays.take(4).forEach { day ->
                            FilterChip(
                                selected = day.value in customDays,
                                onClick = {
                                    customDays = if (day.value in customDays) {
                                        customDays - day.value
                                    } else {
                                        customDays + day.value
                                    }
                                },
                                label = {
                                    Text(
                                        day.getDisplayName(
                                            TextStyle.SHORT, Locale.US,
                                        ),
                                    )
                                },
                            )
                            Spacer(Modifier.padding(horizontal = NotaSpacing.sm))
                        }
                    }
                    Row {
                        weekDays.drop(4).forEach { day ->
                            FilterChip(
                                selected = day.value in customDays,
                                onClick = {
                                    customDays = if (day.value in customDays) {
                                        customDays - day.value
                                    } else {
                                        customDays + day.value
                                    }
                                },
                                label = {
                                    Text(
                                        day.getDisplayName(
                                            TextStyle.SHORT, Locale.US,
                                        ),
                                    )
                                },
                            )
                            Spacer(Modifier.padding(horizontal = NotaSpacing.sm))
                        }
                    }
                    if (customDays.isEmpty()) {
                        Text(
                            "Pick at least one day — with none chosen, " +
                                "this saves as no repeat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (alertType == ReminderAlertType.PHONE_ALARM) {
                    Spacer(Modifier.height(NotaSpacing.sm))
                    Text(
                        "Your Clock app will open so you can confirm the alarm. " +
                            "Ringing, snooze and dismiss are handled there — " +
                            "Nota can't change or cancel alarms once they're in your Clock app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(NotaSpacing.md))
                    Text("Alarm sound", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (toneMode == AlarmToneMode.SYSTEM) {
                            "System default"
                        } else {
                            toneName ?: "Custom tone"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row {
                        TextButton(
                            onClick = {
                                val pickerIntent =
                                    Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                        putExtra(
                                            RingtoneManager.EXTRA_RINGTONE_TYPE,
                                            RingtoneManager.TYPE_ALARM,
                                        )
                                        putExtra(
                                            RingtoneManager.EXTRA_RINGTONE_TITLE,
                                            "Choose alarm sound",
                                        )
                                        putExtra(
                                            RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT,
                                            false,
                                        )
                                        putExtra(
                                            RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT,
                                            true,
                                        )
                                        val current = toneUri
                                        if (toneMode == AlarmToneMode.SYSTEM_PICKER &&
                                            current != null
                                        ) {
                                            putExtra(
                                                RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                                                Uri.parse(current),
                                            )
                                        }
                                    }
                                // v1.0.1: stage the draft BEFORE
                                // the detour, then launch through
                                // the activity-level slot — an App
                                // Lock re-lock in the picker must
                                // not be able to take the edit or
                                // the pick with it.
                                stageDraft()
                                if (!ReminderTonePickStore.launchRingtonePicker(
                                        noteId, pickerIntent,
                                    )
                                ) {
                                    retireDraft()
                                }
                            },
                        ) { Text("Choose tone…") }
                        TextButton(
                            onClick = {
                                stageDraft()
                                if (!ReminderTonePickStore.launchCustomFilePicker(noteId)) {
                                    retireDraft()
                                }
                            },
                        ) { Text("Custom file…") }
                    }
                    if (toneMode != AlarmToneMode.SYSTEM) {
                        Row {
                            TextButton(
                                onClick = {
                                    stopTonePreview()
                                    toneMode = AlarmToneMode.SYSTEM
                                    toneUri = null
                                    toneName = null
                                    toneNotice = null
                                },
                            ) { Text("System default") }
                            TextButton(onClick = { toggleTonePreview() }) {
                                Text(if (previewPlaying) "Stop" else "Preview")
                            }
                        }
                    }
                    if (toneNotice != null) {
                        Text(
                            toneNotice!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Vibrate", modifier = Modifier.weight(1f))
                        Switch(
                            checked = toneVibrate,
                            onCheckedChange = { toneVibrate = it },
                        )
                    }
                    if (existing?.alertType == ReminderAlertType.PHONE_ALARM) {
                        Spacer(Modifier.height(NotaSpacing.sm))
                        Surface(color = MaterialTheme.colorScheme.tertiaryContainer) {
                            Text(
                                "This note already has an alarm in your Clock app. " +
                                    "Changing the time here creates a new one; the old " +
                                    "alarm stays in the Clock app until you remove it there.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(NotaSpacing.sm),
                            )
                        }
                    }
                    if (clockAlarmMisdated && clockAlarmNextLabel != null) {
                        Spacer(Modifier.height(NotaSpacing.sm))
                        Surface(color = MaterialTheme.colorScheme.tertiaryContainer) {
                            Text(
                                "A Clock alarm rings at the next occurrence of " +
                                    "the time — $clockAlarmNextLabel — not on the " +
                                    "date you picked. Save as a Notification for " +
                                    "that date, or pick the nearer date above " +
                                    "for a Clock alarm.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(NotaSpacing.sm),
                            )
                        }
                    }
                }
                if (alertType == ReminderAlertType.NOTIFICATION && !notificationsGranted) {
                    Spacer(Modifier.height(NotaSpacing.sm))
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer) {
                        Text(
                            "Notifications are currently blocked by system settings. " +
                                "The reminder will be saved in Nota, but alerts will not fire.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(NotaSpacing.sm),
                        )
                    }
                }
                if (alertType == ReminderAlertType.NOTIFICATION && !exactAllowed) {
                    Spacer(Modifier.height(NotaSpacing.sm))
                    Text(
                        "Exact alarms are off for Nota, so this reminder may " +
                            "arrive a few minutes late.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = {
                            // v1.0.1: the Settings trip is an
                            // external detour too — stage the
                            // draft so a re-lock on the way back
                            // reopens this dialog intact. The
                            // trip has no result to consume, so
                            // the draft stays outstanding and is
                            // refreshed as edits continue (see
                            // stageDraft / the refresh effect).
                            stageDraft()
                            val opened = runCatching {
                                context.startActivity(
                                    ReminderPermissions.exactAlarmSettingsIntent(context),
                                )
                            }.isSuccess
                            if (!opened) retireDraft()
                        },
                    ) { Text("Allow exact alarms") }
                }
                if (error != null) {
                    Spacer(Modifier.height(NotaSpacing.sm))
                    Text(
                        error!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSaveClicked() }) { Text("Save Reminder") }
        },
        dismissButton = {
            Row {
                if (existing != null && onRemove != null) {
                    TextButton(
                        onClick = { onRemove(); onDismiss() },
                    ) {
                        Text(
                            "Delete Reminder",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = datePickerState, showModeToggle = false)
        }
    }
    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickedHour = timePickerState.hour
                        pickedMinute = timePickerState.minute
                        showTimePicker = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = timePickerState) },
        )
    }
}
