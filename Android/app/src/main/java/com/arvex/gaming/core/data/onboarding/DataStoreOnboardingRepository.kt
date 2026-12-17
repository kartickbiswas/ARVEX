package com.arvex.gaming.core.data.onboarding

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.arvex.gaming.core.domain.OnboardingCompletion
import com.arvex.gaming.core.domain.OnboardingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Preferences DataStore implementation of [OnboardingRepository]. */
class DataStoreOnboardingRepository(
    private val dataStore: DataStore<Preferences>,
) : OnboardingRepository {

    override fun observeCompletion(): Flow<OnboardingCompletion> =
        dataStore.data.map { preferences ->
            preferences.toCompletion()
        }

    override suspend fun markCompleted(nowEpochMillis: Long) {
        dataStore.edit { preferences ->
            preferences[OnboardingKeys.completed] = true
            preferences[OnboardingKeys.completedAt] = nowEpochMillis
        }
    }
}

/** Maps stored preferences to the domain value; absent keys mean "not completed". */
internal fun Preferences.toCompletion(): OnboardingCompletion = OnboardingCompletion(
    completed = this[OnboardingKeys.completed] ?: false,
    completedAtEpochMillis = this[OnboardingKeys.completedAt],
)
