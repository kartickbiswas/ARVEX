---
name: ARVEX Device Compatibility
description: Handle ARVEX's broad Android device range honestly: API-level gates, capability detection, vendor differences, and graceful degradation for telemetry, overlays, capture, and controllers.
---

# ARVEX Device Compatibility

## Baseline

- `minSdk` 29 (Android 10), `targetSdk` 37 (verified in `app/build.gradle.kts`).
- Do not raise `minSdk` or lower `targetSdk` without approval and a documented compatibility
  impact.
- Test at least: API 29, a mid-range API 33-34 device, and the current target API.

## Capability-first design

Represent every optional capability as a state, not a boolean assumption:

```kotlin
sealed interface Capability {
    data class Available(val value: T) : Capability
    data object Unsupported : Capability
    data class PermissionRequired(val permission: String) : Capability
    data class Unavailable(val reason: String) : Capability
}
```

UI must render `Unsupported`/`Unavailable` with an explanation, not a zero or a fake value.

## Known variability

| Capability | Reality |
| --- | --- |
| CPU/GPU temperature | Often unavailable; vendor APIs differ; may require privileged access |
| FPS | Not exposed to ordinary apps for other apps; only own-app frame metrics or debug APIs |
| CPU/GPU clocks | Not controllable by ordinary apps; read-only at best, often restricted |
| Clear other apps' cache | Impossible without root/device-owner/privileged access |
| Overlay | Requires `SYSTEM_ALERT_WINDOW` grant; can be revoked anytime |
| Screen capture | Requires per-session `MediaProjection` consent + foreground service |
| Installed apps | Limited by package visibility (`<queries>`, role, or system packages) |
| Controllers | Detectable as input devices; universal remapping is not guaranteed |
| PC streaming / Linux | Depends on hardware, kernel, vendor drivers, and third-party support |

## Implementation rules

- Detect API level with `Build.VERSION.SDK_INT`; detect hardware with
  `PackageManager.hasSystemFeature`, sensor/input-device enumeration, and documented APIs.
- Never parse undocumented vendor files or shell out to `su` for core features. An optional
  ADB-assisted flow must be clearly labeled and never required.
- Request package visibility narrowly in `<queries>`; handle an empty package list as a valid
  state, not an error.
- Do not assume a device has a controller, gyroscope, haptics, or a specific refresh rate.
- Respect battery optimization and Doze; long-running monitoring must use a foreground service
  with a visible notification and a stop action, or stop when backgrounded.
- Test permission revocation while the feature is active and recover without crashing.

## UX requirements

- Show device model and Android version where telemetry is shown, so users can interpret it.
- Provide a "why is this unavailable?" explanation with a link to system settings when relevant.
- Never promise "boost", "cool down", or "clear RAM" outcomes the platform cannot guarantee.
