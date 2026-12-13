# ARVEX — Development Roadmap

**Status:** Phase 0 documentation and decisions completed. Phase 1 is **in progress**: Stages 1.1,
1.2, 1.4, 1.5, 1.6, 1.7 and 1.8 are complete, and Task 1.8J (Game Space UI and platform registry)
is completed with local commit `feat(gamespace): finalize adaptive library UI and platform registry`.
Verified baseline: 164 unit tests, 141 instrumented tests on Nothing A069, zero lint errors, and a
successful debug build and installation. No delivery dates are committed.
**Last updated:** 2026-12-13

Phases are ordered by dependency, not by calendar. A phase may overlap the next only when it does
not create rework. Game Space, Performance Center, and Gaming Bar remain mandatory V1 modules; they
are not cancelled or removed.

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
composition with empty states. It does not implement Game Space, Performance Center, or Gaming Bar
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

**Files expected to change:**

- `Android/app/src/main/java/com/arvex/gaming/core/designsystem/` (new): components, previews, and
  tokens.
- Component tests.

**Dependencies:**

- Stage 1.2.

**Acceptance criteria:**

- Screen scaffold with optional insets; the shell applies them once by default.
- Section header.
- Icon-only game tile with TalkBack name, 48 dp target, and fallback artwork.
- Rich media card for Discover/Suggested Games.
- Status chip that never relies on color alone.
- Metric tile with value, unit, source, sample time, and explicit unavailable state.
- Empty/error state with no fake data.
- Components are stateless where practical and use theme tokens.

**Required tests:**

- Compose semantics tests for TalkBack labels and roles.
- 48 dp target checks.
- Fallback-artwork test.
- Font-scale and reduced-motion checks.

### Stage 1.7 — Home screen composition

**Status:** Complete. Home shows the five approved sections with honest empty content; no data
source, ViewModel, or mock content was added. Task 4.8 then restyled Home as the approved launcher
dashboard: branded header, featured fallback banner, and compact honest states.

**Objective:** Compose the approved Home structure with honest empty states.

**Files expected to change:**

- `Android/app/src/main/java/com/arvex/gaming/feature/home/` (replaces the placeholder screen).
  No ViewModel is added until a real data source exists.
- Home UI tests.

**Dependencies:**

- Stages 1.2, 1.4, 1.5, and 1.6.
- Data sources may remain empty/unavailable until Phase 2/5; do not fabricate data.

**Acceptance criteria:**

- Branded header, featured banner, and exactly five sections, in order: Recently Played, Installed
  Games, Performance Overview, Discover, Suggested Games.
- The featured banner shows no invented game and no Play action without a launch target.
- Recently Played and Installed Games show artwork only; no visible names or nested containers.
- TalkBack exposes game names for icon-only tiles.
- Performance Overview shows real values or explicit unavailable states.
- Discover/Suggested show an honest empty state until a legitimate content source is approved.
- No ads, sponsored placement, or fabricated availability.
- Portrait, landscape, and larger widths preserve hierarchy.

**Required tests:**

- Compose UI tests for section order and absence of Featured.
- Semantics tests for icon-only tiles.
- Empty-state tests.
- Adaptive/layout tests.

### Stage 1.8 — Tests and accessibility verification

**Objective:** Verify Phase 1 honestly and record the results.

**Files expected to change:**

- Unit/UI test files under `Android/app/src/test/` and `Android/app/src/androidTest/`.
- Documentation only if verification results or unresolved items change.

**Dependencies:**

- Stages 1.1–1.7.

**Acceptance criteria:**

- `assembleDebug`, `testDebugUnitTest`, and `lintDebug` pass.
- Navigation, icon-only semantics, fallback artwork, and empty states are covered.
- Manual TalkBack, font-scale, and landscape checks are performed if a device/emulator exists.
- If no device is available, that is reported explicitly rather than claimed as verified.
- No Android feature outside Phase 1 scope is implemented.

**Required tests:**

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
cd D:\ARVEX\Android
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

Plus the unit/UI tests added in Stages 1.4–1.7 and manual accessibility checks where possible.

### Phase 1 exit criteria

- The app is dark-only, branded, and accessible.
- All five destinations are reachable and adaptive.
- Shared components are reusable and documented.
- Home has exactly the five approved sections and no fabricated content.
- The build, unit tests, and lint pass.
- Phase 2 decisions (game classification, Recently Played source, persistence schema) are
  approved.

## Phase 1.5 — Capability feasibility spikes (Recommended before Phase 2)

Validate on real devices before committing Phases 2–4:

- Which telemetry metrics are readable, and which are unavailable.
- Package visibility/launcher discovery and the narrow `<queries>` strategy.
- Overlay permission behavior and input conflicts.
- `MediaProjection` consent, foreground-service type, notification, and stop behavior.
- External app launch/intent validation for Portal.
- Whether Usage Access is acceptable for future Recently Played.

Record results as documentation updates and, where needed, new ADRs. Do not add a dependency or
permission before its spike is reviewed.

## Phase 2 — Game Space (V1 mandatory)

- Library of installed games with icon/artwork.
- Game classification: `CATEGORY_GAME`, launcher activities, and user overrides.
- Favorites and collections (local persistence).
- Launch and open-app-store actions.
- Sort/filter, search, and game management entry points.
- Narrow `<queries>`/package-visibility handling; no default `QUERY_ALL_PACKAGES`.
- Icon fallback and accessibility labels.
- ARVEX-initiated launch tracking for Recently Played.

Exit criteria: installed games are discoverable within platform limits, launch works, and empty
states are honest.

## Phase 3 — Performance Center (V1 mandatory, foreground-first)

- Per-metric capability detection for memory, battery, storage, thermal status, CPU, and FPS where
  verified.
- Foreground sampling with lifecycle-aware start/stop and battery-conscious intervals.
- Clear “unavailable on this device” states with reasons.
- No background monitoring by default.
- No claim of system-wide clock control; modes affect ARVEX behavior only.
- No fabricated CPU/GPU temperatures or FPS.

Exit criteria: every displayed value is measured and sourced; unavailable metrics are labeled;
sampling stops when the screen is not visible.

## Phase 4 — Gaming Bar (V1 mandatory)

- In-app gaming panel that works without overlay permission.
- Optional overlay permission flow and education.
- Draggable, dismissible bar with screenshot, record, performance, and quick tools.
- `MediaProjection` consent + foreground service for capture; visible notification and stop
  control.
- Handle permission revocation, secure/DRM content, and overlay input conflicts.
- Configuration and persistence of bar position/actions.
- Audio recording deferred; no persistent background operation by default.

Exit criteria: the in-app panel works without overlay permission, a floating bar never appears
without consent, capture always shows an ongoing notification, and revocation is handled without
crashing.

## Phase 5 — Home data, Portal, Store, Tools depth

- Home: wire real ARVEX-initiated Recently Played and installed data; connect Performance Overview
  to verified telemetry; approve a Discover/Suggested content source before showing content.
- Portal: detect emulators/streaming clients; capability-based source list; no bundled
  Linux/Steam/emulator infrastructure.
- Store: commercial/provider/legal decision first; then catalog and local wishlist. Checkout,
  orders, gift cards, top-ups, purchases, DLC, and subscriptions stay deferred until verified.
- Tools: Device Hub, Connect, Studio, Utilities, System & Environment Management as their scope is
  approved.

## Phase 6 — Quality and release readiness

- Macrobenchmark baseline, startup and jank budget (start earlier if tooling is approved).
- Accessibility pass (TalkBack, font scale, landscape/controller).
- Security review (permissions, exported components, capture/overlay).
- Release signing, versioning, and store listing assets.
- Device matrix testing.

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
- Gaming Bar audio recording.
- Usage Access for system-wide Recently Played.
