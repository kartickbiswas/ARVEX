# ADR 0006 — Foreground-First Performance Center and Gaming Bar

- **Status:** Accepted
- **Date:** 2026-12-11
- **Deciders:** ARVEX project owner

## Context

Performance Center and Gaming Bar are mandatory V1 modules, but they depend on device telemetry,
overlay permission, screen capture, and foreground services. The Phase 1 review found that these
areas were under-architected and that some metrics/capabilities are unavailable or policy-sensitive.

## Decision

### Performance Center

1. **Foreground-first behavior.** Metrics are sampled while the relevant ARVEX screen is visible.
   No background monitoring by default.
2. **Verified device metrics only.**
3. **Per-metric availability.** Each metric independently reports available, permission-required,
   unsupported, or temporarily unavailable with a reason.
4. **No fabricated CPU/GPU temperatures or FPS.** Thermal status is not presented as a temperature.
5. **No misleading device-boost claims.** Modes may change ARVEX's own behavior only.
6. **No background monitoring by default.** Future background monitoring requires explicit user
   action, a defensible foreground-service type, a visible notification, and policy review.

### Gaming Bar

1. **In-app gaming panel works without special overlay permission.** The panel is available inside
   ARVEX without drawing over other apps.
2. **Floating overlay is optional** and requires explicit user authorization for
   `SYSTEM_ALERT_WINDOW`.
3. **Handle permission revocation and device incompatibility** without crashing.
4. **Screen capture requires user consent** and appropriate foreground-service behavior, including a
   visible notification and a stop action.
5. **Audio recording is deferred.**
6. **No persistent background operation by default.** The bar does not run continuously in the
   background without an explicit user action and visible service state.

## Consequences

- Performance Center can ship honestly within platform limits.
- Users may see fewer metrics than marketing-style competitors claim; this is intentional.
- Gaming Bar remains useful in-app even when overlay permission is denied.
- Capture and overlay features may be unavailable on some devices, with clear explanations.
- Background features are not promised in V1.

## Alternatives considered

- **Always-on background monitoring:** rejected; battery/policy/reliability risk.
- **Fabricated or estimated metrics:** rejected.
- **Overlay required for Gaming Bar:** rejected; the in-app panel must work without it.
- **Audio recording in V1:** deferred.
- **Persistent overlay service:** rejected by default; requires explicit user action and visible
  state if ever added.

## Outstanding verification requirements

- Determine which metrics are actually readable on target devices.
- Confirm the correct foreground-service type and Play policy for any future background work.
- Verify overlay behavior and input conflicts across devices.
- Verify MediaProjection consent, notification, and stop behavior on supported API levels.
- Define the Gaming Bar in-app panel scope and actions.
