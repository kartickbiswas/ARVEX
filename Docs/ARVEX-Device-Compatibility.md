# ARVEX — Device Compatibility

**Status:** SDK baseline verified. Compatibility tiers are proposed; capability entries combine
verified platform limits with items still requiring real-device validation.
**Last updated:** 2026-12-11

## SDK baseline (verified)

- `minSdk` 29 (Android 10)
- `targetSdk` 37
- `compileSdk` 37
- Java bytecode target 11; Gradle daemon toolchain Java 25

Changing any SDK level requires owner approval and a compatibility review.

## Compatibility tiers (proposed)

| Tier | Definition | Expectation |
| --- | --- | --- |
| Tier 1 | API 33+ mainstream phones (Pixel/Samsung/etc.) | Full feature set within platform limits |
| Tier 2 | API 29–32 devices | Core features; newer APIs gated |
| Tier 3 | Low-RAM (<4 GB) or unusual vendor ROMs | Degraded sampling/overlay; clear messaging |
| Unsupported | Below API 29 | Not installable |

Testing should include at least one device per tier plus an emulator at `minSdk`.

## Capability matrix

| Feature | Availability | Fallback / rule |
| --- | --- | --- |
| App launch | All supported devices | Show error if intent fails |
| Installed app list | Limited by package visibility | Explain partial/empty results |
| Game classification | `CATEGORY_GAME` plus launcher/user overrides | Never claim the library is complete |
| Recently Played (initial) | ARVEX-initiated launches only | Explain that external launches are not tracked |
| Recently Played (future) | `PACKAGE_USAGE_STATS` special access | Unresolved; requires user grant and policy review |
| Memory info | Generally available | Use `ActivityManager`/`MemoryInfo` |
| Battery level/charging | Generally available | `BatteryManager` |
| Battery temperature | Often available | Label source; unavailable otherwise |
| CPU usage | May be readable on some devices | Verify per device; do not assume `/proc` access |
| CPU/GPU temperature | Device/vendor dependent | Often unavailable; never fake |
| Thermal status | `PowerManager.getCurrentThermalStatus` on API 29+ | A coarse status, not °C |
| CPU/GPU clock control | Not available to ordinary apps | Do not offer |
| FPS of other apps | Not available | Only own-app metrics or debug tooling |
| Overlay | Requires `SYSTEM_ALERT_WINDOW` | Optional; permission flow; handle revocation |
| In-app Gaming Bar | Available without overlay permission | Baseline behavior |
| Screen capture | Requires `MediaProjection` consent | Foreground service + notification + stop action |
| Audio recording | Requires `RECORD_AUDIO` and consent | Deferred |
| Screenshot (own UI) | Available | Standard view capture |
| Controllers | Detectable input devices | Mapping support varies |
| Refresh rate | Queried per display | May be variable/adaptive |
| PC streaming | Depends on installed client + network | Detect and explain |
| Linux/desktop | Hardware/vendor dependent | Treat as unsupported by default |
| Store checkout/orders | No verified provider or purchase route | Catalog + local wishlist only |

## Foreground-first behavior

- Performance Center samples while the relevant screen is visible. Background monitoring is off by
  default.
- Gaming Bar's in-app panel works without overlay permission. A floating bar is optional.
- Capture runs only with fresh `MediaProjection` consent and a visible foreground-service
  notification.
- Any future background monitoring requires explicit user action, a defensible foreground-service
  type, a visible notification, and policy review.
- Doze, App Standby, and OEM battery managers can still delay or stop work; explain failures.

## Recently Played

- Initial implementation records launches initiated from ARVEX only.
- ARVEX cannot see games launched outside the app without Usage Access.
- Usage Access (`PACKAGE_USAGE_STATS`) is a special access, not a normal runtime permission. It is
  unresolved and must not be requested until the owner approves the privacy/policy trade-off.
- Empty Recently Played is a valid state; explain how games appear.

## Detection rules

- API: `Build.VERSION.SDK_INT`.
- Hardware: `PackageManager.hasSystemFeature`, sensor/input enumeration, `Display` APIs.
- Permissions: `ContextCompat.checkSelfPermission`; re-check on resume.
- Package visibility: declare narrow `<queries>`; treat absence as valid.
- Vendor quirks: test on device; never key behavior on `Build.MANUFACTURER` string unless
  documented and necessary, and always have a generic fallback.

## UI behavior

- Show device model and Android version alongside telemetry.
- Use the consistent per-metric capability state: Available / Permission required / Unsupported /
  Temporarily unavailable, each with a short reason.
- Provide a “Learn more” or settings deep link where the user can act.
- Never gray out a control without explanation.
- Never substitute a simulated value for an unavailable metric.

## Known limitations

See `ARVEX-Technical-Constraints.md` for the authoritative list. Compatibility documentation must
not imply that ARVEX can exceed Android's sandbox.
