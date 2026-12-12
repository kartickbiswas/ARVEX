---
name: ARVEX Android Architecture
description: Architectural guidance for ARVEX based on the verified single-module Compose baseline and the accepted staged, package-by-feature architecture.
---

# ARVEX Android Architecture

## Verified baseline (do not change silently)

- One application module: `Android/app`, namespace `com.arvex.gaming`.
- Kotlin 2.2.10, Jetpack Compose, Material 3, single `MainActivity`.
- No navigation, DI, database, or networking library is present yet.
- `app/build.gradle.kts` uses `compileSdk 37`, `targetSdk 37`, `minSdk 29`, Java 11 target.

## Accepted target (staged; ADR 0002)

The owner accepted a single `:app` module initially, organized by feature with package
boundaries. Do not create a 12-module graph now.

```text
com.arvex.gaming
├── app/                 Application, MainActivity, navigation host, AppContainer
├── core/
│   ├── designsystem/    Theme, tokens, shared components
│   ├── model/           Pure models (package first)
│   ├── domain/          Use cases, repository contracts
│   └── data/            Repositories, sources, mappers
└── feature/
    ├── home/
    ├── gamespace/
    ├── portal/
    ├── store/
    ├── tools/
    ├── performance/
    └── gamingbar/
```

Extract `:core:designsystem` first when the theme stabilizes, then `:core:domain`/`:core:data`
when repositories exist, then feature modules only when ownership, test scope, or build time
justifies the Gradle cost. Record extraction decisions in a new ADR.

## Layer rules

- **UI**: composables + screen-level `ViewModel`; no Android data access, no direct repository
  calls from composables.
- **Domain**: pure Kotlin use cases and models; no Android imports.
- **Data**: repository implementations, data sources, mappers; Android APIs isolated here behind
  interfaces (for example `InstalledAppsSource`, `DeviceTelemetrySource`).
- Dependencies point inward: UI -> domain -> data interfaces. Data implements domain contracts.
- `feature/*` may depend on `core/*`; `core/*` must not depend on `feature/*`; features must not
  import each other directly.
- Expose immutable state; keep mutable state private to the `ViewModel`.
- One-off effects (navigation, snackbar, permission request) use a consumable event channel/flow,
  not a replaying Boolean in state.
- Use manual DI through an `AppContainer` created at the application boundary; ViewModels receive
  dependencies through factories. Do not add Hilt/Koin without a new ADR.

## State and lifecycle

- `ViewModel` + `StateFlow<UiState>`; collect with `collectAsStateWithLifecycle`.
- Model `Loading`, `Content`, `Empty`, `Error`, and `Unavailable` explicitly where the platform
  can lack a capability.
- Persist only what must survive process death with `SavedStateHandle`.
- Use application-scoped dependencies for long-lived services; never hold an Activity context.

## Platform capability layer (recommended)

Centralize device-specific behavior behind interfaces so UI never branches on vendor strings:

- `TelemetryProvider` (CPU/memory/battery/temperature/FPS where available)
- `InstalledAppsProvider` (package visibility aware)
- `OverlayController` (permission state + window management)
- `CaptureController` (MediaProjection consent + foreground service)
- `ControllerProvider` (input device detection, optional mapping support)

Every metric/provider returns availability and reason, not just a value. Telemetry is per metric
(memory, battery, storage, thermal status, CPU, FPS), not one all-or-nothing snapshot.

Performance Center and Gaming Bar are foreground-first. Overlay and capture require explicit user
authorization; no background monitoring or persistent service is enabled by default.

## Decisions

Record significant choices in `Docs/decisions/` with context, options, decision, and
consequences. Do not present a proposal as implemented architecture.
