---
name: ARVEX Design System
description: Apply the ARVEX dark gaming design language consistently across Compose screens, including tokens, color, typography, spacing, surfaces, accessibility, and the Home artwork rules.
---

# ARVEX Design System

Source of truth: `Docs/ARVEX-Design-System.md` and `UI Reference Images/`.
The reference images are visual inspiration; the approved product direction in
`AGENTS.md` and the ADRs overrides any conflict (for example, navigation must stay at five
destinations, Home game rows are icon-only, and Home uses the approved Featured banner without
a Discover section).

## Status of tokens

The dark-only direction, semantic Material 3 roles, dynamic-color disablement, and accessible
contrast rules are **accepted** (`Docs/decisions/0003-dark-design-system.md`). The exact brand
crimson and the lighter text accent remain **provisional** until checked against official brand
assets. Define tokens once in the theme package; do not hardcode them across features.

## Color tokens

| Token | Value | Use |
| --- | --- | --- |
| `background` | `#0A0A0C` | App/window background |
| `surface` | `#121215` | Cards, sheets, nav surfaces |
| `surfaceElevated` | `#1A1A1F` | Pressed/selected surfaces, menus |
| `outline` | `#2A2A31` | Decorative dividers only; not focus |
| `outlineStrong` | `#71717A` | Interactive borders (≥3:1) |
| `primary` (crimson) | `#C81E2E` (provisional) | Fills, selected indicators, large labels/icons |
| `onPrimary` | `#FFFFFF` | Content on crimson |
| `accentText` | `#F26B78` (provisional) | Crimson-family text/focus (≥4.5:1) |
| `textPrimary` / `onSurface` | `#F4F4F5` | Titles and body |
| `textSecondary` / `onSurfaceVariant` | `#A1A1AA` | Supporting metadata |
| `textDisabled` | `#6B6B73` | Disabled only |
| `success` | `#3FB950` | Healthy/available status |
| `warning` | `#D29922` | Degraded/limited status |
| `error` | `#F85149` | Failure |

Rules:
- Crimson is an accent, not a background. One primary crimson action per view; no full-width
  crimson sections.
- `#C81E2E` on the dark background is ~3.47:1: do not use it for normal body text. Use
  `accentText` for crimson-family text that must meet 4.5:1; white on crimson is ~5.70:1.
- `outline` is ~1.39:1: decorative only. Use `outlineStrong` or the focus ring for interactive
  boundaries.
- Never use neon, glow, or decorative gradients. Functional artwork scrims are allowed. Depth
  comes from surface steps and 1 dp outlines, not shadows.
- Always verify contrast; adjust text tokens rather than lowering contrast for style.

## Typography

Use the full Material 3 type scale with the system font initially: `displayLarge` through
`labelSmall`, with the exact sizes/line heights in `Docs/ARVEX-Design-System.md`. Do not invent
intermediate sizes. Support font scaling to 200%; allow wrapping and avoid fixed text heights.
A custom font requires license, size, and rendering review.

## Spacing and shape

- 4 dp base grid; standard gaps 8/12/16/24/32.
- Screen horizontal padding: 16 dp compact, 24 dp medium, 32 dp expanded, plus insets.
- Corner radius: 12 dp cards/tiles, 16 dp sheets, 28 dp large modal surfaces; chips/pills fully
  rounded. Avoid arbitrary radii.
- Section spacing 24 dp; do not wrap sections in cards just to separate them.
- Minimum interactive target: 48 × 48 dp.

## Home composition rules

- Home has a header and five content areas, in this order: **Featured banner**, Recently Played,
  Installed Games, Performance Overview, Suggested Games. There is **no Discover section**.
- **Featured banner**: fixed-height editorial carousel from the bundled local editorial catalog;
  manual swipe only, no automatic rotation, no ads or sponsored placement, and hidden when no
  valid item exists (ADR 0010).
- **Recently Played**: horizontally scrolling row of game artwork only. No visible names, no
  nested cards, no metadata rows. Expose the game name through `contentDescription`.
- **Installed Games**: grid or row of icons/logos only. No visible names, no nested containers.
  Expose names through `contentDescription`.
- Missing artwork: use the approved fallback icon with no visible name.
- **Featured** and **Suggested Games**: approved artwork, title, and short description allowed
  from a documented, legitimate source with recorded provenance.
- Do not add advertisements, sponsored rows, paid placement, or fabricated availability.
- Empty states explain how content appears; never show sample games as if installed.

## Components and adaptive behavior

- Compact width: bottom navigation with five items, icon + label, crimson selected indicator.
- Medium/expanded width: navigation rail on the leading edge, based on window size classes.
- Compact label for Game Space is **Games**; the destination title remains **Game Space**.
- Use plain icon buttons for search/profile/settings; provide content descriptions.
- Loading, empty, and error states must be designed, not left blank.
- Any telemetry graph plots real samples with real axes and labels; no fake gauges or waveforms.
