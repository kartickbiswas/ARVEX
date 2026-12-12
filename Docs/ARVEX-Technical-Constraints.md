# ARVEX — Technical Constraints

**Status:** Approved constraints. These are platform facts, not preferences.
**Last updated:** 2026-12-11

ARVEX is an ordinary Android application. The following limits apply and must be reflected in
product copy, UI states, and engineering plans. Do not promise capabilities the platform does not
grant.

## 1. Other applications' data and caches

- An app cannot silently clear another app's cache, data, or private storage.
- `PackageManager` exposes limited app metadata; clearing another app's cache requires root,
  device-owner, or privileged system access, which ARVEX must not require.
- Allowed alternatives: link to the system app-info/settings screen; clear **ARVEX's own** cache;
  show storage usage where the platform exposes it.

## 2. CPU/GPU clocks and voltages

- Ordinary apps cannot set CPU/GPU frequencies, governors, or voltages.
- Reading frequency is device/kernel dependent and may be restricted.
- “Performance modes” may only change ARVEX's own behavior (sampling rate, overlay refresh,
  animation, worker scheduling). The UI must say so.

## 3. Temperature, thermal status, and FPS

- CPU/GPU temperature is not a public Android API. Some devices expose thermal status via
  `PowerManager` (`getCurrentThermalStatus`, API 29+), which is a coarse status, not a
  temperature in °C.
- Battery temperature is commonly available via `BatteryManager`; label it as battery
  temperature, not CPU/GPU temperature.
- FPS of other apps is not exposed. ARVEX can measure its own frame timing (e.g., `FrameMetrics`
  / benchmark APIs) and, where permitted, system-wide frame stats in debug contexts only.
- Availability is per metric. One available metric does not imply another is available.
- Unavailable metrics must display “Not available on this device” with a reason, never a
  fabricated value.

## 4. Floating overlays

- Drawing over other apps requires `SYSTEM_ALERT_WINDOW` and an explicit user grant via
  `Settings.ACTION_MANAGE_OVERLAY_PERMISSION`.
- The permission can be revoked at any time; the app must detect this and stop the overlay.
- A floating overlay is optional. The Gaming Bar's in-app panel must work without this permission.
- Overlays must not imitate system UI, capture input maliciously, or obstruct critical controls.
- Some OEMs add additional restrictions; handle failure gracefully.
- Overlay input handling can conflict with games; allow the user to disable the overlay.

## 5. Screen capture

- `MediaProjection` requires per-session user consent through the system dialog.
- Capture must run in a foreground service with `FOREGROUND_SERVICE`, the appropriate type
  permission (for example `FOREGROUND_SERVICE_MEDIA_PROJECTION`), and a visible notification
  (Android 14+ enforces foreground service types).
- The user must be able to stop capture at any time; consent cannot be silently reused.
- Do not capture content beyond what the user consented to, and do not upload captures without
  explicit action.
- Secure/DRM surfaces (`FLAG_SECURE`) may appear blank or block capture. Explain this; do not
  claim universal capture.
- Audio recording requires `RECORD_AUDIO` and separate consent; it is deferred in V1.

## 6. Installed-app discovery

- Android 11+ package visibility restricts `queryIntentActivities`/`getInstalledApplications`.
- Declare a narrow `<queries>` element for launcher apps, specific packages, or intent filters.
- The `QUERY_ALL_PACKAGES` permission is policy-restricted and must not be added without a
  documented, approved reason.
- Empty or partial results are valid states; explain them in the UI.
- ARVEX cannot guarantee a complete list of installed games.

## 7. Controllers and input

- Android can detect input devices (`InputManager`, `MotionEvent`/`KeyEvent`) and many controllers
  work out of the box in games.
- Universal button remapping is not guaranteed: games read raw input, and Android does not provide
  a system-wide remapper for ordinary apps.
- ARVEX may offer mapping for its own UI and supported integrations, not for arbitrary games.
- Overlay input handling can conflict with games; test carefully and allow disabling.

## 8. Linux and PC gaming

- Running Linux/desktop environments or PC games depends on device hardware, kernel support,
  vendor drivers, and third-party software.
- Steam/PC streaming depends on a compatible installed client and network; ARVEX cannot guarantee
  latency or availability.
- ARVEX does not bundle a Linux runtime, Steam SDK/runtime, emulator cores, BIOS files, ROMs, or
  PC infrastructure. It may detect and launch supported user-installed apps/environments.
- Detect and label supported configurations; do not present these as universal features.

## 9. Background execution and battery

- Background work is limited by Doze, App Standby, and OEM battery managers.
- ARVEX is foreground-first. Performance Center samples while its screen is visible; background
  monitoring is not enabled by default.
- Continuous monitoring requires a foreground service with a user-visible notification, or must
  stop when the app is not visible.
- Android 14+ enforces foreground-service types. Declare a defensible type and permission; do not
  invent a type that does not match the behavior.
- Do not use `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` as a convenience; it is policy-sensitive.

## 10. Storage, permissions, and policy

- Use scoped storage/MediaStore/SAF; broad storage permissions are restricted.
- Every dangerous permission needs a user-facing rationale and a denial path.
- `POST_NOTIFICATIONS` is a runtime permission on API 33+; capture and any future foreground
  service need a visible notification path.
- Accessibility and device-admin APIs are high-risk and must not be used for convenience.
- Play Store policies restrict overlay, package query, foreground service, and billing usage.
  Review policy before implementation.

## 11. Performance claims

- Benchmarks vary by device, thermal state, and background load.
- Never present a single sample as a guarantee. Show sample time and source.
- Do not claim that ARVEX “boosts” or “cools” the device. It can inform, configure its own
  behavior, and link to system settings.
- Do not show a simulated graph, gauge, or waveform. Any graph plots real samples with real axes
  and labels.

## 12. Recently Played and usage access

- ARVEX can reliably track only launches it initiates.
- System-wide usage requires `PACKAGE_USAGE_STATS` special access, which the user grants in system
  settings. It is not a normal runtime permission.
- Usage Access is policy-sensitive and privacy-sensitive. It is **not approved** for the initial
  implementation.
- Without Usage Access, Recently Played may be empty or incomplete; explain this honestly.

## 13. Store commerce

- The Store's approved initial scope is catalog browsing, product categories, verifiable offer
  information, and a local wishlist.
- Checkout, orders/transaction history, gift-card redemption or sales, in-game top-ups, game
  purchases, DLC/expansions, and subscriptions are deferred.
- Selling digital goods for other games generally intersects with Google Play Billing policy and
  requires publisher/partner agreements. None of that is verified.
- Do not represent an item as purchasable without a verified purchase route.
- Do not fabricate prices, discounts, availability, urgency, or order history.
- Do not store payment data.

## 14. Gaming Bar scope

- The in-app gaming panel is the baseline and does not require overlay permission.
- A floating overlay is optional and requires explicit `SYSTEM_ALERT_WINDOW` authorization.
- Screen capture requires per-session `MediaProjection` consent and a compliant foreground
  service.
- Audio recording is deferred.
- No persistent background operation by default. If a future version adds one, it needs explicit
  user action, a visible notification, a defensible foreground-service type, and policy review.
