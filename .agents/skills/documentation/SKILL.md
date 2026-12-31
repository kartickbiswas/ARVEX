---
name: documentation
description: Use when creating or updating ARVEX documentation, including architecture notes, feature specs, engineering workflow, setup guides, README files, release notes, or decision records. Keeps documentation verified, non-duplicative, and consistent with approved ADRs without changing product behavior.
---

# ARVEX Documentation

Write documentation that a new engineer can trust and act on. Documentation is part of the
deliverable, not a summary added afterward.

## Source of truth

Resolve conflicts in this order:

1. Verified code, build files, and command output.
2. Approved ADRs in `Docs/decisions/`.
3. `AGENTS.md` (canonical project instructions).
4. Existing documentation in `Docs/`.
5. External vendor documentation, used only for current API or tool behavior.

`.pi/APPEND_SYSTEM.md` is a legacy compatibility pointer, not a second source of truth.

If two project sources disagree, do not silently choose one. Record the conflict, identify the
affected files, and ask for a decision when the resolution would change approved behavior.

## Document map

| Document type | Location | Rule |
| --- | --- | --- |
| Permanent agent rules | `AGENTS.md` | Canonical; edit only when project-wide rules change |
| Legacy instruction pointer | `.pi/APPEND_SYSTEM.md` | Compatibility pointer only; never add rules here |
| Architecture | `Docs/ARVEX-Architecture.md` | Describe implemented structure and approved boundaries |
| Design system | `Docs/ARVEX-Design-System.md` | Tokens, components, and approved visual direction |
| Feature specification | `Docs/` | Scope, states, acceptance criteria, dependencies, exclusions |
| Decision record | `Docs/decisions/` | One decision per ADR; immutable once approved |
| Engineering workflow | `Docs/ARVEX-Engineering-Workflow.md` | Phases, skill activation, MCP use, evidence gates |
| Setup or verification guide | `Docs/` | Exact commands, expected output, prerequisites, limitations |

Check for an existing document before creating a new one. Extend the canonical document instead
of creating a second explanation of the same subject.

## Decision records

- Approved ADRs are listed in `Docs/decisions/README.md`. Do not rewrite, renumber, or delete them.
- A new ADR is warranted for a durable architectural choice with meaningful alternatives,
  consequences, or migration cost.
- Use `Status: Proposed` until the user approves it. Do not present a proposal as accepted.
- If a decision changes, create a new ADR that supersedes the old one and update the index.
- An ADR records the decision, context, alternatives, consequences, and verification status. It
  is not a task log or a place to claim unverified runtime behavior.

## Evidence standard

- Every environment claim must name the command or file that proves it.
- Separate **verified**, **not verified**, and **unavailable** results.
- Include exact command lines, exit status, and the relevant observed output.
- Name the environment when results depend on hardware, accounts, SDK packages, or network access.
- Never invent benchmark numbers, device behavior, telemetry, screenshots, links, or completion
  dates. Use an explicit placeholder such as `TBD — requires device verification` when needed.
- Do not include secrets, tokens, account identifiers, or private machine paths beyond the local
  setup paths already approved for this project.

## Writing standard

- Lead with the reader's task and the decision they need to make.
- Use short sections, descriptive headings, tables for comparisons, and numbered steps for actions.
- Put prerequisites before commands and expected results after commands.
- Define abbreviations on first use. Prefer concrete nouns over "it", "this", and "the system".
- Link to the canonical source instead of copying long passages.
- Mark time-sensitive or version-specific guidance with the verified version.
- Keep line length readable in source; use one sentence per line where practical for reviewable diffs.
- Use fenced code blocks with the correct language and copy-ready commands.
- Do not add badges, marketing copy, fabricated metrics, or decorative screenshots.
- Preserve the established ARVEX terminology: **Game Space**, **Performance Center**, **Gaming
  Bar**, and the five approved destinations.

## Workflow

1. Identify the document type and its canonical location.
2. Read the current document and the code or configuration it describes.
3. Check relevant ADRs and `AGENTS.md` for constraints.
4. Draft only the requested scope; do not document planned behavior as implemented.
5. Verify commands and links; mark anything that could not be checked.
6. Update the nearest index or cross-reference when adding a document.
7. Report the files changed and the checks performed.

## Review checklist

- [ ] The document has one clear purpose and audience.
- [ ] Claims match verified code, configuration, or command output.
- [ ] No approved ADR was modified.
- [ ] No product behavior or application code was changed.
- [ ] Existing canonical documentation was extended rather than duplicated.
- [ ] Commands are complete, runnable, and show expected results.
- [ ] Limitations and unverified items are explicit.
- [ ] Relative links resolve from the document's directory.
- [ ] No secret or private credential appears in the text.
