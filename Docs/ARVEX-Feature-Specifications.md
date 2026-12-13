# ARVEX — Feature Specifications

**Status:** Product direction approved on 2026-12-13. The app shell, theme, navigation, shared
components, Game Space library, favorites, and native Android game launching and management are
**implemented and approved through Task 1.8K** (2026-12-13), and Task 2.1 game activity tracking is
implemented and under review. All other product features below are approved direction unless the
section says otherwise; none is implemented yet.
**Last updated:** 2026-12-13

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

**Status:** Approved planned revision. The current screen still has a featured banner and a
Discover section; both are replaced by the structure below in the Home data task.

### Structure

Exactly four sections, in this order:

| # | Section | Content | Rules |
| --- | --- | --- | --- |
| 1 | Recently played | Games started from ARVEX, across supported platforms | **Icon only**; no names and no nested containers |
| 2 | Installed games | Installed games across supported platforms | **Icon only**; no names and no nested containers |
| 3 | Performance overview | Measured device metrics | Real values or an explicit unavailable state |
| 4 | Suggested games | Suggestions from the library or context | Richer artwork and information allowed; no ads |

- Profile and settings are reachable from the Home header.
- No advertisements and no promotional sections.
- No invented title, artwork, metadata, or Play action.
- Remaining space after the sections stays empty or shows an honest state; do not add filler.

### Acceptance criteria

- Recently played and installed games render clean icons without extra card containers.
- Each icon-only tile exposes the game name and action through `contentDescription`.
- Missing artwork uses the approved fallback icon.
- Empty states explain how games or content appear; no sample games.
- Performance overview never shows a hardcoded, simulated, or estimated metric.
- Suggested games show an honest empty state until a legitimate content source is approved.
- Tap targets are at least 48 dp; rows scroll with stable keys.
- Portrait, landscape, and larger widths keep the hierarchy.

### Dependencies

Game activity tracking, package discovery, per-metric telemetry, an approved content source.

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
the “Recently launched” sort; Home consumption is Task 2.2.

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

**Status:** Approved planned. Not started.

### Stage A — Welcome

- ARVEX introduction and a short explanation of the core features.
- No mandatory account for local gaming.

### Stage B — Permission setup

| Option | Purpose | If declined |
| --- | --- | --- |
| Usage Access | Supported game detection and activity tracking | Only ARVEX-initiated launches are tracked |
| Display over other apps | Floating Game Bar | The in-app Game Bar still works |
| Notifications | Service controls and session notifications | No notification shortcuts; services still run while open |
| Shizuku (advanced) | Optional privileged capabilities | Advanced tools stay unavailable; ARVEX still works |
| Battery optimization exemption | Only where a justified feature needs it | That feature may stop when the system restricts it |

- Every option is skippable.
- Each option explains why it is needed and what becomes unavailable.
- Status is re-checked when the user returns from system settings.
- Package visibility is a manifest configuration, not a runtime permission and not a normal
  onboarding step.
- No microphone, camera, screen capture, or broad storage access during onboarding.
- Additional access is requested later, in context, when its feature is activated.

### Stage C — Device preparation

- Detect supported device capabilities.
- Discover installed games.
- Initialize local preferences.
- Open Home.

### Acceptance criteria

- No stage blocks the user from reaching Home.
- Denied permissions never crash the app or show a fake feature.
- Granting a permission after onboarding enables its feature without a reinstall.

## 5. Privileged access (Shizuku)

**Status:** Approved planned for a dedicated task. Not started.

### Scope

- Shared Privileged Access Manager for Performance Center, Game Bar, and advanced tools.
- Shizuku is optional. ARVEX works without it and without root.
- Detect service availability and authorization.
- Handle denial, revocation, and service disconnection.
- Expose only supported capabilities through shared contracts.
- Require explicit approval before changing a system setting.
- Preserve original settings and restore them where possible.

### Rules

- Never claim unrestricted system access.
- Never change a system setting silently.
- A capability that is not verified on the device is reported as unsupported.

## 6. Performance Center

**Status:** Approved planned (V1 mandatory). Foreground-first; metrics are capability-dependent.

### Scope

- CPU and GPU information where a documented source exists, with supported monitoring only.
- RAM usage, storage, battery, and thermal status.
- Device specifications.
- FPS monitoring only where technically supported.
- Supported performance controls that affect ARVEX behavior.
- Optional advanced capabilities through the Privileged Access Manager.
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
- Optional Shizuku management only on verified compatible devices, with explicit confirmation and
  restoration.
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
  landscape, controller focus, reduced motion.
- **Performance:** no main-thread I/O, lazy lists, lifecycle-aware sampling, foreground-first
  defaults.
- **Privacy:** minimal permissions, no analytics or telemetry upload without explicit approval,
  Usage Access only after a separate decision, and clear capture consent.
- **Permissions:** request in context with a rationale and a denial path; re-check on resume.
- **Reliability:** process death, permission revocation, offline states, and failed intents.
- **Localization:** user-facing strings in `strings.xml`; no hardcoded user-facing text.
- **Honesty:** unavailable metrics, unsupported integrations, and deferred commerce are explained,
  never simulated.
