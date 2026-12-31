# ARVEX — Development Roadmap

**Status:** Phase 0 documentation and decisions completed. Phase 1 is **in progress**: Stages 1.1,
1.2, 1.4, 1.5, 1.6, 1.7 and 1.8 are complete, and Task 1.8K (game launching and management) is
**complete and approved** (2026-12-13). Task 1.8J is committed as
`feat(gamespace): finalize adaptive library UI and platform registry`; Task 1.8K is committed as
`feat(gamespace): implement native game launching and management`. Task 2.1 (game activity tracking)
is **complete and approved** (2026-12-13). Task 2.2, including refinements
2.2A, 2.2B and 2.2C, is **complete and approved for MVP** (2026-12-15) and is committed as
`feat(home): implement adaptive gaming dashboard and performance overview`.
Verified baseline after Task 1.8K: 175 unit tests passed, 155 instrumented tests passed on Nothing
A069, 0 lint errors, 18 existing lint warnings (the same set as the 1.8J baseline), and a successful
debug build and installation. Task 2.1 checks: 194 unit tests passed, 172 instrumented tests passed
on Nothing A069, 0 lint errors, 18 lint warnings, and a successful debug build and installation.
Final-review corrections: the activity write is cancellation-shielded with a bounded retry, the
summary time only moves forward, and visible recents filter before limiting.

Final closure (2026-12-13): the unsafe application-scope retry was removed (one cancellation-
shielded attempt with the captured dispatch timestamp; no pending write can duplicate a launch or
resurrect cleared history), and `observeVisibleRecent` now pages by keyset cursor so the visible
limit fills even past more than 500 hidden/unavailable rows. Final baseline: 195 unit tests,
173 instrumented tests on Nothing A069, 0 lint errors, 18 existing lint warnings, successful debug
build and physical-device installation and launch. Limitations kept: a successful dispatch does
not prove gameplay; no playtime or session tracking; process termination may prevent one event
from being recorded; activity history is excluded from backup and device transfer; the AGP/KSP
compatibility flag is temporary; verification is single-device; and the intermittent design-system
test failure's exact cause remains unconfirmed (pre-existing, file unchanged, passes alone and in
clean full reruns).
No delivery dates are committed.
**Last updated:** 2026-12-26

Phases are ordered by dependency, not by calendar. A phase may overlap the next only when it does
not create rework. Game Space, Performance Center and Game Bar remain mandatory V1 modules; they
are not cancelled or removed.

## Status vocabulary

| Status | Meaning |
| --- | --- |
| **Implemented** | Code exists, is tested, and is verified on a device. |
| **Under review** | Implemented, verified, and waiting for owner approval. No further work starts. |
| **Approved planned** | Direction accepted; implementation has not started. |
| **Feasibility research** | Depends on technical, licensing or authentication checks that are not done. |
| **Deferred** | Explicitly out of the current scope. |

## Product direction (approved 2026-12-13)

ARVEX is a unified Android-first gaming ecosystem, not only a game launcher.

- **Name:** ARVEX. **Tagline:** Beyond Games.
- **Primary navigation:** Home, Game Space, Portal, Store, Tools.
- **Design:** professional dark language inspired by Steam and Xbox, with restrained crimson
  accents. Existing approved screens keep their design.
- **Built-in base features:** Home, Game Space, native Android launching, game management, game
  activity tracking, Performance Center, Game Bar, feature availability management, Module Manager,
  settings and permission management.
- **Built-in does not mean always enabled.** A permission or background service stays off until the
  user turns it on and the platform allows it.
- **No fake functionality.** Unavailable integrations are labeled, never simulated.

## Phase 0 — Environment, foundation, and decisions (Completed for documentation scope)

- [x] Inspect the existing Android Studio project and toolchain.
- [x] Establish root structure: `Android/`, `Docs/`, `.agents/skills/`, `.pi/`.
- [x] Create permanent project instructions (`AGENTS.md`, `.pi/APPEND_SYSTEM.md`, `opencode.json`).
- [x] Install project skills (general Android + ARVEX-specific).
- [x] Create product, architecture, design, feature, compatibility, and constraint docs.
- [x] Verify a baseline `:app:assembleDebug` build.
- [x] Record accepted decisions:
  - `0001-repository-layout.md`
  - `0002-initial-architecture.md`
  - `0003-dark-design-system.md`
  - `0004-home-information-architecture.md`
  - `0005-store-initial-scope.md`
  - `0006-foreground-first-performance-and-gamingbar.md`
  - `0007-persistence-strategy.md`
  - `0008-navigation-strategy.md`
- [ ] Git repository initialization — **Requires owner action.**
- [ ] Android emulator/AVD setup — **Requires owner action** (no AVD or system image;
  Android Emulator hypervisor driver not installed). Command-line tools are installed.

## Phase 1 — App shell and design system (In progress)

Phase 1 delivers the approved shell, theme, navigation, shared components, and an honest Home
composition with empty states. It does not implement Game Space, Performance Center, or Game Bar
features.

### Stage 1.1 — Approved dependency alignment

**Objective:** Add only the verified dependencies required for Phase 1, with no unrelated upgrades.

**Expected scope (subject to verification; no versions are approved yet):**

- `androidx.lifecycle:lifecycle-runtime-compose` for `collectAsStateWithLifecycle`.
- `androidx.lifecycle:lifecycle-viewmodel-compose` for `viewModel()`.
- The current official Android navigation artifact.
- The current official window-size-class artifact.
- DataStore only if Phase 1 needs persisted settings.

Do not add Room, networking, image loading, Hilt/Koin, benchmarking, or screenshot testing in
this stage.

**Files expected to change:**

- `Android/gradle/libs.versions.toml`
- `Android/app/build.gradle.kts`
- Root Gradle files only if a plugin/version catalog change requires it.

**Dependencies:**

- Owner approval of the dependency list.
- Verification of each artifact/version against Kotlin 2.2.10, Compose BOM 2026.02.01, AGP 9.5.3,
  and the current Gradle configuration.
- A decision record if the change is architecturally significant.

**Acceptance criteria:**

- Only approved dependencies are added.
- No unrelated version upgrades.
- The app builds, unit tests pass, and lint shows no new errors.
- Each addition has a stated purpose and license.
- If a required artifact cannot be verified, stop and report it; do not guess a version.

**Required tests:**

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
cd D:\ARVEX\Android
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

Also inspect the resolved dependency tree for conflicts.

### Stage 1.2 — Theme and system UI

**Objective:** Replace the template theme with the approved dark-only ARVEX theme.

**Files expected to change:**

- `Android/app/src/main/java/com/arvex/gaming/ui/theme/Color.kt`
- `Android/app/src/main/java/com/arvex/gaming/ui/theme/Type.kt`
- `Android/app/src/main/java/com/arvex/gaming/ui/theme/Theme.kt`
- `Android/app/src/main/res/values/themes.xml`
- `Android/app/src/main/res/values/colors.xml`
- `Android/app/src/main/res/values/strings.xml` only if new string resources are required.
- `MainActivity` only for edge-to-edge/system-bar setup.

**Dependencies:**

- Stage 1.1.
- Approved design tokens and the provisional brand value.
- Dark-only decision (`ADR 0003`).

**Acceptance criteria:**

- Dark-only theme; no light-theme fallback.
- Dynamic color disabled.
- Semantic tokens mapped to Material 3 `ColorScheme` roles.
- Provisional crimson and accessible text accent documented; normal text meets 4.5:1.
- Full Material 3 type scale applied; system font used.
- XML window theme is dark and avoids a white launch flash.
- Status/navigation bars use appropriate icon appearance.
- Font scaling to 200% does not clip essential text.

**Required tests:**

- Build, unit tests, and lint.
- Compose preview/manual inspection in light and dark system settings (the app stays dark).
- Contrast re-measurement against final tokens.
- Manual font-scale check at 100%, 150%, and 200% where a device/emulator is available.

### Stage 1.3 — App shell

**Objective:** Introduce the application boundary and manual dependency injection.

**Files expected to change:**

- `Android/app/src/main/java/com/arvex/gaming/app/` (new package): `ArvexApplication`,
  `AppContainer`, and shell entry points.
- `MainActivity`.
- `AndroidManifest.xml` only to register the application class if required.

**Dependencies:**

- Stages 1.1–1.2.
- `ADR 0002` (single module, `AppContainer`) and `ADR 0007` (persistence direction).

**Acceptance criteria:**

- `AppContainer` is created at the application boundary.
- ViewModels receive dependencies through factories; no global mutable singleton.
- No business logic in `MainActivity` or composables.
- Edge-to-edge and window insets are handled at the shell.
- Screen state uses immutable `UiState`; one-off effects use a consumable event channel/flow.

**Required tests:**

- Unit tests for container construction and dependency wiring.
- Instrumented launch test for the application/activity.
- No network or platform data access in composables.

### Stage 1.4 — Five-destination navigation

**Objective:** Make all five approved destinations reachable.

**Files expected to change:**

- `Android/app/src/main/java/com/arvex/gaming/app/navigation/` (new): destination model and
  navigation host.
- Placeholder screens for Home, Game Space, Portal, Store, and Tools.
- Navigation tests.

**Dependencies:**

- Stage 1.1: verified official navigation library and version.
- `ADR 0008`.

**Acceptance criteria:**

- Exactly five destinations: Home, Game Space, Portal, Store, Tools.
- Game Space uses the compact label “Games”; the destination title is “Game Space.”
- Back navigation behaves correctly.
- Per-destination state is preserved when switching.
- Services/overlays are not destinations.
- No duplicate destinations or hidden tabs.

**Required tests:**

- Compose UI tests for each destination.
- Back-stack and state-restoration tests.
- Configuration-change/process-death checks where tooling allows.

### Stage 1.5 — Adaptive navigation behavior

**Objective:** Use window size classes for bottom bar vs. navigation rail.

**Files expected to change:**

- App shell/scaffold in `Android/app/src/main/java/com/arvex/gaming/app/`.
- Window-size-class adapter/utility.
- Adaptive navigation tests.

**Dependencies:**

- Stage 1.4.
- Verified window-size-class API/artifact.

**Acceptance criteria:**

- Compact width: bottom navigation with five items.
- Medium/expanded width: navigation rail; extended rail where useful.
- Behavior is based on available width, not orientation.
- Insets and display cutouts are respected.
- Labels remain readable at 200% font scale.
- No navigation item is clipped or unreachable.

**Required tests:**

- Compose UI tests at compact, medium, and expanded widths.
- Manual rotation/landscape check.
- Font-scale check for navigation labels.

### Stage 1.6 — Shared design-system components

**Status:** Complete. Components live in `core/designsystem/component/`, with previews and
instrumented tests.

**Objective:** Build the reusable components needed by Home and later features.

**Acceptance criteria:**

- Screen scaffold with optional insets; the shell applies them once by default.
- Section header.
- Icon-only game tile with TalkBack name, 48 dp target, and fallback artwork.
- Rich media card for Discover/Suggested Games.
- Status chip that never relies on color alone.
- Metric tile with value, unit, source, sample time, and explicit unavailable state.
- Empty/error state with no fake data.
- Components are stateless where practical and use theme tokens.

### Stage 1.7 — Home screen composition

**Status:** Complete for Phase 1. Home's structure was later superseded by Task 2.2 and ADR 0009,
which remove the featured banner and Discover section; no data source, ViewModel, or mock content
was part of Stage 1.7. Task 4.8 restyled Home with a branded header and compact honest states.

**Objective:** Compose the approved Home structure with honest empty states.

**Acceptance criteria:**

- Branded header, and sections in the approved order, with no invented game and no Play action
  without a launch target.
- Recently Played and Installed Games show artwork only; no visible names or nested containers.
- TalkBack exposes game names for icon-only tiles.
- Performance Overview shows real values or explicit unavailable states.
- No ads, sponsored placement, or fabricated availability.
- Portrait, landscape, and larger widths preserve hierarchy.

### Stage 1.8 — Tests and accessibility verification

**Status:** Complete for Phase 1; extended by every later feature task.

**Objective:** Verify Phase 1 honestly and record the results.

**Acceptance criteria:**

- `assembleDebug`, `testDebugUnitTest`, and `lintDebug` pass.
- Navigation, icon-only semantics, fallback artwork, and empty states are covered.
- Manual TalkBack, font-scale, and landscape checks are performed if a device/emulator exists.
- If no device is available, that is reported explicitly rather than claimed as verified.
- No Android feature outside Phase 1 scope is implemented.

### Phase 1 exit criteria

- The app is dark-only, branded, and accessible.
- All five destinations are reachable and adaptive.
- Shared components are reusable and documented.
- Home has exactly the approved sections and no fabricated content.
- The build, unit tests, and lint pass.
- Phase 2 decisions (game classification, Recently Played source, persistence schema) are
  approved.

## Phase 1.5 — Capability feasibility spikes (Recommended before Phase 2)

Validate on real devices before committing Phases 2–5:

- Which telemetry metrics are readable, and which are unavailable.
- Package visibility/launcher discovery and the narrow `<queries>` strategy.
- Overlay permission behavior and input conflicts.
- `MediaProjection` consent, foreground-service type, notification, and stop behavior.
- External app launch/intent validation for Portal.
- Whether Usage Access is acceptable for future Recently Played.
- OEM gaming overlays (Nothing Game Mode, Samsung Game Booster, Xiaomi Game Turbo, Google Play
  Games) and any supported, reversible conflict handling.
- Emulator front-ends, DroidDeck, and other open-source gaming environments for Portal.

Record results as documentation updates and, where needed, new ADRs. Do not add a dependency or
permission before its spike is reviewed.

## Phase 2 — Game Space, activity, and Home data (V1 mandatory)

Task 1.8K is **complete and approved** (2026-12-13). Task 2.1 is **complete and approved** (2026-12-13).

Task 2.2, including 2.2A, 2.2B and 2.2C, is **complete and approved for MVP** (2026-12-15). Task 2.3 is **complete** (2026-12-16). Task 2.4 is next.
The items below it are **approved planned** unless marked.

### Task 1.8K — Game launching and management (completed, approved 2026-12-13)

- Native Android launch with typed outcomes and duplicate prevention.
- Long-press management sheet: launch, favorite, app info, hide, system uninstall.
- Verified on Nothing A069: app info, system uninstall cancel/confirm with a disposable app,
  package-change refresh, hide-and-restore, favorite preservation, and search/sort preservation
  after a real launch.
- Correction found during final verification: `REQUEST_DELETE_PACKAGES` must be declared, or the
  system uninstall confirmation closes immediately. It is a normal install-time permission: no
  runtime prompt and no silent delete. Android still owns the confirmation.
- Limitation: filter and scroll persistence were not separately observed on the physical device in
  the final pass. They rest on the retained ViewModel/grid state and the instrumented tests. Search
  and sort persistence were observed on the device after a real launch.
- Tablet evidence remains layout-test only; no emulator exists on this machine.

### Task 2.1 — Game Activity Tracking (complete and approved, 2026-12-13)

- Room 2.8.5 with two tables (`game_activity`, `game_launch_event`), schema version 1, exported
  schema, no destructive migration.
- Records only accepted launch dispatches through `ActivityRecordingGameLauncher`, one event per
  dispatch, with a platform + game-id identity and an injectable UTC wall clock.
- Game Space gains “Recently launched” sorting from real persisted timestamps.
- Repository provides recent games, per-game activity, last launch, counts, bounded event history,
  clear-one and clear-all for future Settings and Home.
- Activity database is excluded from cloud backup and device transfer; no permission is added.
- Verified on Nothing A069: real launches reorder the sort, a double tap records once, a disabled
  game records nothing, and the order survives a force-stop and relaunch.
- 194 unit tests and 172 instrumented tests pass; lint has 0 errors and 18 warnings.
- Final-review corrections: an accepted dispatch is written under `NonCancellable` with one
  best-effort retry on the application scope (process death between dispatch and write can still
  lose one event); the summary's last launch only moves forward under a backward clock jump; and
  `observeVisibleRecent` filters hidden/unavailable games before applying the caller's limit.
- The exported v1 schema file is part of the intended commit. Home/Portal launches must use
  `AppContainer.gameLauncher`; duplicate prevention is shared through `GameLaunchCoordinator`.
- Gameplay, playtime, sessions, monitoring and Home UI stay out of scope for Task 2.1.
- Known limits: a dispatch is not gameplay; only Android is tracked today; a write failure is
  logged but not shown in the UI.

### Task 2.2 — Home data integration and UI

**Status:** Complete and approved for MVP (2026-12-15), including refinements 2.2A, 2.2B and 2.2C.
Verification: 266 unit tests, 198 instrumented tests, 0 lint errors / 18 existing warnings, debug
build and install on Nothing A069; portrait, landscape and 200% font layouts reviewed.

- Finalized section order: Recently played, Installed games, Performance overview, Suggested games.
  No Discover section and no featured banner (ADR 0009).
- Recently played shows at most eight visible games, newest first, icon only; tap launches and long
  press opens management.
- Installed games show available library games in deterministic name order, icon only, with a View
  all action that opens Game Space.
- Suggested games use a small locally bundled catalog of real games with verified package names and
  official HTTPS destinations; installed and hidden games are excluded and tiles use fallback
  artwork.
- Performance overview reads only unprivileged Android values, explains unavailable metrics, and
  samples only while Home is visible.
- Home shares the library, history, management sheet and app-wide duplicate-launch coordinator with
  Game Space.
- Task 2.2A presentation refinement (complete and approved with Task 2.2): header search glyph removed; profile entry stays
  an honest unavailable control. Performance is a compact dashboard (memory/battery/storage progress,
  battery temperature labelled, processor count + architecture, thermal severity strip), Performance
  Center is a compact non-clickable "Coming soon" row, and suggestions are compact text-first cards.
  API source names and sample timestamps are not shown on Home cards but remain in the data models.
- Verified on Nothing A069 (2026-12-14): three launches through ARVEX populate recents newest-first and
  persist after force-stop/relaunch; long-press management, hide + Add-games restore, View all, and a
  suggested-game tap opening Chrome to the catalog official URL were exercised. Checks: 241 unit,
  185 instrumented, 0 lint errors / 19 warnings, debug build and install OK. No LEEAPK.COM text or
  toast exists in ARVEX code or as an installed package; the earlier toast did not come from ARVEX.
- No advertisements or promotional sections.

### Task 2.2B — Home design revision (complete and approved for MVP, 2026-12-15)

**Status:** Complete and approved for MVP (2026-12-15) with Task 2.2. ADR 0010 records the implementation.
Checks: 259 unit tests, 188 instrumented tests, 0 lint errors / 18 warnings, debug build and install on
Nothing A069. Screenshots: `UI review screenshots excluded from public history/`.

- Approved Home order: header, featured banner, Recently Played, Installed Games, Performance
  Overview, Suggested Games. ADR 0010 supersedes the four-section list and the no-banner decision in
  ADR 0009; the canonical rules and this roadmap now agree.
- Featured banner: bundled local editorial catalog, manual swipe only, no automatic rotation, no ads
  or sponsored placement, hides itself when no valid item exists, compact capped height in portrait
  and landscape.
- Visual revision: 12 dp rounded-square tiles and cards, larger ARVEX logo, View all aligned with its
  heading, 16:9 artwork cards for Suggested Games, no nested containers or decorative borders.
- Performance set: system CPU utilization only when reliably readable, RAM, battery percentage,
  battery temperature (labelled), and thermal status. Storage, processor count and architecture stay
  in the data model for the future Performance Center.
- Device feasibility probe (Nothing A069, Android 17 / API 37, unprivileged app process, temporary
  test since deleted): `/proc/stat` and `/proc/loadavg` fail with `EACCES`; `HardwarePropertiesManager`
  CPU usage and temperatures throw `SecurityException`; `SystemHealthManager.getCpuHeadroom` throws
  `UnsupportedOperationException`; `currentThermalStatus` and `getThermalHeadroom` work;
  `/sys/class/thermal` zones are readable on this device, including `cpuss` and `gpuss`, but the
  names are OEM-specific and absent sensors report impossible values. Home therefore shows CPU as
  unavailable on this device.
- Artwork: original ARVEX artwork, publisher artwork with documented third-party app permission, or
  neutral fallback. No runtime API, no embedded keys, no paid service. No unverified art is bundled.
- Icon rendering: circular appearance comes from the adaptive-icon mask in the launcher bitmap, not
  from the shared tile. An opt-in full-bleed renderer is proposed and not implemented; the approved
  Game Space layout is unchanged.
- Open checks before implementation: confirm the new lint warning from Task 2.2A (the `%d logical
  processors` string, to become a plural resource), review the sampling-stop test strategy, and plan
  the 200% font-scale verification.

### Task 2.2C — Home final polish and adaptive UX (complete and approved for MVP, 2026-12-15)

**Status:** Complete and approved for MVP (2026-12-15) with Task 2.2. No architecture decision changed;
ADR 0010 records the details. Checks: 266 unit tests, 198 instrumented tests, 0 lint errors / 18
warnings, debug build and install on Nothing A069. Device verification covers the banner, the
performance cards and the Details dialog, Suggested Games, landscape with the navigation rail,
the bottom bar at 200% font scale, two real launches with recents in launch order after a
force-stop and relaunch, a long press opening the management sheet, and the banner action opening
Game Space. Final corrections (adaptive icon-only navigation at 200% font, banner growth so no
text clips, equal section gaps, CPU line spacing, plain thermal wording) are recorded in ADR 0010.
Screenshots: `C:/Users/MrKartick/AppData/Local/Temp/arvex_2.2c/review/` and
`C:/Users/MrKartick/AppData/Local/Temp/arvex_2.2c/review2/` (final corrections).

- Banner artwork is drawn in Compose from the item's `artworkKey` (a six-tile game shelf with one
  crimson tile; four bars on a baseline). The two featured vector drawables and the artwork map were
  deleted. Copy is shorter, the crimson action plate is visual only, the whole page is the single
  tap target, and the banner height adapts to a compact window and the font scale.
- Performance shows four labelled cards (memory, battery, battery temperature, thermal severity),
  with CPU as a fifth card only when readable. The unavailable reason is one compact line, and the
  **Details** header action opens a dialog with the full explanations and the sample time.
- The Performance Center entry is one non-clickable row with plain "Coming soon" text.
- Suggested Games lost its subtitle, and the neutral fallback is now a single muted initial over a
  2 dp crimson rule instead of a loading-style frame.
- Recently Played and Installed Games sit side by side from 600 dp; compact-height windows use 16 dp
  section spacing; the performance card count follows width and font scale, not orientation.
- The bottom bar is purpose-built: at 200% font the widest label is measured at its true scaled size; if it does not fit on one line in one item, the whole bar goes icon-only with all five destinations aligned and full names in the accessible name, so "Game Space" never truncates. Text is never shrunk and font scaling is never disabled.

### Task 2.3 — Onboarding and centralized permission management (complete)

**Status:** **Complete** 2026-12-16 — committed locally as
`feat(onboarding): implement adaptive first-run experience`; not pushed. Task 2.4 not started.
ADR 0011 records the architecture. 2.3G checks: 289 unit tests, 208
instrumented tests, 0 failures; lint 0 errors / 22 warnings; debug build and install on Nothing
A069; 16 screenshots (4 screens × portrait, landscape, portrait 200%, landscape 200%) reviewed.
Screenshots: `verification screenshots excluded from public history/` (2.3F set kept in
`verification screenshots excluded from public history/`).
2.3H refinement (2026-12-16): 296 unit tests pass; 210 instrumented tests pass, 0 failures
(208 after 2.3G); lint 0 errors / 18 warnings (the four onboarding plural warnings resolved);
debug build passes; device-verified on Nothing A069 (Android 17 / API 37): 3-screen production
flow Welcome → Getting ready → Ready → Home, completion persistence and relaunch, back
navigation, landscape normal two-column fit, 200% font portrait and landscape scrolling; 12
screenshots in `verification screenshots excluded from public history/`. TalkBack traversal was not
verified (service enabled, but injected input did not move accessibility focus).

Subtasks, each with tests before the next:

- **2.3B — Persistence:** dedicated `onboarding` DataStore file holding only the completion flag
  and its timestamp. Upgraders with existing local data (favorites, overrides, launch history) are
  completed immediately on first read; a failed read never marks anyone complete. `ArvexRoot`
  gates before the shell: onboarding is a ViewModel-stepped feature outside the five-destination
  NavHost, and finishing swaps the first composition for Home. The gate reads the flag directly
  (`.first()`), not the collected state.
- **2.3C — Welcome:** existing ARVEX brand lockup, “Beyond Games” tagline, three honest feature
  rows (Game Space, Performance Center, Game Bar), offline/no-account note, crimson pill primary.
  Step bars come from the approved reference; the screen scrolls in landscape and at 200% font.
- **2.3D — Permission Setup:** live reads only — Usage Access via AppOps (permission-check fallback
  on `MODE_DEFAULT`), overlay via `Settings.canDrawOverlays()`, notifications via the API 33+
  runtime permission (`Unsupported` below). Settings deep links open only when Android resolves
  them; notifications never opens Settings during onboarding. States are worded, re-read on every
  resume, and setup stays skippable. No permission is declared in Task 2.3.
- **2.3E — Device Preparation:** real first reads through shared repositories — preferences,
  history, installed-game discovery, one device snapshot (“N of 6 readings available”). No fake
  percentage; zero games is a real result distinct from a failed scan. Ready shows real discovered
  icons (full-bleed renderer), up to five plus a remainder pill.
- **2.3F — Verification:** unit + instrumented tests, physical-device flow (fresh install →
  permissions with real states → preparation → Ready with real icons → Enter → Home; relaunch
  skips onboarding), landscape and 200% font captures, ADR 0011, and this update.
- **2.3G — Final UI/UX refinement (owner review):** fixed system-bar overlap at its root
  (onboarding now passes `WindowInsets.safeDrawing` to `ArvexScreenScaffold`), added a genuine
  two-column landscape layout with single-column fallback (`OnboardingLayout.kt`), and corrected
  every owner point: Welcome copy/availability pills and vertical balance; optional setup cards
  with `Setup later`/`Coming soon` pills and no grant actions; exact Preparation subtitle, Skip
  only while running, Continue after completion, restrained indicators and no false success;
  Ready subtitle only when discovery succeeded, real status rows with warning icons, shared
  `ArvexIconTile` shelf, exact Tools note; accessibility targets and scroll areas across all four
  configurations; 8 new unit tests and 6 new screen tests; 16 device screenshots and Unslop
  audit. Report: `Docs/superpowers/specs/2026-12-15-onboarding-2.3g-refinement-report.md`.
- **2.3H — Final onboarding refinement (owner review of 2.3G):** conditional optional setup —
  visible steps derived from actionable permissions (`onboardingVisibleSteps`), production runs
  Welcome → Getting ready → Ready, future permissions restore the 4-screen flow; visible-step back /
  forward and progress (`onboardingStepProgress`, `Step X of Y`, `ProgressBarRangeInfo`); Welcome
  logo 48 → 64 dp with centered balance; compact short-window landscape (`onboardingUsesCompactLayout`,
  56 dp Ready badge, `onboardingShelfTileSize` 48–76 dp); partial device readings stay a warning
  (`PrepStepState.Partial`, Ready device row success only when all readings are available);
  four onboarding count strings converted to Android plurals (`pluralStringResource`); +7 unit
  tests. Report: `Docs/superpowers/specs/2026-12-16-onboarding-2.3h-refinement-report.md`.

Still open by design: permissions are explained during onboarding but the features that consume
them (usage-based views, floating Game Bar, notifications) arrive later and ask in context; Tools
later reuses the same live status source. Known limits: final verification is single-device
(Nothing A069, Android 17 / API 37); the Xiaomi 2201117PI (Android 13 / API 33) could not run
instrumentation (MIUI blocks streamed adb installs and killed the test process), so it was not
used for the final checks; the API < 33 notifications branch is unit-tested only; TalkBack
traversal was not verified (service enabled and bound, but injected input did not move
accessibility focus; semantics are covered by tests and `uiautomator dump`); existing users with
no favorites, overrides or history cannot be detected and see onboarding once; no permission is
declared, so no physical system-grant round trip was claimed.

### Task 2.4 — Device capability detection and privileged access foundation

- **2.4A — Research and feasibility (complete, 2026-12-17):** research spec at
  `Docs/superpowers/specs/2026-12-17-task-2.4a-device-capability-privileged-access-research.md`.
- **2.4B — Research corrections and feasibility spikes (complete, 2026-12-17):** report at
  `Docs/superpowers/specs/2026-12-17-task-2.4b-research-corrections-feasibility.md`. Read-only ADB
  shell spikes on Nothing A069; no production code changes.
- **2.4C — Standard device information provider (complete, 2026-12-17):** implemented
  `DeviceInfo`/`DeviceInfoProvider`/`AndroidDeviceInfoProvider` with EGL GPU identification,
  in-memory caching, and application-level verification on Nothing A069. Report at
  `Docs/superpowers/specs/2026-12-17-task-2.4c-standard-device-information-provider.md`.
  ADR 0012 records the decision. No Shizuku, no new permissions, no manifest changes.
- **2.4D — Shared capability registry (complete, 2026-12-19; refined by 2.4D.1):**
  domain contracts (`CapabilityId`, `CapabilityDescriptor`/catalog, `CapabilityStatus`, snapshot,
  detector, registry), `DefaultCapabilityRegistry` with lazy observable `StateFlow`, static/dynamic
  caching, targeted invalidation, grouped detection, concurrency dedupe and cancellation safety,
  `AndroidCapabilityDetector` reusing `DeviceInfoProvider` and existing performance mappings, and
  `AppContainer.capabilityRegistry` wiring. 24 verified standard capabilities; deferred privileged
  metrics are not in the catalog. Report:
  `Docs/superpowers/specs/2026-12-17-task-2.4d-shared-capability-registry.md`. ADR 0013 is Proposed.
- **2.4D.1 — Capability registry refinement and finalization (complete, 2026-12-18; device
  verification and local commit 2026-12-19):** scoped `DeviceInfoProvider` section reads
  (non-graphics detection initializes no EGL), stale results return Unknown/Invalidated
  (no evidence), permission-state contracts removed (future Permission Manager owns grants),
  cache-policy corrections (`LOGICAL_PROCESSORS` and `BATTERY_TEMPERATURE_READING` dynamic;
  support vs measurement separated), section-scoped invalidation that keeps the graphics cache,
  and expanded unit/instrumented tests. Verified on Nothing A069 (API 37): 364 unit tests pass,
  connected suite 231 tests pass with 0 failures, lint 0 errors and 20 warnings, debug assembly
  passes, all 24 capability states and performance samples captured. Report:
  `Docs/superpowers/specs/2026-12-18-task-2.4d1-capability-registry-finalization.md`.
- **2.4E — Shared permission manager (complete, 2026-12-19; locally committed as
  `feat(permission): implement shared permission manager`):**
  pure-Kotlin permission domain (`PermissionId`, descriptor/catalog, typed state/reason/evidence,
  snapshot, manager, request plan/outcome), read-only `AndroidPermissionStatusProvider` over
  an API probe, `DefaultPermissionManager` with live reads, no persisted grants, coalesced
  lifecycle refresh, versioned stale rejection, independent failures, cancellation safety and a
  single request slot that releases on every outcome and ignores stale/duplicate completions,
  pure `PermissionRequestPlanner`, resolved Settings intents with a distinguishable app-details
  fallback (Android 11+ overlay navigation is not package-scoped), `AppContainer.permissionManager`,
  `MainActivity.onResume` refresh, and onboarding migrated to the shared manager through
  `PermissionManagerStatusSource` (old status reader deleted). Five catalog entries: Usage Access,
  overlay, `POST_NOTIFICATIONS`, app-wide notifications and battery optimization exemption. No
  manifest permission or dependency was added; request plans are unavailable or deferred until a
  feature exists. Report:
  `Docs/superpowers/specs/2026-12-19-task-2.4e-shared-permission-manager.md`. ADR 0014 records the
  decision. Final verification on Nothing A069 (API 37): 413 unit tests pass (0 failures/errors/
  skipped), 237 connected tests pass, lint 0 errors / 20 warnings, debug assembly passes,
  `git diff --check` and `git fsck --full` pass. Temporary device probe: construction median 27 µs
  (0 reads), first full refresh 8.796 ms, targeted refresh 2.543 ms, concurrent refresh 7.384 ms,
  coalesced resume refresh 5.006 ms (medians; elapsed-time only). Limits: API 29–32 physical
  verification not performed; non-Nothing OEM behavior not verified; actual permission
  grant/revocation flows deferred; no production permission-request UI; no privileged-access
  integration.
- Task 2.4F.4A — Restricted privileged operation executor research and security design
  (research complete, awaiting owner review, 2026-12-26): proposed narrow typed AIDL
  UserService architecture, trust boundaries, UserService lifecycle, caller authentication
  through kernel `Binder.getCallingUid()` with service-derived package UID, service identity
  self-check plus server verification, typed operation contracts for four read-only raw
  diagnostic operations, deny-by-default allowlists on both sides, fixed-path bounded resource
  readers, execution lifecycle, no-queue single-flight concurrency, provisional timeouts,
  64 KiB protocol response cap, typed failures, fail-closed production execution gate,
  27-threat model, performance measurement plan, Android compatibility research, AIDL build
  impact (`buildFeatures { aidl = true }` needed in 2.4F.4D), dependency verification
  strategy, testing architecture, package structure and staged plan 2.4F.4B–2.4F.4F. Report:
  `Docs/superpowers/specs/2026-12-26-task-2.4f4a-restricted-privileged-executor-research.md`.
  ADR 0016 is now Accepted for the architecture direction (see Task 2.4F.4B below).
  Research/documentation only: no production code, AIDL, UserService, dependency, Gradle,
  manifest, permission or test change. Caller authentication, service identity, cleanup and
  multi-user behavior require physical verification and block activation.
- Task 2.4F.4B — Restricted privileged operation domain contracts (implemented and
  regression-verified; reviewed and approved, 2026-12-27): pure Kotlin
  `private privileged domain package/operation/` contracts for four candidate operations (stable
  protocol codes 1–4, typed parameterless requests, raw result data with defensive copies
  and bounded collections, immutable catalog, deny-by-default production gate and empty
  production allowlist, fresh generation-bound access verification with primary-user-only
  scope, provisional phase deadlines, concurrency policy one/zero, 64 KiB protocol ceiling
  with per-operation limits, typed failures and phases, cancellation and transport
  quarantine/cleanup semantics, transport and executor interfaces). No executor, transport,
  AIDL, UserService, Parcelable, reader, timer, queue, wiring, dependency, Gradle, manifest,
  permission or existing-domain change. Verification: 590 JVM tests pass (524 existing +
  66 new operation-domain tests), 0 failures/errors/skipped; 111 existing privileged-access
  JVM tests unchanged; combined privileged-package count 177; AndroidTest compilation,
  lint (0 errors, 21 existing warnings) and debug assembly pass; no device test run.
  Report: `Docs/superpowers/specs/2026-12-26-task-2.4f4b-privileged-operation-domain-contracts.md`.
  ADR 0016 is Accepted for the architecture direction; physical security mechanisms remain
  unverified and production execution remains disabled.
- Task 2.4F.4C — Restricted privileged operation executor (implemented and
  regression-verified; awaiting owner review, 2026-12-27): application-side
  `private privileged data package/operation/` executor and fresh/current access-verification adapter
  against the approved domain contracts. Admission checks the fixed disabled gate first, then
  the immutable catalog, then one atomic in-flight slot; concurrent requests return `Busy` with
  no queue or replay. Fresh verification runs before binding and immediately before dispatch;
  a current-snapshot generation/time check runs after valid responses. Provisional phase
  deadlines and structured cancellation are applied; caller cancellation propagates, local
  timeouts return typed `Timeout`, and cleanup runs in `NonCancellable` with a bounded budget
  before the slot is released. Session checks validate generation, protocol/catalog versions
  and ADB-shell service identity; the reported-enabled flag is informational only. Response
  validation checks request/operation echo, policy collection and label limits and a
  conservative encoded-size upper bound. Production factory uses
  `DisabledPrivilegedExecutionGate`, `PrivilegedOperationCatalog.production`, fail-closed
  fallback verifier/transport and provisional deadlines; no enable switch, public injection
  path or `AppContainer` wiring was added. No AIDL, UserService, transport implementation,
  Parcelable, resource reader, real privileged operation, production consumer, dependency,
  Gradle, manifest or permission change. Verification: 642 JVM tests pass (590 existing +
  52 new), 0 failures/errors/skipped; existing 66 domain operation tests and 111 privileged
  access tests unchanged; combined privileged packages 229; AndroidTest compilation, lint
  (0 errors, 21 existing warnings) and debug assembly pass; no device test run. Report:
  `Docs/superpowers/specs/2026-12-27-task-2.4f4c-restricted-executor.md`. Known Task 2.4F.4D
  follow-ups: independent handshake timeout, exact Parcelable size enforcement, transport-owned
  remote cancellation/quarantine evidence and explicit active request-context cancellation
  state. Physical security mechanisms remain unverified and production execution remains
  disabled.
- Task 2.4F.4C.1 — Executor security and lifecycle refinement (implemented and
  regression-verified; awaiting owner review, 2026-12-28): TDD hardening of the existing
  restricted executor and pure Kotlin contracts with deterministic fakes. Adds executor-wide
  quarantine, strict single-flight zero-queue admission, exact completion and service-process
  recovery evidence with no bypass/replay/public reset, split binding and handshake transport
  acquisition with partial-acquisition cleanup, dispatch-uncertainty coordination, cancellation
  and cleanup shielding, fresh access verification before acquisition and dispatch,
  response/session/generation/observation-time validation, sanitized provider failure text,
  policy-bounded execution deadline, arbitrary monotonic deadline origin with saturating
  overflow-safe addition, corrected 24 s provisional worst-case total, and removal of
  unsupported CPU-frequency/thermal plausibility bounds from raw diagnostic contracts.
  Production remains fixed-disabled with no enable switch, `AppContainer` wiring, AIDL,
  UserService, Binder, Parcelable, reader/parser, manifest, permission, dependency or Gradle
  change. Verification: 678 JVM tests pass (642 existing + 36 new), 0 failures/errors/skipped;
  privileged-access 111 unchanged, operation-domain 67, restricted-executor data 87, combined
  privileged packages 265; AndroidTest compilation, lint (0 errors, 21 existing warnings) and
  debug assembly pass (61 fresh tasks, APK 36,436,223 bytes); no device test run. Report:
  `Docs/superpowers/specs/2026-12-28-task-2.4f4c1-executor-security-lifecycle-refinement.md`.
  Physical security mechanisms remain unverified and production execution remains disabled.
- future privileged-access work (UserService/typed IPC, security and physical verification, final
  regression) remain approved planned and not started. Read-only feasibility probes, final
  integration, OEM compatibility and access management UI remain approved planned and not started.
  Task 2.4F privileged-access work is suspended and separated from V1 at Task 2.4F-S3: the active
  V1 line is independent of Shizuku and privileged access, and the suspended implementation is
  preserved on branch `private development branch` (resume point **Task 2.4F.4D — UserService and
  Typed IPC**). See ADR 0017 and the S3 separation report.
- Task 2.4F privileged access (Shizuku research, domain, and integration) is suspended and
  separated from V1 at Task 2.4F-S3. The research (2.4F.1), domain/state management (2.4F.2,
  2.4F.2.1), and Shizuku integration (2.4F.3) were implemented on the suspended privileged line
  and are preserved unchanged on branch `private development branch` with their reports under
  `Docs/superpowers/specs/`. ADR 0015 and ADR 0016 remain the historical V2 records; ADR 0017
  records the suspension decision. The active V1 line contains no Shizuku dependency, provider
  declaration, package query, manifest entry, privileged runtime, or DI wiring, and no V1 feature
  depends on privileged access. The privileged branch resume point is **Task 2.4F.4D — UserService
  and Typed IPC** (not started).

## Phase 3 — Performance Center (V1 mandatory, foreground-first)

- Per-metric capability detection for memory, battery, storage, thermal status, CPU, and FPS where
  verified; GPU information where a documented source exists.
- Foreground sampling with lifecycle-aware start/stop and battery-conscious intervals.
- Clear “unavailable on this device” states with reasons; distinguish measured, estimated and
  unavailable values.
- No background monitoring by default.
- No claim of system-wide clock control; modes affect ARVEX behavior only.
- No fabricated CPU/GPU temperatures or FPS.

Exit criteria: every displayed value is measured and sourced; unavailable metrics are labeled;
sampling stops when the screen is not visible.

## Phase 4 — Game Bar and overlay compatibility (V1 mandatory)

- In-app gaming panel that works without overlay permission.
- Optional overlay permission flow and education.
- Draggable, dismissible bar with screenshot, record, performance, and quick tools; floating handle
  plus notification and Quick Settings shortcuts where supported.
- `MediaProjection` consent + foreground service for capture; visible notification and stop
  control.
- Handle permission revocation, secure/DRM content, and overlay input conflicts.
- Game Bar Compatibility Manager:
  - detect known gaming services where possible (Nothing Game Mode, Samsung Game Booster, Xiaomi
    Game Turbo, Google Play Games overlays, other OEM services);
  - provide device-specific setup guidance;
  - prefer disabling a conflicting overlay rather than a whole service;
  - never disable an OEM service automatically;
  - do not interfere with thermal management or manufacturer performance services.
- Android has no universal default Game Bar role; do not claim ARVEX replaces system overlays
  universally.

Exit criteria: the in-app panel works without overlay permission, a floating bar never appears
without consent, capture always shows an ongoing notification, and revocation is handled without
crashing.

## Phase 5 — Platform systems, Portal, Store, and Tools depth

### Task 5.1 — Feature availability system and Module Manager

- One availability model shared by Portal, Tools, Store, and Module Manager: Available, Install
  required, Setup required, Experimental, Unsupported, Coming soon.
- Availability reflects real implementation, permissions, installed modules, and device
  capabilities.
- No fake platforms and no nonfunctional action exposed as available.
- Module Manager installs, updates, and removes optional modules such as Connect and Studio.
- Performance Center and Game Bar stay built-in and do not require a module.

### Task 5.2 — Devices and peripherals

- Controllers, keyboard, and mouse inventory and connection guidance.
- Input capability reporting without claiming universal support.

### Task 5.3 — ARVEX Portal foundation

- A real capability-based source list with availability and reasons.
- Detect installed emulators and streaming clients; explain setup when missing.
- Optional module installation through the Module Manager.
- Import and manage Portal games, then show them in Game Space and Recently Played.
- Platform-specific launching through the existing `PlatformGameLauncher` contract.
- Controller and peripheral compatibility guidance.
- Cloud Gaming shows “Coming soon”; no streaming server infrastructure is built.
- Evaluate DroidDeck and other compatible open-source projects before building a complex gaming
  environment from scratch; check licenses first.

### Task 5.4 — Emulator integration (feasibility research)

- Discovery, import, and launch through front-end intents.
- No bundled emulator cores, BIOS, ROMs, or copyrighted firmware.

### Task 5.5 — PC gaming compatibility (feasibility research)

- Only through verified installed clients or supported environments; no bundled PC runtime.
- Licensing, authentication, and hardware limits are recorded before any claim.

### Task 5.6 — Steam and Epic Games integrations (feasibility research)

- Depend on verified technical feasibility, licensing, and supported authentication.
- Never represent an unavailable integration as working.

### Task 5.7 — Unified Portal and Game Space integration

- One library view across Android, Portal sources, and supported accounts.
- Recently Played joins ARVEX-initiated launches from every supported platform.
- Per-platform availability and launch outcomes stay honest and typed.

### Task 5.8 — Tools dashboard and Settings

- Tools: Performance Center, Game Bar, Devices, Module Manager, ARVEX Connect, ARVEX Studio.
- Connect and Studio are optional modules; network monitoring and advanced utilities can be
  evaluated later.
- Settings and permission management share the centralized permission system.
- Store remains catalog + local wishlist until commerce is approved; checkout, orders, gift cards,
  top-ups, purchases, DLC, and subscriptions stay deferred.

## Phase 6 — Quality and release readiness

- Macrobenchmark baseline, startup and jank budget (start earlier if tooling is approved).
- Accessibility pass (TalkBack, font scale, landscape/controller).
- Security review (permissions, exported components, capture/overlay, privileged access).
- Release signing, versioning, and store listing assets.
- Device matrix testing.

## Later development (deferred)

- ARVEX Connect.
- ARVEX Studio.
- ARVEX Store commerce.
- Cloud Gaming.
- Additional platform compatibility.

## Cross-cutting work

- Tests accompany each feature, not a late phase.
- Decision records in `Docs/decisions/` for architecture, dependencies, and commerce.
- No new dependency without license/maintenance review and owner approval.
- No permission without a rationale, denial path, and policy review.
- Report actual verification results, including failures, warnings, and unavailable devices.

## Explicitly deferred

- Account/social platform.
- Tablet/foldable-specific layouts beyond responsive behavior.
- Bundled emulator cores, BIOS, ROMs, Linux runtime, or PC infrastructure.
- Advertising/affiliate monetization.
- Store checkout, orders, gift cards, top-ups, purchases, DLC, and subscriptions until the
  commercial/legal/policy model is approved.
- Background performance monitoring beyond foreground-first behavior.
- Game Bar audio recording.
- Usage Access as a mandatory requirement for Recently Played.
