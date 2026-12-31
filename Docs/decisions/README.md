# Architecture Decision Records

Each significant decision gets a numbered record. Do not rewrite accepted decisions; supersede
them with a new record and update the status.

## Format

```markdown
# ADR NNNN — Title

- Status: Proposed | Accepted | Superseded by ADR-XXXX | Rejected
- Date: YYYY-MM-DD
- Deciders: ...

## Context
What problem or force requires a decision.

## Decision
What was decided.

## Consequences
What becomes easier or harder; follow-up work.

## Alternatives considered
What was rejected and why.

## Outstanding verification requirements
What still needs research, owner input, or device validation.
```

An ADR status of **Accepted** means the owner approved the direction. It does not mean every
library, version, metric, or provider named in the record has been technically verified. Unresolved
implementation details stay explicit in the record.

## Index

| ID | Title | Status |
| --- | --- | --- |
| 0001 | Repository layout and agent configuration | Accepted |
| 0002 | Initial architecture and modularization | Accepted |
| 0003 | Dark design system and adaptive presentation | Accepted |
| 0004 | Home information architecture | Superseded by ADR 0009 |
| 0005 | Store initial scope | Accepted |
| 0006 | Foreground-first Performance Center and Gaming Bar | Accepted |
| 0007 | Persistence strategy | Accepted |
| 0008 | Navigation strategy | Accepted (direction only; library/version unresolved) |
| 0009 | Home data integration and four-section structure | Accepted (implementation complete and approved for MVP, 2026-12-15); Home structure and metric set superseded by ADR 0010 |
| 0010 | Featured banner, revised Home structure, and capability-aware performance metrics | Accepted (direction approved 2026-12-14; production UI not started) |
| 0011 | Onboarding first-run experience | Accepted (Task 2.3) |
| 0012 | Standard device information provider | Accepted (Task 2.4C) |
| 0013 | Shared capability registry | Accepted (Task 2.4D and 2.4D.1 complete, 2026-12-19) |
| 0014 | Shared permission manager | Accepted (Task 2.4E complete and locally committed, 2026-12-19) |
| 0015 | Optional privileged access and Shizuku integration | Suspended for active V1; preserved unchanged on `private development branch` (ADR 0017) |
| 0016 | Restricted privileged operation executor and typed IPC | Suspended for active V1; preserved unchanged on `private development branch` (ADR 0017) |
| 0017 | Independent V1 and privileged-access suspension | Accepted (privileged-access suspension record, 2026-12-31) |
| 0015 | Optional privileged access and Shizuku integration | Accepted (direction approved; Task 2.4F.3 implemented and regression-verified, partially physically verified, awaiting owner review, 2026-12-26) |
| 0016 | Restricted privileged operation executor and typed IPC | Accepted (architecture direction approved; Task 2.4F.4B domain contracts approved; Task 2.4F.4C restricted executor implemented, awaiting owner review, 2026-12-27; Task 2.4F.4C.1 executor security and lifecycle refinement implemented, regression-verified and awaiting owner review, 2026-12-28; production execution disabled, physical verification pending) |
