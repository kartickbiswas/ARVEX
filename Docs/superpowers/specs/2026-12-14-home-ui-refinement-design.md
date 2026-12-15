# Task 2.2A — Home UI refinement design

**Status:** Approved by the task brief. Task 2.2 is now complete and approved for MVP (2026-12-15).

## Intent

Make Home compact and easy to scan. Keep all real data and behavior. Change only presentation in the Home feature.

## Scope

- Header: keep the ARVEX logo and the profile/settings entry. Remove the inactive search icon. Reduce spacing.
- Recently played and installed games: keep icon-only horizontal rows, tap launch, and long-press management. Remove the outer background behind native icons. Keep accessibility names and 48 dp targets. Simplify the empty recent state. Keep plain-text View all.
- Performance: show the same five real readings in compact cards. Memory, battery, and storage use a thin progress bar only when a percent exists. Battery also shows charging state and a labelled battery temperature. Processor shows count and architecture only. Thermal shows a text strip with actual severity. Do not show API source names or sample times on Home cards. Keep source and time in the models. Replace the large unavailable panel with a compact non-clickable Coming soon row.
- Suggested games: replace the large fallback artwork cards with small text-first cards. Each card shows a small fallback icon, title, genre, platform, and an external indicator. Keep the curated catalog, installed filtering, official destinations, and the curated note. Add no artwork.
- Layout: use the existing `homePerformanceColumns` rule. Portrait uses two columns when space permits. Landscape can use four cards in one row at normal type. Narrow or large-font layouts fall back safely. Thermal stays a full-width strip.
- Docs: update Home presentation notes. Keep Task 2.2 under review. Do not change ADR 0009.

## Non-goals

No repository, launch, navigation, catalog-source, or permission change. No new dependency. No game artwork. No commit.

## Verification

Update Home tests for the new presentation. Run unit tests, instrumented tests, lint, debug build, and diff checks. On the device, launch three installed games through ARVEX, check order and restart persistence, long press, duplicate prevention, hide and restore, View all, and a suggested destination. Check that sampling stops when Home is not visible. Capture portrait, landscape, performance, suggested, and large-font screenshots.

## Task 2.2C — final polish (2026-12-14)

**Status:** Implemented. Task 2.2 stays under review.

Intent: finish the Home presentation after the Task 2.2B review. Keep the section order, the five
destinations, the Game Space design and all shared logic. Presentation only.

- Banner: replace the abstract vector compositions with purposeful Compose-drawn artwork (a game
  shelf and a bar chart), shorten the copy, keep the manual swipe, the dots, the single tap target
  and the "Coming soon" honesty, and reduce the height in a compact-height window.
- Performance: make the metric set a labelled two-column grid of balanced pairs. Battery temperature
  gets its own card and is labelled as battery. Thermal status shows severity, never a temperature.
  CPU joins only with a reliable reading. Move the long explanations into one accessible dialog, and
  keep only one compact unavailable line on Home.
- Suggested: remove the supporting subtitle and replace the fallback with something that looks
  finished (one muted initial over a thin crimson rule). Keep titles, genre, platform, the external
  glyph, the order, the HTTPS destinations and the honest empty states.
- Layout: side-by-side game rows from 600 dp, tighter section spacing in a compact-height window, and
  metrics that follow window size and font scale rather than orientation.
- Accessibility: fix the 200% font navigation truncation by letting labels wrap, hide a label only
  under 72 dp of item width, and keep 48 dp targets and full accessible names. Check the shared bar
  on every screen.

  Final corrections (later in Task 2.2C): the two-line wrap rule above is superseded. Labels now use
  measured one-line fit; when the widest label does not fit, the whole bottom bar goes icon-only
  with full accessible names. See ADR 0010.

Non-goals: no new permission, dependency, backend, network call, fake data or external artwork API;
no change to repositories, Room, `AppContainer`, `GameLaunchCoordinator` or Game Space.

Verification: unit tests, lint, debug build, diff check, and on-device checks of portrait,
landscape, the details dialog and 200% font. Screenshots stay outside the repository.

## LEEAPK.COM note

Search ARVEX code for Toast and LEEAPK. ARVEX does not show that toast in the checked code. Suggested clicks use only the HTTPS official URL stored in the catalog. Report device evidence without assuming another app made the toast unless the evidence proves it.
