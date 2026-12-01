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
# Therefore this file intentionally contains no -keep rules yet. If a
# future release build or device smoke pass evidences an R8 breakage,
# add the narrow rule for it here with the evidence noted.
