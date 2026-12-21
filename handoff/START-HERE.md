# Start here (for Tanzir)

This folder is the handover for Gemini Neon to build **khela**, the open source retro emulator designed in Figma "Emulator". Neon creates the public repo `tanzir71/khela` itself in M0 and pushes milestone by milestone.

## Before the first run
1. Install Google Antigravity (desktop or `agy`) and pick **Gemini 4 Neon** as the model.
2. Android SDK + JDK 17 or newer on this PC. `gh auth login` done for the tanzir71 account.
3. In Antigravity: Settings > Customizations > Build With Google Plugins > enable `android-cli-plugin` (or run `agy plugin install android-cli-plugin`).
4. Open this folder (`emulator`) as the workspace.

## Prompt to paste
> Read AGENTS.md and handoff/PROGRESS.md. Then run /next-milestone and keep going task by task, milestone by milestone, until M8 is released or you are blocked. Follow the gate and git protocol in AGENTS.md exactly. Do not ask me questions; record decisions, blockers and anything NOT RUN in handoff/PROGRESS.md.

To resume later, open the same folder and type `/next-milestone`.

## What is in here
| Path | What |
|---|---|
| `AGENTS.md` | Always-on instructions (rules, gate, git) |
| `.agents/rules/` | Rules that load when Neon touches UI, engine, input or licences |
| `.agents/workflows/next-milestone.md` | The `/next-milestone` loop |
| `handoff/SPEC.md` | Scope, non-goals, architecture, storage, cores, licences, release |
| `handoff/MILESTONES.md` | M0–M9 tasks with acceptance checks |
| `handoff/INPUT.md` | Gamepads (GameSir and others), hotkeys, touch overlay |
| `handoff/contracts/` | Frozen Kotlin interfaces |
| `handoff/design/` | Tokens, components, per-screen spec, exported PNGs, placeholder art |
| `handoff/PROGRESS.md` | Ledger Neon keeps up to date |
| `cores.json`, `bios.json` | Core manifest and BIOS hashes |

## Decisions already made (change them here before the first run if you disagree)
- Working name "khela"; package `io.github.tanzir71.khela`; repo `tanzir71/khela`.
- Accent is a cool mint (#9EF0CB), not GameHub's lime, so the app reads as its own.
- Free forever, no ads or paid tier: several of the best cores are non-commercial.
- GitHub APK only for v1 (no Play Store); cores bundled in the APK from a pinned `khela-cores` release.
- Gamepad-first; GameSir rules in INPUT.md §3.
