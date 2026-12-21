# Milestones

Each task: ID, scope, depends on, acceptance. Do tasks in order inside a milestone unless marked ∥ (parallel-safe: separate file ownership, may go to Hydrogen subagents). Every task ends with the gate in AGENTS.md and one commit `feat(M<n>.<k>): ...`. Every milestone ends with a push and tag `m<n>`.

Thinking level: high unless noted.

---

## M0 Scaffold

- **M0.1 Repo.** `git init`, `gh repo create tanzir71/khela --public --source=. --push`. Add `LICENSE` (GPL-3.0 text), `.gitignore` (Android + `engine/src/main/jniLibs/`, `local.properties`, `*.jks`, `build/`), `README.md` stub. Keep `handoff/`, `.agents/`, `AGENTS.md`, `cores.json` committed as they are.
  Accept: repo public on GitHub, first commit pushed.
- **M0.2 Tooling.** `agy plugin install android-cli-plugin`; `android init`; `android skills add` for `jetpack-compose-performance`, `anr-audit-and-fix`, `android-jni-security`, `adaptive`. Record compileSdk/targetSdk chosen.
  Accept: `android describe` runs.
- **M0.3 Gradle skeleton.** Modules from SPEC §4, version catalog pinned (SPEC §5), Hilt wired, flavour dimension `dist` with one flavour `github`. `:core:contracts` = copies of `handoff/contracts/*.kt`.
  Accept: `./gradlew assembleGithubDebug lint testGithubDebugUnitTest` green.
- **M0.4 Design system foundation.** Copy `handoff/design/DesignTokens.kt` into `:core:designsystem`; add Geist + Geist Mono fonts with `OFL.txt`; `KhelaTheme` composable; preview-art copied into `src/debug/assets/preview-art/`.
  Accept: a `TokensPreview` renders via `android preview render`.
- **M0.5 Ledger.** Fill PROGRESS.md "Environment" and set Next action to M1.1. Placeholder `docs/index.html` ("khela — coming soon") and enable Pages from `main /docs` with `gh api`.
  Accept: Pages URL returns 200.

## M1 Engine spike (xhigh)

The risky native work first. No UI polish.

- **M1.1 Cores for the spike.** Temporary Gradle task fetches `fceumm` and `mgba` arm64-v8a zips (plus x86_64 for debug, SPEC §8.5) from the libretro buildbot into `engine/src/main/jniLibs/arm64-v8a/` (renamed `lib<core>_libretro_android.so`), records their SHA-256 in `cores.json`. `fetchTestRoms` downloads 240p-test-mini v0.23 NES and GBA builds into `build/testroms/`.
  Accept: both `.so` present in `nativeLibraryDir` of the debug APK (`android analyze` or unzip listing).
- **M1.2 LibretroDroid host.** `:engine` implements `EngineSurface` with `GLRetroView` (LibretroDroid 0.14.0) and `SessionFactory`/`EmulationSession` for cartridge games from bytes. Read LibretroDroid sources at tag 0.14.0 for exact `GLRetroViewData` fields; do not guess.
  Accept: debug-only `EngineSpikeActivity` launches the NES test ROM on an emulator; `android screen capture` shows the suite menu; logcat `khela-fps` ≥ 55 average over 10 s.
- **M1.3 Persistence.** SRAM read/write through `SaveStore` (app-private root for now), `saveState`/`loadState` slots, AUTO_SLOT on `close()`, `setSpeed(2..4)`.
  Accept: unit tests for SaveStore paths and temp-file-then-rename; smoke: save slot 1, change screen in the ROM, load slot 1, screen capture matches the earlier capture.
- **M1.4 Freeze.** Review `EmulationSession` against what LibretroDroid actually provides. If a contract cannot be met, write a DECISION (not a silent change).
  Accept: PROGRESS.md has a short "Engine notes" section (threading, GL errors, what `gameVirtualFiles` supports).

## M2 Library ∥ M3 Shell (after M1.4)

### M2 Library (owner: `:feature:library`, `:metadata`, `:core:data`)
- **M2.1 Metadata DB.** `buildMetadataDb` task per SPEC §7 → `metadata.sqlite` asset; `GameIdentifier` with CRC (zip/7z aware) and PS1/PSP serial readers.
  Accept: unit tests: CRC of a fixture equals known value; serial parsed from fixture `SYSTEM.CNF` and `PARAM.SFO`; 240p-test-mini NES identified or falls back to file name.
- **M2.2 Room + repository.** Entities for games, play sessions, cover overrides; `LibraryRepository` impl; keyed by relative path + size.
  Accept: DAO tests incl. `isMissing` toggling without deleting rows.
- **M2.3 Scanner.** `LibraryScanner` with SAF tree, persisted permission, `DocumentsContract` traversal, WorkManager unique work, incremental by (uri, size, lastModified), progress `ScanState`, m3u/cue grouping (one game per m3u; hide referenced bins).
  Accept: Robolectric test with a fake documents provider: 3 systems, a zip, a 7z, an m3u with 2 cues → correct game count; permission revoked → `Failed(PERMISSION_LOST)` and games marked missing.
- **M2.4 Art.** libretro-thumbnails URL builder (character replacement rules), Coil fetch + disk cache, cover override via photo picker, setting to disable network art.
  Accept: URL builder unit tests for names with `&`, `:`, `/`, `?`.

### M3 Shell UI (owner: `:app`, `:core:designsystem`, `:feature:*` screens with fake data)
- **M3.1 Components.** Every component in `design/COMPONENTS.md` with previews.
  Accept: previews render; component tree shows sizes matching COMPONENTS.md ±1 dp.
- **M3.2 Console shell.** Top bar (tabs that widen into a pill, status cluster), legends driven by a fake `activeGlyphs`, ambient tint, focus system (ring + 1.04 scale), shell switching rule from SPEC §2.
- **M3.3 Screens S02, S03, S04** (landscape) and **S10, S11, S12** (portrait) on fake data from preview-art.
- **M3.4 Screens S01, S08, S09** shells on fake data.
  Accept (M3.2–M3.4): for each screen ID, `android preview render --fqn ...<ScreenId>Preview` compared with `handoff/design/png/<ScreenId>.png` at the same size; differences listed in PROGRESS.md with a fix or a DECISION. Full D-pad focus walk in a Compose UI test for S02 and S03.

## M4 Play loop

- **M4.1 Wire library → game.** Game detail (S04/S12) → Resume/Start fresh → Game screen (S05 without overlay yet) through `SessionFactory`. Disc games via cache copy (SPEC §6).
- **M4.2 Sidebar S06.** Quick tiles, state slot picker with thumbnails, Speed, Screen (aspect/integer scale/LCD/CRT shader from LibretroDroid), Save and exit, Resume. Back opens it.
- **M4.3 Auto-save and resume** per SPEC §10 including `onStop` and the 5-minute timer; play time recorded.
  Accept: smoke run: open NES test ROM from the library, quick save, kill the app with `adb shell am kill`, relaunch, Resume returns to the same screen (screen capture comparison). Unit tests for resume selection logic.

## M5 Input (spec: INPUT.md)

- **M5.1 PadManager** (detection, brand/glyph table, players, `activeGlyphs`, `externalPadConnected`).
- **M5.2 Translation + BindingStore** (positional defaults, abSwapped, per-pad overrides, trigger hysteresis, stick → D-pad).
- **M5.3 Hotkeys** (table in INPUT §5, chord timing, GameSir rules 3.1–3.2).
- **M5.4 Touch overlay S05** with per-system element sets and behaviours; hide rule; tap-to-show menu.
- **M5.5 Editor S07** and **Controllers S13** (pad card, live input strip, one-press A check, back-button rows, Player 2 join, GameSir help line, remap flow).
- **M5.6 In-game pad toast S14** and legends everywhere reading `activeGlyphs`.
  Accept: all unit tests in INPUT §7 pass; previews for S05, S07, S13, S14 compared with PNGs; `NOT RUN: no physical gamepad` recorded for hardware checks plus the manual checklist appended.

## M6 Cores, BIOS, licences

- **M6.1 khela-cores repo + release** per SPEC §8 (one buildbot date, all MVP cores, `SOURCES.md`).
- **M6.2 `fetchCores` with SHA-256 + licence verification**; remove the M1 temporary task.
  Accept: corrupting one byte of a downloaded core fails the build (test the task with a fixture).
- **M6.3 CoreRegistry + presets** (variables per core for Fast/Balanced/Accurate in `cores.json`; keep presets conservative: Fast = frameskip/low internal res where the core supports it, Balanced = defaults, Accurate = accuracy options).
- **M6.4 BIOS.** Fill `bios.json` from docs.libretro.com per SPEC §8 (PS1 hashes given); `BiosRepository`; S08 screen live.
- **M6.5 Licences screen** generated from `cores.json` + dependencies; 16 KB alignment check script `scripts/check-alignment.sh` and results in PROGRESS.md.
  Accept: every MVP system boots its default core with a test ROM where one exists (NES, GB, GBA); for other systems `NOT RUN: no redistributable test ROM` + core load check (`retro_get_system_info` succeeds via a debug intent).

## M7 Settings, saves, polish (medium)

- **M7.1 Settings sections** (General: language placeholder, art toggle; Display: shader, aspect, integer scale; Audio: latency; Controls → S13; Saves and sync S09; About).
- **M7.2 Save root on SAF** (default `khela/` inside games folder), export/import zip, Syncthing tip.
- **M7.3 Setup flow S01** end to end (folder pick → scan → BIOS step → Home).
- **M7.4 Re-grant banner** and missing-game states; empty states (no folder, no games, no art).
- **M7.5 Baseline profile** for Home and Library scroll; check `jetpack-compose-performance` skill findings.
  Accept: Compose UI test for setup flow with fake provider; previews for all screens re-compared.

## M8 Release (medium)

- **M8.1 README** (what, screenshots from `handoff/design/png`, systems, free-forever reason, bring your own games/BIOS, build steps, licences).
- **M8.2 Landing page** `docs/` per SCREENS.md L01 (static HTML/CSS, Geist via self-hosted woff2, no JS frameworks, no trackers).
- **M8.3 Release APK** `gh release create v1.0.0 khela-1.0.0-arm64-v8a.apk` with notes; signing per SPEC §13.
  Accept: release asset downloadable; Pages URL 200; PROGRESS.md "Released" section with links.

## M9+ v1.x (xhigh for M9.1)

- **M9.1 LibretroDroid fork** vendored as `:libretrodroid` module at tag 0.14.0: expose `retro_get_memory_data`/memory maps, add a state-snapshot ring buffer for rewind (8/16-bit systems, 10 s at 1 snapshot/frame-group), add 3 single-pass GLSL ES shaders (CRT, LCD grid, sharp bilinear). Read the native sources first and write the plan into PROGRESS.md before coding.
- **M9.2 RetroAchievements** (rcheevos `rc_client` via NDK, token login, User-Agent `khela/<ver> (Android <ver>; <device>) rcheevos/<ver>`, hardcore disables load state/rewind/slow-motion/cheats; Achievements settings section). Release task: apply to RetroAchievements for client validation (write the request text into PROGRESS.md for the user).
- **M9.3 WebDAV sync** (`SyncBackend`), manifest + three-way merge, keep both on conflict, visual conflict picker, version history (last 5).
- **M9.4 Per-game overrides UI** (controls, core, preset, shader).
- **M9.5 Dual-screen DS** for AYN Thor-class devices and foldables; tablet layouts.
- **M9.6 Optional Play flavour** with Play Feature Delivery core modules, only if the user asks.
