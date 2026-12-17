# ADR 0012 — Standard device information provider

- Status: Accepted (implementation complete for Task 2.4C, 2026-12-17)
- Date: 2026-12-17
- Deciders: ARVEX owner

## Context

ARVEX needs a shared, honest source of static device information for Portal, Tools, Performance
Center, and the availability system. Task 2.4A/2.4B research established that many advanced metrics
are unavailable to ordinary apps and must be reported as unavailable rather than estimated. Before
adding Shizuku or the full capability registry, ARVEX needs a standard-access foundation that
reads only public Android APIs and reports per-field availability.

## Decision

- Introduce `DeviceInfo` (pure Kotlin, immutable) and `DeviceInfoProvider` in
  `core/domain/capability/`.
- Implement `AndroidDeviceInfoProvider` in `core/data/capability/` using only standard public
  Android APIs (`Build`, `PackageManager`, `ActivityManager`, `SensorManager`, `DisplayManager`,
  `StatFs`, `Runtime`, EGL).
- GPU identification uses an isolated offscreen EGL context querying `GL_VENDOR`, `GL_RENDERER`,
  and `GL_VERSION`, with cleanup in all paths. No native Vulkan code and no external GPU library.
- In-memory caching with a mutex; no DataStore for hardware info; no background polling.
- `CapabilitySupport` is kept as a separate concept from `MetricReading` and `DeviceInfo`.
- Wired into `AppContainer` as `deviceInfo: DeviceInfoProvider`.
- No Shizuku dependency, no new permissions, no manifest changes, no capability registry beyond
  what DeviceInfo needs.

## Consequences

- Easier: Portal, Tools, and Performance Center can consume one shared device-info source.
- Harder: GPU identification depends on EGL initialization succeeding; failures are reported as
  unavailable. Device-info cache invalidation is manual (caller invokes `invalidate()`).
- Application-level values on Nothing A069 (API 37) match the previously recorded ADB-shell
  values (manufacturer Nothing, model A069, SoC QTI/SM7635, Adreno 810, Vulkan 4206592, 8 logical
  processors, 1224×2720 at up to 120 Hz, ambient temperature sensor absent).

## Alternatives considered

- Reusing `AndroidDevicePerformanceRepository` for static info: rejected, because that repository
  is live, foreground-only monitoring, and mixing static identity into it would duplicate
  responsibilities.
- Adding Shizuku now: rejected, because standard access is sufficient for static device info and
  Shizuku remains optional and deferred to Task 2.4F.

## Refinement (Task 2.4C.1, 2026-12-17)

- Static facts (identity, SoC, ABI, GPU info via EGL, total RAM/storage, hardware features, sensor
  availability) are cached in memory behind a mutex; dynamic facts (active refresh rate, supported
  display modes, available logical processors) are read fresh on every call.
- Invalidation during collection does not publish stale results; transient READ_FAILED results are
  not cached so the next call retries.
- Cancellation propagates; CancellationException is rethrown in all catch blocks.
- EGL cleanup hardened: ensureActive checks, rethrow cancellation, cleanup in finally.
- Performance: cold collection median ~11 ms (samples 80/11/8 ms), cached retrieval 0 ms (5 samples)
  on Nothing A069 (API 37). EGL init dominates the first cold read.

## Final verification (Task 2.4C finalization, 2026-12-17)

- Full unit suite: 302 tests, 0 failures, 0 skipped.
- Full instrumented suite: 222 tests, 0 failures, 0 skipped on Nothing A069 (API 37).
- AndroidDeviceInfoProviderTest: 12 tests, 0 failures, 0 skipped.
- Lint: 0 errors, 1 pre-existing warning.
- assembleDebug: success. git diff --check: exit 0.
- API 29/30 physical verification: not performed (no device/emulator). Fallback rests on API guards.
- Non-Adreno GPU compatibility: not verified (only Adreno 810 tested).
- Invalidation during collection: the in-flight result is still returned; the cache is not published, so the next call recomputes. This is by design.

## Outstanding verification requirements

- Build compatibility and behavior on API 29/30 devices (not tested here; only API 37 device).
- Thermal headroom HAL quality on non-Nothing OEMs.
- Game FPS remains an experimental future capability.