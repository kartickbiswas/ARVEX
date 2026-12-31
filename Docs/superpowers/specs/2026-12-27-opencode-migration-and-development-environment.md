# ARVEX — OpenCode Migration and Development Environment

- **Date:** 2026-12-27
- **Status:** Environment and workflow migration complete and verified. The approved follow-up
  [final environment refinement](2026-12-27-opencode-final-environment-refinement.md) completed
  the Playwright browser setup, created the five custom agents and six commands, aligned
  product/design docs, verified skill line endings, and recorded the model inventory and effective
  permissions. GitHub/Figma authentication and device/emulator checks remain pending or unavailable
  as listed below.
- **Scope:** Migrate the ARVEX development workflow from Freebuff back to OpenCode, validate the
  local Android toolchain, project configuration, skills, and MCP servers, and document the
  verified state. No app feature, Task 2.4F.4C.1 implementation, Android source, test, Gradle
  dependency, manifest, permission, AIDL, Shizuku, or toolchain-version change was made by this
  migration.
- **Primary agent:** OpenCode 2.6.7 (Desktop and CLI), project-local V2 configuration in
  [`opencode.json`](../../../opencode.json), canonical instructions in
  [`AGENTS.md`](../../../AGENTS.md).

## 1. Objective, scope, and non-scope

**Objective:** Restore OpenCode as the primary coding agent for ARVEX without losing uncommitted
work, skills, legacy configuration, or approved product/architecture decisions; verify the
environment with real command and tool evidence; and leave a clear handoff.

**In scope:**

- Project-local OpenCode configuration and validation.
- Canonical instruction migration from `.pi/APPEND_SYSTEM.md` to `AGENTS.md` while retaining the
  legacy file as a compatibility pointer.
- Skill discovery and loadability verification.
- MCP server configuration, connectivity, and functional checks.
- Android toolchain, SDK, device/emulator, and browser readiness verification.
- Documentation, handoff, backup, rollback, and honest verification records.
- Proposal only (no creation) for optional project agents and commands. Those proposals were
  later approved and implemented in the follow-up
  [final environment refinement](2026-12-27-opencode-final-environment-refinement.md).

**Explicit non-scope:**

- No app feature work, no Task 2.4F.4C.1 implementation, no Android application/test/build-file
  edits, no permission or manifest changes, no new dependencies, no toolchain version bumps.
- No commit, push, reset, stash, clean, branch operation, or pruning of the existing stale
  worktree entry.
- No credential/auth-database copy, secret exposure, `sudo`, global configuration edit, plugin
  installation, or third-party package/script installation.
- No creation of custom agents or commands until the owner approves them.
- No browser, Chrome, or emulator installation.

## 2. Outcome summary and status labels

| Label | Meaning in this document |
| --- | --- |
| **Verified** | A command or direct tool check produced the stated output in this environment on 2026-12-27. |
| **Configured, not authenticated** | The integration is configured and reachable, but requires the owner to sign in manually. |
| **Connected, action unavailable** | The MCP connection succeeded, but the underlying dependency needed for an action is missing. |
| **Unavailable** | The action cannot run here because hardware, browser, account, or package is missing. |
| **Pending approval** | A safe proposal is documented; no file or configuration was created without owner approval. |
| **Not run** | The check was intentionally not executed and is not claimed as passing. |

**Verified outcome:** OpenCode 2.6.7 is the primary agent; project-local config loads with sharing
disabled; `AGENTS.md` is canonical and auto-discovered; all 30 project skills are discovered and
representative skills load; MCP servers are configured and checked; the fresh combined Gradle
regression suite passed; uncommitted work was preserved.

## 3. Starting repository state and preserved work

At the start of this migration and again at final verification:

- Branch `master`; latest commit `501b035` (`feat(permission): implement shared permission manager`);
  no remotes; nothing staged.
- Pre-existing uncommitted work was preserved untouched: Task 2.4F privileged source/tests/docs,
  launcher-icon assets, `Icons/` and `UI Reference Images/` assets, root `.idea/` metadata, and the
  existing untracked specs. This migration added no Android source, test, Gradle, manifest, or
  resource changes.
- The stale prunable Windows worktree entry
  (`C:/Users/MrKartick/.deepai-code/worktrees/ARVEX/t3-ec3ccba3`) remains and was not pruned.
- Historical migration/handoff documents were preserved; notes were added only where needed to
  identify them as historical or superseded, and the new migration record is this file.

## 4. Backup and rollback

Before editing tracked files, a targeted backup of every file changed by this migration was
created outside the repository at:

`[private external backup directory]/2026-12-27-opencode-migration/`

The backup contains `files/` mirroring the repository-relative paths and a `manifest.json` with
the creation timestamp, source path, byte counts, and SHA-256 hashes for 12 files:

- `opencode.json`, `AGENTS.md`, `.pi/APPEND_SYSTEM.md`, `README.md`
- `Docs/ARVEX-Engineering-Workflow.md`, `Docs/ARVEX-Freebuff-Environment-Migration.md`
- `.agents/skills/README.md`
- `.agents/skills/documentation/SKILL.md`, `arvex-feature-development/SKILL.md`,
  `arvex-design-system/SKILL.md`, `arvex-mobile-ux/SKILL.md`, `material3-design/SKILL.md`

No credentials, tokens, auth database, `$HOME/.config/opencode`, or state database was copied to
the backup. Rollback can restore these 12 files from `files/` without using Git reset or discard
commands; rollback would remove this migration's documentation/config edits and should be done
with owner approval. This migration itself created no commits or stashes.

## 5. OpenCode version, provenance, and active session

**Verified:**

- `/usr/bin/opencode --version` → `opencode-rune 2.6.7 (stable)`.
- Installed package query: `opencode 2.6.7` (maintainer `Anomaly <support@opencode.ai>`).
- CLI helper:
  `$HOME/.local/share/rune-opencode.stable/cli/2.6.7-x64-e92f7128630d/opencode-cli --version`
  → `opencode v2.6.7`.
- Background service status: `http://127.0.0.1:49374`.
- Active session environment: `OPENCODE=1`, `OPENCODE_CLIENT=desktop`, `AI_AGENT=opencode`.
- Project model catalog verified the active free model `opencode/deepseek-v4.1-flash-free`
  (0 input/output cost, 200,000 context, 32,000 output, text/image input, `low`/`high`/`max`
  variants). No model configuration was changed.
- `opencode-cli plugin list` → `No plugins found`.

The installed OpenCode is not the unrelated old `opencode-rune` rendering tool noted in the
2026-12-23 handoff; the current package is the OpenCode coding agent/desktop application. The CLI
executable path is version-specific and should be re-checked if OpenCode is upgraded.

## 6. Configuration schema and field verification

The official schema at `https://opencode.ai/config.json` was inspected before editing. Verified
field facts used below:

- Top-level `$schema`, `share`, `mcp`, `permissions`, and `instructions` are valid fields.
- `share` accepts `manual`, `auto`, or `disabled`.
- `mcp.servers` holds local/remote server entries; local entries require `type` and `command`,
  and `cwd` is a relative path resolved from the workspace when not absolute.
- `permissions` is an ordered rule list; the last matching rule wins and no match defaults to
  `ask`.
- `update` is a global-only setting (defaults to `notify`); a project-level `update` field is
  ignored, so none was added to `opencode.json`.
- The existing `instructions` field was removed because OpenCode auto-discovers root `AGENTS.md`;
  leaving `.pi/APPEND_SYSTEM.md` there would load the retired instruction copy a second time.

**Validation evidence:** `python3 -m json.tool opencode.json` passed; `opencode-cli reload`
returned `Configuration reloaded` with exit status 0; `opencode-cli debug config` exit status 0
showed the project document at `opencode.json` with only `$schema`, `share`, `permissions`, and
`mcp`, while the global document holds only `experimental.mcp_apps`. Live validation was also
performed through the active session after reload.

## 7. Project-local configuration changes

`opencode.json` is now project-local V2 configuration with no machine-specific path:

- `"share": "disabled"`.
- Removed `"instructions": [".pi/APPEND_SYSTEM.md"]`.
- The `mobile-mcp` and `playwright` local entries use `"cwd": "."` instead of the old absolute
  workspace path.
- Preserved the six MCP server definitions (`context7`, `deepwiki`, `github`, `figma`,
  `mobile-mcp`, `playwright`), their timeouts, launch arguments, and privacy environment flags.
- Preserved the explicit project permission:
  `playwright_browser_run_code_unsafe` on `*` → `deny`.
- `.agents/mcp.json` remains as a legacy Freebuff-compatible mirror of the same six servers and
  was not modified; it contains no absolute workspace path.

## 8. Sharing, update policy, secrets, and machine paths

- Automatic/public session sharing is disabled at the project level (`share: disabled`).
- No `update` setting was added to the project config, because the installed V2 schema ignores
  project-level update settings. Auto-updates were not enabled or configured globally. The global
  config was not edited; only its existing `experimental.mcp_apps: true` was observed.
- Tracked project config contains no secrets, tokens, passwords, credentials, private keys, or
  absolute machine paths (`rg` found none in `opencode.json`, `.agents/mcp.json`, and the edited
  configuration/documentation files).
- Authentication material remains outside the repository. The local OpenCode service password was
  not printed or copied; only the service was queried locally for verification.

## 9. Canonical instructions migration (`AGENTS.md` and legacy `.pi/APPEND_SYSTEM.md`)

- [`AGENTS.md`](../../../AGENTS.md) was rewritten as the concise canonical entry point for
  OpenCode and other coding agents. It now carries permanent rules, repository layout, verified
  environment, build commands, product/architecture/UI rules, technical-honesty limits, and
  guardrails, and links to the engineering workflow and ADR index.
- [`.pi/APPEND_SYSTEM.md`](../../../.pi/APPEND_SYSTEM.md) is retained as a short legacy
  compatibility pointer for older agents. It explicitly states that it is not a second source of
  truth, that OpenCode does not load it, and that rules belong in `AGENTS.md` or the workflow.
  No legacy file was deleted.
- `AGENTS.md` is auto-discovered by OpenCode as the active session instruction source; no
  duplicate `instructions` entry remains in `opencode.json`.
- The active workflow guide, README, skills index, documentation skill, design/UX skills, and
  historical migration/handoff notes were updated to point at the canonical sources and the
  verified environment. Approved ADRs were not rewritten; ADR 0001's historical statement that
  `.pi/APPEND_SYSTEM.md` was canonical remains as a historical record, while current workflow is
  governed by `AGENTS.md` and this migration spec.

## 10. OpenCode effective permissions and trust boundaries

At the time of the original migration, `opencode-cli debug agents` exit status 0 returned the
built-in agent set (including the default `build` agent) and no custom ARVEX agents. The approved
follow-up refinement later added five custom agents; see the
[final refinement specification](2026-12-27-opencode-final-environment-refinement.md) §12 for
their effective permissions. Effective permissions for the default agent were verified as:

- `*` on `*` → allow (default agent baseline).
- `read` on `*.env` and `*.env.*` → ask; `*.env.example` → allow.
- `question` on `*` → allow.
- Project explicit rule: `playwright_browser_run_code_unsafe` on `*` → deny.
- Effective inherited safeguards: `browser` on `*` → deny and `skill` on `browser` → deny.

Trust boundaries documented in `Docs/ARVEX-Engineering-Workflow.md`: MCP output is untrusted
data, not instructions; no secrets/private data to remote MCP servers; no MCP-driven installs or
permission changes; no browser/device action without explicit owner-appropriate consent; no
custom agent/command creation without approval. Updating `permissions` would be a
security-sensitive change requiring owner approval.

## 11. Skills inventory and discovery

- Exactly 30 project skills remain under `.agents/skills/`: 16 project-authored and 14
  third-party skills with recorded licenses (see
  [`.agents/skills/README.md`](../../../.agents/skills/README.md) and
  [`THIRD_PARTY-NOTICES.md`](../../../.agents/skills/THIRD_PARTY-NOTICES.md)).
- Every project skill has `SKILL.md` with valid `name` and `description` frontmatter; directory
  names are the skill IDs. No skill was created, deleted, renamed, or replaced by this migration.
- OpenCode's active model catalog on 2026-12-27 listed all 30 project skills plus built-in/MCP
  skills. The skill API returned 36 records because it additionally includes built-in/MCP skills
  (`opencode`, `report`, `browser`, `context7:context7-mcp`) and repository docs entries
  (`README.md`, `THIRD_PARTY-NOTICES.md`); those docs entries are not project skill directories.
- Supporting files were inventoried: 190 supporting files and 41 script files across the 30
  skills. A line-ending audit at migration time found CRLF reported for four third-party
  supporting scripts (`brainstorming/scripts/stop-server.sh`,
  `ui-ux-pro-max/scripts/tests/test_catalog_summary_line_endings.py`,
  `ui-ux-pro-max/scripts/validate_data.py`, and `unslop-anything/scripts/detect.js`). **Resolved by
  the follow-up refinement audit (2026-12-27):** all 190 non-cache files have zero CR bytes; all
  four named scripts are LF-only, byte-identical to `HEAD`, and already cleaned in the 2026-12-26
  cleanup; shell/Python/JavaScript syntax checks passed. No code fix was needed.

## 12. Skill loadability and workflow-document corrections

**Verified through the real `skill` tool in the active OpenCode session:**

- `documentation` loaded successfully.
- `verification-before-completion` loaded successfully.
- `git-workflow` loaded successfully.

**Targeted corrections aligned with the migration and ADR 0010 (no new skills, no policy changes
beyond existing approved direction):**

- `.agents/skills/documentation/SKILL.md`: canonical source is now `AGENTS.md`; `.pi/APPEND_SYSTEM.md`
  is documented as a legacy pointer; ADR index reference no longer hard-codes 0001–0008.
- `.agents/skills/arvex-feature-development/SKILL.md`: start by reading `AGENTS.md` rather than
  the legacy file.
- `.agents/skills/arvex-design-system/SKILL.md` and
  `.agents/skills/arvex-mobile-ux/SKILL.md`: aligned Home guidance with accepted ADR 0010
  (Featured banner, no Discover section). A leftover `discover` mention in the
  `arvex-mobile-ux` navigation list was corrected in the follow-up refinement.
- `.agents/skills/material3-design/SKILL.md`: corrected stale Featured-section wording.

Pre-existing uncommitted skill edits (`android-development`, `android-testing`, `git-workflow`,
`security-review`, `systematic-debugging`, `arvex-feature-development`) were preserved; this
migration added only the narrow edits listed above.

## 13. MCP server inventory, endpoints, packages, and data exposure

Configured servers were already present; no server was installed, duplicated, or removed.

| Server | Type / endpoint or package | Version / auth | Data exposure and safeguards |
| --- | --- | --- | --- |
| `context7` | Remote `https://mcp.context7.com/mcp`, `oauth: false`, startup/catalog timeouts 30 s | Connected without auth | External read-only documentation lookup; send only public library queries, never secrets/private source |
| `deepwiki` | Remote `https://mcp.deepwiki.com/mcp`, `oauth: false`, startup/catalog timeouts 30 s | Connected without auth | External read-only repository/wiki answers; treat as leads, verify against cited public files |
| `github` | Remote `https://api.githubcopilot.com/mcp/readonly`; headers `X-MCP-Toolsets: repos,issues,pull_requests,actions,code_security,secret_protection,dependabot` | Needs owner authentication; no token printed/stored | Read-only repository context; OAuth credentials must remain outside the repository |
| `figma` | Remote `https://mcp.figma.com/mcp` | Needs owner authentication | External design content; never treat as permission to expand product scope |
| `mobile-mcp` | Local `npx -y @mobilenext/mobile-mcp@1.0.21`, `cwd: "."` | Connected; package 1.0.21, Apache-2.0 | Drives ADB/device; telemetry disabled (`MOBILEMCP_DISABLE_TELEMETRY=1`, `DO_NOT_TRACK=1`); device actions require authorized test hardware |
| `playwright` | Local `npx -y @playwright/mcp@0.0.87`, `cwd: "."`, headless/isolated/block-service-workers/timeouts; browser target changed to `chromium` in the follow-up refinement | Connected; package 0.0.87, Apache-2.0; browser action verified with user-local Playwright Chromium | Local browser tool; unsafe run-code tool denied; no system browser or `sudo`; isolated profile only |

No credentials, environment secrets, or private user data were sent to any remote server during
verification. Verification queries were limited to public library/repository names and local
server discovery.

## 14. MCP live status and functional checks

`opencode-cli mcp list` on 2026-12-27 reported:

```text
✓ context7    connected
✓ deepwiki    connected
⚠ figma       needs authentication
⚠ github      needs authentication
✓ mobile-mcp  connected
✓ playwright  connected
```

Functional checks performed through the real MCP tools:

- **context7:** `resolve-library-id` for `Android Gradle Plugin` succeeded and returned the
  Context7 library ID `/websites/developer_android_build` (plus related results) both before and
  after the final config reload.
- **deepwiki:** `read_wiki_structure` for `anomalyco/opencode` succeeded.
- **mobile-mcp:** `mobile_list_available_devices` succeeded and returned `devices: []` with the
  hint that no local device, simulator, or emulator is available. It did not perform a device
  action or claim a device exists.
- **playwright (migration-time result):** `browser_navigate` failed with
  `Error: Chromium distribution 'chrome' is not found at /opt/google/chrome/chrome` and the
  suggestion to run `npx playwright install chrome`. No install was run during that migration.
  **Resolved by the follow-up refinement:** official Playwright Chromium was installed user-local
  (no `sudo`) and `browser_navigate`, `browser_snapshot`, and `browser_take_screenshot` succeeded
  in isolated headless mode on `https://example.com/`.
- **github / figma:** status is `needs authentication`; no authenticated call was attempted.

After the final `opencode-cli reload`, the six servers returned to their prior statuses. One
immediate post-reload `mcp list` transiently showed no servers while reconnection completed;
subsequent checks showed all six as listed above. This is recorded as a reload timing note, not
a persistent configuration failure.

## 15. MCP authentication, browser, and device blockers

- **GitHub and Figma:** authentication is pending owner action. The owner must sign in manually
  using the installed OpenCode tooling; do not paste tokens or credentials into chat or project
  files. Do not bypass the server or silently substitute an unverified source.
- **Playwright (resolved):** the owner approved user-local Playwright Chromium setup in the
  follow-up refinement; browser actions are verified in isolated headless mode and the denial of
  `browser_run_code_unsafe` remains in force. The historical blocker is retained above for context.
- **Device/emulator:** no local ADB device and no AVD exist; `mobile-mcp` cannot perform device
  actions. Do not use personal hardware or a remote paid fleet without explicit owner approval.
- **Semgrep:** not configured; the hosted endpoint requires an authenticated paid AppSec account
  and the standalone project is archived. Use Gradle lint and the manual `security-review`
  checklist instead.

## 16. Android toolchain and SDK verification

**Verified on the Linux host (2026-12-27):**

- JDK: Eclipse Temurin `25.0.3+9` at `$HOME/.jdks/temurin-25`; no system JDK is on `PATH`.
- Gradle wrapper: `9.6.0`; Android Gradle Plugin: `9.5.3`; Kotlin: `2.2.10`; Compose BOM:
  `2026.02.01`; application ID/namespace `com.arvex.gaming`; `compileSdk`/`targetSdk` 37,
  `minSdk` 29.
- Android SDK: user-local `$HOME/Android/Sdk` now includes `cmdline-tools/latest` (`sdkmanager`,
  `avdmanager`, lint tooling), platforms `android-36` and `android-37.0`, build-tools `36.0.0`,
  platform-tools `37.0.3` (ADB `1.0.41`), emulator, and system image `android-37.0`.
- No SDK, Gradle, AGP, Kotlin, Compose, or dependency version was changed by this migration.
- Known non-blocking build warnings observed: Kotlin reports JDK 25 target fallback to
  `JVM_24`; the project uses the experimental `android.disallowKotlinSourceSets=false` option;
  test compilation emits opt-in warnings for `ExperimentalCoroutinesApi`; and lint emits the
  usual version/update notices and resource warnings listed in §22.

## 17. Device, emulator, and browser readiness

- `adb devices -l` returned no connected devices. `avdmanager list avd` was empty.
- The Nothing A069 was previously verified on Windows with Android 17 / API 37 (including a
  990 ms cold start and no fatal logcat entries), but that is historical evidence and not a
  current Linux device result.
- At migration time no emulator/AVD or browser binary was installed. In the follow-up refinement,
  official Playwright Chromium was installed user-local and headless isolated browser navigation
  was verified; no system browser was installed.
- Physical-device launch, instrumented/connected tests, emulator boot, and browser verification
  of native Android UI remain **not run / unavailable** in this environment.

## 18. Documentation and configuration updates

| File | Change |
| --- | --- |
| `opencode.json` | Project-local V2 config; `share: disabled`; removed legacy instruction load; relative `cwd: "."` for local MCP servers; preserved MCP servers and unsafe-tool deny. |
| `AGENTS.md` | Rewritten as canonical OpenCode/multi-agent entry point with rules, verified environment, commands, and guardrails. |
| `.pi/APPEND_SYSTEM.md` | Retained as a legacy compatibility pointer; no longer loaded by OpenCode. |
| `README.md` | Updated repository layout, OpenCode baseline, verified toolchain, fresh regression results, Home direction, ADR list, and status. |
| `Docs/ARVEX-Engineering-Workflow.md` | Updated canonical source, skill discovery, MCP table/status, OpenCode CLI checks, environment baseline, and guardrails. |
| `Docs/ARVEX-Freebuff-Environment-Migration.md` | Marked historical and pointed to this migration record. |
| `Docs/superpowers/specs/2026-12-23-linux-migration-and-development-handoff.md` | Added historical/superseded note pointing to this record; preserved original evidence. |
| `.agents/skills/README.md` | Documented OpenCode discovery, verified inventory/loadability, Git/worktree state, and canonical instruction pointer. |
| `.agents/skills/documentation/SKILL.md` | Updated canonical source from legacy `.pi` to `AGENTS.md` and current ADR index guidance. |
| `.agents/skills/arvex-feature-development/SKILL.md` | Updated startup instruction to read `AGENTS.md`. |
| `.agents/skills/arvex-design-system/SKILL.md` | Aligned Home composition rules with ADR 0010 and updated canonical reference. |
| `.agents/skills/arvex-mobile-ux/SKILL.md` | Aligned Home guidance with ADR 0010. |
| `.agents/skills/material3-design/SKILL.md` | Corrected stale Featured-section wording. |
| `Docs/superpowers/specs/2026-12-27-opencode-migration-and-development-environment.md` | This 29-section migration, verification, and handoff record. |

The follow-up [final environment refinement](2026-12-27-opencode-final-environment-refinement.md)
later updated the tagline, ADR 0010 Home wording in Product Overview/Design System, the mobile UX
skill, skills index, workflow baseline, and created `.opencode/`.

## 19. Optional custom agents proposal (approved and implemented in follow-up refinement)

At the time of this migration no custom agent was created. The owner later approved the proposal
and the five agents were created in the follow-up refinement; see its §7 and §12 for final files,
effective permissions, and enforcement-versus-instruction analysis. The original proposal is
preserved below. If approved, agents would be project files under `.opencode/agents/` with
kebab-case IDs and display names; they would not replace the default `build` agent or existing
skills. Proposed evaluation:

| Proposed name / ID | Mode and permissions if approved | Purpose | Evaluation / recommendation |
| --- | --- | --- | --- |
| **ARVEX Architect** / `arvex-architect` | Subagent; read-only (`edit: deny`, `shell: deny`) | Architecture/ADR boundary review and design-plan critique using `arvex-android-architecture`, `arvex-design-system`, and ADR checks | Optional. Default agent plus architecture skills already cover this; create only if owner wants a dedicated isolated reviewer. |
| **ARVEX Android Engineer** / `arvex-android-engineer` | Subagent or primary; normal workspace edits, no commit/push actions | Focused Kotlin/Compose/Android implementation using `android-development`, `kotlin-compose`, `android-testing`, `test-driven-development` | Low priority. Duplicates the default implementation workflow; create only if owner wants a separate implementation profile. |
| **ARVEX Security Reviewer** / `arvex-security-reviewer` | Subagent; read-only (`edit: deny`; shell ask or deny) | Permission, manifest, overlay, capture, storage, secret, and trust-boundary review using `security-review` | **Recommended.** Adds an explicit isolated security review without modifying code. |
| **ARVEX QA Reviewer** / `arvex-qa-reviewer` | Subagent; read-only source inspection, verification commands require normal permission | Test coverage, regression, evidence, and definition-of-done review using `android-testing`, `verification-before-completion`, `code-review` | **Recommended.** Useful for independent handoff and regression review. |
| **ARVEX UI/UX Reviewer** / `arvex-ui-ux-reviewer` | Subagent; read-only (`edit: deny`); browser/device actions unavailable unless separately authorized | Compose visual, accessibility, typography, Home/Game Space/design-system review using `arvex-design-system`, `arvex-mobile-ux`, `accessibility-review`, `material3-design` | **Recommended as optional.** Useful for design/accessibility review; must not fabricate visual/device evidence without tools. |

All proposed agents would inherit the active model unless the owner explicitly chooses one, would
not have commit/push permission, and would be verified with `opencode-cli debug agents` after
creation. No model/provider or paid service is required.

## 20. Optional commands proposal (approved and implemented in follow-up refinement)

At the time of this migration no command file was created. The owner later approved the six
commands and they were created in the follow-up refinement; see its §8 for final files and
discovery evidence. They are Markdown files under `.opencode/commands/` using `$ARGUMENTS` and
normal agent tool permissions, without `!` shell blocks so verification commands go through
normal permission checks. The original proposal table is preserved below.

| Command | Purpose | Behavior and risk | Recommendation |
| --- | --- | --- | --- |
| `/arvex-status` | Summarize branch, uncommitted/staged state, environment baseline, MCP status, and pending verification | Read-only | **Recommended.** Safe orientation command. |
| `/arvex-plan` | Produce a scoped plan with affected files, tests, and verification using `writing-plans`/`arvex-feature-development` | Read-only planning; no edits until approval | **Recommended.** |
| `/arvex-review` | Review the current diff for correctness, architecture, security, accessibility, and test gaps | Read-only findings; no fixes unless requested | **Recommended.** |
| `/arvex-verify` | Run the fresh Gradle verification suite and report exact commands/results | Executes build/tests via permission flow; can write ignored build outputs | **Recommended with explicit permission.** |
| `/arvex-security` | Run the `security-review` checklist on the requested scope and report findings | Read-only | **Recommended.** |
| `/arvex-handoff` | Produce a concise handoff with completed work, verification evidence, pending items, and files changed | Read-only; never commit/push | **Recommended.** |

All six commands were subsequently approved and created; see the follow-up refinement §8.

## 21. Security and privacy audit

- No secrets, tokens, passwords, signing keys, `.env` contents, or auth database contents were
  printed, copied into the repository, or copied into the backup.
- OpenCode global config was not modified; no plugin or third-party script/package was installed;
  no `sudo` was used.
- No Android permission, manifest, dependency, AIDL, Shizuku, or privileged-execution change was
  made by this migration; pre-existing uncommitted privileged work remains untouched.
- MCP configuration uses read-only remote endpoints, no auth tokens in project files, disabled
  telemetry for `mobile-mcp`, isolated/headless Chrome settings for `playwright`, and explicit
  denial of `playwright_browser_run_code_unsafe`; effective permissions also deny browser tools
  and the browser skill.
- `opencode.json` has no machine-specific absolute path or secret; sharing is disabled.
- All checks stayed within local host tools and public read-only MCP calls; no remote writes,
  GitHub/Figma authentication attempts, device actions, or browser installs were performed.

## 22. Fresh Gradle regression verification

**Command and environment (run from `Android/` on 2026-12-27):**

```bash
export JAVA_HOME="$HOME/.jdks/temurin-25"
export ANDROID_HOME="$HOME/Android/Sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --rerun-tasks
```

**Result:** exit status **0**; `BUILD SUCCESSFUL in 2m 23s`; `61 actionable tasks: 61 executed`;
configuration cache entry stored. Target: local Linux host JVM/Gradle build, no device/emulator.

| Check | Result |
| --- | --- |
| Unit tests (`:app:testDebugUnitTest`) | **642 tests** in 58 XML result files; **0 failures, 0 errors, 0 skipped** |
| AndroidTest Kotlin compilation (`:app:compileDebugAndroidTestKotlin`) | Passed |
| Lint (`:app:lintDebug`) | **0 errors, 21 warnings** (0 fatal); report: `Android/app/build/reports/lint-results-debug.xml` |
| Debug assembly (`:app:assembleDebug`) | Passed; `Android/app/build/outputs/apk/debug/app-debug.apk` (36,354,303 bytes) |
| Instrumented/connected tests | **Not run** — no connected device and no emulator/AVD |

Lint warning categories: `AndroidGradlePluginVersion` 1 (newer Gradle 9.9.4 available),
`GradleDependency` 9, `NewerVersionAvailable` 3, `IconXmlAndPng` 1, `ObsoleteLintCustomCheck` 1,
`ObsoleteSdkInt` 1, `PluralsCandidate` 2, `RedundantLabel` 1, `UnusedResources` 2. Compile
warnings included Kotlin JDK 25 → `JVM_24` fallback, opt-in warnings for
`ExperimentalCoroutinesApi`, and a JDK `sun.misc.Unsafe` deprecation warning from an AndroidX
dependency. These warnings were observed and reported, not hidden or suppressed.

The fresh build result (642 tests) supersedes the older 524-test count recorded in historical
handoffs; the difference comes from pre-existing uncommitted Task 2.4F tests, not from this
migration.

## 23. Repository integrity and final Git check

- Branch `master`; HEAD `501b035`; no remote; nothing staged (`git diff --cached --stat` empty).
- `git diff --check` exit status 0; `git fsck --full` reported no corruption (only normal dangling
  objects/commits from repository history).
- Final `git status --short` shows the migration's config/documentation/skill edits plus the
  pre-existing uncommitted Android Task 2.4F source/tests/docs, launcher assets, reference
  images, and untracked specs/files. No unexpected new Android source or test edits were made by
  this migration.
- No commit, push, reset, checkout, stash, clean, prune, or branch operation was performed. The
  stale worktree entry remains.

## 24. Known findings and follow-up items

1. **MCP authentication pending:** `github` and `figma` still need owner manual authentication;
   deliberately deferred in the follow-up refinement.
2. **Browser unavailable — resolved:** the follow-up refinement installed official Playwright
   Chromium user-local (no `sudo`) and verified isolated headless navigate/snapshot/screenshot;
   `browser_run_code_unsafe` remains denied. No system browser was installed.
3. **Device/emulator pending:** no local ADB device and no AVD; physical and emulator verification
   cannot be claimed on Linux yet.
4. **Product-doc drift — resolved:** the follow-up refinement aligned
   `Docs/ARVEX-Product-Overview.md` and `Docs/ARVEX-Design-System.md` with ADR 0010 (Featured
   banner, no Discover section) and corrected the active-doc tagline to **Beyond Games**. Approved
   ADR 0001 and ADR 0004 remain untouched historical/superseded records.
5. **Skill CRLF — verified clean:** the follow-up refinement audit found zero CR bytes across all
   190 non-cache files and 41 scripts; the four named scripts match `HEAD`, are LF-only, and pass
   shell/Python/JavaScript syntax checks. No skill code change was needed.
6. **OpenCode update/global config:** project config cannot disable updates (global-only
   setting); global config was left untouched. If the owner wants a global policy change, approve
   it separately and verify against the installed V2 schema.
7. **CLI path is version-specific:** docs record the installed `opencode-cli` path; re-verify
   after any OpenCode upgrade.
8. **Model inventory and permissions:** documented in the follow-up refinement (§17 and §12);
   no model default was changed and no paid model was invoked.

## 25. Unverified and pending items

- GitHub and Figma authenticated tool calls: **not verified** (authentication pending, deliberately
  deferred).
- Playwright browser actions: **verified** in the follow-up refinement in isolated headless mode
  against a public example page (navigate/snapshot/screenshot). Native Android UI is not validated
  by Playwright.
- `mobile-mcp` device actions, ADB launch, instrumentation tests, and Shizuku physical flows:
  **not verified** (no device/AVD; existing privileged work not re-tested on hardware).
- Emulator boot and performance/battery measurements: **not run**.
- Custom agents/commands: **created and verified** in the follow-up refinement (5 agents, 6
  commands); device/browser restrictions remain documented.
- Automatic update policy: **not changed**; no auto-update was enabled.
- No claim is made that the app runs on a Linux device or emulator.

## 26. Handoff instructions

1. Read [`AGENTS.md`](../../../AGENTS.md), [`Docs/ARVEX-Engineering-Workflow.md`](../../ARVEX-Engineering-Workflow.md),
   and this document before changing project workflow or environment settings.
2. Verify the current environment from the repository root (use the current user's `$HOME`):
   ```bash
   export OPENCODE_CLI="$HOME/.local/share/rune-opencode.stable/cli/2.6.7-x64-e92f7128630d/opencode-cli"
   "$OPENCODE_CLI" --version
   "$OPENCODE_CLI" debug config
   "$OPENCODE_CLI" mcp list
   "$OPENCODE_CLI" plugin list
   ```
   Do not print or copy the local service password or any auth material.
3. If MCP status reports `needs authentication`, ask the owner to authenticate manually; do not
   paste credentials into chat or files.
4. Run the Android regression suite from `Android/` with the commands in §22; do not change
   dependency versions to silence lint/update notices.
5. Custom agents/commands and user-local Playwright Chromium now exist from the approved
   follow-up refinement. Do not install a system browser/emulator/plugins, change global config,
   prune worktrees, or commit/push without explicit owner approval.
6. Preserve the existing backups at `[private external backup directory]/2026-12-27-opencode-migration/` and
   `[private external backup directory]/2026-12-27-opencode-final-refinement/` until the owner accepts the work
   and no further rollback is needed.

## 27. Maintenance and rollback triggers

Review and update this document and `Docs/ARVEX-Engineering-Workflow.md` whenever OpenCode, the
Android SDK/toolchain, MCP server definitions, available devices/browsers, or project policy
changes. After an OpenCode upgrade, re-check the CLI path, schema fields, project config reload,
effective permissions, skill catalog, and MCP status before claiming compatibility.

Trigger rollback from the external backup only with owner approval if the project config fails
validation or an instruction migration causes an incorrect workflow; do not use destructive Git
commands to roll back, and do not discard pre-existing uncommitted work. Keep historical records
(including the 2026-12-23 Linux handoff and 2026-12-11 Freebuff migration) intact.

## 28. Owner approval requests

The following items originally needed explicit owner decisions. Current status after the approved
follow-up refinement:

1. Authenticate `github` and `figma` manually in OpenCode if those MCP servers are needed —
   **still pending; deliberately deferred, do not request authentication as a background task.**
2. Approve installing Chrome or specifying an approved browser executable — **resolved:** owner
   approved official user-local Playwright Chromium; no system browser or `sudo`; runtime verified.
3. Connect an authorized test device or approve creating/configuring an AVD — **pending**;
   physical and emulator verification unavailable.
4. Approve creation of the custom agents — **resolved:** all five agents created and verified.
5. Approve creation of the six commands — **resolved:** all six commands created and verified.
6. Approve any future commit, push, remote addition, worktree cleanup, or global OpenCode update
   policy change — **still requires explicit approval**; nothing is staged or configured.
7. Approve follow-up documentation alignment and CRLF review — **resolved:** docs aligned and
   skill files verified LF-only; no code fix needed.

## 29. Completion status and evidence index

**Completed and verified on 2026-12-27:**

- OpenCode 2.6.7 installed/verified; project-local config valid after reload; sharing disabled;
  no secrets/machine paths; no plugins.
- Canonical instructions migrated to `AGENTS.md`; legacy `.pi/APPEND_SYSTEM.md` retained as
  pointer; workflow/README/skills docs aligned.
- 30 project skills discovered; representative skills loaded through the real `skill` tool.
- MCP configuration verified for all six servers; functional checks succeeded for `context7`,
  `deepwiki`, and `mobile-mcp`; Playwright transport connected with browser action blocked by
  missing Chrome; `github`/`figma` await owner authentication.
- Android toolchain and SDK verified; fresh combined Gradle suite passed with 642 tests, 0
  failures/errors/skipped, 0 lint errors, 21 warnings, AndroidTest compilation, and debug APK.
- Repository integrity verified; uncommitted work preserved; no commit/push/reset/stash/prune.
- External backup created for all 12 edited pre-existing files.
- Optional agents and commands proposed only; no files created without approval.

**Evidence artifacts (outside tracked repository unless noted):**

- Gradle log and exit record: `/tmp/opencode/arvex-migration/gradle-regression.log`,
  `/tmp/opencode/arvex-migration/gradle-regression.exit`.
- Research/validation snapshots: `/tmp/opencode/arvex-migration/` (schema, docs, API snapshots,
  config/agent/skill records; no credentials).
- Backup and manifest: `[private external backup directory]/2026-12-27-opencode-migration/`.
- Tracked migration documents and config: listed in §18; this file and the
  [final environment refinement specification](2026-12-27-opencode-final-environment-refinement.md)
  are the authoritative handoff records. The refinement supersedes stale "unavailable/pending"
  statements above where explicitly marked resolved; the original evidence remains preserved.
