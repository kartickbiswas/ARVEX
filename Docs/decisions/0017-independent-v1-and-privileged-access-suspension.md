# ADR 0017 — Independent V1 and privileged-access suspension

- Status: Accepted (privileged-access suspension record, 2026-12-31)
- Date: 2026-12-31
- Deciders: ARVEX owner
- Related: ADR 0015 and ADR 0016 (preserved unchanged)
- Preservation record: `internal preservation report (excluded from this history)`

## Context

Tasks 2.4F.1 through 2.4F.4C.1 accumulated optional Shizuku privileged-access code, tests,
dependencies, manifest entries, wiring, and documentation as uncommitted work in the ARVEX
repository. That work was mixed with reusable OpenCode environment improvements, user-owned
image assets, and machine-local files. The active ARVEX V1 product must remain independent of
Shizuku: V1 works without privileged access, no privileged operation is enabled, and physical
privileged security mechanisms remain unverified.

The owner approved the Task 2.4F-S1 separation audit and the Task 2.4F-S2 preservation scope.
Privileged work must be preserved without loss and without rewriting history, while the active
V1 line receives only reusable environment improvements and the suspension decision. Removing
privileged artifacts from the active tree (S3) and final post-removal verification (S4) require
later owner review and are not part of this decision's implementation.

## Decision

1. **V1 independence.** V1 remains independent of Shizuku and privileged access. No Shizuku
   client dependency, provider declaration, query, runtime wiring, or privileged implementation
   is part of the active V1 line. Standard functionality remains available without Shizuku.
2. **Shared environment checkpoint.** Reusable OpenCode configuration, project agents, project
   commands, skills, and environment documentation are preserved in a shared commit ancestor of
   both `master` and the privileged preservation branch. User-owned assets, machine-local files,
   and privileged runtime integration are excluded from that commit.
3. **Privileged preservation branch.** The complete privileged implementation checkpoint is
   preserved on `private development branch`, branched from the shared checkpoint. It retains the
   Task 2.4F production code, JVM and AndroidTest sources, pinned Shizuku client dependencies,
   protected provider declaration, lifecycle/DI wiring, original mixed documentation, and the
   Task 2.4F research and verification records. Production privileged execution remains
   fixed-disabled with no enable switch.
4. **Resume point.** The privileged branch resume point remains **Task 2.4F.4D — UserService and
   Typed IPC**. It is not started. Tasks 2.4F.4E, 2.4F.4F, and later privileged work require
   separate owner authorization after review of the preservation checkpoint.
5. **Existing ADRs preserved.** ADR 0015 and ADR 0016 are not rewritten or deleted. Their
   implementation status is suspended for the active V1 line by this record; their technical
   decisions remain available in repository history and on `private development branch`.
6. **Inert capability scope retained.** `CapabilityInvalidationScope.PRIVILEGED_ACCESS` remains
   an inert enum value in the shared capability model; no privileged capability is registered or
   executable in V1.
7. **Backups and restore evidence.** Before Git mutation, external restricted backups were
   created for the repository history, working tree, user assets, and local-only files, with
   checksums and restoration verification. A Git bundle of the preserved branch is verified by
   restoring it into an isolated directory. Backups stay outside the repository and are not
   committed.
8. **Dependency verification metadata deferred.** Gradle dependency verification metadata for the
   pinned Shizuku client artifacts is scheduled as a separate reviewed task; blind metadata
   generation from the current cache is not part of this checkpoint.
9. **Deferred removal and onboarding cleanup.** Removing privileged artifacts from the active
   tree, including the onboarding advanced-tools card, is deferred to a separately authorized
   Task 2.4F-S3 after owner review of this checkpoint. This ADR does not authorize that removal.

## Consequences

- The active V1 line carries reusable development-environment improvements and the suspension
  record without privileged runtime integration.
- Full privileged work is inspectable, buildable, and recoverable on
  `private development branch` without disturbing the original working tree or rewriting history.
- ADR 0015 and ADR 0016 remain unmodified historical decision records.
- V1 documentation does not claim active privileged functionality; privileged status references
  remain only in the preserved checkpoint.
- The privileged branch still contains unverified physical security behavior and remains
  disabled; resuming Task 2.4F.4D requires owner approval.

## Alternatives considered

- Committing all uncommitted work together to `master` — rejected because it mixes privileged
  runtime integration into independent V1 and obscures later removal.
- Discarding or stashing the privileged work — rejected because it would risk losing verified
  implementation and research evidence.
- Rewriting or deleting ADR 0015 and ADR 0016 — rejected because approved ADRs are not rewritten.
- Force-pushing or rewriting history to split the work — rejected; the checkpoint is additive on
  top of the existing committed baseline.
- Including user assets or local machine files in the checkpoint — rejected for ownership,
  privacy, and portability reasons.

## Outstanding verification requirements

- Task 2.4F-S2 fresh JVM test, AndroidTest compilation, lint, and debug assembly evidence on the
  preserved branch, plus bundle restore verification (recorded in the preservation report).
- Owner review and approval of the preservation checkpoint before any S3 removal or S4
  verification begins.
- Task 2.4F.4D implementation and later privileged security/physical verification, including
  Shizuku scenarios C–I, whenever privileged work is resumed.
- Separate reviewed Gradle dependency verification metadata for the pinned Shizuku client
  artifacts if the privileged branch is resumed or merged.
