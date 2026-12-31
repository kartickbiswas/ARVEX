# ARVEX — Linux Migration and Development Handoff

- Date: 2026-12-23
- Scope: environment recovery and project handoff only. No features were added. No commit or push was made. Task 2.4F.3 is not marked complete.
- Environment classification: **Ready with physical-device testing pending**
- **Historical note (2026-12-27):** This record describes the 2026-12-23 Freebuff/OpenCode setup.
  OpenCode 2.6.7 is now the primary development agent, `AGENTS.md` is the canonical instruction
  source, and MCP status/tooling have been re-verified. See the current
  [OpenCode migration and environment specification](2026-12-27-opencode-migration-and-development-environment.md)
  and the [final environment refinement specification](2026-12-27-opencode-final-environment-refinement.md)
  for the current baseline. The build/test/MCP facts below are preserved as the historical record.
  Task 2.4F.4C.1 (Executor Security and Lifecycle Refinement) is implemented, regression-verified
  and awaiting owner review (2026-12-28); see the
  [Task 2.4F.4C.1 specification](2026-12-28-task-2.4f4c1-executor-security-lifecycle-refinement.md).
  Task 2.4F.4D (UserService and Typed IPC) has not been started and must wait for owner review.

## 1. Linux environment summary

| Item | Value |
| --- | --- |
| Distribution | Zorin OS 18.2 (Ubuntu 24.04 noble base; `ID=zorin`, `ID_LIKE=ubuntu debian`) |
| Kernel | 7.0.0-44-generic |
| Architecture | x86_64 |
| CPU | Intel Core i5-3570 @ 3.40 GHz, 4 logical processors |
| RAM | 7.6 GiB total, about 5.5 GiB available |
| Storage | 219 GiB root file system, about 160 GiB free |
| Shell | `/bin/bash` |
| Package manager | `apt` (`/usr/bin/apt`), Ubuntu noble repositories |
| Internet | Available (`dl.google.com`, `repo1.maven.org`, `api.foojay.io` reachable) |
| Project root | `/mnt/D84E68114E67E6AA/ARVEX` |
| Android Gradle project | `/mnt/D84E68114E67E6AA/ARVEX/Android` |

No system-wide package was installed. No `sudo` command was run. No system configuration was changed.

## 2. Project location

- Repository root: `/mnt/D84E68114E67E6AA/ARVEX`
- Gradle project: `/mnt/D84E68114E67E6AA/ARVEX/Android`
- Application module: `Android/app`
- Machine-specific SDK path file: `Android/local.properties` contains `sdk.dir=/home/kartick/Android/Sdk`. This file is ignored by `Android/.gitignore` and must not be committed.

## 3. Git integrity and current branch

- `git fsck --full`: no corruption. Only dangling blobs, trees and one dangling commit were reported (normal for a migrated repository).
- Branch: `master` (active).
- Latest commit: `501b035 feat(permission): implement shared permission manager`.
- Recent history: `501b035`, `7209c8c`, `c4999e5`, `203dbf1`, `a7b6c5c`.
- Remotes: none.
- Staged changes: none.
- Worktrees: main worktree at the project root, plus one prunable stale entry for the old Windows path `C:/Users/MrKartick/.deepai-code/worktrees/ARVEX/t3-ec3ccba3` on branch `deepai-code/initial-checkin` (same commit `501b035`). It was not pruned.
- Global Git config addition: `safe.directory` entry for the repository path (repository files are owned by root). This was needed because Git reported "dubious ownership".

## 4. Recovered committed and uncommitted work

All expected uncommitted Task 2.4F work survived the migration.

Committed baseline (in `501b035`): Task 2.4C device information provider, 2.4D capability registry, 2.4E shared permission manager, onboarding, Home, Game Space, Room activity history, DataStore preferences, ADR 0001–0014.

Uncommitted Task 2.4F work present:

- Untracked privileged source in `Android/app/src/main/java/com/arvex/gaming/private privileged data package/`: `private Shizuku provider.kt`, `private Shizuku platform adapter.kt`, `private privileged access manager.kt`, `[private V2 implementation filename omitted]` (contains `AndroidShizukuApiFacade`, `AndroidShizukuPackageDetector`).
- Untracked privileged domain in `Android/app/src/main/java/com/arvex/gaming/private privileged domain package/`: `[private V2 implementation filename omitted]`, `[private V2 implementation filename omitted]`, `private privileged provider.kt`, `[private V2 implementation filename omitted]`.
- Untracked JVM tests in `Android/app/src/test/java/com/arvex/gaming/private privileged data package/` (9 test classes plus 2 fakes; 163 test cases, all passing).
- Untracked instrumentation tests in `Android/app/src/androidTest/java/com/arvex/gaming/private privileged data package/`: `[private V2 implementation filename omitted]` (1 opt-in test), `[private V2 implementation filename omitted]` (5 tests).
- Modified tracked files (real content changes, not line endings): `Android/app/build.gradle.kts` (Shizuku API and provider dependencies), `Android/gradle/libs.versions.toml` (Shizuku 13.1.5), `Android/app/src/main/AndroidManifest.xml` (Shizuku `<queries>` package and protected `ShizukuProvider`), `MainActivity.kt` (resume-only observation start and refresh), `AppContainer.kt` (lazy `privilegedAccessManager`), `ArvexApplication.kt` (`disableAutomaticSuiInitialization()` in `attachBaseContext`), `Docs/ARVEX-Architecture.md`, `Docs/ARVEX-Development-Roadmap.md`, `Docs/ARVEX-Open-Source-References.md`, `Docs/decisions/README.md`.
- Untracked documentation: `Docs/ARVEX-Third-Party-Notices.md` (Shizuku MIT notice), `Docs/decisions/0015-optional-privileged-access-shizuku.md`, and specs `2026-12-19-task-2.4f1-shizuku-research-security-audit.md`, `2026-12-19-task-2.4f2-privileged-access-domain.md`, `2026-12-19-task-2.4f2-1-privileged-access-domain-refinement.md`.
- Preserved user assets: launcher icon redesign (deleted tracked `res/mipmap-anydpi/ic_launcher.xml` and `ic_launcher_round.xml`; new untracked `res/mipmap-anydpi-v26/`, foreground webp files, `values/ic_launcher_background.xml`, `main/ic_launcher-playstore.png`; modified webp mipmaps), `Icons/` reference images, and `UI Reference Images/` (including review folders).
- Remaining tracked modifications after the 2026-12-26 cleanup: 21 genuine modified files (11 text and 10 binary launcher icons) and 2 deleted launcher XML files. The 151 CRLF-only differences were resolved (see section 24).

Source inspection of the privileged code found no migration damage. Type signatures, manifest wiring, lazy container wiring and `attachBaseContext` ordering are correct and compile and test cleanly.

## 5. Missing files, if any

None. Every expected 2.4F.1, 2.4F.2, 2.4F.2.1 and partial 2.4F.3 file exists.

Note: `Docs/superpowers/specs/2026-12-19-task-2.4f3-*` (the final 2.4F.3 implementation report) does not exist yet. It is pending handoff work, not a lost file.

## 6. Java configuration

- No system JDK was installed (`java` and `javac` were missing; `/usr/lib/jvm` was absent).
- Installed user-local JDK: Eclipse Temurin `25.0.3+9-LTS` at `/home/kartick/.jdks/temurin-25`. It was downloaded from the exact Adoptium release URL pinned in `Android/gradle/gradle-daemon-jvm.properties` for Linux x86_64. No `sudo` and no system change was needed.
- `JAVA_HOME` is not set globally. Set it per command session (see section 21). This avoids permanent shell configuration.
- Project compatibility values were not changed: Java source/target 11, Gradle daemon JVM 25.
- Kotlin reports "does not yet support 25 JDK target, falling back to Kotlin JVM_24 JVM target" during compilation. This is an informational warning from the Kotlin plugin on JDK 25; the build passes.

## 7. Android SDK configuration

- Existing SDK found at `/home/kartick/Android/Sdk`; `Android/local.properties` already points to it.
- `ANDROID_HOME` and `ANDROID_SDK_ROOT` are not set globally. Set them per command session.
- Installed SDK components:
  - platform-tools (ADB 1.0.41 / 37.0.3)
  - build-tools `36.0.0`
  - platforms `android-37.0` (compileSdk 37)
  - sources `android-37.0`
  - emulator and system image `android-37.0`
  - license: `android-sdk-license` present in `licenses/`
- Not installed: `cmdline-tools` (`sdkmanager`, `avdmanager`) and `aapt2` on `PATH`. They are not required for wrapper builds. Install them only if a later task needs SDK component management.
- Android Studio is not installed; the command-line wrapper build works without it.

## 8. Gradle configuration

- Gradle Wrapper `9.6.0` (`gradle-9.6.0-bin.zip`, checksum pinned in `gradle-wrapper.properties`). Distribution is already cached in `~/.gradle/wrapper/dists`.
- `gradle/gradle-daemon-jvm.properties`: `toolchainVersion=25` with foojay URLs. `./gradlew --version` showed launcher JVM 25.0.3 and daemon JVM compatible with Java 25.
- `gradle.properties`: `org.gradle.jvmargs=-Xmx2048m -XX:+UseParallelGC -Dfile.encoding=UTF-8`, parallel and tooling parallel enabled, configuration cache enabled, build cache enabled, `android.disallowKotlinSourceSets=false`.
- `settings.gradle.kts`: `google()` (filtered to Android/AndroidX groups) and `mavenCentral()`; foojay resolver plugin 1.0.0.
- Project versions verified against actual files: AGP 9.5.3, Kotlin 2.2.10, KSP 2.2.10-2.0.2, Compose BOM 2026.02.01, Room 2.8.5, coroutines 1.9.0, Shizuku 13.1.5, compileSdk/targetSdk 37, minSdk 29, Java source/target 11.
- Dependency verification metadata (`gradle/verification-metadata.xml`) does not exist in the repository. It was not generated (see section 18).

## 9. Installed development tools

Present before setup: git, python3, curl, wget, unzip, zip, tar, jq, openssl, lsusb, Node.js v26.15.1 with npx (via nvm), Bun (bundled with Freebuff), Android SDK platform-tools.

Added (user-local only): JDK 25 (Temurin) in `/home/kartick/.jdks/temurin-25`.

Still missing (optional, not required for the build): `ripgrep` (`rg`), `fd-find` (`fd`). File and content search works through the coding agent's built-in search tools. Install them with `sudo apt install ripgrep fd-find` only if you approve it.

## 10. Machine-specific configuration changes

- Global Git `safe.directory` entry for `/mnt/D84E68114E67E6AA/ARVEX` (existing change from the start of recovery).
- `opencode.json` (tracked): two `cwd` values changed from `D:\ARVEX` to `/mnt/D84E68114E67E6AA/ARVEX` for the `mobile-mcp` and `playwright` local servers.
- User-local JDK directory created: `/home/kartick/.jdks/temurin-25`.
- No shell profile files were edited. No `~/.bashrc`, `/etc/*` or SDK files were changed.
- `Android/local.properties` was already correct and was not edited.

## 11. Windows-to-Linux compatibility corrections

- `opencode.json` `cwd` paths fixed (section 10).
- Six skill shell scripts that had CRLF line endings and would fail on Linux were converted to LF: `executing-plans/scripts/task-start`, `task-done`; `subagent-driven-development/scripts/review-package`, `sdd-repo`, `sdd-workspace`, `task-brief`. The result matches the Git index exactly, so these files show no diff. No other line endings were changed.
- `Android/gradlew` already had executable permission; `gradlew.bat` remains for Windows.
- No Windows absolute paths exist in project source, Gradle files or tests. Only documentation has old `D:\ARVEX` commands (see section 20).
- No case-sensitivity or symlink problems were found in the build.
- `.idea/` and `Android/.idea/` contain no Windows paths. Root `.idea/` is untracked leftover IDE data.
- Existing Gradle build outputs and caches were compatible; nothing was deleted.

## 12. MCP server availability

See section 24 for the live checks made on 2026-12-26. Configured in `opencode.json` and `.agents/mcp.json` (same servers):

| Server | Type | Status |
| --- | --- | --- |
| context7 | Remote (`https://mcp.context7.com/mcp`) | Configured; not verified in this session |
| deepwiki | Remote (`https://mcp.deepwiki.com/mcp`) | Configured; not verified in this session |
| github | Remote (`https://api.githubcopilot.com/mcp/readonly`, read-only toolsets) | Configured; may require authentication for repository access |
| figma | Remote (`https://mcp.figma.com/mcp`) | Configured; requires authentication for private files |
| mobile-mcp (`@mobilenext/mobile-mcp@1.0.21`) | Local via `npx` | Command available (Node/npx present); `cwd` fixed for Linux; not started in this session |
| playwright (`@playwright/mcp@0.0.87`) | Local via `npx` | Command available; `cwd` fixed for Linux; not required for this Android task |

Notes: the `opencode` command on `PATH` is `opencode-rune 2.6.6`, a different rendering tool, not the coding-agent CLI. MCP server connectivity could not be checked from a command line. The current Freebuff client session provides its own tools and no MCP connection was needed. No MCP server was installed or duplicated.

## 13. Skills available and actually used

Skills present in `.agents/skills/` (30 skills):

- Project-specific: `arvex-android-architecture`, `arvex-design-system`, `arvex-device-compatibility`, `arvex-feature-development`, `arvex-mobile-ux`, `arvex-performance-quality`.
- Android/Kotlin/design: `android-development`, `android-testing`, `accessibility-review`, `kotlin-compose`, `material3-design`.
- Engineering: `code-review`, `security-review`, `systematic-debugging`, `git-workflow`, `documentation`.
- Superpowers workflows: `brainstorming`, `writing-plans`, `executing-plans`, `test-driven-development`, `subagent-driven-development`, `dispatching-parallel-agents`, `requesting-code-review`, `receiving-code-review`, `verification-before-completion`, `using-git-worktrees`, `finishing-a-development-branch`, `writing-skills`.
- Design: `ui-ux-pro-max`, `unslop-anything`.

Skills actually loaded and used in this task: none beyond the Freebuff client's advertised skill list (`brainstorming`, `dispatching-parallel-agents`, `documentation`). This was a read-only environment and handoff task, so no workflow skill was needed. No skill content was modified.

## 14. ADB and device connectivity

- ADB available at `/home/kartick/Android/Sdk/platform-tools/adb` (added to `PATH` per command).
- `adb version`: Android Debug Bridge 1.0.41, version 37.0.3-16887417.
- `adb devices -l`: no devices attached. `lsusb` shows no phone; only normal PC peripherals.
- The Nothing A069 device is not connected. Physical-device testing is pending.
- User is in group `plugdev`. No Android udev rule exists in `/etc/udev/rules.d` (only snap rules). If the phone is not listed after USB debugging is enabled, a standard udev rule (vendor ID for Nothing) will be needed; this requires your approval before it is added.
- ADB key files already exist in `~/.android/`. Wireless debugging was not tested.
- No device serial number is recorded here.

## 15. Build verification results

Run from `/mnt/D84E68114E67E6AA/ARVEX/Android` with `JAVA_HOME` and SDK variables set per command:

| Command | Result |
| --- | --- |
| `./gradlew --version` | Pass — Gradle 9.6.0, launcher JVM 25.0.3, daemon JVM compatible with Java 25 |
| `./gradlew :app:tasks --all` | Pass — tasks listed; `testDebugUnitTest`, `lintDebug`, `assembleDebug`, `connectedDebugAndroidTest` present |
| `./gradlew :app:testDebugUnitTest` | Pass |
| `./gradlew :app:lintDebug` | Pass |
| `./gradlew :app:assembleDebug` | Pass — `app/build/outputs/apk/debug/app-debug.apk` (36,141,311 bytes) |
| `./gradlew :app:compileDebugAndroidTestKotlin` | Pass |
| `./gradlew :app:connectedDebugAndroidTest` | Not run — no physical device connected |

These commands ran together in one build: `BUILD SUCCESSFUL in 3m 58s`. No test was skipped, weakened or deleted.

An earlier successful Gradle run existed in the Gradle daemon logs from 2026-12-22, and build outputs were cached. The run on 2026-12-23 re-executed the test, lint and assembly tasks.

## 16. Exact test and lint counts

Unit tests (`app/build/test-results/testDebugUnitTest/`, 48 result files):

- Tests: **524**
- Failures: **0**
- Errors: **0**
- Skipped: **0**
- Of these, 163 tests are in the privileged-access test classes and all pass.

Lint (`app/build/reports/lint-results-debug.xml`):

- Errors: **0**
- Warnings: **20** (ObsoleteLintCustomCheck 1, RedundantLabel 1, GradleDependency 9, NewerVersionAvailable 3, PluralsCandidate 2, ObsoleteSdkInt 1, UnusedResources 2, IconXmlAndPng 1)

Comparison with baseline (524 tests, 0 failures/errors/skipped, 0 lint errors, 20 lint warnings, debug assembly passed): **identical**.

Instrumentation tests: 5 manifest and wiring tests passed previously on the Windows machine. They were not run here because no device is connected. The new opt-in privileged tests (`PhysicalShizukuOptInTest`, `PrivilegedAccessInstrumentationTest`) compile but were not run. Connected regression suite was not run.

## 17. Current architecture summary

- Single Android application module `:app`, Kotlin, Jetpack Compose, Material 3, dark theme with crimson accents, adaptive portrait and landscape layouts.
- Manual dependency injection through `AppContainer` (`ArvexApplication` creates one container). Pure Kotlin domain contracts, immutable `StateFlow` state, coroutines.
- Persistence: Room (`ArvexActivityDatabase`) for game launch activity; DataStore for user overrides, favorites, onboarding flag.
- Navigation destinations: Home, Game Space, Portal, Store, Tools.
- Existing core systems: installed game discovery and launcher, game icon cache, game library with add/hide and favorites, Room-backed activity history with duplicate-launch guard, standard device information provider, capability registry, shared permission manager, onboarding, bundled suggested/featured catalogs, unprivileged device performance overview.
- Optional privileged access: `PrivilegedAccessManager` and provider-independent snapshot model (installation, connection, compatibility, authorization, identity, eligibility), `private Shizuku provider` over the pinned Shizuku 13.1.5 API, lazy `AppContainer.privilegedAccessManager`, resume-only observation in `MainActivity`, provider `disableAutomaticSuiInitialization()` in `ArvexApplication.attachBaseContext`. No UserService, no AIDL, no root or Sui execution, no privileged operations.
- Approved security policy: Shizuku is optional; works without it; explicit user authorization only; no automatic service start; no background polling; only verified ADB shell (UID 2000, `u:r:shell:s0`) is eligible; root disabled; Sui disabled; unknown or stale identity fails closed; no arbitrary privileged execution.

## 18. Current development position

- Task 2.4F — Optional Privileged Access and Shizuku:
  - 2.4F.1 (research and security audit): complete, uncommitted.
  - 2.4F.2 / 2.4F.2.1 (domain contracts and refinement): complete, uncommitted.
  - 2.4F.3 (Shizuku integration, connection and authorization): **partially complete, awaiting owner review**. Integration, manifest, adapter, container wiring and unit tests exist and pass. Physical grant, denial, revocation and connected-state scenarios remain unverified.
  - 2.4F.4A (research and security design), 2.4F.4B (domain contracts, approved), 2.4F.4C (restricted executor, awaiting owner review) and 2.4F.4C.1 (executor security and lifecycle refinement, implemented/regression-verified, awaiting owner review, 2026-12-28): uncommitted. Production privileged execution remains disabled.
  - Next approved task after owner review of 2.4F.4C.1: **2.4F.4D — UserService and Typed IPC**. Not started. Pending and not started after that: 2.4F.4E (security and physical verification), 2.4F.4F (final regression and documentation), 2.4F.5 (read-only feasibility probes), 2.4F.6 (final integration, verification and local commit), 2.4G (OEM Compatibility Manager), 2.4H (Access Management UI), 2.4I (final Task 2.4 integration).
- Repository position matches the roadmap and ADR 0015/0016 status text. This handoff does not mark 2.4F.3 complete, and no physical privileged mechanism is verified.

## 19. Pending Task 2.4F.3 work

Handoff items only; none were executed during this setup:

- Owner-manual Shizuku scenarios C–I on the Nothing A069 (start Shizuku manually; explicit grant; denial; revocation; process recreation; binder death and reconnection). Scenarios A (Shizuku absent) and B (installed, service stopped) were verified previously on the Windows session.
- Actual UID and SELinux context verification on the device.
- Connected-state performance measurements (first inspection, authorization check, identity read, full live refresh).
- Final Task 2.4F.3 implementation report (`Docs/superpowers/specs/2026-12-19-task-2.4f3-*`), including research document corrections and final Git checks.
- Review of the existing untracked 2.4F docs and notices.
- Task 2.4F.4 and later tasks must not start before owner review.

## 20. Known limitations

- Physical device not connected. ADB, USB debugging authorization, udev rule and all device tests are pending.
- `cmdline-tools` (`sdkmanager`, `avdmanager`) not installed; install only if SDK component management is needed.
- `ripgrep` and `fd-find` not installed; optional.
- No `verification-metadata.xml` exists. Shizuku AAR SHA-256 checksums from the Gradle cache match Maven Central for `api` and `provider` 13.1.5; the merged manifest shows one protected `rikka.shizuku.ShizukuProvider` with authority `com.arvex.gaming.shizuku`, `exported=true`, `multiprocess=false`, permission `android.permission.INTERACT_ACROSS_USERS_FULL`, and the merged `moe.shizuku.manager.permission.API_V23` permission and `moe.shizuku.client.V3_SUPPORT` metadata. Required provider protection is present. Dependency verification metadata should be added deliberately in a later task, not blindly.
- `Docs/ARVEX-Third-Party-Notices.md` contains the Shizuku MIT notice (present, untracked).
- Stale prunable worktree entry for the old Windows path remains in Git metadata. It does not affect builds. `git worktree prune` was not run.
- 151 tracked files still show CRLF-only differences. They are harmless for the build and were not converted (no repository-wide line-ending change).
- Documentation inconsistencies found (not edited in this task):
  - `README.md` still says the app is the Compose template (line 8, 122), says Git is not initialized (line 118), and lists "Android Studio JBR, OpenJDK 25.0.4.1" (line 36).
  - `Docs/ARVEX-Engineering-Workflow.md` lists Windows commands `D:\ARVEX\...` (lines 197, 206, 218), "Android Studio JBR OpenJDK 25.0.4.1" (line 189), "app is the template" (line 191), and "Git repository is not initialized" (line 193).
  - ADR 0015 mentions Gradle dependency verification, but no verification metadata file exists yet.
- The project-specific docs are the source of truth; the imported Windows docs were not rewritten here.
- MCP servers were not live-tested from the command line; the Freebuff client session provides its own tools.

## 21. Recommended Linux development commands

Set the environment per command (no permanent shell changes). From `/mnt/D84E68114E67E6AA/ARVEX/Android`:

```bash
export JAVA_HOME="$HOME/.jdks/temurin-25"
export PATH="$JAVA_HOME/bin:/home/kartick/Android/Sdk/platform-tools:$PATH"
export ANDROID_HOME=/home/kartick/Android/Sdk
export ANDROID_SDK_ROOT=/home/kartick/Android/Sdk

./gradlew --version
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
./gradlew :app:compileDebugAndroidTestKotlin
```

Device workflow (use only with explicit approval for install/test steps):

```bash
adb devices -l
adb install -r /mnt/D84E68114E67E6AA/ARVEX/Android/app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.arvex.gaming/.MainActivity
adb logcat --pid=$(adb shell pidof -s com.arvex.gaming) -v brief
adb exec-out screencap -p > /tmp/arvex-screen.png
./gradlew :app:connectedDebugAndroidTest            # ordinary regression, after device check
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.arvex.gaming.core.data.privileged.PhysicalShizukuOptInTest   # opt-in Shizuku test, only when intended
```

Git safety: review with `git status --short` and `git diff --ignore-cr-at-eol`. Do not commit, push, reset, clean, stash or prune without owner approval. Keep launcher icons, `Icons/`, `UI Reference Images/` and untracked 2.4F docs untouched.

Resuming: open the workspace at `/mnt/D84E68114E67E6AA/ARVEX` in Freebuff Desktop. Project instructions are `AGENTS.md`, `.pi/APPEND_SYSTEM.md` and `.agents/skills/`. `opencode.json` is updated for Linux for the local `mobile-mcp` and `playwright` servers. Do not leave Gradle daemons or `adb` servers running when not needed (`./gradlew --stop`, `adb kill-server`).

## 22. Final Git status

- Branch `master` at `501b035`. No commits, no pushes, no pulls, no resets, no stashes, nothing staged, nothing discarded.
- Before the 2026-12-26 cleanup: 172 modified (21 with content changes, 151 CRLF-only), 2 deleted, 30 untracked entries.
- After the 2026-12-26 cleanup and documentation updates: **25 modified** (11 Task 2.4F/icon text files including `opencode.json`, 10 binary launcher icons, and 4 documentation files `README.md`, `Docs/ARVEX-Engineering-Workflow.md`, `AGENTS.md`, `.pi/APPEND_SYSTEM.md`), **2 deleted** (`res/mipmap-anydpi/ic_launcher.xml`, `ic_launcher_round.xml`, part of the intentional launcher-icon redesign), **30 untracked** entries (Task 2.4F source, tests, docs, icon assets, reference images, `.idea/` files, and this handoff document).
- `git diff --check` reports only CRLF trailing-whitespace warnings in existing genuine modified files that still have CRLF line endings from Windows. It exits 2 for that reason. No new trailing-whitespace issue was introduced into files with LF line endings.
- Files changed in this cleanup: `opencode.json` (two `cwd` values), six skill shell scripts (CRLF to LF, matching the index), 145 line-ending-only files restored to index bytes, and documentation updates in `README.md`, `Docs/ARVEX-Engineering-Workflow.md`, `AGENTS.md`, `.pi/APPEND_SYSTEM.md` and this handoff. Build outputs changed under `Android/app/build/` (ignored by Git). No application source, Gradle dependency, manifest or docs version was modified.
- `git fsck --full`: no corruption.

## 23. Remaining user actions

1. Review this handoff and the existing uncommitted Task 2.4F work.
2. Decide whether to commit the recovered 2.4F work (after 2.4F.3 review). No commit was made.
3. Connect the Nothing A069 with USB debugging. If `adb devices -l` stays empty, approve a standard udev rule for the detected device vendor.
4. Approve any APK install and device test runs. Do not run opt-in Shizuku tests without intent.
5. Complete pending 2.4F.3 physical verification (scenarios C–I; connected measurements) and write the final 2.4F.3 implementation report before starting 2.4F.4.
6. Optional: approve the tool installation commands in section 24 (ripgrep, fd-find, Android `cmdline-tools`).
7. Optional: update Windows-specific commands inside the `android-development`, `android-testing`, `systematic-debugging` and `arvex-feature-development` skills, and prune the stale Windows worktree entry.
8. Decide whether to approve a private Git remote backup workflow (section 24.8).
9. Decide whether to add Gradle dependency verification metadata in a later task.

## 24. Post-review cleanup results (2026-12-26)

This cleanup followed the reviewed Linux migration report. No feature, application source, dependency or ADR was changed.

### 24.1 Line-ending cleanup

- Git config: no `.gitattributes` files, no `core.autocrlf`, `core.eol` or `core.safecrlf`; `core.filemode=false`, `core.ignorecase=true`, `core.symlinks=false`.
- Proof method: for every changed text file, compare `git show :<path>` with the working-tree bytes; treat the file as line-ending-only only when the bytes differ, both sides contain no NUL byte, and the bytes are equal after replacing CRLF with LF.
- Backup made before corrections, outside the repository: `[private external backup directory]/2026-12-26-crlf-cleanup/crlf-only-files-backup.tar.gz`, with `manifest.json` (SHA-256 of working tree and index bytes for each file) and `file-list.txt`.
- Verified line-ending-only files: **145**. Each was rewritten individually with its exact index bytes, keeping its mode. No other file was touched.
- Six skill shell scripts (`executing-plans/scripts/{task-start,task-done}`, `subagent-driven-development/scripts/{review-package,sdd-repo,sdd-workspace,task-brief}`) already matched the index but still appeared modified because their index stat entries had `dev=0` and `ino=0` from Windows. Their stat entries were refreshed with Git after an exact byte comparison. `git diff --cached` is empty.
- Result: **151** tracked files no longer show as modified (145 restored to index bytes plus all 6 stale-stat skill scripts refreshed). Correction made during Task 2.4F.3: the earlier wording said 150 and split the 6 scripts into 5 plus 1; the correct total is 151. Before the documentation edits below, remaining changes were **21 modified** (11 text, 10 binary webp icons), **2 deleted** launcher icon XMLs and **30 untracked** entries. After the four documentation edits, the final count is **25 modified** (the 21 Task 2.4F/icon files plus `README.md`, `Docs/ARVEX-Engineering-Workflow.md`, `AGENTS.md` and `.pi/APPEND_SYSTEM.md`), **2 deleted** and **30 untracked**.
- Genuine modified text files preserved: `Android/app/build.gradle.kts`, `Android/app/src/main/AndroidManifest.xml`, `MainActivity.kt`, `AppContainer.kt`, `ArvexApplication.kt`, `Android/gradle/libs.versions.toml`, `Docs/ARVEX-Architecture.md`, `Docs/ARVEX-Development-Roadmap.md`, `Docs/ARVEX-Open-Source-References.md`, `Docs/decisions/README.md`, `opencode.json`.
- No binary file was modified. No broad checkout, reset, clean, stash, or repository-wide conversion was used. No `.gitattributes` was added.

### 24.2 Installed tooling status

Distribution: Zorin OS 18.2 (Ubuntu noble base), package manager `apt`.

| Tool | Status | Exact installation command (needs owner approval) |
| --- | --- | --- |
| `ripgrep` (`rg`) | Missing; apt candidate 14.1.0-1 | `sudo apt update && sudo apt install -y ripgrep` |
| `fd-find` (`fdfind`) | Missing; apt candidate 9.0.0-1 | `sudo apt update && sudo apt install -y fd-find` then optionally `mkdir -p ~/.local/bin && ln -s "$(command -v fdfind)" ~/.local/bin/fd` |
| Android SDK `cmdline-tools` | Missing (`sdkmanager`, `avdmanager`) | Official Google package: `mkdir -p /tmp/cmdline-tools && curl -fL -o /tmp/cmdline-tools.zip https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip && unzip -q /tmp/cmdline-tools.zip -d /tmp/cmdline-tools && mkdir -p "$HOME/Android/Sdk/cmdline-tools" && rm -rf "$HOME/Android/Sdk/cmdline-tools/latest" && mv /tmp/cmdline-tools/cmdline-tools "$HOME/Android/Sdk/cmdline-tools/latest"` |
| Android USB udev rule | Missing in `/etc/udev/rules.d`; user is in `plugdev` | After connecting the device, read its vendor ID with `lsusb`, then add: `echo 'SUBSYSTEM=="usb", ATTR{idVendor}=="<VENDOR_ID>", TAG+="uaccess"' | sudo tee /etc/udev/rules.d/51-android.rules && sudo udevadm control --reload-rules && sudo udevadm trigger` |

No system package was installed and no `sudo` was run during this cleanup.

### 24.3 MCP verification (2026-12-26)

No MCP server was installed or reconfigured. The current Freebuff session does not expose an MCP client, so each server was checked directly with a harmless read-only request.

| Server | Check result | Authentication |
| --- | --- | --- |
| Context7 | MCP `initialize` over HTTPS returned HTTP 200, server Context7 4.9.20 | None |
| DeepWiki | MCP `initialize` over HTTPS returned HTTP 200, server DeepWiki 4.0.2 | None for public use; optional OAuth token |
| GitHub | Unauthenticated request returned HTTP 401, `Authorization` header required | OAuth/PAT; not stored in the repository; no token present in environment |
| Figma | Unauthenticated request returned HTTP 401, OAuth metadata advertised | OAuth (scope `mcp:connect`) |
| Mobile MCP | `npx -y @mobilenext/mobile-mcp@1.0.21` started and answered MCP `initialize` over stdio | None; no device connected |
| Playwright | `npx -y @playwright/mcp@0.0.87` started and answered MCP `initialize` over stdio | None; Chrome is not installed, so browser launch was not tested |

`/usr/bin/opencode` belongs to the Debian package `opencode` 2.6.6, "OpenCode native desktop client" (maintainer Anomaly). Its `--version` prints `opencode-rune 2.6.6`, and its options are window/snapshot rendering options. It is not the OpenCode terminal coding-agent CLI, so it does not read `opencode.json` or start the configured MCP servers. The agent CLI is not installed. No duplicate agent was installed and no existing configuration was overwritten.

### 24.4 Skills verification

- All 30 skill directories contain a readable `SKILL.md`; the IDs match the directory names.
- The current Freebuff session advertises only 3 of the 30 in its skill catalog (`brainstorming`, `dispatching-parallel-agents`, `documentation`). The other 27 are readable directly by path. This is a host discovery limit, not a missing-skill defect.
- Loaded and read for this cleanup: `arvex-android-architecture`, `arvex-design-system`, `arvex-device-compatibility`, `arvex-feature-development`, `arvex-performance-quality`, `android-development`, `android-testing`, `security-review`, `systematic-debugging`, `verification-before-completion`, `git-workflow`, `documentation`, plus `.agents/skills/README.md`.
- Incompatibility found: `android-development`, `android-testing`, `systematic-debugging`, and `arvex-feature-development` still show Windows-only commands (`C:\Program Files\...`, `gradlew.bat`). The skills work as guidance, but their commands need a Linux/cross-platform update. `git-workflow` still says the repository is not initialized.
- No skill was reinstalled or modified during this cleanup.

### 24.5 Documentation changes

- `README.md`: updated current stage, JDK/SDK rows, Linux build commands, verified baseline numbers, and repository status; added the handoff link.
- `Docs/ARVEX-Engineering-Workflow.md`: updated last-verified date; removed Windows commands and `D:\ARVEX` paths; updated Git, agent, build, MCP, JDK, SDK, device and emulator status; documented the user-local JDK/SDK workflow with `$HOME`-relative paths; noted the `opencode` name conflict.
- `AGENTS.md`: updated verified environment and build commands to the user-local Linux workflow.
- `.pi/APPEND_SYSTEM.md`: build command reference now lists `gradlew` for Linux/macOS and `gradlew.bat` for Windows.
- This handoff: added this section and updated stale counts and links.
- No architecture or ADR document was rewritten.

### 24.6 Physical device

- `adb devices -l` returned an empty list; `lsusb` showed no phone.
- Nothing A069 must be connected with USB debugging enabled. No ADB command was run as root; no debugging setting was changed; Shizuku was not started or authorized.
- After connection: check `lsusb` for the vendor ID, check `adb devices -l` for `device` state, and approve a udev rule only if permissions fail.

### 24.7 Git backup readiness

- `git remote -v` is empty; no remote is configured.
- `.gitignore` ignores `local.properties`, `*.jks`, `*.keystore`, `*.p12`, `*.pem`, `*.key`, `keystore.properties`, `secrets.properties`, `.env*`, build output, `.gradle/`, `.freebuff/`, `.cloud-attachments/` and local IDE state. `Android/local.properties` is ignored.
- No tracked or untracked non-ignored file matched secret or signing patterns; the tracked-file scan found no token or private-key pattern.
- Proposed private backup workflow (requires owner approval): create a private remote repository; add it with `git remote add origin <url>`; keep `origin/master` private; commit only intended files after review; push with `git push -u origin master`. Use an SSH key or credential helper outside the repository, never a token in a file. Review `git status --ignored` and `git diff --cached` before the first push. Do not add `.idea/workspace.xml`, `local.properties` or build output.
- No remote, commit or push was created.

### 24.8 Final verification

- Git baseline: `501b035`, branch `master`, no remotes, nothing staged, no commits or resets. `git fsck --full`: no corruption (only dangling objects).
- Gradle run on 2026-12-26 from `Android/` with `JAVA_HOME` and `ANDROID_HOME` set: `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:compileDebugAndroidTestKotlin` finished `BUILD SUCCESSFUL in 2m 14s` (exit 0).
- Unit tests: **524**, failures **0**, errors **0**, skipped **0** across 48 result files.
- Lint: errors **0**, warnings **21**. The 20 previous warnings are unchanged. One new time-sensitive `AndroidGradlePluginVersion` warning reports that Gradle 9.9.4 is now available. No dependency or wrapper version was changed.
- Debug APK exists at `Android/app/build/outputs/apk/debug/app-debug.apk`.
- AndroidTest compilation passed.
- After noticing that the first test and assembly tasks were up-to-date, a forced rerun with `./gradlew :app:testDebugUnitTest :app:assembleDebug --rerun-tasks` was made: `BUILD SUCCESSFUL in 1m 31s`, 45 of 45 tasks executed, 524 tests, 0 failures/errors/skipped, and debug APK rebuilt.
- `adb devices -l`: no device; ADB server stopped after the check.
- `git diff --check` exits 2 because pre-existing genuine modified text files have CRLF line endings; this is expected and was not changed.
- Environment classification remains: **Ready with physical-device testing pending**.
