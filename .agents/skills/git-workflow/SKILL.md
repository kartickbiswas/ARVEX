---
name: Git Workflow
description: Safe Git practice for the ARVEX repository: branches, commits, review, and recovery without destructive operations.
---

# Git Workflow

## Current state

The repository is **initialized** (`master`, no remote). Do not add a remote, create a
worktree, or prune worktree metadata without the owner's approval. Never commit
automatically.

## Rules

- Never run `git reset --hard`, `git clean -fd`, `git checkout -- .`, force-push, or rewrite
  shared history. These destroy user work.
- Never commit automatically. Stage only files that belong to the requested change.
- Never commit `local.properties`, `.gradle/`, `build/`, `.idea/workspace.xml`, keystores,
  `.env` files, or secrets.
- Preserve the current branch. Create a new branch from the current state for substantial work.
- Keep commits small, focused, and buildable. Separate formatting-only changes.

## Branch names

`feat/<short-scope>`, `fix/<short-scope>`, `chore/<short-scope>`, `docs/<short-scope>`,
`refactor/<short-scope>`. Use lowercase kebab-case.

## Commit messages

Conventional Commits, imperative mood, <= 72 character subject:

```text
feat(home): add icon-only recently played row
fix(performance): handle unavailable fps metric
docs(architecture): record module boundaries
```

Body explains **why**, not what. Reference issues when available. Do not add generated
signatures or tool attribution unless the owner asks.

## Before committing

1. `git status --short` and `git diff` reviewed.
2. Build and relevant tests pass.
3. No debug logs, temporary files, or secrets in the diff.
4. Documentation/decisions updated for significant changes.

## Recovery

Prefer non-destructive recovery: `git stash`, `git reflog`, a new branch, or cherry-pick.
Ask before any operation that can discard uncommitted changes.
