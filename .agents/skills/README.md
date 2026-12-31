# ARVEX Skills

Shared skills live here and are auto-discovered by OpenCode through the `.agents/skills`
compatibility path. Each skill is a directory containing `SKILL.md` with `name` and
`description` frontmatter. The directory name is the skill ID; OpenCode does not use the
frontmatter `name` as the ID.

Verified on 2026-12-27 with OpenCode 2.6.7: the active catalog listed all 30 project skills,
every project skill had valid `SKILL.md` frontmatter, and representative skills loaded through
the real `skill` tool. The 2026-12-27 refinement audit also verified all 190 non-cache files and
41 scripts (30 skills) are LF-only with zero CR bytes, including the four previously reported
scripts (identical to `HEAD`, shell/Python/JavaScript syntax checks passed; they were already
clean from the 2026-12-26 cleanup). See
[`Docs/superpowers/specs/2026-12-27-opencode-migration-and-development-environment.md`](../../Docs/superpowers/specs/2026-12-27-opencode-migration-and-development-environment.md)
and the
[`final refinement specification`](../../Docs/superpowers/specs/2026-12-27-opencode-final-environment-refinement.md).
The canonical project instructions are in [`../../AGENTS.md`](../../AGENTS.md);
`.pi/APPEND_SYSTEM.md` is retained only as a legacy compatibility pointer.

## Project-authored skills

Fifteen of these skills were already present and were not replaced during the tooling setup.
`documentation` was added by this setup; the existing fifteen retain their original content.

| Skill | Purpose | Source | License |
| --- | --- | --- | --- |
| `android-development` | Build/toolchain, manifest, lifecycle, version gates | Authored for ARVEX from official Android guidance | Project |
| `kotlin-compose` | Idiomatic Kotlin, Compose state, recomposition | Authored for ARVEX | Project |
| `material3-design` | Material 3 usage within the ARVEX identity | Authored for ARVEX | Project |
| `android-testing` | Unit, Compose, instrumented tests; TDD | Authored for ARVEX | Project |
| `systematic-debugging` | Evidence-based diagnosis and verification | Authored for ARVEX | Project |
| `code-review` | Kotlin/Android review checklist | Authored for ARVEX | Project |
| `git-workflow` | Safe branch/commit/recovery practice | Authored for ARVEX | Project |
| `security-review` | Permissions, components, overlay, capture | Authored for ARVEX | Project |
| `accessibility-review` | TalkBack, contrast, targets, scaling | Authored for ARVEX | Project |
| `arvex-design-system` | Tokens and visual rules | Authored from approved ARVEX direction | Project |
| `arvex-mobile-ux` | Five-destination UX and flows | Authored from approved ARVEX direction | Project |
| `arvex-android-architecture` | Baseline and proposed module/layer design | Authored from verified project state | Project |
| `arvex-device-compatibility` | Capability states and device variability | Authored from official platform constraints | Project |
| `arvex-performance-quality` | Measurement, budgets, honest metrics | Authored for ARVEX | Project |
| `arvex-feature-development` | End-to-end feature workflow and done criteria | Authored for ARVEX | Project |
| `documentation` | Evidence-based documentation, ADR-safe review | Authored for ARVEX during tooling setup | Project |

## Third-party skills (installed with licenses)

The following skills were copied from audited commits. Their upstream `SKILL.md` files were not
edited; each directory contains the upstream license. See
[`THIRD_PARTY-NOTICES.md`](THIRD_PARTY-NOTICES.md) for commits, file inventories, and the
verification record.

| Skill ID | Upstream | Purpose |
| --- | --- | --- |
| `unslop-anything` | [erkamyaman/unslop-anything](https://github.com/erkamyaman/unslop-anything) | Detect and remove generic, template-looking UI, including Jetpack Compose |
| `ui-ux-pro-max` | [nextlevelbuilder/ui-ux-pro-max-skill](https://github.com/nextlevelbuilder/ui-ux-pro-max-skill) | Searchable design, UX, typography, color, and stack guidance |
| `brainstorming` | [obra/superpowers](https://github.com/obra/superpowers) | Clarify a request before design or implementation |
| `writing-plans` | [obra/superpowers](https://github.com/obra/superpowers) | Turn an approved spec into an executable plan |
| `executing-plans` | [obra/superpowers](https://github.com/obra/superpowers) | Execute a written plan with checkpoints |
| `subagent-driven-development` | [obra/superpowers](https://github.com/obra/superpowers) | Coordinate independent implementation tasks |
| `dispatching-parallel-agents` | [obra/superpowers](https://github.com/obra/superpowers) | Split independent research or implementation work |
| `test-driven-development` | [obra/superpowers](https://github.com/obra/superpowers) | Red/green/refactor discipline for behavior changes |
| `requesting-code-review` | [obra/superpowers](https://github.com/obra/superpowers) | Prepare a reviewable change and reviewer request |
| `receiving-code-review` | [obra/superpowers](https://github.com/obra/superpowers) | Evaluate review feedback with evidence |
| `verification-before-completion` | [obra/superpowers](https://github.com/obra/superpowers) | Require command evidence before completion claims |
| `using-git-worktrees` | [obra/superpowers](https://github.com/obra/superpowers) | Isolate feature work with Git worktrees |
| `finishing-a-development-branch` | [obra/superpowers](https://github.com/obra/superpowers) | Integrate or hand off completed branch work |
| `writing-skills` | [obra/superpowers](https://github.com/obra/superpowers) | Author and verify new skills |

The Git-dependent skills (`using-git-worktrees`, `finishing-a-development-branch`) are installed
but not exercised in this environment: the repository is initialized (`master`, no remote) with
uncommitted work, and creating worktrees or finishing branches requires explicit owner approval.
Do not prune the existing stale prunable worktree entry.

## Not installed

| Candidate | Source | Reason |
| --- | --- | --- |
| `frontend-design` | `anthropics/skills` | Rejected. The repository has no detected repository-level license, so redistribution is not cleared. The skill is also web-focused while ARVEX is native Android. |
| `skill-creator` | `anthropics/skills` | Not needed; `writing-skills` covers skill authoring. No license-clear need justified a second copy. |
| Superpowers `systematic-debugging` | `obra/superpowers` | Not copied because the project already has an authoritative skill with the same ID. |
| Superpowers `using-superpowers`, `diagnosing-superpowers` | `obra/superpowers` | Plugin bootstrap/troubleshooting skills, not standalone ARVEX workflow skills. |
| Community Android/Kotlin skill packs | Various | No maintained, verifiable, license-clear source was confirmed. Do not install unvetted packs. |

## Adding a skill

1. Create `.agents/skills/<kebab-case-id>/SKILL.md`.
2. Include `name` and a specific `description` in frontmatter; keep the directory name as the ID.
3. Keep instructions actionable and scoped; put reference material in adjacent files.
4. Record the source, commit, and license in `THIRD_PARTY-NOTICES.md` and this README.
5. Verify discovery and loadability after saving through OpenCode and explicit selection by exact
   skill ID.
6. Do not overwrite an existing skill with the same ID without an explicit decision.
7. Keep `AGENTS.md` canonical; do not add rules to the legacy `.pi/APPEND_SYSTEM.md` pointer.
