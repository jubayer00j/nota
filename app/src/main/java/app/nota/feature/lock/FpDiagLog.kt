package app.nota.feature.lock

import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * DIAGNOSTIC BUILD ONLY — branch diag/fingerprint-instrumentation,
 * throwaway, NEVER merged. An in-memory, timestamped event log for
 * the current biometric prompt attempt, rendered under the
 * Fingerprint row in Settings → Security (see SecuritySection) and
 * mirrored to logcat under tag [TAG].
 *
 * Why: on the J7 Prime (API 27) fingerprint ENROLMENT starts a
 * framework session that never answers a sensor touch, and the
 * production error mapping merges framework error 5/10 and the
 * app's own dialog cancel into one bare "Cancelled" string — the
 * raw evidence that separates those cases is thrown away. This
 * holder keeps it: every callback event with its raw code, every
 * authenticate() outcome, and every cancellation WITH a stack
 * snippet naming its caller. Process-level state, so the log
 * survives the prompt dialog closing and Settings recomposing.
 */
object FpDiagLog {
    const val TAG = "NOTA-FPDIAG"

    private val _lines = MutableStateFlow<List<String>>(emptyList())
    val lines: StateFlow<List<String>> = _lines.asStateFlow()

    @Volatile
    private var attemptStartMs: Long = 0L

    /** Starts a fresh attempt log (also resets the timestamp base). */
    @Synchronized
    fun beginAttempt(source: String) {
        attemptStartMs = SystemClock.elapsedRealtime()
        _lines.value = emptyList()
        log("attempt start: $source")
    }

    @Synchronized
    fun log(event: String) {
        val rel = if (attemptStartMs == 0L) {
            0L
        } else {
            SystemClock.elapsedRealtime() - attemptStartMs
        }
        val line = "+${rel}ms $event"
        Log.d(TAG, line)
        _lines.value = (_lines.value + line).takeLast(200)
    }

    /**
     * First ~6 frames of a fresh stack trace, compacted onto one
     * line — names WHO invoked the logged action. In this minified
     * build the app frames are obfuscated; retrace them with the
     * release-mapping artifact of this exact build.
     */
    fun stackSnippet(): String {
        val frames = Throwable().stackTrace
            .dropWhile { it.className.startsWith("app.nota.feature.lock.FpDiagLog") }
            .take(6)
        return frames.joinToString(" <- ") {
            "${it.className.substringAfterLast('.')}.${it.methodName}:${it.lineNumber}"
        }
    }
}
