package com.arvex.gaming.core.data.activity

import com.arvex.gaming.core.domain.DEFAULT_EVENT_LIMIT
import com.arvex.gaming.core.domain.DEFAULT_RECENT_LIMIT
import com.arvex.gaming.core.domain.GameActivityRepository
import com.arvex.gaming.core.domain.GameActivitySummary
import com.arvex.gaming.core.domain.GameIdentity
import com.arvex.gaming.core.domain.GameLaunchEvent
import com.arvex.gaming.core.domain.MAX_EVENT_LIMIT
import com.arvex.gaming.core.domain.MAX_RECENT_LIMIT
import com.arvex.gaming.core.domain.PlatformId
import com.arvex.gaming.core.domain.limitRecent
import com.arvex.gaming.core.domain.resolveRecentGames
import com.arvex.gaming.core.model.Game
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.Instant

/**
 * Room-backed activity history.
 *
 * Reads are reactive Room `Flow`s, so a recorded dispatch updates any observer without a manual
 * refresh. [observeRecent] is bounded in SQL by [MAX_RECENT_LIMIT]; [observeVisibleRecent] pages
 * through that bounded history, joins each page to the visible library and applies the caller's
 * limit only after filtering, so hidden or unavailable rows (however many) cannot crowd out
 * launchable games. Writes throw on failure; the recording launcher reports them without changing
 * the launch outcome.
 */
class RoomGameActivityRepository(
    private val dao: GameActivityDao,
) : GameActivityRepository {

    override fun observeRecent(limit: Int): Flow<List<GameActivitySummary>> =
        dao.observeRecent(limit.coerceIn(1, MAX_RECENT_LIMIT)).map { rows ->
            rows.map(GameActivityEntity::toDomain)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeVisibleRecent(
        library: List<Game>,
        limit: Int,
    ): Flow<List<GameActivitySummary>> =
        dao.observeRecent(MAX_RECENT_LIMIT).flatMapLatest { firstPage ->
            // Filter BEFORE taking the caller's limit, in bounded pages. A single
            // LIMIT MAX_RECENT_LIMIT query would still starve the result when more than that many
            // newest rows are hidden/unavailable, so page forward by the last row of each page
            // until the visible limit is filled or history is exhausted. Each emission re-reads
            // from the first page, so updates stay reactive.
            flow {
                val target = limit.coerceIn(1, MAX_RECENT_LIMIT)
                val visible = mutableListOf<GameActivitySummary>()
                var page: List<GameActivityEntity> = firstPage
                while (page.isNotEmpty() && visible.size < target) {
                    val joined = page.map(GameActivityEntity::toDomain)
                        .resolveRecentGames(library)
                    for (recent in joined) {
                        if (visible.size >= target) break
                        visible += recent.activity
                    }
                    if (visible.size >= target) break
                    val last = page.last()
                    page = dao.recentPageAfter(
                        lastLaunchAt = last.lastLaunchAt,
                        platformId = last.platformId,
                        gameId = last.gameId,
                        limit = MAX_RECENT_LIMIT,
                    ).first()
                }
                emit(visible)
            }
        }

    override fun observeActivity(identity: GameIdentity): Flow<GameActivitySummary?> =
        dao.observeActivity(identity.platformId.value, identity.gameId)
            .map { row -> row?.toDomain() }

    override fun observeLastLaunch(identity: GameIdentity): Flow<Instant?> =
        dao.observeLastLaunch(identity.platformId.value, identity.gameId)
            .map { millis -> millis?.let(Instant::ofEpochMilli) }

    override fun observeLaunchCount(identity: GameIdentity): Flow<Int> =
        dao.observeLaunchCount(identity.platformId.value, identity.gameId)
            .map { count -> count ?: 0 }

    override fun observeLaunchEvents(
        identity: GameIdentity,
        limit: Int,
    ): Flow<List<GameLaunchEvent>> =
        dao.observeEvents(
            platformId = identity.platformId.value,
            gameId = identity.gameId,
            limit = limit.coerceIn(1, MAX_EVENT_LIMIT),
        ).map { rows -> rows.map(GameLaunchEventEntity::toDomain) }

    override suspend fun recordSuccessfulDispatch(
        identity: GameIdentity,
        dispatchedAt: Instant,
    ) {
        dao.recordDispatch(
            platformId = identity.platformId.value,
            gameId = identity.gameId,
            dispatchedAt = dispatchedAt.toEpochMilli(),
        )
    }

    override suspend fun clearGame(identity: GameIdentity) {
        dao.clearGame(identity.platformId.value, identity.gameId)
    }

    override suspend fun clearAll() {
        dao.clearAll()
    }
}

internal fun GameActivityEntity.toDomain(): GameActivitySummary =
    GameActivitySummary(
        identity = GameIdentity(PlatformId(platformId), gameId),
        firstLaunchAt = Instant.ofEpochMilli(firstLaunchAt),
        lastLaunchAt = Instant.ofEpochMilli(lastLaunchAt),
        launchCount = launchCount,
    )

internal fun GameLaunchEventEntity.toDomain(): GameLaunchEvent =
    GameLaunchEvent(
        id = id,
        identity = GameIdentity(PlatformId(platformId), gameId),
        dispatchedAt = Instant.ofEpochMilli(dispatchedAt),
    )
