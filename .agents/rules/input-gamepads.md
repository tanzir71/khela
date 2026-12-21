---
trigger: glob
globs: "feature/input/**,**/input/**/*.kt,**/*Pad*.kt,**/*Binding*.kt,**/*Touch*.kt"
description: Gamepad (GameSir and others), hotkey and touch overlay rules
---

# Input rules

Full spec: `handoff/INPUT.md`. The short version:

- Pads are detected by `InputManager` listener; merge nodes by descriptor; brand by vendor id (GameSir 0x3537, 8BitDo 0x2DC8, Microsoft 0x045E, Sony 0x054C, Nintendo 0x057E) then by name.
- GameSir: never bind a held SELECT+START (the pad's mode switch) or Home + D-pad (volume). Home alone opens the in-game menu. Touch-mapping modes (G-Touch, V-Touch) are not gamepads; show the help line on S13.
- Run the one-press A check on a pad's first connection; `abSwapped` is applied before bindings.
- Extra key codes (back buttons L4/R4) default to quick save / quick load.
- Triggers: read AXIS_LTRIGGER/RTRIGGER and AXIS_BRAKE/GAS, max of both, press 0.35, release 0.25.
- Default bindings are positional RetroPad (bottom face → RetroPad B). Per-pad overrides beat per-system defaults.
- Keys consumed by a hotkey chord are never forwarded to the core.
- Touch overlay hides while an external pad is connected (setting); tapping the game shows only Menu for 3 s.
- No physical pad is available to you: cover everything in INPUT §7 with unit tests and write `NOT RUN: no physical gamepad` for hardware checks.
