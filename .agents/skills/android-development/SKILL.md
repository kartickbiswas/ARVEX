---
name: Android Development
description: Build, run, and extend the ARVEX Android app safely; covers the verified Gradle/SDK toolchain, manifest and permission rules, lifecycle, and Android version differences.
---

# Android Development

## Environment (verified)

- Run Gradle from `Android/`, never from the repository root.
- `JAVA_HOME` must point to a JDK 25 installation (on Linux, the user-local Temurin 25)
  when the machine's `java` is not on `PATH`.
- Gradle wrapper 9.6.0, AGP 9.5.3, Kotlin 2.2.10, Compose BOM 2026.02.01.
- `compileSdk`/`targetSdk` 37, `minSdk` 29, namespace `com.arvex.gaming`.

```bash
export JAVA_HOME="$HOME/.jdks/temurin-25"
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

On Windows, use `gradlew.bat` with the same task names.

Prefer `assembleDebug` for compile verification and `lintDebug` before declaring a task done.
Do not bump AGP, Kotlin, Gradle, or SDK versions as part of an unrelated change.

## Project rules

- Keep the existing package and application ID (`com.arvex.gaming`) unless explicitly approved.
- Declare permissions only when the feature actively uses them. Add a short comment in the
  manifest or the PR description explaining why each dangerous permission is required.
- Prefer scoped storage, MediaStore, and Storage Access Framework over broad storage access.
- Keep `android:exported` explicit on every component with an intent filter. Export only
  components that must be reached by other apps, and validate all incoming intents.
- Use `ContextCompat`/`ActivityResultContracts` rather than deprecated permission APIs.
- Do not perform disk or network I/O on the main thread. Use `Dispatchers.IO` in repositories,
  not in composables.
- Handle process death and configuration changes: keep transient UI state in `ViewModel` or
  `rememberSaveable`, never in a singleton.

## Version and device differences

- Always code against `minSdk` 29; gate newer APIs with `Build.VERSION.SDK_INT` checks.
- Use resource qualifiers (`values-night`, `values-land`, `values-sw600dp`) instead of
  runtime branching for layout differences.
- Feature-detect hardware/vendor capabilities at runtime and degrade gracefully. Never assume
  a sensor, overlay permission, or vendor API exists.
- Respect package visibility: query only packages you declared in `<queries>` or that the
  system exposes. Handle empty and partial results honestly.

## Verification checklist

1. `:app:assembleDebug` succeeds.
2. `:app:testDebugUnitTest` passes (add tests when behavior changed).
3. No new lint errors; warnings are explained.
4. Manifest changes are intentional and minimal.
5. Report the actual command output, including any skipped or failed step.
