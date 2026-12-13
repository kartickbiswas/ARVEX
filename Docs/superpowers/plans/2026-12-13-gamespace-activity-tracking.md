# Task 2.1 — Game activity tracking

**Status:** Completed and approved (2026-12-13), and committed as
`feat(activity): add persistent game launch tracking`.

Final closure note: the final review's application-scope retry was removed as unsafe at closure —
a blind second attempt could duplicate a committed event/count or resurrect cleared history.
Recording now makes exactly one `NonCancellable` attempt with the timestamp captured once.
`observeVisibleRecent` pages by keyset cursor (`recentPageAfter`, 500 rows per page) so the visible
limit fills even past more than 500 hidden/unavailable rows. Final verified baseline: 195 unit
tests passed, 173 instrumented tests passed on Nothing A069, 0 lint errors, 18 lint warnings,
successful debug build and physical-device installation and launch. Limitations preserved: dispatch
does not prove gameplay; no playtime/session tracking; process termination may prevent one event
from being recorded; the activity database is excluded from backup and device transfer; the
AGP/KSP compatibility flag is temporary; verification is single-device; the intermittent
design-system test failure's exact cause remains unconfirmed.

Baseline: `35c1330` (Task 1.8K, approved and committed). Baseline checks: 175 unit tests, 155
instrumented tests, 0 lint errors, 18 lint warnings, debug build and installation successful.

Final Task 2.1 checks (2026-12-13): 191 unit tests passed (+16), 168 instrumented tests passed
(+13) on Nothing A069, 0 lint errors, 18 lint warnings, debug build and installation successful.
One earlier full-suite run had a flaky design-system failure that passed alone; the clean rerun
passed all 168. Device checks confirmed real-launch reordering, one record per double tap, no
record for a disabled game, and persistence after a force-stop.

Final-review corrections (2026-12-13): the accepted-dispatch write is shielded with
`NonCancellable` (one attempt; an earlier application-scope retry was removed at final closure as
unsafe), the summary's
last launch only moves forward (`MAX`) under a backward wall-clock jump, and
`observeVisibleRecent` filters hidden/unavailable games before applying the caller's limit
(paged by keyset cursor at closure).
Added coverage: cancellation after dispatch, transient-failure retry, backward clock, 40-way
concurrent consistency, filter-before-limit (domain + Room), and clearing activity without
touching favorites/overrides. Final rerun: 194 unit tests (+3), 172 instrumented tests (+4),
0 lint errors / 18 warnings, debug build and reinstall-launch successful. The flaky
design-system class passes alone (13 tests); its file is unchanged by Task 2.1, so this is a
pre-existing timing issue, not a regression. No test was disabled, delayed, or weakened.

## Scope

1. Domain (`core/domain`):
   - `GameIdentity(platformId, gameId)` — stable, platform-aware identity; Android uses the package.
   - `GameActivitySummary`, `GameLaunchEvent`, `RecentGame`.
   - `GameActivityRepository` with bounded recent/event queries and explicit clearing.
   - `ActivityRecordingGameLauncher` — records only `Dispatched`, never changes the launch result.
   - `resolveRecentGames` — joins history to the visible library without deleting records.
2. Data (`core/data/activity`):
   - Room 2.8.5 database `arvex_activity.db`, schema version 1, exported schema.
   - `game_activity` (composite key platform + game) and `game_launch_event` (indexed).
   - One transaction per dispatch; bounded SQL reads; deterministic ordering.
   - `RoomGameActivityRepository`.
3. Integration:
   - `AppContainer` builds the database once and wraps `DefaultGameLauncher` with the recorder.
   - Game Space gains `RecentlyLaunched` sorting and receives the repository through its factory.
   - Backup rules exclude the activity database from cloud backup and device transfer.
4. Tests:
   - Domain: identity, summary validation, recording semantics, failure handling, recent join.
   - ViewModel: recent ordering, equal-timestamp fallback, read-failure fallback.
   - Instrumented Room: first/repeated dispatch, events, ordering, isolation, clearing,
     persistence across recreation, bounded queries, concurrent writes.
5. Docs: architecture §10.3/§12.5, feature specification §3, roadmap Task 2.1.

## Non-goals

Playtime, session duration, foreground monitoring, launches outside ARVEX, FPS, Performance
Center, Game Bar, Portal integrations, cloud sync, Home UI, Settings UI.

## Android and toolchain notes

- Room 2.8.5 is the current stable Google Maven release; KSP is `2.2.10-2.0.2`, the build AGP 9.5.3
  pins for Kotlin 2.2.10.
- AGP 9 built-in Kotlin rejects the Kotlin source-set DSL that this KSP version uses. The documented
  compatibility flag `android.disallowKotlinSourceSets=false` is set in `gradle.properties`; remove
  it when AGP 9.6+ allows a newer standalone KSP.
- Schema JSON is written to `Android/app/schemas` and committed.
- No migration exists yet. A future schema change must add a reviewed migration; destructive
  migration is not configured.
