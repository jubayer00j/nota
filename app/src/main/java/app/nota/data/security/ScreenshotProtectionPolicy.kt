package app.nota.data.security

/**
 * The FLAG_SECURE decision — screenshot / screen-recording
 * protection (v0.38.0, Jubayer's request 2026-12-01).
 *
 * Before this feature, App Lock ALWAYS masked the window: with the
 * lock enabled, screenshots and screen recordings were blocked and
 * the Recents thumbnail was masked, with no user choice. The mask is
 * now the user's pick (Settings → Security & privacy → "Block
 * screenshots and screen recording", [AppLockSettings.blockScreenshots],
 * default OFF). These pure functions are the whole decision, kept
 * free of Android types so the matrix is unit-testable:
 *
 * - Protection OFF: the flag is never set, whatever the lock state —
 *   and the resumed-state decision below reads false, so
 *   MainActivity actively clears a flag set earlier in the session.
 * - Protection ON: EXACTLY the pre-feature behaviour — the flag is
 *   an App Lock condition and nothing more. It is set on the way
 *   out (onPause, the Recents-thumbnail moment) whenever App Lock
 *   is enabled, and while resumed it holds only while the app is
 *   locked, so an unlocked session can be captured freely.
 * - Protection ON with App Lock OFF: no flag. The preference is a
 *   standing choice that takes effect when App Lock is enabled; on
 *   its own it never masks an unlocked, lock-free session.
 */
object ScreenshotProtectionPolicy {

    /**
     * The onPause decision (the app is backgrounding; the system is
     * about to snapshot the Recents thumbnail).
     */
    fun secureOnPause(settings: AppLockSettings): Boolean =
        settings.isEnabled && settings.blockScreenshots

    /**
     * The while-resumed decision: the mask holds only while the app
     * is locked. MainActivity applies this on resume AND whenever
     * the lock/settings state changes mid-session, so turning the
     * protection off (or unlocking) unmasks the window immediately,
     * without waiting for the next pause/resume cycle.
     */
    fun secureWhileResumed(settings: AppLockSettings, isLocked: Boolean): Boolean =
        settings.isEnabled && settings.blockScreenshots && isLocked

    /**
     * The Settings gate: flipping the switch is an App Lock
     * mutation, so it requires App Lock verification exactly when
     * App Lock is enabled — the same rule SecuritySection's
     * requestAuthorized applies to every other App Lock change.
     * With App Lock off there is nothing to verify against and the
     * change applies at once. A cancelled or failed verification
     * never reaches the write, so the setting stays as it was.
     */
    fun changeRequiresVerification(settings: AppLockSettings): Boolean =
        settings.isEnabled
}
