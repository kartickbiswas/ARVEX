# Game Space UI Refinement Design (Tasks 1.8H-1.8I)

**Status:** Implemented for review; separate favorites DataStore approach selected by user.
**Baseline:** `master` at `1d5b6380d539333cff55210c1b5160f3d9b86067`.

## Intent

Refine the existing installed-game screen into the supplied ARVEX cinematic library reference without
changing discovery behavior or introducing unsupported platform claims. The screen remains within the
existing five-destination navigation and keeps the existing loading, empty, failure, search, filter,
sort, add, refresh and favorites behaviors.

Task 1.8H added persistent favorites. Task 1.8I corrected the composition twice: first to a minimal
header with an inline filter, then to the reference-matched app bar, underlined library tabs, portrait
cards and pinned sort/filter row recorded below.

## Screen composition (reference-matched)

```text
[back]  Game Space                         [+] [search] [overflow]
All Games            Favorites            Collections
---------------     (thin crimson underline under the selected tab)
[ Search games | clear | inline filter ]
[ portrait cover with fitted launcher artwork, heart (top-right) ]
[ installed check (bottom-left) + title below, equal reserved lines ] × 3 columns
...
[ Sort by: Name (A–Z)  > ]                     [ filter ]

 existing adaptive ARVEX navigation
```

The showcase panel is the visual source of truth. Use only current semantic Material 3 and ARVEX
tokens; do not add a new design system, featured banner, glow, ornamental gradients, or other source
tiles. The app bar is compact: a back action wired through `ArvexNavHost`, the destination title, the
small add action, search and overflow. The visible `Your library` subtitle, descriptive copy, library
count and Phone chip are gone; source selection and refresh live in the overflow menu so they remain
available without permanent chrome.

`All Games`, `Favorites` and `Collections` are a real tab state in `GameSpaceControls`. Favorites joins
the persisted favorite set to the current library by package identity. Collections has no data model,
repository or feature in the application, so it renders an honest unavailable state; no collection
data is fabricated. Search and filter stay applied while switching tabs, and selecting `All Games`
restores the full visible library.

Search remains a rounded field with the filter control inside it. The filter keeps its own 48 dp
target and description, opens the existing M3 modal bottom sheet containing All / Available /
Unavailable, and clears focus before opening so it never fights the keyboard. Sorting uses a compact
bottom control that names the active mode and opens a menu; the independent bottom filter button
mirrors the inline filter state. Opening the filter, the sort menu or another tab clears search focus,
so the keyboard never covers the sheet or the newly selected view.

Cards are portrait tiles on a single M3 surface: a rounded cover area, a title below it, and a compact
installed check and favorite heart as sibling overlays. Launcher icons are the only artwork the
platform and the app provide; they are fitted, never cropped or stretched, inside the portrait cover.
No cover art is bundled, downloaded or extracted from the reference. Every card reserves the same
title line count at a given font scale, so short and long names keep equal card heights and aligned
titles. Cards themselves are not clickable because game launching is not implemented; the favorite
action is independent.

The current `GameAvailability` represents launch availability, not installation state; cards for the
current installed-game-only domain show `Installed`, and the component leaves the badge absent when a
future caller explicitly marks a game not installed. The favorite heart keeps a 48 dp target and a
descriptive label; its quiet 28 dp visual badge is the reference styling, not the hit area.

## Favorites and persistence

Add a domain `GameFavoritesRepository` contract and data-layer `DataStoreGameFavoritesRepository` over
a new Preferences DataStore file (`game_favorites.preferences_pb`). Persist a validated
`Set<PackageName>`; expose it as `Flow<Set<PackageName>>` and provide add, remove, and toggle
operations. Use atomic DataStore edits for concurrent updates. Ignore malformed legacy strings when
reading; keep valid favorites for packages that are temporarily undiscovered/uninstalled, but only
join favorites to currently discovered cards by package identity. Read/write errors remain observable
and are reflected in screen state without crashing or fabricating unfavorited state. The Favorites tab
distinguishes loading, read failure, empty favorites, favorites that are not installed, and a
filtered no-match state. The existing `UserGameOverridesRepository` and its DataStore schema remain
unchanged. `AppContainer` owns one favorites repository and its application-scoped store delegate.

## Source selection

A small presentation source contract supplies only the available Android/Phone source from the
existing installed-game library. The overflow menu lists only genuinely available sources, marks the
selected one, and offers `Refresh library`. No Steam, Epic, emulator, PS3, cloud, authentication, or
fake disconnected options are shown or detected. A future source must be supplied as genuinely
connected by its owning integration; Game Space will not duplicate platform discovery.

## Architecture and failure behavior

`GameSpaceRoute` remains the stateful dependency/lifecycle boundary and receives the back callback
from the navigation shell. `GameSpaceViewModel` combines library, favorites, filter/search/sort/tab
state and source availability into immutable screen state and delegates favorite mutations.
`GameSpaceScreen` remains stateless. No Android types enter domain models; the existing icon provider
remains the only artwork source. Favorites read failure is distinct from an empty favorites set; write
failures use the existing inline feedback approach. Existing discovery/override failure states retain
their meanings. The back action calls `NavHostController.navigateUp()`; it adds no custom back stack
and leaves the five-destination adaptive navigation untouched.

## Approaches considered

1. **Separate favorites Preferences DataStore + repository — selected.** Preserves clear isolation
   from add/hide semantics, uses the established persistence mechanism and allows independent
   corruption/error handling. Adds one store delegate, not a dependency.
2. **Dedicated favorites repository over the existing overrides DataStore file.** Avoids another
   DataStore instance but ties favorites' file corruption and migrations to unrelated add/hide
   decisions. Rejected because the requested separation is clearer with an independent file.
3. **Room.** Offers relational querying useful for larger structured metadata, but is unnecessary for
   one package-name set, adds a dependency/schema/migrations, and conflicts with the existing small
   key/value persistence pattern. Rejected.

## Goals and non-goals

**Goals:** reference-matched composition, premium responsive cards, truthful
installed/favorite/source/collections display, persistent favorites, accessible independent controls,
preserved existing library features, tests for repository/state/UI behavior, and a small
architecture-doc correction where the verified persistence graph changes.

**Non-goals:** discovery redesign, game launching, external artwork, Steam/Epic/emulator/PS3 or cloud
integration, a collections data model or fabricated collections, uninstall, Home/Portal/Store/Tools
changes, global navigation redesign, new dependencies, and invented non-installed games.

## Responsive and accessibility constraints

Keep three columns on compact phones; `4` columns at medium and `6` at expanded widths derive from
available width and the existing window width classes; cap expanded content at the existing 1200 dp.
Landscape and rails retain the same five-destination shell. Titles wrap without clipping at 200% font
scale, reserving the same line count so card heights stay equal. Tabs keep 48 dp minimum targets,
`Role.Tab` semantics and a thin selected underline that does not rely on color alone. App-bar and
bottom controls keep 48 dp targets and descriptive labels. Launcher artwork is decorative; the
visible title carries the game name. Search remains labeled, keyboard actions are retained, and modal
filter dismissal/focus use Material behavior.

## Verification

JVM tests cover favorite add/remove/toggle, recreation persistence, invalid identifiers, unknown
packages, concurrent writes, error propagation, tab selection and Favorites filtering. Compose tests
cover the app bar, tabs, portrait cards, search/filter/sort controls, picker, phase states, 200% font
scale and equal card heights. Run unit tests, connected instrumented tests when the device remains
available, assemble, lint, and `git diff --check`. Install and inspect screenshots for the populated
library, active/inactive favorites, search/filter, picker, collections state and empty states when
device access and test data allow. Never claim a screenshot or scenario that was not actually
captured.

## Expected implementation files

Existing Game Space screen/route/ViewModel/UI state and tests; favorites domain contract and DataStore
repository/store implementation/tests; `AppContainer`; `ArvexNavHost`; localized resources and focused
vector back/overflow/filter/heart/source assets; `Docs/ARVEX-Architecture.md` persistence status. Do
not alter the existing override contract/store or other destination screens.
