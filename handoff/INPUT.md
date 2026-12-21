# Input: gamepads first, touch when needed

Contracts: `contracts/Input.kt`. Screens: S05 (touch in game), S07 (touch editor), S13 (Controllers), S14 (pad connected in game).

## 1. Principles

1. A connected pad works with zero setup on the first press. No "configure controller" wizard.
2. The UI is fully usable from a pad: every console-shell screen has a focus order and button legends.
3. Legends and hints always show the connected pad's own lettering (`PadManager.activeGlyphs`).
4. Touch controls hide themselves while an external pad is connected (setting "Hide touch controls while connected", on by default).
5. Never bind a combo the pad's firmware already uses (see GameSir §3).

## 2. Detection (PadManager)

- Listen with `InputManager.registerInputDeviceListener`; enumerate `InputDevice.getDeviceIds()` at start.
- A device is a pad if `sources` has `SOURCE_GAMEPAD` or `SOURCE_JOYSTICK`, it is not virtual, and it reports at least `KEYCODE_BUTTON_A`/`KEYCODE_BUTTON_B` via `hasKeys`. One physical pad can appear as several `InputDevice`s (for example a separate consumer-control or keyboard node); merge by `descriptor` and keep the gamepad node.
- `connection`: `BUILT_IN` if `!InputDevice.isExternal` (API 29+) or the device name matches a known handheld (Retroid, AYN, Odin, Thor, Anbernic). USB vs Bluetooth: `InputDevice.getBluetoothAddress()` (API 34+) non-null = BLUETOOTH; otherwise USB when it came through a USB host attach; else UNKNOWN.
- `brand` by vendor id first, name second:

| Vendor id | Brand | Default glyphs |
|---|---|---|
| 0x3537 | GAMESIR | XBOX |
| 0x2DC8 | EIGHTBITDO | XBOX (name contains "Switch"/"NS" → NINTENDO) |
| 0x045E | XBOX | XBOX |
| 0x054C | PLAYSTATION | PLAYSTATION |
| 0x057E | NINTENDO | NINTENDO |
| name contains "GameSir" (Bluetooth nodes sometimes report vendor 0) | GAMESIR | XBOX |
| built-in handheld | BUILT_IN_HANDHELD | XBOX unless the name says otherwise |
| anything else | GENERIC | XBOX |

- `hasAnalogTriggers`: motion ranges include `AXIS_LTRIGGER`/`AXIS_RTRIGGER` or `AXIS_BRAKE`/`AXIS_GAS`.
- `hasRumble`: `vibratorManager.vibratorIds` non-empty (API 31+) or legacy `vibrator.hasVibrator()`.
- `extraKeys`: add any key code received from the pad that is not in the standard set (A, B, X, Y, L1, R1, L2, R2, THUMBL, THUMBR, START, SELECT, MODE, D-pad). Typical extras: `KEYCODE_BUTTON_C`, `KEYCODE_BUTTON_Z`, `KEYCODE_BUTTON_1..16`.
- Players: assign in connection order (1..4). "Press any button on another controller to join" on S13 assigns the next free player. Built-in handheld controls are always player 1 unless the user changes it.
- `activeGlyphs`: glyphs of the pad that sent the most recent input; when no pad, XBOX.

## 3. GameSir specifics

GameSir's 2026 mobile range that users will plug in: X5 Lite and X5 Lite for Xbox (USB-C clip-on), G8 SE (USB-C, L4/R4 back buttons), G8 Plus (Bluetooth, two back buttons, Hall-effect analog triggers, rumble), X5s (Bluetooth/2.4 GHz/wired, gyro), Pocket Taco (Bluetooth, retro-focused). Older X2/X3/X4, G8 Galileo and Nova pads are common too. All of them appear to Android as standard HID gamepads in **Android mode**.

Rules:

1. **Mode switching is the pad's, not ours.** GameSir pads switch between Android, Switch and XInput modes when View + Menu (our SELECT + START) are held for about 2 seconds. Never assign an action to a *held* SELECT + START. A quick tap chord is allowed only as the OPEN_MENU fallback (fire on release, both pressed within 150 ms, held < 400 ms).
2. **Home + D-pad is volume** on several GameSir pads in Android mode. Never bind Home + D-pad. Home alone = OPEN_MENU.
3. **Touch-mapping modes (G-Touch, V-Touch) are not gamepads.** In those modes the pad injects touches and khela cannot see it. S13 shows this help line under the pad list when no external pad is connected: "Not listed? Hold View and Menu for 2 seconds to put your GameSir in Android mode. Touch-mapping modes are not supported."
4. **A/B can be swapped** (Switch mode reports Nintendo positions; some GameSir pads have an A-B/X-Y swap combo; the X5 Lite for Xbox has physically swappable ABXY caps). On a pad's first connection, S13 (and a toast in game, S14) runs the one-press check: "Press A on your controller". If `KEYCODE_BUTTON_B` arrives, set `abSwapped = true`. The user can redo it with "Check buttons" on S13. `abSwapped` is applied before any binding, so the button labelled A is always "confirm" in the UI.
5. **Back buttons** (L4/R4 on G8 SE, back buttons on G8 Plus, M-buttons on others) either (a) are mapped in the pad firmware or the GameSir app to another button, so we never see them, or (b) arrive as extra key codes. If (b), bind them by default: first extra key = QUICK_SAVE, second = QUICK_LOAD, and label them "L4 / R4" on S13. If (a), S13 row "Back buttons" reads "Set in the GameSir app, or press one to assign".
6. **Hall-effect analog triggers** report `AXIS_LTRIGGER/RTRIGGER` and/or `AXIS_BRAKE/GAS`. Read both, take the max. Digital press threshold 0.35, release 0.25 (hysteresis). Also accept `KEYCODE_BUTTON_L2/R2`. Analog value goes to the core only for systems with analog triggers (none in MVP; keep the plumbing).
7. **Clip-on USB pads** (X5 Lite, G8 SE): the phone is now a handheld. On connect: hide the overlay immediately, switch to the console shell, keep the game running (no pause).
8. **Rumble**: map LibretroDroid `RumbleEvent` weak/strong strength to the pad's vibrators (`VibrationEffect.createOneShot`, amplitude = strength × 255, 60 ms refresh). Setting "Rumble" on by default when `hasRumble`.
9. Gyro (X5s) and turbo are out of scope; turbo is handled by the pad firmware.
10. For context only: SDL identifies GameSir by vendor 0x3537 and maps back paddles as paddle1..4. We do not ship SDL; this confirms the vendor id.

## 4. Key translation

Order: raw `KeyEvent` → (if `abSwapped`) swap A↔B and X↔Y → `BindingStore` per-pad override → per-system default → `InputSink.key(port, retroId)`.

Default per-system binding is **positional** RetroPad (libretro's SNES-shaped pad):

| Android key (Xbox label) | Position | RetroPad id |
|---|---|---|
| BUTTON_A | bottom | B (0) |
| BUTTON_B | right | A (8) |
| BUTTON_X | left | Y (1) |
| BUTTON_Y | top | X (9) |
| BUTTON_L1 / R1 | shoulders | L (10) / R (11) |
| BUTTON_L2 / R2 or triggers | triggers | L2 (12) / R2 (13) |
| BUTTON_THUMBL / THUMBR | sticks | L3 (14) / R3 (15) |
| BUTTON_SELECT / START | | SELECT (2) / START (3) |
| D-pad keys and HAT axes | | UP 4, DOWN 5, LEFT 6, RIGHT 7 |

Left stick drives the D-pad for 2D systems (deadzone 0.35, 8-way) and `AxisSource.LEFT_STICK` for N64, PSP and PS1 analog games. Right stick → `RIGHT_STICK` (N64 C-buttons via core option).

## 5. App actions and hotkeys

Shell navigation (positional): bottom face = confirm, right face = back, left face = secondary action (Favourite / Remap), top face = Search, LB/RB = previous/next tab or system filter, START (≡) = context menu or settings for the focused item, SELECT = sort.

In-game defaults (`BindingStore.hotkeys(null)`):

| Action | Default | Notes |
|---|---|---|
| OPEN_MENU | `KEYCODE_BUTTON_MODE` (Home/logo) | Fallback for pads without Home: SELECT + START tap (rule 3.1) |
| QUICK_SAVE | first extra key (R4) | Else SELECT + R1 |
| QUICK_LOAD | second extra key (L4) | Else SELECT + L1 |
| FAST_FORWARD_HOLD | R2 | Only on systems that do not use R2 (all MVP systems except PS1, PSP). There: SELECT + R2 |
| SCREENSHOT | none | Assignable |
| NEXT_SLOT / PREV_SLOT | SELECT + D-pad right / left | Toast shows the slot |

When a hotkey fires, the keys it used are not forwarded to the core. Chords: detect when the second key arrives within 150 ms; hold the first key's down event for up to 150 ms before forwarding it.

## 6. Touch overlay (S05) and editor (S07)

- Rendered in Compose above the `EngineSurface`, multi-touch with pointer ids, each element a hit area 1.25× its drawn size.
- Per-system element sets: NES (D-pad, B, A, Select, Start), SNES (D-pad, Y X B A, L, R, Select, Start), GB/GBC (D-pad, B, A, Select, Start), GBA (+ L, R), MD (D-pad, A B C, Start; X Y Z hidden by default), SMS/GG (D-pad, 1, 2, Start/Pause), N64 (stick, D-pad, A, B, C-cluster, Z, L, R, Start), PS1 (D-pad, △ ○ ✕ □, L1 R1 L2 R2, Select, Start; sticks off by default), PSP (D-pad, stick, △ ○ ✕ □, L, R, Select, Start), DS (D-pad, Y X B A, L, R, Select, Start; touches on the lower screen pass through as pointer input), PCE (D-pad, II, I, Select, Run), NGP (D-pad, A, B, Option), WonderSwan (X-pad, Y-pad, A, B, Start), 2600 (stick, Fire, Reset, Select), 7800 (D-pad, 1, 2, Pause, Select), Lynx (D-pad, A, B, Opt1, Opt2, Pause). Always: Menu (top-left, pause glyph) and Fast-forward (top-right).
- Behaviours (PPSSPP parity): drag-slide between buttons (setting), sticky D-pad (finger keeps the D-pad until lifted even if it drifts), haptic tick on press (`HapticFeedbackConstants.VIRTUAL_KEY`), opacity 0–100 %, per-element scale 60–160 %.
- Hidden while `externalPadConnected && hideWithPad`. Tapping the game then shows only the Menu button for 3 s.
- Editor (S07): opened from the sidebar Controls tab or Settings → Controls. Drag to move, pinch or Size slider to scale, selection shown with a dashed `accent/primary` box and four handles. Inspector panel: Size, Opacity, Sticky D-pad, Slide between buttons, Haptics, Hide when a gamepad connects. Reset restores the per-system default. Done saves via `TouchLayoutStore`.

## 7. Verification without hardware

Neon has no physical pad. Cover with tests and record hardware checks as `NOT RUN: no physical gamepad`.

Unit tests (Robolectric where InputDevice is needed; otherwise pure functions):
- brand/glyph detection from (vendorId, name) table above, including vendor 0 + "GameSir" name
- `abSwapped` translation, positional mapping per system, per-pad override precedence
- trigger hysteresis (0.34 → no press, 0.36 → press, 0.26 → still pressed, 0.24 → release)
- chord timing (SELECT+START tap fires OPEN_MENU; held 2 s does not; keys used by a chord are not forwarded)
- overlay visibility from `externalPadConnected` and the setting
- extra-key default assignment (first → QUICK_SAVE, second → QUICK_LOAD)

Manual checklist for the user (append to PROGRESS.md, optional, later): connect a GameSir pad in Android mode → toast S14 appears, overlay hides, legends show Xbox letters; run the 240p-test-mini NES input test and confirm every button; press Home in game → sidebar opens; back buttons save and load.
