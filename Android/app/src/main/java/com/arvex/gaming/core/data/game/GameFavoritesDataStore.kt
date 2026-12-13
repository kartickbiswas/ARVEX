package com.arvex.gaming.core.data.game

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** The one persisted key for favorite package identities. */
internal object GameFavoriteKeys {
    val packages = stringSetPreferencesKey("favorite_game_packages")
}

/** Corrupt favorites cannot be decoded; recover with empty preferences without affecting overrides. */
internal val gameFavoritesCorruptionHandler: ReplaceFileCorruptionHandler<Preferences> =
    ReplaceFileCorruptionHandler { emptyPreferences() }

/** One application-owned Preferences DataStore, separate from add/hide decisions. */
val Context.gameFavoritesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "game_favorites",
    corruptionHandler = gameFavoritesCorruptionHandler,
)

/** File-backed factory shared by repository tests; production uses [gameFavoritesDataStore]. */
internal fun createGameFavoritesDataStore(
    file: File,
    scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
): DataStore<Preferences> = PreferenceDataStoreFactory.create(
    corruptionHandler = gameFavoritesCorruptionHandler,
    scope = scope,
    produceFile = { file },
)
