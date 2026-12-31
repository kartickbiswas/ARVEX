<div align="center">

# ARVEX

**Beyond Games**

<!-- Official ARVEX logo placeholder: add the cleared official logo here after publication rights are confirmed. -->

**A professional, local-first Android gaming ecosystem.**

[![Android](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![API](https://img.shields.io/badge/API-29%2B-2F80ED)](https://developer.android.com/studio/releases/platforms)
[![License](https://img.shields.io/badge/License-All%20Rights%20Reserved-667085)](LICENSE)
[![Status](https://img.shields.io/badge/Status-Early%20Development-C81E2E)](#verification)

Game management, device capability insights, and gaming utilities in one focused,
native Android experience.

[Features](#core-features) · [Quick Start](#quick-start) · [Architecture](#architecture)
· [Verification](#verification) · [Documentation](#documentation) · [Security](#security)

</div>

---

## Why ARVEX

ARVEX is built around one principle: **gaming features should be useful, honest, and
capability-aware**.

It combines a personal game library, adaptive Home experience, local launch history,
device capability infrastructure, and permission-aware feature foundations in a native
Android application. Implemented functionality is kept distinct from the planned ecosystem
so the repository does not present prototypes or suspended work as completed features.

## Core Features

| Area | Status | Capabilities |
| --- | --- | --- |
| **Home** | Implemented | Featured content, recently launched games, installed games, performance overview, and suggestions |
| **Game Space** | Implemented | Discovery, favorites, search, filtering, sorting, launch, hide, app information, and uninstall |
| **Onboarding** | Implemented | Adaptive first-run flow with capability and permission state |
| **Game activity** | Implemented | Local launch history for ARVEX-initiated launches |
| **Performance Center** | Planned | Foreground-first device information and supported system metrics |
| **Game Bar** | Planned | In-app gaming utilities, optional overlays, and consent-based capture |
| **ARVEX Portal** | Planned | Capability-aware Steam, Epic Games, PC, emulator, cloud, and platform integrations |
| **Store** | Planned | Catalog browsing, categories, verifiable offers, and a local wishlist |
| **ARVEX Studio** | Deferred | Recording, content creation, and live-streaming workflows |
| **ARVEX Connect** | Deferred | Larger-display and compatible device experiences |
| **Gaming input** | Planned | Controller, keyboard, mouse, and peripheral discovery |
| **Modular experience** | Planned | Feature availability based on real device capability |

## Technology

```text
Kotlin 2.2.10
Jetpack Compose
Material 3
Android SDK 37
Gradle 9.6.0
Android Gradle Plugin 9.5.3
Navigation Compose 2.9.8
Lifecycle 2.9.4
DataStore Preferences 1.3.0
Room 2.8.5
Kotlin Coroutines 1.9.0
JUnit 4
AndroidX Test and Espresso
```

## Requirements

| Tool | Requirement |
| --- | --- |
| JDK | 25 |
| Android SDK | API 37 |
| Android Gradle Plugin | 9.5.3 |
| Kotlin | 2.2.10 |
| Minimum device | Android 10 / API 29 |
| Build system | Gradle wrapper included |

## Quick Start

### 1. Clone and open

```bash
git clone https://github.com/kartickbiswas/ARVEX.git
cd ARVEX/Android
```

Open `ARVEX/Android` in Android Studio and configure a JDK 25 installation and Android SDK 37.

### 2. Configure local paths

Set environment variables without committing machine-specific paths:

```bash
export JAVA_HOME="/path/to/jdk-25"
export ANDROID_HOME="/path/to/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"
```

On Windows, set equivalent values and use `gradlew.bat`.

### 3. Build

Run commands from `Android/`:

```bash
./gradlew :app:assembleDebug
```

The generated debug APK is written under `Android/app/build/outputs/apk/debug/`.
Signing material and signed release configuration are not included.

## Verification

```bash
# JVM unit tests
./gradlew :app:testDebugUnitTest

# Android test Kotlin compilation
./gradlew :app:compileDebugAndroidTestKotlin

# Android lint
./gradlew :app:lintDebug

# Debug assembly
./gradlew :app:assembleDebug
```

The latest recorded independent V1 verification evidence is:

- 39 JVM test classes.
- 413 passing JVM tests.
- Zero JVM failures, errors, or skipped tests.
- AndroidTest Kotlin compilation passed.
- Debug lint: zero errors and 21 warnings.
- Release lint: zero errors and 21 warnings.
- Debug and unsigned release assembly passed.

These are inherited verification results, not a new run from repository preparation.
Instrumentation execution was separate from AndroidTest compilation. Final physical-device
verification of the independent V1 baseline remains pending.

## Project Structure

```text
Android/
├── app/src/main/java/com/arvex/gaming/
│   ├── app/                 Application, dependency container, shell
│   ├── core/                Shared design, domain and data infrastructure
│   ├── feature/             Home, Game Space and other feature packages
│   └── navigation/          Adaptive navigation and destination graph
├── app/src/main/res/        Android resources and themes
├── app/src/test/            JVM unit tests
├── app/src/androidTest/     Instrumented Compose and platform tests
└── gradle/                  Dependency catalog and Gradle configuration

Docs/
├── decisions/               Architecture decision records
├── ARVEX-Architecture.md
├── ARVEX-Design-System.md
├── ARVEX-Feature-Specifications.md
└── ARVEX-Development-Roadmap.md
```

## Architecture

```mermaid
flowchart TD
    UI[Compose UI] --> VM[ViewModels and UI state]
    VM --> DOMAIN[Pure Kotlin domain contracts]
    DOMAIN --> DATA[Repositories and platform adapters]
    DATA --> LOCAL[DataStore and Room]
    DATA --> PLATFORM[Android framework APIs]
```

ARVEX is one Gradle application module organized by feature packages. UI stays separate from
domain and data responsibilities, repositories isolate Android platform behavior, and
capability-aware infrastructure determines what a device can support.

Core components remain independent from the planned privileged and suspended implementation.
Shared capability and permission infrastructure avoids duplicating platform checks across features.

## Engineering principles

- **Privacy-conscious:** local-first data and narrow package visibility.
- **Capability-aware:** unavailable device features are reported honestly.
- **Technically honest:** no fabricated telemetry, FPS, temperature, or performance gains.
- **Security-first:** permissions, overlays, capture, and privileged access remain explicit.
- **Accessible:** semantic labels, large-text support, and adaptive layouts.
- **Modular:** features evolve only when device capability and product scope justify it.
- **Platform-respecting:** Android sandbox limits are documented instead of bypassed.

## Documentation

| Guide | Description |
| --- | --- |
| [Product overview](Docs/ARVEX-Product-Overview.md) | Product identity, navigation, and product boundaries |
| [Architecture](Docs/ARVEX-Architecture.md) | Implemented structure and package responsibilities |
| [Design system](Docs/ARVEX-Design-System.md) | Dark gaming UI, tokens, and accessibility direction |
| [Feature specifications](Docs/ARVEX-Feature-Specifications.md) | Implemented and planned feature behavior |
| [Development roadmap](Docs/ARVEX-Development-Roadmap.md) | Capability-ordered development plan |
| [Device compatibility](Docs/ARVEX-Device-Compatibility.md) | Android capability and compatibility rules |
| [Architecture decisions](Docs/decisions/README.md) | Accepted and historical architecture decisions |
| [Third-party notices](THIRD_PARTY_NOTICES.md) | Dependency, skill, trademark, and asset notices |

## Security

Report suspected vulnerabilities through [SECURITY.md](SECURITY.md). GitHub private vulnerability
reporting is the intended mechanism after it is enabled for the public repository.
Do not publish secrets, credentials, private paths, or exploit details in public issues.

## Developer

**Kartick Biswas**
Independent developer and creator of ARVEX.

## Roadmap

The roadmap advances in capability order:

1. Complete independent V1 verification.
2. Implement the foreground-first Performance Center.
3. Implement the in-app Game Bar and supported overlay behavior.
4. Add real feature availability and peripheral support.
5. Add capability-aware Portal integrations.
6. Expand Store browsing without introducing unverified commerce.
7. Evaluate Connect and Studio only when platform requirements are approved.

There are no arbitrary release dates or invented completion percentages.

## License

Copyright © 2026 Kartick Biswas. All rights reserved.

Original ARVEX source code, project documentation, branding, and project-specific artwork are
covered by [LICENSE](LICENSE). Public source visibility does not make ARVEX open source.

Third-party dependencies and bundled development resources retain their respective licenses.
See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
