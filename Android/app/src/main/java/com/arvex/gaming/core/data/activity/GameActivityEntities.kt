package com.arvex.gaming.core.data.activity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One aggregated activity row per platform game.
 *
 * The composite key is platform + game id, so the same identifier on two platforms cannot share a
 * record. Timestamps are epoch milliseconds in UTC.
 */
@Entity(
    tableName = "game_activity",
    primaryKeys = ["platform_id", "game_id"],
)
data class GameActivityEntity(
    @ColumnInfo(name = "platform_id") val platformId: String,
    @ColumnInfo(name = "game_id") val gameId: String,
    @ColumnInfo(name = "first_launch_at") val firstLaunchAt: Long,
    @ColumnInfo(name = "last_launch_at") val lastLaunchAt: Long,
    @ColumnInfo(name = "launch_count") val launchCount: Int,
)

/**
 * One accepted launch dispatch.
 *
 * [id] is auto-generated and is the deterministic tie-break for equal timestamps. The index keeps
 * per-game history queries and the newest-first order cheap, so the whole table is never loaded.
 */
@Entity(
    tableName = "game_launch_event",
    indices = [
        Index(value = ["platform_id", "game_id", "dispatched_at"]),
    ],
)
data class GameLaunchEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "platform_id") val platformId: String,
    @ColumnInfo(name = "game_id") val gameId: String,
    @ColumnInfo(name = "dispatched_at") val dispatchedAt: Long,
)
