---
trigger: glob
globs: "**/ui/**/*.kt,**/designsystem/**/*.kt,**/feature/**/*Screen*.kt"
description: Compose UI rules for khela screens and components
---

# Compose UI rules

- Read `handoff/design/SCREENS.md` (the section for the screen ID) and look at `handoff/design/png/<ScreenId>.png` before writing a screen.
- Colours, spacing, radii, type and motion only from `DesignTokens.kt` (`KhelaColors`, `KhelaSpace`, `KhelaRadius`, `KhelaType`, `KhelaMotion`). No `Color(0x...)` in feature code.
- Fonts: Geist for text, Geist Mono for meta lines (uppercase via the `meta` style). Never italic. Sentence case for every string.
- Density: compact. Body 14 sp, labels 12 sp, headings 15 sp, titles 20 sp, display 30 sp. Buttons 36 dp tall, chips 28 dp, list rows ≥ 48 dp, touch targets ≥ 48 dp (pad the hit area, not the visual).
- Accent (`accent/primary` #9EF0CB) is for the primary action and focus only. One primary button per view. Do not use it for decoration.
- Focus: every interactive element in the console shell is focusable. Focused state = 2 dp outside stroke `accent/primary`; game cards also scale to 1.04. Animate 200 ms with `KhelaMotion.standard`. Provide `focusRequester` initial focus per SCREENS.md.
- Legends: `ButtonLegendRow(items)` bottom-right, 24 dp from the right and 12 dp from the bottom, glyphs from `PadManager.activeGlyphs`.
- Ambient tint: only through `AmbientBackground(coverUri)`; low chroma, see SPEC §7.
- Images: Coil `AsyncImage` with crossfade 150 ms; placeholder = system short name centred in `text/tertiary` on `surface/2`.
- Previews: one `@Preview` per screen named `<ScreenId>Preview` with `widthDp/heightDp` from SCREENS.md, `KhelaTheme`, fake data from preview-art. Component previews named `<Component>Preview`.
- State: screens take an immutable `UiState` and lambdas; no ViewModel in previews.
- Performance: stable keys in lazy lists, `remember` derived values, no work in composition; check with the `jetpack-compose-performance` skill on Home and Library.
