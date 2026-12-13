# ARVEX Game Space UI Refinement Implementation Plan

> **For agentic workers:** Execute inline in the current session, task-by-task, using test-driven development and the approved design.

**Goal:** Refine Game Space into a responsive Material 3 portrait-card library with accessible favorite controls persisted independently in Preferences DataStore, while preserving existing discovery and management behavior.

**Architecture:** Keep `GameSpaceRoute` as the dependency/lifecycle boundary and `GameSpaceViewModel` as the immutable-state/action owner. Add a validated package-set favorites repository and separate DataStore file; expose the existing Android library as the only available source. Keep card rendering specific to Game Space and leave discovery, overrides, navigation, and shared Home components unchanged.

**Tech Stack:** Existing Kotlin/Compose/Material 3, lifecycle ViewModel, AndroidX Preferences DataStore, coroutines, existing icon provider and test infrastructure. No new dependencies.

**Spec:** `Docs/ARVEX-Game-Space-UI-Refinement-Design.md`; approved task request Task 1.8H.

## Global Constraints

- Preserve five top-level destinations and current bottom bar/rail behavior.
- Keep existing discovery pipeline and `UserGameOverridesRepository` contract/schema unchanged.
- Persist favorites in `game_favorites.preferences_pb`; key only by validated `PackageName`.
- Expose only Phone / Android, backed by the existing library; no fake/future integrations.
- `GameAvailability` is launch availability, never an installation flag.
- Do not add external artwork or dependencies, network, game launch, or excluded features.
- Keep dark ARVEX tokens, 4 dp spacing, 12 dp card shape, 48 dp targets, accessibility and large-font support.
- Preserve both existing untracked `Icons/ChatGPT Image Dec 12, 2026, 09_14_37 PM.png` and `Icons/ChatGPT Image Dec 12, 2026, 09_14_41 PM.png`; exclude from commit.
- Commit only Task 1.8H files after complete verification; do not push or use destructive Git commands.

## Review Focus

- DataStore recreation and malformed persisted strings: prove favorites survive recreation and malformed identities are ignored without dropping valid retained favorites.
- Concurrent favorite toggles/updates: exercise DataStore atomic serialization and the final state.
- Favorite read/write failure: ensure no fabricated empty/favorite state and no UI crash.
- Narrow width, landscape/expanded, long titles, and 200% font scale: ensure card actions and title remain accessible without clipping.
- Installed/favorite control nesting and unknown packages: prove heart activation does not invoke card action and orphan favorites do not create cards.

---

### Task 1: Independent Favorites Repository

**Files:**
- Create: `Android/app/src/main/java/com/arvex/gaming/core/domain/GameFavoritesRepository.kt`
- Create: `Android/app/src/main/java/com/arvex/gaming/core/data/game/GameFavoritesDataStore.kt`
- Create: `Android/app/src/main/java/com/arvex/gaming/core/data/game/DataStoreGameFavoritesRepository.kt`
- Test: `Android/app/src/test/java/com/arvex/gaming/core/data/game/DataStoreGameFavoritesRepositoryTest.kt`

**Interfaces:** `GameFavoritesRepository.favorites: Flow<Set<PackageName>>`, `add(PackageName)`, `remove(PackageName)`, and `toggle(PackageName)`; isolated `Context.gameFavoritesDataStore` delegate and test file factory.

- [ ] Write repository tests for add/remove/toggle, multiple favorite packages, recreation persistence, retained unknown package, invalid legacy string filtering, concurrent updates, and read/write error propagation.
- [ ] Run `:app:testDebugUnitTest --tests '*DataStoreGameFavoritesRepositoryTest'`; confirm failures are missing implementation, not test errors.
- [ ] Implement the domain contract and dedicated Preferences store with atomic `edit` operations, validated read mapping, corruption handling consistent with the existing store pattern, and unswallowed errors.
- [ ] Re-run focused tests; confirm all repository cases pass.

### Task 2: Container and ViewModel State Integration

**Files:**
- Modify: `Android/app/src/main/java/com/arvex/gaming/app/AppContainer.kt`
- Modify: `Android/app/src/main/java/com/arvex/gaming/feature/gamespace/GameSpaceUiState.kt`
- Modify: `Android/app/src/main/java/com/arvex/gaming/feature/gamespace/GameSpaceViewModel.kt`
- Modify: `Android/app/src/main/java/com/arvex/gaming/feature/gamespace/GameSpaceRoute.kt`
- Test: `Android/app/src/test/java/com/arvex/gaming/feature/gamespace/GameSpaceViewModelTest.kt`
- Test: `Android/app/src/test/java/com/arvex/gaming/feature/gamespace/GameSpaceUiStateTest.kt`

**Interfaces:** Add favorite package set and favorite-read status to immutable state; expose favorite action to toggle by game identity. Keep the selected source list derived from Android library integration, with only Phone present. `AppContainer` owns one `DataStoreGameFavoritesRepository`; route collects normal screen state only.

- [ ] Add ViewModel tests for favorite-flow join by `PackageName`, toggle delegation, read failure represented distinctly, and orphan favorites not becoming library entries; retain existing search/filter/sort/add/hide/refresh tests.
- [ ] Run focused Game Space JVM tests; confirm newly added favorite/source assertions fail for the expected missing state/actions.
- [ ] Integrate repository and source state into ViewModel/route/container. Keep cancellation propagation, report favorite write failure through existing inline-message mechanism, and represent favorite read failure separately without treating it as an empty set.
- [ ] Re-run focused tests and the existing Game Space JVM tests.

### Task 3: Material 3 Screen and Card Refinement

**Files:**
- Modify: `Android/app/src/main/java/com/arvex/gaming/feature/gamespace/GameSpaceScreen.kt`
- Modify: `Android/app/src/main/res/values/strings.xml`
- Create: focused vector resources under `Android/app/src/main/res/drawable/` for heart, filter, phone, and installed check as needed.
- Test: `Android/app/src/androidTest/java/com/arvex/gaming/feature/gamespace/GameSpaceScreenTest.kt`

**Interfaces:** Stateless screen consumes expanded immutable UI state and callbacks. Add focused `GameSpaceGameCard` composable; existing `GameIconProvider` supplies bitmap artwork. Card installation state is explicit and independent from `GameAvailability`; current discovered games are installed. Card source label is optional; only available Phone source is rendered.

- [ ] Add Compose tests for title/card semantics, installed badge, absent badge for an explicit not-installed card input, active/inactive heart labels, independent heart click, Phone-only source, filter bottom sheet, current search/sort behavior, and orphan favorites not rendered.
- [ ] Run `:app:connectedDebugAndroidTest` with the `GameSpaceScreenTest` class; observe expected failures for new UI behavior.
- [ ] Replace the old tile with a coherent Material 3 surface card using cropped app artwork in a 3:4 area, title below, a conditional Installed badge, and an independent 48 dp favorite IconButton over the image. Use semantic tokens and accessible localized strings only.
- [ ] Preserve exact hierarchy, inline feedback, hide confirmation, add picker, loading/empty/error/no-match states and existing navigation. Add Library and All Games headers, search + filter modal sheet, available Phone chip, visible count and sort control.
- [ ] Adapt grid/card widths to width class and available width with at least three columns on typical phones and current max-content width. Ensure long titles wrap at 200% scale and landscape remains scrollable.
- [ ] Re-run Game Space Compose tests and related route integration test.

### Task 4: Architecture Documentation and Full Verification

**Files:**
- Modify: `Docs/ARVEX-Architecture.md`
- Review only: all Task 1.8H changed files and final diff.

- [ ] Update architecture documentation to record the separate favorites repository/store and Game Space UI only where verified architecture changed; leave unrelated docs untouched.
- [ ] Run from `Android/` with Android Studio JBR: `:app:testDebugUnitTest`, `:app:connectedDebugAndroidTest`, `:app:assembleDebug`, and `:app:lintDebug`; capture exact exit statuses and test counts. Inspect lint warnings for new findings.
- [ ] Install current debug APK on the connected device if still available; capture genuine screenshots for populated library, favorite states, search/filter, add picker, and empty state only where a deterministic actual state can be created. Inspect screenshots against the supplied reference and correct demonstrated defects.
- [ ] Run `git diff --check`; inspect staged and unstaged diffs, confirm only Task 1.8H files are included, and verify the two user PNGs remain untouched/untracked.
- [ ] Commit the verified task with message `feat(gamespace): refine game cards and persistent favorites`; do not push.
- [ ] Verify final commit hash and `git status --short --branch`, including any preserved unrelated files.
