package app.nota.data.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Screenshot / screen-recording protection (v0.38.0): the whole
 * FLAG_SECURE decision matrix of [ScreenshotProtectionPolicy] —
 * protection on/off × App Lock on/off × locked/unlocked — plus the
 * Settings gate rule and the default.
 *
 * The contract being pinned (Jubayer's request, 2026-12-01):
 * protection is OPT-IN. Off (the default) the window is never
 * masked, even with App Lock on; on, the behaviour is exactly the
 * pre-feature App Lock masking — and the preference alone, without
 * App Lock, never masks anything.
 */
class ScreenshotProtectionPolicyTest {

    private val lockOffProtectionOff = AppLockSettings(blockScreenshots = false)
    private val lockOffProtectionOn = AppLockSettings(blockScreenshots = true)
    private val lockOnProtectionOff = AppLockSettings(
        pin = AppLockCredential(salt = "salt", hash = "hash"),
        blockScreenshots = false,
    )
    private val lockOnProtectionOn = AppLockSettings(
        pin = AppLockCredential(salt = "salt", hash = "hash"),
        blockScreenshots = true,
    )

    @Test
    fun defaultSettings_protectionIsOff() {
        assertFalse(AppLockSettings().blockScreenshots)
    }

    // ---- secureOnPause (the Recents-thumbnail moment) --------------

    @Test
    fun secureOnPause_matrix() {
        // App Lock off: never masked, whatever the preference says.
        assertFalse(ScreenshotProtectionPolicy.secureOnPause(lockOffProtectionOff))
        assertFalse(ScreenshotProtectionPolicy.secureOnPause(lockOffProtectionOn))
        // App Lock on: masked only when the user opted in.
        assertFalse(ScreenshotProtectionPolicy.secureOnPause(lockOnProtectionOff))
        assertTrue(ScreenshotProtectionPolicy.secureOnPause(lockOnProtectionOn))
    }

    // ---- secureWhileResumed (locked × protection × App Lock) -------

    @Test
    fun secureWhileResumed_matrix() {
        val cases = listOf(
            // settings, isLocked, expected
            Triple(lockOffProtectionOff, false, false),
            Triple(lockOffProtectionOff, true, false),
            Triple(lockOffProtectionOn, false, false),
            Triple(lockOffProtectionOn, true, false),
            Triple(lockOnProtectionOff, false, false),
            Triple(lockOnProtectionOff, true, false),
            Triple(lockOnProtectionOn, false, false),
            Triple(lockOnProtectionOn, true, true),
        )
        cases.forEach { (settings, isLocked, expected) ->
            assertEquals(
                "secureWhileResumed(appLock=${settings.isEnabled}, " +
                    "protection=${settings.blockScreenshots}, locked=$isLocked)",
                expected,
                ScreenshotProtectionPolicy.secureWhileResumed(settings, isLocked),
            )
        }
    }

    // ---- The Settings gate ------------------------------------------

    @Test
    fun changeRequiresVerification_onlyWhenAppLockEnabled() {
        // Nothing to verify against while App Lock is off: the
        // change applies at once, whichever way it flips.
        assertFalse(ScreenshotProtectionPolicy.changeRequiresVerification(lockOffProtectionOff))
        assertFalse(ScreenshotProtectionPolicy.changeRequiresVerification(lockOffProtectionOn))
        // App Lock on: flipping the switch either way is a gated
        // App Lock mutation, like the fingerprint toggle.
        assertTrue(ScreenshotProtectionPolicy.changeRequiresVerification(lockOnProtectionOff))
        assertTrue(ScreenshotProtectionPolicy.changeRequiresVerification(lockOnProtectionOn))
    }
}
