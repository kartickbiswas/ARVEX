# ADR 0003 — Dark Design System and Adaptive Presentation

- **Status:** Accepted
- **Date:** 2026-12-11
- **Deciders:** ARVEX project owner

## Context

The current app uses the Android Studio template theme: purple Material defaults, dynamic color,
a light XML window theme, and only a partial typography override. The approved product direction is
a professional, content-first dark gaming interface with a restrained crimson accent. The Phase 1
review found contrast and Material 3 mapping issues that must be settled before implementation.

## Decision

The owner approved the following design direction:

1. **Dark-only V1 theme.** No light theme is required for V1.
2. **Disable Material dynamic color.** Dynamic color would override the ARVEX identity.
3. **Restrained crimson identity.** The existing proposed value `#C81E2E` is retained as a
   provisional brand fill until checked against official brand assets. Do not replace the brand
   identity without an approved asset review.
4. **Semantic Material 3 roles.** Map custom tokens to `ColorScheme` roles so standard components
   inherit correct colors.
5. **Accessible text and focus contrast.** `#C81E2E` is not used for small body text on dark
   backgrounds because its measured contrast is below 4.5:1. A lighter accessible semantic accent
   may be used for text and focus indicators, subject to measurement.
6. **Full Material 3 typography scale** using the system font initially. A custom font requires
   license and size review.
7. **Spacing and shape tokens** on a 4 dp grid, with Material 3 shape roles.
8. **Standard Material 3 elevation** for dialogs, sheets, and menus; decorative glow and
   drop-shadow ornament are prohibited.
9. **Adaptive navigation via window size classes.** Compact width uses a bottom bar; medium and
   expanded widths use a navigation rail.
10. **Compact navigation label "Games"** for the Game Space destination. The destination's actual
    title remains **Game Space**.
11. **Accessibility:** icon-only game tiles expose names through TalkBack, 48 dp minimum targets,
    font-scale support, reduced-motion support, and visible focus states.
12. **Fallback artwork** for missing game icons.
13. **Functional artwork scrims** are allowed for legibility; decorative gradients, glow, and neon
    are not.
14. **No fake telemetry graphs.** Any graph plots real samples with real axes and labels.

## Consequences

- The first screen will look like ARVEX rather than a Material template.
- Disabling dynamic color removes a user personalization feature but preserves brand identity.
- Accessibility rules may constrain accent usage; the design must use surface, type, and shape for
  hierarchy rather than low-contrast color.
- Adaptive layouts add some initial complexity but avoid orientation-specific hacks.
- The provisional brand color may change after official asset verification; tokens centralize the
  update.

## Alternatives considered

- **Dynamic color on:** rejected for brand consistency.
- **Light/dark dual theme in V1:** deferred; dark-only is the approved V1 scope.
- **Using crimson for all text:** rejected; insufficient contrast.
- **Custom navigation labels/pattern:** rejected; five destinations use standard adaptive
  navigation.
- **Glow/gradient-heavy gaming aesthetic:** rejected as decorative and inconsistent with the
  content-first direction.

## Outstanding verification requirements

- Obtain the official brand crimson value from brand assets and measure contrast.
- Validate the accessible text accent against the final background/surface tokens.
- Validate focus-indicator contrast (target ≥3:1).
- Verify typography and layout at 200% font scale on a real device.
- Confirm the system font choice or approve a licensed custom font.
- Verify window-size-class breakpoints on compact, medium, and expanded devices.
