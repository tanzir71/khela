# Progress ledger

The agent updates this file at the end of every task. A new session reads it first and continues from "Next action".

## Next action
M1.4: freeze EmulationSession review and record Engine notes in PROGRESS.md, tag m1.

## Environment
- Antigravity version: CLI 1.0.15433482
- Model: Gemini 4 Neon
- compileSdk / targetSdk / minSdk: 37.2 / 37 / 26
- Pinned versions (from libs.versions.toml): Gradle 9.6.0, AGP 9.5.3, Kotlin 2.4.21, KSP 2.3.16, Compose BOM 2026.12.00, Activity Compose 1.13.1, Navigation Compose 2.10.2, Lifecycle 2.11.1, Hilt 2.61, AndroidX Hilt 1.4.0, Room 2.8.5, DataStore 1.3.0, WorkManager 2.12.0, Coroutines 1.10.2, Serialization 1.10.0, Coil 3.7.0, Commons Compress 1.28.0, XZ 1.13, DocumentFile 1.1.0, Palette 1.1.0, JUnit 4.13.2, Turbine 1.2.1, Robolectric 4.18.1
- LibretroDroid: 0.14.0 (JitPack)
- libretro-database commit:
- Cores release (khela-cores): 

## Milestones
| Milestone | Status | Tag | Notes |
|---|---|---|---|
| M0 Scaffold | done | m0 | M0.1–M0.5 complete |
| M1 Engine spike | in-progress | | Starting M1.1 |
| M2 Library | todo | | |
| M3 Shell UI | todo | | |
| M4 Play loop | todo | | |
| M5 Input | todo | | |
| M6 Cores, BIOS, licences | todo | | |
| M7 Settings, saves, polish | todo | | |
| M8 Release | todo | | |

## Task log
- M0.1 | done | 9007577 | Public repo tanzir71/khela created and pushed with GPL-3.0 LICENSE, .gitignore, README stub, handoff docs
- M0.2 | done | — | android init + skills (jetpack-compose-performance, anr-audit-and-fix, android-jni-security, adaptive), SDK 37.2 installed, android describe green
- M0.3 | done | 9d74aff | 11-module Gradle skeleton, pinned libs.versions.toml, Hilt + KSP wired, github flavour, frozen contracts copied verbatim; assembleGithubDebug + lint + testGithubDebugUnitTest green
- M0.4 | done | 825e91c | DesignTokens.kt, Geist/Geist Mono v1.10.0 + OFL.txt, KhelaTheme, debug preview-art, TokensPreview; assembleGithubDebug + lint + unit tests green | NOT RUN: android preview render (CLI 1.0.15433482 has no preview subcommand and Android Studio is not running)
- M0.5 | done | c9eb7d8 | Ledger populated, placeholder docs/index.html published on GitHub Pages (main /docs, HTTP 200 verified), milestone m0 tagged
- M1.1 | done | d96012e | fetchSpikeCores (fceumm + mgba arm64-v8a & x86_64) and fetchTestRoms (240p-test-mini v0.23) added; both .so verified in app-github-debug.apk; arm64-v8a sha256 recorded in cores.json
- M1.2 | done | 61ea35d | KhelaEngineSurface, LibretroInputSink, LibretroEmulationSession, LibretroSessionLauncher + debug EngineSpikeActivity; smoke run on emulator-5554 (API 36.1, -gpu host) booted 240pee.nes (fceumm, 54-60 fps peak when idle) and 240pee_mb.gba (mgba) with verified screen captures; lint + unit tests green
- M1.3 | done | pending | SavePaths + FileSaveStore (atomic temp-file-then-rename, SRAM, states + PNG thumbnails, slots Flow, zip export/import); FileSaveStoreTest (4/4) green; emulator smoke verified save slot 1 (240pee.1.state + 240pee.1.png), input screen change (menu), load slot 1 restoring credits screen, setSpeed(3), and 58.4 FPS 10s average

## Decisions
- DECISION: 2026-12-21 | Stage cartridge payloads to `cacheDir/run/<gameId>/<fileName>` and pass `gameFilePath` to LibretroDroid instead of `gameFileBytes` | Verified in LibretroDroid 0.14.0 `libretrodroid.cpp`: `loadGameFromBytes` passes `game_info.path = nullptr`, causing `ERROR_LOAD_GAME` on `fceumm` and any core requiring `need_fullpath=true` or extension sniffing. `loadGameFromPath` supplies both path and file bytes automatically. | No contract change; keeps SPEC §6 behavior while working on all cores.

## Blocked
<!-- BLOCKED: task | error | tried | what would unblock -->

## Engine notes
<!-- Filled in M1.4 -->

## Design comparison notes
<!-- Per screen ID: differences between preview render and Figma PNG, and the fix -->

## Known issues
<!-- e.g. cores not 16 KB aligned -->

## Manual checks for the user (optional, later)
<!-- Appended in M5: gamepad checklist from INPUT.md §7 -->

## Released
<!-- APK and Pages links -->
