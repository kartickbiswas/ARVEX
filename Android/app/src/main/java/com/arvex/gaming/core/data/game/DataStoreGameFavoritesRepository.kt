package com.arvex.gaming.core.data.game

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.arvex.gaming.core.domain.GameFavoritesRepository
import com.arvex.gaming.core.model.PackageName
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Preferences DataStore repository for favorites, independent of user add/hide overrides. */
class DataStoreGameFavoritesRepository(
    private val dataStore: DataStore<Preferences>,
) : GameFavoritesRepository {

    override val favorites: Flow<Set<PackageName>> = dataStore.data.map { preferences ->
        preferences[GameFavoriteKeys.packages]
            .orEmpty()
            .mapNotNull(::validPackageNameOrNull)
            .toSet()
    }

    override suspend fun add(packageName: PackageName) {
        dataStore.edit { preferences ->
            preferences[GameFavoriteKeys.packages] =
                preferences[GameFavoriteKeys.packages].orEmpty() + packageName.value
        }
    }

    override suspend fun remove(packageName: PackageName) {
        dataStore.edit { preferences ->
            val updated = preferences[GameFavoriteKeys.packages].orEmpty() - packageName.value
            if (updated.isEmpty()) {
                preferences.remove(GameFavoriteKeys.packages)
            } else {
                preferences[GameFavoriteKeys.packages] = updated
            }
        }
    }

    override suspend fun toggle(packageName: PackageName): Boolean {
        var isFavorite = false
        dataStore.edit { preferences ->
            val current = preferences[GameFavoriteKeys.packages].orEmpty()
            isFavorite = packageName.value !in current
            val updated = if (isFavorite) current + packageName.value else current - packageName.value
            if (updated.isEmpty()) {
                preferences.remove(GameFavoriteKeys.packages)
            } else {
                preferences[GameFavoriteKeys.packages] = updated
            }
        }
        return isFavorite
    }

    private fun validPackageNameOrNull(value: String): PackageName? =
        if (PackageName.isValid(value)) PackageName(value) else null
}
