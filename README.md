# ARVEX — Beyond Gaming

ARVEX is an Android gaming ecosystem: play, monitor, and control. This repository contains the
existing Android Studio project, product documentation, brand assets, and shared development
skills.

**Current stage:** Phase 0 documentation and decisions are complete. Phase 1 is specified but not
started. The app is still the Android Studio Compose template; no product features have been
implemented.

## Repository structure

```text
ARVEX/
├── Android/                  Existing Android Studio project (Kotlin + Compose + M3)
├── Docs/                     Product, architecture, design, feature, and constraint docs
│   └── decisions/            Architecture decision records
├── Icons/                    Brand and product artwork
├── UI Reference Images/      Approved visual references
├── .agents/skills/           Shared agent skills (Android, quality, ARVEX-specific)
├── .pi/APPEND_SYSTEM.md      Canonical project instructions
├── AGENTS.md                 Short agent entry point
├── opencode.json             Loads project instructions into the agent
└── README.md
```

## Android baseline (verified)

| Item | Value |
| --- | --- |
| Project | `Android/` |
| Package | `com.arvex.gaming` |
| Language / UI | Kotlin 2.2.10, Jetpack Compose, Material 3 |
| Build | Gradle 9.6.0, AGP 9.5.3 |
| SDK | compile/target 37, min 29 |
| JDK | Android Studio JBR, OpenJDK 25.0.4.1 |
| Android SDK | `C:\Users\MrKartick\AppData\Local\Android\Sdk` |

## Build

From `Android/`:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

The baseline `:app:assembleDebug` build and unit test were verified on 2026-12-11.

## Approved product direction

Five approved destinations: **Home**, **Game Space**, **Portal**, **Store**, **Tools**.
V1 mandatory modules: **Game Space**, **Performance Center**, **Gaming Bar**.

Home contains exactly five sections: Recently Played, Installed Games, Performance Overview,
Discover, Suggested Games. There is no Featured section.

Key approved constraints:

- Dark-only V1 theme; Material dynamic color disabled.
- One Gradle module (`:app`) initially, organized by feature, with manual `AppContainer` DI.
- Official Android navigation APIs; exact library/version still to be verified.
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
- [Engineering workflow](Docs/ARVEX-Engineering-Workflow.md)

## Architecture decision records

- [0001 — Repository layout](Docs/decisions/0001-repository-layout.md)
- [0002 — Initial architecture and modularization](Docs/decisions/0002-initial-architecture.md)
- [0003 — Dark design system and adaptive presentation](Docs/decisions/0003-dark-design-system.md)
- [0004 — Home information architecture](Docs/decisions/0004-home-information-architecture.md)
- [0005 — Store initial scope](Docs/decisions/0005-store-initial-scope.md)
- [0006 — Foreground-first Performance Center and Gaming Bar](Docs/decisions/0006-foreground-first-performance-and-gamingbar.md)
- [0007 — Persistence strategy](Docs/decisions/0007-persistence-strategy.md)
- [0008 — Navigation strategy](Docs/decisions/0008-navigation-strategy.md)

## Working rules

- Inspect before editing; never move or recreate the Android project without approval.
- Keep UI, domain, and data layers separated; lifecycle-aware state only.
- No paid services, ads, or unvetted dependencies.
- No secrets in project files.
- Do not commit, reset, or discard user changes automatically.
- Record significant decisions in `Docs/decisions/`.
- Do not convert an unresolved decision into an accepted one without owner approval.

## Status

- Environment inspection and setup: **completed**
- Phase 0 documentation and ADRs: **completed**
- Phase 1 implementation: **specified; not started**
- Baseline build, unit test, and lint: **passing** (1 test; lint: 0 errors, 12 warnings)
- Git repository: **not initialized** (owner action recommended)
- Android SDK command-line tools: **installed** (`cmdline-tools/latest` 1.1.17123800)
- Emulator/AVD: **not configured** (emulator hypervisor driver unavailable)
- Physical-device launch: **verified** on Android 17 / API 37; product capability validation is
  pending because the app is still the template
