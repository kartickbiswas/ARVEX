# ARVEX — Product Overview

**Status:** Phase 0 direction approved. Phase 1 implementation is in progress: Tasks through 2.4E
are committed, Task 2.4F work is uncommitted, and Task 2.4F.4C is awaiting owner review. Items
marked **Proposed**, **Unverified**, or **Deferred** are not approved scope.
**Last updated:** 2026-12-27

## Identity

- **Product:** ARVEX — Beyond Games
- **Platform:** Android (native)
- **Positioning:** A complete Android gaming companion: play, monitor, control.
- **Technical baseline:** Kotlin, Jetpack Compose, Material 3; `minSdk` 29.

## Status legend

| Label | Meaning |
| --- | --- |
| **Approved** | Confirmed product direction; implement as specified. |
| **Proposed** | A recommendation awaiting owner approval. Do not treat as final. |
| **Unverified** | Assumption that still needs testing or device validation. |
| **Deferred** | Explicitly out of the current scope. |
| **Limitation** | Constrained by the Android platform or hardware. |

## Navigation (Approved)

Five top-level destinations, in this order:

1. **Home**
2. **Game Space**
3. **Portal**
4. **Store**
5. **Tools**

No additional top-level destinations are approved. Performance Center and Gaming Bar live under
Tools, with contextual entry points, not as tabs.

On compact widths, the navigation label for Game Space is **Games**; the destination title remains
**Game Space**. The other labels are Home, Portal, Store, Tools. Medium and expanded widths use an
icon-only navigation rail; a compact-height window, such as a phone in landscape, uses a narrower
icon-only rail. Navigation is based on window size classes, not device orientation.

## Home (Approved; ADR 0010)

Home is a gaming-launcher dashboard: a compact branded header and five content areas in this
order:

1. **Featured banner**
2. **Recently Played**
3. **Installed Games**
4. **Performance Overview**
5. **Suggested Games**

The Featured banner uses the bundled local editorial catalog. It advances by manual swipe only,
never auto-rotates, hides itself when no valid item exists, and is never a sponsored placement. It
shows no invented game title, artwork, metadata, or Play action; a Play action appears only with a
real launch target, and an item with no action is not clickable.

Rules:

- **Recently Played** and **Installed Games** show game logos/icons only. No visible game names,
  no metadata rows, and no nested mini-cards or decorative containers.
- Game names remain available to accessibility services (TalkBack) for icon-only tiles.
- A suitable fallback icon is shown when artwork is missing.
- **Featured banner** and **Suggested Games** may use rich artwork, titles, and descriptions.
- The Featured banner uses the bundled local editorial catalog (ADR 0010). Suggested Games must
  use a documented, legitimate content source; until that source is approved, show an honest
  empty state. No sponsored or paid placement.
- Never fabricate game availability, recommendations, prices, or offers.
- Recently Played initially tracks **ARVEX-initiated launches only**. System-wide usage tracking
  requires a future Usage Access decision and is not approved.
- Performance Overview shows only measured device values; unavailable values are labeled with a
  reason.

## Destinations (Approved)

### Game Space
The main gaming library and game management experience: installed games, favorites, collections,
launch, and management actions. Game discovery respects Android package visibility.

### Portal
Detects and launches supported external apps and environments:

- Installed emulator apps and supported platform launchers.
- PC remote-play/streaming clients where installed.
- Steam and PC sources only through supported installed clients.
- Linux/desktop environments only through user-installed apps or VMs where the device supports
  them.

Portal does **not** bundle a Linux runtime, Steam SDK/runtime, emulator cores, BIOS files, ROMs, or
PC infrastructure. It shows Available / Setup required / Unsupported with a reason. The supported
integration list is unresolved pending research and device testing.

### Store
The Store remains one of the five primary destinations.

**Initial scope (Approved):**

- Catalog browsing.
- Product categories.
- Verifiable offer information.
- Local wishlist.

**Deferred until commercial, provider, legal, and platform-policy requirements are verified:**

- Checkout.
- Orders and transaction history.
- Gift-card redemption or sales.
- In-game top-ups.
- Game purchases.
- DLC and expansions.
- Subscriptions.

Do not represent an item as purchasable when no verified purchase route exists. Do not fabricate
prices, discounts, availability, urgency, or purchase history.

### Tools
- Device Hub — device info, sensors, controllers, storage. **Proposed.**
- Performance Center — verified device metrics and ARVEX-local behavior modes. **V1 mandatory.**
- Gaming Bar — in-app gaming panel; optional floating overlay. **V1 mandatory.**
- Connect — link to PC/companion where supported. **Proposed / unverified.**
- Studio — capture organization/editing. **Proposed; depth deferred.**
- Gaming Utilities — small utilities such as network info and refresh rate. **Proposed.**
- System and Environment Management — permission/settings shortcuts and a capability report.
  **Proposed; must respect the Android sandbox.**

## V1 mandatory modules (Approved)

1. **Game Space** — library and game management.
2. **Performance Center** — foreground-first, verified device telemetry and ARVEX-local behavior
   modes. No fabricated temperatures or FPS, no misleading boost claims, and no background
   monitoring by default.
3. **Gaming Bar** — in-app gaming panel that works without special overlay permission. A floating
   overlay is optional and requires explicit user authorization. Screen capture requires user
   consent and appropriate foreground-service behavior. Audio recording is deferred. No persistent
   background operation by default.

All five destinations remain part of the product direction even where V1 depth differs.

## Product principles

- Professional, content-first dark gaming interface with a restrained crimson accent.
- Dark-only V1; Material dynamic color is disabled.
- Local-first where practical; no paid service is required for core functionality.
- Honest capabilities: never fabricate telemetry, FPS, temperatures, availability, or improvements.
- No advertisements, sponsored content, affiliate placement, or dark purchase patterns.
- Broad device compatibility with graceful degradation and clear explanations.
- Accessibility and real-device behavior are part of the definition of done.

## Non-goals (Deferred)

- iOS or web client.
- Social network, chat, or user-generated content platform.
- Cloud game streaming infrastructure operated by ARVEX. Client-based remote play is allowed where
  a supported installed client exists.
- Root-only functionality as a core requirement.
- Advertising or affiliate monetization.
- Bundled Linux runtime, emulator cores, BIOS, ROMs, or PC infrastructure.
- Tablet/foldable-specific layouts beyond responsive phone layouts.
- Account system in V1 (local-first profile; optional account later).

## Open product questions (Proposed / Unverified)

- Exact official crimson brand value and final accessible text accent. **Unresolved.**
- Exact navigation library and version compatible with the current Kotlin/Compose/AGP baseline.
  **Unresolved.**
- Dependency alignment scope and versions. **Unresolved.**
- Whether future Usage Access is acceptable for system-wide Recently Played. **Unresolved.**
- Suggested Games content source, licensing, and moderation. **Unresolved.** The Featured banner
  uses the bundled local editorial catalog (ADR 0010); Suggested Games shows an honest empty
  state until its source is approved.
- Store commercial provider, Google Play billing applicability, publisher agreements, tax,
  refunds, and regional availability. **Unresolved / Blocked.**
- Background performance monitoring beyond foreground-first behavior. **Unresolved.**
- Real-device capability validation for telemetry, overlay, capture, and external app launching.
  **Unresolved.**
- Detailed Portal integration support list. **Unresolved.**
- Persistence schema details and when Room is justified. **Unresolved.**
- Gaming Bar audio recording scope. **Deferred.**
