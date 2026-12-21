# khela: build spec

Working name: **khela** (Bangla for "play"). Rename = change `APP_NAME` in `gradle.properties` and the strings file; keep the package id.

## 1. Product

A free, open source (GPL-3.0-or-later) multi-system retro game emulator for Android. It runs libretro cores through LibretroDroid and wraps them in a console-style shell modelled on GameHub's interaction model: landscape "console mode" with icon tabs and button legends, portrait browsing with a bottom bar, an art-tinted near-black ground, and a game page with a sticky Resume action.

It competes with Full Roid (Fulldive), Lemuroid and PPSSPP. It wins on reliability and control, not on systems count:

- the library never vanishes (persisted folder grants, a re-grant flow, missing files greyed, never deleted)
- gamepads first: GameSir, 8BitDo, Xbox, PlayStation and handheld built-in controls set themselves up; the touch overlay steps aside
- controls per system and per game, PPSSPP-grade touch editor
- one-tap quick save, auto-save and resume on every system
- plain-file saves that Syncthing can sync today; WebDAV later
- free, no ads, no account, no analytics, no paywalled features

## 2. Devices and shells

| Context | Shell |
|---|---|
| Phone held in portrait | Portrait shell: content + bottom nav (Home, Library, Systems, Settings). Screens S10–S12 |
| Phone in landscape, any external pad connected, handheld (Retroid, AYN), tablet, Android TV | Console shell: top bar with icon tabs that widen into a labelled pill for the active tab, status cluster right, button legends bottom-right. Screens S01–S09, S13 |
| In a game | Always landscape (sensorLandscape). Game at integer or aspect-correct scale, black sidebars. S05, S06, S07, S14 |

Switching rule: `isConsoleShell = isLandscape || padManager.externalPadConnected || isTv || isHandheld`. Recompose on change; keep the focused item.

minSdk 26 (GameSir mobile pads need Android 8+). compileSdk/targetSdk = the newest stable API that `android sdk list` offers at M0; record it in PROGRESS.md.

## 3. Scope

### MVP (v1.0): milestones M0–M8
- Systems: NES, SNES, GB, GBC, GBA, N64, DS, Mega Drive, Master System, Game Gear, Sega CD, PS1, PSP, PC Engine, Neo Geo Pocket, WonderSwan, Atari 2600/7800/Lynx, Arcade (FBNeo, after the licence check in §8).
- Setup: pick one games folder (SAF), scan, identify, check BIOS (S01).
- Library: zip, 7z, m3u, cue/bin, chd, iso/cso, pbp; CRC/serial identification; art from libretro-thumbnails; manual cover override; favourites; recents; per-system filter; sort (recent, A–Z, system).
- Play: auto-save on leave + resume; 10 manual state slots with thumbnails; quick save/load; fast-forward (hold or toggle, 2–4x); screenshot; in-game sidebar (S06).
- Controls: gamepads per INPUT.md, including GameSir specifics; touch overlay + editor (S05, S07); per-system default bindings; per-pad overrides; hotkeys.
- Systems screen: core choice, preset (Fast/Balanced/Accurate), BIOS checker by MD5 (S08).
- Settings: General, Display, Audio, Controls (S13), Saves and sync (S09), About and licences (generated from cores.json).
- Export/import saves as zip.
- Landing page in `docs/` on GitHub Pages (L01).

### v1.x: milestone M9+
LibretroDroid fork (memory maps, rewind ring buffer, extra GLSL shaders) → RetroAchievements with hardcore → WebDAV sync with version history and a visual conflict picker → per-game overrides UI → shader picker → DS dual-screen layouts and foldables → optional Play flavour with Play Feature Delivery cores.

### Non-goals (do not build, even if it seems helpful)
- No ROM or BIOS downloads, links, catalogues or search. No "free games" section.
- No PC/Windows games, no cloud gaming, no Steam.
- No account, login, analytics, crash reporter, Firebase, ads, in-app purchases, points or rewards.
- No 3DS, GameCube, Wii, PS2, Switch cores in v1.
- No network access except: (a) cover art fetch (toggle, on by default), (b) RetroAchievements in v1.x (opt-in).

## 4. Architecture

Kotlin, Jetpack Compose, single activity, coroutines/Flow, unidirectional state (ViewModel + immutable UiState).

| Module | Owns |
|---|---|
| `:app` | Activity, navigation, shell switching, DI graph, flavours |
| `:core:contracts` | `handoff/contracts/*.kt` copied verbatim |
| `:core:designsystem` | `DesignTokens.kt`, fonts, components from `design/COMPONENTS.md` |
| `:core:data` | Room DB, DataStore prefs, SaveStore, BindingStore, TouchLayoutStore |
| `:engine` | LibretroDroid wrapper: `EngineSurface` impl, `SessionFactory`, CoreRegistry, BiosRepository |
| `:metadata` | Build-time conversion of libretro-database RDB → `metadata.sqlite` asset; GameIdentifier |
| `:feature:library` | Scanner (WorkManager), Library and Game detail screens, art fetch |
| `:feature:game` | Game screen, in-game sidebar, toasts |
| `:feature:input` | PadManager, touch overlay, touch editor, Controllers screen |
| `:feature:systems` | Systems and BIOS screen |
| `:feature:settings` | Settings shell and sections |
| `docs/` | Static landing page (HTML/CSS only) |

Dependency rule: features depend on `:core:*` and `:engine` through contracts only. No feature depends on another feature.

## 5. Dependency allow-list

Pin every version in `gradle/libs.versions.toml` at M0 to the newest stable release (check with `android docs search` or the Maven metadata; never guess). Record the pinned list in PROGRESS.md.

- Kotlin, AGP, KSP; Compose BOM, Material3 (for primitives only; visual style comes from DesignTokens), Navigation Compose, Activity Compose, Lifecycle
- Hilt (+ hilt-navigation-compose, hilt-work)
- Room, DataStore (preferences), WorkManager
- kotlinx-coroutines, kotlinx-serialization-json
- Coil 3 (images)
- `com.github.swordfish90:libretrodroid:0.14.0` via JitPack (exact tag, no `+`)
- Apache Commons Compress + `org.tukaani:xz` (7z), `androidx.documentfile`
- androidx.palette (ambient tint)
- Tests: JUnit 4, kotlinx-coroutines-test, Turbine, Robolectric, Compose UI test
- Fonts: Geist and Geist Mono (SIL OFL 1.1) from the official vercel/geist-font release, committed with `OFL.txt`

Anything else needs a DECISION entry in PROGRESS.md with the reason and licence. Forbidden in every flavour: Firebase, Play Services, analytics/crash SDKs, ad SDKs.

## 6. Storage

- Games: `ACTION_OPEN_DOCUMENT_TREE`, `takePersistableUriPermission(READ)`. Scan with `DocumentsContract` queries (not DocumentFile.listFiles in loops; it is slow). Never request `MANAGE_EXTERNAL_STORAGE`.
- Re-grant: on launch, if `hasValidPermission()` is false, show the library with every game greyed (`isMissing`) and a top banner "khela lost access to Internal storage / Games. Pick it again." Picking the same folder restores everything; the DB is keyed by relative path + size so URIs can be rebuilt.
- Loading a game: cartridges are read into memory (`gameFileBytes`) when ≤ 64 MB, after extracting from zip/7z. Disc formats (cue/bin, m3u, chd, iso, cso, pbp) are copied with their siblings into `cacheDir/run/<gameId>/` (LRU, cap 4 GB, evict oldest) and passed by path. Verify LibretroDroid's `gameVirtualFiles` at M1; if it handles SAF descriptors, prefer it and record a DECISION.
- Saves: `SaveStore` layout in `contracts/Saves.kt`. Default save root = a `khela/` folder the app creates inside the games folder (asks for write permission on the tree during setup). If declined, app-private `filesDir/saves-root`.
- BIOS: app-private `filesDir/system/`, passed as `systemDirectory`.

## 7. Identification and art

- `:metadata` Gradle task `buildMetadataDb`: download libretro-database at a pinned commit (record it), parse the `.rdb` files for the systems in §3, write `metadata.sqlite` (tables: system, crc32 → name/region, serial → name/region) into `src/main/assets/`. RDB is a msgpack-like format; write a small parser in the Gradle buildSrc/convention plugin. Attribute CC-BY-SA-4.0 in About.
- Cartridges: CRC32 of the ROM payload (inside zip/7z, skip iNES/copier headers where the database expects headerless CRC; follow libretro-database conventions per system). Discs: PS1 serial from `SYSTEM.CNF` (BOOT line), PSP from `PARAM.SFO` (DISC_ID). Never hash full disc images.
- No DB match → title from file name with region tags stripped; `dbMatch=false`.
- Art: `https://raw.githubusercontent.com/libretro-thumbnails/<dbName with spaces→_ >/master/Named_Boxarts/<Name>.png`, where `& * / : ` < > ? \ | "` in the game name become `_`. Fetch on device with Coil, cache, never bundle. If 404, show the system placeholder (S03 "no art" card) and "Tap to set a cover". Cover override uses the Android photo picker.
- Ambient tint (console shell): `androidx.palette` dominant swatch of the focused cover, then clamp chroma to ≤ 0.04 (OKLCH) and lightness to 0.12–0.18, blended under `bg/base` at the opacity given in SCREENS.md. Never a saturated wash.

## 8. Systems, cores and licences

`cores.json` at the repo root is the single source of truth: id, systems, soFileName, SPDX, nonCommercial, sourceUrl, sourceCommit, buildDate, sha256, presets. The About screen, the build verification task and CoreRegistry all read it.

| System | Default core | Alternative | Licence note |
|---|---|---|---|
| NES | fceumm | mesen | GPL-2.0 |
| SNES | snes9x | bsnes (heavier) | snes9x non-commercial |
| GB / GBC | gambatte | sameboy | GPL-2.0 / MIT |
| GBA | mgba | — | MPL-2.0 |
| N64 | mupen64plus_next_gles3 | — | GPL (version per upstream) |
| DS | melonds | desmume (low-end) | GPL-3.0 / GPL-2.0 |
| MD / SMS / GG / Sega CD | genesis_plus_gx | picodrive | both non-commercial |
| PS1 | pcsx_rearmed | mednafen_psx_hw (Beetle PSX HW) | GPL-2.0 (check upstream LICENSE) |
| PSP | ppsspp | — | GPL-2.0 |
| PC Engine | mednafen_pce_fast | — | GPL-2.0 |
| NGP | mednafen_ngp | — | GPL-2.0 |
| WonderSwan | mednafen_wswan | — | GPL-2.0 |
| 2600 / 7800 / Lynx | stella / prosystem / handy | — | GPL-2.0 / GPL-2.0 / zlib |
| Arcade | fbneo | — | custom licence: read src/license.txt first; if it forbids redistribution in this form, ship without arcade and record it |

Never DuckStation (CC-BY-NC-ND). The non-commercial cores are why the app must stay free with no ads and no IAP. Write that in the README.

Core delivery (GitHub flavour, the only MVP flavour):
1. M6.1: create public repo `tanzir71/khela-cores`. Download each core's `<core>_libretro_android.so.zip` for **arm64-v8a** from `buildbot.libretro.com/nightly/android/latest/arm64-v8a/` on one date, rename to `lib<core>_libretro_android.so`, upload as assets of release `cores-<yyyy-mm-dd>`, with a `SOURCES.md` naming each upstream repo and (if obtainable from the buildbot `.info`/logs) commit.
2. Fill `sha256`, `buildDate`, `sourceCommit` in `cores.json`.
3. Gradle task `fetchCores` (runs before `merge*JniLibFolders`) downloads the release assets into `engine/src/main/jniLibs/arm64-v8a/`, verifies every SHA-256 and fails the build on any mismatch or a missing licence field. `jniLibs/` is git-ignored.
4. `android:extractNativeLibs="true"` (or `packaging.jniLibs.useLegacyPackaging = true`) so cores exist as files in `nativeLibraryDir`.
5. Debug builds also bundle **x86_64** cores (`buildbot.libretro.com/nightly/android/latest/x86_64/`) so smoke runs work natively on the x86_64 Android emulator of a Windows/Intel host. If a core has no x86_64 build, rely on the emulator image's ARM translation and record it. Release APKs ship arm64-v8a only.
6. Check 16 KB alignment: `llvm-readelf -l` on each `.so` (LOAD align ≥ 0x4000). If a core is misaligned, ship it anyway, list it in PROGRESS.md "Known issues"; do not rebuild cores from source in v1.

### BIOS table (MVP)
PS1 (PCSX-ReARMed, optional, HLE fallback):
`scph5501.bin` 490f666e1afb15b7362b406ed1cea246 (USA) · `scph7001.bin` 1e68c231d0896b7eadcad1d7d8e76129 · `scph101.bin` 6e3735ff4c7dc899ee98981385f6f3d0 · `scph1001.bin` 924e392ed05558ffdb115408c263dccf.
Other systems (Sega CD `bios_CD_U/E/J.bin`, PCE CD `syscard3.pce`, Lynx `lynxboot.img`, DS firmware for melonDS, Neo Geo `neogeo.zip` for FBNeo): **M6.4 task** reads each core's page at `docs.libretro.com/library/<core>/` and fills `bios.json` with name, MD5, region, required. Never guess a hash. Until filled, the system shows "BIOS: check docs" instead of a status.

## 9. Test ROMs

Use pinobatch's **240p-test-mini v0.23** (GPL-2.0) NES, GB and GBA builds from `github.com/pinobatch/240p-test-mini/releases`. A Gradle task `fetchTestRoms` downloads them into `build/testroms/` for smoke runs. **Do not commit ROM files to the repo.** The NES build includes an input test, used to check gamepads (INPUT.md §7).

## 10. Behaviour details that are easy to get wrong

- Auto-save: on back/exit, on `onStop`, and every 5 minutes of play, write SRAM; on leave also write AUTO_SLOT + thumbnail. Resume = load AUTO_SLOT if newer than SRAM write.
- Quick save writes the currently selected slot (default 1) and shows the S05 toast "Saved to slot N" for 1.6 s. Quick load asks nothing; it shows "Loaded slot N".
- Missing BIOS for an optional BIOS: play anyway, toast "Using built-in BIOS. Some games may not work." once per system.
- Back on the game screen opens the sidebar (S06), never exits directly.
- Focus: every console-shell screen is fully usable with D-pad/stick + A/B; initial focus listed per screen in SCREENS.md. Focused item = 2 dp outside stroke in `accent/primary` + scale 1.04 for cards (200 ms, easing (0.2, 0.7, 0.2, 1)).
- Legends: bottom-right, drawn with `padManager.activeGlyphs` (Xbox letters, Nintendo letters with swapped positions, or PlayStation shapes). Never hard-code "A".
- Text: sentence case everywhere, no italics, no exclamation marks.

## 11. Privacy and permissions

Manifest permissions: `INTERNET` (art, v1.x achievements), `VIBRATE`, `ACCESS_NETWORK_STATE`. Bluetooth permissions are not needed for paired HID pads. No storage permissions (SAF only). Optional `RECORD_AUDIO` only when a DS game requests the mic (v1.x).

## 12. Licensing obligations

- App: GPL-3.0-or-later (`LICENSE` at root; SPDX header in every source file).
- About and licences screen generated from `cores.json` (+ LibretroDroid GPL-3.0, Geist OFL, libretro-database CC-BY-SA-4.0, each library's licence). Each core links to its upstream source at `sourceCommit`.
- README states: free forever because some cores are non-commercial; bring your own games and BIOS.

## 13. Release

- GitHub flavour only for MVP: `assembleGithubRelease` → `khela-<version>-arm64-v8a.apk`, attached to a GitHub release with `gh release create v<version>`.
- No store signing. Sign with a local keystore at `~/.khela/release.jks` referenced from `local.properties` (git-ignored). If none exists, generate one with `keytool` once and record in PROGRESS.md that the user should back it up (path only, never the password). Never commit keystores or passwords.
- Landing page: `docs/index.html` + `docs/styles.css` + `docs/assets/*.png` (copy from `handoff/design/png/`), served by GitHub Pages from `main /docs`. Spec: SCREENS.md L01.

## 14. References inside this folder

- `handoff/INPUT.md`: gamepads (GameSir and others), touch overlay, hotkeys
- `handoff/design/SCREENS.md`: every screen, with IDs used for Figma frames, PNGs and `@Preview` names
- `handoff/design/COMPONENTS.md`, `tokens.json`, `DesignTokens.kt`
- `handoff/design/png/`: exported Figma frames (source of truth for look)
- `handoff/design/preview-art/`: placeholder covers for `@Preview` only (debug source set; never shipped as game art)
- Figma file "Emulator": https://www.figma.com/design/k8EVArUaLOHKE764VLrYbL/Emulator (read-only reference; do not depend on Figma access)
