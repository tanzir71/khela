---
trigger: model_decision
description: Read when adding a dependency, core, font, asset, test ROM, or editing README, About/licences, cores.json or bios.json
---

# Licensing rules

- App licence: GPL-3.0-or-later. Add `// SPDX-License-Identifier: GPL-3.0-or-later` to every new source file.
- Dependencies: only SPEC §5. A new one needs a DECISION entry with its licence; it must be GPL-3.0 compatible.
- Cores: snes9x, genesis_plus_gx, picodrive, mame2003_plus and fbalpha are non-commercial. That is why khela stays free with no ads, no in-app purchases and no paid tier. Never add monetisation. FBNeo: read `src/license.txt` upstream before shipping; if redistribution in an app is not allowed, drop arcade and record a DECISION. Never ship DuckStation (CC-BY-NC-ND).
- For every core binary: keep upstream notices, link `sourceUrl` at `sourceCommit` in the About screen, list it in `khela-cores/SOURCES.md`.
- libretro-database: CC-BY-SA-4.0, credit it in About. libretro-thumbnails art belongs to publishers: fetch on device only, never bundle or commit.
- Fonts: Geist and Geist Mono under SIL OFL 1.1; ship `OFL.txt`.
- Test ROMs: pinobatch 240p-test-mini (GPL-2.0), downloaded at build time, never committed.
- BIOS: user-supplied only. No hashes guessed; only from docs.libretro.com.
- Placeholder art in `handoff/design/preview-art/` was generated for this project; use it only in debug previews and the landing page, never as game cover art in release builds.
