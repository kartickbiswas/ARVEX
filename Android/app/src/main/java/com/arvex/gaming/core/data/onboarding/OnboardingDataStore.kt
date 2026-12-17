package com.arvex.gaming.core.data.onboarding

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Persisted keys of the one onboarding file. */
internal object OnboardingKeys {
    val completed = booleanPreferencesKey("onboarding_completed")
    val completedAt = longPreferencesKey("onboarding_completed_at")
}

/** A corrupt onboarding file recovers empty (not completed) instead of crashing startup. */
internal val onboardingCorruptionHandler: ReplaceFileCorruptionHandler<Preferences> =
    ReplaceFileCorruptionHandler { emptyPreferences() }

/** Dedicated file, matching the existing one-file-per-feature pattern. */
val Context.onboardingDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "onboarding",
    corruptionHandler = onboardingCorruptionHandler,
)

/** File-backed factory shared by repository tests; production uses [onboardingDataStore]. */
internal fun createOnboardingDataStore(
    file: File,
    scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
): DataStore<Preferences> = PreferenceDataStoreFactory.create(
    corruptionHandler = onboardingCorruptionHandler,
    scope = scope,
    produceFile = { file },
)
