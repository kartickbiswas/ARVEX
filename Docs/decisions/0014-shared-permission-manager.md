# ADR 0014 — Shared permission manager

- Status: Accepted (Task 2.4E complete and committed locally, 2026-12-19)
- Date: 2026-12-19
- Deciders: ARVEX owner

## Context

Task 2.3 added live permission reads inside onboarding (`AndroidPermissionStatusSource`). That
reader covered three onboarding rows only and could not serve Game Space, Performance Center, Game
Bar or future features. Task 2.4D.1 removed permission state from capability contracts and
reserved `CapabilityInvalidationScope.PERMISSION` for a future permission manager.

Android has several different access mechanisms, and they are not interchangeable:

- **Permission declaration** is a static `<uses-permission>` entry in the manifest.
- **Permission grant** is the current runtime authorization (`checkSelfPermission`) for a dangerous
  permission such as `POST_NOTIFICATIONS` on API 33+.
- **Special access authorization** is a separate user grant, read through `Settings.canDrawOverlays`
  for overlays or the `OPSTR_GET_USAGE_STATS` AppOps mode for Usage Access.
- **System-wide feature setting** is the app-wide notification enablement read through
  `NotificationManager.areNotificationsEnabled`; it is independent from the runtime permission and
  from per-channel settings.
- **Battery optimization exemption** is an optional power allowlist entry read through
  `PowerManager.isIgnoringBatteryOptimizations`; it does not guarantee uninterrupted background
  work and must not be tied to `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` without approval.
- **Device-policy restriction** and **privileged service authorization** (Shizuku, root/Sui) are
  separate concerns. Task 2.4E reads neither and implements no privileged access.

Official sources checked on 2026-12-19:

- AppOpsManager and `OPSTR_GET_USAGE_STATS` (API 21):
  <https://developer.android.com/reference/android/app/AppOpsManager>
- `Settings.canDrawOverlays` (API 23) and `SYSTEM_ALERT_WINDOW`:
  <https://developer.android.com/reference/android/provider/Settings#canDrawOverlays(android.content.Context)>
- `POST_NOTIFICATIONS` runtime permission (API 33+):
  <https://developer.android.com/develop/ui/views/notifications/notification-permission>
  and <https://developer.android.com/reference/android/Manifest.permission#POST_NOTIFICATIONS>
- `NotificationManager.areNotificationsEnabled` (API 24):
  <https://developer.android.com/reference/android/app/NotificationManager#areNotificationsEnabled()>
- `PowerManager.isIgnoringBatteryOptimizations` (API 23) and Doze exemptions:
  <https://developer.android.com/reference/android/os/PowerManager#isIgnoringBatteryOptimizations(java.lang.String)>
  and <https://developer.android.com/training/monitoring-device-state/doze-standby>
- `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` and
  `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`:
  <https://developer.android.com/reference/android/provider/Settings#ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS>
- Settings intent resolution, `ActivityNotFoundException` and `SecurityException` handling, and
  Activity Result APIs:
  <https://developer.android.com/training/basics/intents/result>
  and <https://developer.android.com/reference/android/content/Intent>
- Android 11 system alert window changes and `ACTION_MANAGE_OVERLAY_PERMISSION` behavior:
  <https://developer.android.com/about/versions/11/privacy/permissions#manage_overlay>
  and <https://developer.android.com/about/versions/11/reference/compat-framework-changes>
  (`CHANGE_RESTRICT_SAW_INTENT`), plus the `ACTION_MANAGE_OVERLAY_PERMISSION` reference:
  <https://developer.android.com/reference/android/provider/Settings#ACTION_MANAGE_OVERLAY_PERMISSION>
- Runtime permission behavior, one-time permissions and notification runtime permission:
  <https://developer.android.com/training/permissions/requesting>
  and <https://developer.android.com/about/versions/13/behavior-changes-all>

## Decision

### 1. Independent responsibilities

Keep these concepts separate:

1. `CapabilityRegistry` — hardware and platform support (ADR 0013).
2. `PermissionManager` — current permission and special-access authorization (this ADR).
3. `PrivilegedAccessManager` — future Shizuku authorization and execution identity (Task 2.4F).
4. `FeatureReadinessResolver` — future feature availability.
5. `MetricReading` — actual measurement availability.
6. `DeviceInfoProvider` — hardware and platform facts.

Permission denial never changes hardware capability support. `PermissionManager` is not a feature
readiness manager. `CapabilitySupport.PermissionRequired` and related permission contracts removed
in Task 2.4D.1 are not reintroduced.

### 2. Domain contracts (`core/domain/permission/`)

- `PermissionId`: strongly typed catalog identifiers for the five verified access layers:
  `USAGE_ACCESS`, `DRAW_OVER_OTHER_APPS`, `POST_NOTIFICATIONS`, `APP_NOTIFICATIONS`,
  `BATTERY_OPTIMIZATION_EXEMPTION`. Notifications are split into runtime permission and app-wide
  enablement because Android has two independent layers and the runtime layer is `NotRequired`
  below API 33.
- `PermissionDescriptor` and `PermissionCatalog`: definition, access type, purpose, minimum API
  level, required manifest permission, detection source, request mechanism, request-enabled flag,
  optional flag and known limitations. A registered access is not automatically requestable:
  `requestEnabled` is false for every production entry until an implemented feature consumes it.
- `PermissionState` (the authorization state): `Granted`, `NotGranted`, `Denied`, `Restricted`,
  `NotRequired`, `Unsupported`, `Unknown`.
- `PermissionReason`: typed reasons including passive-read results, `AmbiguousAppOpMode`,
  `AppNotificationsDisabled`, `NotRequiredByPlatform`, `ApiLevelTooLow`, `SystemServiceUnavailable`,
  `DetectionFailed`, `DeniedByUserRequest`, `RestrictedByPolicy` and `Invalidated`.
- `PermissionEvidence`: source and monotonic observation time. Evidence is absent before the first
  read and on stale-result rejection.
- `PermissionSnapshot`: immutable map with an honest Unknown/NotYetChecked initial state.
- `PermissionStatusProvider`: read-only live source contract.
- `PermissionManager`: application-scoped `StateFlow<PermissionSnapshot>`, `status`, targeted and
  full `refresh`, coalesced `refreshOnResume`, `prepareRequest`, `completeRequest`, `cancelRequest`.
- `PermissionRequestPlan`: `RuntimePermissionRequest`, `OpenSettings`, `NoRequestRequired`,
  `Unavailable`, `Deferred`.
- `PermissionRequestOutcome`: runtime granted/denied result, returned from settings, cancelled,
  or failed.

No Android `Activity`, `Context`, `Intent` or UI type appears in domain models.

### 3. Read-only status detection (`core/data/permission/`)

`AndroidPermissionStatusProvider` classifies `PermissionPlatformProbe` results:

- **Usage Access:** AppOps `checkOpNoThrow(OPSTR_GET_USAGE_STATS, uid, packageName)`. `MODE_ALLOWED`
  is `Granted`; `MODE_IGNORED`/`MODE_ERRORED` are `NotGranted`; `MODE_DEFAULT` falls back to the
  `PACKAGE_USAGE_STATS` permission check; any other mode is `Unknown/AmbiguousAppOpMode`. A missing
  AppOps service is `Unknown/SystemServiceUnavailable`. No usage-event query is made, so no usage
  history is read and an empty query is never treated as denial.
- **Display over other apps:** `Settings.canDrawOverlays(context)` only. It is independent from
  whether an overlay service exists; no overlay and no service are created.
- **Runtime notifications (`POST_NOTIFICATIONS`):** below API 33 returns
  `NotRequired/NotRequiredByPlatform` without checking the permission; at API 33+ it reads
  `checkSelfPermission`. Passive reads never fabricate `Denied` or `Restricted`.
- **App-wide notifications (`APP_NOTIFICATIONS`):** `NotificationManager.areNotificationsEnabled()`;
  false becomes `NotGranted/AppNotificationsDisabled`. It is independent from the runtime
  permission and per-channel settings. ARVEX creates no notification channel for detection.
- **Battery optimization exemption:** `PowerManager.isIgnoringBatteryOptimizations(packageName)`.
  It is optional. ARVEX does not add `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, does not build
  `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, and does not modify battery settings.
- Missing services and exceptions become `Unknown` with a typed reason and stay refreshable.
  Unsupported API levels or mechanisms become `Unsupported` with a typed reason.
- `AndroidContextPermissionProbe` contains the only Android API calls and catches
  `SecurityException`/other exceptions per read. It uses only public, unprivileged APIs and does
  not read privileged state.

### 4. Manager behavior (`DefaultPermissionManager`)

- Application-scoped, in-memory only, lazy. Construction performs no read and starts no coroutine.
  No Activity or Context is stored.
- Every refresh reads live Android state again. No grant or denial is persisted or treated as
  authoritative. No automatic request, eager Settings launch, polling, or background observer
  exists.
- Short lock guards state only and is never held across a read. Each access read is independent;
  a failure or missing result affects only that access and becomes `Unknown/DetectionFailed`.
- Explicit `refresh(ids)` starts fresh reads and supersedes older in-flight reads with per-access
  version tokens. A stale result is not published; its caller receives `Unknown/Invalidated` with
  no evidence. `refreshOnResume(ids)` joins an in-flight read for the same access, so duplicate
  lifecycle resumes coalesce.
- Caller cancellation cancels only that caller's wait; provider `CancellationException` propagates
  and publishes nothing. Cancellation is never shown as unsupported or denied.
- `prepareRequest` is pure planning plus a single request slot. Executable plans claim the slot so
  overlapping runtime requests or duplicate Settings launches are refused with
  `REQUEST_ALREADY_IN_FLIGHT`; non-executable plans do not claim it. `completeRequest` releases the
  slot and always re-reads live state; it never trusts an Activity result code as a grant. A
  reliable runtime request denial may be published as `Denied/DeniedByUserRequest` while the
  current fetch says `NotGranted`; the next passive read returns `NotGranted`, because Android does
  not persist that distinction. A failed settings launch or a return from Settings proves nothing
  and only the live re-read decides.
- The request slot is released and live state is re-read after every completion outcome: runtime
  grant or denial, return from Settings, user cancellation (`Cancelled` or `cancelRequest`),
  settings-navigation failure (`Failed`), read failure, and cancellation during the re-read.
  Duplicate or stale completion events for an id that no longer owns the slot only re-read live
  state: they never release another request's slot and never republish denial evidence. Activity
  recreation handling for an in-flight request (calling `cancelRequest` when the host is destroyed
  and relinking the result listener) is deferred until a real feature Activity Result flow exists.

### 5. Request planning and settings navigation

- `PermissionRequestPlanner` is pure Kotlin and checks, in order: already granted or not required
  (`NoRequestRequired`), API level too low, missing required manifest declaration, feature request
  not enabled (`Deferred`), then the matching runtime request or settings destination. It never
  launches anything.
- `AndroidPermissionSettings` builds each destination's public Settings action plus a safe
  app-details fallback, resolves it through `PackageManager`, and opens it only when resolved.
  `ActivityNotFoundException` and `SecurityException` return false. It never builds a direct
  battery-exemption request intent.
- **Settings navigation limits:** Android 11 (API 30) and later ignore the `package:` data URI on
  `ACTION_MANAGE_OVERLAY_PERMISSION` and show the general "Display over other apps" list, so
  package-scoped navigation is not guaranteed. `resolveSettingsIntent` returns a typed
  `ResolvedSettingsIntent` with `isAppDetailsFallback`, so callers can tell the intended
  special-access action apart from the general app-details fallback. An intent resolving does not
  prove that an OEM exposes the expected authorization controls, and a successful launch does not
  imply authorization success. No Settings screen is opened automatically; after a user-initiated
  navigation returns, the manager re-reads actual permission state.
- Production request planning on the current manifest returns `Unavailable` with
  `MANIFEST_DECLARATION_MISSING` for Usage Access, overlay and `POST_NOTIFICATIONS`, and `Deferred`
  for app notifications and battery exemption. No grant action is exposed for an unimplemented
  feature. Activity-bound runtime permission execution stays with a future feature UI and is not
  implemented as an unused screen.
- Android background activity launch restrictions are respected: the manager never starts an
  Activity, and Settings navigation is user-initiated only. No foreground service or foreground
  service permission exists.

### 6. Manifest and privacy

Task 2.4E adds **no** permission and no manifest change. The manifest still declares only
`REQUEST_DELETE_PACKAGES` (plus Android's generated
`com.arvex.gaming.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`). It does not declare
`PACKAGE_USAGE_STATS`, `SYSTEM_ALERT_WINDOW`, `POST_NOTIFICATIONS`,
`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, foreground-service permissions, microphone, camera, storage
or nearby-device permissions. No telemetry, analytics, network request, hardware identifier, usage
history or permission upload is added. No new persistence file or DataStore entry is added.

### 7. Lifecycle refresh

- `MainActivity.onResume` launches `permissionManager.refreshOnResume()` in the Activity's
  `lifecycleScope`. The read runs off the main thread in the application scope, does not block
  startup, launches nothing, and coalesces with onboarding's own resume refresh.
- Onboarding's `PermissionManagerStatusSource` implements its existing `PermissionStatusSource` by
  reading through the shared manager with `refreshOnResume`; `AndroidPermissionStatusSource` is
  deleted. Onboarding keeps its existing screen, conditional optional setup, navigation,
  completion persistence, existing-user handling, offline behavior and accessibility unchanged.
  Mapping preserves its display semantics (for example `NotRequired` for runtime notifications
  below API 33 maps to the existing `Unsupported` onboarding value; unknown reads map to
  `Unavailable`).
- Returning from a settings request calls `completeRequest` and re-reads live state. Onboarding's
  existing `LifecycleResumeEffect` also refreshes on return. No new lifecycle dependency is added
  and no permanent background observer is registered.

### 8. Capability Registry integration

Permission refresh does not invalidate capabilities, clear `DeviceInfo` caches, request
`DeviceInfoSection`s, or trigger EGL initialization. The current permission-free capability catalog
is unaffected; unit tests assert capability detection and `DeviceInfoProvider` are not called by
permission refresh. `CapabilityInvalidationScope.PERMISSION` remains the clean extension point for
a future capability whose detection depends on access state: that future detector adds the scope to
its descriptor and the permission consumer calls `capabilityRegistry.invalidate(ids)` or
`invalidateScope(PERMISSION)` only for those affected ids. Task 2.4F (Shizuku) will follow the same
pattern with `PRIVILEGED_ACCESS`; no speculative dependency is added now.

### 9. Deferred mechanisms

Microphone, camera, Bluetooth/nearby devices, media/storage, file import, MediaProjection,
accessibility services, VPN services, Shizuku, root/Sui and OEM-specific permissions are **not**
implemented and have no speculative permission identifiers. MediaProjection consent is future
session-scoped authorization, not a persistent permission. Shizuku belongs to Task 2.4F.

## Consequences

- Easier: one live, observable permission source for onboarding and future tools; typed request
  plans prevent invalid requests before a manifest declaration or feature exists; permission state
  stays independent from device support and metrics.
- Harder: Android does not reliably distinguish never-requested from previously denied in passive
  reads, and does not expose some restrictions without request evidence; the model represents
  `Denied`/`Restricted` but providers only emit them when evidence exists. Settings screens and
  OEM variations need the resolved-fallback pattern. No automatic permission-change callbacks
  exist; state updates on resume, explicit refresh or request completion.
- New features that need a permission must first implement the consuming feature, decide whether
  to declare the manifest permission, set `requestEnabled`, and add the in-context UI flow. They
  must not assume exemption or a runtime grant guarantees feature availability.

## Verification (final, 2026-12-19, Nothing A069 / Android 17 / API 37)

Command:
`./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:lintDebug :app:assembleDebug --console=plain`
(exit 0).

- **Unit tests:** **413 tests, 0 failures, 0 errors, 0 skipped** (`:app:testDebugUnitTest`, result
  XML; up from 408 in the implementation pass, +5 focused tests for stale/duplicate completions,
  request-slot release paths, lifecycle re-reads and onboarding adapter re-reads). Earlier fresh
  execution ran the unit tests after the final source edit; the final combined command showed
  `testDebugUnitTest` as `UP-TO-DATE`.
- **Connected tests:** **237 tests, 0 failures, 0 errors, 0 skipped** on Nothing A069 (Android 17 /
  API 37; result XML). The final combined run executed `connectedDebugAndroidTest` fresh. A
  targeted rerun of `PermissionManagerAndroidTest` also passed and logged device state.
- **Lint:** 0 errors, **20 warnings** (existing warning set; `lintDebug` executed fresh).
- **Debug build:** `:app:assembleDebug` success (up-to-date in the final combined command after
  the APK was built by the earlier fresh test run). No manifest permission or Gradle dependency
  changed.
- **Git integrity:** `git diff --check` exit 0; `git fsck --full` exit 0 with only pre-existing
  dangling objects and no missing or broken objects.
- **Device states observed in the app process (API 37):**
  - `USAGE_ACCESS`: `NotGranted` / `NotGrantedBySystem` (AppOps default, no manifest permission)
  - `DRAW_OVER_OTHER_APPS`: `NotGranted` / `NotGrantedBySystem`
  - `POST_NOTIFICATIONS`: `NotGranted` / `NotGrantedBySystem` (API 37 runtime check)
  - `APP_NOTIFICATIONS`: `NotGranted` / `AppNotificationsDisabled`
  - `BATTERY_OPTIMIZATION_EXEMPTION`: `NotGranted` / `NotGrantedBySystem`
  - Onboarding rows: `USAGE_ACCESS NotGranted`, `DRAW_OVER_OTHER_APPS NotGranted`,
    `NOTIFICATIONS NotGranted`
  - Manifest permissions: `com.arvex.gaming.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`,
    `android.permission.REQUEST_DELETE_PACKAGES`
  - Request plans: `USAGE_ACCESS`, `DRAW_OVER_OTHER_APPS`, `POST_NOTIFICATIONS` ->
    `Unavailable(MANIFEST_DECLARATION_MISSING)`; `APP_NOTIFICATIONS`,
    `BATTERY_OPTIMIZATION_EXEMPTION` -> `Deferred(FEATURE_NOT_IMPLEMENTED)`
  - All four Settings destinations resolved to their intended actions
    (`isAppDetailsFallback = false`) on this device.
- **Manual launch check:** installed the debug APK, launched `MainActivity`, and confirmed it was
  the top resumed activity. `dumpsys activity services com.arvex.gaming` listed no services. The
  launch log showed no permission dialog or Settings screen opened by ARVEX. Onboarding, Home and
  Game Space behavior was covered by the connected Compose/instrumented suite, not re-viewed by
  hand.

### Performance measurements (Nothing A069, API 37, debug build)

Elapsed monotonic time (`System.nanoTime()`) from a temporary device-side probe that was removed
before the final regression. These are elapsed-time measurements, not CPU or battery-overhead
measurements.

| Operation | Samples | Median | Range |
| --- | --- | --- | --- |
| Manager construction (probe + provider + planner + manager) | 50 | 27 µs (0.027 ms) | 24–112 µs |
| First full status refresh (fresh manager, all 5 accesses) | 20 | 8.796 ms | 6.791–19.720 ms |
| Targeted refresh (`USAGE_ACCESS`) | 50 | 2.543 ms | 1.685–4.586 ms |
| Concurrent explicit refresh (4 callers, all 5 accesses) | 20 | 7.384 ms | 5.494–31.860 ms |
| Coalesced resume refresh (4 overlapping callers, all 5 accesses) | 20 | 5.006 ms | 3.428–9.830 ms |

Construction performed **0** permission reads and left the initial Unknown/NotYetChecked snapshot
intact. The coalesced resume probe gated reads until all four callers joined and asserted exactly
5 provider reads (one per access) on every sample. No permanent benchmarking infrastructure was
added.

## Remaining limitations and unverified items

- API 29–32 physical verification was **not** performed; those API branches are covered by
  unit-level probe tests only. Device verification is single-device (Nothing A069, API 37).
- Non-Nothing OEM behavior was **not** verified. Android 11+ overlay navigation and OEM settings
  rewrites are handled with a distinguishable app-details fallback and documented, but only the
  Nothing A069 resolution result was observed.
- Actual permission grant/revocation flows are deferred until corresponding features exist. The
  manifest intentionally declares none of these permissions and there is no production
  permission-request UI. Stress cases (one-time permissions, auto-reset, device-policy
  restriction) are modeled but not physically exercised.
- No privileged-access integration (Shizuku, root/Sui) is implemented; Task 2.4F is not started.
- Activity recreation and result relinking for an in-flight request slot are deferred until a real
  feature uses Activity Result execution; a destroyed host must call `cancelRequest`.
- No permission dialog, Settings screen, overlay, notification channel or foreground service
  starts from manager construction or status refresh by design; this was checked by code review,
  the focused launch check and the read-only path, not by a UI observer for every path.
- EGL initialization was not measured during permission refresh on device; unit tests assert
  capability detection and `DeviceInfoProvider` reads are not invoked.
- External permission changes are reflected on the next resume/refresh; there is no
  permission-change listener for special access mechanisms that lack one.
- Passive reads cannot prove never-requested versus previously denied; `Denied` is only published
  from a reliable runtime request denial result.
