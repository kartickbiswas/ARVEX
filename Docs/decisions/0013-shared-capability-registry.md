# ADR 0013 — Shared capability registry

- Status: Accepted (Task 2.4D and 2.4D.1 complete, 2026-12-19)
- Date: 2026-12-17 (refined 2026-12-18, accepted 2026-12-19)
- Deciders: ARVEX owner

## Context

Tasks 2.4A–2.4C.1 produced the `DeviceInfoProvider` foundation and established that advanced
metrics (CPU/GPU utilization, temperatures, FPS, privileged diagnostics) are unavailable or
deferred. ARVEX needs one shared, observable source that says whether a defined capability is
supported, unsupported or unknown, so future Portal, Tools, Performance Center and availability
work does not re-detect hardware ad hoc or conflate support, permission, privileged access, feature
readiness and live metric availability.

## Decision

- Add pure Kotlin domain contracts in `core/domain/capability/`: `CapabilityId` (strongly typed
  catalog identifier), `CapabilityDescriptor` + `CapabilityCatalog` (definition, source, minimum
  API level, cache policy, invalidation scopes, OEM limitation), `CapabilityStatus` + typed
  `CapabilityReason` + monotonic `CapabilityEvidence`, `CapabilitySnapshot`, `CapabilityDetector`
  and `CapabilityRegistry`. Reuse the existing `CapabilitySupport` and `DeviceInfo` models.
- Permission/access state is not part of these contracts. `CapabilitySupport.PermissionRequired`,
  `CapabilityReason.AccessRequired` and `CapabilityAccessRequirement` were removed; the future
  Permission Manager owns grant state and support stays independent of it.
- Implement `DefaultCapabilityRegistry` in `core/data/capability/`: application-scoped, lazy,
  observable through `StateFlow<CapabilitySnapshot>`, in-memory only. No startup scan, no
  background polling, no persistence, no permanent listeners.
- Implement `AndroidCapabilityDetector` in `core/data/capability/`: reuse the single
  `DeviceInfoProvider` instance and existing performance mapping helpers (`batteryReading`,
  `thermalReading`) through a small `StandardCapabilityProbe` (battery, thermal status, input device
  enumeration). No new permissions, hidden APIs, shell commands, privileged files or network.
- Support states use existing `CapabilitySupport`: `Available` = supported, `Unsupported` = reliably
  unsupported, `Unknown` = not checked / insufficient evidence / missing service / transient
  failure / invalidated. Unsupported states always carry a defensible reason.
- Detection groups related ids into one detector call. `DeviceInfoProvider` keeps one hardware-fact
  owner and adds `DeviceInfoSection` scoped reads: the detector requests only the sections it needs,
  so non-graphics detection never requests GRAPHICS and never initializes EGL. The provider caches
  per section; display facts and the logical processor count are read fresh.
- Cache policies: `STATIC` capabilities cache evidence in memory until invalidated or refreshed;
  `DYNAMIC` capabilities re-detect on every request (display facts, input enumeration,
  `LOGICAL_PROCESSORS`, `BATTERY_TEMPERATURE_READING`). `LOGICAL_PROCESSORS` is not fixed because
  hotplug/cpuset can change it. `BATTERY_INFORMATION` and `THERMAL_STATUS_API` cache platform
  support only, not current measurements. Missing battery temperature or an unexpected current
  thermal status maps to Unknown/InsufficientEvidence, never Unsupported. Unknown results are never
  cached, so retry works.
- Concurrency: short in-memory lock only around state, shared detection coroutine per batch in the
  application scope, per-capability version tokens reject stale results after invalidation or a
  newer refresh. A stale result is not published or cached and its caller receives
  Unknown/Invalidated with no evidence; the next request retries once. Cancellation propagates and
  is never published as Unsupported.
- Invalidation is explicit and targeted: `invalidate(ids)` immediately publishes
  Unknown/NotYetChecked and drops cache; the detector forwards only the affected
  `DeviceInfoSection`s, so invalidating a sensor or memory capability does not clear the expensive
  graphics/EGL cache. `invalidateScope(scope)` is the extension point for future permission,
  privileged-access, connected-hardware, display, and OEM triggers. No future manager or listener is
  implemented.
- Wire `capabilityRegistry` into `AppContainer`, reusing `deviceInfo` and `applicationScope`. No
  feature consumes it yet.

## Consequences

- Easier: one honest, observable capability source with typed reasons and cache behavior; future
  permission/Shizuku/OEM managers can call `invalidate` or add detectors without changing callers.
- Harder: invalidation is coarse at section level. Invalidating a capability clears its whole
  `DeviceInfoSection` in `DeviceInfoProvider`; fine-grained per-field invalidation is not provided.
  `DeviceInfoProvider` stays the single owner of hardware facts; the registry stores support
  evidence only, never live metrics.
- The registry currently implements 24 capabilities with verified standard detection only. Deferred
  capabilities (CPU/GPU utilization and frequency, CPU/GPU temperature aggregation, game FPS,
  per-app battery, privileged diagnostics, advanced modes, resolution/refresh modification, OEM
  gaming services, Shizuku operations) are not present and cannot appear as supported.
- Physical-device verification ran on Nothing A069 (API 37) on 2026-12-19 (Task 2.4D.1).
  `ARVEX_CAPABILITY` logged all 24 states: 23 Available/SupportedByEvidence and
  `AMBIENT_TEMPERATURE_SENSOR` Unsupported/NotSupportedByDevice. EGL invocation counts measured
  non-graphics=0, first graphics=1, cached graphics=1. Final suites: 364 unit tests pass; 231
  connected tests pass with 0 failures; lint 0 errors and 20 warnings; debug assembly passes. See
  `Docs/superpowers/specs/2026-12-18-task-2.4d1-capability-registry-finalization.md`.

## Alternatives considered

- A registry-only cache that also stores device facts: rejected, because it would duplicate
  `DeviceInfoProvider` and its EGL/static-fact ownership.
- Eagerly scanning all capabilities at startup: rejected, because it slows startup and can trigger
  EGL initialization before any feature needs it.
- One universal status type merging support, permission, privileged access and metric availability:
  rejected, because those are independent concepts (section 6 of the Task 2.4D brief).
- Storing capability state in DataStore/Room: rejected; device support evidence is derived from the
  current environment and must be re-evaluated when invalidated, not persisted across changes.

## Remaining compatibility limitations and verification limits

- **API 29/30 physical verification:** not run. No API 29/30 device or emulator is available on
  this machine.
- **Non-Adreno GPU verification:** not run. Only Adreno (Qualcomm) hardware was tested.
- **Non-Nothing OEM verification:** not run. Only Nothing A069 (Android 17 / API 37) was tested.
- **No privileged metrics implemented:** CPU/GPU utilization and frequency, CPU/GPU temperature
  aggregation, game FPS, per-app battery and privileged diagnostics stay absent from the catalog.
- **No automatic capability invalidation listeners yet:** permission, Shizuku, OEM compatibility,
  display configuration and connected-hardware managers must call `invalidate` or
  `invalidateScope` when they exist.
- Deterministic regression-test correction: `AppContainerGameLibraryTest` now checks
  `PackageManager` before asserting a known commercial game appears in the library, matching the
  existing `AndroidInstalledGameDiscoveryTest` pattern. Installed, non-hidden known games are
  still strictly asserted.
