package app.nota.feature.lock

import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import app.nota.ui.theme.NotaTheme
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/**
 * Regression test for the dark-mode lock screen bug (fixed in
 * 0.38.1): the wordmark ("Nota") and the title ("Nota is locked")
 * pass no colour of their own, so they render in whatever
 * LocalContentColor their ancestors provide. LockScreen used to be
 * composed bare under NotaTheme — no Surface ancestor — and
 * MaterialTheme does not provide LocalContentColor, so both texts
 * fell back to its default, Color.Black. On the light Paper
 * background that merely looks like ink; on the dark background
 * (#101613) it is 1.15:1 and on the OLED background (#000000) it is
 * the same colour — both texts vanished in dark mode while the
 * logo, the subtitle and everything inside the credential Card
 * (itself a Surface) stayed visible.
 *
 * The fix wraps LockScreen's root in a Surface, which provides
 * LocalContentColor = onBackground. These tests compose the REAL
 * LockScreen (over the app's own Koin graph, exactly as the
 * Settings UI tests compose the real settings screens) and assert
 * on the RENDERED PIXELS of the two texts: in the dark and OLED
 * schemes their glyphs must be bright ink, and in the light scheme
 * (the control — behaviour there must not change) dark ink.
 * Semantics alone cannot see a colour, which is why this bug
 * survived a semantics-only test suite.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LockScreenUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun awaitTrue(description: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < deadline) {
            ShadowLooper.idleMainLooper()
            if (runCatching { condition() }.getOrDefault(false)) return
            Thread.sleep(50)
        }
        fail("Timed out waiting for: $description")
    }

    private fun exists(text: String): Boolean =
        composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    /** Red channel of every pixel in the rendered image of the
     *  node carrying exactly [text]. */
    private fun redChannelOf(text: String): IntArray {
        val bitmap = composeRule.onNodeWithText(text).captureToImage().asAndroidBitmap()
        assertTrue("captured bitmap for \"$text\" must not be empty",
            bitmap.width > 0 && bitmap.height > 0)
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return IntArray(pixels.size) { (pixels[it] shr 16) and 0xFF }
    }

    /**
     * The two default-coloured texts must render in a BRIGHT ink:
     * their glyphs reach the scheme's onBackground (NightInk
     * #E3EAE0, red 0xE3). Before the fix the brightest pixel in
     * either node was the background itself (dark #101613, red
     * 0x10; OLED #000000, red 0x00) because the glyphs were black.
     */
    private fun assertWordmarkAndTitleAreBright(scheme: String) {
        awaitTrue("lock screen composed") { exists("Nota is locked") }
        composeRule.waitForIdle()
        val wordmarkMax = redChannelOf("Nota").max()
        val titleMax = redChannelOf("Nota is locked").max()
        assertTrue(
            "$scheme: wordmark \"Nota\" must render in bright ink " +
                "(brightest red channel was $wordmarkMax, expected > 128)",
            wordmarkMax > 128,
        )
        assertTrue(
            "$scheme: title \"Nota is locked\" must render in bright ink " +
                "(brightest red channel was $titleMax, expected > 128)",
            titleMax > 128,
        )
    }

    @Test
    fun lockScreen_darkTheme_wordmarkAndTitleVisible() {
        composeRule.setContent {
            NotaTheme(darkTheme = true) {
                LockScreen()
            }
        }
        assertWordmarkAndTitleAreBright("dark theme")
    }

    @Test
    fun lockScreen_oledTheme_wordmarkAndTitleVisible() {
        composeRule.setContent {
            NotaTheme(darkTheme = true, oledBlack = true) {
                LockScreen()
            }
        }
        assertWordmarkAndTitleAreBright("OLED theme")
    }

    @Test
    fun lockScreen_lightTheme_wordmarkAndTitleStillDarkInk() {
        // Control: light mode was never broken (black fallthrough
        // looked like the intended ink) and must not change — the
        // glyphs stay DARK (Ink #1B211D, red 0x1B) on Paper.
        composeRule.setContent {
            NotaTheme(darkTheme = false) {
                LockScreen()
            }
        }
        awaitTrue("lock screen composed") { exists("Nota is locked") }
        composeRule.waitForIdle()
        val wordmarkMin = redChannelOf("Nota").min()
        val titleMin = redChannelOf("Nota is locked").min()
        assertTrue(
            "light theme: wordmark \"Nota\" must render in dark ink " +
                "(darkest red channel was $wordmarkMin, expected < 128)",
            wordmarkMin < 128,
        )
        assertTrue(
            "light theme: title \"Nota is locked\" must render in dark ink " +
                "(darkest red channel was $titleMin, expected < 128)",
            titleMin < 128,
        )
    }
}
