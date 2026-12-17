# ARVEX Task 2.3H — Final onboarding refinement report

**Date:** 2026-12-16
**Scope:** Task 2.3H (owner review of the 2.3G screenshots). Task 2.3 complete; committed
locally, not pushed. Task 2.4 not started. No unrelated UI redesign, no new permissions, no new
dependencies, no Shizuku, no Home / Game Space changes.

**Verification state:** unit tests, lint, debug build, the full instrumented suite, the
3-screen device flow, persistence/relaunch, back navigation and 12 screenshots pass on the
Nothing A069 (Android 17 / API 37). A real TalkBack traversal was attempted but not verified
(see §5). Details below.

## 1. Changes and rationale

### Conditional optional setup (visible steps from real state)
- `OnboardingPermissionRow` gets `actionable`. `OnboardingViewModel` gets an
  `actionablePermissions` constructor and `factory` parameter (default `emptySet()`). A row is
  actionable only when its kind is in that set **and** the live state is `PermissionState.NotGranted`.
- `onboardingVisibleSteps(permissions)` (`OnboardingLayout.kt`) builds the visible step list:
  Welcome; Optional setup only when any row is actionable; Getting ready; Ready.
- Production has no implemented feature that consumes these permissions, so production runs the
  three-screen flow Welcome → Getting ready → Ready. When a future feature passes actionable
  permissions, the same code runs the four-screen flow (Welcome → Optional setup → Getting ready
  → Ready). The reusable optional-setup UI, live reads and guarded Settings links are kept;
  nothing was deleted.
- When a permission re-read hides the current step, the ViewModel advances to the next visible
  step. Back/forward and Skip/Continue use adjacent visible steps (`nextStep` / `previousStep`),
  not fixed indices.
- The step bar uses `onboardingStepProgress(steps, step)` → `(barIndex, barCount)`: two bars in
  the production flow, three when optional setup is shown. Progress semantics expose `Step X of
  Y` and `ProgressBarRangeInfo`. No hardcoded 3/4 count or index remains.

### Welcome
- Original ARVEX logo increased from 48 dp to 64 dp (+33%), same artwork and proportions.
- Vertical balance uses centering in the scrollable content area instead of fixed spacers; the
  excess empty space is reduced. Features, `Coming soon` pills, offline note and dark-crimson
  design are kept.

### Landscape and short windows
- Two-column layout rule unchanged (`width >= 600.dp && height >= 320.dp && fontScale <= 1.3f`).
- `onboardingUsesCompactLayout(height)` (height < 420 dp): reduced decorative spacing and card
  padding, compact feature cards, 56 dp Ready badge (72 dp otherwise).
- `onboardingShelfTileSize(height)` = height × 0.16, clamped to 48–76 dp, adapts the
  discovered-games shelf to short windows.
- Primary actions keep the 480 dp cap in the fixed bottom bar; scrolling is kept; action bars
  never cover content; touch targets stay ≥ 48 dp; no text size is reduced.

### Preparation and Ready truth
- `PrepStepState.Partial` marks a device check that answered with some readings unavailable; the
  preparation device row shows a warning icon, not a success check.
- The Ready device row uses `ok` only when `totalCount > 0 && availableCount == totalCount`. A
  partial result shows a warning tag and the explicit “N of M readings available” text.
- Zero-game, failed-discovery and skipped-preparation states keep their honest wording from 2.3G.

### Lint plurals
- `onboarding_prep_games_done`, `onboarding_prep_device_done`, `onboarding_ready_games_found`
  and `onboarding_ready_device` are Android `<plurals>` (`one` / `other`), read with
  `pluralStringResource`. No suppression, no unrelated refactor.

## 2. Changed files

- `Android/app/src/main/java/com/arvex/gaming/feature/onboarding/OnboardingLayout.kt`
- `Android/app/src/main/java/com/arvex/gaming/feature/onboarding/OnboardingUiState.kt`
- `Android/app/src/main/java/com/arvex/gaming/feature/onboarding/OnboardingViewModel.kt`
- `Android/app/src/main/java/com/arvex/gaming/feature/onboarding/OnboardingScreen.kt`
- `Android/app/src/main/res/values/strings.xml`
- `Android/app/src/test/java/com/arvex/gaming/feature/onboarding/OnboardingLayoutTest.kt`
- `Android/app/src/test/java/com/arvex/gaming/feature/onboarding/OnboardingViewModelTest.kt`
- `Android/app/src/androidTest/java/com/arvex/gaming/feature/onboarding/OnboardingScreenTest.kt`
- Docs: `Docs/decisions/0011-onboarding-first-run-experience.md`,
  `Docs/ARVEX-Development-Roadmap.md`, `Docs/ARVEX-Feature-Specifications.md` §4,
  `Docs/ARVEX-Architecture.md` §18.3, this report
- Screenshots: `verification screenshots excluded from public history/` (12 PNG files)

Not changed: `OnboardingRoute.kt` (calls `factory` with the default empty actionable set),
Home, Game Space, the shell, manifest, dependencies.

## 3. Skills and tools actually used

- Project skills read and used: `unslop-anything`, `arvex-design-system`, `arvex-mobile-ux`,
  `arvex-android-architecture`, `kotlin-compose`, `material3-design`, `accessibility-review`,
  `ui-ux-pro-max`, `systematic-debugging`, `test-driven-development`,
  `verification-before-completion`, `code-review`.
- Tools: Gradle wrapper (`testDebugUnitTest`, `lintDebug`, `assembleDebug`,
  `connectedDebugAndroidTest`), Android SDK `adb` (`install`, `shell`, `screencap`, `input`,
  `uiautomator dump`, `logcat`), file edit tools.
- MCP servers: **none used.** No external service was needed.

## 4. Unit test and static checks (exact)

| Check | Result |
| --- | --- |
| `:app:testDebugUnitTest` | 296 passed, 0 failed, 0 errors (289 after 2.3G) |
| `:app:lintDebug` | 0 errors, 18 warnings (22 after 2.3G; the four onboarding `PluralsCandidate` warnings are gone; only the two pre-existing Game Space plural warnings remain) |
| `:app:assembleDebug` | Success; `app-debug.apk` built |

Fresh finalization check (2026-12-16, same implementation, with the unrelated launcher icon
changes present in the working tree): 296 unit tests pass, 0 failures; debug build succeeds;
lint 0 errors / 20 warnings. The extra warnings relative to the 18 baseline are resource
warnings from those unrelated launcher icon changes, not from Task 2.3; no onboarding plural
warning remains.

New/updated tests cover: 3-screen production flow and 4-screen flow with actionable permissions;
hidden step advance after a permission re-read; granted permission is not actionable; compact,
shelf-size, visible-step and step-progress helpers; step bar `Step 1 of 2`, `Step 2 of 2` and
`Step 1 of 3`; plural “1 game found” / “2 games found”; game icon content description; partial
device result shows warning, full 6 of 6 shows success.

## 5. Instrumented and device verification (exact)

Device: Nothing A069, Android 17 / API 37, 1224×2720 @ 480 dpi. (The Xiaomi 2201117PI that was
connected earlier could not run instrumentation: MIUI rejects Gradle's streamed install with
`INSTALL_FAILED_USER_RESTRICTED` and killed the test process with `ProcessSceneCleaner`; its
partial run reached 31 passes and 1 failure — `AppContainerGameLibraryTest` expects
`com.innersloth.spacemafia` installed — and never reached the onboarding tests. All results
below are from the Nothing A069.)

| Check | Result |
| --- | --- |
| `:app:connectedDebugAndroidTest` | **210 passed, 0 failed, 0 errors, 0 skipped** (208 after 2.3G). Result XML: `Android/app/build/outputs/androidTest-results/connected/debug/TEST-A069 - 17.xml`. Includes 12 `OnboardingScreenTest` cases: `welcome_showsBrandFeaturesAvailabilityAndGetStarted`, `optionalSetup_hasNoSettingsLinkAction`, `compactWindow_usesSingleScrollableColumn`, `ready_found_showsReadySubtitleSummaryAndEnters`, `ready_fullDeviceReadings_marksDeviceCheckOk`, `ready_withGames_showsCountAndShelf`, `preparation_showsSkipOnlyWhileRunning`, `wideShortWindow_usesGenuineTwoColumns`, `ready_failedScan_doesNotClaimReadyLibraryOrChecks`, `ready_multipleGames_usesPluralCount`, `preparation_finished_showsOnlyContinueAndNeverSuccessForFailure`, `permissions_showsHonestSetupLaterStatesAndSingleSkip`. |
| 3-screen production flow (fresh install, `pm clear`) | Welcome → Get Started → Getting ready (`Step 1 of 2`; 4 games found; 5 of 6 device readings available) → Continue → Ready (`Step 2 of 2`; “You're ready to play”; “Your game library is ready.”; 4 games found; Library setup complete; “Device check: 5 of 6 readings available” with a warning tag and no success check; 4 real game tiles with names as content descriptions) → Enter ARVEX → Home. Optional setup did not appear. |
| Back navigation | Ready → Back → Getting ready (`Step 1 of 2`, Continue shown). |
| Completion persistence and relaunch | `files/datastore/onboarding.preferences_pb` exists after Enter ARVEX; force-stop + `am start` opens Home directly (no onboarding). |
| Landscape normal (2720×1224) | Two columns; compact spacing; all essential content fits without scrolling; 56 dp Ready badge; 4 shelf tiles fit. |
| Portrait 200% font | Welcome scrolls with fixed Get Started; preparation and Ready fit without clipping; `Enter ARVEX` accessible. |
| Landscape 200% font | Single scrollable column; swipe checks reached all preparation rows (4 games found, 5 of 6 readings), the Ready summary, Discovered games, the 4 tiles and the Tools note; Enter ARVEX stays fixed and reachable. |
| Controlled 4-screen optional setup | Covered by unit tests (`OnboardingViewModelTest`) and the instrumented `OnboardingScreenTest` permission and optional-setup tests on device. No separate 4-screen production build was installed. |
| TalkBack traversal | **Not verified.** TalkBack was enabled and bound (`dumpsys accessibility` showed TalkBack with spoken feedback; TalkBack and Google TTS processes ran). Shell-injected key, tap and swipe events did not move accessibility focus visibly on screen, and speech output could not be captured. Semantics were checked with `uiautomator dump` (`Step 1 of 2` / `Step 2 of 2`, Back, game names) and the instrumented tests. |
| Settings restore | `font_scale=1.0`, `accelerometer_rotation=0`, `user_rotation=0`, `accessibility_enabled=0`, `enabled_accessibility_services=null`, `wm user-rotation lock 0`. |

## 6. Screenshots

Folder: `verification screenshots excluded from public history/` — 3 screens × 4 configurations:

- Portrait normal: `01-welcome-portrait.png`, `01-preparation-portrait.png`,
  `01-ready-portrait.png`
- Landscape normal: `05-welcome-landscape.png`, `05-preparation-landscape.png`,
  `05-ready-landscape.png`
- Portrait 200% font: `09-welcome-portrait-font200.png`,
  `09-preparation-portrait-font200.png`, `09-ready-portrait-font200.png`
- Landscape 200% font: `13-welcome-landscape-font200.png`,
  `13-preparation-landscape-font200.png`, `13-ready-landscape-font200.png`

All 12 were reviewed. Portrait and landscape normal show the larger logo, centered layout,
compact two-column landscape, partial device check as a warning, and the honest Ready summary.
The first landscape-200% preparation shot had a system heads-up notification over it and was
retaken clean. No app content overlaps system bars or the action bar.

## 7. Remaining limitations and deviations

- TalkBack traversal is not verified (see §5). This is a limitation of the automated input on
  this device, not a claim that TalkBack is broken.
- The 4-screen optional-setup flow is verified through injected test permissions (unit and
  instrumented tests), not through a production device build, because no permission is
  actionable in production yet.
- No permission is declared, so no physical grant round trip is possible.
- Existing users with no favorites, overrides or history cannot be detected and see onboarding
  once.
- Lint baseline: 2 pre-existing Game Space `PluralsCandidate` warnings remain (out of scope).
- Device deviation: the Xiaomi 2201117PI (API 33) could not run instrumentation; the final
  instrumented and device checks used the Nothing A069 (API 37), the same device as 2.3G.

## 8. Git status

Task 2.3 is committed locally as `feat(onboarding): implement adaptive first-run experience`.
Not pushed. Task 2.4 not started.
