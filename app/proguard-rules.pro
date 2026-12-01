# Nota project R8 rules (v1.0.0 release prep, SEC-01).
#
# Discipline: AGP defaults + library consumer rules do the work. A rule
# is added here ONLY where the codebase audit below evidences a need —
# no speculative keeps.
#
# Audit of main @ 42f4168e (2026-12-01), app/src/main/java:
# - No Class.forName / loadClass on app classes; the only reflective
#   calls are getMethod("isHardwareDetected"/"hasEnrolledFingerprints")
#   on the FRAMEWORK android.hardware.fingerprint.FingerprintManager
#   instance (BiometricUnlock.kt) — framework classes are never
#   obfuscated, so no keep is needed.
# - No Gson / Moshi / Jackson / kotlinx.serialization / Serializable /
#   Parcelize in app code. All JSON is hand-rolled org.json with string
#   literal keys (backup, Drive, AI, importing), which R8 cannot rename.
# - Room, WorkManager, Firebase, Compose, Coil and the rich-editor
#   library ship consumer rules; manifest components (Application,
#   activities, receivers, QS tiles, widget provider) are kept by the
#   AAPT-generated rules. DriveBackupWorker is kept by WorkManager's
#   consumer rules.
#
# One rule IS evidenced — by the first R8 build itself (PR #67 gate,
# run 46651771041 attempt 2, :app:minifyReleaseWithR8):
#   Missing class android.hardware.fingerprint.FingerprintManager
#   (+ $AuthenticationCallback, $CryptoObject), referenced from
#   app.nota.legacyfingerprint.LegacyFingerprint.
# Root cause: the :legacyfingerprint module compiles against API 36,
# where the FingerprintManager stubs still exist; the app module
# minifies against compileSdk 37, whose android.jar no longer carries
# them, so R8 reports them missing. The classes are framework classes,
# present at runtime on exactly the devices that run this code — the
# app only invokes the bridge below API 28 (see the module's header).
# The narrow fix is to silence the warning for that framework package
# only; nothing in it is app code, so nothing needs keeping.
-dontwarn android.hardware.fingerprint.**

# Any further rule needs the same standard: a release build or device
# smoke pass evidencing the breakage, noted here.
