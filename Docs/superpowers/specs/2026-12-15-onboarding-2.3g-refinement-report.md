# ARVEX Task 2.3G — Final onboarding UI/UX refinement report

**Date:** 2026-12-15
**Scope:** Task 2.3G (owner review of the 2.3F device screenshots). Task 2.3 stays under review.
No commit, no push, Task 2.4 not started.

## 1. Root cause of the system-bar overlap

Onboarding renders outside `ArvexAdaptiveNavigation`'s Scaffold, which normally applies window
insets. `OnboardingScreen` called `ArvexScreenScaffold` without `windowInsets`. That parameter
defaults to `WindowInsets(0, 0, 0, 0)`. With `enableEdgeToEdge()`, the logo, step bar, back button,
Skip and 200% landscape content therefore drew under the status bar, cutout and
navigation/gesture bar.

## 2. Corrections made

- **Insets:** `OnboardingScreen` now calls `ArvexScreenScaffold(windowInsets =
  WindowInsets.safeDrawing, scrollable = false)`. Insets apply once on the outer Box; the
  background is painted before the inset padding and still fills the window. No bar is hidden and
  no hardcoded inset heights were added. The shell, Home and Game Space were not changed.
- **Step frame:** every step has a scrollable content area and a fixed bottom action bar. Single
  column content is vertically centered when it fits and scrolls when it does not. Two-column
  mode has independent scroll columns. Actions are capped at 480 dp and end-aligned in two columns.
- **Two-column layout (`OnboardingLayout.kt`):** `onboardingUsesTwoColumns(width, height,
  fontScale)` = width >= 600 dp && height >= 320 dp && fontScale <= 1.3. Portrait, short windows
  and large fonts fall back to one scrollable column.
- **Welcome:** brand lockup below the status bar, “Beyond Games”, three features with the exact
  approved descriptions. Performance Center and Game Bar get a `Coming soon` pill (Game Space has
  none). Offline note kept. Content is vertically centered to remove the large empty gap.
- **Optional setup:** four compact cards with the exact approved descriptions and the same
  icon/title/description/pill alignment. Usage Access, Display over other apps and Notifications
  show `Setup later`; Advanced device tools shows `Coming soon`. No grant buttons or Settings
  links. No new permissions. Single bottom row: `Skip for now` + `Continue`; the duplicate Skip in
  the step bar was removed. Step bar has back + three bars only.
- **Device preparation:** subtitle exactly “Preparing your game library and checking device
  compatibility.” Real reads only, no fabricated progress or delay. Small 24 dp outlined
  indicators replace the large filled green circles. `Skip` shows only while a read is running;
  `Continue` shows after completion. Failed/unavailable reads use a warning icon and never a
  success check; unavailable preferences/history now say “Could not be read on this device”.
- **Ready:** heading “You're ready to play”; subtitle “Your game library is ready.” only when
  discovery succeeded (`onboardingReadySubtitleKind`; failed/skipped have honest alternatives).
  Summary card shows the real game count, library setup status and device check status; each row
  has a success check only when truly OK, else a warning icon. Repeated permission paragraphs were
  removed. One note: “You can manage optional features in Tools.” Icon shelf now uses the shared
  `ArvexIconTile` at the Home tile size (up to five + `+N`). Completion badge and Enter ARVEX kept.
- **Accessibility:** 48 dp minimum touch targets, visible text not color alone, headings and
  merged rows, warning/success icons paired with words. All four screens were verified in portrait
  and landscape, normal and 200% font scale.
- **Functional preservation:** DataStore file/flag, existing-user detection, gate reading `.first()`,
  ViewModel steps, real discovery/device reads, SavedStateHandle step, duplicate completion guard,
  and optional setup skippability are unchanged. `OnboardingRoute` stopped passing the removed
  Settings callbacks; `SystemSettingsIntents.kt` stays for Tools.

## 3. Changed files

- `Android/app/src/main/java/com/arvex/gaming/feature/onboarding/OnboardingScreen.kt` (rewritten)
- `Android/app/src/main/java/com/arvex/gaming/feature/onboarding/OnboardingRoute.kt`
- `Android/app/src/main/java/com/arvex/gaming/feature/onboarding/OnboardingLayout.kt` (new)
- `Android/app/src/main/java/com/arvex/gaming/feature/onboarding/OnboardingUiState.kt`
- `Android/app/src/main/java/com/arvex/gaming/feature/onboarding/SystemSettingsIntents.kt` (`toUri`)
- `Android/app/src/main/res/values/strings.xml` (onboarding copy)
- `Android/app/src/test/java/com/arvex/gaming/feature/onboarding/OnboardingLayoutTest.kt` (new)
- `Android/app/src/androidTest/java/com/arvex/gaming/feature/onboarding/OnboardingScreenTest.kt`
- Docs: ADR 0011, roadmap, feature specification §4, architecture §18.3, this report
- Screenshots: `verification screenshots excluded from public history/` (16 PNG files)

## 4. Skills actually used

Project skills read and used for this task: `unslop-anything` (with
`reference/android.md`), `arvex-design-system`, `arvex-mobile-ux`, `arvex-android-architecture`,
`kotlin-compose`, `material3-design`, `accessibility-review`, `ui-ux-pro-max`, `systematic-debugging`,
`test-driven-development`, `verification-before-completion`, `android-development`.

## 5. Exact test and verification results

| Check | Result |
| --- | --- |
| `:app:testDebugUnitTest` | 289 passed, 0 failed, 0 errors (281 before 2.3G; +8) |
| `:app:connectedDebugAndroidTest` (Nothing A069, Android 17 / API 37) | 208 passed, 0 failed, 0 errors (202 before 2.3G; +6) |
| `:app:lintDebug` | 0 errors, 22 warnings (18 at baseline; +4 `PluralsCandidate` for new count strings; 2 earlier `UseKtx` fixed) |
| `:app:assembleDebug` + `adb install -r` | Success |
| Device flow | Fresh install (`pm clear`) → Welcome → Get Started → Optional setup → `Skip for now` → Preparation (4 games found, 5 of 6 readings) → Ready → Enter ARVEX → Home |
| Completion | `files/datastore/onboarding.preferences_pb` contains `onboarding_completed` |
| Relaunch | Force-stop + launch goes directly to Home (onboarding skipped) |
| Back navigation | Optional setup → Back → Welcome; Ready → Back → Preparation (prep restarts, completes) |
| Regression | Home loads with real cards; Game Space opens with 4 games |
| Settings restored | `font_scale=1.0`, `accelerometer_rotation=0`, `user_rotation=0`, `wm user-rotation lock 0` |

Note: on the device the preparation scan finished before the script could tap `Skip` in the
preparation step, so the skipped-subtitle branch was verified by unit tests only; the flow used
real completion.

## 6. Screenshots

Folder: `verification screenshots excluded from public history/` — 4 screens × 4 configurations:

- Portrait normal: `01-welcome-portrait.png`, `01-permissions-portrait.png`,
  `01-preparation-portrait.png`, `01-ready-portrait.png`
- Landscape normal: `05-welcome-landscape.png`, `05-permissions-landscape.png`,
  `05-preparation-landscape.png`, `05-ready-landscape.png`
- Portrait 200% font: `09-welcome-portrait-font200.png`, `09-permissions-portrait-font200.png`,
  `09-preparation-portrait-font200.png`, `09-ready-portrait-font200.png`
- Landscape 200% font: `13-welcome-landscape-font200.png`, `13-permissions-landscape-font200.png`,
  `13-preparation-landscape-font200.png`, `13-ready-landscape-font200.png`

All 16 were reviewed. The Unslop audit found one real issue — the Welcome `Coming soon` pill shared
the title row and forced “Performance Center” to wrap badly at 200% — which was fixed by moving
the pill below the description, rebuilt, and re-captured. Final review: no neon, glow, gradients
or clutter; the dark/crimson design is kept; nothing overlaps system bars; no fake data.

## 7. Remaining limitations

- Existing-user detection cannot detect a user who has no favorites, no add/hide overrides and no
  launch history; that user is treated as new and sees onboarding once.
- No permission is declared for Task 2.3, so no physical system-grant round trip was performed or
  claimed for Usage Access / overlay / notifications. Their reads and Settings link guards are
  unit-tested only.
- Single-device verification (Nothing A069). API < 33 notifications branch is unit-tested only.
- TalkBack was checked through semantics, not a live traversal.
- Lint still reports 22 warnings (pre-existing dependency/icon warnings plus 4 plural suggestions).

## 8. Git status

Task 2.3 remains uncommitted. No commit, push or new task was made.
