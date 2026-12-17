# ARVEX Task 2.3 — Onboarding implementation report (2.3B–2.3F)

**Status:** Implemented, automated tests green, device-verified. **Under review — nothing committed,
nothing pushed, Task 2.4 not started.**
**Date:** 2026-12-15 · **Device:** Nothing A069, Android 17 / API 37 (1224×2720)
**Design record:** ADR 0011 · **Plan:** `2026-12-15-onboarding-research-and-ux-plan.md` (2.3A)

## What was built

| Subtask | Deliverable |
| --- | --- |
| 2.3B Persistence | `OnboardingRepository` + `DataStoreOnboardingRepository` in a dedicated `onboarding` DataStore file (flag + timestamp only). `shouldCompleteOnboardingImmediately` skips upgraders with existing local data; a failed read never completes anyone. `ArvexRoot` gates before the shell and reads the flag directly (`.first()`), not the collected state — deciding from the collected state raced its initial value and re-showed onboarding to a completed user (found on device, fixed, covered by the rule in ADR 0011 §6). `AppContainer` gains `onboarding` + `permissionStatuses`; `LocalAppContainer` provides the container to routes. |
| 2.3C Welcome | Existing brand lockup, “Beyond Games”, three honest feature rows, offline/no-account note, crimson pill. 4 steps (Welcome, Optional setup, Getting ready, Ready) as a ViewModel enum outside the NavHost; step bars and skip actions from the reference; scaffold scrolls in landscape/200% font. |
| 2.3D Permission Setup | Live reads only. Usage Access via AppOps (permission fallback on `MODE_DEFAULT`), overlay via `canDrawOverlays()`, notifications via API 33+ runtime check (`Unsupported` below). Worded states, guarded Settings deep links (`resolveActivity` or non-empty query), notifications never linked from onboarding. Re-read on every resume (`LifecycleResumeEffect`). No permission declared. |
| 2.3E Device Preparation | Real first reads through shared repositories: preferences, history, installed-game discovery, one device snapshot (“N of 6 readings available”). No percentage. Zero games ≠ failed scan. Ready shows real discovered icons (full-bleed renderer), ≤5 plus remainder pill. |
| 2.3F Verification | Tests below, device flow, landscape + 200% screenshots, ADR 0011, roadmap/spec/architecture updates, this report. |

Reference adaptations kept: step bars, skip, pill primaries, status pills, real icon shelf.
Dropped on purpose: neon/glow/gradients beyond the flat crimson token, fake `62%`, fake `24`/`+19`,
unchecked Notifications “Granted”.

Honest extras found on device and fixed during verification:

1. A false “Settings is not available on this device.” line — the missing-check counted
   Notifications, which is deferred by design and never has a link. Scoped to the two linkable
   cards; verified gone.
2. Ready’s device row reused the bell icon; now the CPU glyph.
3. The relaunch gate race described in 2.3B.

## Test results

- **Unit: 281 passed, 0 failures** (was 266; +15 new: 4 DataStore/existing-user/repository,
  11 ViewModel — steps, live re-reads, honest preparation, skip, single completion write,
  retry-after-failure, saved-state step restore).
- **Instrumented: 202 passed, 0 failures** (was 198; +4 onboarding screen tests) on Nothing A069.
- **Lint: 0 errors, 18 warnings** — the pre-existing baseline. One new `VectorRaster`-class warning
  source (unused import in the new test) was removed by fixing the code, not by suppression.
- **`:app:assembleDebug` + install pass.** Full run: `:app:testDebugUnitTest :app:lintDebug
  :app:assembleDebug :app:connectedDebugAndroidTest` — BUILD SUCCESSFUL.

## Device verification (Nothing A069)

Fresh install → Welcome (brand lockup, “Beyond Games”) → Optional setup with real states
(Usage Access “Not granted”, overlay “Not granted”, Notifications “Not granted”, Advanced tools
explained as later-in-Tools; no fake grant anywhere) → Getting ready (“Preferences loaded”,
“Launch history loaded”, “4 games found”, “5 of 6 device readings available”) → Ready with the
four real discovered icons and honest permission lines → Enter ARVEX → Home shell
(Home/Game Space/Portal/Store/Tools). Relaunch after completion goes straight to Home (persisted
flag read from `files/datastore/onboarding.preferences_pb`). Landscape Welcome and 200% font
Welcome captured; content scrolls, nothing clips.

Screenshots: `verification screenshots excluded from public history/` —
`01-welcome-portrait.png`, `02-permissions-portrait.png`, `03-preparation-portrait.png`,
`04-ready-portrait.png`, `05-welcome-landscape.png`, `06-welcome-font200.png`.

## Changed files

New:

- `core/domain/OnboardingState.kt` — completion, existing-user rule, `PermissionKind`/`PermissionState`/`PermissionStatusSource`.
- `core/data/onboarding/{OnboardingDataStore,DataStoreOnboardingRepository,AndroidPermissionStatusSource}.kt`
- `feature/onboarding/{OnboardingUiState,OnboardingViewModel,OnboardingScreen,OnboardingRoute,SystemSettingsIntents}.kt`
- `res/drawable/arvex_icon_{activity,layers,bell,back,chevron_right}.xml` (5 new glyphs, existing style)
- Tests: `core/data/onboarding/DataStoreOnboardingRepositoryTest.kt`,
  `feature/onboarding/OnboardingViewModelTest.kt`,
  `androidTest/.../feature/onboarding/OnboardingScreenTest.kt`
- `Docs/decisions/0011-onboarding-first-run-experience.md`
- `verification screenshots excluded from public history/*.png` (6 screenshots)
- This report.

Modified:

- `app/AppContainer.kt` — `onboarding`, `permissionStatuses`, `LocalAppContainer`.
- `MainActivity.kt` — container provider + first-run gate in `ArvexRoot`.
- `res/values/strings.xml` — onboarding copy (no fabricated numbers).
- `Docs/ARVEX-Development-Roadmap.md`, `Docs/ARVEX-Feature-Specifications.md` (§4),
  `Docs/ARVEX-Architecture.md` (§18.3).

Not touched: manifest (no new permission declared), navigation graph, Home, Game Space, preferences
stores, Room activity schema, dependencies, backend (none exists).

## Known limitations

- Single-device verification (Nothing A069, API 37). The API < 33 notifications branch
  (`Unsupported`) rests on code + unit tests.
- Settings-return recheck is implemented and unit-tested but was not driven round-trip on device
  in this pass.
- TalkBack checked through semantics (headings, merged rows, step description, icon content
  descriptions), not a live traversal.
- Permissions are explained in onboarding; the features that consume them (usage views, floating
  Game Bar, notifications) arrive later and ask in context.
- Task 2.3 stays under review. Nothing is committed or pushed, and Task 2.4 has not started.
