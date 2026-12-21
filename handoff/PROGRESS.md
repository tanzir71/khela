# Progress ledger

The agent updates this file at the end of every task. A new session reads it first and continues from "Next action".

## Next action
MVP v1.0.0 shipped (M0–M8 complete, tagged m0–m8 and v1.0.0). Ready for optional M9+ v1.x work when requested.

## Environment
- Antigravity version: CLI 1.0.15433482
- Model: Gemini 4 Neon
- compileSdk / targetSdk / minSdk: 37.2 / 37 / 26
- Pinned versions (from libs.versions.toml): Gradle 9.6.0, AGP 9.5.3, Kotlin 2.4.21, KSP 2.3.16, Compose BOM 2026.12.00, Activity Compose 1.13.1, Navigation Compose 2.10.2, Lifecycle 2.11.1, Hilt 2.61, AndroidX Hilt 1.4.0, Room 2.8.5, DataStore 1.3.0, WorkManager 2.12.0, Coroutines 1.10.2, Serialization 1.10.0, Coil 3.7.0, Commons Compress 1.28.0, XZ 1.13, DocumentFile 1.1.0, Palette 1.1.0, JUnit 4.13.2, Turbine 1.2.1, Robolectric 4.18.1
- LibretroDroid: 0.14.0 (JitPack)
- libretro-database commit: 2e90a30e1d9c97d254d4a8cf1a73c0c92a33c6d8
- Cores release (khela-cores): `cores-2026-12-21` (https://github.com/tanzir71/khela-cores/releases/tag/cores-2026-12-21)

## Milestones
| Milestone | Status | Tag | Notes |
|---|---|---|---|
| M0 Scaffold | done | m0 | M0.1–M0.5 complete |
| M1 Engine spike | done | m1 | M1.1–M1.4 complete; fceumm + mgba verified on emulator |
| M2 Library | done | m2 | M2.1–M2.4 complete |
| M3 Shell UI | done | m3 | M3.1–M3.4 complete; S01–S04, S08–S12 built + focus walk tests green |
| M4 Play loop | done | m4 | M4.1–M4.3 complete; 60.0 FPS NES smoke run + save/kill/Resume verified on emulator |
| M5 Input | done | m5 | M5.1–M5.6 complete; 16/16 INPUT §7 unit tests green; NOT RUN: no physical gamepad |
| M6 Cores, BIOS, licences | done | m6 | M6.1–M6.5 complete; 20 cores in tanzir71/khela-cores@cores-2026-12-21, 20/20 16 KB aligned, NES/GB/GBA booted + 19/20 cores probed via LibretroDroid.create |
| M7 Settings, saves, polish | done | m7 | M7.1–M7.5 complete; all 7 settings sections, SAF khela/ save root, SetupFlowTest, UnmatchedFilesOverlay, missing-game guard, Lazy contentType audit & baseline-prof.txt |
| M8 Release | done | m8 | M8.1 README, M8.2 landing page (HTTP 200), M8.3 signed v1.0.0 arm64-v8a APK published on GitHub Releases |

## Task log
- M0.1 | done | 9007577 | Public repo tanzir71/khela created and pushed with GPL-3.0 LICENSE, .gitignore, README stub, handoff docs
- M0.2 | done | — | android init + skills (jetpack-compose-performance, anr-audit-and-fix, android-jni-security, adaptive), SDK 37.2 installed, android describe green
- M0.3 | done | 9d74aff | 11-module Gradle skeleton, pinned libs.versions.toml, Hilt + KSP wired, github flavour, frozen contracts copied verbatim; assembleGithubDebug + lint + testGithubDebugUnitTest green
- M0.4 | done | 825e91c | DesignTokens.kt, Geist/Geist Mono v1.10.0 + OFL.txt, KhelaTheme, debug preview-art, TokensPreview; assembleGithubDebug + lint + unit tests green | NOT RUN: android preview render (CLI 1.0.15433482 has no preview subcommand and Android Studio is not running)
- M0.5 | done | c9eb7d8 | Ledger populated, placeholder docs/index.html published on GitHub Pages (main /docs, HTTP 200 verified), milestone m0 tagged
- M1.1 | done | d96012e | fetchSpikeCores (fceumm + mgba arm64-v8a & x86_64) and fetchTestRoms (240p-test-mini v0.23) added; both .so verified in app-github-debug.apk; arm64-v8a sha256 recorded in cores.json
- M1.2 | done | 61ea35d | KhelaEngineSurface, LibretroInputSink, LibretroEmulationSession, LibretroSessionLauncher + debug EngineSpikeActivity; smoke run on emulator-5554 (API 36.1, -gpu host) booted 240pee.nes (fceumm, 54-60 fps peak when idle) and 240pee_mb.gba (mgba) with verified screen captures; lint + unit tests green
- M1.3 | done | ae20296 | SavePaths + FileSaveStore (atomic temp-file-then-rename, SRAM, states + PNG thumbnails, slots Flow, zip export/import); FileSaveStoreTest (4/4) green; emulator smoke verified save slot 1 (240pee.1.state + 240pee.1.png), input screen change (menu), load slot 1 restoring credits screen, setSpeed(3), and 58.4 FPS 10s average
- M1.4 | done | 23339ac | Reviewed EmulationSession/SessionFactory/EngineSurface/InputSink against LibretroDroid 0.14.0 (all contracts satisfied without shape changes); recorded Engine notes and tagged m1
- M2.1 | done | cdec187 | buildMetadataDb compiles libretro-database@2e90a30 (101,695 CRC + 49,358 serial rows) into metadata.sqlite; GameIdentifier with raw/zip/7z header-aware CRC32 + PS1 SYSTEM.CNF & PSP PARAM.SFO serial readers; GameIdentifierTest green
- M2.2 | done | 006a609 | Room KhelaDatabase (games keyed by relativePath+fileSize, play_sessions, cover_overrides, unmatched_files), RoomLibraryRepository, KhelaPreferences DataStore, Hilt DataModule; KhelaDatabaseTest + FileSaveStoreTest + lint green
- M2.3 | done | 4e5728e | SafTreeWalker (DocumentsContract + m3u/cue grouping), LibraryScanEngine (incremental + missing preservation), LibraryScanWorker, SafLibraryScanner; LibraryScannerTest with fake DocumentsProvider + lint green
- M2.4 | done | 5b1a4d0 | LibretroThumbnailUrlBuilder, CoverArtRepository (network art toggle + photo picker override), Coil 3 disk cache (150 MB, 150 ms crossfade); LibretroThumbnailUrlBuilderTest + lint green; milestone m2 tagged
- M3.1 | done | 82cb49e | Full designsystem components (KhelaIcons, Button, Chip, SegmentedControl, GameCard, SaveSlotCard, Panel, ListRow, Toggle, Slider, Toast, TopBar, BottomNav, ButtonLegendRow, AmbientBackground) + previews + GlyphLegendTest green | NOT RUN: android preview render (CLI lacks preview subcommand; Studio not running)
- M3.2 | done | 042b438 | ConsoleShellScaffold, PortraitShellScaffold, ShellModeResolver (SPEC §2 switching rule + handheld/TV detection), PreviewFakeData, ShellModeResolverTest + lint green
- M3.3 | done | adcb01a | Home (S02/S10), Library (S03/S11), Game Detail (S04/S12) screens with @Previews; FocusWalkTest (S02 + S03 D-pad focus walk) + LibraryScannerTest (fixed Android 15 4-arg DocumentsProvider query) + lint green | NOT RUN: android preview render (CLI lacks preview subcommand)
- M3.4 | done | ccfc2eb | Setup (S01), Systems & BIOS (S08), Settings (S09) screens with @Previews; assembleGithubDebug + lint green; milestone m3 tagged | NOT RUN: android preview render (CLI lacks preview subcommand)
- M4.1 | done | b666a8a | Wired library → detail → game play loop: RunCacheManager (4 GB LRU, zip/7z/m3u/cue staging), ResumePolicy + tests, JsonCoreRegistry, JsonBiosRepository, DefaultSessionFactory, EngineBridge, GameViewModel, GameScreen, MainViewModel, KhelaApp NavHost; assembleGithubDebug + lint + unit tests green
- M8.1/M8.2 | done (early, per user request) | dc720a8 | Full README.md with screenshots/systems/build/licences, GitHub repo description/homepage/topics, and static L01 landing page in docs/ (self-hosted Geist woff2, zero JS/trackers); live at https://tanzir71.github.io/khela/ (HTTP 200)
- M4.2 | done | 0a976df | In-game sidebar S06 (InGameSidebarOverlay: Quick 2×2 tiles with hotkey hints, thumbnail SlotPickerStrip, Speed, Screen, Controls, Display aspect/integer/shader, Core preset/restart/disc picker, Save and exit, Resume, S06IngameSidebarLandscapePreview); assembleGithubDebug + lint green | NOT RUN: android preview render (CLI lacks preview subcommand)
- M4.3 | done | pending | Auto-save on leave & onStop (SRAM flush + AUTO_SLOT), 5-min periodic SRAM flush, play-time recording, native FrameLayout engine surface host behind ComposeView in MainActivity, GameViewModelTest + ResumePolicyTest green; emulator smoke run verified 60.0 FPS NES launch from Home, S06 sidebar save slot 1 ("Saved to slot 1" toast), onStop AUTO_SLOT save, am kill + force-stop, relaunch showing "Auto-saved just now", and Resume restoring exact frame; tagged m4
- M5.1 | done | 73b1304 | PadClassifier + AndroidPadManager (InputManager listener, descriptor merging, vendor/name brand & glyph table incl. vendor 0 GameSir, players 1..4, activeGlyphs, externalPadConnected, extraKeys, rumble) + DataStoreBindingStore, PadPreferencesStore, DataStoreTouchLayoutStore + PadClassifierTest (4/4) | NOT RUN: no physical gamepad
- M5.2 | done | dad5c1e | KeyTranslator (abSwapped before binding, per-pad override > per-system default, positional RetroPad mapping, TriggerHysteresis 0.35/0.25 reading LTRIGGER/BRAKE & RTRIGGER/GAS max, left stick -> D-pad deadzone 0.35 for 2D systems & analog stick for N64/PSP/PS1) + KeyTranslatorTest (5/5)
- M5.3 | done | ed7d934 | HotkeyEngine (INPUT.md §5 defaults, 150 ms chord window, GameSir rule 3.1 SELECT+START tap < 400 ms on release vs 2 s hold never firing, rule 3.2 never bind Home+D-pad, consumed keys suppressed, extra keys -> QUICK_SAVE/QUICK_LOAD) + HotkeyEngineTest (5/5)
- M5.4 | done | 1feb88e | Multi-touch TouchOverlay (S05, per-system element sets, 1.25x hit area, sticky D-pad, slide-between, haptics, hide when externalPadConnected && hideWithPad + tap-to-show Menu for 3 s, S05IngameTouchLandscapePreview) + TouchOverlayTest (2/2) | NOT RUN: android preview render (CLI lacks preview subcommand; Studio not running)
- M5.5 | done | 674f1af | TouchEditorScreen (S07, drag/pinch/sliders/toggles/Reset/Done via TouchLayoutStore, S07ControlsEditorLandscapePreview), ControllersScreen (S13, pad card, live input strip, one-press A check, back-button rows, Player 2 join, GameSir help line, remap flow, S13ControllersLandscapePreview), GamepadInputRouter | NOT RUN: android preview render (CLI lacks preview subcommand)
- M5.6 | done | 0951980 | In-game pad toast S14 (S14IngameGamepadLandscapePreview), wired PadManager.activeGlyphs -> KhelaTheme, externalPadConnected -> ShellModeResolver, S05 TouchOverlay into GameRoute, S07 touch-editor route, S13 into Settings Controls, rumble stream, and MainActivity key/motion dispatch; assembleGithubDebug + lint + all unit tests green; tagged m5 | NOT RUN: no physical gamepad; android preview render (CLI lacks preview subcommand)
- M6.1 | done | bde8e74 | Created public repo tanzir71/khela-cores and published release cores-2026-12-21 with all 20 MVP cores (arm64-v8a + debug x86_64), SOURCES.md, and verbatim FBNEO_LICENSE.txt + MAME_LICENSE.txt; verified FBNeo, mupen64plus_next_gles3 (GPL-2.0-or-later), and pcsx_rearmed (GPL-2.0-or-later) upstream licences; populated cores.json with release tag, buildDate, sourceCommit, sha256, and sha256X86_64
- M6.2 | done | 21d586a | Replaced fetchSpikeCores with verified fetchCores in engine/build.gradle.kts downloading all 20 arm64-v8a + 20 debug x86_64 cores from tanzir71/khela-cores@cores-2026-12-21, enforcing non-blank licence/hash metadata and SHA-256 verification; acceptance test confirmed 1-byte corruption of libprosystem_libretro_android.so fails :engine:fetchCores with SHA-256 mismatch and clean re-download passes
- M6.3 | done | c0f160e | Populated verified conservative presets (fast/balanced/accurate) in cores.json from upstream libretro_core_options.h and docs.libretro.com for fceumm, snes9x, gambatte, mgba, mupen64plus_next_gles3, melonds, desmume, genesis_plus_gx, pcsx_rearmed, mednafen_psx_hw, and ppsspp; added CoreRegistryTest in :engine verifying manifest completeness, default cores for all 20 systems, selection persistence, and preset variables
- M6.4 | done | 040bab9 | Populated bios.json with verified MD5 hashes directly from docs.libretro.com for Sega CD (bios_CD_U/E/J.bin), PCE CD (syscard3.pce), Lynx (lynxboot.img), NDS (bios7.bin, bios9.bin), and Atari 7800 (7800 BIOS (U).rom); kept ARCADE neogeo.zip as check-docs (no single zip MD5 in libretro docs); updated MainViewModel live S08 status and added BiosRepositoryTest in :engine
- M6.5 | done | ae66ae2 | Enriched Settings -> About & Licences from cores.json (SPDX, non-commercial flag, buildDate, commit-pinned source URLs + third-party library licences + clickable URI launch); added scripts/check-alignment.sh verified with NDK 28.2 llvm-readelf (20/20 arm64-v8a cores aligned at 0x4000); emulator smoke run verified NES (240pee.nes/fceumm ~55-58 FPS), GB (gb240p.gb/gambatte ~52-58 FPS), and GBA (240pee_mb.gba/mgba ~54-60 FPS) with inspected PNG captures; CoreProbeActivity verified 18/20 cores through create+getVariables+destroy plus melonds through create (see Known issues for melonds/mesen); full gate green; tagged m6 | NOT RUN: no redistributable test ROM for SNES, N64, NDS, MD/SMS/GG/Sega CD, PSX, PSP, PCE, NGP, WonderSwan, Atari 2600/7800/Lynx, Arcade (probed via CoreProbeActivity instead); android preview render (CLI lacks preview subcommand)
- M7.1 | done | b6dbb7b | Wired all 7 Settings sections (General, Display, Audio, Controls -> S13, Saves & Sync S09, Achievements placeholder, About & licences) and fixed portrait Settings scrolling
- M7.2 | done | f4f1675 | Default SAF khela/ save root automatically created inside writable games tree (with app-private fallback), FileSaveStore SAF + zip export/import roundtrip verified in FileSaveStoreTest
- M7.3–M7.5 | done | 186c8e3 | Live Step 3 BIOS status rows in SetupScreen + Robolectric Compose UI SetupFlowTest green; UnmatchedFilesOverlay + missing-game launch guard + Library unmatched chip; jetpack-compose-performance Lazy key+contentType audit across Home/Library/Setup + ART baseline-prof.txt; full assembleGithubDebug + lint + all-module unit tests green; tagged m7 | NOT RUN: macrobenchmark device profile run (no physical device); android preview render (CLI lacks preview subcommand)
- M8.3 | done | pending | Generated local PKCS12 release keystore at `C:\Users\tanzir\.khela\release.jks` (referenced only in git-ignored `local.properties`), built `assembleGithubRelease` -> `khela-1.0.0-arm64-v8a.apk` (60.06 MB, apksigner v2 verified, 20 arm64-v8a cores, 0 x86_64 libs, baseline.prof + metadata.sqlite bundled), published GitHub release `v1.0.0`, verified APK download and GitHub Pages HTTP 200; tagged m8

## Decisions
- DECISION: 2026-12-21 | Keep Arcade (`fbneo`) in shipped MVP cores and ship verbatim FBNeo + MAME licence texts | Read upstream `https://raw.githubusercontent.com/libretro/FBNeo/master/src/license.txt` and referenced `mamelicense.txt`. FBNeo explicitly permits free modification and redistribution of source and binaries provided: (1) non-commercial use only (no selling/profit), (2) source changes published, (3) full verbatim licence text included, (4) no ROMs bundled, (5) no donation requests. khela meets all five conditions (free, open-source GPL-3.0, unmodified buildbot `.so` dynamically loaded via `dlopen`, no ROMs, no ads/IAP/donations), and verbatim `fbneo-license.txt` + `mame-license.txt` are shipped in both `tanzir71/khela-cores` and `engine/src/main/assets/licenses/`. Also verified upstream licences for `mupen64plus_next_gles3` (`GPL-2.0-or-later` per `libretro/libretro_core_options.h` & root `LICENSE`) and `pcsx_rearmed` (`GPL-2.0-or-later` per `COPYING` & `frontend/libretro.c`).
- DECISION: 2026-12-21 | Stage cartridge payloads to `cacheDir/run/<gameId>/<fileName>` and pass `gameFilePath` to LibretroDroid instead of `gameFileBytes` | Verified in LibretroDroid 0.14.0 `libretrodroid.cpp`: `loadGameFromBytes` passes `game_info.path = nullptr`, causing `ERROR_LOAD_GAME` on `fceumm` and any core requiring `need_fullpath=true` or extension sniffing. `loadGameFromPath` supplies both path and file bytes automatically. | No contract change; keeps SPEC §6 behavior while working on all cores.

## Blocked
<!-- BLOCKED: task | error | tried | what would unblock -->

## Engine notes
- **Contracts**: All frozen interfaces (`EngineSurface`, `InputSink`, `EmulationSession`, `SessionFactory`) are satisfied cleanly by LibretroDroid 0.14.0 without any contract changes.
- **Loading ROMs (`gameFilePath` vs `gameFileBytes` vs `gameVirtualFiles`)**:
  - `loadGameFromBytes()` in LibretroDroid 0.14.0 (`libretrodroid.cpp`) sets `game_info.path = nullptr`, which fails (`ERROR_LOAD_GAME`) on cores that require `need_fullpath = true` or inspect the file extension (verified on `fceumm`).
  - `loadGameFromPath()` supplies both `game_info.path` and (when `!need_fullpath`) reads file bytes automatically. Staging cartridges into `cacheDir/run/<gameId>/<fileName>` (and discs with siblings into the same LRU cache) works uniformly across all cores.
  - `gameVirtualFiles` detaches `ParcelFileDescriptor`s and enables LibretroDroid's VFS interface, which works only on cores implementing `retro_vfs_interface` and breaks cores that open sibling files via POSIX `fopen()`; therefore staged `cacheDir/run/<gameId>/` paths are the reliable default.
- **Threading & Lifecycle**:
  - `GLRetroView` must be constructed on the main thread and attached to a `LifecycleOwner` (`ON_CREATE` calls `LibretroDroid.create()`, `ON_DESTROY` calls `LibretroDroid.destroy()`, inner `RenderLifecycleObserver` calls `resume()`/`pause()`).
  - Register `lifecycleOwner.lifecycle.addObserver(retroView)` BEFORE `addView(retroView)` so `onCreate()` sets `GLRetroView.lifecycle` and runs `LibretroDroid.create()` before `GLThread` runs `onSurfaceCreated()`.
  - Host `KhelaEngineSurface` in `MainActivity`'s root native `FrameLayout` behind a transparent `ComposeView` during gameplay rather than dynamically adding a `GLSurfaceView` inside Compose `AndroidView` under `NavHost` (which prevents `SurfaceView` layer creation).
  - `serializeState()`, `unserializeState()`, `serializeSRAM()`, and `unserializeSRAM()` default to `useEmulationThread = true`, which posts onto the GL thread via `queueEvent` + `CountDownLatch`. Never invoke them while `GLRetroView` is paused (would deadlock); `LibretroEmulationSession` temporarily resumes `GLRetroView` if paused before serializing/unserializing.
  - `PixelCopy.request(retroView, bitmap, ...)` (API 26+) captures thumbnails/screenshots cleanly without touching the EGL context; PNG compression runs on `Dispatchers.IO`.
- **Input keycodes**: LibretroDroid native `onKeyEvent` expects RetroPad-labelled Android keycodes (`KEYCODE_BUTTON_B` = bottom/RetroPad B, `KEYCODE_BUTTON_A` = right/RetroPad A, `KEYCODE_BUTTON_Y` = left/RetroPad Y, `KEYCODE_BUTTON_X` = top/RetroPad X).
- **Error mapping**: `ERROR_LOAD_LIBRARY` → `CORE_LOAD`, `ERROR_LOAD_GAME` → `GAME_LOAD`, `ERROR_GL_NOT_COMPATIBLE` → `GL`, `ERROR_SERIALIZATION` → `SERIALIZATION`, others → `UNKNOWN`.
- **Fast-forward**: `GLRetroView.frameSpeed` (1..4) runs N core steps per display VSYNC, keeping display output at 60 Hz while multiplying gameplay speed.

## Design comparison notes
<!-- Per screen ID: differences between preview render and Figma PNG, and the fix -->

## Known issues
- **16 KB ELF page alignment** (`scripts/check-alignment.sh`, verified with Android NDK 28.2.13676358 `llvm-readelf -lW` on `cores-2026-12-21`): **20/20** arm64-v8a cores are aligned to `0x4000` (16 KB); 0 misaligned cores.
- **Mesen (`libmesen_libretro_android.so`, optional alternative NES core)**: `LibretroDroid 0.14.0` invokes `retro_set_video_refresh` prior to `retro_init`, causing a null-pointer `SIGSEGV` in `libmesen_libretro_android.so` on load. NES defaults to verified `fceumm`; fix planned in M9.1 LibretroDroid fork.
- **melonDS (`libmelonds_libretro_android.so`)**: `LibretroDroid.create()` (`dlopen` + `retro_get_system_info` + `retro_init`) succeeds; calling `retro_deinit()` without first calling `retro_load_game()` crashes on teardown (ROM-less probe quirk only).

## Manual checks for the user (optional, later)
- Gamepad hardware verification (INPUT.md §7 — `NOT RUN: no physical gamepad`):
  - [ ] Connect a GameSir pad in Android mode → toast S14 ("GameSir ... connected") appears, touch overlay hides, and button legends show Xbox letters.
  - [ ] On first connection, verify one-press A check ("Press A to check your buttons") detects standard vs A/B-swapped pads.
  - [ ] Run the 240p-test-mini NES input test and confirm every button, D-pad, and left stick direction registers accurately.
  - [ ] Press Home in game → sidebar (S06) opens; hold SELECT + START for 2 s → sidebar does NOT open; quick-tap SELECT + START → sidebar opens on release.
  - [ ] Press back buttons (L4 / R4 if exposed as extra keys, or SELECT + R1 / L1) → quick save and quick load work with toast feedback.

## Released
- **GitHub Release (`v1.0.0`)**: https://github.com/tanzir71/khela/releases/tag/v1.0.0
- **Signed APK (`arm64-v8a`, 60.06 MB)**: https://github.com/tanzir71/khela/releases/download/v1.0.0/khela-1.0.0-arm64-v8a.apk
- **APK SHA-256**: `51689b59f60390914d248f7be42960393cd1e1b2c9ad83a6fc3719dfb986f403`
- **Landing page (GitHub Pages)**: https://tanzir71.github.io/khela/
- **Repository**: https://github.com/tanzir71/khela
- **Cores release (`cores-2026-12-21`)**: https://github.com/tanzir71/khela-cores/releases/tag/cores-2026-12-21
- **Release keystore backup note**: Back up `C:\Users\tanzir\.khela\release.jks` (and your local `local.properties` signing entries) securely off-machine so future updates can sign with the same key. Never commit keystores or passwords.
