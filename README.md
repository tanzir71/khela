# khela

**Every console you grew up with, in one calm app.**

**khela** (*Bangla for "play"*) is a free, open-source (**GPL-3.0-or-later**) multi-system retro game emulator for Android (API 26+), built with Jetpack Compose and LibretroDroid.

**[Landing page](https://tanzir71.github.io/khela/)** · **[Releases](https://github.com/tanzir71/khela/releases)** · **[Architecture & Spec](handoff/SPEC.md)** · **[Build Progress](handoff/PROGRESS.md)**

---

<p align="center">
  <img src="docs/assets/S02-home-landscape.png" alt="khela console shell home screen" width="100%" />
</p>

## Highlights

- **Console shell + portrait browsing** — Automatically switches to a landscape console shell (with icon tabs, ambient cover tinting, D-pad focus navigation, and dynamic button legends) when rotated, docked, on a handheld/TV, or when a gamepad connects; switches to a one-handed portrait shell for browsing on phones.
- **Gamepads first, touch when you need it** — Recognises GameSir, 8BitDo, Xbox, PlayStation, Nintendo, and built-in handheld controllers with matching button glyphs (`A/B/X/Y` or `✕/○/□/△`), per-system bindings, back-button shortcuts, and a touch overlay that steps aside when a pad connects.
- **Plays where you left off** — Atomic SRAM saves (on exit, `onStop`, and every 5 minutes), automatic save-state + thumbnail on leave, and 10 visual manual save slots per game.
- **Plain-file saves for Syncthing** — Saves live as plain `saves/<system>/<game>.srm` and `states/<system>/<game>.<slot>.state` files, plus one-tap zip export and import.
- **Checksum & disc-serial identification** — Offline SQLite index built from `libretro-database` identifies raw/zip/7z cartridges by header-aware CRC32 and PS1/PSP discs by `SYSTEM.CNF` / `PARAM.SFO` serial. Your library never vanishes even if folder permissions expire — missing files stay greyed until you re-grant access.

<p align="center">
  <img src="docs/assets/S05-ingame-touch-landscape.png" alt="In-game touch layout" width="49%" />
  <img src="docs/assets/S07-controls-editor-landscape.png" alt="Touch layout editor" width="49%" />
</p>

<p align="center">
  <img src="docs/assets/S10-home-portrait.png" alt="Portrait home" width="32%" />
  <img src="docs/assets/S11-library-portrait.png" alt="Portrait library" width="32%" />
  <img src="docs/assets/S12-game-detail-portrait.png" alt="Portrait game detail" width="32%" />
</p>

## Supported systems

| System | Default core | Alternative core | Core licence |
|---|---|---|---|
| NES | FCEUmm | Mesen | GPL-2.0 |
| Super Nintendo | Snes9x | bsnes | Non-commercial |
| Game Boy / Color | Gambatte | SameBoy | GPL-2.0 / MIT |
| Game Boy Advance | mGBA | — | MPL-2.0 |
| Nintendo 64 | Mupen64Plus-Next (GLES3) | — | GPL |
| Nintendo DS | melonDS | DeSmuME | GPL-3.0 / GPL-2.0 |
| Mega Drive / SMS / Game Gear / Sega CD | Genesis Plus GX | PicoDrive | Non-commercial |
| PlayStation | PCSX-ReARMed | Beetle PSX HW | GPL-2.0 |
| PSP | PPSSPP | — | GPL-2.0 |
| PC Engine | Beetle PCE Fast | — | GPL-2.0 |
| Neo Geo Pocket | Beetle NeoPop | — | GPL-2.0 |
| WonderSwan | Beetle Cygne | — | GPL-2.0 |
| Atari 2600 / 7800 / Lynx | Stella / ProSystem / Handy | — | GPL-2.0 / GPL-2.0 / zlib |
| Arcade | FinalBurn Neo | — | Verified before bundling |

## Free forever & privacy

- **No ads, no in-app purchases, no accounts, no analytics, no Firebase, no Play Services.** Several upstream libretro cores (such as Snes9x and Genesis Plus GX) carry non-commercial licences; keeping khela 100% free and open source honours those terms.
- **Bring your own games and BIOS files.** khela never includes, links to, searches for, or downloads ROMs or BIOS images. It only reads the folder you grant through Android's Storage Access Framework (SAF) and optionally fetches public box art from `libretro-thumbnails` (which can be disabled in Settings).

## Building from source

Requirements: **JDK 17**, **Android SDK** (compileSdk 37.2, minSdk 26), and internet access on the first build to fetch pinned libretro cores and compile `metadata.sqlite` from `libretro-database`.

```bash
# Build debug APK (bundles arm64-v8a + x86_64 cores for emulator smoke testing)
./gradlew assembleGithubDebug

# Run lint and unit tests
./gradlew lint testGithubDebugUnitTest
```

### Module structure

| Module | Responsibility |
|---|---|
| `:app` | Single-activity host, Navigation Compose, shell switching, DI graph |
| `:core:contracts` | Frozen domain models and cross-module interfaces |
| `:core:designsystem` | Design tokens, Geist / Geist Mono fonts, reusable Compose components |
| `:core:data` | Room database, DataStore preferences, atomic plain-file `SaveStore` |
| `:engine` | LibretroDroid wrapper, `SessionFactory`, `CoreRegistry`, `BiosRepository` |
| `:metadata` | Build-time `libretro-database` RDB compiler (`metadata.sqlite`) & CRC/serial identifier |
| `:feature:library` | SAF incremental scanner (WorkManager), Home, Library, Game Detail, Setup, art |
| `:feature:game` | Landscape play screen, in-game sidebar, save/speed/shader controls |
| `:feature:input` | Gamepad manager, key translation, hotkeys, touch overlay & editor, Controllers |
| `:feature:systems` | Systems & BIOS verification screen |
| `:feature:settings` | Settings sections, save export/import, About & licences |
| `docs/` | Static landing page published on GitHub Pages |

## Licences & attributions

- **khela**: GNU General Public License v3.0 or later ([LICENSE](LICENSE))
- **LibretroDroid**: GPL-3.0
- **Libretro cores**: Individual SPDX licences tracked in [cores.json](cores.json) and shown in-app under **Settings → About and licences**
- **libretro-database**: CC-BY-SA-4.0
- **Geist & Geist Mono**: SIL Open Font License 1.1 (`OFL.txt`)
- **Lucide Icons**: ISC
