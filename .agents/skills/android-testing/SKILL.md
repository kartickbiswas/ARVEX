---
name: Android Testing
description: Test ARVEX with unit, Compose UI, and instrumented tests using test-driven development and honest verification.
---

# Android Testing

## Workflow

1. Write or update a failing test that describes the behavior.
2. Implement the smallest change that makes it pass.
3. Refactor with tests green.
4. Run the full relevant test task and report real output.

Do not add tests that assert implementation details, and do not delete tests to make a build pass.

## Test layers

- **Unit (`src/test`)**: pure Kotlin, ViewModels, mappers, repositories with fakes, business
  rules. Use `kotlinx-coroutines-test` with `runTest` and a `TestDispatcher`.
- **Compose UI (`src/androidTest`)**: semantics-based assertions via
  `createComposeRule`/`createAndroidComposeRule`. Query by role, text, or test tag — not by
  pixel coordinates.
- **Instrumented integration**: permissions, intents, content providers, package visibility.
  Keep them small and deterministic.
- **Screenshot tests**: only with an approved, verified library. Do not introduce one silently.

## Conventions

- Name tests after behavior: `home_shows_only_icons_for_installed_games`.
- Use fakes over mocks for repositories and platform gateways; keep fakes in `testing/`.
- Control time and dispatchers; no `Thread.sleep`.
- Reset global state between tests. Instrumented tests must not depend on device locale or
  preinstalled third-party apps.
- Tag flaky or environment-dependent tests and fix or remove them — never leave hidden flakes.

## Commands

```bash
export JAVA_HOME="$HOME/.jdks/temurin-25"
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest   # requires a running device/emulator
```

On Windows, use `gradlew.bat` with the same task names.

If no device is available, say so and report instrumented tests as not run.
