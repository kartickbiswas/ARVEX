---
name: ARVEX Performance Quality
description: Measure and protect ARVEX performance and battery life with real tooling, honest metrics, and quality gates; covers startup, jank, Compose, monitoring, and verification.
---

# ARVEX Performance Quality

## Principle

Measure first, change second, measure again. Never report an improvement without before/after
numbers from a reproducible test on a named device and build variant.

## Quality gates

- Debug build compiles; unit tests pass.
- `lintDebug` has no new errors.
- No main-thread disk/network I/O; no `StrictMode` violations in debug flows you touch.
- No unbounded work in composition; lists use `Lazy*`.
- Foreground services stop when their user-visible purpose ends.
- New dependencies are justified by measurable need, not convenience.

## What to measure

| Area | Tool | Signal |
| --- | --- | --- |
| App startup | Macrobenchmark `StartupTimingMetric` | time to first frame |
| Jank | Macrobenchmark `FrameTimingMetric`, Perfetto | frame duration, missed frames |
| Compose | Layout Inspector recomposition counts, composition tracing | unnecessary recompositions |
| Memory | Android Studio Memory Profiler, `dumpsys meminfo` | leaks, growth |
| Battery | Battery Historian, `dumpsys batterystats` | wake locks, background work |
| APK size | `apkanalyzer`, build output | unexpected growth |

Add Macrobenchmark only with approval and a free, maintained setup; it requires a benchmark
module and a device/emulator. Do not add it silently during unrelated work.

## Performance Center honesty

- Show only values actually read from documented APIs on the current device.
- Label the source and the sampling time; values are snapshots, not guarantees.
- If temperature, FPS, or clock speed is unavailable, show "Not available on this device" and
  explain why. Never substitute a plausible-looking number.
- Do not claim that ARVEX changes CPU/GPU clocks or clears other apps' memory. Those actions are
  outside ordinary app permissions.
- Modes such as "Balanced" may adjust ARVEX's own behavior (sampling rate, animation, overlay
  refresh), not system-wide clocks. Say exactly what a mode changes.

## Optimization order

1. Remove unnecessary work (recomposition, allocations, polling).
2. Make remaining work cheaper (caching, batching, `derivedStateOf`).
3. Move work off the main thread.
4. Only then consider a new library or architecture change.

## Profiling workflow

1. Record a baseline on a release-like build with a fixed scenario.
2. Change one variable.
3. Re-run the same scenario at least three times; report median and range.
4. Keep the change only if the improvement is outside noise.
5. Document the result in the task response, not as a marketing claim.
