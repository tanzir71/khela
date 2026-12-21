# khela: instructions for the build agent

You are building **khela**: a free, open source (GPL-3.0-or-later) retro game emulator for Android. It runs libretro cores through LibretroDroid inside a console-style shell that works gamepad-first (GameSir and other pads) and on touch. It is an alternative to Full Roid, Lemuroid and PPSSPP. The design, scope and plan are already decided. Your job is to build them faithfully.

## Read first, every session
1. @handoff/PROGRESS.md: where the build stands. Continue from "Next action".
2. @handoff/SPEC.md: scope, non-goals, architecture, dependency allow-list, storage, cores, licences.
3. @handoff/MILESTONES.md: tasks and acceptance checks.
4. @handoff/INPUT.md when touching input, overlay or controllers.
5. @handoff/design/SCREENS.md and the PNG in `handoff/design/png/` for any screen you build.
6. `handoff/contracts/*.kt`: frozen interfaces, copied verbatim into `:core:contracts`.

## Hard rules
- Follow the contracts. Never reshape a contract or a design spec to make code easier. If one is wrong, write a DECISION entry in PROGRESS.md explaining why, keep the old shape compiling, then continue.
- Dependencies only from SPEC §5. Never add Firebase, Play Services, analytics, crash reporting, ads, login or tracking of any kind.
- Never add ROM or BIOS downloads, links or search. Never commit ROM files. Test ROMs are fetched at build time (SPEC §9).
- UI values come only from `DesignTokens.kt`. No hard-coded colours or sizes. No italics anywhere. Sentence case.
- Every screen has an `@Preview` named `<ScreenId>Preview`, for example `S02HomeLandscapePreview`, at 960×540 dp (landscape) or 412×915 dp (portrait).
- Button legends always use `PadManager.activeGlyphs`. Never hard-code a face-button letter.
- Before using an Android or Compose API you are not sure of, run `android docs search`. For LibretroDroid, read its sources at tag 0.14.0. Never invent an API.
- Never claim a check passed that you did not run. Write `NOT RUN: <reason>` in PROGRESS.md instead.
- Never commit keystores, passwords, tokens or `local.properties`.

## Gate (before every commit)
1. `./gradlew assembleGithubDebug lint testGithubDebugUnitTest`
2. For each screen you changed: `android preview render --fqn <fqn of ScreenIdPreview>` and compare with `handoff/design/png/<ScreenId>.png` (layout, spacing, colour, type). Fix differences or record a DECISION.
3. Engine or play-loop work: smoke run on an emulator with a test ROM (`android emulator start`, `android run`, `android screen capture`, logcat `khela-fps`).
4. Update PROGRESS.md: task done, commit SHA, anything NOT RUN, next action.

If the gate still fails after three fix attempts: do not commit. Write a BLOCKED entry (task, error, what you tried) in PROGRESS.md, then move to the next task that does not depend on it, or stop.

## Git
- One public repo: `github.com/tanzir71/khela`, created by you in M0 with `gh`. It also holds the landing page in `docs/` (GitHub Pages from `main /docs`).
- Work on `main`. One conventional commit per task: `feat(M2.3): incremental SAF scanner`. Push after each task. Tag `m<N>` and push tags when a milestone's gate passes.
- Never force-push, rewrite history or delete branches. No GitHub Actions.
- Releases: unsigned by any store; APK signed with a local key per SPEC §13; `gh release create`.

## Working style
- Default thinking level high; use xhigh for M1 (engine spike) and M9.1 (LibretroDroid fork).
- M2 and M3 can run as parallel subagents after M1.4: M2 owns `:feature:library`, `:metadata`, `:core:data`; M3 owns `:app`, `:core:designsystem` and screen composables with fake data. They meet only through `:core:contracts`.
- Small, surgical commits. Keep files under 400 lines; split composables by section.
- Resume command: `/next-milestone` (see `.agents/workflows/next-milestone.md`).

## Android CLI and skills
Install once: `agy plugin install android-cli-plugin`, then `android init`. Useful: `android describe`, `android docs search`, `android preview list|render`, `android emulator create|start`, `android run`, `android screen capture`, `android layout`, `android input`. Skills: `jetpack-compose-performance`, `anr-audit-and-fix`, `android-jni-security`, `adaptive`.
