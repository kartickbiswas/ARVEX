package com.arvex.gaming.core.data.game

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.arvex.gaming.core.domain.UserGameOverridesRepository
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserGameOverrides
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Preferences DataStore implementation of [UserGameOverridesRepository].
 *
 * Every write is one `edit` block, so the added and hidden sets change together or not at all.
 * DataStore serialises `edit` calls, so concurrent writes cannot overwrite each other.
 *
 * Errors are not swallowed: a read error is thrown by the [overrides] flow, and a write error is
 * thrown by the calling suspend function. The caller decides how to show the failure.
 *
 * Stored values that are not valid package names are ignored on read. They are never written by this
 * class and never crash a collector.
 */
class DataStoreUserGameOverridesRepository(
    private val dataStore: DataStore<Preferences>,
) : UserGameOverridesRepository {

    override val overrides: Flow<Map<PackageName, UserGameOverrides>> =
        dataStore.data.map { preferences -> preferences.toOverrides() }

    override suspend fun add(packageName: PackageName) {
        dataStore.edit { preferences ->
            val value = packageName.value
            preferences[UserGameOverrideKeys.hidden] =
                preferences[UserGameOverrideKeys.hidden].orEmpty() - value
            preferences[UserGameOverrideKeys.added] =
                preferences[UserGameOverrideKeys.added].orEmpty() + value
        }
    }

    override suspend fun hide(packageName: PackageName) {
        dataStore.edit { preferences ->
            val value = packageName.value
            preferences[UserGameOverrideKeys.added] =
                preferences[UserGameOverrideKeys.added].orEmpty() - value
            preferences[UserGameOverrideKeys.hidden] =
                preferences[UserGameOverrideKeys.hidden].orEmpty() + value
        }
    }

    override suspend fun remove(packageName: PackageName) {
        dataStore.edit { preferences ->
            val value = packageName.value
            preferences[UserGameOverrideKeys.added] =
                preferences[UserGameOverrideKeys.added].orEmpty() - value
            preferences[UserGameOverrideKeys.hidden] =
                preferences[UserGameOverrideKeys.hidden].orEmpty() - value
        }
    }

    override suspend fun clear() {
        dataStore.edit { preferences ->
            preferences.remove(UserGameOverrideKeys.added)
            preferences.remove(UserGameOverrideKeys.hidden)
        }
    }

    private fun Preferences.toOverrides(): Map<PackageName, UserGameOverrides> {
        val addedValues = this[UserGameOverrideKeys.added].orEmpty()
        val hiddenValues = this[UserGameOverrideKeys.hidden].orEmpty()

        return (addedValues + hiddenValues)
            .mapNotNull(::packageNameOrNull)
            .associateWith { packageName ->
                UserGameOverrides(
                    added = packageName.value in addedValues,
                    hidden = packageName.value in hiddenValues,
                )
            }
    }

    private fun packageNameOrNull(raw: String): PackageName? =
        if (PackageName.isValid(raw)) PackageName(raw) else null
}
