# Task 2.3A — Onboarding research and UX plan

**Status:** Research and design proposal for owner approval. No production code is included.
Task 2.2 is complete and committed as `a7b6c5c3b8476867f84597e868c7e4e97aae4118`.
Task 2.3B has not started.

Labels used in this document:

- **Verified fact** — checked in the current code or in official Android documentation.
- **Recommendation** — a proposal that still needs owner approval.
- **Assumption** — a point that is not yet verified.

## 1. Current project readiness

Verified facts from the current code and manifest:

- `HEAD` is `a7b6c5c3b8476867f84597e868c7e4e97aae4118`
  (`feat(home): implement adaptive gaming dashboard and performance overview`).
- The manifest declares only one permission: `REQUEST_DELETE_PACKAGES`.
  It is a normal install-time permission. It has no runtime prompt and it does not
  allow a silent uninstall. It exists so the system package installer shows its
  own confirmation dialog.
- Package visibility uses one narrow `<queries>` block:
  `ACTION_MAIN` + `CATEGORY_LAUNCHER`. This is a manifest declaration, not a
  runtime permission. `QUERY_ALL_PACKAGES` is not used.
- No code currently uses Usage Access, overlay permission, notification
  permission, foreground services, or battery optimization exemptions.
- Game discovery already works without any permission:
  `AndroidInstalledGameDiscovery` and `LauncherAppQuery` run the single launcher
  query behind `GameLibraryRepository`.
- Recently Played tracks only launches started through ARVEX, through
  `ActivityRecordingGameLauncher` and the Room activity database. It does not
  need Usage Access.
- Preferences use DataStore Preferences, one file per feature
  (`user_game_overrides`, `game_favorites`). There is no general settings store yet.
- State flows through `AppContainer` (manual dependency injection) into
  ViewModels, then to immutable UI state. Screens collect state with
  `collectAsStateWithLifecycle`.
- `MainActivity` shows `ArvexRoot`, which owns the single `NavHost` with the five
  approved destinations. There is no start destination switch yet.
- Performance data already has a per-metric capability model:
  `MetricReading.Available` / `MetricReading.Unavailable(reason)`.
  Task 2.4 can reuse this model instead of inventing a second one.

Readiness conclusion: the app is ready for onboarding planning. Discovery,
preferences, history, and capability reads all exist and can be reused.
No new dependency or Gradle module is needed for onboarding.

## 2. Android permission research

### 2.1 Usage Access (`PACKAGE_USAGE_STATS`)

- **Verified fact:** Declaring `android.permission.PACKAGE_USAGE_STATS` in the
  manifest states the intention to use `UsageStatsManager`. The user still must
  grant access in Android Settings. The permission cannot be requested with a
  runtime dialog.
  Source: <https://developer.android.com/reference/android/app/usage/UsageStatsManager>
- **Verified fact:** The permission was added in API level 23. ARVEX has
  `minSdk` 29, so no version guard is needed for the constant itself.
  Source: <https://developer.android.com/reference/android/Manifest.permission>
- **Verified fact:** Check the current status with `AppOpsManager`:
  `checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, uid, packageName)` and
  compare the result with `MODE_ALLOWED`. When the mode is `MODE_DEFAULT`,
  fall back to `checkCallingOrSelfPermission(PACKAGE_USAGE_STATS)`.
  Source: <https://developer.android.com/reference/android/app/AppOpsManager>
- **Verified fact:** Open the setting with
  `Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)`. A matching activity may not
  exist on every device, so the call must be guarded.
  Source: <https://developer.android.com/reference/android/provider/Settings>
- **Verified fact:** Apps may declare an activity with category
  `USAGE_ACCESS_CONFIG` and a reason string that Android shows in Settings.
  This is optional but recommended.
  Source: <https://developer.android.com/reference/android/provider/Settings>
- **Verified fact:** Methods that return only the calling app's own data
  (`getAppStandbyBucket`, `queryEventsForSelf`) do not need the permission.
  System-wide usage of other apps does need it.
- **Revocation:** The user can revoke Usage Access in Settings at any time.
  `UsageStatsManager` calls then return empty or partial data. ARVEX must check
  the status again whenever it matters and show the "not granted" state.
- **Privacy:** Usage Access reads which apps run and when. This is sensitive
  behavioral data. It must stay on the device and must never be uploaded.
- **Google Play:** `PACKAGE_USAGE_STATS` is a sensitive permission. Google Play
  requires a clear declaration of the core use case and a prominent disclosure
  before the user grants it. This needs a policy check before any release that
  declares the permission. **Assumption:** the exact current declaration form
  still needs verification at release time.
- **OEM:** Some manufacturers change the Settings path or label. The intent
  still resolves on stock Android; the screen layout varies.
- **Recommendation:** Do **not** request Usage Access in onboarding at all.
  Installed-game discovery and ARVEX launch history work without it.
  Usage Access would only add future "system-wide recently played" value.
  That feature is not approved and must not be promised. If it is ever built,
  request it in context, with its own disclosure, in a later task.

### 2.2 Display over other apps (`SYSTEM_ALERT_WINDOW`)

- **Verified fact:** Since API level 23, an app cannot draw over other apps
  unless it declares `SYSTEM_ALERT_WINDOW` and the user grants it.
  Check with `Settings.canDrawOverlays(context)`.
  Source: <https://developer.android.com/reference/android/provider/Settings>
- **Verified fact:** Request it with `Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)`.
  Since Android 11, this intent always opens the top-level Settings screen
  where the user picks the app and enables the switch.
  Source: <https://developer.android.com/about/versions/11/privacy/permissions>
- **Verified fact:** Certain app classes (call screening role, active
  `MediaProjection` capture) are auto-granted on request. ARVEX is neither.
  Source: <https://developer.android.com/about/versions/11/privacy/permissions>
- **Verified fact:** Holding `SYSTEM_ALERT_WINDOW` is one of the exemptions
  that lets an app start a foreground service from the background. On Android 15
  and higher, a visible overlay window is also required.
  Source: <https://developer.android.com/about/versions/12/foreground-services>
- **Future use:** Only the Game Bar floating handle needs this. The Game Bar
  in-app panel must work without it.
- **Revocation:** The user can revoke it in Settings at any time. The Game Bar
  must detect the loss and fall back to the in-app panel.
- **Recommendation:** Show the overlay as an **optional future card** in
  onboarding ("Needed later for the floating Game Bar"), with a configure
  action, but do not push the user to grant it during first launch.
  The honest in-context ask belongs to the Game Bar task.

### 2.3 Notification permission (`POST_NOTIFICATIONS`)

- **Verified fact:** Android 13 (API level 33) and higher has a runtime
  permission for posting notifications, including foreground service
  notifications: `POST_NOTIFICATIONS`. Declare it in the manifest and request
  it at runtime.
  Source: <https://developer.android.com/develop/ui/views/notifications/notification-permission>
- **Verified fact:** Apps do not need `POST_NOTIFICATIONS` to start a
  foreground service, but the service must still post its notification.
  On Android 13+, if the user denies the permission, the notification is
  hidden from the shade but the service still runs.
- **Verified fact:** ARVEX targets API 37, so the runtime request path applies
  on API 33+. On API 29–32 the permission does not exist and notifications are
  allowed by default.
- **Future use:** Only future foreground services (screen capture stop control,
  Game Bar service controls) need visible notifications.
- **Recommendation:** Do not request it in onboarding. Request it in context,
  when the first feature that posts a user-visible notification is used.
  Onboarding may list it as "requested later, only if you use service controls".

### 2.4 Package visibility

- **Verified fact:** ARVEX already declares the narrow launcher `<queries>`
  block. This covers installed-game discovery. No runtime action is involved.
- **Google Play:** `QUERY_ALL_PACKAGES` is restricted and needs a declaration
  with a core-use justification. ARVEX does not need it and must not add it.
- **Recommendation:** Keep the manifest declaration unchanged. Onboarding does
  not mention package visibility to the user. The Device Preparation screen
  reports discovery results honestly, including partial visibility.

### 2.5 Foreground service requirements

- **Verified fact:** Apps targeting Android 12 (API 31) or higher cannot start
  foreground services from the background except in listed cases. Otherwise the
  system throws `ForegroundServiceStartNotAllowedException`.
  Source: <https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start>
- **Verified fact:** Apps targeting Android 14 (API 34) or higher must declare
  a foreground service type for each service and request the matching
  type-specific permission (for example `FOREGROUND_SERVICE_MEDIA_PROJECTION`
  together with `FOREGROUND_SERVICE`). Missing the type permission throws
  `SecurityException` when the service is promoted to the foreground.
  Source: <https://developer.android.com/develop/background-work/services/fgs/changes>
- **Verified fact:** Screen capture needs the `mediaProjection` type and a
  per-session user consent dialog. The notification must stay visible with a
  stop action.
- **Recommendation:** Onboarding declares and requests **no** foreground
  service permission. ARVEX has no service today. Each future service task
  declares its own type and permission with its own rationale.

### 2.6 Battery optimization restrictions

- **Verified fact:** `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` lets an app ask the
  user to exempt it from battery optimization. Google Play restricts this
  permission to apps with a core use case that truly needs it, and the request
  intent is scrutinized.
- **Verified fact:** ARVEX does no background work by default. Performance
  sampling is foreground-only and stops when Home is not observed.
- **Recommendation:** Do not request a battery exemption in onboarding.
  Revisit only if a future approved feature proves it needs background work,
  and then with a Play policy review first.

### 2.7 Shizuku

- **Verified fact:** Shizuku runs a privileged helper process, started by the
  user through ADB or root, that lets normal apps call system APIs through a
  binder bridge. Authorization is per app and can be revoked.
  Source: <https://github.com/RikkaApps/Shizuku>
- **Recommendation:** Onboarding must not ask for Shizuku. It belongs to
  Task 2.4 (privileged access foundation). Onboarding may show one honest line:
  "Advanced device tools are optional and set up later in Tools." No install
  flow, no ADB instructions in onboarding.

### 2.8 OEM background restrictions

- **Verified fact:** Some manufacturers (Xiaomi, Oppo, Vivo, Samsung, and
  others) add their own battery savers and autostart controls on top of stock
  Android. Apps can be killed in the background even when stock Android allows
  them. There is no standard API to detect or bypass these.
- **Verified fact:** Stock Android behavior already covers ARVEX today:
  foreground-only sampling, no persistent service, no work scheduled in the
  background.
- **Recommendation:** Onboarding makes no promise about OEM behavior and asks
  for no OEM-specific setting. If a future feature needs background reliability,
  that task documents the OEM limits per device family.

### 2.9 `REQUEST_DELETE_PACKAGES` (already declared)

- **Verified fact:** This is the only permission in the current manifest. It is
  a normal install-time permission, granted automatically. It only lets the
  system installer show the uninstall confirmation. ARVEX never deletes
  silently.
- **Recommendation:** Onboarding does not mention it. It needs no action and no
  user decision.

## 3. Recommended permission matrix

| Capability | API / manifest | Versions | Needed now? | Check status | Configure via | Onboarding action |
| --- | --- | --- | --- | --- | --- | --- |
| Installed-game discovery | `<queries>` launcher intent (already declared) | All supported (29+) | Yes — works today | Run discovery; report count or failure | Nothing to configure | **Prepare automatically** in Device Preparation |
| Usage Access | `PACKAGE_USAGE_STATS` (appop, not declared) | API 23+ constant; grant via Settings | No — future only | `AppOpsManager.OPSTR_GET_USAGE_STATS` | `Settings.ACTION_USAGE_ACCESS_SETTINGS` | **Defer.** Show as optional future card, no button push |
| Display over other apps | `SYSTEM_ALERT_WINDOW` (not declared) | API 23+ | No — future Game Bar only | `Settings.canDrawOverlays()` | `Settings.ACTION_MANAGE_OVERLAY_PERMISSION` | **Show as optional future card** with a configure button; default is skip |
| Notifications | `POST_NOTIFICATIONS` (not declared) | Runtime dialog on API 33+; not present below | No — future services only | `checkSelfPermission` | Runtime request in context | **Defer.** One honest line; no dialog in onboarding |
| Foreground services | `FOREGROUND_SERVICE` + type permission (not declared) | Types required on API 34+ | No service exists | N/A until a service exists | Declared per service task | **Nothing.** Not mentioned as a user action |
| Battery optimization exemption | `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (not declared) | Play-restricted | No background work | `PowerManager.isIgnoringBatteryOptimizations()` | Settings intent | **Do not request** |
| Shizuku | External app + user authorization (Task 2.4) | User-installed app | No | Task 2.4 decides | Shizuku app flow | **Do not ask.** One "set up later in Tools" line |
| System uninstall confirmation | `REQUEST_DELETE_PACKAGES` (declared) | All supported | Already granted at install | Always granted | None | **Nothing.** Not shown to the user |

Matrix rule: onboarding never requests a permission that no current feature
uses. Every card states what stays unavailable if the user skips it.

## 4. Recommended onboarding flow

**Recommendation:** Keep the four-screen shape, but merge the work so the flow
stays short:

1. **Welcome** — branding, one-line promise, three default features, Get Started.
2. **Permission Setup** — optional cards only. Nothing is required to continue.
   Each card shows the real status, its purpose, what stays unavailable when
   skipped, and a configure button when Android offers one.
3. **Device Preparation** — runs the real first discovery, loads local
   preferences and history, and reads basic capabilities through the existing
   repositories. Shows real results as they arrive.
4. **Ready to Play** — summary of the preparation result and the permission
   choices, then Enter ARVEX.

Why four screens and not three: the permission step needs its own screen
because leaving ARVEX to Android Settings and returning must be a calm,
recoverable moment. Merging it into Welcome would hide the choices.
Why not more than four: there is nothing else to teach. One welcome, one
choice screen, one preparation, one summary.

Baseline rules for the whole flow:

- No account, no network, no sign-in, no analytics.
- Skip is always visible on permission and preparation steps.
- Back always works. Closing the app at any point is safe.
- The flow finishes only when the user taps Enter ARVEX, or when the user
  skips preparation and confirms leaving onboarding setup incomplete —
  see edge cases. Completion is written to local preferences at that moment.
- Returning users who already completed onboarding never see it again.

## 5. Screen-by-screen UX specification

### 5.1 Screen 1 — Welcome

Purpose: explain what ARVEX is in under ten seconds of reading.

Content:

- ARVEX logo (existing brand asset) and the wordmark.
- Title: "Beyond Games" (product tagline; `.pi/APPEND_SYSTEM.md` also uses
  "Beyond Gaming" — **open decision**, see §11).
- One short paragraph: a calm game library for Android, with honest device
  performance information and an optional floating Game Bar later.
- Three feature rows with existing design-system icons:
  - Game Space — your games, organized and launchable.
  - Performance Center — real device readings, foreground only.
  - Game Bar — quick tools while you play; set up later, optional.
- Primary button: **Get Started** (48 dp minimum height).
- Small note: "Works offline. No account needed."

Accessibility: heading semantics on the title; feature rows merge icon and text
into one readable item; the button keeps its full label at 200% font.

### 5.2 Screen 2 — Permission Setup

Purpose: let the user make informed optional choices, or skip everything.

Header: "Optional setup" and one line: "ARVEX works without these. You can
change them later in Tools."

Cards (one per capability that Android can actually offer):

1. **Usage Access** — future system-wide activity view.
   Status line shows the real current state ("Not granted" / "Granted").
   Purpose line: "Lets ARVEX see which apps you open outside ARVEX in a future
   update. Game discovery and your ARVEX launch history work without it."
   Action: **Open Settings** when not granted; **Granted** state when granted.
   If the Settings activity is missing, the action is disabled with the reason.
2. **Display over other apps** — future floating Game Bar.
   Purpose line: "Needed only for the floating Game Bar handle. The in-app
   Game Bar works without it."
   Action: **Open Settings** / granted state, same pattern.
3. **Notifications** — no action button. One line: "ARVEX will ask for
   notification permission later, only if you turn on a service feature."
4. **Advanced device tools (Shizuku)** — no action button. One line:
   "Optional advanced access is set up later in Tools, only if you want it."

Footer actions: **Skip for now** (text button) and **Continue** (primary).
Continue is always enabled. Skipping writes the same completion state as
continuing; the difference is only which Settings screens were visited.

Status refresh: the screen re-reads every status when the user returns to
ARVEX (lifecycle resume) and when the app regains foreground. It never trusts
a cached value.

### 5.3 Screen 3 — Device Preparation

Purpose: run the real first preparation once, and show real results.

Steps (each driven by an existing repository, no new discovery logic):

1. Load local preferences (`UserGameOverridesRepository`,
   `GameFavoritesRepository`).
2. Load activity history (`GameActivityRepository`).
3. Run installed-game discovery (`GameLibraryRepository.refresh()` and observe
   the first `Content` / failure state).
4. Read basic capabilities through `DevicePerformanceRepository` (one snapshot;
   each metric keeps its own available/unavailable state).

Presentation rules:

- Each row shows one of four honest states: waiting, running, done, or
  unavailable with the reason. No spinners that imply a fixed duration and no
  artificial delay.
- If discovery fails, the row says so ("Game scan could not finish on this
  device") and onboarding can still finish. Home shows its existing error
  state and a retry.
- If discovery finds zero games, the row says "0 games found yet" and points
  to Game Space → Add games.
- **Skip** stays visible. Skipping stops waiting; the repositories keep their
  normal lifecycle. Home will run the same discovery when it first appears,
  because the library flow is shared.

### 5.4 Screen 4 — Ready to Play

Purpose: close with facts, not promises.

Content:

- "ARVEX is ready" heading.
- Preparation summary from the real results, for example:
  "12 games found · Preferences and history loaded · 3 of 4 performance
  readings available on this device". Every number comes from the preparation
  run; missing pieces say unavailable instead.
- Permission summary: one line per choice ("Usage Access: not granted — you
  can enable it later in Tools").
- Remaining optional setup line, only when something is still open.
- Primary button: **Enter ARVEX**. This writes the completion flag and enters
  the app at Home.

## 6. Wireframes (text)

Conventions: `[Button]` primary action, `(text)` secondary action,
`●` status dot paired with a text label (never color alone).
All layouts use `ArvexScreenScaffold` spacing (16 dp compact padding),
`surface` cards with 12 dp corners, 48 dp minimum targets, and wrap-safe text.

### 6.1 Portrait

```text
┌─────────────────────────────────────────┐
│ [ARVEX logo]  ARVEX                     │
│                                         │
│ Beyond Games                            │
│ Your game library, your device          │
│ performance, and your tools —           │
│ all in one calm place.                  │
│                                         │
│ ┌─────────────────────────────────────┐ │
│ │ ▣ Game Space                        │ │
│ │   Your games, organized and         │ │
│ │   launchable.                       │ │
│ ├─────────────────────────────────────┤ │
│ │ ▣ Performance Center                │ │
│ │   Real readings while Home is       │ │
│ │   visible. Nothing runs in the      │ │
│ │   background.                       │ │
│ ├─────────────────────────────────────┤ │
│ │ ▣ Game Bar                          │ │
│ │   Quick tools while you play.       │ │
│ │   Set up later, fully optional.     │ │
│ └─────────────────────────────────────┘ │
│                                         │
│ Works offline. No account needed.       │
│                                         │
│        [      Get Started      ]        │
└─────────────────────────────────────────┘

┌─────────────────────────────────────────┐
│ ← Optional setup                        │
│ ARVEX works without these. You can      │
│ change them later in Tools.             │
│                                         │
│ ┌─────────────────────────────────────┐ │
│ │ Usage Access            ● Not set   │ │
│ │ A future view of apps you open      │ │
│ │ outside ARVEX. Discovery and your   │ │
│ │ ARVEX history work without it.      │ │
│ │ [ Open Settings ]                   │ │
│ ├─────────────────────────────────────┤ │
│ │ Display over other apps  ● Not set  │ │
│ │ Only for the future floating        │ │
│ │ Game Bar handle. The in-app panel   │ │
│ │ works without it.                   │ │
│ │ [ Open Settings ]                   │ │
│ ├─────────────────────────────────────┤ │
│ │ Notifications                       │ │
│ │ ARVEX asks later, only if you use   │ │
│ │ a service feature.                  │ │
│ ├─────────────────────────────────────┤ │
│ │ Advanced device tools               │ │
│ │ Optional Shizuku access is set up   │ │
│ │ later in Tools.                     │ │
│ └─────────────────────────────────────┘ │
│                                         │
│ ( Skip for now )      [ Continue ]      │
└─────────────────────────────────────────┘

┌─────────────────────────────────────────┐
│ ← Getting ready                         │
│ One honest first scan. No account,      │
│ no network, nothing leaves the device.  │
│                                         │
│ ┌─────────────────────────────────────┐ │
│ │ ✓ Preferences loaded                │ │
│ │ ✓ Launch history loaded             │ │
│ │ … Scanning installed games          │ │
│ │ ✓ Device readings checked (3 of 4)  │ │
│ └─────────────────────────────────────┘ │
│                                         │
│ ( Skip )             [ Continue ]       │
└─────────────────────────────────────────┘

┌─────────────────────────────────────────┐
│ ✓ ARVEX is ready                        │
│                                         │
│ ┌─────────────────────────────────────┐ │
│ │ 12 games found                      │ │
│ │ Preferences and history loaded      │ │
│ │ 3 of 4 performance readings         │ │
│ │ available on this device            │ │
│ ├─────────────────────────────────────┤ │
│ │ Usage Access: not granted           │ │
│ │ Floating Game Bar: not set up       │ │
│ │ You can change both later in Tools. │ │
│ └─────────────────────────────────────┘ │
│                                         │
│        [      Enter ARVEX      ]        │
└─────────────────────────────────────────┘
```

### 6.2 Landscape

Landscape uses the same order and components. Onboarding has no bottom bar or
rail: it is a pre-app flow, so the full width belongs to the content.
From 600 dp width, content sits in a centered column capped at 560 dp so lines
stay readable; feature rows and permission cards may sit two across only where
the same pattern already exists in Home. The primary action stays at the
bottom-right on wide screens and full-width on compact widths.

```text
┌───────────────────────────────────────────────────────────────┐
│ [ARVEX logo]  ARVEX        Beyond Games                       │
│                          Your game library, your device        │
│                          performance, and your tools —         │
│                          all in one calm place.                │
│ ┌──────────────────────┐  ┌──────────────────────┐            │
│ │ ▣ Game Space         │  │ ▣ Performance Center │            │
│ │ Your games, orga-    │  │ Real readings while  │            │
│ │ nized and launchable │  │ Home is visible.     │            │
│ └──────────────────────┘  └──────────────────────┘            │
│ ┌──────────────────────┐  Works offline. No account needed.   │
│ │ ▣ Game Bar           │                [ Get Started ]       │
│ │ Quick tools…         │                                      │
│ └──────────────────────┘                                      │
└───────────────────────────────────────────────────────────────┘

┌───────────────────────────────────────────────────────────────┐
│ ← Optional setup                                              │
│ ┌──────────────────────────────┐ ┌──────────────────────────┐ │
│ │ Usage Access      ● Not set  │ │ Display over other apps  │ │
│ │ A future view of apps you    │ │ ● Not set                │ │
│ │ open outside ARVEX…          │ │ Only for the future…     │ │
│ │ [ Open Settings ]            │ │ [ Open Settings ]        │ │
│ └──────────────────────────────┘ └──────────────────────────┘ │
│ ┌──────────────────────────────┐ ┌──────────────────────────┐ │
│ │ Notifications                │ │ Advanced device tools    │ │
│ │ ARVEX asks later, only if…   │ │ Set up later in Tools.   │ │
│ └──────────────────────────────┘ └──────────────────────────┘ │
│                          ( Skip for now )        [ Continue ] │
└───────────────────────────────────────────────────────────────┘
```

Preparation and Ready screens keep the single-column list in landscape; only
the column widens and centers. Font scaling to 200% always wins over the
two-across arrangement: when text needs the width, cards stack.

## 7. Proposed architecture and file structure

Package: `feature/onboarding/` (single module, manual DI, same conventions).

```text
feature/onboarding/
  OnboardingRoute.kt        Android-side effects: Settings intents, resume refresh
  OnboardingScreen.kt       Stateless screens (Welcome / Permissions / Preparation / Ready)
  OnboardingViewModel.kt    One immutable OnboardingUiState + consumable events
  OnboardingUiState.kt      Step, card states, preparation results
core/domain/
  OnboardingState.kt        OnboardingCompletion (state + completed-at), repository contract
  PermissionStatus.kt       PermissionKind, PermissionState (Granted/NotGranted/Unsupported/Unavailable)
core/data/onboarding/
  DataStoreOnboardingRepository.kt   Preferences DataStore file "onboarding"
  AndroidPermissionStatusSource.kt   AppOps + canDrawOverlays + checkSelfPermission reads
navigation/
  (existing) ArvexNavHost gains a pre-app start route; OnboardingRoute is not a top-level destination
app/
  AppContainer gains onboardingRepository and permissionStatusSource
```

Boundaries:

- UI never calls Android APIs directly. `OnboardingRoute` owns intents and
  lifecycle resume; the ViewModel owns state.
- `PermissionStatus` source lives in `core/data`, implements a domain contract,
  and returns pure values. No Android type reaches the UI.
- Preparation reuses `GameLibraryRepository`, `UserGameOverridesRepository`,
  `GameFavoritesRepository`, `GameActivityRepository`, and
  `DevicePerformanceRepository`. No second discovery path.
- Task 2.4 owns capability detection depth. Onboarding calls the existing
  performance snapshot only; it does not build the capability model.
- Performance Center and Game Bar tasks own their permission requests in
  context. Onboarding only records and displays status; it grants nothing.

State model (recommendation):

```kotlin
sealed interface PermissionState {
    data object Granted : PermissionState
    data object NotGranted : PermissionState
    data object Unsupported : PermissionState   // API level or device lacks it
    data object Unavailable : PermissionState   // Settings activity missing
}

enum class PermissionKind { USAGE_ACCESS, DRAW_OVER_OTHER_APPS, NOTIFICATIONS }
```

`NOTIFICATIONS` is display-only in onboarding. `PermissionState` for it on
API 29–32 is `Unsupported` (no runtime permission exists).

## 8. Persistence and navigation strategy

- **Completion flag:** one DataStore Preferences file `onboarding` with
  `onboarding_completed` (Boolean) and `onboarding_completed_at` (epoch millis,
  for support/debugging only). One file, one instance per process, following
  the existing DataStore pattern.
- **First-launch routing:** `ArvexRoot` reads the flag once at start through a
  ViewModel-owned state. Not completed → the NavHost start destination is the
  onboarding route. Completed → start at Home exactly as today. The five
  top-level destinations do not change; onboarding is a pre-app flow outside
  the scaffold, with no bottom bar or rail.
- **Back behavior:** inside onboarding, Back moves one step back. On Welcome,
  Back exits the app (normal activity behavior). After completion, onboarding
  is removed from the back stack (`popUpTo` inclusive), so Back from Home
  never returns to setup.
- **Settings return:** `OnboardingRoute` re-reads all permission statuses on
  `ON_RESUME` via `LifecycleResumeEffect` / `collectAsStateWithLifecycle`
  patterns already used in the app. The ViewModel exposes a refresh event;
  no polling and no timers.
- **Process death:** the current step and card states live in the ViewModel
  and survive configuration changes. True process death during a Settings
  trip: the flag is still false, so the next launch re-enters onboarding at
  the step recorded in `SavedStateHandle` (recommendation: save only the
  step, never a "granted" promise). Permission statuses are always re-read
  from Android, never restored from saved state.
- **Existing users:** anyone upgrading from the current build has no flag.
  **Recommendation:** treat "no flag + existing local data (favorites,
  overrides, or activity history present)" as already set up, write the flag,
  and go straight to Home. This avoids forcing current users through setup.
  The alternative — show onboarding once to upgraders — is listed in §11.
- **App update after completion:** the flag persists in DataStore. Updates do
  not re-show onboarding. A future schema change uses a new key, never a reset.
- **Revocation after onboarding:** Tools (existing planned settings surface)
  re-reads `PermissionStatusSource` and shows the same cards. Onboarding does
  not watch for revocation in the background.

## 9. Edge-case handling

| Case | Behavior |
| --- | --- |
| All permissions denied or skipped | Flow continues normally. Ready screen states the choices plainly. Home and Game Space work fully. |
| Some permissions already granted | Cards show `Granted`; configure actions hide or disable. No re-ask. |
| No installed games | Preparation reports 0 games; Ready screen points to Game Space → Add games. No fake sample games. |
| Offline device | Nothing in onboarding uses the network. Discovery and reads are local. Suggested Games already use a bundled catalog. |
| Unsupported permission (API level) | Card shows `Unsupported` state with a one-line reason (for example notifications below API 33), or is omitted if it adds no value. |
| Settings activity unavailable | Guard the intent (`resolveActivity` null check). Card action disables with "Not available on this device". Flow continues. |
| App closed during onboarding | Flag stays false. Next launch resumes onboarding (step from saved state) or restarts at Welcome after process death without saved state. No partial grants are assumed. |
| Process death during permission setup | Status is re-read from Android on return. The step restores; grants never restore from memory. |
| Device rotation / resize | ViewModel state survives. Layout adapts by width class, following the Home pattern. No state kept only in composition. |
| Permission revoked after onboarding | Tools re-reads status and shows the card again. The affected future feature degrades with its own message when it is built. |
| App update after completion | Flag persists. Onboarding never re-appears. |
| Existing user upgrading | Existing local data ⇒ write flag, go to Home. No data and no flag ⇒ show onboarding once. |

## 10. Testing strategy

Unit tests (host JVM, no Android framework types in ViewModel logic):

- Completion flag read/write, including "existing data ⇒ completed" rule.
- Step navigation state machine (welcome → permissions → preparation → ready,
  back, skip paths).
- Permission card state mapping for every `PermissionState`, including
  `Unsupported` and `Unavailable`.
- Preparation result mapping from fake repositories (content, empty, failure,
  zero games) into Ready-screen summary rows.
- First-launch routing decision (flag false → onboarding; true → Home).

Instrumented tests (Nothing A069, API 37):

- Welcome renders logo, tagline, three features, Get Started; TalkBack order.
- Permission cards show real statuses from `AndroidPermissionStatusSource`
  (both granted and not-granted device states).
- Open Settings guard: missing activity disables the action (test with a fake
  resolver seam, not by uninstalling system apps).
- Preparation screen with real discovery: found count appears; zero-game and
  failure states via fake repositories in Compose tests.
- Rotation mid-flow keeps the step and card states.
- 200% font scale: no clipped button or card text on all four screens.
- Completion writes the flag; relaunch goes straight to Home.

Not verified without a device: Settings screens on other manufacturers'
builds, process-death restore on a real device, and OEM overlay behavior.
Emulator verification is unavailable on this machine (no AVD), so emulator
claims must not be made.

## 11. Risks and unresolved decisions

Risks:

- **Play policy:** declaring `PACKAGE_USAGE_STATS` or
  `SYSTEM_ALERT_WINDOW` in the manifest triggers declaration and prominent-
  disclosure duties. Onboarding must not declare a permission before its
  feature task is ready to defend the declaration. **Recommendation:** declare
  neither in Task 2.3; add each with its feature.
- **Settings intent differences:** some OEM builds route
  `ACTION_MANAGE_OVERLAY_PERMISSION` or usage-access screens differently.
  Guard every intent and degrade to a disabled action with a reason.
- **Status check quirks:** AppOps mode `MODE_DEFAULT` needs the permission
  fallback check; `canDrawOverlays` is the only reliable overlay check.
  Both are covered in §2.
- **User trust:** asking for sensitive access during first launch, before any
  value is shown, is the fastest way to lose users. The flow therefore asks
  for nothing that current features need.
- **AppOps restrictions:** reading another app's op needs the caller's own UID
  and package; ARVEX only ever checks itself.

Unresolved decisions for the owner:

1. Tagline wording: "Beyond Games" (task brief) vs "Beyond Gaming"
   (`.pi/APPEND_SYSTEM.md`, app identity). Pick one canonical form.
2. Upgraders with existing data: skip onboarding silently (recommended) or
   show it once? This changes first-launch behavior for current users.
3. Should the future-capability cards (Usage Access, overlay) appear in
   onboarding at all, or only in Tools later? (Recommended: show them as
   skippable future cards; the alternative is a permissions screen that only
   explains, with no Settings buttons.)
4. Does Device Preparation run automatically on entering the step, or only
   after an explicit "Start scan" tap? (Recommended: automatic with visible
   Skip.)
5. Completion flag location: confirm a dedicated `onboarding` DataStore file
   (recommended, matches existing per-feature files) vs one shared settings
   file (no shared settings store exists today).

## 12. Recommended implementation subtasks (Task 2.3B onward)

Each subtask ends with build + tests + lint, matching the Task 2.2 baseline
(266 unit / 198 instrumented / 0 lint errors / 18 warnings before this task).

1. **2.3B — Persistence and status source.**
   `OnboardingState` domain contract, `DataStoreOnboardingRepository`,
   `PermissionStatus` model, `AndroidPermissionStatusSource`, `AppContainer`
   wiring. Unit tests for flag rules and status mapping.
2. **2.3C — Welcome and flow shell.**
   `OnboardingViewModel`, `OnboardingUiState`, `OnboardingScreen` (Welcome +
   Ready), navigation start-destination switch, completion pop-up-to.
   Instrumented tests for rendering and routing.
3. **2.3D — Permission Setup screen.**
   Cards, real statuses, guarded Settings intents, resume refresh.
   Instrumented tests for granted/not-granted states and rotation.
4. **2.3E — Device Preparation screen.**
   Repository wiring, honest step states, zero-game and failure paths,
   Ready-screen summary from real results.
   Instrumented tests including 200% font.
5. **2.3F — Device verification and docs.**
   Full suite on Nothing A069, portrait/landscape/200% captures, ADR for the
   onboarding decision, Roadmap/Feature-Specifications status updates.
   No commit until the owner approves.

Out of scope for all 2.3 subtasks: declaring `PACKAGE_USAGE_STATS` or
`SYSTEM_ALERT_WINDOW` unless the owner approves it for that subtask,
Shizuku (Task 2.4), Performance Center and Game Bar features, any network or
account flow, any Home or Game Space redesign.

---

Evidence for this plan: code and manifest inspected in this environment;
official sources linked in §2. No device verification was performed for
onboarding in this task, because no onboarding code exists yet.
