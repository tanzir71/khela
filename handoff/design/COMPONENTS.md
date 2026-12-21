# Components

Figma page "Foundations" holds the masters. Names below match the Figma component names. All sizes in dp. Colours are token names from `tokens.json`.

## Button (Type = Primary | Secondary | Ghost)
- Height 36, pill, padding 16 left / 18 right, gap 8, optional 16 dp icon (stroke 1.75, round caps), label `button`.
- Primary: fill `accent/primary`, label and icon `accent/on`. One per view.
- Secondary: fill `surface/2`, 1 dp inside stroke `line/subtle`, label `text/primary`.
- Ghost: no fill, label `text/primary`.
- Focused: 2 dp outside ring `accent/primary` (on Primary use `text/primary` ring offset 2 dp). Pressed: 92 % scale for 80 ms. Disabled: 40 % opacity.

## Chip (State = Default | Selected)
- Height 28, pill, padding 12, label `label`. Default: no fill, stroke `line/subtle`, text `text/secondary`. Selected: fill `surface/3`, stroke `line/strong`, text `text/primary`. Counts are part of the label ("SNES  48", two spaces).

## Shell tab (State = Default | Active)
- Default: 36 × 36 circle, icon 20 `text/secondary`, no label.
- Active: pill 36 high, padding 12/16, gap 8, fill `overlay/frost` + background blur 24, 1 dp stroke white 12 %, icon and label (`label`) `text/primary`. Width animates from 36 to content width (`emphasized`).

## Shell top bar
- 960 × 56, padding 20. Left: mark (gamepad icon `accent/primary` + "khela" `heading`), 1 × 20 divider white 12 %, tabs row gap 4 (Home, Library, Systems, Settings). Right status cluster gap 16: search icon, controller icon with 6 dp `accent/primary` dot when a pad is connected, clock `label` in Geist Mono, battery glyph 22 × 11.

## Nav item (portrait bottom nav; State = Default | Active)
- 56 × 52, radius 12, icon over `meta` label gap 4. Active: fill `surface/2`, icon/label `text/primary`. Default: `text/tertiary`.
- Bottom nav: 412 × 80, padding 28 sides / 8 top / 20 bottom, fill `bg/base` 88 % + blur 24, top hairline white 8 %.

## Button legend
- Glyph 18 dp circle, 1 dp stroke white 35 %, letter in `meta` (original case) `text/primary`; label `label` `text/secondary`; gap 6. Row gap 16, anchored bottom-right 24/12. Glyph text comes from `activeGlyphs` (Xbox: A B X Y; Nintendo: B A Y X by position; PlayStation: ✕ ○ □ △; LB/RB, L/R, ≡ for Menu).

## Game card (State = Default | Focused; No art)
- Width 112. Cover 112 × 150, radius 12, 1 dp inside stroke `line/subtle`, image fill. System badge top-left 8/8: `meta` on black 55 %, radius 6, padding 6/3. Title `label` `text/primary`, 1 line ellipsis; meta line 11 sp `text/tertiary`. Gap 8.
- Focused: cover ring 2 dp outside `accent/primary`, whole card scale 1.04.
- No art: cover fill `surface/2`, system short name centred in `title` `text/tertiary`, meta "No art · tap to set".

## List row (Trailing = Chevron | Value | Toggle)
- Min height 48 (56 with subtitle), radius 12, fill `surface/1`, padding 12 left / 14 right / 8 vertical, gap 12. Leading icon box 32 × 32 radius 8 fill `surface/2` with 20 dp icon `text/secondary`. Title `body` `text/primary`; subtitle `bodySmall` `text/secondary`. Trailing: chevron 20 `text/tertiary`, value `label` `text/secondary`, or Toggle.

## Toggle (State = Off | On)
- 34 × 20 pill. Off: track `surface/3`, knob 14 `text/secondary` at x 3. On: track `accent/primary`, knob `accent/on` at x 17. Animate `standard`.

## Save slot
- 168 wide, radius 12, fill `surface/1`, stroke `line/subtle`, padding 8 (10 bottom), gap 8. Thumbnail 152 × 86 radius 8. Row: slot name `label` + time `meta` `text/tertiary`, space between. "Auto" is slot 0.

## Panel (core card, BIOS panel, scan panel, pad card)
- Radius 16, fill `overlay/card`, 1 dp inside stroke `line/subtle`, rows padding 14–16 / 10–11, hairline dividers white 7 %. Status dot 6 dp: `accent/primary` = ok, `status/warn` = needs attention, `text/tertiary` = neutral.

## Segmented control
- Track pill fill `overlay/segment`, padding 3, gap 2. Segment padding 12/6, `label`. Selected: fill white 12 %, `text/primary`; others `text/secondary`.

## Slider (S07)
- Track 4 high radius 2 white 12 %, fill `accent/primary`, knob 14 circle `text/primary`. Label row: name `label` `text/secondary`, value `label` `text/primary`.

## Toast
- Pill, fill `#0A0A0D` 85–90 %, 1 dp stroke white 12 %, padding 12/16, icon 14–18 (`accent/primary`), `label` `text/primary`, optional `meta` second line. Top centre, 20 from top, 1.6 s (2.4 s for pad connected). Fade + 8 dp slide.

## Touch controls (S05/S07)
- Fill `touch/fill` (white 10 %), 1.5 dp stroke `touch/stroke`, letters `heading` at 85 %. Face buttons 52 circle in a 148 diamond; D-pad 132 cross of two 44-wide bars radius 10; shoulders 96 × 36 pills; Select/Start 64 × 28 pills with `meta` text; Menu and Fast-forward 36 circles with 14 dp icons. Pressed: fill white 28 %.

## Icons
- Lucide (ISC licence) outlines, 24 viewBox, stroke 1.75, round caps/joins, drawn at 20 dp (16 in buttons). Set used: home, layout-grid, search, settings, sliders-horizontal, gamepad-2, play, save, clock, trophy, folder, cpu, fast-forward, rewind, x, check, chevron-right, plus, cloud, monitor, layers, star, pause, log-out, image, refresh-cw, move, shield-check, alert-circle, download, volume-2, history, smartphone, github, heart, ellipsis, sun, users. Use `lucide` SVGs converted to ImageVectors (add the ISC licence to About).
