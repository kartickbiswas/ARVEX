# Game Space UI Refinement Design (Tasks 1.8H-1.8J)

**Status:** Implemented for review; not committed yet. Favorites keep their separate Preferences
DataStore from Task 1.8H.
**Baseline:** `master` at `1d5b6380d539333cff55210c1b5160f3d9b86067`; checkpoint for Tasks 1.8H-1.8I
at `98a920f` was created with user approval before Task 1.8J work began.

## Intent

Refine the existing installed-game screen into the supplied ARVEX reference without changing
discovery behavior or introducing unsupported platform claims. The screen remains within the existing
five-destination navigation and keeps the existing loading, empty, failure, search, filter, sort, add,
refresh and favorites behaviors.

Task 1.8H added persistent favorites. Task 1.8I corrected the composition to a reference-matched app
bar, tabs, portrait cards and a pinned sort/filter row. Task 1.8J replaces the tabs with a dynamic
platform selector, makes the grid adaptive by available width, and makes cards visual-first without
visible titles.

## Screen composition (Task 1.8J)

```text
Game Space                                     [+]
Platforms
[ Android (3) ]            <- more platforms only after Portal configuration
[ Search games | clear | inline filter ]
[ card: 3:4 media (circular icon, heart top-right, Installed bottom-left) + title ]
...
[ Sort by: Name (A-Z)  v ]

 existing adaptive ARVEX navigation
```

Top-level screen: title plus the compact Add (+) action only; there is no overflow menu. The redundant header search, Back
action, subtitle and descriptive copy are gone. Refresh lives in the filter sheet, so the
approved refresh behavior is preserved without permanent chrome. Manual addition is unchanged.

## Platform selector and registry

The `All Games` / `Favorites` / `Collections` tabs are gone. A horizontally scrollable selector shows
compact cards with a platform glyph, name and the platform's real game count (no number while the
count is unknown). The selected platform uses the restrained crimson emphasis plus a `selected`
accessibility state; selection never relies on color alone.

Visibility is decided by an observable registry, not by the UI:

- `PlatformId`, `GamePlatform`, `PlatformIntegration` and `GamePlatformRegistry` live in
  `core/domain`; `DefaultGamePlatformRegistry` and `AndroidPlatformIntegration` live in
  `core/data/platform`.
- Android is always visible and selected by default. Its count is the real size of the latest scan,
  or unknown while loading or failed.
- Steam, Epic Games, Emulators or any future platform appear only after their integration reports a
  successful Portal configuration. Unconfigured platforms are excluded entirely, never shown
  disabled. Registering, unregistering, configuring or unconfiguring reacts immediately.
- Selection resolves via the pure `resolveSelectedPlatform`: when the selected platform is no longer
  offered, selection safely falls back to Android.
- Only Android has a library today. Selecting another visible platform shows an honest platform
  empty state; it never displays Android games under another platform's name and never claims an
  empty Android library.
- No Steam, Epic, emulator, PC or cloud integration is implemented. No authentication, networking,
  scraping or new database. Collections are not implemented and no placeholder remains.

Favorites survive the tab removal as an independent `favoritesOnly` filter inside the existing
filter sheet. It composes with search and the availability filter, keeps its loading, failure, empty
and not-installed states, and persists exactly as in Task 1.8H.

## Search, filter and sorting

Search stays a rounded field with the search icon on the left and an independently clickable filter
action on the right. The filter sheet contains All / Available / Unavailable plus Favorites only; an
active combination is announced in the filter button's description. The bottom row is sort-only:
`Sort by: [current option]` with a dropdown indicator and the existing menu. There is no second
filter button and no fabricated `Recently Played` option; usage history does not exist in the app.

## Cards and adaptive grid

Cards use the approved two-tone design (Task 1.8J final reference). Each card is one column with two
connected sections and a single 12 dp corner radius, no outline border and no gradient:

- **Media section**: exactly 3:4 (width:height), the lighter `surfaceElevated` tone. It holds the
  centered circular launcher icon, the favorite control at the top-right and the installed indicator
  at the bottom-left.
- **Title section**: the darker `surface` tone, left-aligned game name in `titleSmall`, at most two
  lines with an ellipsis. It reserves a two-line minimum height, so every card in a row is the same
  height regardless of name length. The 3:4 ratio applies to the media area only.

Every circle is a square box clipped with `CircleShape`: the launcher icon (58% of the card width,
clamped to 56–132 dp), the 32 dp favorite badge and the 26 dp installed badge. A square size means a
parent constraint can never turn one into an oval. The favorite control is a 48 dp `IconButton`, so
the badge stays small while the target stays accessible. The heart is outlined when not favorited and
filled in crimson-family `accentText` when favorited; the installed check is `success` green.

The only artwork the platform provides is the launcher icon. Each icon is fitted (`ContentScale.Fit`),
never cropped or stretched, inside the circle. A missing icon renders the approved fallback glyph in
the same circle, never an empty cover. The media box is an independent slot: a future artwork source
can fill it with `ContentScale.Crop` without a card redesign. No cover art is bundled, downloaded or
scraped, and no image-loading dependency was added. Cards are not clickable: game launching is not
implemented and no partial launcher is introduced.

The game name is now visible text and stays the card's accessibility label, and the favorite button
keeps its own descriptive label.

The whole screen sits in a `BoxWithConstraints`. A short window (height below 480 dp, as in phone
landscape) moves the platform selector and the search field into one shared row, hides the
"Platforms" heading, reduces section spacing to 4 dp and lowers the pinned sort row from 52 dp to
44 dp. The library therefore keeps the remaining height, and cards plus titles scroll inside the
grid. A short but narrow window (width below 600 dp) keeps the stacked controls instead, because two
squeezed controls would be worse than a shorter library. The pure
`gamespaceSharesControlRow(widthDp, heightDp)` decides this and is unit-tested. Cards are never
shrunk to make room.

The header title uses the same horizontal padding as the platform selector, search field and grid,
so the title, content and pinned row share one left edge.

The grid is `LazyVerticalGrid(cells = GridCells.Adaptive(minSize = 100.dp))`, capped at the existing
1200 dp content width. The pure `gamespaceColumnCount(availableWidthDp, horizontalPaddingDp,
spacingDp)` documents the same rule for tests: three columns at 360 dp (cards about 103 dp), two below
324 dp, more on wider, landscape, tablet and split-screen widths. Stable keys are package names.

## Favorites and persistence

Unchanged from Task 1.8H: a domain `GameFavoritesRepository` contract and
`DataStoreGameFavoritesRepository` over `game_favorites.preferences_pb`, persisting a validated
`Set<PackageName>` with atomic edits. Read/write errors stay observable. The separate file remains
the selected approach; the overrides store and its schema are unchanged.

## Architecture and failure behavior

`GameSpaceRoute` remains the stateful boundary and now passes the registry's visible platforms and the
`favoritesOnly`/`onPlatformSelect` callbacks; it no longer receives a back callback. `ArvexNavHost`
no longer plumbs `onNavigateUp` for Game Space. `AppContainer` registers `AndroidPlatformIntegration`
with `DefaultGamePlatformRegistry`. `GameSpaceViewModel` combines library, favorites, controls and
the registry into immutable state and resolves the selected platform on every emission.

Existing discovery, override and favorites failure states keep their meanings. A non-Android selection
is a fourth state (`isPlatformEmpty`), distinct from an empty library, a no-match result and a
failure.

## Approaches considered

1. **Separate favorites Preferences DataStore + repository — selected in Task 1.8H.** Same rationale
   as before; unchanged by 1.8J.
2. **Dedicated favorites repository over the existing overrides DataStore file.** Rejected in 1.8H;
   ties favorites corruption and migrations to unrelated add/hide decisions.
3. **Room.** Rejected in 1.8H: unnecessary dependency and schema for one package-name set.
4. **Static platform list in the UI.** Rejected for 1.8J: unconfigured platforms would have to be
   hidden by presentation rules, and counts would be fabricated or stale. The registry owns
   visibility and counts.
5. **Collections tab retained as a placeholder.** Rejected for 1.8J: the reference replaces tabs
   with platforms, and a placeholder tab must not imply a feature that does not exist.

## Goals and non-goals

**Goals:** reference-composed header and platform selector, truthful platform visibility and counts,
Favorites as a filter, a two-tone card with a visible title, an adaptive grid, accessible independent
controls, preserved existing library features, and tests for registry, state and UI behavior.

**Non-goals:** discovery redesign, game launching, external artwork, Steam/Epic/emulator/PC/cloud
integration, Portal configuration UI, a collections data model, uninstall, Home/Portal/Store/Tools
changes, global navigation redesign, new dependencies, and invented non-installed games.

## Responsive and accessibility constraints

Column count follows available width, not device class. Minimum 48 dp targets everywhere. Platform
and filter selection are exposed in semantics, never by color alone. Card media keeps its 3:4 aspect
at 200% font scale; the title section grows with the font instead of clipping, and long names stay
at two lines with an ellipsis. Short windows share one controls row and hide the "Platforms"
heading, so the library keeps usable height. Search keeps its label and keyboard actions; the filter
sheet and sort menu keep Material focus behavior.

## Verification

Host unit tests cover registry visibility (Android always visible, unconfigured excluded, configured
visible with its real count, unconfigure/unregister removal, count propagation), selection fallback,
the favorites filter, search/filter/sort composition and adaptive column counts. Compose tests cover
the header alignment, platform selector, visible card titles, long-title handling, the circular icon
and badge 1:1 guarantee, the 48 dp favorite target, the installed indicator, filter sheet entries
with Refresh, equal card heights and the short-landscape layout. On 2026-12-13 the full connected suite (141 tests) passed
on the physical Nothing A069, and portrait/landscape screenshots were captured and inspected: the
compact header, Android-only platform card with the real count 3, three portrait columns with fitted
launcher icons in circular containers, Installed badges and hearts, the sort-only row, and the
landscape rail layout all render as designed. Screenshots live in
`UI Reference Images/gamespace-1.8j-review/` for review and are not part of the product assets.
Other-width evidence comes from layout tests; there is no emulator or AVD on this machine, so no
tablet device claim is made.

**Landscape scrolling (verified on A069).** In phone landscape the grid viewport is about 190 dp
tall while a full card with its title is about 205 dp. A vertical swipe inside the grid moves the
row, so the title, installed badge and favorite control are all reachable; the card cannot be seen
whole at once without smaller cards, which were rejected. The card bounds moved from y 432–984 to
432–972 on device, with the two-line title fully inside the grid.

**Verified baseline (Task 1.8J complete):** 164 unit tests, 141 instrumented tests, zero lint
errors and a successful debug build with installation on A069.

**Lint baseline.** Lint reports 18 warnings and no errors. The count rose from 17 to 18 because two
new warnings appeared and one old warning disappeared: `PluralsCandidate` now flags
`gamespace_platform_selected` and `gamespace_platform_unselected` (a `%d` count followed by the
word "games" should use a plural resource), and the old `UnusedResources` warning for
`arvex_icon_sort` is gone because that drawable was deleted. The plural warning is accepted for now:
the strings also carry a platform name, and the count is 1 for every real platform today.

## Expected implementation files

Game Space screen/route/ViewModel/UI state and tests; the new platform contract, registry and Android
integration with tests; `AppContainer`; `ArvexNavHost`; localized resources and focused platform
glyphs; `Docs/ARVEX-Architecture.md` section 12.3. The override store, favorites store and other
destination screens are not altered.
