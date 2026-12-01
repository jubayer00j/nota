package app.nota.data.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.nota.data.security.AppLockCredential
import app.nota.data.security.AppLockMethod
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Screenshot / screen-recording protection (v0.38.0): the
 * persistence half of the feature. The choice lives in the App Lock
 * settings store (read back through the production
 * [appLockSettingsOrNull] mapping, like every other App Lock field)
 * and defaults OFF — an install that has never seen the key must
 * read as "no restriction", which is the whole point of the change.
 *
 * A scratch store per test, the PreferencesCorruptionAppLockTest
 * pattern: the app store is a process-wide singleton shared across
 * suites, so driving it directly would not be hermetic.
 */
@RunWith(RobolectricTestRunner::class)
class PreferencesScreenshotProtectionTest {

    private fun scratchRepository(): PreferencesRepository {
        val dir = Files.createTempDirectory("nota-screenshot-prefs").toFile()
        val file = File(dir, "nota_preferences.preferences_pb")
        val store = PreferenceDataStoreFactory.create(produceFile = { file })
        return PreferencesRepository(store)
    }

    @Test
    fun neverWritten_readsAsProtectionOff() = runBlocking {
        val repository = scratchRepository()
        val settings = repository.appLockSettings.first()
        assertNotNull(settings)
        assertFalse(settings!!.blockScreenshots)
    }

    @Test
    fun writtenChoice_roundTrips() = runBlocking {
        val repository = scratchRepository()

        repository.setAppLockBlockScreenshots(true)
        assertTrue(repository.appLockSettings.first()!!.blockScreenshots)

        repository.setAppLockBlockScreenshots(false)
        assertFalse(repository.appLockSettings.first()!!.blockScreenshots)
    }

    @Test
    fun choiceCoexistsWithCredentials_andSurvivesAppLockTeardown() = runBlocking {
        val dir = Files.createTempDirectory("nota-screenshot-prefs2").toFile()
        val file = File(dir, "nota_preferences.preferences_pb")
        val store = PreferenceDataStoreFactory.create(produceFile = { file })
        val repository = PreferencesRepository(store)

        // A credential (App Lock on) plus the protection choice:
        // both halves of the settings object read back together.
        writeAppLockCredential(
            store,
            AppLockMethod.PIN,
            AppLockCredential(salt = "salt", hash = "hash"),
        )
        repository.setAppLockBlockScreenshots(true)
        val locked = repository.appLockSettings.first()!!
        assertTrue(locked.isEnabled)
        assertTrue(locked.blockScreenshots)

        // Turning App Lock off (clearAppLock) drops the credential
        // material but NOT the standing screenshot choice — the
        // lock-timeout precedent: the preference is the user's to
        // keep, ready for when the lock comes back.
        repository.clearAppLock()
        val cleared = repository.appLockSettings.first()!!
        assertFalse(cleared.isEnabled)
        assertTrue(cleared.blockScreenshots)
        assertEquals(false, cleared.biometricEnabled)
    }
}
