package app.nota.feature.reminders

import android.Manifest
import android.media.RingtoneManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.nota.data.db.ReminderEntity
import app.nota.data.reminders.AlarmToneMode
import app.nota.data.reminders.PendingReminderRecord
import app.nota.data.reminders.ReminderAlertType
import app.nota.data.reminders.ReminderRepeat
import app.nota.data.reminders.ReminderRepository
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Phase 5.1: the Reminders screen's section split (1.x's reminders
 * view): pending + past → Overdue, pending + future → Upcoming,
 * spent → Completed/Dismissed; each sorted by time ascending.
 *
 * PR #53: the class also carries the reminder dialog's repeat pins —
 * it is the closest registered seam for the dialog (the dialog has
 * no test class of its own and CI enumerates classes), so it runs
 * under Robolectric like the repository tests.
 *
 * v1.0.1: the dialog's detour-survival pins live here too — a
 * restored draft seeds every field, a tone pick delivered through
 * ReminderTonePickStore is applied while composed, and tapping
 * "Choose tone…" stages the draft BEFORE the picker launches.
 *
 * v1.0.1 round 2 (device follow-up): the pins the first round
 * missed — a pick delivered while the app is LOCKED (the result
 * returning into the re-lock, composition still alive awaiting
 * teardown) must NOT be consumed and must NOT retire the staged
 * draft; the restored dialog after the unlock applies that
 * retained pick; and at a J7-sized viewport the dialog's content
 * scrolls, so the tone controls below the fold can be reached
 * and tapped.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RemindersSectionTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val now = 1_800_000_000_000L

    private fun row(
        id: String,
        triggerAt: Long,
        enabled: Boolean = true,
        alertType: String = ReminderAlertType.NOTIFICATION,
    ) = ReminderRepository.ReminderRow(
        reminder = ReminderEntity(
            id = id,
            noteId = "note-$id",
            triggerAt = triggerAt,
            repeatRule = null,
            enabled = enabled,
            createdAt = now - 10_000,
            alertType = alertType,
        ),
        noteTitle = "Note $id",
        noteLocked = false,
    )

    @Test
    fun splitsIntoOverdueUpcomingAndPast() {
        val state = RemindersViewModel.section(
            listOf(
                row("future", now + 60_000),
                row("past-due", now - 60_000),
                row("spent", now + 120_000, enabled = false),
                row("spent-overdue-time", now - 120_000, enabled = false),
            ),
            nowMillis = now,
        )
        assertEquals(listOf("past-due"), state.overdue.map { it.reminder.id })
        assertEquals(listOf("future"), state.upcoming.map { it.reminder.id })
        assertEquals(
            listOf("spent-overdue-time", "spent"),
            state.past.map { it.reminder.id },
        )
    }

    @Test
    fun sectionsAreSortedByTimeAscending() {
        val state = RemindersViewModel.section(
            listOf(
                row("c", now + 3_000),
                row("a", now + 1_000),
                row("b", now + 2_000),
            ),
            nowMillis = now,
        )
        assertEquals(listOf("a", "b", "c"), state.upcoming.map { it.reminder.id })
    }

    @Test
    fun emptyRowsMeanEmptyState() {
        val state = RemindersViewModel.section(emptyList(), nowMillis = now)
        assertTrue(state.isEmpty)
    }

    @Test
    fun phoneAlarmRowsAreListedLikeAnyOther() {
        val state = RemindersViewModel.section(
            listOf(row("alarm", now + 60_000, alertType = ReminderAlertType.PHONE_ALARM)),
            nowMillis = now,
        )
        assertEquals(listOf("alarm"), state.upcoming.map { it.reminder.id })
    }

    // --- PR #53: the dialog's Repeat row ---------------------------

    @Test
    fun dialogDailyChipSavesTheDailyRule() {
        // Granted up front so Save goes straight to performSave
        // instead of the permission launcher.
        Shadows.shadowOf(RuntimeEnvironment.getApplication())
            .grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        var savedRule: String? = "unset"
        composeRule.setContent {
            ReminderDialog(
                noteTitle = "Dentist",
                existing = null,
                onDismiss = {},
                onSave = { _, _, _, repeatRule -> savedRule = repeatRule },
                onRemove = null,
            )
        }
        composeRule.onNodeWithText("Daily").performClick()
        composeRule.onNodeWithText("Save Reminder").performClick()
        // Round 4: the dialog hands over the Daily series WITH
        // the picked local time as its @HH:MM suffix, so the
        // repository can keep the picked intent verbatim (before
        // round 4 this was the bare "DAILY").
        val series = ReminderRepeat.parseSeries(savedRule)
        assertEquals(ReminderRepeat.Rule.Daily, series?.rule)
        assertNotNull(series?.time)
    }

    @Test
    fun dialogEditingAWeeklyReminderPreSelectsWeekly() {
        val existing = ReminderEntity(
            id = "r-weekly",
            noteId = "note-1",
            triggerAt = System.currentTimeMillis() + 3_600_000L,
            repeatRule = "WEEKLY",
            enabled = true,
            createdAt = 1L,
            alertType = ReminderAlertType.NOTIFICATION,
        )
        composeRule.setContent {
            ReminderDialog(
                noteTitle = "Dentist",
                existing = existing,
                onDismiss = {},
                onSave = { _, _, _, _ -> },
                onRemove = {},
            )
        }
        composeRule.onNodeWithText("Weekly").assertIsSelected()
    }

    // --- v1.0.1: detour survival -----------------------------------

    private fun phoneAlarmEntity() = ReminderEntity(
        id = "r-alarm",
        noteId = "note-1",
        triggerAt = System.currentTimeMillis() + 3_600_000L,
        repeatRule = null,
        enabled = true,
        createdAt = 1L,
        alertType = ReminderAlertType.PHONE_ALARM,
    )

    @Test
    fun dialogRestoredDraftSeedsEveryField() {
        val date = LocalDate.of(2027, 1, 15)
        val draft = PendingReminderRecord(
            id = "draft-1",
            accountId = "guest",
            noteId = "note-1",
            alertType = ReminderAlertType.PHONE_ALARM,
            dateMillis = date.atStartOfDay(ZoneOffset.UTC)
                .toInstant().toEpochMilli(),
            hour = 7,
            minute = 30,
            repeatChoice = "WEEKLY",
            toneMode = AlarmToneMode.SYSTEM,
            stagedAtMillis = 1L,
        )
        composeRule.setContent {
            ReminderDialog(
                noteTitle = "Dentist",
                existing = null,
                onDismiss = {},
                onSave = { _, _, _, _ -> },
                onRemove = null,
                noteId = "note-1",
                accountId = "guest",
                restoredDraft = draft,
            )
        }
        // The draft's repeat choice is pre-selected…
        composeRule.onNodeWithText("Weekly").assertIsSelected()
        // …the draft's alert style brings the tone section up…
        composeRule.onNodeWithText("Alarm sound").assertExists()
        // …and the date + time buttons carry the draft's picks.
        val expectedTime = LocalTime.of(7, 30).format(
            DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()),
        )
        composeRule.onNodeWithText(expectedTime).assertExists()
        val expectedDate = date.format(
            DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault()),
        )
        composeRule.onNodeWithText(expectedDate).assertExists()
    }

    @Test
    fun dialogAppliesTonePickDeliveredWhileComposed() {
        ReminderTonePickStore.takeOutcome()
        composeRule.setContent {
            ReminderDialog(
                noteTitle = "Dentist",
                existing = phoneAlarmEntity(),
                onDismiss = {},
                onSave = { _, _, _, _ -> },
                onRemove = null,
                noteId = "note-1",
                accountId = "guest",
            )
        }
        composeRule.onNodeWithText("System default").assertExists()
        // The activity-level handler delivers the pick into the
        // slot; the composed dialog must apply it.
        ReminderTonePickStore.deliver(
            ReminderTonePickStore.Outcome.RingtonePicked(
                noteId = "note-1",
                deliveredAtMillis = System.currentTimeMillis(),
                uri = "content://media/internal/audio/media/7",
                displayName = "Sunrise Bell",
            ),
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sunrise Bell").assertExists()
        // The outcome was consumed exactly once.
        assertNull(ReminderTonePickStore.takeOutcome())
    }

    // Robolectric's default window (470dp tall) clips this
    // dialog: the tone buttons land below the window's edge,
    // where an injected click goes nowhere (the content has no
    // scrollable ancestor to rescue it). A device-height window
    // — the J7's screen is far taller — shows the whole dialog.
    @Config(qualifiers = "h1024dp")
    @Test
    fun dialogStagesDraftBeforeLaunchingTheTonePicker() {
        var launchedIntent: android.content.Intent? = null
        var staged: PendingReminderRecord? = null
        ReminderTonePickStore.ringtoneLauncher = { launchedIntent = it }
        try {
            composeRule.setContent {
                ReminderDialog(
                    noteTitle = "Dentist",
                    existing = phoneAlarmEntity(),
                    onDismiss = {},
                    onSave = { _, _, _, _ -> },
                    onRemove = null,
                    noteId = "note-7",
                    accountId = "guest",
                    onStageDraft = { staged = it },
                )
            }
            composeRule.onNodeWithText("Daily").performClick()
            composeRule.onNodeWithText("Choose tone…").performClick()

            assertNotNull(launchedIntent)
            assertEquals(
                RingtoneManager.ACTION_RINGTONE_PICKER,
                launchedIntent?.action,
            )
            // The draft was staged BEFORE the launch, carrying the
            // dialog's live values (the Daily chip tap included).
            assertNotNull(staged)
            assertEquals("note-7", staged?.noteId)
            assertEquals("guest", staged?.accountId)
            assertEquals(ReminderAlertType.PHONE_ALARM, staged?.alertType)
            assertEquals("DAILY", staged?.repeatChoice)
        } finally {
            ReminderTonePickStore.ringtoneLauncher = null
        }
    }

    // --- v1.0.1 round 2: the device failures -----------------------

    /**
     * The J7 failure, modelled at the dialog seam: the tone
     * picker's result is dispatched while the pre-lock
     * composition is still alive (the lock flag is already set,
     * the teardown frame has not run). The composed dialog must
     * NOT consume the pick and must NOT retire the staged draft
     * — both belong to the post-unlock restored dialog. Round 1
     * had no lock seam at all, so its "applies while composed"
     * pin modelled only the no-lock fast path and this loss was
     * invisible.
     */
    @Test
    fun dialogDoesNotConsumePickOrClearDraftWhileAppLocked() {
        ReminderTonePickStore.takeOutcome()
        var clearCalls = 0
        composeRule.setContent {
            ReminderDialog(
                noteTitle = "Dentist",
                existing = phoneAlarmEntity(),
                onDismiss = {},
                onSave = { _, _, _, _ -> },
                onRemove = null,
                noteId = "note-1",
                accountId = "guest",
                onClearDraft = { clearCalls++ },
                isAppLocked = { true },
            )
        }
        ReminderTonePickStore.deliver(
            ReminderTonePickStore.Outcome.RingtonePicked(
                noteId = "note-1",
                deliveredAtMillis = System.currentTimeMillis(),
                uri = "content://media/internal/audio/media/7",
                displayName = "Sunrise Bell",
            ),
        )
        composeRule.waitForIdle()
        // The pick was not applied to the (dying) dialog…
        composeRule.onNodeWithText("Sunrise Bell").assertDoesNotExist()
        // …the staged draft was not retired…
        assertEquals(0, clearCalls)
        // …and the outcome is still in the slot for the restored
        // dialog to consume after the unlock.
        assertNotNull(ReminderTonePickStore.takeOutcome())
    }

    /**
     * The second half of the device sequence: after the unlock,
     * the editor reopens the dialog seeded from the staged draft,
     * and the pick that landed during the lock — delivered BEFORE
     * this dialog's session began — is applied (a restored draft
     * bypasses the fresh-session freshness guard by design).
     */
    @Test
    fun dialogRestoredAfterUnlockAppliesRetainedPick() {
        ReminderTonePickStore.takeOutcome()
        ReminderTonePickStore.deliver(
            ReminderTonePickStore.Outcome.RingtonePicked(
                noteId = "note-1",
                deliveredAtMillis = System.currentTimeMillis() - 60_000L,
                uri = "content://media/internal/audio/media/7",
                displayName = "Sunrise Bell",
            ),
        )
        val date = LocalDate.of(2027, 1, 15)
        val draft = PendingReminderRecord(
            id = "draft-locked",
            accountId = "guest",
            noteId = "note-1",
            alertType = ReminderAlertType.PHONE_ALARM,
            dateMillis = date.atStartOfDay(ZoneOffset.UTC)
                .toInstant().toEpochMilli(),
            hour = 22,
            minute = 58,
            repeatChoice = "NONE",
            toneMode = AlarmToneMode.SYSTEM,
            stagedAtMillis = System.currentTimeMillis() - 60_000L,
        )
        composeRule.setContent {
            ReminderDialog(
                noteTitle = "Dentist",
                existing = null,
                onDismiss = {},
                onSave = { _, _, _, _ -> },
                onRemove = null,
                noteId = "note-1",
                accountId = "guest",
                restoredDraft = draft,
                isAppLocked = { false },
            )
        }
        composeRule.waitForIdle()
        // The retained pick landed on the restored dialog.
        composeRule.onNodeWithText("Sunrise Bell").assertExists()
        // And it was consumed exactly once.
        assertNull(ReminderTonePickStore.takeOutcome())
    }

    /**
     * The second device symptom: on a J7-sized screen the tall
     * Clock-alarm dialog clipped below the fold — the content
     * had no scrollable ancestor (round 1's own gate evidence:
     * performScrollTo threw "no parent layout with a Scroll
     * SemanticsAction"), so the tone controls were unreachable.
     * Now the content scrolls: the tone row can be scrolled to
     * and tapped (staging the draft + launching the picker,
     * exactly as on a tall screen), the Vibrate row at the
     * bottom can be scrolled into view, and the dialog's own
     * buttons stay put.
     */
    @Config(qualifiers = "w360dp-h640dp")
    @Test
    fun dialogControlsReachableAndStageOnSmallScreen() {
        var launchedIntent: android.content.Intent? = null
        var staged: PendingReminderRecord? = null
        ReminderTonePickStore.ringtoneLauncher = { launchedIntent = it }
        try {
            composeRule.setContent {
                ReminderDialog(
                    noteTitle = "Dentist",
                    existing = phoneAlarmEntity(),
                    onDismiss = {},
                    onSave = { _, _, _, _ -> },
                    onRemove = null,
                    noteId = "note-7",
                    accountId = "guest",
                    onStageDraft = { staged = it },
                )
            }
            // The bottom of the content is reachable by scrolling.
            composeRule.onNodeWithText("Vibrate")
                .performScrollTo()
                .assertIsDisplayed()
            // The tone controls can be scrolled to and tapped —
            // and the tap stages + launches exactly as on a tall
            // screen.
            composeRule.onNodeWithText("Choose tone…")
                .performScrollTo()
                .performClick()
            assertNotNull(launchedIntent)
            assertEquals(
                RingtoneManager.ACTION_RINGTONE_PICKER,
                launchedIntent?.action,
            )
            assertNotNull(staged)
            assertEquals("note-7", staged?.noteId)
            // The dialog's buttons never scroll away.
            composeRule.onNodeWithText("Save Reminder").assertIsDisplayed()
            composeRule.onNodeWithText("Cancel").assertIsDisplayed()
        } finally {
            ReminderTonePickStore.ringtoneLauncher = null
        }
    }

    /**
     * Codex PR #73 round 2 (P2): a staged draft must not go
     * stale behind the live dialog. The exact-alarm Settings
     * trip stages a snapshot but has no result to consume — if
     * it returns without a re-lock, the dialog session
     * continues, and a later re-lock would restore whatever the
     * store holds. Modelled here with the tone detour's stage
     * and a swallowed launch (no outcome ever arrives): after
     * staging, a further edit must REFRESH the staged record.
     * On the pre-fix code the record still carried the
     * pre-edit values and this pin failed.
     */
    @Config(qualifiers = "h1024dp")
    @Test
    fun dialogRefreshesStagedDraftAsEditsContinue() {
        var staged: PendingReminderRecord? = null
        ReminderTonePickStore.ringtoneLauncher = { }
        try {
            composeRule.setContent {
                ReminderDialog(
                    noteTitle = "Dentist",
                    existing = phoneAlarmEntity(),
                    onDismiss = {},
                    onSave = { _, _, _, _ -> },
                    onRemove = null,
                    noteId = "note-7",
                    accountId = "guest",
                    onStageDraft = { staged = it },
                )
            }
            composeRule.onNodeWithText("Choose tone…").performClick()
            assertNotNull(staged)
            assertEquals("NONE", staged?.repeatChoice)
            // The session continues — the repeat changes, and
            // the outstanding draft follows it.
            composeRule.onNodeWithText("Daily").performClick()
            composeRule.waitForIdle()
            assertEquals("DAILY", staged?.repeatChoice)
        } finally {
            ReminderTonePickStore.ringtoneLauncher = null
        }
    }
}
