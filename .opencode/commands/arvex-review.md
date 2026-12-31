---
description: Review ARVEX changes for correctness, architecture, security, accessibility, and test gaps.
agent: arvex-qa-reviewer
subagent: true
---
Review $ARGUMENTS

If no target is supplied, review the current working-tree changes against `HEAD`. Read
`AGENTS.md`, the task specification, relevant ADRs, and `Docs/ARVEX-Engineering-Workflow.md`.
Load `code-review`, `android-testing`, `verification-before-completion`, and supporting ARVEX
skills when relevant.

Inspect the actual diff and relevant surrounding code, not only a summary. Check correctness,
lifecycle and state handling, architecture boundaries, security/privacy implications,
accessibility, test coverage, unrelated edits, and evidence honesty. Report findings in severity
order with file/line references and concrete impact. Distinguish confirmed defects from open
questions and state which checks were not run.

Stay read-only: do not fix findings, modify tests or build files, commit, stage, push, or print
secrets unless the user separately requests a fix.
