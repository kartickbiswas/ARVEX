# ADR 0010 — Featured banner, revised Home structure, and capability-aware performance metrics

- **Status:** Accepted and implemented 2026-12-14. Awaiting final owner visual review.
- **Date:** 2026-12-14
- **Deciders:** ARVEX project owner
- **Supersedes:** ADR 0009 points 1 (four-section list, no featured banner) and 4 (performance metric
  set). ADR 0009 points 2, 3, 5, 6, 7 and 8 remain in force.

## Context

Task 2.2A shipped a compact Home, but owner review asked for a different visual direction and a
content surface at the top of Home. Three findings forced a decision:

1. Home needs an editorial banner again. ADR 0009 had removed it because it duplicated Recently
   Played and had no data source. The owner now wants an explicit editorial surface for games,
   ARVEX announcements, modules and events, with manual paging and no advertising.
2. Human review of the Task 2.2A screenshots asked for rounded-square tiles, 16:9 suggestion cards
   and a CPU/RAM/battery/temperature/thermal performance set instead of storage and processor
   specifications.
3. A device probe (below) showed that system-wide CPU utilization is not readable by a normal app
   on the verified device, while some CPU and GPU thermal zones are readable on that same device.
   The Home metric set therefore has to be capability-aware, not fixed.

The canonical project instructions also stated "Home has exactly five sections … There is no
Featured section", which no longer matches the approved direction. That file is updated in the same
change so the rules and the decision agree.

## Decision

### 1. Home structure

Home has a header and five content areas, in this order:

1. **Header** — approved ARVEX logo, slightly larger than Task 2.2A (32 dp → 40 dp height), and the
   profile/settings entry with honest "not available yet" semantics. No search glyph.
2. **Featured banner** — local editorial carousel.
3. **Recently Played** — up to eight visible ARVEX-launched games, newest first.
4. **Installed Games** — available library games, deterministic name order, View all action.
5. **Performance Overview** — capability-aware device metrics.
6. **Suggested Games** — curated catalog with 16:9 artwork cards.

The featured banner is one content area, not a sixth section in the sense of the section list: it is
a fixed-height presentation surface above the scrolling sections. It hides itself completely when
the catalog has no valid item.

### 2. Featured banner rules

- Content comes from a **bundled local editorial catalog** (`FeaturedCatalog` contract in
  `core/domain`, `BundledFeaturedCatalog` in `core/data/featured/`). No network call, no account, no
  recommendation service, no analytics, no sponsored or paid placement.
- Item kinds: game, ARVEX announcement, module, event. Each item has a stable id, kind, title,
  optional subtitle, bundled artwork key, one optional action, optional validity window and a
  display order.
- The only actions are: open an official HTTPS page, open an internal destination (Game Space or
  Tools), or no action. An item with no action is not clickable and must not look clickable.
- **Manual swipe only.** No automatic rotation, no timers, no auto-advance, no carousel effect while
  Home is not visible.
- Pagination is a small dot row outside the touch target area, marked in semantics.
- Height is compact and capped; the artwork is landscape (16:9). In portrait the banner spans the
  content width; in landscape it keeps the capped height and a readable maximum width instead of
  stretching.
- Section is hidden when the catalog is empty, when every item is outside its validity window, or
  when every item fails validation. No placeholder banner.

### 3. Visual rules

- Game tiles and Home cards use a **12 dp rounded square** (the existing `medium` shape token).
  No excessive rounding, no decorative borders, no nested containers around native artwork.
- Suggested Games cards return to the artwork structure: 16:9 artwork, title, genre, platform,
  external indicator, compact size, horizontal scrolling.
- "View all" is aligned with its section heading.
- The dark Steam/Xbox-inspired direction is unchanged.

### 4. Performance metrics (approved set)

Home shows: **system CPU utilization when reliably supported, RAM utilization, battery percentage,
battery temperature (labelled as battery), and Android thermal status**. Storage, processor count and
architecture leave the Home cards but stay in the reusable data model for the future Performance
Center.

Rules:

- CPU utilization is system-wide or it is not shown. Application-process CPU usage must never be
  presented as system CPU utilization. CPU headroom must never be presented as CPU utilization.
- Thermal status is a severity level, never a temperature. Battery temperature is never labelled as
  CPU temperature.
- A blocked or unsupported source is attempted **once per app process**, recorded as
  `Unavailable(NOT_SUPPORTED)`, and not retried on every sample or every screen visit.
- Sampling stays lifecycle-aware: reads happen only while Home is observed and stop after the
  existing 5-second no-collector timeout.

### 5. Artwork policy

Accepted artwork sources, in order of preference:

1. Original ARVEX artwork (always permitted).
2. Publisher artwork with **documented permission that covers third-party application use**.
3. Neutral fallback artwork.

Every external asset must record: game identifier, publisher, original source URL, retrieval date,
applicable licence or permission, attribution requirements, and redistribution/modification
restrictions. Public availability is not a licence. Editorial press-kit permission must not be
assumed to permit redistribution inside ARVEX.

Constraints: no runtime artwork API, no embedded API keys or secrets, no paid service, no backend
dependency. Unverified artwork is never bundled.

### 6. Icon rendering (implemented as an opt-in renderer)

The shared tile already clips to 12 dp, so the circular look comes from the launcher bitmap itself:
`PackageManager.getApplicationIcon` returns an `AdaptiveIconDrawable`, and drawing it applies the
system mask (a circle on the verified device). The proposed strategy is an **opt-in full-bleed
renderer** in the data layer:

- Adaptive icon: draw `getBackground()` then `getForeground()` (public API since API 26) into a
  canvas scaled by 108/72 so the visible 72 dp region fills the square, then let the tile's 12 dp
  clip shape it. Content inside the 66 dp safe zone stays visible; only the layer edge is clipped,
  which the adaptive-icon format expects.
- Legacy bitmap icon: draw with `ContentScale.Fit` on the neutral surface inside the rounded square,
  so non-square icons are never stretched or cropped.
- Readable failure, unreadable drawable, `OutOfMemoryError` and cancellation keep today's behaviour
  (`null` → approved fallback glyph; cancellation is rethrown and never cached).
- Game Space keeps its approved circular presentation, because the new renderer is a separate opt-in
  entry point, not a change to the existing call.
- Implemented as `GameIconStyle.FullBleed`, an opt-in argument on `GameIconProvider.icon()` and
  `rememberGameArtwork()`. Game Space calls the existing default (`GameIconStyle.Masked`) and is
  unchanged on device.

## Device evidence (Nothing A069, unprivileged app process)

Probe run as a temporary instrumented test inside the debug app, 2026-12-14, then deleted.

| Item | Value |
| --- | --- |
| Device / OS | Nothing A069, Android 17, API 37, `targetSdk` 37 |
| Process | uid 11078, own package, unprivileged |
| Declared permissions | `REQUEST_DELETE_PACKAGES`, app-local dynamic-receiver permission only |

| Source | Result |
| --- | --- |
| `/proc/stat` | `FileNotFoundException: EACCES (Permission denied)` — blocked by SELinux |
| `/proc/loadavg` | `EACCES (Permission denied)` |
| `/proc/self/stat` | Readable (own process only) |
| `/proc/1/stat` | `ENOENT` (hidden by proc mount policy) |
| `Os.sysconf(_SC_CLK_TCK)` | 100 |
| `Process.getElapsedCpuTime()` | 1174 ms — **application-process** CPU time, not system utilization |
| `HardwarePropertiesManager.getDeviceTemperatures(CPU, CURRENT)` | `SecurityException: The caller is neither a device owner, nor holding the DEVICE_POWER permission, nor the current VrListener` |
| `HardwarePropertiesManager.getCpuUsages()` | Same `SecurityException` |
| `PowerManager.currentThermalStatus` | 1 (`THERMAL_STATUS_LIGHT`) |
| `PowerManager.getThermalHeadroom(10)` | ≈0.83 (thermal headroom, not a temperature and not CPU utilization) |
| `SystemHealthManager.getCpuHeadroom(...)` (reflection) | `UnsupportedOperationException` — device does not implement it |
| `/sys/class/power_supply/battery/temp` | `EACCES (Permission denied)` |
| `/sys/class/thermal` | Listable: 150 entries on this device |
| `/sys/class/thermal/thermal_zone*/temp` | Readable on this device, for example `cpuss-0` 52.4 °C, `gpuss-0` 46.0 °C, `battery` 36.4 °C |
| Absent-sensor zones | Report `-273000`, `-40013` or `0` — naive parsing would show nonsense |

Conclusions:

- **System-wide CPU utilization is not available** to the unprivileged app on this device. A `null`
  utilization card is the honest result.
- **CPU headroom is also unavailable** on this device; it is an estimate anyway and is not a
  utilization value.
- **CPU and GPU thermal zones are readable on this device**, but the names are OEM-specific, some
  zones are absent and reported as impossible values, and other devices block the same files. Any
  future temperature feature needs a per-zone allowlist by name plus plausibility filters, and must
  remain unavailable when no zone maps. Home does not show a CPU temperature in Task 2.2B.
- Battery temperature from the sticky battery broadcast remains the only real temperature Home can
  claim, and it must keep that label.

## Consequences

- Home gains a fixed-height editorial surface with no data cost and no network.
- The performance set is smaller and honest; two cards can no longer be filled with storage and
  processor facts.
- The capability-aware layout is stable: on the verified device the CPU card renders as an
  unavailable state and is computed once, not on every sample.
- Suggested Games needs cleared 16:9 artwork. Until clearance exists, those cards use the neutral
  fallback and the licence record stays empty, which is visible to reviewers.
- The canonical instructions, design system, roadmap, feature specification and architecture map
  now agree with this decision.
- Game Space is unaffected unless the opt-in icon renderer is approved and verified by screenshot.

## Alternatives considered

- **Keep four sections and no banner:** rejected by the owner; the editorial surface is wanted.
- **Auto-rotating banner:** rejected; intrusive and battery-unfriendly, and it moves content under
  the user's finger.
- **Network-fed featured content:** rejected; needs a backend, credentials and moderation.
- **Show application CPU usage in the CPU card:** rejected; it is a different metric and would be
  misleading.
- **Show the readable `cpuss` zone as CPU temperature:** rejected for Home; OEM-specific, not
  portable and dangerously close to claiming a platform guarantee.
- **Derive system CPU from repeated `/proc/stat` reads:** impossible; the file is blocked.
- **Use Shizuku to read `/proc/stat`:** out of scope for this task; not implemented.
- **Fixed four-card Home row:** rejected; it would squeeze every card once CPU is unavailable.

## Implementation record (2026-12-14)

Implemented in Task 2.2B without architectural change: the same repositories, launch coordinator,
activity store, package-change refresh, navigation and Game Space design are in place.

- **Banner:** `FeaturedItem`, `FeaturedCatalog` (`core/domain/FeaturedContent.kt`) and
  `BundledFeaturedCatalog` with two items — "Welcome to ARVEX" (opens Game Space) and "Performance
  Center" (no action, "Coming soon"). Manual `HorizontalPager` with dots, a 176 dp height cap, and
  the section removed when the catalog is empty or all items are out of window. Artwork is two new
  original vector compositions; all motifs sit right of the copy column so text never overlaps them.
- **Performance:** the grid adapts to the supported metrics. RAM, battery percentage, charging state,
  labelled battery temperature and thermal severity always render. The CPU card is omitted when
  unsupported, and one compact note explains why. `CpuUtilizationSource` probes once per process,
  caches `Unsupported`, and the first supported read returns `READ_FAILED` because no interval
  exists. Storage and processor strings, and the storage icon, were removed from Home. The
  `PluralsCandidate` warning is gone because the processor string no longer exists.
- **Suggested Games:** 16:9 artwork cards with title, genre, platform and the official-site
  indicator. `SuggestedGame.artworkKey` is optional. With no cleared artwork, the intentional
  fallback is a neutral surface, a low-alpha diagonal crimson band, a compact monogram plate and a
  small gamepad glyph. No oversized empty placeholder.
- **Icons:** opt-in `GameIconStyle.FullBleed` renders adaptive background and foreground layers at
  108/72 scale with no distortion; legacy bitmaps keep `ContentScale.Fit` on the neutral surface.
  Game Space still uses `Masked` and its circular icons are unchanged on device.
- **Layout:** 12 dp corners everywhere, the logo is 40 dp, "View all" is top-aligned with its
  heading, progress bars use plain boxes (no endpoint dots, no progress semantics), and cards use a
  flat surface with no borders or nested containers. At large font the Performance Center entry uses
  a `FlowRow`, so the "Coming soon" chip moves under the title instead of truncating it.

### Verification

- 259 unit tests, 0 failures (was 241).
- 188 instrumented tests, 0 failures (was 185).
- `:app:lintDebug`: 0 errors, 18 warnings — the original baseline, with `PluralsCandidate`,
  `VectorRaster` and `UseKtx` resolved by fixing the code, not by suppression.
- `:app:assembleDebug` and install on Nothing A069 (Android 17/API 37, 1224×2720, 480 dpi) pass.
- Device checks: both banner pages, the "Welcome" item opening Game Space, recents newest-first after
  three ARVEX launches, CPU note instead of an empty card, rounded-square Home icons, circular Game
  Space icons, landscape with the navigation rail, and 200% font.
- Screenshots: `UI review screenshots excluded from public history/` (13 files, including the banner crops and the
  Home-versus-Game-Space icon comparison).

### Remaining limitations

- No cleared publisher artwork, so Suggested Games show the fallback composition. The licence record
  in `ARVEX-Artwork-Licensing.md` stays empty on purpose.
- The bottom navigation labels truncate at 200% font ("Gam…"). That navigation is pre-existing and
  out of scope for Task 2.2B.
- CPU utilization stays unavailable on the verified device, so a supported-device screenshot does not
  exist yet.
- Task 2.2 stays under review. Nothing is committed or pushed, and Task 2.3 has not started.

## Task 2.2C refinement (2026-12-14)

Task 2.2C refines the same structure. No architecture decision changed: the same repositories, launch
coordinator, activity store, catalog, navigation graph and Game Space design are in place. The Home
composables now live in three files — `HomeBanner.kt`, `HomePerformance.kt` and `HomeSuggested.kt` —
with the assembly, header and game rows in `HomeScreen.kt`.

- **Banner artwork is drawn in Compose.** `FeaturedArt` draws two original compositions on a
  `Canvas`, keyed by `FeaturedItem.artworkKey`: `welcome` (six game tiles on a shelf, one of them
  crimson) and `performance` (four bars on a baseline). Both read as gaming objects, not abstract
  circles or diagonal bands. `arvex_featured_welcome.xml`,
  `arvex_featured_performance_center.xml` and the `featuredArtworkResources` map were deleted. The
  copy is shorter, and the crimson plate under the action label is a visual CTA, not a second tap
  target; the whole page is the single click target. Manual swipe and the dot marker are unchanged.
- **Banner height adapts to the window.** `homeBannerHeight` returns 112–148 dp when the window is
  below the compact-height breakpoint (a landscape phone), and 160–240 dp in portrait, growing with
  the font scale. The cap stops a large font or a tablet from making the banner the largest element.
- **Performance is four labelled cards plus CPU when it is readable.** Memory (percent, used and
  total), battery (percent and charging state), battery temperature (its own card, labelled as
  battery, in °C) and thermal status (Android's severity word, never a temperature). CPU is the fifth
  card only when a reliable reading exists. Otherwise one compact inline line says the reading is
  unavailable, and the section header's **Details** action opens
  `PerformanceDetailsDialog` with the full explanations, the sample time and a Close action. Storage
  and processor values stay in the model for the future Performance Center. Sampling stays
  foreground-only: it starts when Home is observed and stops after 5 s without subscribers.
- **Performance Center entry is one row.** The title and a plain "Coming soon" text share one row,
  and the row is not clickable.
- **Suggested Games lost its subtitle.** The line "Curated locally. Opens each game's official site."
  is deleted. Title, genre, platform, external glyph, catalog order and HTTPS destinations are
  unchanged. The fallback is now a single muted initial with a 2 dp crimson rule under it; it reads
  as finished artwork rather than a loading frame.
- **Landscape and wide windows.** The navigation rail still replaces the bottom bar. Recently Played
  and Installed Games sit side by side from 600 dp, and section spacing drops from 24 dp to 16 dp in
  a compact-height window. The performance card count follows window width and font scale
  (`homePerformanceColumns`), never the orientation.
- **Bottom navigation is purpose-built.** `NavigationBar` is replaced by `ArvexBottomNavigationItem`
  with `selectable(Role.Tab)`. Labels use `maxLines = 2` and the bar grows in height, so "Game Space"
  no longer truncates to "Gam…". A label is hidden only when an item has less than 72 dp of width
  (`BottomBarLabelMinItemWidth`), and the full destination name stays in the accessible name. Tags,
  colours and the selection indicator are unchanged.
- **Icons.** `arvex_icon_thermal_status.xml` (gauge) marks thermal status; battery temperature reuses
  the thermal glyph.

### Verification

- Unit tests: 263 tests, 0 failures (was 259); `HomeLayoutTest` gains cases for the banner height,
  the side-by-side breakpoint and the compact section gap.
- `:app:lintDebug`: 0 errors, 18 warnings — the Task 2.2B baseline. Two warnings that this task
  introduced were fixed, not suppressed: an unused battery-detail string, and a static
  `Locale.getDefault()` in the details-dialog time format.
- `:app:assembleDebug` and install on Nothing A069 (Android 17 / API 37, 1224x2720, 480 dpi) pass.
- Instrumented tests: 192 tests, 0 failures, 0 errors, 0 skipped (`:app:connectedDebugAndroidTest`).
  Two Home tests failed on the first run because their expectations predated the compact CPU line,
  which shows the label "CPU usage" and the word "Unavailable" once. The expectations now match
  the code (1 of each; 5 in total when every card is unavailable), and the full suite passes.
- Device checks: banner artwork and copy on both pages, the "Open Game Space" action opening Game
  Space, the four performance cards with real values (memory 75% used, 5.5 of 7.3 GB; battery 51%;
  battery temperature 37.0 °C; thermal severity "None"), one compact CPU-unavailable line and the
  Details dialog with the full reasons and the sample time, the Suggested fallback cards, landscape
  with the navigation rail, Recently Played and Installed Games side by side, the performance grid
  in one row of four, the bottom bar at 200% font scale on Home and Game Space, two real launches
  through ARVEX (Wuthering Waves, then Silver Palace) so recents follow launch order and survive a
  force-stop and relaunch, and a long press opening the management sheet with App info, Hide and
  Uninstall. The device font scale is back to 1.0 and the rotation lock is released.
- Screenshots: `C:/Users/MrKartick/AppData/Local/Temp/arvex_2.2c/review/` (outside the repository).

### Remaining limitations

- At 200% font scale the bottom bar now switches the whole bar to icon-only mode instead of
  wrapping labels to two lines (see the final corrections below). The reason is measured, not
  assumed: the widest label is measured with the font scale applied once, and if it does not fit
  one line in its item, every destination is shown by icon with its full name in the accessible
  name. Font scaling is never disabled and text is never shrunk to fit.
- CPU utilization stays unavailable on the verified device, so a supported-device screenshot does not
  exist yet.
- No publisher artwork is cleared, so Suggested Games still show the fallback composition.
- Task 2.2 stays under review. Nothing is committed or pushed, and Task 2.3 has not started.

## Task 2.2C final corrections (2026-12-14)

Owner review found five defects that the first verification pass did not catch. Each fix keeps the
structure, section order, five destinations, manual dependency injection and shared logic
unchanged. No new permission, dependency, backend, advertisement or fake functionality was added.

- \-\-\- Large-font bottom navigation. The bar measures the widest compact label at its true scaled
  size. If that label fits one line in one item width, labels are shown. Otherwise the whole bar is
  icon-only: all five destinations stay, icons stay aligned, and every item exposes its complete
  destination name as the accessible name. No mid-word break, no shrink, no disabled font scaling.
- \-\-\- Banner text at 200%. The pager height is now a minimum, not a fixed height. The page grows
  inside it, so the title, subtitle and action stay fully visible in portrait and landscape.
  Decorative banner art is shown only when the page is wide enough and at least as wide as it is
  tall, which also corrects the squeezed landscape proportions. Manual swipe and dots are
  unchanged. Height caps were raised to 220 dp (compact) and 340 dp (portrait) so growth still has
  an upper bound.
- \-\-\- Section spacing. Recently Played and Installed Games now use the same 8 dp heading-to-
  content gap as Performance and Suggested. The shared section header action keeps its 48 dp
  touch target, but that target no longer decides the measured row height, so the gap is equal in
  every section. Touch targets stay at least 48 dp.
- \-\-\- CPU line spacing. The "CPU usage — Unavailable" note is a flow row with an 8 dp gap and
  natural wrap, so the two words keep their space at 200% font.
- \-\-\- Thermal wording. Home now uses plain words (Normal, Slightly warm, Warm, Hot, Very hot,
  Too hot, Shutting down). The Details dialog keeps the original Android severity term and explains
  it in plain text (for example "Android calls this level Light."). The thermal status remains a
  severity level, never a temperature.

Verification: 266 unit tests, 198 instrumented tests, 0 failures, 0 errors; `:app:lintDebug`: 0
errors, 18 warnings; `:app:assembleDebug` and install on Nothing A069 pass. The checks include the
full suite and clean screenshots (normal portrait, both banner pages, landscape, landscape
Performance, the Details dialog, 200% Home with the complete banner action and icon-only bar, and
200% Game Space) in
`C:/Users/MrKartick/AppData/Local/Temp/arvex_2.2c/review2/`. Device settings were restored
after the captures: font scale 1.0, auto-rotation on, portrait unlocked.

Remaining limitations after the final corrections:

- Licensed publisher artwork is not integrated. Recording the licence evidence and integrating
  cleared artwork is a future improvement before public beta; until then Suggested Games use the
  neutral fallback.
- CPU utilization stays unavailable on the verified device.
- Task 2.2C stays under review. Nothing is committed or pushed, and Task 2.3 has not started.

## Approval (2026-12-15)

Task 2.2, including refinements 2.2A, 2.2B and 2.2C, is approved for MVP and committed locally as
`feat(home): implement adaptive gaming dashboard and performance overview`. Task 2.3 is the next
pending task and has not started. The limitations above stay in force: licensed publisher artwork
is a future improvement before public beta, and CPU utilization stays unavailable where Android
blocks the source.
