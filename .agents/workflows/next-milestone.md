---
description: Continue the khela build from the ledger, one task at a time, with the gate and git protocol
---

1. Read `handoff/PROGRESS.md`. Take "Next action". If it is blank, take the first task in `handoff/MILESTONES.md` not marked done.
2. Read the task in MILESTONES.md, the SPEC sections it cites, and for UI tasks the SCREENS.md section and PNG for each screen ID.
3. Implement the task only. Do not start the next one.
4. Run the gate from AGENTS.md. Fix and re-run up to three times.
5. If the gate passes: commit `feat(M<n>.<k>): <summary>`, push, update PROGRESS.md (task log line with SHA, NOT RUN lines, next action), commit the ledger with the task.
6. If it still fails: no code commit. Write a BLOCKED entry, set "Next action" to the next independent task, commit only PROGRESS.md.
7. If the task closed a milestone: tag `m<n>`, `git push --tags`, mark the milestone done in the table.
8. Continue with the next task until the session budget runs low, then make sure PROGRESS.md is committed and pushed.
