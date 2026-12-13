package com.arvex.gaming.core.domain

import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserOverrideState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant

/**
 * Stable identity of a game's activity across every supported platform.
 *
 * The pair is the key: the same game can exist on Android, Steam and an emulator, and the same
 * identifier text can mean different things on different platforms. Display names, artwork and
 * install paths are never part of the identity, so a rename or a reinstall keeps the history.
 *
 * [gameId] is a platform-owned stable value: the package name on Android, a store or library id on
 * future Portal integrations. It is never a display name.
 */
data class GameIdentity(
    val platformId: PlatformId,
    val gameId: String,
) {
    init {
        require(gameId.isNotBlank()) { "Game id must not be blank." }
    }

    companion object {
        /** Android activity identity is the validated package name on the Android platform. */
        fun android(packageName: PackageName): GameIdentity =
            GameIdentity(platformId = PlatformId.Android, gameId = packageName.value)
    }
}

/**
 * Aggregated launch-dispatch history for one [GameIdentity].
 *
 * A launch is only counted when Android (or a future platform launcher) accepted the request.
 * This is **not** proof of gameplay and carries no playtime, session length or FPS.
 *
 * Timestamps are UTC instants taken from an injectable wall clock. They are not the monotonic
 * clock that prevents duplicate launches.
 */
data class GameActivitySummary(
    val identity: GameIdentity,
    val firstLaunchAt: Instant,
    val lastLaunchAt: Instant,
    val launchCount: Int,
) {
    init {
        require(launchCount >= 1) { "A recorded activity needs at least one launch." }
        require(!lastLaunchAt.isBefore(firstLaunchAt)) {
            "Last launch must not be earlier than the first launch."
        }
    }
}

/** One accepted launch dispatch, kept as an individual history event. */
data class GameLaunchEvent(
    val id: Long,
    val identity: GameIdentity,
    val dispatchedAt: Instant,
)

/** A current library game joined with its persisted activity. */
data class RecentGame(
    val game: Game,
    val activity: GameActivitySummary,
)

/**
 * Local, persistent activity history for accepted launch dispatches.
 *
 * Implementations must be safe to observe from several screens, must never fabricate a launch and
 * must keep history when a game is hidden, uninstalled or renamed. Clearing is explicit only.
 */
interface GameActivityRepository {

    /**
     * Unique games ordered by their most recent accepted dispatch, newest first.
     *
     * The contract is about *visible* games for Home: implementations must combine this query
     * with the current library so that a small [limit] cannot consume rows that will be filtered
     * out later. See [resolveRecentGames] for the join rules. Implementations bound the rows they
     * keep in memory; the joined result may be shorter than [limit] when fewer visible games have
     * history.
     */
    fun observeRecent(limit: Int = DEFAULT_RECENT_LIMIT): Flow<List<GameActivitySummary>>

    /**
     * Visible recent games for Home (Task 2.2): the activity query joined with the current
     * library in [resolveRecentGames], so hidden and unavailable games cannot crowd out
     * launchable ones. Returns summaries newest first; the game's display data stays in the
     * library, which is why this returns summaries, not games.
     */
    fun observeVisibleRecent(
        library: List<Game>,
        limit: Int = DEFAULT_RECENT_LIMIT,
    ): Flow<List<GameActivitySummary>>

    /** Aggregated activity for one game, or `null` when it was never launched from ARVEX. */
    fun observeActivity(identity: GameIdentity): Flow<GameActivitySummary?>

    /** Last accepted dispatch time for one game, or `null` when it was never launched. */
    fun observeLastLaunch(identity: GameIdentity): Flow<Instant?>

    /** Number of accepted dispatches for one game; zero when unknown. */
    fun observeLaunchCount(identity: GameIdentity): Flow<Int>

    /** Individual events for one game, newest first, bounded by [limit]. */
    fun observeLaunchEvents(
        identity: GameIdentity,
        limit: Int = DEFAULT_EVENT_LIMIT,
    ): Flow<List<GameLaunchEvent>>

    /**
     * Records exactly one accepted dispatch.
     *
     * The implementation updates the summary and inserts the event in one transaction. Errors are
     * thrown so the caller can report them; the caller must not turn a recorded success into a
     * failed launch.
     */
    suspend fun recordSuccessfulDispatch(identity: GameIdentity, dispatchedAt: Instant)

    /** Removes one game's summary and events. Other games and preferences are untouched. */
    suspend fun clearGame(identity: GameIdentity)

    /** Removes all activity history. Library and preference stores are untouched. */
    suspend fun clearAll()
}

/** Default recent limit; large enough for Home and a future statistics screen. */
const val DEFAULT_RECENT_LIMIT: Int = 100

/** Default event page for one game. */
const val DEFAULT_EVENT_LIMIT: Int = 50

/** Hard cap accepted by a repository implementation, so a caller cannot load all history at once. */
const val MAX_EVENT_LIMIT: Int = 500

/** Hard cap for recent-game queries. */
const val MAX_RECENT_LIMIT: Int = 500

/**
 * Joins persisted activity to the current library.
 *
 * Records for games that are no longer visible are dropped from the result, never deleted: an
 * uninstalled or hidden game keeps its history and gets it back when it returns. With
 * [launchableOnly], a known but currently unavailable game is also left out, because it cannot be
 * offered as a launch target. Ordering stays newest first, with the game name as a deterministic
 * tie-break.
 */
fun List<GameActivitySummary>.resolveRecentGames(
    library: List<Game>,
    launchableOnly: Boolean = true,
): List<RecentGame> {
    val byIdentity = library
        .filter { it.userOverride != UserOverrideState.HIDDEN }
        .associateBy { GameIdentity.android(it.packageName) }

    return mapNotNull { summary ->
        val game = byIdentity[summary.identity] ?: return@mapNotNull null
        if (launchableOnly && game.availability != GameAvailability.AVAILABLE) return@mapNotNull null
        RecentGame(game = game, activity = summary)
    }.sortedWith(recentGameComparator)
}

/**
 * Takes the first [limit] visible entries of an already time-ordered history.
 *
 * Home must not apply its limit before filtering: if the newest rows belong to hidden or
 * unavailable games, a limit-first caller would show too few games. Callers therefore resolve the
 * full (bounded) history against the library first and only then take the limit here.
 */
internal fun List<RecentGame>.limitRecent(limit: Int): List<RecentGame> =
    take(limit.coerceIn(1, MAX_RECENT_LIMIT))
internal val recentGameComparator: Comparator<RecentGame> =
    compareByDescending<RecentGame> { it.activity.lastLaunchAt }
        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.game.displayName }
        .thenBy { it.game.packageName.value }
