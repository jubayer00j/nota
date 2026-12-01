# Nota

**Nota** — calm, local-first notes. A native Android app written in Kotlin + Jetpack Compose.

Nota is a brand-new, separate build standing alongside [Noma](https://github.com/jubayer00j/noma) (which remains untouched). It keeps Noma's product soul — no server ever sees your notes, Google Drive is only ever your own backup/sync archive, AI is opt-in with your own key — and rebuilds it natively: Material 3 / Material You, Room, and a real design system ("pine & paper").

> This repository is **public** — Nota is open source under the MIT licence (see `LICENSE`).

- **applicationId:** `app.nota.notes`
- **Min Android:** 8.0 (API 26) · **Target:** API 36
- **Version:** 1.0.0 — the first official release. See `CHANGELOG.md` for the full history.

## What it does

- Rich notes with folders, tags, pin/archive/trash, swipe actions and undo — tables, charts, images (pinch to resize), audio notes, checklists, backlinks and an outline, with per-note version history.
- App Lock (PIN, pattern, password, fingerprint) and per-note lock with the same encryption format as Noma 1.x — a real encrypted Noma backup restores into Nota.
- Local ZIP backup/restore (optionally encrypted), Google Drive backup and sync, and importers for Google Keep Takeout and Markdown/text files.
- Keyword + semantic search, and Ask Nota: grounded Q&A over your own notes with citations (bring your own AI key; locked notes are never embedded or surfaced).
- Reminders (including repeating), a Today surface, templates, smart folders, a home-screen widget, quick capture (share target, shortcuts, Quick Settings tiles) and voice dictation.
- Reading stats ("Your writing"), per-note export to HTML/Markdown/text, and light, dark, true-black OLED and Material You themes.

## Building and releasing

- The signed release build always comes from CI: signing keys are injected from GitHub Actions secrets, never stored in the repo. `app/google-services.json` is likewise never committed — CI materialises it from a secret.
- The release build type is R8-minified (`isMinifyEnabled = true`; resource shrinking is deliberately off for 1.0.0 — see `app/build.gradle.kts`).
- **Manual packaging:** run the "Package Release APK (manual)" workflow (workflow_dispatch) — it uploads the signed APK, the signed AAB and the R8 mapping file as artifacts.
- **Official release:** push a version tag (`v*`, e.g. `v1.0.0`) — the same workflow publishes a GitHub Release with the signed APK and AAB attached.
