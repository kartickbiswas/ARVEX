package com.arvex.gaming.core.data.activity

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Local activity database. Version 1 has no migrations yet.
 *
 * `exportSchema` is on, so every schema version is written to `app/schemas` and a future change
 * must add a reviewed migration. Destructive migration is deliberately not configured: losing
 * history is never an acceptable fallback.
 */
@Database(
    entities = [
        GameActivityEntity::class,
        GameLaunchEventEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class ArvexActivityDatabase : RoomDatabase() {

    abstract fun gameActivityDao(): GameActivityDao

    companion object {
        /** Stored in the app's private database directory. */
        const val NAME: String = "arvex_activity.db"
    }
}
