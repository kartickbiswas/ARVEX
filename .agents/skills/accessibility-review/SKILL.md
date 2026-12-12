---
name: Accessibility Review
description: Ensure ARVEX is usable with TalkBack, large fonts, switch access, and low-vision settings across portrait and landscape.
---

# Accessibility Review

## Semantics

- Every icon-only control needs a meaningful `contentDescription`; decorative artwork uses
  `contentDescription = null`.
- Prefer `Modifier.semantics { role = ...; stateDescription = ... }` over duplicated text.
- Group related content with `mergeDescendants` where a card should read as one item.
- Announce dynamic changes (loading finished, error) with `liveRegion` or a snackbar.
- Do not use `clickable` on a container without also exposing the action and label.

## Interaction

- Touch targets >= 48x48 dp, with >= 8 dp separation between adjacent targets.
- Focus order follows visual order; keyboard/D-pad and controller navigation work.
- All actions are reachable without gestures that require precision; provide alternatives to
  drag, long-press, and multi-finger gestures.
- Respect `LocalMotionDurationScale` and system "remove animations"; do not rely on animation
  to convey state.

## Visual

- Body text contrast >= 4.5:1; large text/icons >= 3:1. Check crimson-on-dark combinations.
- Support font scale up to 200%: no clipped labels, no fixed-height text rows, allow wrapping.
- Do not encode state by color alone; pair with icon, label, or shape.
- Test in portrait and landscape, with display cutouts and three-button/gesture navigation.

## Verification

- Enable TalkBack and navigate each screen without looking at the screen.
- Set display size and font size to maximum; check Home, Game Space, and Tools.
- Run Android Studio's Accessibility Scanner on key screens when a device is available.
- Compose tests: assert `contentDescription`, `isSelectable`, and `hasClickAction`.
- Report which checks were run on a device and which were only inspected in code.
