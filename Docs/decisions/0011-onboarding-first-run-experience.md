# ADR 0011 — First-run onboarding outside the shell, dedicated completion flag, live permission reads

- **Status:** Accepted and implemented 2026-12-15; refined in 2.3G (2026-12-15) and 2.3H
  (2026-12-16). Complete 2026-12-16; committed locally (not pushed).
- **Date:** 2026-12-15
- **Deciders:** ARVEX project owner
- **Builds on:** ADR 0007 (persistence strategy), ADR 0008 (navigation strategy), ADR 0010 (Home
  structure). Supersedes nothing.

## Context

Task 2.3A approved a research and UX plan (`Docs/superpowers/specs/2026-12-15-onboarding-research-and-ux-plan.md`)
and the owner approved that plan plus a four-screen visual reference. The reference also carried three
things the build must not copy: a fake `62%` progress number, a fake `24` game count with `+19`, and a
Notifications card claiming "Granted" with no check behind it. Android permission truth is also
easy to get wrong: Usage Access is an AppOps state, not a runtime grant; overlay access is only
readable through `Settings.canDrawOverlays()`; notifications have no runtime switch below API 33.

The app must also not regress for existing users: anyone upgrading with favorites, add/hide
decisions, or launch history has already used ARVEX and must never be forced through first-run
setup.

## Decision

### 1. Four steps, outside the adaptive shell

Onboarding is one feature (`feature/onboarding/`) with four internal steps — Welcome, Optional
setup, Getting ready, Ready — driven by a step enum in the ViewModel, not by NavController
destinations. The five-destination shell (Home, Game Space, Portal, Store, Tools) and its single
`NavHost` are untouched. A fresh install composes onboarding instead of the shell, with no bottom
bar and no rail; finishing swaps the first composition for Home. There is no onboarding back-stack
entry to pop.

The reference layout is adapted, not copied: step bars, skip actions, pill primary buttons, status
pills, and a real icon shelf with a remainder count on Ready are kept; neon glow, gradients, fake
progress, fake counts, and unchecked "Granted" badges are dropped.

### 2. Dedicated `onboarding` DataStore file — flag only

Completion lives in its own `onboarding.preferences_pb` file (`onboarding_completed`,
`onboarding_completed_at`), following the existing one-file-per-feature pattern. Only the flag is
persisted. Permission states are never stored: they are live Android reads, so a revocation is seen
correctly at the next check.

### 3. Existing users skip onboarding

On first read, if the flag is absent but the user already has local data (a favorite, an add/hide
override, or launch history), onboarding completes immediately and writes the flag. A failed read
never marks anyone complete; the safe fallback is showing onboarding once.

### 4. Permission truth specification (2.3D)

- **Usage Access:** AppOps `OPSTR_GET_USAGE_STATS` → `MODE_ALLOWED` means granted;
  `MODE_IGNORED`/`MODE_ERRORED` mean not granted; otherwise (`MODE_DEFAULT`) the
  `PACKAGE_USAGE_STATS` permission check decides.
- **Overlay:** `Settings.canDrawOverlays()` is the only reliable read.
- **Notifications:** runtime permission on API 33+; `Unsupported` below that — never a guessed
  grant.
- Settings deep links are opened only when Android resolves them (`resolveActivity` or a non-empty
  `queryIntentActivities`); otherwise the UI says settings are unavailable. Notifications never
  opens a settings screen during onboarding: ARVEX owns no notification feature yet, and a future
  feature asks in context. In the final 2.3G UI, onboarding shows no grant buttons at all: each
  card states `Setup later` (Usage Access, overlay, notifications) or `Coming soon` (Advanced
  device tools), and the guarded Settings helpers stay in `SystemSettingsIntents.kt` for Tools.
- Live permission states are still read and re-read on every resume via `LifecycleResumeEffect`,
  so returning from Android Settings shows the fresh truth. The live reads are kept for the
  future Tools screen; the onboarding UI does not claim a grant the user cannot perform there.
- **No permission is declared** for Task 2.3: neither `PACKAGE_USAGE_STATS` nor
  `SYSTEM_ALERT_WINDOW`. The reads above work undeclared; the declarations (and their Play policy
  obligations) arrive only with the feature that needs them.

### 5. Preparation is honest, not animated (2.3E)

Preparation runs the app's real first reads exactly once through the shared repositories: favorites
and overrides, launch history, the installed-game library (`refresh()` + collect), and one device
snapshot whose six metric fields produce a real "N of 6 readings available" count. There is no
percentage bar. A zero-game scan is a real result, distinct from a failed scan, and both are worded
honestly. Skip stops waiting; the shared library keeps its normal lifecycle for Home. Ready shows
real discovered icons through the shared `ArvexIconTile` used by Home (full-bleed artwork), up to
five plus a `+N` pill. The Ready subtitle "Your game library is ready." appears only when
discovery answered; failed or skipped scans show honest alternatives
(`onboardingReadySubtitleKind`). Summary rows show a success check only when that row really
succeeded and a warning icon otherwise. Preparation rows use small outlined 24 dp indicators, not
large filled successes.

### 6. Gate reads the flag, not the collected state

`ArvexRoot` decides from a direct `observeCompletion().first()` read. Deciding from the collected
state races its `initialValue` (also "not completed") and can show onboarding to a completed user
on relaunch — this happened once on device during verification and is covered by the re-read rule.

### 7. Final UI/UX refinement (2.3G)

- **Root cause of the system-bar overlap:** onboarding renders outside
  `ArvexAdaptiveNavigation`'s Scaffold, which normally applies window insets. `OnboardingScreen`
  called `ArvexScreenScaffold` without `windowInsets`; that parameter defaults to
  `WindowInsets(0, 0, 0, 0)`. With `enableEdgeToEdge()`, content therefore drew under the status
  bar, cutout and navigation/gesture bar.
- **Inset fix:** onboarding now passes `windowInsets = WindowInsets.safeDrawing` and
  `scrollable = false` to `ArvexScreenScaffold`. Insets are applied once on the outer Box before
  the padded content; the background still paints the full window. No bar is hidden and no
  hardcoded heights are used. Home and Game Space stay inside the shell and are unchanged.
- **Step frame:** each step has a scrollable content area and a fixed bottom action bar. In one
  column the content is vertically centered when it fits and scrolls when it does not. In two
  columns (left: brand/heading/intro; right: cards/setup/results) each column scrolls on its own.
  Actions are width-limited to 480 dp and aligned end in two-column mode.
- **Two-column rule (`OnboardingLayout.kt`):** `onboardingUsesTwoColumns(width, height, fontScale)`
  needs width >= 600 dp, height >= 320 dp and font scale <= 1.3. Portrait, short windows and
  large font scales fall back to one scrollable column. The test tag
  `arvex.onboarding.two_column` marks the two-column body.
- **Copy and actions:** Welcome keeps the brand lockup, “Beyond Games”, the three feature rows
  with the exact approved descriptions, `Coming soon` pills on Performance Center and Game Bar,
  and the offline note. Optional setup cards use the approved descriptions and `Setup later` /
  `Coming soon` pills; there are no grant actions and no duplicate Skip (the top step bar has back
  and three bars only; the bottom row has `Skip for now` + `Continue`). Preparation subtitle is
  exactly “Preparing your game library and checking device compatibility.”, shows `Skip` only
  while a read is running and `Continue` after completion, and never shows a success check for a
  failed/unavailable row. Ready keeps the completion badge, `You're ready to play`, the
  conditional subtitle, real game count, library setup status and device check status, the real
  icon shelf, and the exact note “You can manage optional features in Tools.”.

### 8. Final refinement (2.3H)

- **Conditional optional setup:** `OnboardingStep` still has four values, but the visible steps
  come from `onboardingVisibleSteps(permissions)` (`OnboardingLayout.kt`). Optional setup
  (Permissions) is included only when at least one row is `actionable`.
  `OnboardingPermissionRow.actionable` is true only when the kind is in `actionablePermissions`
  (an `OnboardingViewModel` constructor and `factory` parameter, default `emptySet()`) and the
  live state is `NotGranted`. Production has no implemented feature that consumes these
  permissions, so production runs three visible steps: Welcome → Getting ready → Ready. When a
  future feature supplies actionable permissions, the same code runs four: Welcome → Optional
  setup → Getting ready → Ready. The reusable optional-setup implementation is kept and covered
  by controlled tests; nothing was removed.
- **Visible-step navigation and progress:** the ViewModel moves between adjacent visible steps
  (`nextStep` / `previousStep`); when a permission re-read hides the current step, it advances
  to the next visible step. The step bar uses `onboardingStepProgress(steps, step)` →
  `(barIndex, barCount)`. No navigation index or progress segment count is hardcoded. Progress
  semantics expose the real visible position (`Step X of Y` plus `ProgressBarRangeInfo`).
- **Welcome:** logo 48 → 64 dp (+33%); artwork and proportions are kept. Vertical balance uses
  centering instead of fixed spacers, so the excess empty space is reduced. Features,
  `Coming soon` pills, offline note and the dark-crimson design are kept.
- **Landscape and short windows:** the two-column rule is unchanged. `onboardingUsesCompactLayout(height)`
  (height < 420 dp) reduces decorative spacing and card padding, uses compact feature cards and a
  56 dp Ready badge instead of 72 dp, and `onboardingShelfTileSize(height)` = height × 0.16 clamped
  to 48–76 dp sizes the discovered-games shelf. Primary actions keep the 480 dp cap in the fixed
  bottom bar. Scrolling is kept, actions never cover content, touch targets stay ≥ 48 dp, and no
  text size is reduced.
- **Preparation and Ready truth:** `PrepStepState.Partial` marks a device check that answered with
  some readings unavailable; its preparation row shows a warning icon. The Ready device row is a
  success only when `availableCount == totalCount > 0`; a partial check shows a warning tag and
  the explicit “N of M readings available” wording, so a success never implies every reading is
  supported.
- **Plurals:** four onboarding count strings (`onboarding_prep_games_done`,
  `onboarding_prep_device_done`, `onboarding_ready_games_found`, `onboarding_ready_device`) are
  Android `<plurals>` (`one` / `other`) read with `pluralStringResource`, with no lint
  suppression. The four `PluralsCandidate` warnings from 2.3G are resolved.

### 9. Vocabularies

- Domain: `OnboardingRepository`, `OnboardingCompletion`,
  `shouldCompleteOnboardingImmediately`, `PermissionStatusSource`, `PermissionKind`,
  `PermissionState` (`Granted` / `NotGranted` / `Unsupported` / `Unavailable`) in
  `core/domain/OnboardingState.kt`; `DataStoreOnboardingRepository` and
  `AndroidPermissionStatusSource` in `core/data/onboarding/`.
- UI: `on.path` — no new routes, no new dependencies, no manifest changes.

## Verification (2026-12-15, after 2.3G)

- Unit tests: 289 passed, 0 failures (281 after 2.3F; +8 in `OnboardingLayoutTest`: layout rule,
  Ready subtitle rule, preparation-running rule).
- Instrumented tests: 208 passed, 0 failures (202 after 2.3F; +6 onboarding screen tests) on Nothing
  A069 (Android 17 / API 37).
- Lint: 0 errors, 22 warnings (18 at the 2.3F baseline; +4 `PluralsCandidate` for the new count
  strings; two earlier `UseKtx` warnings in `SystemSettingsIntents.kt` fixed).
- `:app:assembleDebug` and install pass. Device-verified on Nothing A069: fresh install → Welcome
  → Get Started → Optional setup (Setup later ×3, Coming soon) → `Skip for now` → Preparation
  (4 games found, 5 of 6 readings) → Ready (real icons, `Your game library is ready.`) → Enter
  ARVEX → Home; `onboarding.preferences_pb` holds the flag; relaunch skips onboarding; back button
  from Optional setup returns to Welcome and from Ready returns to Preparation; Game Space opens
  with 4 games. All 16 screenshots reviewed against the Unslop audit (dark/crimson, no glow or
  gradients, nothing under system bars). Device settings restored (font scale 1.0, rotation lock 0).
- Screenshots (4 screens × portrait normal, landscape normal, portrait 200%, landscape 200%):
  `verification screenshots excluded from public history/` (16 files). 2.3F set remains in
  `verification screenshots excluded from public history/`.

### 2.3H (2026-12-16)

- Unit tests: 296 passed, 0 failures, 0 errors (289 after 2.3G; +7 including 3-screen and
  4-screen flow, actionable/hidden step, granted-not-actionable, compact/shelf helpers, step-bar
  and plural checks).
- Lint: 0 errors, 18 warnings (back to the pre-onboarding baseline; the four onboarding
  `PluralsCandidate` warnings are gone without suppression; two pre-existing Game Space plural
  warnings remain).
- `:app:assembleDebug`: success.
- Instrumented tests: 210 passed, 0 failures, 0 errors, 0 skipped (208 after 2.3G) on Nothing
  A069 (Android 17 / API 37), including 12 `OnboardingScreenTest` cases (3-screen and 4-screen
  optional setup, step bar `Step 1 of 2` / `Step 2 of 2`, plurals, partial device check warning
  vs full 6 of 6 success, game icon descriptions, compact and two-column windows).
- Device flow on a fresh install (`pm clear`) on Nothing A069: Welcome → Get Started → Getting
  ready (Step 1 of 2; 4 games found, 5 of 6 device readings available) → Continue → Ready
  (Step 2 of 2; “You're ready to play”; “Your game library is ready.”; 4 games found; Library
  setup complete; “Device check: 5 of 6 readings available” with a warning tag, no success check;
  4 real game tiles with names as content descriptions) → Enter ARVEX → Home. Optional setup did
  not appear (3-screen production flow). Back from Ready returned to Getting ready (Step 1 of 2,
  Continue). `files/datastore/onboarding.preferences_pb` was written; force-stop + relaunch
  opened Home directly.
- Landscape normal (2720×1224): two columns, compact spacing, content fit without scrolling; the
  56 dp Ready badge and the shelf tiles fit. Portrait 200%: Welcome scrolls with a fixed Get
  Started, preparation and Ready fit with no clipping. Landscape 200%: single scrollable column;
  swipe checks reached all preparation rows (4 games found, 5 of 6 readings), the Ready summary,
  Discovered games, the 4 game tiles and the Tools note, with Enter ARVEX fixed and reachable.
- Controlled 4-screen optional setup was verified by unit tests (`OnboardingViewModelTest`) and
  the instrumented `OnboardingScreenTest` permission tests on device; no 4-screen production
  build was installed.
- TalkBack: enabled and bound (`dumpsys accessibility` showed TalkBack bound with spoken
  feedback; TalkBack and Google TTS processes ran). Shell-injected key, tap and swipe events did
  not move accessibility focus visibly on screen, and speech could not be captured. A real
  TalkBack traversal was therefore **not verified**; semantics were checked with `uiautomator
  dump` (Step 1 of 2 / Step 2 of 2, Back, game names) and the instrumented tests.
- Screenshots: `verification screenshots excluded from public history/` (12 files: 3 screens × portrait
  normal, landscape normal, portrait 200%, landscape 200%). Settings restored: `font_scale=1.0`,
  `accelerometer_rotation=0`, `user_rotation=0`, `accessibility_enabled=0`,
  `enabled_accessibility_services=null`, `wm user-rotation lock 0`.
- Report: `Docs/superpowers/specs/2026-12-16-onboarding-2.3h-refinement-report.md`.

## Consequences

- First-run experience exists without touching the shell's navigation graph, back stack, or any
  existing screen.
- Permission states can never go stale on screen because they are re-read, not stored.
- The gate's existing-user rule means upgrades are invisible to current users.

## Alternatives considered

- **Onboarding as NavController destinations inside the shell:** rejected — onboarding needs no
  bottom bar/rail, and a shell-internal start destination would complicate the five-destination
  graph and its tests.
- **Persisting permission states in the onboarding DataStore:** rejected — stale by construction.
- **Declaring `PACKAGE_USAGE_STATS` / `SYSTEM_ALERT_WINDOW` now:** rejected — no feature uses them
  yet; declarations carry Play policy duties and must arrive with their feature.
- **Requesting notifications at onboarding:** rejected — there is no notification feature to scope
  the ask to; the request belongs with the future feature, in context.
- **A synthetic progress percentage:** rejected — a number with no measurement behind it.

## Known limitations

- Verification is single-device (Nothing A069, API 37). The API < 33 notifications path
  (`Unsupported`) is covered by code and unit tests only.
- Settings-return recheck is implemented (`LifecycleResumeEffect`) but was not driven round-trip on
  device in this pass; the re-read itself is unit-tested.
- TalkBack was checked through semantics (headings, merged rows, step description, icon content
  descriptions), not with a live TalkBack traversal.
- Existing-user detection cannot see users who have no favorites, no add/hide overrides and no
  launch history; they are treated as new and see onboarding once. This is a data limit, not a
  bug.
- No permission is declared for Task 2.3, so no physical system-grant round trip was performed or
  claimed for Usage Access / overlay / notifications; the status reads and settings link guards
  are covered by unit tests only. The preparation-skip branch (Skip pressed while scanning) is
  covered by ViewModel and layout unit tests, not device-captured, because the scan finished
  before the script could tap Skip in this pass.
- Task 2.3H TalkBack traversal was not verified. The TalkBack service was enabled and bound on
  the Nothing A069, but shell-injected events did not move accessibility focus visibly and
  speech could not be captured. Semantics are covered by instrumented tests and `uiautomator
  dump` only. 2.3H device verification was done on the Nothing A069 (API 37); an earlier attempt
  on the Xiaomi 2201117PI (API 33) failed because MIUI blocks streamed adb installs and kills the
  instrumentation process.
