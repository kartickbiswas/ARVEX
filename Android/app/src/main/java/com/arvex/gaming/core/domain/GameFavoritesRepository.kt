package com.arvex.gaming.core.domain

import com.arvex.gaming.core.model.PackageName
import kotlinx.coroutines.flow.Flow

/** Persists the user's favorite package identities independently of library membership. */
interface GameFavoritesRepository {
    /** All valid saved identities, including packages not currently visible in the library. */
    val favorites: Flow<Set<PackageName>>

    /** Marks [packageName] as a favorite. */
    suspend fun add(packageName: PackageName)

    /** Removes [packageName] from favorites. */
    suspend fun remove(packageName: PackageName)

    /** Atomically adds or removes [packageName], returning the resulting favorite state. */
    suspend fun toggle(packageName: PackageName): Boolean
}
