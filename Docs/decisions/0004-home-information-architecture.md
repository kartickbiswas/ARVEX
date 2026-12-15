# ADR 0004 — Home Information Architecture

- **Status:** Superseded by ADR 0009 (section list and featured-banner amendment)
- **Date:** 2026-12-11
- **Deciders:** ARVEX project owner

## Context

The Phase 1 review found a contradiction: the Design System and Feature Specification introduced a
"Featured" section that was not part of the approved Home structure. It also found that the data
source for Recently Played and the content source for Discover/Suggested Games were undefined.
The owner has now fixed the Home structure.

## Decision

1. **Home contains exactly five sections, in this order:**
   1. Recently Played
   2. Installed Games
   3. Performance Overview
   4. Discover
   5. Suggested Games
2. **There is no Featured section.** Featured is not approved and must not appear in Home
   documentation or implementation.
3. **Recently Played and Installed Games:**
   - Show only game logos/icons.
   - No visible game names, subtitles, or metadata rows.
   - No nested mini-boxes, cards, or decorative containers around each game.
   - Game names remain available through accessibility descriptions.
   - A suitable fallback icon is provided when artwork is missing.
4. **Discover and Suggested Games:**
   - May display rich artwork, game names, and descriptions.
   - Must not contain sponsored or paid promotional placements.
   - Must use a documented, legitimate content source.
   - Must never fabricate game availability, recommendations, or offers.
5. **Recently Played initially tracks ARVEX-initiated launches only.** Future system-wide usage
   tracking is unresolved and requires explicit user consent and policy review.
6. **Performance Overview uses the same verified, per-metric data policy as Performance Center.**
   No fabricated values.

## Consequences

- Home is simpler and consistent with the approved product direction.
- Logo-only rows require strong accessibility labels and reliable fallback artwork.
- Discover/Suggested cannot ship until a legitimate content source is approved.
- Recently Played will be incomplete for games launched outside ARVEX until/unless Usage Access
  is approved.

## Amendment (2026-12-12)

Task 4.8 restyled Home as a gaming-launcher dashboard. A cinematic featured banner and a compact
branded header are now part of the Home presentation. This does not add a sixth content section: the
banner shows the most recent ARVEX-launched game or the ARVEX branded fallback, never an invented
game, artwork or metadata, and never a sponsored placement. The icon-only rules for Recently Played
and Installed Games are unchanged.

## Alternatives considered

- **Featured hero:** rejected; not part of the approved Home structure.
- **Visible names under logos:** rejected by the approved direction.
- **Sample/demo games:** rejected; would fabricate availability.
- **Usage Access immediately:** deferred; privacy/policy implications require owner approval.

## Outstanding verification requirements

- Approve the Discover/Suggested content source and licensing model.
- Decide whether future Usage Access is acceptable for system-wide Recently Played.
- Define the game-classification heuristic and fallback artwork.
- Validate icon-only scanning and TalkBack behavior on a real device.
