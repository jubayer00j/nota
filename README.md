<p align="center">
  <img src="docs/banner.svg" alt="Nota — Private, local-first notes built for Android" width="100%">
</p>

<p align="center">
  <a href="https://github.com/jubayer00j/nota/releases"><img src="https://img.shields.io/github/v/release/jubayer00j/nota?style=flat-square&color=17452F&label=release" alt="Latest release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licence-GPL--3.0-17452F?style=flat-square" alt="Licence: GPL-3.0"></a>
  <img src="https://img.shields.io/badge/Kotlin-2.4.21-17452F?style=flat-square&logo=kotlin&logoColor=FAF5EA" alt="Kotlin 2.4.21">
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-17452F?style=flat-square&logo=android&logoColor=FAF5EA" alt="Android 8.0+ (API 26)">
  <img src="https://img.shields.io/badge/tests-1%2C626%20passing-17452F?style=flat-square" alt="1,626 tests passing">
</p>

<p align="center">
  <code>app.nota.notes</code> · Android 8.0+ (API 26) · Version 1.0.1 · See <a href="CHANGELOG.md">CHANGELOG.md</a> for the full history
</p>

---

## Why Nota

Nota is a native Android notes app built on one simple rule: **your notes live on your device, and nowhere else by default.** There is no Nota server, no account you have to create, and nothing to phone home to. If you turn on backup or sync, it goes to *your own* Google Drive as *your own* archive — Nota never sees it.

> **All yours, right here.**

AI is there if you want it, and only then: semantic search and Ask Nota run on **your own API key** (bring your own key — Gemini or an OpenAI-compatible provider), and locked notes are never embedded, indexed or surfaced by them.

## Features

### Writing & organising

- Rich notes with tables, charts, images (pinch to resize), audio notes and checklists
- Folders, tags, pin / archive / trash, swipe actions and undo
- Backlinks between notes, plus a per-note outline
- Per-note version history
- Templates and smart folders

### Privacy & locks

- **App Lock** — PIN, pattern, password or fingerprint stands guard on a lock screen when you open the app
- **Per-note lock** — individual notes sealed with AES-256-GCM encryption, in the same format as Noma 1.x
- Optional screenshot and screen-recording protection, off by default and switchable in Settings

### Backup, sync & import

- Local ZIP backup and restore, optionally encrypted
- Google Drive backup and sync, using your own Drive archive
- Importers for Google Keep Takeout and Markdown / text files

### Search & Ask Nota

- Fast keyword search across your library
- Semantic search that finds notes by meaning, not just words (BYOK)
- **Ask Nota** — grounded question-answering over your own notes, with citations (BYOK; locked notes are never embedded or surfaced)

### Everyday extras

- Reminders, including repeating reminders, and a Today surface
- Home-screen widget and quick capture: share target, app shortcuts, Quick Settings tiles
- Voice dictation
- Reading stats — "Your writing": totals, writing days and streaks
- Per-note export to HTML, Markdown or plain text
- Light, dark, true-black OLED and Material You themes

## Download

Get the signed APK (and the AAB) from the [**Releases**](https://github.com/jubayer00j/nota/releases) page. Every release there is built and signed by CI from the tagged source.

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Kotlin 2.4.21 |
| UI | Jetpack Compose (BOM 2026.09.00) · Material 3 / Material You |
| Storage | Room 2.8.5 (SQLite) |
| Dependency injection | Koin 4.2.2 |
| Build | AGP 9.5.0 · R8-minified release build |
| Android | minSdk 26 (Android 8.0) · targetSdk 36 |

The design system is "pine & paper" — the banner above wears its colours.

## Coming from Noma?

Nota is a **brand-new, separate app** standing alongside [Noma](https://github.com/jubayer00j/noma), which remains untouched. It keeps Noma's product soul and rebuilds it natively — and the two speak the same backup language: Nota's backup format is byte-compatible with Noma 1.x, so **a real encrypted Noma backup restores straight into Nota**, per-note locks included.

## Building & releasing

- The signed release build always comes from CI: signing keys are injected from GitHub Actions secrets, never stored in the repo. `app/google-services.json` is likewise never committed — CI materialises it from a secret.
- The release build type is R8-minified (`isMinifyEnabled = true`; resource shrinking is deliberately off for 1.0.0 — see `app/build.gradle.kts`).
- **Manual packaging:** run the "Package Release APK (manual)" workflow (workflow_dispatch) — it uploads the signed APK, the signed AAB and the R8 mapping file as artifacts.
- **Official release:** push a version tag (`v*`, e.g. `v1.0.0`) — the same workflow publishes a GitHub Release with the signed APK and AAB attached.

## Licence

Nota is free software, licensed under the **GNU General Public License v3.0** — see [`LICENSE`](LICENSE).

Nota v1.0.0 was initially published under the MIT licence; the project moved to GPL-3.0 from this point onward.
