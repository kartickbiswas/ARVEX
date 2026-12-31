# ARVEX — Feature Specifications

**Status:** Product direction approved on 2026-12-13. The app shell, theme, navigation, shared
components, Game Space library, favorites, and native Android game launching and management are
**implemented and approved through Task 1.8K** (2026-12-13), and Task 2.1 game activity tracking is
complete and approved (2026-12-13), and Task 2.2 Home data integration including 2.2A, 2.2B and 2.2C
is complete and approved for MVP (2026-12-15). All other product features below are approved direction unless the
section says otherwise; none is implemented yet.
**Last updated:** 2026-12-15

Every feature must satisfy the platform constraints in `ARVEX-Technical-Constraints.md` and the
capability rules in `ARVEX-Device-Compatibility.md`.

## Product direction

ARVEX is a unified Android-first gaming ecosystem, not only a game launcher. The tagline is
**Beyond Games**. Primary navigation is Home, Game Space, Portal, Store, Tools. The design language
is dark, inspired by Steam and Xbox, with restrained crimson accents.

Built-in base features: Home, Game Space, native Android launching, game management, game activity
tracking, Performance Center, Game Bar, feature availability management, Module Manager, and
settings and permission management.

Built-in does not mean enabled by default. A permission or background service stays off until the
user turns it on. No integration is shown as available before it is real.

| Status | Meaning |
| --- | --- |
| Implemented | Code exists, is tested, and is verified on a device. |
| Under review | Implemented, verified, and waiting for owner approval. |
| Approved planned | Direction accepted; implementation has not started. |
| Feasibility research | Depends on technical, licensing, or authentication checks. |
| Deferred | Explicitly out of the current scope. |

## 1. Home

**Status:** Implemented through Task 2.2C, complete and approved for MVP (2026-12-15). The featured banner, adaptive
performance grid, artwork suggestion cards and rounded-square icons are in place, and Task 2.2C adds
Compose-drawn banner artwork, four labelled metric cards with a details dialog, a finished-looking
suggestion fallback, and a bottom bar whose labels (or whole-bar icon-only mode) adapt at large font. ADR 0009 supersedes ADR 0004; ADR 0010 supersedes ADR 0009's section list and metric set.

### Structure

A header and five content areas, in this order:

| # | Section | Content | Rules |
| --- | --- | --- | --- |
| 1 | Featured banner | Bundled local editorial catalog | Manual swipe only; no automatic rotation; no ads or sponsored placement; hidden when no valid item exists; compact capped height |
| 2 | Recently played | Up to eight visible games launched from ARVEX | **Icon only**; no names and no nested containers; newest first; 12 dp rounded square |
| 3 | Installed games | Available installed games across supported platforms | **Icon only**; no names and no nested containers; deterministic name order; 12 dp rounded square |
| 4 | Performance overview | Measured device metrics | Memory, battery percentage with charging state, battery temperature (its own card, labelled as battery) and thermal status; system CPU as a fifth card only when reliably readable; one compact unavailable line, with the full reason in the Details dialog |
| 5 | Suggested games | Locally bundled curated catalog | 16:9 artwork, title, genre, platform and an official-site action; 12 dp rounded square; no ads |

- A branded header sits above the sections. There is no search glyph; the profile entry is present but
  non-clickable and described as not available yet until that destination exists.
- Recently played and installed games: tap launches, long press opens the shared management sheet.
- Installed games has a **View all** action that opens Game Space.
- No advertisements, sponsored placement, affiliate links or promotional sections.
- No invented title, artwork, metadata, or Play action.
- Remaining space after the sections stays empty or shows an honest state; do not add filler.

### Acceptance criteria

- Recently played and installed games render clean icons without card containers or visible names.
- Each icon-only tile exposes the game name, click and long-click action through semantics.
- Missing artwork uses the approved fallback icon.
- Empty states explain how games or content appear; no sample games.
- Recently played is limited to ARVEX-initiated launches and excludes hidden or unavailable games.
- Performance overview never shows a hardcoded, simulated, or estimated metric. Battery temperature
  is never labelled as CPU temperature, thermal status is a severity rather than °C, and sampling
  stops when Home is not visible. Application-process CPU usage is never shown as system-wide CPU
  utilization, and CPU headroom is never shown as utilization. API source names and sample timestamps
  stay in the underlying models and are not repeated on the Home cards. An unsupported source is
  attempted once per process and then reported as unavailable, not retried on every sample.
  Storage, processor count and architecture stay in the data model for the future Performance
  Center and are not Home cards.
- Suggested games exclude installed and hidden games, use verified package names and official HTTPS
  destinations, and fail gracefully when a destination cannot be opened.
- Featured banner content is editorial only: games, ARVEX announcements, modules and events from the
  bundled catalog. It has manual paging without automatic rotation, no sponsored item, and no
  network call. An item without a valid action is not clickable.
- Bundled artwork is original ARVEX artwork, publisher artwork with documented permission covering
  third-party application use, or neutral fallback artwork. Each external asset records its source,
  retrieval date, licence, attribution and restrictions; public availability is not a licence.
- Tap targets are at least 48 dp; rows scroll with stable keys.
- Portrait, landscape, larger widths, TalkBack order and 200% font scaling keep the hierarchy.

### Dependencies

Game activity tracking, package discovery, unprivileged device telemetry, and the bundled catalog.
Licensed cover artwork, Usage Access for system-wide recent games, and the Profile/Settings
destinations remain outstanding.

## 2. Game Space

**Status:** Implemented and approved through Task 1.8K (2026-12-13): discovery and classification, adaptive
two-tone card library, persistent favorites, search, availability filter, sorting, manual add and
hide, the platform registry (Android only), native Android launching with typed failure feedback,
and a long-press management sheet with favorite, app info, hide confirmation and
system-confirmed uninstall. Collections, launch history, and external platform libraries stay
deferred.

### Scope

- Installed game library with artwork and name.
- Favorites, sort, search, filter.
- Launch, app info, hide, system uninstall.
- Favorites and hidden decisions persist locally and independently.
- Portal sources join the same library when their integration exists.
- Game tracking records ARVEX-initiated launches for Recently Played.

### Rules

- Package visibility is respected; empty and partial results are explained.
- A launch failure shows a localized message that names the real cause. A dispatched intent is
  never reported as confirmed gameplay.
- Duplicate launches are prevented with an in-flight guard and a short window after dispatch,
  measured with a monotonic clock.
- The favorite control and the long press never launch a game.
- No silent uninstall or data deletion.
- Hide is not uninstall. It is confirmed, explains the difference, and is reversible through Add
  games.
- Uninstall uses the system confirmation. The app never removes a package itself.
- `REQUEST_DELETE_PACKAGES` is declared so the system installer can show its confirmation. It is a
  normal install-time permission: no runtime prompt, no silent delete, and Android still owns the
  dialog and the result.
- Sorting is stable and remembered while the screen stays in the back stack.

### Acceptance criteria

- Search, filter, sort, selected platform, and grid scroll survive a launch and return.
- Sorting by “Recently launched” uses real persisted dispatch times; launched games come first,
  never-launched games follow, and ties keep a stable name order.
- Favorite and unrelated library overrides survive hide, add, and uninstall of another package.
- The management sheet works in portrait, landscape, adaptive widths, and large fonts.
- Every management action is reachable and has a 48 dp target.
- The sheet shows real title, platform, and availability.
- Known limitation: filter and scroll persistence were not separately observed on a physical device;
  they are covered by retained state and instrumented tests. Search and sort persistence were
  observed after a real launch.

### Dependencies

`PackageManager`/`LauncherApps`, narrow `<queries>`, local persistence, lifecycle-aware list state.

## 3. Game activity tracking

**Status:** Implemented in Task 2.1, completed and approved (2026-12-13). Game Space uses it for
the “Recently launched” sort; Home's Recently Played consumes it (Task 2.2, complete and approved for MVP).

### Scope

- Record every accepted launch dispatch, with a platform-aware game identity and a UTC timestamp.
- Keep one summary (first launch, last launch, count) and one event per accepted dispatch.
- Provide recent-game, per-game, last-launch, count, event-history and clear operations.
- Keep history local and bounded; no upload.
- Usage Access remains an optional separate source, never required for this feature.

### Rules

- A dispatched intent is not proof of gameplay: do not report playtime, session length, sessions,
  FPS or performance. Only the words “launch” and “dispatch” describe what was recorded.
- Failed launches, unsupported platforms, missing or disabled apps, duplicate requests rejected by
  the launch guard, a cancelled request, and management/favorite actions are never recorded.
- One accepted dispatch creates **at most one event and at most one count increment**. Recording
  makes exactly one cancellation-shielded attempt with the dispatch timestamp captured once;
  there is no background retry, so a failed write cannot duplicate a committed event or restore
  history cleared in the meantime. (Process death between dispatch and that single write may
  still lose the event.)
- A history write failure must not crash the app or turn a dispatched launch into a failed one. It
  is reported to the log, not silently dropped, and not shown as a launch failure.
- History is separate from the library and favorite stores. Hiding, uninstalling, renaming or
  re-favoriting a game never deletes its history.
- Clearing history touches activity only, never preferences, favorites or installed apps.
- No background monitoring, analytics, account or server.

### Recent-game rules

- Unique games, newest successful dispatch first.
- Never-launched games are not part of the recent list; in Game Space's recently launched sort
  they follow launched games and keep the name order.
- Ties fall back to a case-insensitive name and then the package id.
- Joining with the current library excludes hidden and currently unavailable games from visible
  results while keeping their records. The caller's limit is filled after filtering, paging
  through history if needed, so many hidden/unavailable rows cannot starve it.

### Acceptance criteria

- A real launch records one accepted dispatch and updates Game Space's recently launched order.
- A failed launch and a rejected duplicate do not increase the count.
- The history survives restart, reinstall and rename.
- Declining Usage Access does not disable ARVEX-initiated tracking.
- No new runtime permission is requested.

## 4. Onboarding and permission management

**Status:** Implemented and device-verified 2026-12-15 (Task 2.3B–G). Task 2.3H refinement
applied and device-verified 2026-12-16 (296 unit tests, 210 instrumented tests, 0 failures;
lint 0 errors / 18 warnings). Task 2.3 is complete; committed locally (not pushed). ADR 0011
records the decisions; 2.3H screenshots in
`verification screenshots excluded from public history/` (2.3G set kept in
`verification screenshots excluded from public history/`; 2.3F set in `verification screenshots excluded from public history/`).

Onboarding has up to four steps and runs outside the five-destination shell on fresh installs
only. Upgraders with existing local data skip it and get the completion flag written. Every step
is skippable and no step blocks reaching Home. Visible steps come from real state
(`onboardingVisibleSteps`): Optional setup appears only when at least one permission row is
actionable (a feature needs it and the live state is `NotGranted`). Production has no actionable
permission yet, so it runs three visible steps — Welcome → Getting ready → Ready. When a future
feature supplies actionable permissions, the same code runs all four. Back/forward navigation and
step progress (`onboardingStepProgress`, `Step X of Y`, `ProgressBarRangeInfo`) follow the visible
steps; no step index or segment count is hardcoded.

### Stage A — Welcome

- ARVEX brand lockup and “Beyond Games”, three feature rows with the approved descriptions
  (Game Space: “Your personal game library.”; Performance Center: “Monitor your device's
  performance.”; Game Bar: “Quick tools while you play.”). Performance Center and Game Bar carry
  a `Coming soon` pill so unavailable features are not implied to work.
- Offline/no-account note: “Works offline. No account needed.”
- Content is centered in portrait and split into two columns on wide, short windows with a normal
  font scale.

### Stage B — Permission setup (implemented)

| Option | Purpose | If declined |
| --- | --- | --- |
| Usage Access | Supported game detection and activity tracking | Only ARVEX-initiated launches are tracked |
| Display over other apps | Floating Game Bar | The in-app Game Bar still works |
| Notifications | Service controls and session notifications | No notification shortcuts; services still run while open |
| Shizuku (advanced) | Optional privileged capabilities | Advanced tools stay unavailable; ARVEX still works |
| Battery optimization exemption | Only where a justified feature needs it | That feature may stop when the system restricts it |

Implemented behavior:

- Usage Access is read through AppOps (`OPSTR_GET_USAGE_STATS`, permission-check fallback on
  `MODE_DEFAULT`); overlay through `Settings.canDrawOverlays()`; notifications through the API 33+
  runtime permission, reported as “Not on this Android version” below API 33 — never guessed.
- In the final 2.3G onboarding UI, each card has the approved description and an honest pill:
  Usage Access (“Detect games you play outside ARVEX.”), Display over other apps (“Access the
  floating Game Bar while gaming.”) and Notifications (“Stay informed when gaming tools are
  active.”) show `Setup later`; Advanced device tools (“Unlock additional capabilities on
  supported devices.”) shows `Coming soon`. There are no grant buttons or Settings links in
  onboarding, so no implied action exists.
- The live status reads (AppOps, `canDrawOverlays()`, API 33+ notifications) and guarded Settings
  deep links remain in code and are re-read on every resume for the future Tools screen. Nothing
  is persisted. Task 2.3 declares neither `PACKAGE_USAGE_STATS` nor `SYSTEM_ALERT_WINDOW`.
- In 2.3H the optional-setup step is hidden in production because no permission is actionable;
  the cards, live reads and guarded Settings links remain for future features and are tested with
  injected actionable permissions (4-screen flow).
- The step bar has only back and one bar per visible step after Welcome (two bars in the
  production three-screen flow, three when optional setup is shown). The bottom row has one
  `Skip for now` text action and one `Continue` primary button; both proceed. Every option is
  skippable.

- Every option is skippable.
- Each option explains why it is needed and what becomes unavailable.
- Status is re-checked when the user returns from system settings.
- Package visibility is a manifest configuration, not a runtime permission and not a normal
  onboarding step.
- No microphone, camera, screen capture, or broad storage access during onboarding.
- Additional access is requested later, in context, when its feature is activated.

### Stage C — Device preparation (implemented)

- Subtitle: “Preparing your game library and checking device compatibility.”
- Real first reads through the shared repositories: preferences and launch history, installed-game
  discovery, and one device snapshot reported as “N of 6 readings available”. No percentage, no
  fabricated delays.
- Zero games found is a real, worded result, distinct from a failed scan. A failed or unavailable
  row shows a warning icon and never a success check; success indicators are small outlined
  24 dp marks.
- `Skip` appears only while a read is running; after completion only `Continue` appears.
- A device check that answers with some readings unavailable is `PrepStepState.Partial`: the row
  shows a warning icon, never a success check.

### Stage D — Ready (implemented)

- Completion badge, heading “You're ready to play”. Subtitle is “Your game library is ready.”
  only when discovery succeeded; failed or skipped scans show an honest alternative.
- Summary card shows the real game count, library setup status, and device check status. Each row
  shows a success check only when it truly succeeded, otherwise a warning icon. The device row is
  a success only when all six readings are available (and the total is above zero); a partial
  check shows a warning tag with “N of M readings available”, so success never implies every
  reading is supported.
- Discovered games use the shared Home icon tile component (up to five, plus a remainder pill).
- One concise note: “You can manage optional features in Tools.” Repeated permission paragraphs
  are gone. `Enter ARVEX` writes the completion flag once and enters Home.

### Adaptive layout and accessibility (2.3G)

- Onboarding passes `WindowInsets.safeDrawing` to `ArvexScreenScaffold`, so nothing overlaps the
  status bar, cutout, navigation bar or gesture indicator; the edge-to-edge background is kept.
- Two columns (left: brand/heading/intro; right: cards/setup/results) when width >= 600 dp,
  height >= 320 dp and font scale <= 1.3; otherwise one scrollable column. Actions stay in a fixed
  bottom bar (width <= 480 dp, end-aligned in two columns). Touch targets are at least 48 dp.
- Checked in portrait and landscape at normal and 200% font scale.

### Final refinement (2.3H)

- Welcome logo is 64 dp (was 48 dp, +33%); proportions and artwork are kept. Content is centered
  instead of padded with fixed spacers, reducing the excess empty space.
- Short landscape windows keep two columns and use `onboardingUsesCompactLayout(height)`
  (height < 420 dp): less decorative spacing and card padding, compact feature cards, a 56 dp
  Ready badge, and shelf tiles from `onboardingShelfTileSize(height)` (height × 0.16, clamped to
  48–76 dp). The 480 dp action cap, fixed action bar, scrolling, ≥ 48 dp targets and all text
  sizes are kept.
- Progress semantics expose the real visible position: `Step X of Y` and `ProgressBarRangeInfo`.
- Count strings are Android plurals read with `pluralStringResource` (no suppression).
- Verified on the Nothing A069 (portrait/landscape, normal/200% font); 12 screenshots in
  `verification screenshots excluded from public history/`. TalkBack traversal was not verified.
- Remaining limitations: TalkBack traversal was not verified (the service was enabled and bound,
  but injected input did not move accessibility focus; semantics are covered by tests and
  `uiautomator dump`); the Xiaomi 2201117PI (API 33) could not run instrumentation (MIUI blocks
  streamed adb installs and killed the test process), so the final checks used the Nothing A069
  (API 37); the API < 33 notifications branch is unit-tested only; no permission is declared, so
  no physical grant round trip exists; existing users with no favorites, overrides or history see
  onboarding once; two pre-existing Game Space plural lint warnings remain.

### Acceptance criteria

- No stage blocks the user from reaching Home.
- Denied permissions never crash the app or show a fake feature.
- Granting a permission after onboarding enables its feature without a reinstall.

## 5. Privileged access (Shizuku) — suspended

**Status:** Suspended and separated from V1 at Task 2.4F-S3. V1 is independent of Shizuku and
privileged access; no Shizuku dependency, provider declaration, package query, manifest entry,
privileged runtime, or DI wiring is part of the active V1 line. The suspended implementation is
preserved on branch `private development branch` (resume point **Task 2.4F.4D — UserService and
Typed IPC**); ADR 0017 records the suspension decision. No V1 feature depends on privileged
access, and Performance Center, Game Bar, and Tools work without it.

When (and only when) the owner resumes privileged work, this section will be replaced by the
shared Privileged Access Manager specification: optional, Shizuku-backed, ARVEX works without it
and without root, explicit approval before any system change, no unrestricted system access, and
unverified capabilities reported as unsupported.

## 6. Performance Center

**Status:** Approved planned (V1 mandatory). Foreground-first; metrics are capability-dependent.

### Scope

- CPU and GPU information where a documented source exists, with supported monitoring only.
- RAM usage, storage, battery, and thermal status.
- Device specifications.
- FPS monitoring only where technically supported.
- Supported performance controls that affect ARVEX behavior.
- Per-metric availability: Available / Permission required / Unsupported / Temporarily
  unavailable, each with a reason.

### Acceptance criteria

- Every metric shows value, unit, sample time, and source; unavailable metrics show a reason.
- Measured, estimated, and unavailable values are clearly distinguished.
- Sampling stops when the screen is not visible.
- No fabricated metric, graph, or improvement claim.
- Thermal status is not presented as °C unless a real temperature source exists.
- No claim of CPU/GPU clock control or system-wide optimization.

## 7. Game Bar and overlay compatibility

**Status:** Approved planned (V1 mandatory).

### Scope

- In-game floating overlay, performance statistics, session information, and quick tools.
- Automatic activation for supported games, with customizable activation.
- Floating handle, notification shortcut, and Quick Settings shortcut where supported.
- Other activation methods only where technically supported.

### Compatibility Manager

- Detect known gaming services where possible: Nothing Game Mode, Samsung Game Booster, Xiaomi
  Game Turbo, Google Play Games overlays, and other OEM services.
- Give device-specific setup guidance.
- Prefer disabling a conflicting overlay rather than a whole gaming service.
- Never disable an OEM gaming service automatically.
- Do not interfere with thermal management or manufacturer performance services.

### Rules

- Android has no universal default Game Bar role. Do not claim ARVEX replaces system overlays
  universally.
- A floating overlay never appears without explicit permission.
- Capture needs per-session consent, a foreground service, a visible notification, and a stop
  action.
- Handle permission revocation and secure content without crashing.

## 8. Feature availability system

**Status:** Approved planned. Not started.

### States

Available, Install required, Setup required, Experimental, Unsupported, Coming soon.

### Rules

- One model is shared by Portal, Tools, Store, and Module Manager.
- Availability reflects real implementation, permission state, installed modules, and device
  capabilities.
- Do not register fake platforms.
- Do not expose a nonfunctional action as available.
- “Coming soon” is not a substitute for an implementation plan; it is used only for declared later
  features such as Cloud Gaming.

## 9. Module Manager

**Status:** Approved planned. Not started.

- Installs, updates, and removes optional modules.
- Built-in features (Performance Center, Game Bar) do not require a module.
- Optional modules: ARVEX Connect, ARVEX Studio.
- A module shows its availability, size, permissions, and purpose before installation.
- Removing a module removes only that module's data, with confirmation.

## 10. Portal

**Status:** Approved planned; a primary product highlight and a major release target.

### Planned integrations

- Native PC gaming compatibility (feasibility research).
- Steam (feasibility research, licensing and authentication dependent).
- Epic Games (feasibility research, licensing and authentication dependent).
- Emulators (discovery and launch through front-end intents).
- Cloud Gaming (Coming soon only; no server infrastructure is built).

### Scope

- Device compatibility detection.
- Optional module installation.
- Installed emulator discovery.
- Game importing and management.
- Supported account integrations.
- Platform-specific launching through the shared launcher contract.
- Unified Game Space and Recently Played integration.
- Controller and peripheral compatibility guidance.

### Rules

- Evaluate DroidDeck and other suitable open-source projects before building a complex gaming
  environment from scratch; check the licence.
- No bundled emulator cores, BIOS, ROMs, Steam runtime, Linux, or PC infrastructure.
- Do not represent an unavailable integration as working.
- Show availability and a reason for every source.
- Package and intent data are validated.

## 11. Devices and peripherals

**Status:** Approved planned. Not started.

- Controller, keyboard, and mouse inventory.
- Connection guidance and capability reporting.
- No claim of universal controller support.

## 12. Store

**Status:** Approved destination. Initial scope is catalog plus local wishlist. Commerce is blocked
on commercial, legal, provider, and policy decisions.

### Initial scope

- Catalog browsing, product categories, verifiable offer information, local wishlist.

### Deferred (blocked)

- Checkout, orders and transaction history, gift cards, top-ups, purchases, DLC, subscriptions.

### Rules

- Do not show an item as purchasable without a verified purchase route.
- Prices, taxes, availability, and offers come from an authoritative source.
- No dark patterns: no pre-checked subscriptions, fake urgency, or hidden fees.
- Payment data is never stored by ARVEX.

## 13. Tools dashboard

**Status:** Approved planned.

| Tool | Purpose | Status |
| --- | --- | --- |
| Performance Center | Verified metrics and ARVEX-local modes | Built-in, planned |
| Game Bar | In-app panel; optional floating overlay | Built-in, planned |
| Devices | Controllers, keyboard, and mouse | Planned |
| Module Manager | Install and manage optional modules | Planned |
| ARVEX Connect | Link to a PC or companion where supported | Optional module, feasibility research |
| ARVEX Studio | Capture organization and editing | Optional module, scope deferred |

- Network monitoring and other advanced utilities can be evaluated later.
- Each tool states its required permissions before entry.
- System settings open through documented intents; no silent changes.
- Unsupported capabilities show an explanation, not a disabled mystery button.

## 14. Cross-cutting requirements

- **Accessibility:** content descriptions for icon-only tiles, 48 dp targets, font scale,
  landscape, controller focus, reduced motion. The 200% font truncation of the bottom navigation
  labels found in the Task 2.2B review was fixed in Task 2.2C final corrections: the widest label
  is measured at its true scaled size; if it does not fit on one line in one item, the whole bar
  goes icon-only with all five destinations aligned and full names in the accessible name, never
  clipping, shrinking text or disabling font scaling. Verified on device at 200% font scale on
  Home and Game Space.
- **Performance:** no main-thread I/O, lazy lists, lifecycle-aware sampling, foreground-first
  defaults.
- **Privacy:** minimal permissions, no analytics or telemetry upload without explicit approval,
  Usage Access only after a separate decision, and clear capture consent.
- **Permissions:** request in context with a rationale and a denial path; re-check on resume.
- **Reliability:** process death, permission revocation, offline states, and failed intents.
- **Localization:** user-facing strings in `strings.xml`; no hardcoded user-facing text.
- **Honesty:** unavailable metrics, unsupported integrations, and deferred commerce are explained,
  never simulated.
