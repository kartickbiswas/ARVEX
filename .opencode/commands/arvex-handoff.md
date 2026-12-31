---
description: Prepare a concise ARVEX handoff with completed work, verification evidence, pending items, and changed files.
agent: plan
---
Prepare a concise handoff for: $ARGUMENTS

If no arguments are supplied, summarize the current task and repository state. Read
`AGENTS.md`, `Docs/ARVEX-Engineering-Workflow.md`, the relevant specification, and the observed
Git/verification state.

Include:
- Completed work and files changed, separating current work from pre-existing uncommitted work.
- Exact verification commands/results with inherited vs fresh evidence and unverified items.
- Open risks, blockers, and owner decisions.
- The next approved development task when documented; do not start it.

Stay read-only: do not modify files, stage, commit, push, reset, stash, clean, prune worktrees,
install tools, or perform device actions. Clearly label anything not verified and never print
secrets, tokens, credentials, or service passwords.
