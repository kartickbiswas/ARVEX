---
description: Produce a scoped ARVEX implementation plan with affected files, tests, risks, and verification.
agent: arvex-architect
subagent: true
---
Produce a read-only implementation plan for: $ARGUMENTS

If the request is empty or ambiguous, inspect the relevant ARVEX documentation and ask focused
clarifying questions instead of inventing scope. Read `AGENTS.md`, the relevant accepted ADRs,
product/architecture/design documents, and current implementation. Load `writing-plans` and
`arvex-feature-development` when applicable.

Return:
- Goal, scope, and explicit non-goals.
- Affected files/packages and layer or ADR boundaries.
- Ordered implementation steps with test-first checkpoints.
- Verification commands and evidence required, including unavailable device/browser checks.
- Risks, open owner decisions, and anything that must not change.

Do not modify files, run shell commands, launch subagents, or start implementation without
separate owner approval.
