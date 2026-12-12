# ADR 0008 — Navigation Strategy

- **Status:** Accepted
- **Date:** 2026-12-11
- **Deciders:** ARVEX project owner
- **Accepted scope:** navigation direction only. The exact library and version are not accepted and
  must be verified before any dependency change.

## Context

ARVEX has exactly five top-level destinations. The Phase 1 review found that the project has no
navigation library and no state-restoration strategy. It also found that landscape alone is not a
sufficient adaptive breakpoint.

## Decision

1. **Use official Android navigation APIs.** Do not build a custom back stack.
2. **Five top-level destinations, in order:** Home, Game Space, Portal, Store, Tools.
3. **Adaptive navigation:** compact width uses a bottom bar; medium and expanded widths use a
   navigation rail, based on window size classes.
4. **Compact label:** the Game Space item uses the short label **"Games"**; the destination title
   remains **Game Space**.
5. **Preserve state per destination** (scroll position and back stack) when switching destinations.
6. **Support back navigation and state restoration** across configuration change and process death.
7. **Services and overlays live outside the navigation graph.** Gaming Bar/capture services are not
   destinations.
8. **Deep links are deferred** until Portal/Store routes are defined.
9. **The exact navigation library and version are unresolved.** Verify compatibility with the
   current Kotlin/Compose/AGP versions before adding it.

## Consequences

- Navigation behavior is predictable and uses supported platform patterns.
- Adaptive layout is based on available width, not device orientation.
- The project cannot implement the shell until the library/version check is complete.
- Multiple back stacks add complexity but preserve user context.

## Alternatives considered

- **Custom back stack:** rejected.
- **Orientation-based rail:** rejected; window size classes are more robust.
- **Single back stack without per-tab state:** rejected; poor UX for a five-destination app.
- **Deep links now:** deferred until routes exist.

## Outstanding verification requirements

- Verify the current official navigation library and version for this Compose/Kotlin/AGP baseline.
- Confirm multiple-back-stack and predictive-back support.
- Define deep-link routes for Portal/Store later.
- Verify state restoration on a real device, including process death.
- Confirm compact/medium/expanded breakpoints.
