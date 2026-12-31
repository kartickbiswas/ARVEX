# ARVEX

**Beyond Games**

ARVEX is an Android-first gaming ecosystem designed to bring game management, device monitoring,
and gaming utilities into one focused experience.

The project is native Android, built with Kotlin and Jetpack Compose, and uses a single Gradle
application module with package-by-feature organization.

## Product status

| Area | Status | Public summary |
| --- | --- | --- |
| Home | Implemented | Adaptive dashboard, featured catalog, recently launched games, installed games, performance overview, and suggested-game cards |
| Game Space | Implemented | Installed-game discovery, favorites, search, filtering, sorting, launch, hide, app information, and system uninstall |
| Onboarding | Implemented | Adaptive onboarding and permission-status preparation |
| Game activity | Implemented | Local launch history for ARVEX-initiated launches |
| Performance Center | Planned | Foreground-first device information and supported metrics |
| Gaming Bar | Planned | In-app gaming utilities and optional overlay behavior |
| Portal | Planned | Launch support for supported installed platforms and external gaming environments |
| Store | Planned | Catalog, categories, verifiable offers, and a local wishlist |
| Studio | Deferred | Gaming recording and editing workflows |
| Connect | Planned | Supported PC and companion-device experiences |
| Gaming input | Planned | Controller, keyboard, mouse, and other supported input experiences |

"Implemented" describes code that has been implemented and tested. It does not claim that every
module or device behavior has passed final device verification.

## Product principles

- Dark-only Material 3 interface with restrained ARVEX branding.
- One `:app` Gradle module with manual dependency injection through `AppContainer`.
- Lifecycle-aware Compose state and pure Kotlin domain contracts.
- Local-first persistence with DataStore and Room where structured data is justified.
- Honest capability reporting; unsupported CPU, GPU, FPS, temperature, and boost claims are not
  presented as implemented features.
- Recently Played tracks launches initiated by ARVEX only. System-wide usage tracking is not
  approved for the current scope.
- No advertisements, sponsored placement, affiliate purchases, or fake telemetry.

## Architecture

- Kotlin and Jetpack Compose
- Material 3
- Package-by-feature organization
- Manual dependency injection
- StateFlow and lifecycle-aware collection
- DataStore preferences
- Room for local game activity history
- PackageManager-based installed-game discovery
- Window-size-class adaptive navigation

The project is not a multi-module Gradle build. See
[Architecture](Docs/ARVEX-Architecture.md) for the implemented structure and staged modularization
rules.

## Development and verification

The independent V1 baseline previously recorded:

- 39 JVM test classes
- 413 passing JVM tests
- Zero JVM failures, errors, or skipped tests
- AndroidTest Kotlin compilation passed
- Debug lint: zero errors and 21 warnings
- Release lint: zero errors and 21 warnings
- Debug assembly passed
- Unsigned release assembly passed

These are inherited verification results, not a new verification run for this repository
preparation. Android instrumentation execution is separate from AndroidTest Kotlin compilation.
Physical-device verification of the finalized independent baseline remains pending.

## Build

Requirements:

- JDK 25
- Android SDK 37
- Android Gradle Plugin 9.5.3
- Kotlin 2.2.10
- Gradle 9.6.0 through the included wrapper
- Minimum Android API 29

Set `JAVA_HOME` and `ANDROID_HOME` to the local JDK and Android SDK installations, then run
commands from `Android/`:

```bash
export JAVA_HOME="/path/to/jdk-25"
export ANDROID_HOME="/path/to/android-sdk"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

./gradlew :app:testDebugUnitTest
./gradlew :app:compileDebugAndroidTestKotlin
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

On Windows, use `gradlew.bat` with the same task names.

Signed release builds require an owner-managed signing configuration. Signing material is not
included in this repository.

## Documentation

- [Product overview](Docs/ARVEX-Product-Overview.md)
- [Feature specifications](Docs/ARVEX-Feature-Specifications.md)
- [Architecture](Docs/ARVEX-Architecture.md)
- [Design system](Docs/ARVEX-Design-System.md)
- [Development roadmap](Docs/ARVEX-Development-Roadmap.md)
- [Device compatibility](Docs/ARVEX-Device-Compatibility.md)
- [Technical constraints](Docs/ARVEX-Technical-Constraints.md)
- [Third-party notices](THIRD_PARTY_NOTICES.md)
- [Security policy](SECURITY.md)
- [License](LICENSE)
- [Architecture decisions](Docs/decisions/README.md)

## Licensing

The original ARVEX source and project material are all rights reserved unless an applicable
third-party license or explicit written permission says otherwise. The repository is not described
as open source.

Third-party dependencies and bundled development resources remain subject to their applicable
licenses. See [Third-party notices](THIRD_PARTY_NOTICES.md).
