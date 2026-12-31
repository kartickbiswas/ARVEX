---
description: Report ARVEX branch, working-tree, environment, MCP, and verification status without edits.
agent: plan
---
Report the current ARVEX status for: $ARGUMENTS

If no arguments are supplied, cover the repository:
- Current branch, HEAD, staged/modified/deleted/untracked files, and `git diff --check`.
- OpenCode version, project config validity, discovered agents/commands, and MCP/browser/device
  availability from observed commands only.
- Whether existing Android verification evidence is fresh or inherited, and what remains
  unverified or blocked.

Read `AGENTS.md` and `Docs/ARVEX-Engineering-Workflow.md` first. Stay read-only: do not edit,
stage, commit, push, reset, stash, clean, install tools, change configuration, or run device
actions. Use normal permission-checked tools and report exact command results; never print
secrets, tokens, auth data, or service passwords.
