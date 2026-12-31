# ARVEX — Design System

**Status:** Phase 0 direction accepted (dark-only V1, dynamic color disabled, semantic Material 3
roles, adaptive navigation). Exact brand value and accessible accent remain provisional pending
verification.
**Last updated:** 2026-12-27

The reference images in `UI Reference Images/` define the visual target: near-black surfaces,
restrained crimson accent, compact typography, content-first layout. They are mood boards, not
pixel specifications. Where a reference conflicts with the approved product direction, the product
direction wins.

## 1. Design principles

- Dark-only for V1. Do not add a light theme.
- Disable Material dynamic color. The ARVEX identity is fixed.
- Restrained crimson: accent, not decoration. One primary crimson action per view.
- Content first: hierarchy comes from type, spacing, surface steps, and alignment.
- No decorative glow, neon, or gradient ornament. Functional artwork scrims are allowed.
- Material 3 components and roles are the default; custom styling is applied through tokens.
- Accessibility is a requirement, not a polish pass.

Formal decision: `Docs/decisions/0003-dark-design-system.md`.

## 2. Known reference divergences

| Reference | Approved direction |
| --- | --- |
| Four-item bottom bar (Home, Games, Performance, Settings) | Five destinations: Home, Game Space, Portal, Store, Tools |
| Game names under Recently Played | Icon-only Recently Played and Installed Games |
| Featured hero on Home | Approved as a compact editorial banner from a local catalog (ADR 0010): manual swipe only, no auto-rotation, no ads, hidden when empty |
| Red glow, neon edges, decorative gradients | Prohibited as decoration |
| Glowing performance ring/line graph | May only plot real samples with real axes and labels |
| Brighter reference red | Provisional `#C81E2E`; official brand value still unresolved |

The landscape reference's top navigation and stats strip are not approved global patterns. A stats
strip may inform the Performance Center header only.

## 3. Color

### 3.1 Provisional brand value

`#C81E2E` is retained as the provisional crimson brand fill. The owner approved the crimson
direction, not this exact value. Do not replace the brand identity without an official brand-asset
review.

Measured contrast for the provisional value:

| Pair | Ratio | Result |
| --- | ---: | --- |
| `#C81E2E` on `#0A0A0C` background | **3.47:1** | Fails 4.5:1 for normal text; passes 3:1 for large text/icons |
| `#C81E2E` on `#121215` surface | **3.28:1** | Same restriction |
| White `#FFFFFF` on `#C81E2E` | 5.70:1 | Passes for button/content text |
| `#F26B78` accentText on `#0A0A0C` | 6.73:1 | Passes for normal text |
| `#F26B78` accentText on `#121215` | 6.37:1 | Passes for normal text |
| `#0A0A0C` on `#F26B78` | 6.73:1 | Passes for content on the light accent |
| `#71717A` outlineStrong on `#0A0A0C` | 4.09:1 | Passes for non-text UI and ≥3:1 focus boundaries |
| `#71717A` outlineStrong on `#121215` | 3.87:1 | Passes for non-text UI |
| `#F4F4F5` on `#0A0A0C` | 18.00:1 | Passes |
| `#A1A1AA` on `#121215` | 7.30:1 | Passes |
| `#6B6B73` disabled on `#121215` | 3.54:1 | Disabled text is exempt; do not use for essential metadata |
| `#2A2A31` outline on `#0A0A0C` | **1.39:1** | Decorative divider only; not a focus indicator |
| `#2A2A31` outline on `#121215` | **1.31:1** | Decorative only |
| `#3FB950` success on background | 7.79:1 | Passes |
| `#D29922` warning on background | 7.84:1 | Passes |
| `#F85149` error on background | 5.90:1 | Passes |

### 3.2 Semantic tokens and Material 3 roles

| Token | Value | Material 3 role | Use |
| --- | --- | --- | --- |
| `background` | `#0A0A0C` | `background` | App background, window background |
| `onBackground` | `#F4F4F5` | `onBackground` | Content on background |
| `surface` | `#121215` | `surface` | Cards, sheets, navigation surfaces |
| `onSurface` | `#F4F4F5` | `onSurface` | Primary content on surfaces |
| `surfaceElevated` | `#1A1A1F` | `surfaceContainerHigh` / `surfaceVariant` | Menus, pressed/selected containers |
| `onSurfaceVariant` | `#A1A1AA` | `onSurfaceVariant` | Metadata, supporting text |
| `outline` | `#2A2A31` | `outline` | Decorative 1 dp dividers only |
| `outlineStrong` | `#71717A` | `outlineVariant` (semantic override) | Interactive borders; 4.09:1 on background, 3.87:1 on surface |
| `primary` | `#C81E2E` (provisional) | `primary` | Crimson fills, selected indicators, large labels/icons |
| `onPrimary` | `#FFFFFF` | `onPrimary` | Content on crimson |
| `primaryContainer` | `#3A0D12` | `primaryContainer` | Low-emphasis crimson surfaces |
| `onPrimaryContainer` | `#FFD9DC` | `onPrimaryContainer` | Content on primary container |
| `accentText` | `#F26B78` (provisional) | `secondary` / semantic text accent | Crimson-family text and focus where ≥4.5:1 is required |
| `onAccentText` | `#0A0A0C` | `onSecondary` | Content on the light accent |
| `textDisabled` | `#6B6B73` | custom (not a role) | Disabled content only |
| `success` | `#3FB950` | custom status color | Available/healthy |
| `onSuccess` | `#0A0A0C` | custom status color | Content on success |
| `warning` | `#D29922` | custom status color | Degraded/limited |
| `onWarning` | `#0A0A0C` | custom status color | Content on warning |
| `error` | `#F85149` | `error` | Failure |
| `onError` | `#0A0A0C` | `onError` | Content on error |
| `focusRing` | `#F26B78` (provisional) | custom | 2 dp focus ring with 1 dp offset |

`success` and `warning` are ARVEX status colors, not Material 3 roles. Map the rest into
`ColorScheme` so standard components inherit correct colors.

### 3.3 Contrast rules

- Normal text must be ≥4.5:1; large text (≥24 sp regular or ≥18.66 sp bold) and non-text UI must
  be ≥3:1.
- `#C81E2E` is **not** used for normal body text on dark backgrounds. Use `accentText` for
  crimson-family text that must meet 4.5:1.
- White on crimson is allowed for filled buttons and primary actions.
- `outline` is decorative. Use `outlineStrong` or `focusRing` for interactive boundaries and
  focus.
- Never use color alone to communicate state. Pair color with an icon or label.
- Re-measure after the official brand value and final surfaces are approved.

### 3.4 Color usage restrictions

- No large crimson fields, neon colors, glow, or decorative gradients.
- One primary crimson action per view; secondary actions are neutral or outlined.
- Depth uses surface steps and 1 dp outlines, not shadows or glow.
- Functional scrims over artwork are allowed for text legibility; decorative overlays are not.

## 4. Typography

Use the Material 3 type scale with the system font initially. A custom font requires license,
binary-size, and rendering review.

| Role | Size / line height | Weight | Use |
| --- | --- | --- | --- |
| `displayLarge` | 57 / 64 sp | 400 | Rare brand moments; not for dense screens |
| `displayMedium` | 45 / 52 sp | 400 | Large hero text only |
| `displaySmall` | 36 / 44 sp | 400 | Large feature headings |
| `headlineLarge` | 32 / 40 sp | 400 | Screen titles on expanded layouts |
| `headlineMedium` | 28 / 36 sp | 400 | Screen titles |
| `headlineSmall` | 24 / 32 sp | 400 | Major section groupings |
| `titleLarge` | 22 / 28 sp | 500 | Top app bar, primary section title |
| `titleMedium` | 16 / 24 sp | 500 | Card titles, list headers |
| `titleSmall` | 14 / 20 sp | 500 | Compact emphasis |
| `bodyLarge` | 16 / 24 sp | 400 | Primary body content |
| `bodyMedium` | 14 / 20 sp | 400 | Secondary body content |
| `bodySmall` | 12 / 16 sp | 400 | Supporting text, captions |
| `labelLarge` | 14 / 20 sp | 500 | Buttons, navigation labels |
| `labelMedium` | 12 / 16 sp | 500 | Chips, metadata |
| `labelSmall` | 11 / 16 sp | 500 | Dense labels |

Rules:

- Do not introduce arbitrary sizes outside the scale. Use the nearest role.
- Support font scaling to 200%: allow wrapping, avoid fixed text heights, and never rely on
  ellipsis for essential content.
- Keep body line height comfortable; do not compress below the table values.
- Use sentence case for labels unless a brand asset requires otherwise.

## 5. Spacing, shape, and elevation

### Spacing

- 4 dp base grid: 4, 8, 12, 16, 24, 32, 48.
- Screen padding: 16 dp compact, 24 dp medium, 32 dp expanded, plus window insets.
- Section spacing: 24 dp between major Home sections; 8–12 dp within a section.
- Minimum interactive target: 48 × 48 dp, even when the visual is smaller.

### Shape

| Token | Radius | Use |
| --- | ---: | --- |
| `extraSmall` | 4 dp | Small chips/indicators |
| `small` | 8 dp | Inputs, compact surfaces |
| `medium` | 12 dp | Game tiles, cards |
| `large` | 16 dp | Sheets, dialogs |
| `extraLarge` | 28 dp | Large modal surfaces |
| Full | 50% | Pills, avatars |

Map these to the Material 3 shape scale; do not invent arbitrary radii.

### Elevation

- Standard Material 3 elevation is allowed for dialogs, sheets, menus, and other modal surfaces.
- Do not use drop shadows or glow to create hierarchy in normal content.
- Use surface steps and 1 dp outlines for content hierarchy.
- Focus ring: 2 dp `focusRing` with a 1 dp offset; verify ≥3:1 against the adjacent surface.

## 6. Adaptive layout and navigation

Use window size classes based on available width and height, not device orientation. A landscape
phone may still be compact width, and it is compact height. Portrait and landscape use the same
rules; rotating must not lose per-destination state. A tablet or unfolded device can use the rail
in either orientation.

| Window | Navigation | Content behavior |
| --- | --- | --- |
| Compact width, comfortable height | Bottom navigation bar, five items | Single column; horizontal rows scroll |
| Compact height (<480 dp), any width | Icon-only rail, 56 dp | Content gets the remaining width |
| Medium (600–839 dp) or expanded (≥840 dp), comfortable height | Icon-only rail, 80 dp | Wider grids; content max width |

Rules:

- Five destinations: Home, Game Space, Portal, Store, Tools.
- Compact label for Game Space is **Games**; the destination title remains **Game Space**.
- Both rails are icon-only. Visible labels exist only in the compact bottom bar; each rail item
  still exposes its full destination name to accessibility services.
- The rail consumes leading space; it does not overlay content.
- The rail width is the visible rail. A start inset, such as a display cutout in landscape, is
  added around the rail and never taken out of its width.
- Preserve per-destination scroll position and back stack when switching.
- Respect insets, display cutouts, and gesture/navigation bar areas.
- Do not place Gaming Bar or capture controls inside the top-level navigation graph.

Proposed responsive starting points (validate in Phase 1):

- Home Recently Played: one horizontal row on all widths; show more items as width grows.
- Installed Games: 3 columns compact, 4–5 medium, 6 expanded.
- Featured banner: full-width carousel within the content max width; height per §8.
- Suggested Games: 2 columns compact, 3 medium, 4 expanded.
- Max content width: ~1200 dp on expanded; do not stretch cards edge to edge.
- Artwork keeps a fixed aspect ratio and uses `ContentScale.Crop`; do not stretch.

## 7. Components

- **Screen scaffold:** background, screen horizontal padding, and optional scrolling. The app shell
already applies window insets once, so the scaffold adds them only when asked. The shell owns the
snackbar host.
- **Section header:** title plus optional text action; no card wrapper.
- **Icon-only game tile:** 1:1 artwork, 12 dp radius, no visible text, no nested container.
  `contentDescription` exposes the game name; role is a button; target ≥48 dp.
- **Fallback game artwork:** generic gamepad glyph on the surface background, no visible name, no
  nested card. `contentDescription` still exposes the game name.
- **Rich media card:** artwork + title + optional description. Allowed only for the featured banner
  and Suggested Games. No sponsored badge or paid placement.
- **Status chip:** icon + label + color; never color alone.
- **Metric tile:** value, unit, label, sample time, and source; explicit unavailable reason.
- **Empty/error state:** icon, short reason, one action. No fake games, metrics, or offers.
- **Navigation bar item:** icon + label, 48 dp target, crimson selected indicator, visible focus
  state.
- **Navigation rail item:** icon only, 48 dp target, full destination name in semantics, crimson
  selected indicator and capsule, visible focus state.

## 8. Home composition

Home is a gaming-launcher dashboard: a compact branded header and five content areas in this order
(ADR 0010).

1. **Featured banner** — bundled editorial catalog; manual swipe only, no auto-rotation; hidden when
   empty; artwork drawn in Compose (a game-tile shelf, a bar chart), never abstract circles or
   diagonal bands; short copy; height 160–240 dp in portrait and 112–148 dp in a compact-height
   window, growing with the font scale (Task 2.2C).
2. **Recently Played** — horizontal row; artwork only; 12 dp rounded square; no names, metadata, or
   nested containers.
3. **Installed Games** — icon row; artwork only; 12 dp rounded square; no names, metadata, or nested
   containers.
4. **Performance Overview** — four cards: memory (percent, used and total), battery (percent and
   charging state), battery temperature (its own card, labelled as battery, in °C) and thermal
   status (Android's severity word). System CPU utilization is a fifth card only when a reliable
   reading exists. Unavailable states are one compact line, and the full explanation sits in a
   dialog opened by the section header's **Details** action.
5. **Suggested Games** — 16:9 artwork cards with title, genre, platform and an external indicator;
   12 dp rounded square; no sponsored or paid placement; no subtitle. Without cleared artwork the
   card shows a single muted initial over a 2 dp crimson rule, which reads as finished art.

The section order is fixed. Recently Played and Installed Games sit side by side from 600 dp of
width, and the section gap drops from 24 dp to 16 dp in a compact-height window. The performance
card count follows window width and font scale, never the orientation.

The header shows the approved ARVEX logo and wordmark, with the profile entry visible but not
interactive until its destination exists. The featured banner is a presentation surface, never a
sponsored placement.

Rules:

- The featured banner shows no invented game title, artwork, metadata, or Play action; a Play
action appears only with a real launch target, and an item with no action is not clickable.
- The featured banner never advances by itself. Pagination dots are subtle and outside the touch
  target area.
- Suggested Games artwork is original ARVEX artwork, publisher artwork with documented permission,
  or the neutral fallback; never unlicensed publisher art.
- Game names for icon-only tiles are exposed to TalkBack, not shown visually.
- No visible text labels under Recently Played or Installed Games artwork.
- No nested mini-cards or decorative containers around game icons.
- The Featured banner uses the bundled local editorial catalog (ADR 0010). Suggested Games must use
  a documented, legitimate content source. Until a Suggested Games source is approved, show an
  honest empty state.
- Never fabricate game availability, recommendations, prices, or offers.
- Empty states explain how content appears; they do not show sample games.

## 9. Accessibility

- **TalkBack:** every icon-only game tile announces the game name and action, for example
  “Open <game name>.” Decorative artwork uses `contentDescription = null`.
- **Touch targets:** ≥48 × 48 dp, with adequate spacing between targets.
- **Contrast:** follow §3.3; re-measure final tokens.
- **Font scaling:** verify at 100%, 150%, and 200%; allow wrapping; avoid clipped labels.
- **Focus:** visible 2 dp focus ring for controller/D-pad and keyboard use; logical focus order.
- **Motion:** respect reduced-motion settings (see §10).
- **Status:** announce errors, empty states, and permission changes; do not rely on color alone.
- **Orientation:** portrait and landscape must preserve hierarchy and reachability.
- **Navigation labels:** the widest label is measured at its true scaled size. If it fits on one line in one item, labels are shown. Otherwise the whole bottom bar is icon-only, all five destinations stay, and the full destination name stays in the accessible name. Font scaling is never disabled and text is never shrunk. The 200% font truncation (“Gam…”) found in the Task 2.2B review was fixed in Task 2.2C final corrections and is checked by an instrumented test.

## 10. Motion

- Transitions: 150–250 ms, purposeful, with standard Material easing.
- Respect reduced motion via the system animator duration scale / Compose motion scale.
- No looping ambient animation behind content.
- Loading uses a restrained skeleton or spinner; never a fake graph or pre-baked performance
  waveform.
- Any performance graph plots real samples with real axes, labels, and sample times.
- Provide pressed, selected, and focused feedback for tiles, navigation items, and buttons.

## 11. Imagery

- Use brand assets from `Icons/`; confirm ownership before public distribution.
- Game artwork comes from the user's installed apps, a licensed source, or the user's library.
  Do not ship copyrighted cover art.
- Do not stretch or crop key artwork; use consistent aspect ratios and `ContentScale.Crop`.
- Keep logo clear space and minimum size; do not place the logo on busy artwork without a
  functional scrim.
- Functional scrims are allowed for text legibility over artwork. Decorative gradients, glow, and
  neon overlays are prohibited.
- Missing or failed icons use the fallback artwork rule in §7.

## 12. Dark theme and system UI

- The app is dark-only for V1; do not follow the system light theme.
- Set the window background to `#0A0A0C` to avoid a white launch flash.
- Use light status/navigation bar icons over the dark background; configure edge-to-edge behavior.
- The XML theme must be a dark platform theme; the current light template theme is replaced in
  Phase 1.
- Dynamic color is disabled; do not derive the palette from the user's wallpaper.
- Splash/launch branding uses the dark background and approved brand asset.

## 13. Unresolved design decisions

1. Official brand crimson value (current `#C81E2E` is provisional).
2. Final accessible text accent (current `#F26B78` is provisional).
3. Final focus-ring token and measured contrast.
4. Exact window-size-class library/artifact and version.
5. Visual verification of the compact “Games” label at 200% font scale.
6. Final grid column counts and max content width on real devices.
7. Whether any custom font is licensed and worth the binary-size cost.
8. Tablet/foldable-specific layouts (deferred).
