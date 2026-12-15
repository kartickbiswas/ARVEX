# ADR 0009 — Home data integration and the four-section structure

- **Status:** Accepted (implementation complete and approved for MVP, 2026-12-15)
- **Date:** 2026-12-14
- **Deciders:** ARVEX project owner
- **Supersedes:** ADR 0004 and its 2026-12-12 featured-banner amendment

## Context

Task 2.2 replaces the placeholder Home with real application data. ADR 0004 defined five sections,
including Discover, and explicitly rejected a Featured section; the 2026-12-12 amendment then added
a featured banner for the Task 4.8 restyle. The approved feature specification now requires exactly
four sections without Discover.

Two forces made the old structure untenable. First, the featured banner duplicated information that
Recently Played already owns, and it consumed the top of the screen without adding a data source.
Second, Discover never received an approved, licensed content source, so it could only ever ship as
an empty placeholder. At the same time, Home needed to reuse Game Space's launching, management and
library behaviour instead of growing a second copy of each.

## Decision

1. **Home has a branded header and exactly four content sections, in this order:** Recently Played,
   Installed Games, Performance Overview, Suggested Games. There is no Discover section and no
   featured banner.
2. **Recently Played** shows at most eight unique, currently visible games from
   `GameActivityRepository.observeVisibleRecent`, newest first, in one horizontal row. Tiles are
   artwork only; the game name exists only as a `contentDescription`. A single tap launches and a
   long press opens the shared management sheet. History remains limited to ARVEX-initiated launches.
3. **Installed Games** shows every `GameAvailability.AVAILABLE` library game in deterministic,
   case-insensitive name order (package name as tie-break) in one horizontal row, artwork only, with a
   **View all** action that opens Game Space. Hidden and unavailable games stay excluded by the
   existing repository.
4. **Performance Overview reads only unprivileged Android APIs:** `ActivityManager.MemoryInfo`, the
   battery broadcast, `StatFs`, `Build`, and `PowerManager` thermal status. CPU utilization and clock
   speed are not shown, because they cannot be read reliably without privileged access. Battery
   temperature is labelled as battery temperature, never as CPU temperature, and thermal status is
   presented as a severity, not degrees Celsius. Each metric can be individually unavailable with an
   explanation. Sampling is foreground-only (`WhileSubscribed`, 5 s stop timeout); there is no
   background polling and no permission request. The Performance Center entry is a visible,
   non-clickable panel stating that detailed monitoring is not available yet, because no Performance
   Center screen exists.
5. **Suggested Games uses a small, locally bundled curated catalog** of real games, each with a
   verified package name and official HTTPS destination. Installed games, hidden games and overridden
   packages are excluded. Order is the catalog order, never dynamic. No cover artwork is bundled, so
   tiles use the approved fallback artwork. The catalog is offline, free of tracking, ads, affiliate
   links and any recommendation backend.
6. **Duplicate-launch prevention is application-wide.** `GameLaunchCoordinator` is owned by
   `AppContainer` and shared by Home and Game Space; it keeps the in-flight guard and the 1 s
   monotonic window that previously lived in `GameSpaceViewModel`. Screens do not own their own
   guards, so a tap cannot bounce between destinations and dispatch twice.
7. **Home and Game Space share one library, one history and one management sheet.** Home passes no
   Launch or Favorite actions to the sheet, because tap is launch and favorites remain a Game Space
   decision; app info, hide and system uninstall remain available.
8. **Section failures are independent.** A history, scan, decision-store, performance or catalog
   failure is confined to its own section. No section fabricates content, and every state either
   resolves or explains why it cannot.

## Consequences

- The feature specification, roadmap, architecture map and implementation now agree on four sections.
- Home and Game Space cannot drift on duplicate launches or management actions.
- Discover can only return with an approved content source; Suggested Games covers the editorial slot
  in the meantime.
- The curated catalog needs owner review before release, and licensed cover artwork has not been
  acquired.
- The header search and profile glyphs are non-clickable and described as not available yet, because
  no Settings/Profile destination exists and full Settings UI is out of scope.

## Alternatives considered

- **Keep the featured banner:** rejected; it duplicates Recently Played and adds no data.
- **Keep Discover:** rejected; no approved source or licence, and it would be permanently empty.
- **A per-screen launch guard:** rejected; duplicate launches could still slip across destinations.
- **CPU utilization from `/proc/stat`:** rejected; unreliable per-core accounting and easily
  misrepresented as real load without privileged access.
- **Remote recommendation service:** rejected; needs network, accounts and tracking, and would break
  offline-first behaviour.
- **Hide the Performance Center entry:** rejected; it hides an approved module. An honest status is
  clearer than silence.

## Outstanding verification requirements

- Owner review of the seven bundled games, their package names and official destinations.
- Licensed artwork if the product wants covers instead of fallback tiles.
- Real-device confirmation of metric availability, TalkBack order and 200% font scaling.
