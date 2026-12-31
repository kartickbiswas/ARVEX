---
name: Security Review
description: Review ARVEX Android security and privacy: permissions, exported components, overlays, screen capture, package visibility, storage, and secrets.
---

# Security Review

## Permissions

- Request the minimum permission at the moment it is needed, with a clear rationale.
- Dangerous permissions need a manifest comment and a graceful denial path.
- Prefer `READ_MEDIA_IMAGES`/Photo Picker and SAF over broad storage.
- Never request `QUERY_ALL_PACKAGES` unless the product genuinely needs it and the store policy
  allows it. Prefer a declared `<queries>` list.
- Do not request accessibility or device-admin permissions for convenience features; both are
  high-risk and policy-sensitive.

## Components and intents

- Every exported activity/service/receiver must justify why other apps can reach it.
- Validate all intent data, extras, and deep links. Do not trust caller-supplied URIs or paths.
- Use explicit intents for internal navigation. Avoid implicit intents that can be hijacked.
- Set `android:permission` on exported services/receivers that must be protected.
- Do not enable `android:debuggable`, `usesCleartextTraffic`, or backup of sensitive data.

## Special capabilities

- **Overlay (Gaming Bar):** requires `SYSTEM_ALERT_WINDOW` and explicit user grant via
  `Settings.ACTION_MANAGE_OVERLAY_PERMISSION`. Handle revocation at any time.
- **Screen capture:** requires `MediaProjection` consent per session and a foreground service
  with `mediaProjection` type. Never capture silently; show an ongoing notification and a stop
  control. Do not record other apps' content beyond the user's consent.
- **Accessibility service:** only if a feature truly requires it, with disclosure; never use it
  to read unrelated screen content.
- **Device telemetry:** read only documented public APIs. Vendor-specific files/nodes may be
  unavailable, restricted, or removed. Handle failure without escalating privileges.
- **Root/ADB:** never require root for core features. Document any optional ADB-based flow.

## Data and secrets

- No API keys, tokens, keystores, or passwords in source, resources, logs, or docs.
- Store sensitive preferences with `EncryptedSharedPreferences`/`DataStore` + Keystore as
  appropriate. Do not log user data or package lists.
- Use HTTPS with the platform trust store; avoid custom trust managers that disable validation.
- Review new dependencies for license, maintenance, and transitive risk before adding them.

## Verification

- `./gradlew :app:lintDebug` (or `gradlew.bat` on Windows) and review security-related lint findings.
- Check the merged manifest for unexpected permissions and exported components.
- Report unresolved risks rather than silently accepting them.
