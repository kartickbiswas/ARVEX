# ARVEX — Architecture

**Status:** Phase 0 architecture direction accepted. The Phase 1 shell, theme, navigation, shared
components, the persistence layer, the installed-game library, the Game Space screen and native
Android game launching and management are implemented. Task 1.8K is complete and approved
(2026-12-13). Task 2.1 (game activity tracking) is complete and approved (2026-12-13). Task 2.2
(Home data integration, Task 2.2 including 2.2A, 2.2B and 2.2C) is complete and approved for MVP
(2026-12-15). Remaining V1
modules (onboarding, Portal, Store, Performance
Center, Game Bar, availability system, Module Manager) are approved direction only and are not
started. Some exact technical choices remain unresolved and are marked below.
**Last updated:** 2026-12-20

## 1. Scope

This document records the approved architecture direction for ARVEX and the boundaries that Phase 1
and the V1 modules must follow. Decisions are formalized in:

- `Docs/decisions/0002-initial-architecture.md`
- `Docs/decisions/0003-dark-design-system.md`
- `Docs/decisions/0004-home-information-architecture.md`
- `Docs/decisions/0005-store-initial-scope.md`
- `Docs/decisions/0006-foreground-first-performance-and-gamingbar.md`
- `Docs/decisions/0007-persistence-strategy.md`
- `Docs/decisions/0008-navigation-strategy.md`
- `Docs/decisions/0009-home-data-integration.md`
- `Docs/decisions/0010-featured-banner-and-home-structure.md`

“Accepted” below means owner-approved direction. It does not mean an unverified library, version,
metric, or provider has been validated.

## 2. Verified current state

| Item | Value |
| --- | --- |
| Project root | `Android/` |
| Modules | `:app` only |
| Namespace / applicationId | `com.arvex.gaming` |
| Language / UI | Kotlin 2.2.10, Jetpack Compose, Material 3 |
| Build | Gradle 9.6.0 wrapper, AGP 9.5.3, JDK 25 daemon toolchain, Java 11 bytecode target |
| SDK | `compileSdk` 37, `targetSdk` 37, `minSdk` 29 |
| Entry point | `MainActivity` → `ArvexTheme` → `ArvexRoot` → `ArvexAdaptiveNavigation` |
| Libraries | Compose BOM 2026.02.01, activity-compose, navigation-compose 2.9.8, lifecycle 2.9.4, DataStore Preferences 1.3.0, Room 2.8.5 (KSP 2.2.10-2.0.2), kotlinx-coroutines 1.9.0, core-ktx, test deps |
| Present | Navigation, manual DI, DataStore preferences, Room activity history, installed-game discovery, Game Space UI, native launching and activity tracking, Home data integration |
| Not present | Networking, serialization, benchmarking, Hilt/Koin, image-loading libraries |
| Theme | Dark-only `ARVEXTheme` (ADR 0003): no light scheme, no `darkTheme` switch, no dynamic color |
| Permissions | ARVEX declares `REQUEST_DELETE_PACKAGES` only. No `QUERY_ALL_PACKAGES`, no `INTERACT_ACROSS_USERS_FULL` for ARVEX itself |
| Git | `master` at the Task 2.1 closure commit; no remote pushes authorized |

Navigation is real: `ArvexAdaptiveNavigation` owns the only `Scaffold` and switches between bottom-bar,
rail and drawer presentations by window size class. `ArvexNavHost` maps the five top-level
destinations. Home, Game Space, Portal, Store and Tools are separate feature packages; Portal, Store
and Tools are still honest placeholders.

Dependency injection is manual and single-instance: `ArvexApplication` creates one `AppContainer`, which
owns the application `CoroutineScope`, the discovery source, the DataStore-backed override repository,
the game library repository, the add-game candidate source, the launcher-icon cache, the activity
repository, the recording game launcher, the app-wide `GameLaunchCoordinator`, the device performance
repository and the curated suggested-game catalog. There is no second container and no DI framework.

Persistence is DataStore Preferences for settings and library decisions, plus one Room database for
game activity history. `DataStoreUserGameOverridesRepository` stores the user's add/hide decisions
as two package sets over one `Context.userGameOverridesDataStore` delegate. The Room database
(`arvex_activity.db`) is created once by `AppContainer` and owns launch history only; see §12.5.

The installed-game library is implemented end to end: `AndroidInstalledGameDiscovery` performs the
single `ACTION_MAIN` + `CATEGORY_LAUNCHER` query (with `MATCH_DISABLED_COMPONENTS`),
`GameClassifier` applies the approved precedence (user-hidden → user-added → `CATEGORY_GAME` → curated
allowlist → not a game), and `DefaultGameLibraryRepository` exposes the result as an observable
`GameLibraryState`. The curated allowlist is deliberately unseeded.

Game Space (`feature/gamespace/`) is the first feature to consume that pipeline: a ViewModel maps the
four library phases into one immutable UI state, and the screen renders a responsive artwork grid with
search, sort, availability filter, hide and add-game actions. Launcher icons are read off the main
thread and cached in a bounded LRU; artwork never enters the domain model.

Home (`feature/home/`, Task 2.2, complete and approved for MVP) consumes the same repositories and launcher; it adds no
database and no second library state. `HomeViewModel` combines the library, override, recent-activity,
performance and catalog flows into one immutable `HomeUiState` with independently failing sections:
Recently Played, Installed Games, Performance Overview and Suggested Games (ADR 0009). Task 2.2B
(ADR 0010, implemented) adds a header and a featured banner above them from the bundled
`FeaturedCatalog`, adapts the performance grid to supported metrics, and renders suggestion cards
from optional catalog artwork. `CpuUtilizationSource` owns the process-wide capability probe, so a
blocked source is expanded once and then reported as unavailable.

Task 2.2C (implemented) splits the Home composables into `HomeScreen.kt` (assembly, header, game
rows, section scaffolding), `HomeBanner.kt`, `HomePerformance.kt` and `HomeSuggested.kt`, and adds
`HomeLayout.kt` with four pure helpers: `homePerformanceColumns`, `homeBannerHeight`,
`homeUsesSideBySideRows` and `homeSectionSpacing`. Banner artwork is drawn in Compose from the
item's `artworkKey`, so no featured vector drawable and no artwork map remain. Longer metric
explanations live in `PerformanceDetailsDialog`; the section keeps only one compact unavailable
line. The bottom navigation is a purpose-built bar with wrapping labels instead of Material 3
`NavigationBar`. No repository, model, permission or dependency changed.
`HomeRoute` owns Android-side effects (package-change refresh, app info, system uninstall, official
site launch) and collects state with `collectAsStateWithLifecycle`. Launches go through
`AppContainer.gameLauncher` (the recording decorator) and the shared `GameLaunchCoordinator`, so Home
and Game Space enforce one duplicate-launch rule. Performance samples are read only while Home is
observed and stop after 5 s of no subscribers; the Performance Center entry is an honest
non-clickable status panel until that screen exists.

## 3. Approved architecture summary

- **One Gradle module (`:app`) initially**, organized by feature with package boundaries.
- **Staged modularization**; no 12-module graph now.
- **Manual dependency injection** via an `AppContainer`.
- **Official Android navigation APIs**; exact library/version unresolved until verified.
- **DataStore for settings**; Room only when structured game-library data justifies it.
- **UI / domain / data separation** with dependency rules.
- **Per-metric capability model** for device features.
- **Foreground-first** performance and Gaming Bar behavior; no background monitoring by default.
- **Dark-only V1 theme**, dynamic color disabled.
- **Window-size-class adaptive navigation**.
- **Local-first** where practical; no paid service required for core functionality.

## 4. Modularization strategy

### 4.1 Single module initially

Keep `:app` as the only Gradle module for Phase 1. This keeps builds fast, configuration simple, and
avoids resource-namespace overhead before there is code to isolate.

Risk: package boundaries erode. Mitigation: package-by-feature, documented dependency rules, and
review discipline.

### 4.2 Package-by-feature structure

```text
com.arvex.gaming
├── app/                     Application, MainActivity, navigation host, AppContainer
├── core/
│   ├── designsystem/        Theme, tokens, shared components
│   ├── model/               Pure models (package first)
│   ├── domain/              Use cases, repository contracts
│   └── data/                Repositories, sources, mappers
└── feature/
    ├── home/
    ├── gamespace/
    ├── portal/
    ├── store/
    ├── tools/
    ├── performance/
    └── gamingbar/
```

`core/model` and `core/domain` are packages initially, not separate Gradle modules.

### 4.3 Dependency direction rules

- `feature/*` may depend on `core/*`.
- `core/*` must not depend on `feature/*`.
- Features must not import each other directly. Cross-feature behavior goes through a core contract
  or the app shell.
- UI must not call Android data sources directly; it talks to ViewModels/domain contracts.
- Domain must not import Android framework classes.
- Data implements domain contracts and isolates platform/vendor behavior.

### 4.4 Staged extraction

| Stage | Action | Trigger |
| --- | --- | --- |
| 0 | Single `:app` with package boundaries | Phase 1 |
| 1 | Extract `:core:designsystem` | Theme/components stabilize and are reused broadly |
| 2 | Extract `:core:domain` and `:core:data` | Repositories/use cases exist and test/build isolation helps |
| 3 | Extract feature modules | Ownership, test scope, or build time justifies the Gradle cost |

Do not extract modules merely to match a diagram. Record extraction decisions in a new ADR.

## 5. Layer boundaries

```text
UI (Compose + ViewModel)
        |
        v
Domain (use cases, models, contracts)
        |
        v
Data (repositories, local sources, platform gateways)
```

### UI

- Compose screens and reusable components.
- One screen-level `ViewModel` producing an immutable `UiState`.
- No direct `PackageManager`, `BatteryManager`, `MediaProjection`, file, or network access.
- No business rules beyond presentation mapping.

### Domain

- Pure Kotlin models and use cases.
- Repository and capability contracts.
- Testable without Android.
- Use cases only where logic is shared, complex, or independently tested; avoid a use-case class
  for every trivial getter.

### Data

- Repository implementations.
- Android/platform gateways (installed apps, telemetry, overlay, capture).
- Local persistence (DataStore, later Room).
- External app launch/intent resolution.
- Mappers and error translation.

## 6. Screen state and one-off events

- Each screen exposes one immutable `UiState` plus explicit sub-states where needed.
- `StateFlow` is exposed read-only; collect with `collectAsStateWithLifecycle`.
- Model `Loading`, `Content`, `Empty`, `Error`, and capability `Unavailable` where applicable.
- One-off effects (navigation, snackbar, permission request) use a consumable event channel/flow.
  Never use a persistent Boolean flag that can replay after recomposition or configuration change.
- Store transient input in `rememberSaveable` or the `ViewModel`; store only necessary state in
  `SavedStateHandle`.
- Handle process death explicitly for screen state that matters.

Required dependencies for this model are declared in `app/build.gradle.kts`
(`lifecycle-runtime-compose`, `lifecycle-runtime-ktx`, `lifecycle-viewmodel-compose`) and were
verified in Stage 1.1. No screen uses them yet, because no screen has state to hold.

## 7. Per-metric capability model

Device capabilities vary independently. A single “all metrics available” flag is not acceptable.

```kotlin
sealed interface Capability<out T> {
    data class Available<T>(val value: T) : Capability<T>
    data class PermissionRequired(val permission: String) : Capability<Nothing>
    data class Unsupported(val reason: String) : Capability<Nothing>
    data class TemporarilyUnavailable(val reason: String) : Capability<Nothing>
}
```

Example:

```kotlin
data class TelemetrySnapshot(
    val memory: Capability<MemoryMetric>,
    val battery: Capability<BatteryMetric>,
    val storage: Capability<StorageMetric>,
    val thermalStatus: Capability<ThermalStatus>,
    val cpuUsage: Capability<CpuUsage>, // likely unavailable on many devices
    val fps: Capability<FpsMetric>      // own-app metrics only unless verified
)
```

Rules:

- Every metric carries its own availability and reason.
- No placeholder zero, fake graph, or estimated temperature.
- System CPU utilization, application-process CPU usage and CPU headroom are three different
  numbers; none may stand in for another. On the verified device only the application figure is
  readable and `HardwarePropertiesManager` throws `SecurityException`, so the Home CPU card reports
  unavailable after one probe per process (ADR 0010).
- Thermal status is not a temperature in °C.
- CPU/GPU clock control is not offered.
- Validation on real devices is required before claiming support.

### 7.1 Shared capability registry (Task 2.4D and 2.4D.1, complete and accepted)

ADR 0013 adds one application-scoped capability source without merging separate concepts:

```text
AppContainer
  |-- deviceInfo: DeviceInfoProvider (one static hardware cache; Task 2.4C)
  `-- capabilityRegistry: CapabilityRegistry = DefaultCapabilityRegistry(
          detector = AndroidCapabilityDetector(deviceInfo, AndroidStandardCapabilityProbe),
          scope = applicationScope)
```

- **Domain (`core/domain/capability/`)**: `CapabilityId` (24 strongly typed ids), `CapabilityDescriptor`
  with `CapabilityCatalog` (definition, detection source, minimum API level, static/dynamic cache
  policy, invalidation scopes, OEM limitation), `CapabilityStatus` with typed `CapabilityReason`
  and monotonic `CapabilityEvidence`, `CapabilitySnapshot`, `CapabilityDetector`,
  `CapabilityRegistry`. Existing `CapabilitySupport` and `DeviceInfo` are reused. `DeviceInfoSection`
  and `DeviceInfoRead` add scoped provider reads. `PermissionStatus`, `PrivilegedAccessState`,
  `FeatureReadiness` and `MetricReading` stay separate; permission state is not part of capability
  contracts (the future Permission Manager owns it) and support is independent of it.
- **Registry behavior**: initial snapshot is Unknown/NotYetChecked for every id. Construction does no
  detection and starts no coroutine. `snapshot: StateFlow<CapabilitySnapshot>` is observable without
  triggering detection. `detect`/`refresh`/`invalidate`/`invalidateScope`/`retryUnknown` are
  on-demand; static evidence is cached in memory until invalidated or refreshed, dynamic capabilities
  (display facts, input enumeration, `LOGICAL_PROCESSORS`, `BATTERY_TEMPERATURE_READING`) re-detect
  per request, Unknown results are never cached, and no live metric values or persisted state exist
  here. `BATTERY_INFORMATION` and `THERMAL_STATUS_API` cache platform support, not current readings.
- **Detector**: `AndroidCapabilityDetector` reads only the `DeviceInfoSection`s each requested batch
  needs from `DeviceInfoProvider` and reuses the existing `batteryReading`/`thermalReading` mappings
  through `AndroidStandardCapabilityProbe` for battery, thermal status and input-device enumeration.
  Non-graphics batches never request GRAPHICS and never initialize EGL; the provider caches per
  section. It uses only public unprivileged APIs, no new permission, no shell, no hidden API, no
  network, and rethrows cancellation. A missing battery temperature extra or an unexpected current
  thermal status maps to Unknown/InsufficientEvidence, never Unsupported.
- **Concurrency**: one shared coroutine per batch runs in the application scope; concurrent requests
  for the same id join it, independent ids do not block each other, a short lock guards only
  in-memory snapshot updates, per-id version tokens reject stale results after invalidation or a
  newer refresh, cancelling one caller does not cancel shared work, and cancellation is never
  published as Unsupported. A stale result is not published or cached; its caller receives
  Unknown/Invalidated with no evidence, and the next request retries once.
- **Invalidation**: `invalidate(ids)` publishes Unknown/NotYetChecked immediately and drops cached
  evidence; an in-flight detection is rejected as stale (see above). Invalidation forwards only the
  affected `DeviceInfoSection`s to the provider, so sensor or memory invalidation does not clear the
  graphics/EGL cache. `invalidateScope(scope)` is the extension point for future permission,
  privileged-access, connected-hardware, display-configuration and OEM triggers; no listener or
  manager is implemented.
- **Deferred**: CPU/GPU utilization and frequency, CPU/GPU temperature aggregation, game FPS,
  per-app battery, privileged diagnostics, advanced modes, refresh/resolution modification, OEM
  gaming services and Shizuku operations are not catalog entries and cannot be reported as
  supported. No feature consumes the registry yet; Home, Game Space and onboarding are unchanged.
- **Verification:** on Nothing A069 (Android 17 / API 37), 23 capabilities report Available and
  `AMBIENT_TEMPERATURE_SENSOR` reports Unsupported/NotSupportedByDevice. Non-graphics detection
  invokes EGL 0 times; first graphics detection 1 time; cached graphics 1 time. Final suites: 364
  unit tests pass, 231 connected tests pass, lint 0 errors, debug assembly passes.
- **Limits:** API 29/30, non-Adreno GPU and non-Nothing OEM verification are not run; no
  privileged metrics are implemented; no automatic invalidation listeners exist yet.

### 7.2 Shared permission manager (Task 2.4E, implemented and verified 2026-12-19)

ADR 0014 adds a separate application-scoped permission source; hardware support, permission
authorization, privileged access, feature readiness and metric readings stay independent:

```text
AppContainer
  |-- permissionManager: PermissionManager = DefaultPermissionManager(
  |       provider = AndroidPermissionStatusProvider(AndroidContextPermissionProbe),
  |       planner = PermissionRequestPlanner(apiLevel, manifestDeclarations, settingsResolver),
  |       scope = applicationScope)
  `-- permissionStatuses = PermissionManagerStatusSource(permissionManager)  // onboarding adapter
```

- **Domain (`core/domain/permission/`)**: `PermissionId` (five verified accesses: Usage Access,
  overlay, `POST_NOTIFICATIONS`, app-wide notifications, battery optimization exemption),
  `PermissionDescriptor`/`PermissionCatalog` (access mechanism, purpose, minimum API level,
  required manifest permission, detection source, request mechanism, request-enabled flag, optional
  flag, OEM limits), typed `PermissionState` (`Granted`, `NotGranted`, `Denied`, `Restricted`,
  `NotRequired`, `Unsupported`, `Unknown`), typed `PermissionReason`, monotonic `PermissionEvidence`,
  immutable `PermissionSnapshot`, `PermissionStatusProvider`, `PermissionManager`,
  `PermissionRequestPlan` and `PermissionRequestOutcome`. No Android types cross the domain.
- **Detection (`AndroidPermissionStatusProvider` + `PermissionPlatformProbe`)**: Usage Access via
  AppOps `OPSTR_GET_USAGE_STATS` with `MODE_DEFAULT` permission fallback and Unknown for ambiguous
  modes; overlay via `Settings.canDrawOverlays`; runtime notifications checked only on API 33+
  and `NotRequired` below; app-wide notifications via `NotificationManager.areNotificationsEnabled`;
  battery exemption via `PowerManager.isIgnoringBatteryOptimizations`. Missing services and read
  exceptions become Unknown and stay refreshable. No usage-history query, overlay, channel,
  service, permission request or battery setting change exists in the read path.
- **Manager behavior**: lazy and in-memory only; initial snapshot Unknown/NotYetChecked; no
  persisted grants; every refresh reads live state; targeted/full refresh supersedes older reads
  with version tokens and rejects stale results as Unknown/Invalidated; `refreshOnResume` coalesces
  duplicate lifecycle reads; per-access failures are isolated; cancellation propagates without
  publishing; no automatic request, Settings launch, polling or permanent observer. A single
  request slot prevents overlapping runtime requests and duplicate Settings launches. The slot is
  released and live state is re-read after every completion outcome (grant, runtime denial,
  cancellation, settings-navigation failure, failed read or re-read cancellation). Duplicate or
  stale completions only re-read state and cannot release another slot or republish denial
  evidence. `completeRequest` never trusts an Activity result code; only a reliable runtime
  denial result can publish `Denied/DeniedByUserRequest`, and the next passive read returns
  `NotGranted` again.
- **Request planning and Settings**: `PermissionRequestPlanner` returns
  `RuntimePermissionRequest`, `OpenSettings`, `NoRequestRequired`, `Unavailable` or `Deferred`
  based on status, API level, manifest declarations and request-enabled flag. `AndroidPermissionSettings`
  builds each public action plus an app-details fallback, resolves it, and catches
  `ActivityNotFoundException`/`SecurityException`; it never builds the direct battery-exemption
  request. `ResolvedSettingsIntent.isAppDetailsFallback` distinguishes the intended
  special-access destination from the app-details fallback. On Android 11+,
  `ACTION_MANAGE_OVERLAY_PERMISSION` ignores the package URI and can show the general overlay
  list, so package-scoped navigation is not guaranteed, intent resolution does not prove OEM
  controls exist, and launch success does not imply authorization success. All production catalog
  entries keep `requestEnabled = false`, so plans are `Unavailable(MANIFEST_DECLARATION_MISSING)`
  or `Deferred(FEATURE_NOT_IMPLEMENTED)`; no grant action is exposed for an unimplemented
  feature. Activity-bound runtime permission execution belongs to a future feature UI; no unused
  permission screen exists. Activity recreation handling for an in-flight request slot is deferred
  until that integration.
- **Lifecycle and onboarding**: `MainActivity.onResume` launches coalesced `refreshOnResume()` in
  `lifecycleScope` using the application scope; onboarding's `PermissionManagerStatusSource` reads
  the same manager and keeps its existing screen, behavior and tests unchanged. Overlapping resume
  callers join the in-flight read for each access (unit tests use deterministic gates/call counts);
  cancelled callers do not corrupt shared state; a later resume reads live state again and sees
  external changes. The old `AndroidPermissionStatusSource` is deleted. `SystemSettingsIntents`
  delegates to the shared `AndroidPermissionSettings`.
- **Manifest and privacy**: no permission, manifest entry, dependency, persistence or telemetry is
  added; `REQUEST_DELETE_PACKAGES` remains the only app-declared permission. Deferred mechanisms
  (microphone, camera, Bluetooth/nearby, media/storage, MediaProjection, accessibility, VPN,
  Shizuku, root/Sui, OEM permissions) have no identifiers in the catalog yet.
- **Capability integration**: permission refresh does not invalidate capabilities, clear
  `DeviceInfo` caches or trigger EGL; tests verify detection and `DeviceInfoProvider` are not
  called. Future permission-dependent detectors add `CapabilityInvalidationScope.PERMISSION` and
  call targeted `invalidate`/`invalidateScope(PERMISSION)`; Task 2.4F will use
  `PRIVILEGED_ACCESS` the same way.
- **Verification (final 2026-12-19, Nothing A069 / API 37)**: 413 unit tests pass (0 failures,
  errors or skipped); 237 connected tests pass; lint 0 errors and 20 warnings; debug assembly
  passes; `git diff --check` and `git fsck --full` pass. Device reads: `USAGE_ACCESS`,
  `DRAW_OVER_OTHER_APPS`, `POST_NOTIFICATIONS`, `BATTERY_OPTIMIZATION_EXEMPTION`
  NotGranted/NotGrantedBySystem and `APP_NOTIFICATIONS` NotGranted/AppNotificationsDisabled. All
  four Settings destinations resolved to their intended action on this device. Manual launch
  check: `MainActivity` resumed, no app services, no permission dialog or Settings screen from
  ARVEX. Temporary device probe (removed before the final suite) measured elapsed monotonic time:
  construction median 27 µs (range 24–112 µs, 50 samples, 0 reads); first full refresh median
  8.796 ms (20 samples, 6.791–19.720 ms); targeted refresh median 2.543 ms (50 samples,
  1.685–4.586 ms); 4 concurrent explicit refreshes median 7.384 ms (20 samples,
  5.494–31.860 ms); 4 coalesced resume refreshes median 5.006 ms (20 samples,
  3.428–9.830 ms, exactly 5 provider reads per sample). See
  `Docs/superpowers/specs/2026-12-19-task-2.4e-shared-permission-manager.md` and ADR 0014.
- **Limits**: API 29–32 physical verification not performed; non-Nothing OEM behavior not
  verified; actual grant/revocation flows deferred; no production permission-request UI; no
  privileged-access integration; Activity recreation handling for an in-flight request slot
  deferred; no automatic permission-change listeners exist.

### 7.3 Privileged access — suspended (Task 2.4F, separated at 2.4F-S3)

V1 is independent of Shizuku and privileged access. No Shizuku client dependency, provider
declaration, package query, manifest entry, runtime wiring, or privileged implementation is part
of the active V1 line. Standard functionality remains fully available without Shizuku.

The suspended privileged-access implementation (production code, JVM and AndroidTest sources,
pinned Shizuku dependencies, provider declaration, lifecycle/DI wiring, and research/verification
records) is preserved unchanged on branch `private development branch` (branched from the shared
checkpoint) and in the S2 preservation bundle. ADRs 0015 and 0016 remain the historical V2
records; ADR 0017 records the suspension decision. The privileged branch resume point is
**future privileged-access work** (not started). No V1 code references removed
privileged packages, and `CapabilityInvalidationScope.PRIVILEGED_ACCESS` remains an inert
extension point with no listener or manager implemented.

## 8. Dependency injection: AppContainer

Use manual constructor injection:

```kotlin
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val installedApps: InstalledAppsSource by lazy { AndroidInstalledAppsSource(appContext) }
    val telemetry: TelemetrySource by lazy { AndroidTelemetrySource(appContext) }
    val settings: SettingsRepository by lazy { DataStoreSettingsRepository(appContext) }
}
```

- Create one container in the `Application`.
- ViewModels receive dependencies through factories.

**Implemented (Task 1.8F).** `app/ArvexApplication` sets `android:name` in the manifest and creates
one `app/AppContainer` in `onCreate`, before any Activity exists. The container keeps
`context.applicationContext`, so no Activity, ViewModel or UI object is stored and configuration
changes cannot recreate the dependencies. It owns one `InstalledGameDiscovery`, one
`DataStoreUserGameOverridesRepository` over the existing `Context.userGameOverridesDataStore`
delegate (one DataStore per process, never a second instance), and one `GameLibraryRepository`.
The only long-lived scope is `CoroutineScope(SupervisorJob() + Dispatchers.Default)`; there is no
`GlobalScope` and no Activity-owned scope. ViewModels receive the container through their factory; this
is not wired yet, because no screen consumes the library in Task 1.8F.
- Services receive dependencies through the container; do not use a global mutable singleton.
- Add Hilt/Koin only if the graph becomes demonstrably difficult to manage, with a new ADR.

## 9. Navigation and state restoration

- Exactly five top-level destinations: Home, Game Space, Portal, Store, Tools.
- Use official Android navigation APIs; do not build a custom back stack.
- Exact library and version are unresolved. Verify compatibility with Kotlin 2.2.10, Compose BOM
  2026.02.01, and AGP 9.5.3 before adding a dependency.
- Compact width: bottom navigation with five items. Game Space uses the compact label “Games”; the
  destination title remains “Game Space.”
- Medium/expanded width, or compact height: icon-only navigation rail using window size classes.
  The rail is 56 dp in a compact-height window and 80 dp otherwise.
- Preserve per-destination scroll/back-stack state when switching.
- Support back navigation, predictive back where available, and state restoration.
- Overlay/capture services are outside the navigation graph.
- Deep links are deferred until Portal/Store routes exist.

## 10. Persistence

### DataStore

Use DataStore initially for:

- Application settings.
- Gaming Bar configuration/position.
- Small key/value state.

### Room

Introduce Room only when structured game-library data justifies it:

- Game metadata cache.
- Favorites/collections with relationships.
- Usage history.
- Wishlist queries.

Do not add Room before a schema need exists. Do not store orders, transaction history, or payment
data locally. Define schema and migration policy before shipping persisted user data.

### 10.1 User game overrides (Task 1.8E)

- **Storage:** AndroidX Preferences DataStore `1.3.0` in `user_game_overrides.preferences_pb`.
  No Room, SQLite, JSON, custom file format or network. One application-owned instance is created
  by the `Context.userGameOverridesDataStore` property delegate and must be read from an
  application context. Two active DataStore instances for the same file are an error.
- **Shape:** two separate `Set<String>` preferences:
  - `user_added_game_packages`
  - `user_hidden_game_packages`

  Each value is a validated package name. The repository maps them to
  `Map<PackageName, UserGameOverrides>`; no new persisted model exists and no package inventory is
  stored.
- **Repository:** `core/domain/UserGameOverridesRepository` exposes
  `overrides: Flow<Map<PackageName, UserGameOverrides>>`, `add`, `hide`, `remove` and `clear`.
  `DataStoreUserGameOverridesRepository` implements it. Classification stays in
  `GameClassifier`; the repository stores decisions only.
- **Atomic writes:** every operation is one DataStore `edit` block:
  - add: add to added, remove from hidden;
  - hide: add to hidden, remove from added;
  - remove: remove from both;
  - clear: remove both keys.

  DataStore serialises `edit`, so concurrent writes cannot overwrite each other. Adding or hiding
  the same package twice does not create duplicates.
- **Precedence is unchanged:** hidden > added > `CATEGORY_GAME` > allowlist > not a game. A package
  present in both stored sets is reported with both flags; `UserGameOverrides.effective` and the
  classifier resolve it to hidden.
- **Errors:** read errors are thrown by the flow; write errors are thrown by the suspend function.
  Nothing is swallowed. Invalid strings found in storage (for example after a manual edit) are
  ignored on read and never crash a collector.
- **Corruption policy:** `ReplaceFileCorruptionHandler` returns empty preferences only when
  DataStore reports a `CorruptionException` (an unreadable file). Valid data is never cleared, and
  no periodic rewrite happens. A corrupt file cannot be parsed, so replacing it lets the app recover
  instead of failing forever.
- **Lifecycle and privacy:** the data stays on the device, is never uploaded or logged as a set, and
  is not exposed outside the app. No internet or broad package visibility permission is added.
  Persisted decisions are not removed when an app is uninstalled; discovery decides whether a
  stored package currently has a launch target.
- **Not implemented:** UI controls, ViewModel wiring, Game Space, icons and launching.

### 10.2 Game favorites (Task 1.8H)

- **Storage:** a second, separate Preferences DataStore in `game_favorites.preferences_pb`, created
  by the `Context.gameFavoritesDataStore` property delegate and read from an application context.
  Favorites do not share a file with add/hide decisions, so corrupt favorites cannot damage them.
- **Shape:** one validated `Set<String>` under `favorite_game_packages`. Invalid strings found on
  read are ignored; the repository maps valid values to `Set<PackageName>`.
- **Repository:** `core/domain/GameFavoritesRepository` exposes `favorites: Flow<Set<PackageName>>`,
  `add`, `remove` and `toggle`. `DataStoreGameFavoritesRepository` implements it.
- **Atomic writes:** each operation is one DataStore `edit` block. `toggle` reads and writes the
  current set inside the same edit and returns the resulting state, so two concurrent toggles cannot
  lose each other. Adding an existing favorite is idempotent.
- **Membership:** favorites persist independently of discovery. A favorite whose package is
  currently uninstalled or undiscovered stays stored but is only joined to visible cards by package
  identity; the screen never fabricates a card for it.
- **Errors:** read and write errors are thrown, not swallowed. The ViewModel reflects a read failure
  distinctly from an empty favorite set.
- **Corruption policy:** `ReplaceFileCorruptionHandler` returns empty preferences only for an
  unreadable file; it never clears a readable store.
- **Lifecycle and privacy:** favorites stay on the device and are not uploaded or logged as a set.
  `AppContainer` owns one repository and one store instance. No permission is added.

### 10.3 Game activity database (Task 2.1)

Room owns activity history only: `arvex_activity.db` with `game_activity` and `game_launch_event`.
DataStore remains the owner of every preference, including favorites and library overrides. The
database is application-owned, excluded from backup, and cleared only by an explicit activity
command. See §12.5 for the schema and semantics.

## 11. Background work and foreground services

ARVEX is foreground-first.

| Feature | Behavior |
| --- | --- |
| Performance Center | Samples while the relevant screen is visible. No background monitoring by default. |
| Gaming Bar (in-app) | Works inside ARVEX without overlay permission. |
| Gaming Bar (floating) | Optional; requires explicit `SYSTEM_ALERT_WINDOW` grant. |
| Screen capture | Requires per-session `MediaProjection` consent and a foreground service with visible notification and stop action. |
| Audio recording | Deferred. |
| Persistent background operation | Not default. Requires explicit user action, a defensible foreground-service type, visible notification, and policy review. |

Constraints:

- Android 14+ enforces foreground-service types; declare the correct type and permission.
- `POST_NOTIFICATIONS` is required on API 33+ for the notification drawer.
- Handle permission revocation and process death without crashing.
- Do not use `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` as a convenience.
- WorkManager is not added for live telemetry; use it only for deferrable work if needed.

## 12. Permissions and package visibility

| Capability | Permission/approach | Policy note |
| --- | --- | --- |
| Installed games | Narrow `<queries>`; `LauncherApps`/package manager | Avoid `QUERY_ALL_PACKAGES` by default |
| Recently Played (initial) | ARVEX-initiated launch tracking | No special permission |
| Recently Played (future) | `PACKAGE_USAGE_STATS` special access | Requires user settings grant and policy review; unresolved |
| Floating overlay | `SYSTEM_ALERT_WINDOW` | Special permission; revocable |
| Screen capture | `MediaProjection` consent; `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_MEDIA_PROJECTION` | Per-session consent; visible notification |
| Notifications | `POST_NOTIFICATIONS` (API 33+) | Runtime permission |
| Audio recording | `RECORD_AUDIO` | Deferred; requires consent |
| Storage | MediaStore/SAF | No broad storage permission by default |
| System uninstall confirmation | `REQUEST_DELETE_PACKAGES` (normal, install-time) | The package installer closes its dialog without it; it never allows a silent delete. Verified in Task 1.8K on API 37 |

- Request permissions in context with a rationale and a denial path.
- Re-check permission state on resume.
- Treat empty/partial package visibility as a valid state and explain it.
- Do not add `QUERY_ALL_PACKAGES` without a documented, approved justification.

### 12.1 Game discovery and classification (Tasks 1.8C–1.8D)

The permanent foundation is split into three layers:

```text
discovery (Android)  ->  classification (pure Kotlin)  ->  library state (later)
PackageManager            GameClassifier               repository / ViewModel
```

- **Discovery** will query launcher activities only:
  `Intent(ACTION_MAIN).addCategory(CATEGORY_LAUNCHER)` with `queryIntentActivities()`. It maps
  Android metadata into domain values and never decides what a game is.
- **Classification** is `core/domain/GameClassifier`, a pure object with no `Context`,
  `PackageManager`, file, network, database or preference access. Unit tests run on the host JVM.
- **Domain types** live in `core/model`: `PackageName` (validated value class), `GameCategory`,
  `GameAvailability`, `GameClassificationSource`, `UserOverrideState`, `UserGameOverrides`,
  `GameLaunchComponent` and `Game`. No `ApplicationInfo`, `ResolveInfo`, `Drawable` or `Bitmap`
  appears in the domain.

**Discovery implementation (Task 1.8D).**

- `core/data/game/AndroidInstalledGameDiscovery` owns the one `PackageManager` call. It queries
  `MAIN` + `CATEGORY_LAUNCHER` with `MATCH_DISABLED_COMPONENTS`, so a disabled app can be reported
  as `DISABLED` instead of disappearing. It makes no per-package lookup: each `ResolveInfo`
  already carries its `ActivityInfo` and `ApplicationInfo`, so an app removed after the query
  cannot break the scan.
- `AndroidCategoryMapping` maps every `ApplicationInfo.CATEGORY_*` constant to `GameCategory`; an
  unknown or future integer maps to `UNDEFINED`. Android constants stay in this data-layer file.
- `LauncherGameMapper` is pure Kotlin. It copies values into `LauncherAppSnapshot`, groups by
  package, and returns one library entry per package:
  - choose an enabled activity first, then the lexicographically smallest fully qualified class
    name; input order never matters;
  - trim the localized label and fall back to the last package segment when it is missing or
    blank;
  - mark `DISABLED` when the app or chosen activity is disabled, and
    `LAUNCH_TARGET_MISSING` when the component cannot be represented;
  - count a package with an invalid identifier as invalid metadata and continue the scan;
  - pass every category, including `UNDEFINED`, to `GameClassifier`. Nothing is filtered before
    classification, so the allowlist and user overrides can still find a game.
- Games are sorted by display name (root locale, case-insensitive) then package name.
- `GameDiscoveryResult` distinguishes `Discovered(games, excludedPackageCount,
  invalidMetadataCount)` from `Failed(SECURITY_RESTRICTED | QUERY_FAILED)`. A successful empty scan
  is valid; a failed query never becomes an empty successful library. Invalid per-package metadata
  is counted, not thrown.
- Device evidence (Nothing A069, Android 17, 2026-12-12): one scan returned 3 games, 94 excluded
  packages and 0 invalid entries. The three known games were found with their localized labels
  (`Among Us`, `Wuthering Waves`, `Silver Palace`), real launcher components and `GAME` category.
  Measured query behaviour on that device: flags `0` returned 89 activities / 88 packages (6 with a
  disabled component); `MATCH_DISABLED_COMPONENTS` returned 576 activities / 97 packages (32 with a
  disabled component). The mapper keeps one entry per package, so only 97 candidates reach
  classification. The flag is kept so a disabled game is reported as `DISABLED` instead of
  disappearing. This is one device only.
- Not part of this layer: persistence, icons, launching, User overrides storage, UI and Home.

**Precedence (highest first):**

1. **User hidden** — excluded, even when Android marks the app `CATEGORY_GAME` or the allowlist
   contains it.
2. **User added** — included when the app has a launcher activity, even with an undefined category.
   An app with no launcher target cannot be added.
3. **Android `CATEGORY_GAME`** — high-confidence automatic signal.
4. **Curated allowlist** — fallback for verified games that omit the category.
5. Otherwise the app is not a game.

**Conflicting overrides:** storage keeps two independent sets (added, hidden). `UserGameOverrides`
resolves a package in both sets to `HIDDEN`, and the classifier tests this rule. Persistence, UI
controls and the repository are not part of Task 1.8C.

**Why `CATEGORY_GAME` alone is insufficient.** `ApplicationInfo.category` is optional. A Task 1.8B
probe on one device (Nothing A069, Android 17 / API 37) found 56 visible third-party launchable
apps, of which only **3 declared `CATEGORY_GAME` (5.4 %)** and **26 declared no category
(46.4 %)**. All three known games on that device were categorised correctly, so the signal looked
precise on that sample; recall is unproven, because an uncategorised game is indistinguishable from
an uncategorised non-game. This is one device only. The signal is therefore automatic but not
sufficient.

**Curated allowlist.** `core/domain/GameAllowlist` is a validated, duplicate-free set of package
names, versioned with the app. It is curated and incomplete: absence proves nothing, and a package
is added only after verification. The list starts empty; seeding it with known games needs explicit
approval. Emulator front-ends, streaming clients and stores must never be added. There is no remote
list and no update service.

**User overrides.** Added and hidden decisions are domain input, so classification is testable
without storage. They let the user correct false negatives (uncategorised games) and false positives
(bad category data). No DataStore, Room or UI is implemented yet.

**Manifest visibility.** The only package visibility declaration is the narrow launcher query:
`MAIN` + `CATEGORY_LAUNCHER`. `QUERY_ALL_PACKAGES` is not present. Discovery still sees a subset of
installed apps and must report empty or partial results honestly.

### 12.2 Game library pipeline (Task 1.8F)

One application-owned pipeline joins discovery and the persisted user decisions. It adds no UI, no
navigation, no icon loading and no launching, and it does not change the precedence in §12.1.

```text
ArvexApplication -> AppContainer
                      |-- InstalledGameDiscovery   (AndroidInstalledGameDiscovery)
                      |-- UserGameOverridesRepository (DataStore, one instance)
                      `-- GameLibraryRepository    (DefaultGameLibraryRepository)
                                   `-> Flow<GameLibraryState>
```

**Contracts** (`core/domain`, pure Kotlin):

- `InstalledGameDiscovery` is a `fun interface` with a synchronous `discover(overrides)`. The
  Android implementation owns the single `PackageManager` query; callers run it off the main thread.
- `GameLibraryRepository` exposes `val library: Flow<GameLibraryState>` and `fun refresh(): Unit`.
  `refresh()` is not suspend, so a UI caller can request a scan without a coroutine.
- `GameLibraryState` has four cases and no Android type.

| State | Meaning |
| --- | --- |
| `Loading` | No scan result yet. The only state that means "not finished". |
| `Content(games, excludedPackageCount, invalidMetadataCount)` | A completed scan. `games` may be empty; that is a valid library. Hidden packages are never in `games`. |
| `DiscoveryFailed(reason)` | The scan could not run (`SECURITY_RESTRICTED` or `QUERY_FAILED`). |
| `OverridesFailed` | The persisted decisions could not be read, so the library is unknown. It is never shown as empty. |

**Integration.** `DefaultGameLibraryRepository` merges a refresh counter and the override flow:

- `refresh()` increments a `MutableStateFlow<Long>`; `flatMapLatest` restarts the pipeline, so the
  override flow is subscribed again and a failed read can recover.
- Inside one run, `overridesRepository.overrides.conflate()` then `map { scan(it) }`. A burst of
  decisions drops stale snapshots and scans only the newest one.
- `scan` holds a `Mutex`, so two `PackageManager` calls never overlap, and runs `discover` on
  `Dispatchers.IO` through `withContext`. Cancellation cannot stop a binder call that is already
  running, so the next scan waits for the previous one to return.
- `stateIn(scope = applicationScope, started = WhileSubscribed(5000), initialValue = Loading)`. The
  scope is the application scope; the flow stops scanning 5 s after the last collector leaves and
  starts again on the next collection. `refresh()` keeps its value while nobody observes, so the
  next collection still scans. There is no polling, WorkManager, service or timer.
- Before emitting, `scan` calls `ensureActive()`, so a replaced scan never overwrites a newer
  state. The newest snapshot always produces the final state; an older result may appear first.

**Errors.** A `GameDiscoveryResult.Failed` becomes `DiscoveryFailed(reason)`. A scan that throws a
non-cancellation exception becomes `DiscoveryFailed(QUERY_FAILED)`; it is never an empty `Content`.
A read error from the override store becomes `OverridesFailed` and ends that pipeline run; the next
`refresh()` restarts the run. Cancellation is always rethrown and never reported as a failure.

**Measurements (Nothing A069, Android 17 / API 37, 2026-12-12).** One instrumented run collected the
real container flow: the first `Content` arrived 645 ms after collection started, with 3 games, 94
excluded packages, 0 invalid metadata and 0 stored overrides. `refresh()` returned the same 3 games
and 94 excluded packages. The three known games were present with real launcher components and
`AVAILABLE` availability. Only 80 instrumented tests ran, all passing; no duplicate package was
found. `MATCH_DISABLED_COMPONENTS` was kept unchanged: the earlier measurement (576 activities / 97
packages versus 89 activities / 88 packages without the flag) showed that the mapper has to group
far more activities, but the flag is the only way to report a disabled game as `DISABLED`. Scan time
was not compared with and without the flag, so no saving is claimed. This is one device only.

### 12.3 Game Space UI (Tasks 1.8G-1.8J)

Game Space is the consumer of §12.2. It adds presentation, icon loading, the platform selector and the
user actions the pipeline already supported; it does not add a second discovery path, a launch path or
new storage.

```text
GameSpaceRoute (feature/gamespace)
  |-- AppContainer.gameLibrary     -> GameLibraryRepository (unchanged)
  |-- AppContainer.userGameOverrides -> UserGameOverridesRepository (unchanged)
  |-- AppContainer.gameCandidates  -> AndroidGameCandidateSource
  |-- AppContainer.gameFavorites   -> GameFavoritesRepository (unchanged)
  |-- AppContainer.gamePlatforms   -> GamePlatformRegistry (Android always visible)
  `-- AppContainer.gameIcons       -> AndroidGameIconProvider
                |
                v
        GameSpaceViewModel -> GameSpaceUiState -> GameSpaceScreen (stateless)
```

**Layering.** `GameIconProvider` returns `android.graphics.Bitmap`, so its contract lives in
`core/data/game`, not `core/domain`. `GameCandidateSource` is pure Kotlin and therefore lives in
`core/domain`. `Game` still carries no artwork and no `Bitmap`, and `navigation/` imports only
`GameSpaceRoute`.

**Add-game candidates reuse the library query.** `AndroidGameCandidateSource` calls the same
`LauncherAppQuery` and the same `LauncherAppRules` as discovery: one `ACTION_MAIN` +
`CATEGORY_LAUNCHER` query, the same visibility limits, the same representative-activity choice. It
filters to packages with a usable launch target that are not already in the library, and permanently
excludes ARVEX's own package. An app may be offered again after being hidden, because
`UserGameOverridesRepository.add` clears a hidden decision. No package visibility is widened.

**Icons.** `AndroidGameIconProvider` reads and rasterises icons on `Dispatchers.IO`, caps each icon at
192 px, and keeps at most 48 in an access-ordered LRU. Concurrent requests for one package share a
single in-flight load through a `CompletableDeferred`; a cancelled load is never cached as "no icon".
Artwork is loaded per tile with `produceState` in `rememberGameArtwork`, so a late icon recomposes one
tile instead of the screen state. A missing icon is normal and renders the approved fallback artwork.

**State.** `GameSpaceUiState` is immutable and flat: `phase`, visible `games`, unfiltered
`discoveredCount`, the `query`/`sortOrder`/`filter`/`favoritesOnly` controls, the offered
`platforms` with the `selectedPlatformId`, and an optional message. Because `discoveredCount` is
unfiltered, the screen distinguishes a genuinely empty library from a search with no matches; a
failure is a third, separate phase; and a selected non-Android platform is a fourth state, shown as
its own empty state, never as an empty Android library. Messages carry an enum plus a game name, so
the ViewModel holds no `Context` and no resource id. Search, filter and sort are pure functions over
the game list and are unit-tested; no keystroke triggers a rescan.

**Platforms (Task 1.8J).** `GamePlatform`/`PlatformIntegration`/`GamePlatformRegistry` live in
`core/domain`/`core/data/platform`. The registry offers only visible platforms: always-visible
platforms plus integrations reporting a successful Portal configuration. Android
(`AndroidPlatformIntegration`) is always visible; its count is the real size of the latest scan, or
`null` while loading/failed, never a fabricated zero. Unconfigured integrations are excluded
entirely. Only Android has a library today, so selecting another visible platform shows the
platform empty state. Selection resolves through the pure `resolveSelectedPlatform`, which falls
back to Android when the selected platform is no longer offered. The selector is a horizontally
scrollable row of compact cards; Favorites survives as a `favoritesOnly` filter with its own empty
states instead of a tab.

**Layout and accessibility.** `ArvexScreenScaffold(horizontalPadding = 0.dp, scrollable = false)` hosts
a fixed header column (title with compact Add only, platform selector, search field
with its inline filter) above a `LazyVerticalGrid(cells = GridCells.Adaptive(100.dp))` capped at 1200 dp,
with a pinned sort-only row at the bottom. There is no header overflow menu: the approved header is
title plus Add only, so Refresh lives as a row in the filter sheet. `gamespaceColumnCount(availableWidthDp, ...)` derives the
column count from the available width (three columns at 360 dp, two below 324 dp, more on tablets,
landscape and split-screen) and is unit-tested. Both read one `horizontalPadding` value, so every element
sits on the same left edge. Keeping the header out of the grid is deliberate: a `LazyVerticalGrid` clips
its content, so a full-span item whose child is wider than the cell paints a clipped fragment at the
window edge. Cards use the approved two-tone design: a 3:4 media section on `surfaceElevated` holding
the fitted launcher icon in a centered circle, the favorite control (top-right) and the installed
indicator (bottom-left), above a darker `surface` title section with the left-aligned game name at
most two lines. The 3:4 ratio covers the media area only. Every circle is a fixed square box clipped
with `CircleShape` (launcher icon 58% of card width clamped to 56–132 dp, 32 dp heart badge, 26 dp
installed badge), so no parent constraint can make it an oval, and the heart keeps a 48 dp
target. A missing icon renders the approved fallback glyph. The game name is visible text and still
the card's accessibility label; the selected platform and filter options are marked in semantics as
well as color, so state is never conveyed by colour alone. A future artwork source can fill the same
media box with `ContentScale.Crop` without a card redesign; none is implemented.

A short window (height below 480 dp and width at least 600 dp, as in phone landscape) puts the
platform selector and search field in one row, hides the "Platforms" heading and shrinks spacing and
the pinned sort row, so the library keeps the remaining height; `gamespaceSharesControlRow` is the
tested pure rule. A short, narrow window keeps the stack. The header title shares the content
padding. The app shell still owns the only `Scaffold`; feedback after add/hide is an inline
dismissible bar, not a second snackbar host.

**Verified.** Task 1.8G evidence stands from its checkpoint. For Task 1.8J, on the physical
Nothing A069 (Android 17 / API 37, 2026-12-13): the full connected instrumented suite passes
(141 tests, 0 failures), including the Game Space screen and route tests and a live run of the real
pipeline showing the three discovered games. Nine captures were inspected (portrait, landscape,
filter sheet with Refresh, Favorites filtering with one real result, sorting options, search
results and the no-match empty state, plus the two provisional captures): 3 columns in portrait,
the rail navigation and adaptive width in landscape, real launcher icons undistorted inside
circular containers, and the Android platform card showing the real count
3. The full host unit suite, debug build and lint also pass. Tablet and other-width evidence comes
from layout and unit tests only; no emulator or AVD exists on this machine. No performance claim is
made for `LazyVerticalGrid` beyond it being the virtualised list API.

### 12.4 Game launching and management (Task 1.8K, completed and approved 2026-12-13)

Launching is a small, platform-aware pipeline. The domain holds the contract; only the Android data
layer touches `PackageManager` and intents.

```text
GameSpaceScreen --(tap)--> GameSpaceViewModel.launch(game)
                              |  in-flight guard + 1 s duplicate window
                              v
                        GameLauncher (core/domain)
                              |  routes by PlatformId
                              v
                     DefaultGameLauncher -> PlatformGameLauncher
                                                `-- AndroidGameLauncher (core/data/game)
                                                      |-- package installed?
                                                      |-- application enabled?
                                                      |-- launcher activity resolvable?
                                                      `-- startActivity -> GameLaunchOutcome
```

**Typed outcomes.** `GameLaunchOutcome` is a sealed value: `Dispatched`, `UnsupportedPlatform`,
`NotInstalled`, `Disabled`, `LaunchTargetMissing`, `SecurityRestricted`, `ActivityNotFound` and
`Failed`. `Dispatched` means only that Android accepted the intent; ARVEX does not claim that the
game started, drew a frame or stayed open. A platform with no registered launcher returns
`UnsupportedPlatform`, never a fake success, so future Portal integrations become launchable by
registering one `PlatformGameLauncher` (`DefaultGameLauncher` needs no change). `GameLaunchTarget` is
pure Kotlin; the last known launcher activity is a hint, because an update can move it.

**Live checks.** `AndroidGameLauncher` re-reads the package on every request instead of trusting the
library scan: it catches `NameNotFoundException`, reports `Disabled` from `ApplicationInfo.enabled`,
prefers the explicit launcher component only while `resolveActivity` still finds it, falls back to
`getLaunchIntentForPackage`, and starts with `FLAG_ACTIVITY_NEW_TASK`. `SecurityException`,
`ActivityNotFoundException` and other recoverable `RuntimeException`s map to their own outcomes.
The only manifest addition is `REQUEST_DELETE_PACKAGES`, for the system uninstall dialog; the launch
path itself needs no permission.

**Duplicate prevention.** The ViewModel drops a request while one is running and for one second after
Android accepted a launch. The clock is injectable, so the rule is unit-tested without sleeping. A
dispatched launch shows no message; only a failure shows one, with the real reason.

**Management sheet.** Long press opens a Material 3 `ModalBottomSheet`; a single tap launches. The
sheet shows the real launcher icon in a circle, the real title, the selected platform and the scan's
availability, and its action list scrolls. Actions in order: Launch game, Add/Remove favorite, App
info, Hide from Game Space, Uninstall game (destructive color). The sheet is stateless: it receives
the game, favorite state and callbacks, and `GameSpaceViewModel.managementGame` owns the selection.
The favorite control remains a sibling overlay, so it never launches or opens the sheet.

**Hide and uninstall.** Hide reuses `UserGameOverridesRepository.hide` after an `AlertDialog` that
says it does not uninstall and that Add games restores the game; the hidden game leaves the library
and its sheet closes. Uninstall uses `Intent.ACTION_DELETE` with `EXTRA_RETURN_RESULT` through
`ActivityResultContracts.StartActivityForResult`, so Android owns the confirmation and the app never
deletes a package itself. `REQUEST_DELETE_PACKAGES` is declared because the package installer
otherwise closes its confirmation immediately on the verified device; it is a normal install-time
permission, adds no runtime prompt, and does not permit a silent uninstall. The library refreshes
only after `RESULT_OK`, and a cancel changes nothing; a
`BroadcastReceiver` for package added/removed/changed/replaced refreshes it for changes made in
system settings. App details uses `ACTION_APPLICATION_DETAILS_SETTINGS` with a `package:` URI. Both
intents are built in `core/data/game` and tested without starting anything.

**Verified — first pass.** On the physical Nothing A069 (Android 17 / API 37, 2026-12-13): the
connected suite passes (155 tests, 0 failures), including tap-to-launch callbacks, long-press sheet
actions and order, favorite independence, hide confirmation and cancel, app-info and uninstall
intents, portrait and landscape sheet layouts at a large font scale, and a controlled launch-failure
capture. The full host unit suite passes (175 tests, 0 failures) and lint reports 0 errors and 18
warnings, the same warning set as the Task 1.8J baseline. A real single-tap launch was observed:
Android moved to `com.elementagames.silverpalace.google/com.epicgames.unreal.GameActivity`. The
failure path was rendered from a controlled state, not by uninstalling a user app, and no mock is
presented as a real launch. Tablet evidence comes from layout tests only.

**Verified — final pass (same device, 2026-12-13).** A disposable test game
(`com.arvex.testgame`, built only for this check) was used for the flows that must not touch a
personal app:

- **App info:** the sheet opened `com.android.settings/…SpaActivity` at the real Among Us page.
- **Uninstall cancellation:** the system confirmation opened from the app; Cancel returned to
  ARVEX with the package still installed and the sheet unchanged.
- **Uninstall confirmation:** Confirm removed the package, closed the sheet, and refreshed the
  library from 4 to 3 games without a manual refresh. The favorite entry and the rest of the
  override store were unchanged.
- **Defect found and fixed:** the first attempts produced no dialog. Logcat showed
  `UninstallRepository: Uid … does not have REQUEST_DELETE_PACKAGES`, so the package installer
  closed immediately. After the manifest addition, the dialog opened from the app as intended.
- **Package-change refresh:** reinstalling the test game while ARVEX was open made its card and
  real favorite state reappear without a manual refresh; removing it again removed the card.
- **Hide and restore:** Hide showed the confirmation copy, removed the card, kept the app
  installed, and wrote only the hidden set. Add games listed the app again; Add restored the card
  and cleared the hidden entry. The rest of the override file was intact.
- **State preservation:** a search for “silver” and the selected sort survived a real launch of
  Silver Palace and the return to ARVEX. The favorite control and the long press never started a
  game; focus stayed in ARVEX for the whole sheet interaction.
- **Large font and landscape:** at 1.30 font scale in portrait, all five actions were visible. In
  landscape at the same scale the sheet scrolled to reach Uninstall game. All five actions were
  reported by the accessibility tree with their real labels.
- **Duplicate prevention:** the clock is `System.nanoTime() / 1_000_000` (monotonic), injected in
  tests, with an in-flight job guard and a one-second post-dispatch window. The device run did not
  produce a second activity for a repeated request; the rule itself is unit-tested.
- **Limitations kept:** filter and scroll persistence were not separately observed on the physical
  device in the final pass; they rest on the retained ViewModel/grid state and the instrumented
  tests. Tablet evidence is layout-test only, and the `REQUEST_DELETE_PACKAGES` behavior was
  verified on one API 37 device.

The disposable package was removed after the checks, and the device library is back to the three
real games. Screenshots for the review are in
`UI Reference Images/gamespace-1.8k-review/` (`gamespace-sheet-portrait.png`,
`gamespace-sheet-favorite.png`, `gamespace-hide-confirmation.png`,
`gamespace-sheet-landscape.png`, `gamespace-sheet-landscape-scrolled.png`,
`gamespace-sheet-landscape-largefont.png`, `gamespace-sheet-landscape-largefont-scrolled.png`,
`gamespace-launch-failure.png`). That folder is review evidence and is not part of the source
commit.

### 12.5 Game activity tracking (Task 2.1, completed and approved 2026-12-13)

Activity history records **accepted launch dispatches**, not confirmed gameplay. It is local,
platform-aware and shared by every launch entry point.

```text
Game Space tap -> ViewModel duplicate guard -> GameLauncher (activity-wrapped)
                                                    |
                                                    v
                                          AndroidGameLauncher
                                                    | Dispatched
                                                    v
                                  Room transaction: summary + event
                                                    | Flow
                                                    v
                     ViewModel recently-launched order / future Home queries
```

**Identity.** `GameIdentity(platformId, gameId)` is the key. On Android `gameId` is the validated
package name; a future Portal launcher supplies its own store/library id. Display names, artwork and
install paths are not part of the key, so a rename or reinstall keeps the history. The same text on
Android and Steam is two different identities.

**Domain contracts** (`core/domain/GameActivity.kt`, pure Kotlin):

- `GameActivitySummary(identity, firstLaunchAt, lastLaunchAt, launchCount)` — UTC `Instant` values.
- `GameLaunchEvent(id, identity, dispatchedAt)` — one row per accepted dispatch.
- `GameActivityRepository` — recent queries, per-game activity, last launch, count, event history,
  clear one game, clear all.
- `RecentGame(game, activity)` and `resolveRecentGames` — join history to the current library,
  exclude hidden/missing/unavailable games from launchable results without deleting records.

**Recording.** `ActivityRecordingGameLauncher` decorates the shared `GameLauncher`, so Game Space,
Home and future Portal launches all record through one path. It records only
`GameLaunchOutcome.Dispatched`; failures, unsupported platforms and duplicate requests dropped by the
ViewModel guard never reach Room. A persistence error is passed to an `onFailure` callback (the
container logs it) and the launch still returns `Dispatched`. The wall clock is injectable and is
separate from the monotonic duplicate clock used by `GameLaunchCoordinator`. Home (Task 2.2) and
future Portal features launch through `AppContainer.gameLauncher` and must not construct a raw
platform launcher; that is what guarantees recording cannot be bypassed. Duplicate prevention lives
in the app-wide `GameLaunchCoordinator` (in-flight guard + 1 s monotonic window) shared by Home and
Game Space and is not part of the recording decorator, so any new screen must go through the
coordinator instead of keeping its own guard.

**Final-review reliability fix.** One defect was found and corrected: the first implementation
awaited the Room write inline, so a ViewModel-scope cancellation right after dispatch (backgrounding,
navigation, ViewModel destruction) could lose an accepted event. The write now runs under
`NonCancellable` once Android has accepted the dispatch, `CancellationException` is rethrown to the
caller, and the caller still receives [GameLaunchOutcome.Dispatched] only after that one attempt
(so the delay is one bounded local transaction). The dispatch outcome is unchanged. Remaining limit,
documented honestly: if the process dies between Android accepting the intent and the local write,
that one event cannot be recorded by any local mechanism. A second defect was corrected in the
summary update: `last_launch_at` now only moves forward (`MAX`), so a wall-clock jump backwards
cannot make the summary's last launch earlier than its first launch, while event rows keep the true
wall-clock time.

A third defect was found and corrected at final closure: the first-attempt retry on the application
scope was **unsafe** and was removed. Room returns success only after its transaction commits, so
an exception can also be thrown after a commit (or a racing clear can land between attempts); a
blind retry would then duplicate the event and double-count the launch, or resurrect history the
user had just cleared. The recorder therefore makes exactly one cancellation-shielded attempt with
the one timestamp captured at dispatch, and reports any failure through `onFailure` instead of
guessing. No pending write exists after `launch()` returns, so a later clear can never be undone
by background work.

**Database.** Room 2.8.5, schema version 1, `exportSchema = true`, schemas in `Android/app/schemas`.
No destructive migration is configured.

| Table | Columns | Key |
| --- | --- | --- |
| `game_activity` | `platform_id`, `game_id`, `first_launch_at`, `last_launch_at`, `launch_count` | composite `(platform_id, game_id)` |
| `game_launch_event` | `id`, `platform_id`, `game_id`, `dispatched_at` | `id` autoincrement; index on `(platform_id, game_id, dispatched_at)` |

Each dispatch runs one transaction: insert the summary with count 0 only when absent, increment
`last_launch_at`/`launch_count`, insert the event. `first_launch_at` is therefore written once, and
concurrent writes serialise on the database. Reads are bounded in SQL (`LIMIT`), ordered by
`last_launch_at DESC` with `platform_id`/`game_id` as the deterministic tie-break; events order by
`dispatched_at DESC, id DESC`. The exported v1 schema
(`Android/app/schemas/com.arvex.gaming.core.data.activity.ArvexActivityDatabase/1.json`) is part of
the intended commit.

**Game Space.** The sort menu gains `RecentlyLaunched`. It uses the persisted last-dispatch time:
launched games first (newest first), never-launched games after, and the case-insensitive name +
package comparator for every tie. A history read failure falls back to name order; the game list
still loads.

**Home contract.** Home uses
`GameActivityRepository.observeVisibleRecent(library, limit)`, which pages through the bounded
history (keyset `recentPageAfter`, 500 rows per page), joins each page to the visible library and
only then applies the caller's limit. Applying a limit before filtering was a real defect class
found in review: hidden or unavailable rows could consume a whole page and return too few visible
games; paging means the visible limit is filled even when more than a page of newest rows is
hidden or unavailable. `observeRecent(limit)` remains the raw history query for
other consumers, and `resolveRecentGames` remains the pure join. Hidden games and games that are
not currently launchable are excluded from visible results, while their rows stay in Room. Home
shows at most eight of those games, newest first, and joins each summary back to its library game by
`GameIdentity`.

**Privacy and backup.** There is no permission, no Usage Access, no monitoring service, no network
call and no account. Both backup rule files exclude `arvex_activity.db` (plus `-wal`/`-shm`) from
cloud backup and device transfer, so the activity database is not copied off the device by those
systems. Preferences keep their previous backup behaviour. Clearing history is repository-only and
never touches DataStore, favorites or installed apps.

**Known limits.** A dispatch does not prove playtime or a session; none is recorded. Only Android
launches are recorded today. A history write failure is logged, not shown in the UI. The database
has one version and no migration history yet; a future schema change must add a reviewed migration.
Process death between dispatch and persistence can lose one event (see the reliability fix above).

**KSP / AGP note.** Room 2.8.5 runs on KSP `2.2.10-2.0.2`, the build AGP 9.5.3 pins for Kotlin
2.2.10. AGP 9's built-in Kotlin rejects KSP's source-set DSL, so
`android.disallowKotlinSourceSets=false` is set in `Android/gradle.properties`. It may be removed
only after an AGP/KSP upgrade makes the DSL accepted, and that must be verified by a clean build
with the flag deleted — not by deleting it speculatively. No unrelated dependency was upgraded.

**Verified (Nothing A069, Android 17 / API 37, 2026-12-13).** Full checks: 191 unit tests pass,
168 instrumented tests pass, lint reports 0 errors and 18 warnings, and the debug build installs.
Against the Task 1.8K baseline (175 unit, 155 instrumented, 0 errors, 18 warnings) this is +16 unit
and +13 instrumented tests, with an unchanged lint warning count. On the device: launching Silver
Palace put it first in “Recently launched”, then launching Among Us put Among Us first; the database
held one summary and one event per game. A fast double tap on Among Us added exactly one dispatch
(three events in total). Tapping a disabled disposable test game showed its disabled message and
wrote no row. After a force-stop and relaunch the recent order stayed the same. Favorite toggle,
portrait and landscape layouts stayed functional; the disposable app was removed afterwards. The
full connected suite first had one unrelated design-system flaky failure (“No compose hierarchies
found”); the class passed alone and the clean full rerun passed all 168.

**Final-review corrections (same device, 2026-12-13).** After the reliability fix (NonCancellable
write + one application-scope retry, forward-only summary time) and the filter-before-limit fix,
the full checks pass again: 194 unit tests, 172 instrumented tests, lint 0 errors / 18 warnings
(unchanged pre-existing set), debug build succeeds, and ARVEX was reinstalled and launched after
the instrumented run. The flaky design-system test
(`ArvexDesignSystemComponentsTest.components_stay_complete_at_100_150_and_200_percent_font_scale`)
is not a Task 2.1 regression: the file is unchanged by this task (last touched in the baseline
commit), the failure was a one-off “No compose hierarchies found” in a full sequential run, the
class passes alone, and the clean full rerun passes. The likely cause is a pre-existing timing/
window issue in that test's 2400 dp-high content under full-suite load; it was not hidden by
disabling the test, adding delays, or weakening assertions.

**Final closure (same device, 2026-12-13).** Retry safety was re-inspected before approval. The
application-scope retry was removed as unsafe (see above); `NonCancellable` now covers exactly one
attempt with the single captured dispatch timestamp, so no duplicate-after-commit and no
resurrection-after-clear is possible from background work, and the launch delay stays one bounded
local transaction. `observeVisibleRecent` now pages by keyset cursor, so the visible limit is
filled even with more than 500 hidden/unavailable newest rows. Regression coverage: exactly-one
attempt with timestamp preservation (unit), and a 505-hidden-row visible-limit fill (Room). Final
verified baseline: **195 unit tests passed, 173 instrumented tests passed on Nothing A069,
0 lint errors, 18 existing lint warnings, successful debug build and physical-device installation
and launch.** Limitations are unchanged: a successful dispatch does not prove gameplay; there is no
playtime or session tracking; process termination between dispatch and persistence may prevent a
single event from being recorded; the activity database is excluded from backup and device
transfer; the AGP/KSP compatibility flag is temporary (see below); verification is single-device;
and the intermittent design-system test failure's exact cause remains unconfirmed (pre-existing,
file unchanged by Task 2.1, passes alone and in clean full reruns; not a Task 2.1 regression).

## 13. Portal integration boundaries

Portal is a major release target and a primary product highlight. It detects and launches supported
external apps/environments:

- Emulator apps and supported platform launchers.
- PC remote-play/streaming clients where installed.
- Steam and Epic Games only through supported installed clients and supported authentication.
- Linux/desktop environments only through user-installed apps/VMs where the device supports them.
- Cloud Gaming initially shows “Coming soon”; no server infrastructure is built.

Rules:

- Prefer explicit intents/launcher activities; validate package/intent data.
- Show Available / Install required / Setup required / Experimental / Unsupported / Coming soon
  with a reason.
- Do not bundle emulator cores, BIOS, ROMs, Steam SDK/runtime, Linux, or PC infrastructure.
- Do not claim universal controller/streaming/Linux support.
- Steam, Epic and PC functionality stay dependent on verified feasibility, licensing and supported
  authentication; no integration is shown as working before it is.
- Evaluate DroidDeck and other suitable open-source projects before implementing a complex gaming
  environment from scratch. Check the licence first.
- Portal games join the Game Space library and Recently Played through the same domain contracts.
- The supported integration list is unresolved and requires research/device testing.

## 14. Store commerce boundaries

Initial scope (approved):

- Catalog browsing.
- Product categories.
- Verifiable offer information.
- Local wishlist.

Deferred (blocked):

- Checkout.
- Orders/transaction history.
- Gift-card redemption or sales.
- In-game top-ups.
- Game purchases.
- DLC/expansions.
- Subscriptions.

Rules:

- Do not represent an item as purchasable without a verified purchase route.
- Do not fabricate prices, discounts, availability, or urgency.
- Do not store payment data.
- Provider, billing policy, partner agreements, tax, refunds, and regional availability are
  unresolved.
- No Store network layer or checkout architecture is approved yet.

## 15. Testing and quality gates

- Unit tests for ViewModels, domain logic, and mappers.
- Compose UI tests for navigation, icon-only semantics, and key interactions.
- Fakes for capability gateways; no real device dependency in unit tests.
- Manual device testing for permissions, overlay, capture, and telemetry.
- `assembleDebug`, `testDebugUnitTest`, and `lintDebug` must pass before a phase is considered done.
- Benchmark/screenshot testing is deferred until tooling is approved; baseline performance should be
  measured before major features.
- Report actual results, including skipped tests and unavailable devices.

## 16. Build and dependency risks

| Risk | Mitigation |
| --- | --- |
| Old AndroidX versions vs. SDK 37/Compose BOM 2026.02.01 | Controlled dependency-alignment task; verify each addition |
| Navigation/lifecycle-compose not present | Add only after library/version verification |
| Release optimization/R8 unverified | Run `assembleRelease` in release-readiness work |
| No signing config | Define before release |
| Configuration cache/parallel builds | Verify new plugins are compatible |
| Large icon/artwork lists | Plan image loading/caching before Game Space; no unapproved dependency |
| Dynamic color/light theme | Replace with dark-only theme in Phase 1 |
| Store network/provider | Do not build until commercial model is approved |

## 17. Unresolved decisions

1. Exact crimson brand value and accessible text accent.
2. Exact navigation library and version.
3. Dependency alignment scope/versions.
4. Recently Played future Usage Access (optional, never required).
5. Suggested Games: owner review of the bundled seven-game catalog and licensed cover artwork
   (the catalog itself is implemented; Discover is no longer a Home section).
6. Store commercial provider and policy model.
7. Background monitoring beyond foreground-first behavior.
8. Real-device capability validation (telemetry, overlay, capture).
9. Detailed Portal integration support list, including DroidDeck evaluation and licences.
10. Persistence schema and Room timing; activity-history retention limit.
11. Compact navigation label confirmation (approved “Games”, visual verification pending).
12. Audio recording scope (deferred).
13. Exact Shizuku capability set and per-capability approval flow.
14. OEM gaming-overlay detection rules and supported restoration paths.
15. Module distribution and signing model for optional modules.

## 18. Planned platform systems (approved direction, not implemented)

These systems are approved in direction. None is implemented, and none may be described as
available until its task is complete and verified.

### 18.1 Feature availability

- One availability model shared by Portal, Tools, Store and Module Manager.
- States: Available, Install required, Setup required, Experimental, Unsupported, Coming soon.
- Availability derives from real implementation, permission state, installed modules and device
  capabilities. A missing integration is never registered as a fake platform.
- The existing `GamePlatformRegistry` is the first consumer pattern: only visible/configured
  platforms are offered.

### 18.2 Privileged Access Manager (Shizuku)

- Shared infrastructure for Performance Center, Game Bar and advanced tools.
- Optional: ARVEX stays functional without Shizuku or root.
- Detect availability and authorization; handle denial, revocation and service disconnection.
- Expose only supported capabilities through shared contracts.
- Require explicit approval before changing a system setting; preserve original values and restore
  them where possible.
- Never claim unrestricted system access.

### 18.3 Onboarding and permission management

Implemented in Task 2.3 (ADR 0011). Onboarding is a ViewModel-stepped feature in
`feature/onboarding/` that runs outside the five-destination shell on fresh installs only; the
shell NavHost is unchanged. Completion lives in a dedicated `onboarding` DataStore file (flag +
timestamp only). Upgraders with existing local data are completed on first read. Permission
states are never persisted: `AndroidPermissionStatusSource` reads them live (AppOps for Usage
Access, `Settings.canDrawOverlays()` for overlay, the API 33+ runtime permission for
notifications) and the UI re-reads on every resume. Neither `PACKAGE_USAGE_STATS` nor
`SYSTEM_ALERT_WINDOW` is declared yet.

Onboarding renders outside the shell Scaffold, so it applies its own window insets:
`OnboardingScreen` passes `WindowInsets.safeDrawing` to `ArvexScreenScaffold` (applied once,
background still full-window) and uses a fixed bottom action bar below a scrollable content area.
When width >= 600 dp, height >= 320 dp and font scale <= 1.3 it splits into two columns
(`OnboardingLayout.kt`); portrait and large font scales use one scrollable column. The Ready
subtitle and summary status rows are derived from real preparation results; optional setup cards
show `Setup later` / `Coming soon` pills and offer no grant buttons.

The step list is not hardcoded (2.3H): `onboardingVisibleSteps(permissions)` includes Optional
setup only when at least one permission row is `actionable` (its kind is in the ViewModel's
`actionablePermissions`, default empty, and the live state is `NotGranted`). Production therefore
runs Welcome → Getting ready → Ready, and the same code runs all four steps when a future feature
provides actionable permissions. Navigation uses adjacent visible steps (`nextStep` /
`previousStep`), and the step bar uses `onboardingStepProgress` (bar index, bar count) with
`Step X of Y` and `ProgressBarRangeInfo` semantics. Short windows (height < 420 dp) use compact
spacing, a 56 dp Ready badge and shelf tiles from `onboardingShelfTileSize`. Partial device
readings are `PrepStepState.Partial` and never show a Ready success. Onboarding count strings are
Android plurals read with `pluralStringResource`.

### 18.4 Game Activity Tracking

- Record ARVEX-initiated launches only, with a typed outcome and monotonic dispatch time.
- Local, bounded history; no playtime or session-length claim without a verified source.
- Usage Access remains a separate optional source.

### 18.5 Game Bar Compatibility Manager

- Detect known OEM and Play Games overlays where possible.
- Give device-specific setup guidance and prefer disabling a conflicting overlay, not a whole
  service.
- Never disable an OEM service automatically; require explicit confirmation and support
  restoration.
- Android has no universal default Game Bar role; do not claim universal replacement.

### 18.6 Module Manager, Devices and Tools

- Module Manager controls optional modules (Connect, Studio); Performance Center and Game Bar stay
  built-in.
- Devices covers controller, keyboard and mouse inventory and guidance.
- The Tools dashboard groups Performance Center, Game Bar, Devices, Module Manager, Connect and
  Studio with availability and permission requirements shown before entry.


## 19. Change control

- Do not convert an unresolved item into an accepted decision without owner approval.
- Record significant architecture changes in `Docs/decisions/`.
- Do not modify Android source, XML, or Gradle files as part of documentation-only work.
