# ARVEX — Beyond Games

ARVEX is an Android gaming ecosystem: play, monitor, and control. This repository contains the
existing Android Studio project, product documentation, brand assets, and shared development
skills.

**Current stage:** Phase 0 documentation and decisions are complete. Phase 1 is in progress.
Tasks up to 2.4E are committed. Task 2.4F work is uncommitted: Task 2.4F.4C is implemented and
regression-verified, awaiting owner review; future privileged-access work remain pending. See
[`Docs/ARVEX-Development-Roadmap.md`](Docs/ARVEX-Development-Roadmap.md) and the
[OpenCode migration and environment specification](Docs/superpowers/specs/2026-12-27-opencode-migration-and-development-environment.md).

## Repository structure

```text
ARVEX/
├── Android/                  Existing Android Studio project (Kotlin + Compose + M3)
├── Docs/                     Product, architecture, design, feature, and constraint docs
│   ├── decisions/            Architecture decision records
│   └── superpowers/specs/    Task, research, migration, and handoff records
├── Icons/                    Brand and product artwork
├── UI Reference Images/      Approved visual references
├── .agents/skills/           Shared project skills (Android, quality, ARVEX-specific)
├── .opencode/agents/         Project custom OpenCode agents
├── .opencode/commands/       Project custom OpenCode commands
├── .agents/mcp.json          Legacy Freebuff-compatible MCP mirror
├── .pi/APPEND_SYSTEM.md      Legacy instruction pointer (superseded; kept for compatibility)
├── AGENTS.md                 Canonical project instructions and OpenCode entry point
├── opencode.json             Project-local OpenCode V2 configuration
└── README.md
```

## Development agent

**OpenCode 2.6.7** is the primary development agent. OpenCode auto-discovers `AGENTS.md` as the
canonical instruction entry point and the 30 skills under `.agents/skills/`. Project-local
configuration lives in `opencode.json`; automatic session sharing is disabled. `.pi/APPEND_SYSTEM.md`
is retained only as a compatibility pointer for older agents.

Five project agents live in `.opencode/agents/` (`arvex-android-engineer`, `arvex-architect`,
`arvex-qa-reviewer`, `arvex-security-reviewer`, `arvex-ui-ux-reviewer`) and six commands live in
`.opencode/commands/` (`/arvex-status`, `/arvex-plan`, `/arvex-review`, `/arvex-verify`,
`/arvex-security`, `/arvex-handoff`). All inherit the active model; see
[`Docs/ARVEX-Engineering-Workflow.md`](Docs/ARVEX-Engineering-Workflow.md) for their roles and
effective permission boundaries.

Shared MCP servers are `context7`, `deepwiki`, `github`, `figma`, `mobile-mcp`, and `playwright`.
Playwright uses a user-local Chromium build in isolated headless mode; browser navigation,
snapshot, and screenshot succeeded on 2026-12-27 while `browser_run_code_unsafe` stays denied.
See [`Docs/ARVEX-Engineering-Workflow.md`](Docs/ARVEX-Engineering-Workflow.md) for trust
boundaries, verified status, and authentication limits.

## Android baseline (verified)

| Item | Value |
| --- | --- |
| Project | `Android/` |
| Package | `com.arvex.gaming` |
| Language / UI | Kotlin 2.2.10, Jetpack Compose, Material 3 |
| Build | Gradle 9.6.0, AGP 9.5.3, Compose BOM 2026.02.01 |
| SDK | compile/target 37, min 29 |
| JDK | Java 25 (Gradle toolchain; Linux user-local Temurin 25.0.3+9 at `$HOME/.jdks/temurin-25`) |
| Android SDK | Local SDK at `$HOME/Android/Sdk` with platforms `android-36` and `android-37.0`, build-tools 36.0.0, platform-tools 37.0.3, `cmdline-tools/latest`, emulator, and system image `android-37.0` |

## Build

Set `JAVA_HOME` to a JDK 25 installation and `ANDROID_HOME` to your Android SDK, then run from
`Android/`. On Linux and macOS:

```bash
export JAVA_HOME="$HOME/.jdks/temurin-25"
export ANDROID_HOME="$HOME/Android/Sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:compileDebugAndroidTestKotlin
```

On Windows, use `gradlew.bat` with the same task names. The Gradle wrapper pins Gradle 9.6.0
and a Java 25 daemon toolchain.

**Last regression run (2026-12-27; inherited evidence for the environment refinement, which did
not change Android build inputs):** the fresh combined suite ran from `Android/` with
`./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --rerun-tasks`
(`JAVA_HOME="$HOME/.jdks/temurin-25"`, `ANDROID_HOME="$HOME/Android/Sdk"`,
`ANDROID_SDK_ROOT="$ANDROID_HOME"`). Exit status 0; `BUILD SUCCESSFUL in 2m 23s` (61 tasks
executed). **642** unit tests passed (0 failures, 0 errors, 0 skipped), lint reported **0 errors
and 21 warnings**, AndroidTest Kotlin compiled, and debug APK assembly produced
`Android/app/build/outputs/apk/debug/app-debug.apk` (36,354,303 bytes). See section 22 of the
migration specification for the detailed warning summary.

## Approved product direction

Five approved destinations: **Home**, **Game Space**, **Portal**, **Store**, **Tools**.
V1 mandatory modules: **Game Space**, **Performance Center**, **Gaming Bar**.

Home has a header and five content areas, in this order: **Featured banner**, Recently Played,
Installed Games, Performance Overview, Suggested Games. There is no Discover section. The
Featured banner uses the bundled local editorial catalog, manual swipe only, no automatic
rotation, no ads or sponsored placement, and hides itself when no valid item exists (ADR 0010).

Key approved constraints:

- Dark-only V1 theme; Material dynamic color disabled.
- One Gradle module (`:app`) initially, organized by feature, with manual `AppContainer` DI.
- Official Android navigation APIs with verified libraries and versions.
- DataStore for settings; Room only when structured game-library data justifies it.
- Foreground-first Performance Center and Gaming Bar; no background monitoring by default.
- Gaming Bar's in-app panel works without overlay permission; floating overlay is optional.
- Store initial scope is catalog + local wishlist. Checkout, orders, gift cards, top-ups,
  purchases, DLC, and subscriptions are deferred until commercial/legal/policy requirements are
  verified.
- Portal launches supported user-installed apps/environments; ARVEX does not bundle Linux, Steam,
  emulator cores, BIOS, ROMs, or PC infrastructure.
- Recently Played initially tracks ARVEX-initiated launches only.
- No ads, sponsored content, or fabricated telemetry/availability.

Read `Docs/ARVEX-Product-Overview.md` before planning features. ARVEX does not fabricate
telemetry and does not promise platform capabilities that Android's sandbox prevents.

## Documentation

- [Product overview](Docs/ARVEX-Product-Overview.md)
- [Development roadmap](Docs/ARVEX-Development-Roadmap.md)
- [Architecture](Docs/ARVEX-Architecture.md)
- [Design system](Docs/ARVEX-Design-System.md)
- [Feature specifications](Docs/ARVEX-Feature-Specifications.md)
- [Device compatibility](Docs/ARVEX-Device-Compatibility.md)
- [Technical constraints](Docs/ARVEX-Technical-Constraints.md)
- [Open-source references](Docs/ARVEX-Open-Source-References.md)
- [Third-party notices](Docs/ARVEX-Third-Party-Notices.md)
- [Engineering workflow](Docs/ARVEX-Engineering-Workflow.md)
- [OpenCode migration and environment specification](Docs/superpowers/specs/2026-12-27-opencode-migration-and-development-environment.md)
- [OpenCode final environment refinement specification](Docs/superpowers/specs/2026-12-27-opencode-final-environment-refinement.md)
- [Linux migration handoff (historical)](Docs/superpowers/specs/2026-12-23-linux-migration-and-development-handoff.md)

## Architecture decision records

- [0001 — Repository layout](Docs/decisions/0001-repository-layout.md)
- [0002 — Initial architecture and modularization](Docs/decisions/0002-initial-architecture.md)
- [0003 — Dark design system and adaptive presentation](Docs/decisions/0003-dark-design-system.md)
- [0004 — Home information architecture](Docs/decisions/0004-home-information-architecture.md)
- [0005 — Store initial scope](Docs/decisions/0005-store-initial-scope.md)
- [0006 — Foreground-first Performance Center and Gaming Bar](Docs/decisions/0006-foreground-first-performance-and-gamingbar.md)
- [0007 — Persistence strategy](Docs/decisions/0007-persistence-strategy.md)
- [0008 — Navigation strategy](Docs/decisions/0008-navigation-strategy.md)
- [0009 — Home data integration](Docs/decisions/0009-home-data-integration.md)
- [0010 — Featured banner and Home structure](Docs/decisions/0010-featured-banner-and-home-structure.md)
- [0011 — Onboarding and first-run experience](Docs/decisions/0011-onboarding-first-run-experience.md)
- [0012 — Standard device information provider](Docs/decisions/0012-standard-device-information-provider.md)
- [0013 — Shared capability registry](Docs/decisions/0013-shared-capability-registry.md)
- [0014 — Shared permission manager](Docs/decisions/0014-shared-permission-manager.md)
- [0015 – Optional privileged access (Shizuku)](Docs/decisions/0015-optional-privileged-access-shizuku.md)
- [0016 – Restricted privileged operation executor](Docs/decisions/0016-restricted-privileged-operation-executor.md)
- [0017 – Independent V1 and privileged-access suspension](Docs/decisions/0017-independent-v1-and-privileged-access-suspension.md)

## Working rules

- Inspect before editing; never move or recreate the Android project without approval.
- Keep UI, domain, and data layers separated; lifecycle-aware state only.
- No paid services, ads, or unvetted dependencies.
- No secrets or machine-local paths in tracked configuration.
- Do not commit, reset, or discard user changes automatically.
- Record significant decisions in `Docs/decisions/`.
- Do not convert an unresolved decision into an accepted one without owner approval.

## Status

- Development agent and environment migration: **verified** (OpenCode 2.6.7; see migration spec)
- OpenCode final environment refinement: **verified** (5 custom agents, 6 commands, Playwright
  Chromium runtime check, skill/docs corrections, model inventory, and permission audit; see
  refinement spec)
- Phase 0 documentation and ADRs: **completed**
- Phase 1 implementation: **in progress** (Tasks through 2.4E committed; Task 2.4F work
  uncommitted; Task 2.4F.4C awaiting owner review; future privileged-access work pending)
- Baseline build, unit test, and lint: **passing** (fresh 2026-12-27 run, inherited by the
  environment refinement: 642 unit tests, 0 failures/errors/skipped; lint 0 errors and 21
  warnings; debug assembly and AndroidTest compilation pass)
- Git repository: **initialized** (`master` at `501b035`; no remote; uncommitted work present)
- Android SDK command-line tools: **installed** (`$HOME/Android/Sdk/cmdline-tools/latest`)
- Emulator/AVD: **not configured** (no AVD; emulator verification unavailable)
- Physical-device launch: **pending on Linux** (Nothing A069 not connected; previously verified on
  Windows with Android 17 / API 37)
- MCP authentication: `github` and `figma` **pending owner authentication**; Playwright browser
  actions **verified** in isolated headless mode with user-local Chromium; see workflow §4
