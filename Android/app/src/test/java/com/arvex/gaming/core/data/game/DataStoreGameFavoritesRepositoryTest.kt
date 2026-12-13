package com.arvex.gaming.core.data.game

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.arvex.gaming.core.model.PackageName
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreGameFavoritesRepositoryTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val scopes = mutableListOf<CoroutineScope>()
    private var fileCounter = 0

    private val packageA = PackageName("com.example.alpha")
    private val packageB = PackageName("com.example.beta")
    private val unknownPackage = PackageName("com.removed.game")

    @After
    fun tearDown() {
        scopes.forEach { it.cancel() }
    }

    private fun newStore(fileName: String = "favorites-${fileCounter++}.preferences_pb"):
        DataStore<Preferences> {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        scopes += scope
        return createGameFavoritesDataStore(File(temporaryFolder.root, fileName), scope)
    }

    private fun newRepository(store: DataStore<Preferences> = newStore()) =
        DataStoreGameFavoritesRepository(store)

    @Test
    fun `adding a favorite emits and stores the package`() {
        val repository = newRepository()

        runBlocking { repository.add(packageA) }

        assertEquals(setOf(packageA), runBlocking { repository.favorites.first() })
    }

    @Test
    fun `removing a favorite removes only that package`() {
        val repository = newRepository()

        runBlocking {
            repository.add(packageA)
            repository.add(packageB)
            repository.remove(packageA)
        }

        assertEquals(setOf(packageB), runBlocking { repository.favorites.first() })
    }

    @Test
    fun `toggle adds then removes a favorite`() {
        val repository = newRepository()

        runBlocking {
            repository.toggle(packageA)
            assertEquals(setOf(packageA), repository.favorites.first())
            repository.toggle(packageA)
        }

        assertTrue(runBlocking { repository.favorites.first() }.isEmpty())
    }

    @Test
    fun `multiple and unknown packages remain independently persisted`() {
        val repository = newRepository()

        runBlocking {
            repository.add(packageA)
            repository.add(packageB)
            repository.add(unknownPackage)
        }

        assertEquals(setOf(packageA, packageB, unknownPackage), runBlocking { repository.favorites.first() })
    }

    @Test
    fun `favorites survive repository and datastore recreation`() {
        val file = File(temporaryFolder.root, "recreation.preferences_pb")
        val firstJob = Job()
        val firstScope = CoroutineScope(Dispatchers.IO + firstJob)
        scopes += firstScope
        val first = DataStoreGameFavoritesRepository(createGameFavoritesDataStore(file, firstScope))
        runBlocking {
            first.add(packageA)
            first.add(packageB)
        }
        firstJob.complete()
        runBlocking { firstJob.join() }
        scopes.remove(firstScope)

        val secondScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        scopes += secondScope
        val second = DataStoreGameFavoritesRepository(createGameFavoritesDataStore(file, secondScope))

        assertEquals(setOf(packageA, packageB), runBlocking { second.favorites.first() })
    }

    @Test
    fun `invalid stored package strings are ignored without losing valid favorites`() {
        val store = newStore()
        val repository = newRepository(store)

        runBlocking {
            store.edit { preferences ->
                preferences[GameFavoriteKeys.packages] =
                    setOf(packageA.value, "not a package", "com..broken")
            }
        }

        assertEquals(setOf(packageA), runBlocking { repository.favorites.first() })
    }

    @Test
    fun `concurrent additions preserve every favorite`() {
        val repository = newRepository()

        runBlocking {
            coroutineScope {
                (1..32).forEach { index ->
                    launch { repository.add(PackageName("com.example.game$index")) }
                }
            }
        }

        assertEquals(32, runBlocking { repository.favorites.first() }.size)
    }

    @Test
    fun `concurrent toggles are atomic`() {
        val repository = newRepository()

        runBlocking {
            coroutineScope {
                repeat(20) { launch { repository.toggle(packageA) } }
            }
        }

        assertTrue(runBlocking { repository.favorites.first() }.isEmpty())
    }

    @Test
    fun `read failures are exposed`() {
        val repository = DataStoreGameFavoritesRepository(
            FailingDataStore(readFails = true, writeFails = false),
        )

        assertThrows(IOException::class.java) {
            runBlocking { withTimeout(5_000) { repository.favorites.first() } }
        }
    }

    @Test
    fun `write failures are exposed`() {
        val repository = DataStoreGameFavoritesRepository(
            FailingDataStore(readFails = false, writeFails = true),
        )

        assertThrows(IOException::class.java) {
            runBlocking { repository.add(packageA) }
        }
    }

    private class FailingDataStore(
        private val readFails: Boolean,
        private val writeFails: Boolean,
    ) : DataStore<Preferences> {
        override val data = if (readFails) {
            flow<Preferences> { throw IOException("simulated read failure") }
        } else {
            flow { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        }

        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences,
        ): Preferences {
            if (writeFails) throw IOException("simulated write failure")
            return transform(androidx.datastore.preferences.core.emptyPreferences())
        }
    }
}
