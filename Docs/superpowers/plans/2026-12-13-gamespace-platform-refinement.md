# Task 1.8J — Game Space UI and Platform Architecture Refinement

Baseline: checkpoint `98a920f` (Tasks 1.8H–1.8I, approved and committed before this plan).

## Scope
1. Header: title + compact Add (+) only, overflow kept solely for Refresh (preserves library refresh,
   §10). Remove Back (Game Space is a top-level destination), header search, source menu.
2. Platform architecture (new, minimal):
   - `core/domain/GamePlatform.kt`: `PlatformId`, `GamePlatform`, `AvailablePlatform`,
     `PlatformIntegration`, `GamePlatformRegistry`, pure selected-platform fallback resolution.
   - `core/data/platform/`: `AndroidPlatformIntegration` (always visible/configured) and
     `DefaultGamePlatformRegistry` (observable; visible = always-visible or configured; reacts to
     configuration counts and register/unregister).
   - `AppContainer.gamePlatforms` via manual DI. Android count is derived in the ViewModel from the
     real library scan; integration counts pass through the registry. No other platform implemented.
3. UI state/ViewModel: remove `GameSpaceTab`/`GameSpaceSource`; add platform selection with Android
   fallback, `favoritesOnly` filter (composes with availability), keep search/sort/favorites state.
4. Screen: horizontally scrollable platform selector (real counts only, unconfigured hidden),
   rounded search with independent filter icon, favorites filter in the sheet, `GridCells.Adaptive`
   (100 dp minimum card width — verified on A069 and width tests), 3:4 title-less cards with the
   launcher icon fitted inside a centered circular container and the game name as accessibility
   label, pinned sort-only row with dropdown indicator.
5. Tests: registry unit tests (visibility, exclusion, removal, fallback), ViewModel platform +
   favorites-filter tests, updated screen tests (header, selector, adaptive columns, circular
   fallback, accessible names); run unit/build/lint/connected separately; A069 portrait+landscape
   screenshots.
6. Docs: architecture §12.3 addendum, refinement design doc, feature spec/progress status.

## Outcome (2026-12-13)

Completed and committed locally with `feat(gamespace): finalize adaptive library UI and platform
registry`. Final scope differs from the first draft in three approved ways: the header has no
overflow (Refresh lives in the filter sheet), cards use the approved two-tone design with a visible
name (3:4 applies to the media area only), and compact-height landscape shares one controls row
instead of stacking. Verified baseline: 164 unit tests, 141 instrumented tests on A069, zero lint
errors, debug build and installation successful. Screenshots and reference images stay untracked
review assets.
