# ARVEX — Open-Source References

**Status:** Reference list. Only “In use” items are present in the project. Candidates are not
installed and require owner approval before being added. Exact versions for candidates are
unresolved until dependency alignment.
**Last updated:** 2026-12-11

## In use (verified)

| Tool / library | Purpose | License |
| --- | --- | --- |
| Kotlin | Language | Apache-2.0 |
| Jetpack Compose (BOM 2026.02.01) | UI toolkit | Apache-2.0 |
| Material 3 (`androidx.compose.material3`) | Design system | Apache-2.0 |
| AndroidX Core KTX | Kotlin extensions | Apache-2.0 |
| AndroidX Activity Compose | Compose activity integration | Apache-2.0 |
| AndroidX Lifecycle Runtime KTX | Lifecycle support | Apache-2.0 |
| JUnit 4 | Unit testing | EPL-1.0 |
| AndroidX Test / Espresso | Instrumented testing | Apache-2.0 |
| Gradle 9.6.0 | Build system | Apache-2.0 |
| Android Gradle Plugin 9.5.3 | Android build | Apache-2.0 |

The project does **not** currently include navigation, lifecycle-compose/viewmodel-compose,
DataStore, Room, networking, serialization, benchmarking, or screenshot testing.

## Official documentation (free)

- Android Developers — https://developer.android.com
- Compose — https://developer.android.com/develop/ui/compose
- Material 3 — https://m3.material.io
- Android architecture guidance — https://developer.android.com/topic/architecture
- App quality / performance — https://developer.android.com/topic/performance
- Package visibility — https://developer.android.com/training/package-visibility
- Overlays — https://developer.android.com/reference/android/Manifest.permission#SYSTEM_ALERT_WINDOW
- MediaProjection — https://developer.android.com/media/grow/media-projection
- Foreground services — https://developer.android.com/develop/background-work/services/fgs
- Battery/Doze — https://developer.android.com/training/monitoring-device-state/doze-standby
- Kotlin — https://kotlinlang.org/docs/home.html
- Gradle — https://docs.gradle.org

## Candidate libraries (not added; free/open source)

| Candidate | Purpose | License | Notes |
| --- | --- | --- | --- |
| Navigation Compose or current official navigation API | In-app navigation | Apache-2.0 | Direction approved; exact library/version must be verified |
| Lifecycle Runtime Compose | `collectAsStateWithLifecycle` | Apache-2.0 | Required for approved state model; version pending |
| Lifecycle ViewModel Compose | `viewModel()` integration | Apache-2.0 | Required with navigation; version pending |
| Window size class artifact | Adaptive navigation breakpoints | Apache-2.0 | Verify current official artifact/version |
| DataStore | Preferences/settings | Apache-2.0 | Approved initial persistence mechanism |
| Room | Structured local database | Apache-2.0 | Only when game-library schema justifies it |
| Coil | Image loading (artwork) | Apache-2.0 | Verify Compose integration and caching before Game Space |
| kotlinx.serialization | JSON serialization | Apache-2.0 | Only if remote/local JSON is needed |
| Hilt | Dependency injection | Apache-2.0 | Not approved; manual `AppContainer` first |
| KSP | Annotation processing | Apache-2.0 | Only if a processor is adopted |
| Macrobenchmark | Startup/jank measurement | Apache-2.0 | Requires benchmark module and device; deferred tooling |
| Roborazzi | Screenshot testing | Apache-2.0 | Optional; requires verification |
| Detekt | Static analysis | Apache-2.0 | Optional quality gate |
| ktlint | Formatting | Apache-2.0 | Optional; avoid conflicting formatters |

## Dependency alignment (pending)

The owner approved the architecture direction, not specific library versions. Before any candidate
is added:

1. Verify the exact artifact and version against Kotlin 2.2.10, Compose BOM 2026.02.01, AGP 9.5.3,
   and the current Gradle configuration.
2. Check that the library is actively maintained, free, and appropriately licensed.
3. Check transitive dependencies, configuration-cache compatibility, and APK size impact.
4. Add only the minimum required artifacts in a dedicated dependency-alignment change.
5. Run `assembleDebug`, `testDebugUnitTest`, and `lintDebug` after each addition.
6. Record the decision in `Docs/decisions/` if it is architecturally significant.

Do not upgrade unrelated libraries in the same change.

## Verify before adding

1. Check the current release, maintenance activity, and license.
2. Check Compose/Kotlin/AGP compatibility with the verified toolchain.
3. Check transitive dependencies and APK size impact.
4. Add only with owner approval; record the decision in `Docs/decisions/`.
5. Never add a dependency that requires a paid subscription for core functionality.

## Asset and legal caution

- Do not bundle proprietary emulator cores, BIOS files, ROMs, Steam SDK/runtime, Linux runtime, or
  game assets without a clear license.
- Game artwork shown in the UI must come from the user's installed apps, a licensed source, or
  the user's own library. Do not ship copyrighted cover art.
- Brand assets in `Icons/` are project assets; confirm ownership before public distribution.
- Prefer Apache-2.0/MIT/BSD dependencies; avoid copyleft licenses that conflict with the planned
  distribution model unless reviewed.
