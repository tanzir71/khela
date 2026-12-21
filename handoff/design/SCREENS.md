# Screens

One section per screen ID. The ID is the Figma frame name, the PNG in `png/`, and the `@Preview` name (`S02HomeLandscapePreview`). Coordinates are dp from the frame's top-left. Landscape frames are 960 × 540, portrait 412 × 915. Placeholder titles and art are fictional (Rustmoss, Frostfox...).

Shared console-shell parts: Shell top bar at (0,0); button legends bottom-right 24 from the right, baseline area y 510–528; ground `bg/base`; optional ambient layer = cover/last frame blurred 48, opacity given per screen, under a vertical fade from `bg/base` 35 % (top) → 92 % (55 %) → 100 % (bottom).

---

## S01-setup-landscape (first run, step 2 of 3 shown)
- Purpose: pick games folder, scan, check BIOS. No top bar; mark at (32,20). A faint `accent/primary` 10 % radial glow top-right (optional, remove if it reads decorative).
- Left column at (32,96), gap 12: meta "Set up · Step 2 of 3"; display "Finding your games"; body 360 wide "khela reads the folder you picked and matches each file by its checksum. Nothing leaves this device and no account is needed."; steps list (20 dp markers: done = tint fill + check, active = accent ring + dot, todo = white 20 % ring; labels `label`); buttons: Primary "Continue" (chevron), Ghost "Change folder" (folder).
- Scan panel at (508,64), 420 wide: folder row (icon box, "Internal storage / Games", "Access kept after restarts and updates", check), progress row ("Scanning · 1,204 files", "72%", 4 dp bar), hairline, one row per system found (dot, name, optional sub "BIOS recommended", count). Last row "Unmatched · Tap to pick a system or cover · 7 files" with neutral dot.
- Other steps (not drawn; build from the same parts): Step 1 = left column with "Point khela at your games" + Primary "Choose folder", panel shows the empty folder row. Step 3 = panel lists only systems with BIOS status (S08 rows) + Secondary "Add BIOS file" + Ghost "Skip for now".
- Legends: A Continue, Y Change folder. Initial focus: Continue.

## S02-home-landscape
- Ambient: last-played game's AUTO_SLOT frame, opacity 0.4.
- Top bar: Home active.
- Hero at (32,92), gap 8: meta "Continue playing · Super Nintendo"; display title; bodySmall "Auto-saved 12 min ago · 6h 40m played"; 8 dp gap; actions row gap 8: Primary "Resume" (play), Secondary "Save states" (save), Ghost "Details".
- Last frame card 336 × 189 at (592,80), radius 16, stroke white 12 %, image = AUTO_SLOT thumbnail; stamp pill bottom-left (10,157): 6 dp accent dot + meta "Auto-save 18:12" on black 60 %.
- Row header at (32,292) 896 wide: heading "Recently played", label `text/tertiary` "See all 214".
- Cards row at (32,324), gap 16: up to 5 Game cards, then an "All games" tile 112 × 150 (dashed 1 dp white 16 %, grid icon, label `text/secondary`).
- Legends: A Open, X Favourite, Y Search, ≡ Menu. Initial focus: Resume.
- Empty: no play history → hero becomes "Pick up something new" with the most recently added game and Primary "Play".

## S03-library-landscape
- Ambient: focused game's cover, 0.35.
- Top bar: Library active.
- Filter chips at (40,68), gap 8: "All 214" selected, then systems with counts, horizontally scrollable. Sort at right (40 from edge): sliders icon + "Recently played".
- Grid at (40,112), 880 wide, 7 columns, gap 16 × 20. Focused card = Focused variant. Cards without art = No art variant.
- Bottom scroll fade 96 high from y 444 (transparent → `bg/base`).
- Legends: A Open, X Favourite, LB System (LB/RB move through chips), Y Search. Initial focus: first card.
- States: library empty → centred "No games yet" + Secondary "Choose folder"; permission lost → banner under top bar (warn dot) "khela lost access to Internal storage / Games." + Primary "Pick it again"; cards show `isMissing` at 40 % opacity.

## S04-game-detail-landscape
- Ambient: this game's cover, 0.5.
- Top bar: Library active.
- Cover 150 × 200 at (32,80), radius 12, stroke white 12 %.
- Info at (206,84), gap 8: meta "Super Nintendo · Platformer · USA"; display title; bodySmall description 330 wide (from DB if present, else "Identified by CRC from <file>" / "Matched by file name"); stats row gap 24 (meta key over label value): Played, Last played, Saves.
- Core card at (206,296), 354 wide: rows Core ("snes9x · Balanced") → S08, BIOS ("Not required" / "Verified" / "Missing, using built-in") → S08, Controls ("SNES layout · gamepad") → S13 or S07. Each: key `label` `text/tertiary` 60 wide, status dot, value, chevron.
- Save states at right: header "Save states" + "4 of 10" at (576,84) 352 wide; 2 × 2 Save slots at (576,116), gap 16. Auto first.
- Action bar at (32,468), gap 8: Primary "Resume" (play), Secondary "Start fresh" (refresh), Ghost "Change cover" (image).
- Legends: A Resume, B Back, ≡ Settings. Initial focus: Resume. Focus order: Resume → Start fresh → Change cover → core rows → slots.

## S05-ingame-touch-landscape
- Game frame 720 × 540 centred (4:3; use the core's aspect, integer scale when the setting is on), sides `bg/sunken`.
- Touch elements (Figma positions for SNES): L (24,24) 96 × 36; R (840,24); Menu 36 at (24,76); Fast-forward 36 at (900,76); D-pad 132 at (40,368); face diamond 148 at (772,356) with Y top, X left, B right, A bottom; Select (408,492), Start (488,492) 64 × 28.
- Toast at top centre y 20: check icon + "Saved to slot 1".

## S06-ingame-sidebar-landscape
- Game frame at 55 % + left→right scrim (black 20 % → 75 %). Paused label at (32,28): meta "Paused · Super Nintendo", title game name.
- Sidebar 344 × 540 at right, fill `bg/raised` 92 % + blur 30, 1 dp left hairline. Padding 20, gap 12.
- Segmented: Quick (selected), Controls, Display, Core.
- Quick tiles 2 × 2, 148 × 72, gap 8, radius 12, `surface/1`: icon + hotkey hint (`meta`) top row, label bottom. Save state (hint = bound quick-save key, e.g. "R4"; focused), Load state ("L4"), Fast-forward ("2×"), Screenshot.
- Rows: State slot (value "Slot 1"), Speed ("1× · hold R2 for 2×"), Screen ("Sharp pixels · 4:3").
- Bottom: "Save and exit" (log-out icon + label in `status/danger`), Primary "Resume".
- Other tabs: Controls = binding summary for this system, "Edit touch layout" → S07, "Controllers" → S13. Display = aspect (Core / 4:3 / Stretch), integer scale toggle, filter (Sharp / LCD / CRT). Core = preset segmented, "Restart game", disc picker for m3u games.
- Legends bottom-left (32,510): A Select, B Resume, ≡ Close. Initial focus: Save state tile.

## S07-controls-editor-landscape
- Game frame at 25 %. Header at (24,24): meta "Touch layout · Super Nintendo", label "Drag to move, pinch to resize". Actions top-right: Ghost "Reset" (refresh), Primary "Done" (check).
- Elements as S05 (L/R at y 96 so the header stays clear). Selected element: dashed 1.5 dp `accent/primary` box 8 dp outside, radius 14, four 10 dp handles radius 3.
- Inspector 300 wide centred at the bottom (24 from bottom): fill `bg/raised` 94 % + blur 24, radius 16, padding 16/14, gap 12: element name `heading`; sliders Size (112 %) and Opacity (60 %); toggles Sticky D-pad, Slide between buttons, Haptics, Hide when a gamepad connects.

## S08-systems-bios-landscape
- Top bar: Systems active.
- System list at (24,68), 300 wide, rows gap 2, radius 10, padding 12/8: status dot (accent ok, warn BIOS missing/optional), name `label`, meta "48 · snes9x". Selected row: fill white 8 % + 1.5 dp `accent/primary` stroke.
- Detail at (348,72), 588 wide, gap 16: meta "Sony · 1994 · 22 games", title; Core segmented (PCSX-ReARMed / Beetle PSX) and Preset segmented (Fast / Balanced / Accurate) side by side with meta labels; BIOS panel (shield icon, heading "BIOS files", meta "Checked by MD5"; rows file name + region and short hash or "using built-in HLE BIOS" + status text); footer: Secondary "Add BIOS file" + bodySmall `text/tertiary` "Use your own console dumps. khela never downloads BIOS files."
- Legends: A Open, X Add BIOS, B Back. Initial focus: selected system row.

## S09-settings-saves-landscape
- Top bar: Settings active. Section nav at (24,72), 200 wide: General, Display, Audio, Controls, Saves and sync (selected: white 8 % fill), Achievements, About and licences.
- Body at (256,72), 680 wide, gap 8: title "Saves and sync"; rows Save folder (value "Internal storage / khela"), Auto-save when leaving a game (toggle), Export all saves (chevron, "Zip of saves, states and screenshots"); tip box `accent/tint` with cloud icon: "Plain files in saves/<system>/<game>.srm and states/. Point Syncthing at this folder to sync across devices today."; heading "Cloud sync" + outlined `meta` tag "v1.1"; WebDAV row at 55 % opacity, value "Not set" (disabled until M9.3).
- Legends: A Change, LB Section, B Back.

## S10-home-portrait
- Status bar 32. Header at (16,44): mark left, search icon right.
- Continue card 380 × 240 at (16,88), radius 16, AUTO_SLOT image, bottom fade to `bg/base` 95 %; text at (16, bottom-16): meta, title, bodySmall; Primary "Resume" bottom-right.
- "Recently played" header at (16,352); horizontal row of Game cards at (16,384), gap 12.
- "Systems" header ("9 with games") at (16,600); 2-column tiles 184 × 60 at (16,632), gap 12: icon box + name + meta count (warn colour when BIOS missing).
- Bottom nav (Home active).

## S11-library-portrait
- Title "Library" at (16,46). Search field 380 × 42 pill at (16,84), `surface/1`, search icon + body `text/tertiary` "Search 214 games". Chips row at (16,140), horizontal scroll. Grid 3 columns of 112 at (16,184), gap 22 × 18. Bottom nav (Library active).

## S12-game-detail-portrait
- Backdrop: cover 412 × 340 + fade to `bg/base`. Round 36 dp buttons on black 45 % at (16,44) back and (360,44) more.
- Info at (16,262): meta, display, bodySmall 380 wide, stats row. Core card 380 wide at (16,440). "Save states" header at (16,582); horizontal slots at (16,614).
- Action bar 412 × 80 bottom, fill `bg/base` 92 %, top hairline: 44 dp round options button (`surface/2`, sliders icon) + Primary "Resume" filling the rest, 44 high.

## S13-controllers-landscape
- Top bar: Settings active; section nav with Controls selected.
- Body at (256,64), 680 wide, gap 8: title "Controllers".
- Pad card (panel, padding 16/14, gap 12): icon box 36 with gamepad icon `accent/primary`; name `label` "GameSir G8 Plus"; meta "Bluetooth · Android mode · Xbox layout"; right pill `accent/tint` with dot + meta "Player 1". Live input strip: meta "Test", keycaps (A B X Y LB RB L4 R4 View Menu Home; `meta` original case on white 5 %, 1 dp white 10 % stroke, radius 6), the pressed key filled `accent/primary` with `accent/on` text; LT/RT 36 × 4 bars filling with trigger value.
- Rows: Button prompts ("Match controller · Xbox"), Back buttons L4 / R4 ("Quick save / Quick load", or "Set in the GameSir app, or press one to assign"), Home button ("Open game menu"), Hide touch controls while connected (toggle). Rumble lives on the pad's detail page (not drawn).
- Player 2 row: dashed 1 dp white 14 %, plus icon, "Player 2 · press any button on another controller to join".
- States: no pad → pad card replaced by bodySmall help "No controller connected. Pair it in Android Bluetooth settings or plug it in." + GameSir help line (INPUT §3.3). First connection → test strip replaced by "Press A on your controller" (one-press check).
- Legends: A Change, X Remap, B Back.

## S14-ingame-gamepad-landscape
- Game frame only (overlay hidden). Toast top centre: gamepad icon `accent/primary` 18, label "GameSir G8 Plus connected", meta "Touch controls hidden · Home opens the menu". 2.4 s. On a first connection a second toast follows: "Press A to check your buttons".

## L01-landing (docs/index.html)
- 1440 wide, ground `bg/base`, Geist via self-hosted woff2. Static HTML + CSS, no JS frameworks, no trackers, no cookies.
- Nav (padding 24 × 120): mark; links Features, Systems, Source (`label` `text/secondary`); Secondary "Download APK" (latest release).
- Hero centred, padding-top 96: meta "Open source · GPL-3.0 · Android"; 56/62 headline "Every console you grew up with, in one calm app" (820 max); body 560 max; Primary "Download for Android", Ghost "View source on GitHub".
- Product shot: S02 PNG at 1200 wide, radius 20, 1 dp white 10 % border.
- Features (padding 120/96), 3 columns 352 wide gap 48: meta + title + body: "Resume / Plays where you left off", "Controls / Gamepads first, touch when you need it" (mentions GameSir, 8BitDo and Xbox pads), "Privacy / Your files stay yours".
- Two landscape shots (S05, S07) at 624 wide with captions; heading "Browse in portrait, play in landscape" + S10, S11, S12 at 70 %.
- Systems line (meta label + body list). Footer: "Free software under GPL-3.0. Bring your own games and BIOS files." + GitHub, Licences, Releases.
- Responsive: below 960 px stack columns, shots full width.
