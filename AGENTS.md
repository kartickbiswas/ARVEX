# ARVEX — Agent Entry Point

Canonical project rules live in [`.pi/APPEND_SYSTEM.md`](.pi/APPEND_SYSTEM.md) and are
loaded through `opencode.json`. Read them before starting work.

## Repository layout

| Path | Purpose |
| --- | --- |
| `Android/` | Existing Android Studio project (Kotlin, Jetpack Compose, Material 3) |
| `Docs/` | Product, architecture, design, compatibility, and decision documentation |
| `Icons/` | Brand and product artwork |
| `UI Reference Images/` | Approved UI reference images |
| `.agents/skills/` | Shared project skills (auto-discovered) |
| `.pi/APPEND_SYSTEM.md` | Canonical project instructions |

## Engineering workflow

Use [`Docs/ARVEX-Engineering-Workflow.md`](Docs/ARVEX-Engineering-Workflow.md) for contextual
skill activation, MCP trust boundaries, lifecycle gates, and the evidence standard. Load a skill
by its exact directory ID under `.agents/skills/` when the task matches its trigger.

## Verified environment

- Android Studio JBR: OpenJDK 25.0.4.1
- Gradle wrapper: 9.6.0 (daemon toolchain: Java 25)
- Android Gradle Plugin: 9.5.3
- Kotlin: 2.2.10, Compose BOM 2026.02.01
- Application ID / namespace: `com.arvex.gaming`
- `compileSdk` 37, `targetSdk` 37, `minSdk` 29
- Android SDK: `C:\Users\MrKartick\AppData\Local\Android\Sdk`
  (platforms `android-36`, `android-37.0`; build-tools `36.0.0`; platform-tools `37.0.1`;
  `cmdline-tools/latest` `1.1.17123800`)
- Runtime check: ARVEX debug APK launched on a physical Nothing A069, Android 17 / API 37,
  1224×2720 at 480 dpi (cold start 990 ms; no fatal logcat entries)
- Emulator: no AVD; the Android Emulator hypervisor driver is not installed, so emulator
  verification is unavailable on this machine

## Build commands

Run from `Android/` with `JAVA_HOME` pointing at Android Studio's JBR:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

Do not change application code to make a build pass during environment setup.

## Guardrails

- Do not move or recreate the Android Studio project.
- Do not add paid services or unvetted dependencies.
- Do not commit, reset, force-push, or discard user changes.
- Never fabricate telemetry or verification results.
