# Task 1.8K — Game launching and management

**Status:** Completed and approved 2026-12-13. Committed as
`feat(gamespace): implement native game launching and management`.

Baseline: `c918202` (Task 1.8J, approved and committed).

## Scope

1. Launch architecture (new, small):
   - `core/domain/GameLaunch.kt`: `GameLaunchTarget`, typed `GameLaunchOutcome`, per-platform
     `PlatformGameLauncher`, and `DefaultGameLauncher` that routes by `PlatformId` and returns
     `UnsupportedPlatform` when no launcher is registered.
   - `core/data/game/AndroidGameLauncher.kt`: native Android launch with live package checks
     (installed, enabled, resolvable target) and typed failures.
   - `core/data/game/GameManagementIntents.kt`: app-details and system-uninstall intents, kept out
     of the domain and built without launching anything.
   - `AppContainer.gameLauncher` wires the Android launcher.
2. ViewModel: `launch(game)` with an in-flight guard and a short per-request cooldown, typed
   failure messages, management selection (`managementGame`), hide closing the sheet.
3. Screen: single tap launches, long press opens the management sheet, favourite control stays
   independent, hide confirmation dialog, package-change refreshes and system uninstall result.
4. Tests: routing/outcome unit tests, ViewModel launch and management tests, Compose tests for
   tap/long-press/sheet/dialog/accessibility, intent factory tests, controlled launch-failure
   screenshot.
5. Docs: architecture §12.4, feature spec, roadmap.

## Non-goals

Launch history, playtime, Usage Access, Game Bar, Performance Center, external platform launching,
artwork, Home redesign, new dependencies.

## Android limits recorded

- A dispatched intent only proves Android accepted the request.
- Uninstall needs the system dialog; the app never removes packages itself.
- `REQUEST_DELETE_PACKAGES` is required, or the package installer closes its confirmation at
  once. This was found in the final device pass (logcat: `Uid … does not have
  REQUEST_DELETE_PACKAGES`). It is a normal install-time permission, adds no runtime prompt, and
  does not allow a silent delete.
- App details and uninstall can be unavailable on restricted apps; both are caught and reported.

## Final verification (2026-12-13, Nothing A069, Android 17 / API 37)

Used a disposable test game (`com.arvex.testgame`) so no personal app was touched.

- App info opened the real system app-details page for Among Us.
- Uninstall: system dialog from the app; Cancel kept the package and sheet; Confirm removed it and
  refreshed the library from 4 to 3 games.
- Favorites survived the uninstall, and the override store was not cleared.
- Package-change refresh: reinstall while ARVEX was open restored the card and its favorite state;
  removal removed the card.
- Hide and restore: confirmation copy, card removed, app stayed installed, Add games restored it
  and cleared the hidden entry.
- Search and sort survived a real Silver Palace launch and return.
- Favorite and long-press interactions never started a game.
- 1.30 font scale in portrait showed all five actions; landscape scrolling reached Uninstall game.
- Duplicate prevention uses `System.nanoTime()` in the ViewModel and is unit-tested.

Counts after the correction: 175 unit tests, 155 instrumented tests, 0 lint errors, 18 lint
warnings. The disposable package was removed afterwards; the device library is back to three games.
