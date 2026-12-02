# Changelog

All notable changes to Nota, grouped by release. Dates are when each
version landed on the main branch.

## 1.0.1 — 2026-12-02

- Fix: setting a reminder no longer loses the in-progress reminder
  when App Lock re-locks the app while the alarm-tone picker (or
  another system screen) is open. After unlocking, Nota returns to
  the note with the reminder editor restored — date, time, repeat,
  the picked tone and every other value intact — and the reminder
  saves with the chosen tone.
- Fix: the reminder editor's content now scrolls, so on small
  screens every control — including the alarm-sound picker near
  the bottom — is reachable instead of clipped off-screen.

## 1.0.0 — 2026-12-01

First official release. Everything from the 0.x development line below,
in a minified (R8) release build, published as signed APK + AAB.

## 0.37.0 — 2026-11-28

- "Your writing" reading stats: totals, writing days and streaks.
- Fix: very large notes no longer break creating, renaming or pinning
  other notes (relink gap).
- Importer fixes: a note whose heading is one huge line is no longer
  wrongly refused as too large, and import reports no longer count
  images from notes that were trimmed away.

## 0.36.0 — 2026-11-27

- Importers: bring your notes in from a Google Keep Takeout or from
  Markdown/text files and ZIPs.

## 0.35.0 — 2026-11-24

- Hardening: backup ZIP quotas, stricter workflow permissions, and a
  faster, more reliable CI pipeline.

## 0.34.0 — 2026-11-17

- Security hardening from an external audit: safer share intake,
  backup path checks, and lock-session cleanup.

## 0.33.0 — 2026-11-17

- Performance chapter 2: the app stays fast with very large libraries
  (2,000-note stress fixture) — cheaper autosave, static read mode,
  and gated search/semantic refreshes.

## 0.32.0 — 2026-11-12

- Repeating reminders.

## 0.31.0 — 2026-11-12

- Fixes: restoring an encrypted backup adopts the existing key
  correctly; optional confirmation for swipe actions.

## 0.30.0 — 2026-11-12

- Audio notes: record and play voice recordings inside a note.

## 0.29.0 — 2026-11-11

- Convert-to-block: turn a block into a quote, code block, task or
  paragraph from the "Turn into" menu.

## 0.28.0 — 2026-11-11

- Search leftovers: Bengali text probes and per-chunk freshness for
  semantic results.

## 0.27.0 — 2026-11-11

- Search quality pass: relevance ranking, match snippets, and blended
  keyword + semantic results.

## 0.26.0 — 2026-11-11

- Ask Nota "Aurora" redesign, plus dark-mode cursor and status-bar
  fixes.

## 0.25.0 — 2026-11-11

- Performance pass: lighter notes list, link suggestions and a
  bundled baseline profile for faster startup.

## 0.24.0 — 2026-11-10

- Extras bundle: reminder tone picker and vibration, theme choice,
  dictation language.

## 0.23.0 — 2026-11-10

- Writing typography settings and per-note version history.
- New launcher icon, rebuilt from the approved artwork.

## 0.22.0 — 2026-11-10

- Editor refinement: automatic links and a caret-anchored [[ ]] link
  popup.

## 0.21.0 — 2026-11-10

- Rich table cells and nested checklists.

## 0.20.0 — 2026-11-10

- Charts polish: animation, tap-to-see values, gradients.

## 0.19.0 — 2026-11-10

- Create and edit charts in the editor.

## 0.18.0 — 2026-11-09

- Charts render in notes (all seven chart types).

## 0.17.0 — 2026-11-09

- Editor refinement #2: read-only read mode, paragraph ⇄ task
  conversion.

## 0.16.0 — 2026-11-09

- Export the open note as HTML, Markdown or plain text.

## 0.15.0 — 2026-11-08

- Beginner AI setup: guided provider setup with honest dead ends.

## 0.14.0 — 2026-11-08

- Editor refinement #1: full colour palette, real tables, calmer
  image blocks, honest link editing.

## 0.13.0 — 2026-11-08

- Settings rebuilt: seven categories with live summaries, plus four
  fixes.

## 0.12.0 — 2026-11-06

- Voice capture: dictate notes by voice (transcript only, no audio
  is stored).

## 0.11.0 — 2026-11-06

- Home-screen widget: today's note at a glance, with quick capture.

## 0.10.0 — 2026-11-06

- Quick capture: share into Nota, launcher shortcuts, a Quick
  Settings tile, and pinning a note to the home screen.

## 0.9.0 — 2026-11-06

- Reminders and notifications for notes.

## 0.8.0 — 2026-11-06

- Backlink graph: see how your notes link to each other.
- 0.8.1: note-lock gate prompts for fingerprint automatically.

## 0.7.0 — 2026-11-06

- Ask Nota: grounded questions and answers over your own notes, with
  citations — and an honest "I couldn't find that in your notes."
  when the answer is not there.

## 0.6.0 — 2026-11-06

- Semantic search: find notes by meaning, not just keywords. Locked
  notes are never embedded or surfaced.

## 0.5.0 — 2026-11-04

- Bring-your-own-key AI (optional): Summarize and Suggest tags in the
  editor, with your own provider key. Nothing is sent anywhere unless
  you set this up.

## 0.4.0 — 2026-11-02

- Accounts and Google Drive: sign in, per-account libraries, Drive
  backup and three-way sync with conflict copies (your Drive archive
  is the same one Noma uses).
- Swipe actions on the notes list; block drag rebuilt; pinch-to-resize
  images. (0.4.1–0.4.4 were gesture and drag-feel fixes.)

## 0.3.0 — 2026-11-01

- Local ZIP backup and restore, including encrypted backups
  (NOMAENC1 — a real encrypted Noma backup restores into Nota).
- 0.3.1–0.3.5 (2026-11-02): lock and editor device fixes — fingerprint
  enable and speed, the below-API-28 fingerprint prompt, tap-anywhere
  caret, lock setup and swipe-undo fidelity.

## 0.2.0 — 2026-11-01

- Notes core and the rich editor land; 0.2.1 folds in the first
  device-verdict fixes.

## 0.1.0 — 2026-11-01

- Foundations: the native Kotlin rebuild of Noma begins — project,
  design system ("pine & paper"), and the editor spike that proved
  the rich editor.
