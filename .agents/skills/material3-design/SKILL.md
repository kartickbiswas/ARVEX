---
name: Material 3 Design
description: Apply Material 3 correctly in ARVEX while preserving the branded dark gaming identity; color roles, typography, components, and theming rules.
---

# Material 3 Design

## Theming

- Use `MaterialTheme.colorScheme`, `typography`, and `shapes` tokens. Do not hardcode colors or
  text sizes in feature composables.
- ARVEX uses a fixed branded dark scheme. Dynamic color is disabled by approved decision
  (`ADR 0003`); do not re-enable it silently.
- Define semantic tokens (`ArvexColors`, `ArvexSpacing`, `ArvexShapes`) in a design-system
  package and consume them through `CompositionLocal` only if plain objects are insufficient.
- V1 is dark-only. Do not add or force a light theme without a new owner decision.

## Color roles

- `background`/`surface` for large areas, `surfaceContainer*` for layering, `primary` for the
  single crimson action per view, `on*` for content.
- Accent is restrained: use crimson for fills, selected state, large labels/icons, and one primary
  action per view. Do not fill whole screens or large cards with crimson.
- `#C81E2E` is only ~3.47:1 on the dark background: do not use it for normal body text. Use the
  lighter accessible text accent for crimson-family text that must meet 4.5:1.
- Verify contrast ratios (4.5:1 for body text, 3:1 for large text/icons and non-text UI). Never
  rely on color alone to convey state; pair with icon or label.

## Components

- Prefer standard M3 components before building custom ones: `Scaffold`, `TopAppBar`,
  `NavigationBar`/`NavigationRail`, `Card`, `ListItem`, `FilledTonalButton`, `FilterChip`,
  `ModalBottomSheet`, `Snackbar`.
- Do not nest cards inside cards or wrap every section in a card. Use spacing, dividers, and
  type hierarchy for structure.
- Touch targets must be at least 48x48 dp; icons without labels need accessible names.
- Use `WindowInsets` and `Scaffold` padding correctly; do not hardcode status-bar heights.
- Avoid Material You "generic dashboard" styling: no floating pill nav, no oversaturated
  gradients, no glow shadows, no decorative blur.

## Typography and spacing

- Use a compact type scale with clear roles: display for rare large brand moments (not the Home
  Featured banner), headline for screen titles, title for sections, body for content, label for
  controls.
- Use a 4/8 dp spacing grid. Section spacing should be consistent across screens.
- Support font scaling up to 200% without clipping; avoid fixed-height text containers.
