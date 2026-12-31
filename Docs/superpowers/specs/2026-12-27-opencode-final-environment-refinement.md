# ARVEX — OpenCode Final Environment Refinement

- **Date:** 2026-12-27
- **Status:** Complete and verified for the approved environment refinement scope. GitHub/Figma
  authentication, physical-device verification, emulator setup, and Task 2.4F.4C.1 remain
  intentionally deferred.
- **Scope:** Approved OpenCode environment refinement only: five custom agents, six custom
  commands, Playwright browser setup and runtime check, third-party skill CRLF/script audit,
  Product Overview/Design System drift corrections, active-doc tagline correction, model/provider
  inventory, effective-permission analysis, documentation, and handoff. No Android behavior or
  Task 2.4F.4C.1 work was performed.

## 1. Objective and scope

Complete the owner-approved final refinement of the ARVEX OpenCode environment without changing
Android application behavior, without starting Task 2.4F.4C.1, and without discarding any existing
uncommitted work. Deliverables were:

1. Create the five approved custom agents under `.opencode/agents/` with inherited models and
   restrictive permissions.
2. Create the six approved custom commands under `.opencode/commands/` without unsafe shell blocks.
3. Finish Playwright browser setup using the approved fallback order and verify a real browser
   action in isolated headless mode.
4. Update `opencode.json` Playwright browser target and preserve the unsafe-tool deny rule.
5. Verify the four reported third-party skill scripts and document their line-ending state.
6. Correct active-doc drift for product tagline and ADR 0010 Home/Featured/no-Discover rules.
7. Record advertised versus owner-accessible model/provider inventory without invoking paid models
   or changing any default model.
8. Document enforced versus instruction-only permission restrictions and verify all agent/command
   discovery.
9. Update only the necessary documentation, verify repository integrity, and write this
   30-section refinement record.

## 2. Status labels

| Label | Meaning in this document |
| --- | --- |
| **Verified** | A command or direct tool check produced the stated result in this environment on 2026-12-27. |
| **Inherited evidence** | Evidence from a prior fresh run that was not rerun because the relevant build inputs did not change. |
| **Configured, not verified accessible** | Provider/model metadata is advertised and may have stored auth, but no model call or access confirmation was attempted. |
| **Pending owner action** | Deferred action requiring the owner (for example GitHub/Figma sign-in or a future development task). |
| **Unavailable** | Hardware, emulator, account, or package needed for the capability is absent. |
| **Not run** | Intentionally not executed and not claimed as passing. |

## 3. Starting repository state and preserved work

- Branch `master`, `HEAD` `501b035` (`feat(permission): implement shared permission manager`), no
  remotes, nothing staged.
- `git diff --check` exited 0 before edits; `git fsck --full` reported no corruption (only normal
  dangling objects).
- Pre-existing uncommitted Task 2.4F source/tests/docs, launcher-icon assets, `Icons/`, `UI
  Reference Images/`, root `.idea/` metadata, and untracked specifications were preserved
  untouched.
- The stale prunable Windows worktree entry was not pruned.
- The 2026-12-26 CRLF cleanup and 2026-12-27 OpenCode migration remained intact.
- No Android source, test, Gradle, manifest, permission, AIDL, Shizuku, dependency, or toolchain
  file was changed by this refinement.

## 4. Backup and rollback

Before refinement edits, a targeted external backup was created at:

`[private external backup directory]/2026-12-27-opencode-final-refinement/`

`manifest.json` records the creation date, source paths, byte counts, and SHA-256 hashes for 11
files copied under `files/`:

- `AGENTS.md`, `README.md`, `opencode.json`
- `Docs/ARVEX-Engineering-Workflow.md`
- `Docs/ARVEX-Product-Overview.md`
- `Docs/ARVEX-Design-System.md`
- `Docs/superpowers/specs/2026-12-27-opencode-migration-and-development-environment.md`
- `Docs/superpowers/specs/2026-12-23-linux-migration-and-development-handoff.md`
- `.agents/skills/README.md`
- `.agents/skills/arvex-mobile-ux/SKILL.md`
- `.agents/skills/arvex-design-system/SKILL.md`

No credentials, tokens, auth database, `.env` contents, OpenCode state database, or global config
were copied. **Verified:** all 11 backup hashes match `manifest.json`; ten files differ from their
pre-refinement backup as expected, while `.agents/skills/arvex-design-system/SKILL.md` remains
unchanged. Rollback, only with owner approval, restores files from `files/` without Git
reset/discard commands and preserves all pre-existing uncommitted work. The prior migration backup
at `[private external backup directory]/2026-12-27-opencode-migration/` is also preserved.

## 5. OpenCode version and project configuration

**Verified commands/results:**

- `/usr/bin/opencode --version` → `opencode-rune 2.6.7 (stable)`.
- `$HOME/.local/share/rune-opencode.stable/cli/2.6.7-x64-e92f7128630d/opencode-cli --version` →
  `opencode v2.6.7`.
- `opencode-cli plugin list` → `No plugins found`.
- `python3 -m json.tool opencode.json` → valid JSON.
- `opencode-cli reload` → `Configuration reloaded` (exit 0), followed by a successful `mcp list`.
- `opencode-cli debug config` exit 0 returned four config entries including the project
  `opencode.json` and `.opencode/`.

`opencode.json` remains the only project OpenCode configuration; no `opencode.jsonc` was created or
competing config added. The Playwright launch target changed from `chrome` to `chromium` in both
the command arguments and `PLAYWRIGHT_MCP_BROWSER`, so Playwright MCP resolves to the
`chrome-for-testing` channel using the user-local install. The explicit project permission
`playwright_browser_run_code_unsafe` on `*` → `deny`, `share: disabled`, relative `cwd: "."`, MCP
server list, timeouts, telemetry-disable flags, and headless/isolated/service-worker-blocking flags
remain in place. No secret or machine-specific absolute path was added. The legacy mirror
`.agents/mcp.json` was intentionally preserved untouched per the scope's legacy-file constraint; it
still lists the historical `chrome` target while `opencode.json` is authoritative (see §22).

## 6. Non-scope and protected surfaces

- No Android application source, tests, Gradle files, manifest, permissions, AIDL, Shizuku, or
  privileged executor behavior was modified; production privileged execution remains disabled.
- Task 2.4F.4C.1 was not started.
- No commit, push, reset, stash, clean, checkout, branch operation, remote addition, or worktree
  prune occurred.
- No global configuration edit, plugin install, system package install, or `sudo` occurred.
- No GitHub/Figma authentication was attempted; no paid provider was authenticated; no model was
  invoked for access testing; no default model or model configuration was changed.
- No secrets, tokens, auth files, or private user data were printed or copied into the repository
  or backup.

## 7. Custom agents

Created five Markdown agent definitions under `.opencode/agents/`. All use the verified installed
V2 schema: `description`, `mode`, ordered `permissions`; `model` is omitted so each inherits the
owner-selected active model (`None` in API/debug output). No default/built-in agent was replaced.

| Agent file | Mode | Purpose |
| --- | --- | --- |
| `.opencode/agents/arvex-android-engineer.md` | `all` | Approved ARVEX Kotlin/Compose implementation and tests with project guardrails |
| `.opencode/agents/arvex-architect.md` | `subagent` | Read-only architecture, ADR-boundary, and scoped plan review |
| `.opencode/agents/arvex-qa-reviewer.md` | `subagent` | Read-only diff, test coverage, regression evidence, definition-of-done review; may request verification commands |
| `.opencode/agents/arvex-security-reviewer.md` | `subagent` | Read-only permissions, components, storage, overlay, capture, secret, and privileged-boundary review |
| `.opencode/agents/arvex-ui-ux-reviewer.md` | `subagent` | Read-only Compose, token, adaptive-layout, and accessibility review |

All five agent instructions require reading `AGENTS.md` and the workflow, loading matching project
skills, preserving uncommitted work, avoiding secret exposure, not claiming unverified results, and
not committing/pushing or enabling privileged execution. Discovery was verified with
`opencode-cli debug agents` and project-scoped `/api/agent`; the debug list contains the five custom
IDs plus built-ins (`build`, `compaction`, `explore`, `general`, `plan`, `summary`, `title`).

## 8. Custom commands

Created six Markdown command definitions under `.opencode/commands/`, using `description`, `agent`,
`$ARGUMENTS`, and `subagent: true` where delegated. No `!` shell blocks were used so any shell or
verification action goes through normal permission-checked tools. Project-scoped `/api/command`
confirmed all six alongside built-in `init`, `review`, `goal`, and `automation`.

| Command file | Command | Agent / mode | Purpose |
| --- | --- | --- | --- |
| `.opencode/commands/arvex-status.md` | `/arvex-status` | `plan` | Report branch, working tree, environment, MCP, and inherited/fresh verification status without edits |
| `.opencode/commands/arvex-plan.md` | `/arvex-plan` | `arvex-architect`, subagent | Produce a scoped read-only plan with affected files, tests, risks, and verification |
| `.opencode/commands/arvex-review.md` | `/arvex-review` | `arvex-qa-reviewer`, subagent | Review requested or working-tree changes for correctness, architecture, security, accessibility, tests |
| `.opencode/commands/arvex-verify.md` | `/arvex-verify` | `arvex-qa-reviewer`, subagent | Check whether Android inputs changed; run fresh combined Gradle suite only when needed, else report inherited evidence |
| `.opencode/commands/arvex-security.md` | `/arvex-security` | `arvex-security-reviewer`, subagent | Run read-only ARVEX security/privacy review and report evidence-backed findings |
| `.opencode/commands/arvex-handoff.md` | `/arvex-handoff` | `plan` | Produce concise handoff with completed work, evidence, pending items, and changed files |

## 9. Playwright browser setup

Setup followed the approved priority order:

1. **Reuse existing supported system browser:** none found; `google-chrome`, `chromium`,
   `chromium-browser`, and `chrome` were not on `PATH`.
2. **Reuse existing Playwright Chromium:** none installed before this refinement.
3. **Official Playwright browser install, user-local:** executed via the cached official package:
   `node /home/kartick/.npm/_npx/e8e34d7a33c5edf0/node_modules/playwright/cli.js install chromium`.

**Verified installed artifacts (log: `/tmp/opencode/arvex-migration/playwright-install.log`):**

- `$HOME/.cache/ms-playwright/chromium-1259/chrome-linux64/chrome` → `Google Chrome for Testing
  160.0.8195.19`.
- `chromium_headless_shell-1259` and `ffmpeg-1013`, with `INSTALLATION_COMPLETE` markers; total
  `$HOME/.cache/ms-playwright` size 719M.
- Playwright reported that the OS (Zorin/Ubuntu-noble base) was not officially supported and
  downloaded the `ubuntu24.04-x64` fallback build; installation completed without system packages.
- No `sudo`, system browser, OS dependency installation, or personal browser profile was used.

`opencode.json` was updated to `--browser chromium` and `PLAYWRIGHT_MCP_BROWSER=chromium` to use
this user-local build. The existing headless, `--isolated` in-memory profile, blocked service
workers, workspace-root file access, action/navigation timeouts, and
`playwright_browser_run_code_unsafe` deny were preserved.

## 10. Playwright runtime verification

After `opencode-cli reload`, `opencode-cli mcp list` showed `✓ playwright connected` (with
`context7`, `deepwiki`, `mobile-mcp` connected and `github`/`figma` needing authentication). Real
MCP tool checks through the active session on 2026-12-27:

- `browser_navigate` to `https://example.com/` succeeded: page URL `https://example.com/`, title
  `Example Domain`.
- `browser_snapshot` returned the accessibility snapshot.
- `browser_take_screenshot` with `scale: "css"` succeeded and wrote a temporary PNG under
  `.playwright-mcp/` (84,749 bytes, removed afterward).
- `browser_close` succeeded and reported no open tabs.
- Cleanup `rm -rf .playwright-mcp` exited 0; `.playwright-mcp` is absent and no Chromium browser
  process remains. The configured `playwright-mcp` server process remains running as expected for
  the connected MCP transport.

`playwright_browser_run_code_unsafe` was not invoked; its denial is enforced by the project rule
and appears in the effective permissions of the `build` agent and all five custom agents. Browser
verification only validates web browsing in isolated headless mode; it does not validate native
Android UI. Evidence: `/tmp/opencode/arvex-migration/refinement-evidence.txt`.

## 11. Third-party skill CRLF and script audit

All 30 project skill directories under `.agents/skills/` remain present (16 project-authored, 14
third-party with licenses). **Verified audit:** all 190 non-`__pycache__` files and all 41 script
files under `.agents/skills/` contain zero CR bytes (LF-only). The four previously reported
third-party scripts were checked against `HEAD` and syntax-checked:

| Script | Bytes | CR / LF | SHA-256 (first 16) | Matches `HEAD` | Syntax check |
| --- | ---: | ---: | --- | --- | --- |
| `brainstorming/scripts/stop-server.sh` | 3,263 | 0 / 120 | `0b5ccbbd57f62d3e` | Yes | `bash -n` exit 0 |
| `ui-ux-pro-max/scripts/tests/test_catalog_summary_line_endings.py` | 2,947 | 0 / 78 | `fa6ff09f0ec2c990` | Yes | Python parse OK |
| `ui-ux-pro-max/scripts/validate_data.py` | 52,683 | 0 / 1,103 | `78afcf554f71644c` | Yes | Python parse OK |
| `unslop-anything/scripts/detect.js` | 449,239 | 0 / 8,391 | `72a9f9df0be7fac3` | Yes | `node --check` exit 0 |

Conclusion: the reported CRLF condition was already cleaned in the 2026-12-26 backup/cleanup; the
four files match `HEAD`, are LF-only, and parse/check cleanly. No skill code fix or skill
modification was needed beyond fixing one stale `discover` documentation word in
`.agents/skills/arvex-mobile-ux/SKILL.md` and updating `.agents/skills/README.md` with this verified
state. No skill was added, deleted, or renamed; no plugins were installed.

## 12. Effective permissions and enforcement boundaries

Project-scoped `/api/agent` and `opencode-cli debug agents` were inspected after reload. Every agent
inherits these baseline rules: `*` on `*` → `allow`; `read` on `*.env` and `*.env.*` → `ask`,
`read` on `*.env.example` → `allow`; project `playwright_browser_run_code_unsafe` on `*` → `deny`;
inherited `browser` on `*` → `deny` and `skill` on `browser` → `deny`. Custom agent rules add:

| Agent | Additional effective rules |
| --- | --- |
| `arvex-android-engineer` | `shell` → deny for `git add *`, `git commit *`, `git push *`, `git reset *`, `git stash *`, `git clean *`, `git restore *`, `git worktree prune *`, `git worktree remove *`, `sudo *`, `su *`; all other shell/workspace tools remain allowed by default (approval still applies per normal flow) |
| `arvex-architect` | `edit *` deny; `shell *` deny; `subagent *` deny; `playwright_*`, `mobile-mcp_*`, `browser`, `skill browser` deny |
| `arvex-qa-reviewer` | `edit *` deny; `subagent *` deny; `shell *` → ask; `shell` denies for `git add *`, `git commit *`, `git push *`, `git reset *`, `git stash *`, `git clean *`, `git restore *`, `sudo *`, `su *`; no Playwright/device-specific deny beyond baseline browser/unsafe rules |
| `arvex-security-reviewer` | Same as `arvex-qa-reviewer` plus `playwright_*` and `mobile-mcp_*` deny |
| `arvex-ui-ux-reviewer` | `edit *`, `shell *`, `subagent *`, `playwright_*`, `mobile-mcp_*`, `browser`, `skill browser` deny |

**Enforced by OpenCode permission configuration (verified in effective rules):** tool-call gating
for edit/shell/subagent/browser/Playwright/mobile-mcp/skill actions, the environment-file read
`ask` prompts, the project unsafe Playwright code-tool deny, and browser/browser-skill deny. No
destructive permission test (staging, committing, pushing, or probing a denied mutation) was run.

**Instruction-only or best-effort restrictions:** shell resource patterns are command-string
matching, not an OS sandbox or proof against aliases, quoting, indirection, alternate flags, or
compound commands. They supplement, not replace, the explicit instructions not to stage, commit,
push, reset, stash, clean, restore, prune worktrees, use `sudo`/`su`, print secrets, read protected
env files, install tools, perform device actions, or enable privileged execution. `arvex-qa-reviewer`
and `arvex-security-reviewer` shell commands require approval, but approval decisions still depend
on the owner reviewing the requested command. No managed/project security rule was weakened;
`opencode.json` retains the existing deny and `share: disabled`.

## 13. Security and privacy audit

- `opencode-cli auth list` was read only to record stored-service labels (FreeModel, Gemini API key,
  GitHub Copilot 2, OpenAI, OpenRouter, TokenRouter) without printing any credential/token values.
  No auth database was copied to the backup or repository.
- Credential material remained outside the repository; no token, password, signing key, or service
  password was printed into chat, docs, backups, or config.
- Changed/new files were scanned for obvious secret/path patterns; the matches were only permission
  text mentioning the word "secrets"/"passwords" and documentation.
- No source code, `.env` values, or private data were sent to remote MCP servers. Only public
  example.com browser navigation and earlier public Context7/DeepWiki checks were used.
- Playwright Chromium was downloaded from the official Playwright CDN via the cached Playwright
  package; no personal profile or system browser was connected.
- GitHub and Figma authentication remains pending and deliberately unrequested in this refinement;
  no authenticated call was attempted.
- No Android manifest/permission/AIDL/Shizuku/privileged-executor change was made; production
  privileged execution remains disabled and pre-existing uncommitted privileged work was not
  modified.

## 14. Documentation and skill updates

Targeted edits only:

| File | Change |
| --- | --- |
| `opencode.json` | Playwright browser target `chrome` → `chromium` in args/env; preserved all other settings and unsafe-tool deny |
| `AGENTS.md` | Added `.opencode` layout, agent/command/model/MCP verified baseline, active tagline **Beyond Games** |
| `README.md` | Corrected tagline; documented custom agents/commands and Playwright; marked Android regression inherited; added refinement spec link and status |
| `Docs/ARVEX-Engineering-Workflow.md` | Documented agents/commands, effective permission caveats, updated Playwright/MCP rows and environment baseline, skill CRLF verification, model inventory pointer |
| `Docs/ARVEX-Product-Overview.md` | Corrected tagline/status/date; aligned Home with ADR 0010 (Featured banner first, no Discover); updated Suggested Games open question |
| `Docs/ARVEX-Design-System.md` | Updated date; replaced Discover responsive entry with Featured banner; aligned content-source rule with ADR 0010 |
| `.agents/skills/README.md` | Recorded LF-only/script audit and refinement spec link |
| `.agents/skills/arvex-mobile-ux/SKILL.md` | Replaced stale `discover` in Home navigation list with featured banner ordering |
| `Docs/superpowers/specs/2026-12-27-opencode-migration-and-development-environment.md` | Added resolution/refinement pointers in status, CRLF, browser, agents/commands, findings, pending lists, and handoff notes while preserving historical evidence |
| `Docs/superpowers/specs/2026-12-23-linux-migration-and-development-handoff.md` | Added refinement spec link and next-task note to the historical context block only |
| `Docs/superpowers/specs/2026-12-27-opencode-final-environment-refinement.md` | New 30-section refinement record |
| `.opencode/agents/*.md`, `.opencode/commands/*.md` | New five agents and six commands |

Accepted ADRs 0001–0016 were not edited; pre-existing `Docs/decisions/README.md` and untracked
ADR 0015/0016 work were left as found. No Android files, skills content other than the one
documentation line above, icons, reference images, or historical evidence bodies were rewritten.

## 15. Approved tagline resolution

Approved resolution: use **Beyond Games** in active documentation, matching the implemented
string resources and approved sources (`Android/app/src/main/res/values/strings.xml` lines 23 and
240, `Docs/ARVEX-Feature-Specifications.md` line 17, `Docs/ARVEX-Development-Roadmap.md` line 50,
and ADR 0011/onboarding records). Active docs corrected: `README.md` title, `AGENTS.md` product
line, and `Docs/ARVEX-Product-Overview.md` identity line. Historical specs and accepted ADRs were
left untouched. **Verified:** `rg "Beyond Gaming"` outside historical specs/ADRs returns no
matches after the edits.

## 16. Product Overview and Design System drift corrections

Aligned active docs with accepted ADR 0010 without changing Android behavior:

- **`Docs/ARVEX-Product-Overview.md`:** status updated to current Phase 1/uncommitted Task 2.4F
  state and date 2026-12-27; Home is header + five content areas in order **Featured banner**,
  Recently Played, Installed Games, Performance Overview, Suggested Games; no Discover section.
  Featured banner uses the bundled local editorial catalog (manual swipe, no auto-rotation, hidden
  when empty, no ads/sponsored placement, no invented content or Play action without a real launch
  target). Rich artwork allowed only for Featured banner and Suggested Games from documented
  legitimate sources; Suggested Games shows an honest empty state until its source is approved.
  Open question updated from `Discover/Suggested Games` to `Suggested Games` while noting the
  ADR 0010 Featured catalog.
- **`Docs/ARVEX-Design-System.md`:** §6 responsive note replaces the Discover entry with a
  full-width Featured banner within content max width; §8 content-source rule now states Featured
  banner uses the bundled local editorial catalog (ADR 0010) and Suggested Games needs a documented
  legitimate source with honest empty state until approved; date updated to 2026-12-27.
- **`.agents/skills/arvex-mobile-ux/SKILL.md`:** navigation list now says featured banner, recently
  played, installed games, performance overview, suggested games; the later Home section already
  stated no Discover section.
- Remaining `Discover`-like matches in active docs are only lifecycle-gate wording, "no Discover
  section" statements, package-visibility "game discovery", or general "auto-discovered/
  discoverability" terms, not a Home section.

## 17. Model and provider inventory

Method: read-only inspection of saved local API snapshots
(`/tmp/opencode/arvex-migration/api_api_model.out`, `api-provider.out`) and safe
`opencode-cli auth list` labels. No model was invoked, no provider was authenticated, no paid
model was called, and no default/config model was changed.

**Current active session model:** `opencode/deepseek-v4.1-flash-free` (zero cost; 200,000 context;
32,000 output; text/image input; variants `low`, `high`, `max`). The catalog has **509 model
records across 7 providers**:

| Provider | Activation | Models | Zero-cost catalog models | Stored auth observed | Classification |
| --- | --- | ---: | ---: | --- | --- |
| `opencode` | `enabled` | 9 | 9 | built-in/public key | **Owner-accessible now** (all 9 catalog-listed as zero cost) |
| `openrouter` | `auto` | 351 | 16 | OpenRouter stored | Advertised/configured; accessibility/cost not verified |
| `tokenrouter` | `auto` | 119 | 2 | TokenRouter stored | Advertised/configured; accessibility/cost not verified |
| `google` | `auto` | 20 | 2 | Gemini API key stored | Advertised/configured; accessibility/cost not verified |
| `freemodel` | `auto` | 5 | 0 | FreeModel stored | Advertised/configured; costs listed, not verified accessible |
| `github-copilot` | `auto` | 1 | 0 | GitHub Copilot 2 stored | Advertised/configured; no cost metadata; not verified accessible |
| `claude-agent` | `auto` | 4 | 0 | none observed | Advertised/configured integration only; not verified accessible |

`OpenAI` also appears in `auth list` as a stored service but is not one of the 7 advertised model
providers in the snapshot; it was not investigated further and no credential was read.

**The 9 zero-cost `opencode/*` models directly accessible with the built-in key:**
`deepseek-v4.1-flash-free`, `muse-ember-1.1-free`, `flint-v1.1-free`, `hy4-flash-free`,
`iceman-free`, `nemotron-3.5-super-vl-free`, `mimo-v2.6-flash-free`,
`nemotron-3.5-lightning-free`, and `big-pickle`. All are enabled/active in the catalog; actual
availability can still change over time.

**Other catalog zero-cost entries (advertised only, not access-verified):** OpenRouter (16):
`prime-intellect/intellect-4:free`, `recursive/flint-v1.1:free`, `scaledown/toolcall:free`,
`particle-ai/particle-1:free`, `liquid/lfm-3-1.7b:free`, `nvidia/nemotron-3.5-super-vl:free`,
`z-ai/glm-5.3:free`, `nvidia/nemotron-3.5-lightning:free`, `openrouter/fusion`,
`nvidia/nemotron-3-ultra-550b-a55b:free`, `nvidia/nemotron-3-nano-omni-30b-a3b-reasoning:free`,
`openrouter/pareto-code`, `google/gemma-4-26b-a4b-it:free`, `google/gemma-4-31b-it:free`,
`openrouter/free`, `openrouter/auto`; TokenRouter (2):
`deepseek/deepseek-v4.1-flash-1214-free`, `z-ai/glm-5.3-free`; Google (2):
`gemma-4-26b-a4b-it`, `gemma-4-31b-it`. A zero catalog price does not guarantee quota, routing
availability, or absence of provider terms/limits.

**Recommendations only (no changes made):** keep the current `opencode/*` zero-cost model as the
default unless the owner chooses otherwise; use other zero-cost `opencode/*` models for
experimentation; treat third-party zero-cost entries as advertised candidates and verify quota,
terms, and cost manually before selecting them; do not hard-code provider/model IDs in project
agents/commands (they inherit the active model). No paid model should be selected or invoked
without explicit owner approval.

## 18. Verification evidence summary

| Check | Command / action | Result |
| --- | --- | --- |
| Config JSON | `python3 -m json.tool opencode.json` | Valid, exit 0 |
| Config reload | `opencode-cli reload` | `Configuration reloaded`, exit 0 |
| Agents discovery | `opencode-cli debug agents`; project `/api/agent` | 5 custom agents + 7 built-ins; all custom `model=None`; correct modes/rules |
| Commands discovery | project `/api/command` | 6 custom commands + 4 built-ins present |
| Plugins | `opencode-cli plugin list` | `No plugins found` |
| MCP status | `opencode-cli mcp list` | `context7`, `deepwiki`, `mobile-mcp`, `playwright` connected; `github`, `figma` need auth |
| Playwright install | `node .../playwright/cli.js install chromium` | Chromium 160.0.8195.19 user-local, 719M, exit 0; no `sudo` |
| Playwright runtime | navigate/snapshot/screenshot/close on example.com | Succeeded isolated headless; artifacts removed; no browser process left |
| Skill line endings/scripts | Python byte audit; `bash -n`; Python parse; `node --check` | 190 files / 41 scripts, 0 CR bytes; 4 scripts match HEAD; syntax checks exit 0 |
| Permissions | `debug agents` and project `/api/agent` | Deny/ask rules confirmed; unsafe code tool denied in build and all custom agents |
| Git diff check | `git diff --check` | Exit 0 |
| Git integrity | `git fsck --full` | No corruption; only dangling objects |
| Android regression | See §19 | Inherited fresh evidence from 2026-12-27, not rerun |

Evidence artifacts are listed in §30.

## 19. Android regression evidence (inherited)

The combined Android suite was **not rerun** by this refinement because no Android build input
(source, test, Gradle, manifest, dependency, resource, or toolchain file) was changed. The fresh
2026-12-27 regression from the migration is inherited evidence:

- Working directory `Android/`; `JAVA_HOME="$HOME/.jdks/temurin-25"`,
  `ANDROID_HOME="$HOME/Android/Sdk"`, `ANDROID_SDK_ROOT="$ANDROID_HOME"`.
- Command: `./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --rerun-tasks`.
- Result: exit 0, `BUILD SUCCESSFUL in 2m 23s`, 61 tasks executed; 642 unit tests in 58 XML
  result files with 0 failures/errors/skipped; lint 0 errors / 21 warnings; AndroidTest Kotlin
  compilation passed; debug APK `Android/app/build/outputs/apk/debug/app-debug.apk` 36,354,303
  bytes. Log: `/tmp/opencode/arvex-migration/gradle-regression.log`, exit file
  `/tmp/opencode/arvex-migration/gradle-regression.exit`. Target: Linux host JVM/Gradle, no
  device/emulator. This inheritance is stated explicitly wherever cited; no fresh Gradle claim is
  made.

## 20. OpenCode discovery and status evidence

- `opencode-cli debug agents` returned: `arvex-android-engineer` (`all`), `arvex-architect`,
  `arvex-qa-reviewer`, `arvex-security-reviewer`, `arvex-ui-ux-reviewer` (all `subagent`), plus
  built-ins `build`, `compaction`, `explore`, `general`, `plan`, `summary`, `title`. All custom
  agents report `model: None`.
- Project-scoped API (URL-encoded location required:
  `/api/agent?location%5Bdirectory%5D=%2Fmnt%2FD84E68114E67E6AA%2FARVEX` and same for
  `/api/command`) returned all five custom agents and all six custom commands.
- `opencode-cli mcp list` after reload: `✓ context7 connected`, `✓ deepwiki connected`,
  `⚠ figma needs authentication`, `⚠ github needs authentication`, `✓ mobile-mcp connected`,
  `✓ playwright connected`.
- `opencode-cli debug config` exit 0; four config entries including `opencode.json` and
  `.opencode/`; no global config modification was made.
- Saved evidence: `/tmp/opencode/arvex-migration/debug-agents-final.json`,
  `api-agent-final.json`, `api-command-final.json`, `debug-config-final.json`,
  `refinement-evidence.txt`.

## 21. Git repository state and diff checks

- Branch `master`, `HEAD` `501b035`, no remotes, nothing staged (`git diff --cached --stat` empty).
- `git diff --check` exits 0 after all edits; `git fsck --full` reports no corruption (only normal
  dangling objects).
- No commit, push, reset, checkout, stash, clean, or prune was performed.
- Relative to the pre-refinement initial snapshot, the working tree now additionally shows
  `.opencode/` (new untracked), the new refinement spec (untracked), and refinement edits to
  `Docs/ARVEX-Product-Overview.md` and `Docs/ARVEX-Design-System.md`, alongside the already
  modified migration docs/config; all pre-existing Task 2.4F Android modifications/deletions and
  untracked assets/docs remain present. No Android source/test/build file changed from the initial
  snapshot because of this refinement.
- `opencode.json` diff includes the migration's earlier changes plus the refinement's
  `chrome` → `chromium` change; it contains no secret or machine path.

## 22. Unverified, pending, and blocked items

- **GitHub/Figma authentication:** still `needs authentication`; deliberately deferred per scope.
  Do not request authentication as part of this refinement.
- **Physical device:** no local ADB device attached; device launch, instrumentation tests, and
  Shizuku physical flows remain unverified on Linux.
- **Emulator/AVD:** none configured; emulator boot and connected tests not run.
- **Playwright and Android:** browser actions are verified only for web content; they do not
  validate native Android UI.
- **Non-OpenCode model access:** only the nine zero-cost `opencode/*` models are treated as
  directly owner-accessible via the built-in key. Other providers/models are advertised/configured
  only and were not invoked; actual accessibility, quota, terms, and costs remain unverified.
- **Legacy MCP mirror:** `.agents/mcp.json` was preserved untouched as a legacy Freebuff file and
  still lists `chrome`; `opencode.json` (active config) uses `chromium`. Sync the legacy file only
  if a later approved maintenance task chooses to do so.
- **Semgrep:** not configured; hosted requires a paid authenticated AppSec account and standalone
  project is archived. Use lint plus manual `security-review`.
- **New refinement spec:** untracked and unstaged, like the existing uncommitted work; no commit
  was requested.

## 23. Limitations and honest caveats

- OpenCode permission rules gate tool calls but are not an OS-level sandbox; shell patterns are
  best-effort string matching and can be bypassed by command construction. Treat instructions and
  owner approval as mandatory controls.
- `playwright_browser_run_code_unsafe` denial was verified from effective permission configuration,
  not by attempting to execute the denied tool.
- The model catalog is metadata at snapshot time; catalog availability, free pricing, and routing
  can change. No runtime model-quality/accessibility benchmark was performed.
- Skill verification checked line endings, `HEAD` equality, and syntax parsing only; it did not run
  third-party skill test suites or workflows.
- Browser runtime verification used one public example page; it did not test authentication,
  downloads, app-specific sites, or Android UI.
- Android build/test/lint evidence is inherited from the earlier fresh 2026-12-27 run and remains
  valid only while Android build inputs are unchanged.
- OpenCode CLI path is version-specific; re-verify after any upgrade. No plugin or global config
  change was made.

## 24. Backup manifest verification and rollback

`[private external backup directory]/2026-12-27-opencode-final-refinement/manifest.json` was parsed and all 11
`files/` copies re-hashed: **all hashes match**. Changed relative to backup: `AGENTS.md`,
`README.md`, `opencode.json`, `Docs/ARVEX-Engineering-Workflow.md`,
`Docs/ARVEX-Product-Overview.md`, `Docs/ARVEX-Design-System.md`, the migration spec, the historical
handoff note, `.agents/skills/README.md`, and `.agents/skills/arvex-mobile-ux/SKILL.md`;
`.agents/skills/arvex-design-system/SKILL.md` is unchanged. Rollback is manual and owner-approved:
copy the relevant backup file(s) back from `files/` (no Git reset/discard), remove `.opencode/`
and the new refinement spec only if discarding this refinement is explicitly approved, and preserve
all pre-existing uncommitted Task 2.4F/assets/docs. The Playwright user-local browser cache and
external `/tmp/opencode` evidence were not added to the repository.

## 25. Changed and created file inventory

**New untracked files:**

- `.opencode/agents/`: `arvex-android-engineer.md`, `arvex-architect.md`, `arvex-qa-reviewer.md`,
  `arvex-security-reviewer.md`, `arvex-ui-ux-reviewer.md`
- `.opencode/commands/`: `arvex-status.md`, `arvex-plan.md`, `arvex-review.md`,
  `arvex-verify.md`, `arvex-security.md`, `arvex-handoff.md`
- `Docs/superpowers/specs/2026-12-27-opencode-final-environment-refinement.md` (this file)

**Modified existing files:**

- `opencode.json`
- `AGENTS.md`, `README.md`
- `Docs/ARVEX-Engineering-Workflow.md`, `Docs/ARVEX-Product-Overview.md`,
  `Docs/ARVEX-Design-System.md`
- `Docs/superpowers/specs/2026-12-27-opencode-migration-and-development-environment.md`
- `Docs/superpowers/specs/2026-12-23-linux-migration-and-development-handoff.md`
- `.agents/skills/README.md`, `.agents/skills/arvex-mobile-ux/SKILL.md`

No other files were edited by this refinement. Pre-existing uncommitted modifications and
untracked files listed in §3 remain as found.

## 26. Owner approval boundaries and security-sensitive rules

Approved and completed in this refinement: creating the five agents and six commands, user-local
official Playwright Chromium installation, active `opencode.json` browser-target adjustment,
documentation/skill-note alignment, and read-only audits. Still requiring explicit owner approval:
GitHub/Figma authentication; any device action or emulator/AVD creation; commits, staging, pushes,
remote additions, worktree pruning/cleanup, global config edits, plugins, system packages/`sudo`;
selecting/invoking paid models or providers; new dependencies or app features; and starting Task
2.4F.4C.1. Security rules retained: no secrets in repo/chat/backup, no personal browser profile,
no weakening of permissions, no production privileged execution, no destructive Git operations,
and no claiming unattended/paid service setup.

## 27. Handoff instructions

1. Read `AGENTS.md`, `Docs/ARVEX-Engineering-Workflow.md`, and this specification.
2. Verify the live environment from the repository root without printing secrets:
   ```bash
   export OPENCODE_CLI="$HOME/.local/share/rune-opencode.stable/cli/2.6.7-x64-e92f7128630d/opencode-cli"
   "$OPENCODE_CLI" --version
   "$OPENCODE_CLI" mcp list
   "$OPENCODE_CLI" debug agents
   "$OPENCODE_CLI" plugin list
   ```
   Use URL-encoded project location when querying `/api/agent` or `/api/command`.
3. Use the custom commands (`/arvex-status`, `/arvex-plan`, `/arvex-review`, `/arvex-verify`,
   `/arvex-security`, `/arvex-handoff`) for their read-only/review roles; all custom agents inherit
   the active model and should not be edited to hard-code model IDs without approval.
4. Keep Playwright on the isolated user-local Chromium configuration; do not connect a personal
   profile, weaken the unsafe-tool deny, or install system Chrome without approval.
5. Rerun the combined Gradle suite only if Android build inputs change or a failure needs
   investigation; otherwise cite the inherited 642-test evidence in §19 as inherited.
6. Do not request GitHub/Figma auth, connect devices, create emulators, commit/push, change global
   config, or start the next development task without owner direction.
7. Preserve the backups and uncommitted work until the owner accepts the refinement.

## 28. Maintenance triggers

Re-verify and update this document and `Docs/ARVEX-Engineering-Workflow.md` when: OpenCode is
upgraded (CLI path, schema, reload, effective permissions, agent/command discovery, MCP status);
Playwright MCP or Chromium is upgraded/moved (recheck `chromium` channel resolution and isolated
headless runtime); MCP servers or auth state change; model catalog/default changes; Android build
inputs change (rerun regression); or permission/agent/command files change (recheck effective
rules and enforcement-versus-instruction documentation). Optionally sync the legacy
`.agents/mcp.json` mirror only under a separately approved maintenance change. Keep historical
evidence and accepted ADRs intact.

## 29. Next approved development task

The next approved development task remains **Task 2.4F.4C.1 — Executor Security and Lifecycle
Refinement**. It has **not** been started by this environment refinement. Production privileged
execution remains disabled, no executor code/tests changed, and no owner approval for starting
2.4F.4C.1 was given in this task.

## 30. Completion status and evidence index

**Completed and verified on 2026-12-27:**

- Five custom agents and six custom commands created, discovered, model-inheriting (`model=None`),
  and effective-permission verified; `opencode.json` valid/reloaded.
- Playwright browser setup completed via official user-local Chromium (no `sudo`/system deps);
  isolated headless navigate/snapshot/screenshot verified and artifacts/processes cleaned up;
  unsafe code tool deny retained.
- Skill CRLF/script audit verified LF-only across 190 files/41 scripts; four reported scripts match
  `HEAD` and pass syntax checks; no skill code fix needed.
- Active docs tagline corrected to **Beyond Games**; Product Overview/Design System/mobile-UX skill
  aligned with ADR 0010; migration spec/handoff reconciled with resolution pointers.
- Model/provider inventory recorded (509 models, 7 providers, 9 zero-cost `opencode/*` directly
  accessible, others advertised/configured only); no model invoked/default changed.
- Security/privacy audit passed; no secrets copied/printed; production privileged execution remains
  disabled; Android regression evidence inherited untouched.
- Git checks clean (`git diff --check` exit 0; fsck no corruption); uncommitted work preserved; no
  commits/pushes/resets/stashes; backups verified.

**Evidence artifacts (outside repository unless noted):**

- Backup and manifest: `[private external backup directory]/2026-12-27-opencode-final-refinement/` (11 files,
  hashes verified); prior migration backup preserved.
- Refinement runtime/discovery evidence: `/tmp/opencode/arvex-migration/refinement-evidence.txt`,
  `debug-agents-final.json`, `api-agent-final.json`, `api-command-final.json`,
  `debug-config-final.json`, `playwright-install.log`.
- Model/provider snapshots: `/tmp/opencode/arvex-migration/api_api_model.out`,
  `api-provider.out`, `api-integration.json`.
- Android inherited regression: `/tmp/opencode/arvex-migration/gradle-regression.log`,
  `gradle-regression.exit`; initial status snapshot `initial-status.txt`.
- Tracked/untracked refinement files: §25; this file is the authoritative refinement and handoff
  record.
