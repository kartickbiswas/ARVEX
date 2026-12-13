# ARVEX — Feature Specifications

**Status:** Phase 0 product direction approved; implementation details below are proposed unless
marked. The app shell, theme, navigation, and shared components exist; feature data is not wired
and no product feature is implemented yet.
**Last updated:** 2026-12-12

Every feature must satisfy the platform constraints in `ARVEX-Technical-Constraints.md` and the
capability rules in `ARVEX-Device-Compatibility.md`.

## 1. Home

**Status:** Approved structure; data wiring is Phase 2/5. Home is a launcher dashboard with a
branded header, a featured banner, and exactly five sections.

### Header and featured banner

- The header shows the approved ARVEX logo and wordmark. Search and profile are visible but not
  interactive until their destinations exist.
- The featured banner shows the most recent ARVEX-launched game; until launch tracking exists it
  shows the ARVEX branded fallback.
- No invented title, artwork, metadata, or Play action. No sponsored placement.

### Sections

| # | Section | Content | Rules |
| --- | --- | --- | --- |
| 1 | Recently Played | Games launched from ARVEX recently | **Icon/logo only**; no names, no nested cards; initial source is ARVEX-initiated launches |
| 2 | Installed Games | Installed game library | **Icon/logo only**; no names, no nested cards |
| 3 | Performance Overview | Measured device metrics | Real values or explicit unavailable state; same per-metric policy as Performance Center |
| 4 | Discover | Curated/editorial content | Rich artwork, title, description allowed; documented legitimate source |
| 5 | Suggested Games | Suggestions from library/context | Rich cards allowed; no ads, sponsored placement, or fabricated availability |

The featured banner is not an extra section and must not become a sponsored hero.

### Acceptance criteria (proposed)

- Recently Played and Installed Games render no visible text labels under artwork.
- Each icon-only tile exposes the game name and action through `contentDescription`.
- Missing artwork uses the approved fallback icon without a visible name.
- No nested mini-cards or decorative containers around game icons.
- Empty states explain how games/content appear; no fabricated sample games.
- Performance Overview never shows a hardcoded, simulated, or estimated metric.
- Discover/Suggested show an honest empty state until a legitimate content source is approved.
- No sponsored, paid, or affiliate placement.
- The featured banner never shows a Play action without a real launch target.
- Tap targets ≥48 dp; horizontal rows scroll with stable keys.
- Landscape keeps the hierarchy readable and does not stretch artwork excessively.

### Dependencies

- ARVEX-initiated launch tracking for Recently Played.
- Package visibility/launcher discovery for Installed Games.
- Per-metric telemetry for Performance Overview.
- An approved content source and licensing model for Discover/Suggested.

## 2. Game Space

**Status:** V1 mandatory. Implemented through Task 1.8J: installed-game discovery and
classification, adaptive two-tone card library with visible titles, persistent favorites, search,
availability filter, sorting, manual add and hide, and the dynamic platform registry (Android only).
Game launching, collections, uninstall and external platform integrations stay deferred.

### Scope

- Installed game library with artwork/icon and name in the full library.
- Favorites, collections, sort, search, filter.
- Launch game; open store page; open app info.
- Remove from the ARVEX library without uninstalling, where possible.
- Game management: uninstall via system confirmation, storage usage where exposed.
- Track launches initiated by ARVEX for Recently Played.

### Game classification (proposed)

- Start with `ApplicationInfo.category == CATEGORY_GAME` where available.
- Include launcher activities with game-like intent filters only when the classification is
  explainable.
- Allow the user to add or remove a title from the ARVEX library.
- Never claim the library is complete; package visibility may hide apps.
- Do not use `QUERY_ALL_PACKAGES` by default.

### Acceptance criteria (proposed)

- Discovery respects package visibility; empty/partial results are explained.
- Launch failures surface an actionable message.
- Favorites/collections persist locally across restart.
- No silent uninstall or data deletion.
- Sorting is stable and remembered.
- Icon fallback is used when artwork is missing.
- Recently Played records only launches ARVEX initiates, until Usage Access is separately
  approved.

### Dependencies

`PackageManager`/`LauncherApps`, narrow `<queries>`, local persistence, lifecycle-aware list state.

## 3. Performance Center

**Status:** V1 mandatory. Foreground-first; metrics are capability-dependent.

### Scope

- Verified memory usage (available/used), battery level/charging/temperature where exposed, and
  storage.
- CPU usage only where a documented, verified source is readable; mark it unavailable otherwise.
- Thermal status via `PowerManager` where available; present it as a status, not a temperature.
- Temperature and FPS only where a documented API exists; otherwise unavailable.
- Foreground sampling while the relevant ARVEX screen is visible.
- Per-metric availability: Available / Permission required / Unsupported / Temporarily unavailable,
  each with a reason.
- Modes that affect ARVEX's own behavior only (sampling frequency, overlay refresh).

### Acceptance criteria (proposed)

- Every metric displays value, unit, sample time, and source; unavailable metrics show a reason.
- Sampling stops when the screen is not visible. No background monitoring by default.
- No claim of CPU/GPU clock control, device cooling, or system-wide optimization.
- No fabricated CPU/GPU temperatures or FPS.
- Thermal status is not shown as °C.
- Graph axes, labels, and sample times are real; no simulated waveform.
- CPU/FPS are treated as optional and likely unavailable on many devices.

### Dependencies

Per-metric capability detection, foreground lifecycle, optional foreground service only if
background monitoring is separately approved, battery-impact review.

## 4. Gaming Bar

**Status:** V1 mandatory. In-app panel is the baseline; overlay and capture require permission.

### Scope

- **In-app gaming panel** available inside ARVEX without `SYSTEM_ALERT_WINDOW`.
- Optional floating overlay with permission education and request (`SYSTEM_ALERT_WINDOW`).
- Draggable bar with configurable actions: screenshot, record, performance, quick tools.
- Screenshot and screen recording via per-session `MediaProjection` consent and a foreground
  service with a visible notification and stop action.
- Open Game Space/Performance Center/Settings from the bar.
- Persist position and action configuration (DataStore).
- Handle permission revocation and device incompatibility without crashing.
- Defer audio recording.
- No persistent background operation by default.

### Acceptance criteria (proposed)

- The in-app panel works with no overlay permission.
- A floating bar cannot appear before explicit overlay permission.
- Capture shows a persistent notification and a stop action; recording ends on consent revoke.
- Capture never starts without a fresh user consent flow.
- The bar is dismissible and does not block critical system UI.
- Permission revocation while running is handled without crash.
- Secure/DRM content (`FLAG_SECURE`) may appear blank in captures; explain this limitation.
- Overlay input can conflict with games; allow disabling and document the behavior.
- No audio capture in V1.
- No persistent background service by default.

### Dependencies

Optional overlay permission, `MediaProjection`, foreground-service types and notification
permission, MediaStore/SAF, DataStore.

## 5. Portal

**Status:** Approved destination; V1 depth proposed/deferred.

### Scope

- Detect installed emulators and streaming clients.
- Launch supported emulator/platform; explain setup when missing.
- PC remote play/streaming where a supported installed client exists.
- Steam and PC sources only through supported installed clients.
- Linux/desktop environments only through user-installed apps or VMs where hardware/vendor
  supports them.
- Show Available / Setup required / Unsupported with a reason.

### Acceptance criteria (proposed)

- Each source shows availability and a reason; no mystery disabled buttons.
- No bundled copyrighted BIOS, ROMs, proprietary emulator cores, Steam SDK/runtime, Linux, or PC
  infrastructure.
- No claim that PC/Linux features work on unsupported hardware.
- Intents/packages are validated; failed launches show an actionable message.
- Package visibility limits are explained.

### Deferred

Built-in streaming host, bundled emulator cores/BIOS/ROMs, kernel-level features, and a universal
supported-integration list.

## 6. Store

**Status:** Approved destination. Initial scope is catalog + wishlist; commerce is blocked on
commercial, legal, provider, and platform-policy decisions.

### Initial scope (Approved)

- Catalog browsing.
- Product categories.
- Verifiable offer information.
- Local wishlist.

### Deferred (blocked)

- Checkout.
- Orders and transaction history.
- Gift-card redemption or sales.
- In-game top-ups.
- Game purchases.
- DLC and expansions.
- Subscriptions.

### Acceptance criteria (proposed)

- Do not represent an item as purchasable when no verified purchase route exists.
- Prices, taxes, availability, and offers come from an authoritative source; never hardcoded or
  fabricated.
- No dark patterns: no pre-checked subscriptions, fake urgency, or hidden fees.
- Payment data is never stored by ARVEX.
- Wishlist works locally and survives restart.
- No local "orders" or purchase history without a verified provider and transaction record.
- Regional availability and refund policy are explicit when commerce is introduced.

### Blocked

Commerce provider, Google Play billing applicability, publisher/partner agreements, account model,
regional catalog, tax handling, refunds, and legal review.

## 7. Tools

**Status:** Approved destination. Individual tools proposed unless marked V1 mandatory.

| Tool | Purpose | Status |
| --- | --- | --- |
| Device Hub | Device info, sensors, controllers, storage | Proposed |
| Performance Center | Verified metrics and ARVEX-local modes | V1 mandatory |
| Gaming Bar | In-app panel; optional floating overlay | V1 mandatory |
| Connect | Link to PC/companion where supported | Proposed / unverified |
| Studio | Capture organization/editing | Proposed; depth deferred |
| Gaming Utilities | Small utilities (network info, refresh rate, etc.) | Proposed |
| System & Environment Management | Permission/setting shortcuts, capability report | Proposed; must respect sandbox |

### Acceptance criteria (proposed)

- Tools are grouped, and each states required permissions before entry.
- System settings are opened via documented intents; no silent changes.
- Unsupported device capabilities show an explanation, not a disabled mystery button.
- Connect/Studio/System & Environment Management are not presented as complete until their scope
  is approved and verified.

## 8. Cross-cutting requirements

- **Accessibility:** content descriptions for icon-only tiles, 48 dp targets, font scale, landscape,
  controller focus, reduced motion.
- **Performance:** no main-thread I/O, lazy lists, lifecycle-aware sampling, foreground-first
  defaults.
- **Privacy:** minimal permissions, no analytics/telemetry upload without explicit approval,
  Usage Access only after a separate decision, and clear capture consent.
- **Permissions:** request in context with rationale and a denial path; re-check on resume.
- **Reliability:** process death, permission revocation, offline states, and failed intents.
- **Localization:** user-facing strings in `strings.xml`; no hardcoded user-facing text.
- **Honesty:** unavailable metrics, unsupported integrations, and deferred commerce are explained,
  never simulated.
