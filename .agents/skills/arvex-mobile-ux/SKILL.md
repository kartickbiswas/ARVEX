---
name: ARVEX Mobile UX
description: Design and review ARVEX screen flows for a five-destination Android gaming app, including Home hierarchy, Game Space, Portal, Store, Tools, controller use, and landscape.
---

# ARVEX Mobile UX

## Navigation model

Exactly five top-level destinations, always in this order:

1. **Home** — featured banner, recently played, installed games, performance overview, suggested
   games.
2. **Game Space** — library, collections, favorites, game management.
3. **Portal** — emulators, PC streaming/remote play, Steam and supported PC sources, Linux/desktop
   environments where supported.
4. **Store** — initial scope is catalog browsing, product categories, verifiable offer
   information, and a local wishlist. Checkout, orders, gift cards, top-ups, purchases, DLC, and
   subscriptions are deferred until commercial/legal/policy requirements are verified.
5. **Tools** — Device Hub, Performance Center, Gaming Bar, Connect, Studio, Gaming Utilities,
   System & Environment Management.

Rules:
- Do not add a sixth tab, a floating action button that opens a new destination, or a hidden
  drawer that replaces the five destinations.
- On compact widths, Game Space uses the short label **Games**; the destination title remains
  **Game Space**.
- Performance Center and Gaming Bar are opened from Tools (or contextual entry points) but are
  mandatory V1 modules. Gaming Bar is not a top-level tab.
- Back behavior: each destination keeps its own scroll and selection state; back returns toward
  Home, never exits from a deep tool without a predictable path.

## Home

- Home has a header and five content areas, in this order: **Featured banner**, Recently Played,
  Installed Games, Performance Overview, Suggested Games. There is **no Discover section**.
- The Featured banner uses the bundled local editorial catalog: manual swipe only, no automatic
  rotation, no ads or sponsored placement, and hides itself when no valid item exists (ADR 0010).
- Recently Played and Installed Games are **artwork-only**. Do not put visible game names,
  subtitles, or nested cards under them. Game names must remain available through accessibility
  descriptions, and missing artwork uses a fallback icon.
- Featured and Suggested Games may show approved artwork, title, and a short description from a
  documented, legitimate source with recorded provenance. No sponsored or paid placement.
- Performance Overview shows only measured values with a clear "unavailable" state. Never show
  a fake percentage or animated graph with invented data.
- Empty states: explain how to add or play a game; do not show fabricated sample games.

## Game Space

- Primary actions: launch, install/open, favorite, add to collection, manage (uninstall, clear
  app cache only through the system where possible).
- Filter/sort controls must be visible and understandable; avoid hidden gestures.
- Grid is the default; respect icon-only conventions for dense rows but allow names in the full
  library grid.
- Never silently uninstall or modify another app; confirm destructive actions.

## Portal, Store, and Tools

- Portal must state capability per source: available, requires setup, unsupported on this
  device. It launches supported user-installed apps/environments; do not present Steam/PC/Linux
  or bundled emulator infrastructure as guaranteed.
- Store must not use dark patterns: no fake countdowns, pre-checked subscriptions, or hidden
  costs. Do not represent an item as purchasable without a verified purchase route; never store
  payment data.
- Tools groups capabilities by function and shows permission requirements before entry.
- Device Hub and Performance Center must explain unavailable telemetry instead of hiding it.
- Performance Center is foreground-first; Gaming Bar's in-app panel works without overlay
  permission, and floating overlay/capture require explicit user authorization.

## Interaction and layout

- Support one-handed use: primary actions in the lower half where practical; avoid critical
  controls in the top corners.
- Touch targets >= 48 dp. Do not rely on long-press for discoverability; provide visible
  alternatives.
- Adaptive layout: use window size classes, not orientation alone. Compact width uses a bottom
  bar; medium/expanded width uses a navigation rail. Keep content width readable.
- Controller: support D-pad focus traversal and visible focus states. Do not promise universal
  button remapping; remapping is per supported device/API.
- Respect system font scale, dark theme, reduce-motion, and inset/cutout behavior.
- Do not add advertisements, sponsored content, or engagement bait.
