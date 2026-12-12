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

/** Preference keys. Two independent string sets; no JSON, no custom file format. */
internal object UserGameOverrideKeys {
    val added = stringSetPreferencesKey("user_added_game_packages")
    val hidden = stringSetPreferencesKey("user_hidden_game_packages")
}

/**
 * Corruption policy: only a `CorruptionException` (an unreadable file) is replaced with empty
 * preferences. Valid data is never cleared, and there is no periodic rewrite. A corrupt file cannot
 * be parsed, so its contents are already unrecoverable; replacing it lets the user continue and
 * avoids a permanent failure loop.
 */
internal val userGameOverridesCorruptionHandler: ReplaceFileCorruptionHandler<Preferences> =
    ReplaceFileCorruptionHandler { emptyPreferences() }

/**
 * The single, application-owned Preferences DataStore for user game overrides.
 *
 * The `by preferencesDataStore` delegate caches one DataStore per process for this file. Always call
 * it on an application context (as the future `AppContainer` will) so the instance outlives screens
 * and activities. Do not create another DataStore for `user_game_overrides.preferences_pb`; two
 * active instances for one file are an error.
 */
val Context.userGameOverridesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_game_overrides",
    corruptionHandler = userGameOverridesCorruptionHandler,
)

/**
 * Factory used by host tests to point the same schema and corruption policy at a temporary file.
 * Production code uses [userGameOverridesDataStore] above.
 */
internal fun createUserGameOverridesDataStore(
    file: File,
    scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
): DataStore<Preferences> = PreferenceDataStoreFactory.create(
    corruptionHandler = userGameOverridesCorruptionHandler,
    scope = scope,
    produceFile = { file },
)
