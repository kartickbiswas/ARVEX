---
name: Code Review
description: Review ARVEX Kotlin/Android changes for correctness, lifecycle safety, architecture, security, accessibility, performance, and test coverage.
---

# Code Review

Review the diff, not the author's summary. Leave findings ordered by severity and cite exact
files/lines. Approve only when the change is actually understood.

## Checklist

**Correctness**
- Does the change do what it claims for all states: loading, empty, error, success, offline?
- Are nullable values, index bounds, and coroutine cancellation handled?
- Is state restored after process death and configuration change?
- Are Android version checks and permission denials handled?

**Architecture**
- Is UI free of business logic and direct data access?
- Are dependencies pointed in the right direction (UI -> domain -> data)?
- Is new state owned by a `ViewModel` instead of a global or composable?
- Does it duplicate existing utilities instead of reusing them?

**Lifecycle and concurrency**
- Is flow collection lifecycle-aware?
- Are coroutines scoped and cancellable? Any `GlobalScope` or leaked `Context`?
- Are `LaunchedEffect` keys correct? Any work surviving a destroyed screen?

**Security and privacy**
- New permissions justified, minimal, and requested in context?
- Exported components, intents, and deep links validated?
- No secrets, tokens, or personal data in code, logs, or resources?
- User data stored with appropriate scoping and encryption expectations?

**Accessibility and UX**
- Content descriptions for icon-only controls; decorative images marked as such?
- 48 dp touch targets, focus order, contrast, font scaling, landscape?
- Destructive actions confirmable; errors actionable?

**Performance**
- No main-thread I/O; no unbounded lists outside `Lazy*`.
- No unnecessary recomposition, allocation, or expensive work in composition.
- New libraries justified, free, and maintained; no duplicate functionality.

**Tests and scope**
- Behavior changes have tests or a documented reason they cannot.
- The diff stays within the requested scope; unrelated refactors are split out.
- Build and test results are reported honestly.

## Output

Use `Blocking`, `Non-blocking`, and `Nit` labels. Do not bury blocking issues in praise.
If you cannot verify a claim, say what evidence is missing.
