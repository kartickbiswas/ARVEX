---
name: ARVEX Feature Development
description: End-to-end workflow for implementing an ARVEX feature within approved scope, from inspection and proposal through tests, verification, and documentation.
---

# ARVEX Feature Development

## Before coding

1. Read `AGENTS.md`, the relevant `Docs/` files, and the affected source files.
2. Confirm the feature belongs to an approved destination: Home, Game Space, Portal, Store, or
   Tools — and, for V1, whether it is one of Game Space, Performance Center, or Gaming Bar.
3. Check platform constraints: permissions, API level, package visibility, overlay, capture,
   telemetry availability. Identify what is impossible before designing around it.
4. Write a short proposal: objective, user flow, affected files, data sources, permissions,
   new dependencies (with license and maintenance check), and test plan.
5. Wait for approval on major architectural changes, new modules, new dependencies, or anything
   that changes the navigation model.

## Implementation

- Keep the diff inside the requested scope. Do not refactor unrelated code.
- Follow the layering in `arvex-android-architecture`: UI -> domain -> data.
- Put screen state in a `ViewModel` with an immutable `UiState`; model empty/loading/error/
  unavailable states.
- Use the design tokens and rules from `arvex-design-system`; do not hardcode colors or spacing.
- Add strings to `strings.xml`; do not hardcode user-facing text in composables.
- Handle configuration changes, process death, insets, portrait/landscape, and font scaling.
- Add unit tests for business rules and Compose tests for key interactions.
- No fabricated telemetry, placeholder percentages, or "demo" graphs that look real.

## Verification

```bash
export JAVA_HOME="$HOME/.jdks/temurin-25"
export ANDROID_HOME="$HOME/Android/Sdk"
cd Android
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

On Windows, use `gradlew.bat` with the same task names.

- Report actual results, including failures and warnings.
- If a device is available, run the feature and check logcat; state what was tested on-device
  versus only compiled.
- If no device/emulator is available, say so explicitly.

## Definition of done

- Behavior implemented and scoped as requested.
- Empty/loading/error/unavailable states handled.
- Accessibility: content descriptions, 48 dp targets, font scale, landscape.
- Tests added or a documented reason they cannot be.
- Build, tests, and lint reported honestly.
- Significant decisions recorded in `Docs/decisions/`; relevant docs updated.
- No secrets, no paid services, no unapproved dependencies.

## Stop conditions

Stop and ask before: adding a module, changing the five-destination navigation, adding a
dependency or SDK version, changing `minSdk`/`targetSdk`, enabling a new dangerous permission,
or implementing functionality the platform cannot support.
