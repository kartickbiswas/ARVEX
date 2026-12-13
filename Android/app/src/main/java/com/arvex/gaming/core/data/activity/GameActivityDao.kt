package com.arvex.gaming.core.data.activity

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Room access for activity history.
 *
 * Recent queries are bounded in SQL, so a large history never enters memory at once. The two
 * write paths that touch both tables run in one transaction: a summary can never disagree with its
 * events.
 */
@Dao
abstract class GameActivityDao {

    @Query(
        """
        SELECT * FROM game_activity
        ORDER BY last_launch_at DESC, platform_id ASC, game_id ASC
        LIMIT :limit
        """,
    )
    abstract fun observeRecent(limit: Int): Flow<List<GameActivityEntity>>

    /**
     * The page of recent rows strictly after a keyset cursor, in the same order as
     * [observeRecent]. Used by the visible-recent join to page past arbitrarily many
     * hidden/unavailable rows without double-counting or skipping a row at a page boundary.
     */
    @Query(
        """
        SELECT * FROM game_activity
        WHERE (last_launch_at < :lastLaunchAt)
           OR (last_launch_at = :lastLaunchAt AND platform_id > :platformId)
           OR (last_launch_at = :lastLaunchAt AND platform_id = :platformId AND game_id > :gameId)
        ORDER BY last_launch_at DESC, platform_id ASC, game_id ASC
        LIMIT :limit
        """,
    )
    abstract fun recentPageAfter(
        lastLaunchAt: Long,
        platformId: String,
        gameId: String,
        limit: Int,
    ): Flow<List<GameActivityEntity>>

    @Query(
        """
        SELECT * FROM game_activity
        WHERE platform_id = :platformId AND game_id = :gameId
        """,
    )
    abstract fun observeActivity(platformId: String, gameId: String): Flow<GameActivityEntity?>

    @Query(
        """
        SELECT last_launch_at FROM game_activity
        WHERE platform_id = :platformId AND game_id = :gameId
        """,
    )
    abstract fun observeLastLaunch(platformId: String, gameId: String): Flow<Long?>

    @Query(
        """
        SELECT launch_count FROM game_activity
        WHERE platform_id = :platformId AND game_id = :gameId
        """,
    )
    abstract fun observeLaunchCount(platformId: String, gameId: String): Flow<Int?>

    @Query(
        """
        SELECT * FROM game_launch_event
        WHERE platform_id = :platformId AND game_id = :gameId
        ORDER BY dispatched_at DESC, id DESC
        LIMIT :limit
        """,
    )
    abstract fun observeEvents(
        platformId: String,
        gameId: String,
        limit: Int,
    ): Flow<List<GameLaunchEventEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertSummaryIfAbsent(summary: GameActivityEntity)

    @Query(
        """
        UPDATE game_activity
        SET last_launch_at = MAX(last_launch_at, :dispatchedAt), launch_count = launch_count + 1
        WHERE platform_id = :platformId AND game_id = :gameId
        """,
    )
    abstract suspend fun incrementSummary(
        platformId: String,
        gameId: String,
        dispatchedAt: Long,
    )

    @Insert
    abstract suspend fun insertEvent(event: GameLaunchEventEntity)

    @Query(
        """
        DELETE FROM game_activity
        WHERE platform_id = :platformId AND game_id = :gameId
        """,
    )
    abstract suspend fun deleteSummary(platformId: String, gameId: String)

    @Query(
        """
        DELETE FROM game_launch_event
        WHERE platform_id = :platformId AND game_id = :gameId
        """,
    )
    abstract suspend fun deleteEvents(platformId: String, gameId: String)

    @Query("DELETE FROM game_activity")
    abstract suspend fun deleteAllSummaries()

    @Query("DELETE FROM game_launch_event")
    abstract suspend fun deleteAllEvents()

    /**
     * One transaction per accepted dispatch.
     *
     * The summary is inserted with count 0 only when absent, so `first_launch_at` is written once
     * and the increment produces either 1 (new game) or the next count. Two concurrent dispatches
     * serialise on the database, so neither can lose the other's increment. The summary's last
     * launch only moves forward (`MAX`), so an event stamped by a clock that jumped backwards
     * never makes `lastLaunchAt` earlier than the first launch; the event row itself keeps the
     * true wall-clock time.
     */
    @Transaction
    open suspend fun recordDispatch(
        platformId: String,
        gameId: String,
        dispatchedAt: Long,
    ) {
        insertSummaryIfAbsent(
            GameActivityEntity(
                platformId = platformId,
                gameId = gameId,
                firstLaunchAt = dispatchedAt,
                lastLaunchAt = dispatchedAt,
                launchCount = 0,
            ),
        )
        incrementSummary(platformId = platformId, gameId = gameId, dispatchedAt = dispatchedAt)
        insertEvent(
            GameLaunchEventEntity(
                platformId = platformId,
                gameId = gameId,
                dispatchedAt = dispatchedAt,
            ),
        )
    }

    @Transaction
    open suspend fun clearGame(platformId: String, gameId: String) {
        deleteSummary(platformId = platformId, gameId = gameId)
        deleteEvents(platformId = platformId, gameId = gameId)
    }

    @Transaction
    open suspend fun clearAll() {
        deleteAllSummaries()
        deleteAllEvents()
    }
}
