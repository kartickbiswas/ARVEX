package com.arvex.gaming.core.data.game

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.arvex.gaming.core.domain.GameAllowlist
import com.arvex.gaming.core.domain.GameClassification
import com.arvex.gaming.core.domain.GameClassifier
import com.arvex.gaming.core.model.GameCategory
import com.arvex.gaming.core.model.GameClassificationSource
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserGameOverrides
import com.arvex.gaming.core.model.UserOverrideState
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
import kotlinx.coroutines.flow.produceIn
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

/**
 * Real Preferences DataStore tests on the host JVM. Every test uses its own temporary file, so no
 * two tests share storage. Coroutines use a real IO dispatcher; no timing shortcuts.
 */
class DataStoreUserGameOverridesRepositoryTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val scopes = mutableListOf<CoroutineScope>()
    private var fileCounter = 0

    private val packageA = PackageName("com.example.alpha")
    private val packageB = PackageName("com.example.beta")

    @After
    fun tearDown() {
        scopes.forEach { scope ->
            scope.cancel()
            runBlocking { scope.coroutineContext[Job]?.join() }
        }
    }

    private fun newStore(fileName: String = "overrides-${fileCounter++}.preferences_pb"): DataStore<Preferences> {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        scopes += scope
        return createUserGameOverridesDataStore(File(temporaryFolder.root, fileName), scope)
    }

    private fun newRepository(store: DataStore<Preferences> = newStore()) =
        DataStoreUserGameOverridesRepository(store)

    private fun read(repository: DataStoreUserGameOverridesRepository): Map<PackageName, UserGameOverrides> =
        runBlocking { repository.overrides.first() }

    @Test
    fun `initial state is empty`() {
        assertTrue(read(newRepository()).isEmpty())
    }

    @Test
    fun `adding a package persists it`() {
        val repository = newRepository()

        runBlocking { repository.add(packageA) }

        assertEquals(
            mapOf(packageA to UserGameOverrides(added = true)),
            read(repository),
        )
    }

    @Test
    fun `hiding a package persists it`() {
        val repository = newRepository()

        runBlocking { repository.hide(packageA) }

        assertEquals(
            mapOf(packageA to UserGameOverrides(hidden = true)),
            read(repository),
        )
    }

    @Test
    fun `adding removes a previous hidden override`() {
        val repository = newRepository()

        runBlocking {
            repository.hide(packageA)
            repository.add(packageA)
        }

        assertEquals(UserGameOverrides(added = true), read(repository).getValue(packageA))
    }

    @Test
    fun `hiding removes a previous added override`() {
        val repository = newRepository()

        runBlocking {
            repository.add(packageA)
            repository.hide(packageA)
        }

        assertEquals(UserGameOverrides(hidden = true), read(repository).getValue(packageA))
    }

    @Test
    fun `removing an override clears both states`() {
        val repository = newRepository()

        runBlocking {
            repository.add(packageA)
            repository.hide(packageB)
            repository.remove(packageA)
            repository.remove(packageB)
        }

        assertTrue(read(repository).isEmpty())
    }

    @Test
    fun `clear removes every decision`() {
        val repository = newRepository()

        runBlocking {
            repository.add(packageA)
            repository.hide(packageB)
            repository.clear()
        }

        assertTrue(read(repository).isEmpty())
    }

    @Test
    fun `multiple packages are stored independently`() {
        val repository = newRepository()

        runBlocking {
            repository.add(packageA)
            repository.hide(packageB)
        }

        assertEquals(
            mapOf(
                packageA to UserGameOverrides(added = true),
                packageB to UserGameOverrides(hidden = true),
            ),
            read(repository),
        )
    }

    @Test
    fun `duplicate additions do not create duplicate entries`() {
        val store = newStore()
        val repository = newRepository(store)

        runBlocking {
            repeat(5) { repository.add(packageA) }
        }

        assertEquals(1, read(repository).size)
        val stored = runBlocking { store.data.first() }
        assertEquals(setOf(packageA.value), stored[UserGameOverrideKeys.added].orEmpty())
    }

    @Test
    fun `malformed package identifiers cannot reach the repository`() {
        assertThrows(IllegalArgumentException::class.java) {
            PackageName("com..invalid")
        }
        assertThrows(IllegalArgumentException::class.java) {
            PackageName("not a package")
        }
    }

    @Test
    fun `values survive DataStore recreation on the same file`() {
        val file = File(temporaryFolder.root, "recreation.preferences_pb")

        val firstJob = Job()
        val firstScope = CoroutineScope(Dispatchers.IO + firstJob)
        scopes += firstScope
        val first = newRepository(createUserGameOverridesDataStore(file, firstScope))
        runBlocking {
            first.add(packageA)
            first.hide(packageB)
        }
        val beforeRecreation = read(first)
        firstJob.complete()
        runBlocking { firstJob.join() }
        scopes.remove(firstScope)

        val secondScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        scopes += secondScope
        val second = newRepository(createUserGameOverridesDataStore(file, secondScope))

        assertEquals(beforeRecreation, read(second))
        assertEquals(UserGameOverrides(added = true), read(second).getValue(packageA))
    }

    @Test
    fun `the flow emits updated override states`() = runBlocking {
        val repository = newRepository()
        val channel = repository.overrides.produceIn(this)

        assertTrue(withTimeout(5_000) { channel.receive() }.isEmpty())

        repository.add(packageA)

        val updated = withTimeout(5_000) { channel.receive() }
        assertEquals(UserGameOverrides(added = true), updated.getValue(packageA))
        channel.cancel()
    }

    @Test
    fun `concurrent writes preserve every operation`() {
        val repository = newRepository()

        runBlocking {
            coroutineScope {
                (1..25).forEach { index ->
                    launch { repository.add(PackageName("com.example.game$index")) }
                }
            }
        }

        val stored = read(repository)
        assertEquals(25, stored.size)
        assertTrue(stored.values.all { it.added && !it.hidden })
    }

    @Test
    fun `read failures are thrown, not hidden`() {
        val repository = DataStoreUserGameOverridesRepository(
            FailingDataStore(readFails = true, writeFails = false),
        )

        assertThrows(IOException::class.java) {
            runBlocking { repository.overrides.first() }
        }
    }

    @Test
    fun `write failures are thrown, not hidden`() {
        val repository = DataStoreUserGameOverridesRepository(
            FailingDataStore(readFails = false, writeFails = true),
        )

        assertThrows(IOException::class.java) {
            runBlocking { repository.add(packageA) }
        }
    }

    @Test
    fun `a corrupt file is replaced with empty preferences and stays usable`() {
        val file = File(temporaryFolder.root, "corrupt.preferences_pb")
        file.writeBytes(byteArrayOf(0x7F, 0x00, 0x01, 0x02))
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        scopes += scope
        val repository = newRepository(createUserGameOverridesDataStore(file, scope))

        assertTrue(read(repository).isEmpty())

        runBlocking { repository.add(packageA) }
        assertEquals(UserGameOverrides(added = true), read(repository).getValue(packageA))
    }

    @Test
    fun `invalid stored package strings are ignored`() {
        val store = newStore()
        val repository = newRepository(store)

        runBlocking {
            store.edit { preferences ->
                preferences[UserGameOverrideKeys.added] =
                    setOf(packageA.value, "not-a-package", "com..broken")
            }
        }

        assertEquals(setOf(packageA), read(repository).keys)
    }

    @Test
    fun `a package stored in both sets reports both flags and resolves to hidden`() {
        val store = newStore()
        val repository = newRepository(store)

        runBlocking {
            store.edit { preferences ->
                preferences[UserGameOverrideKeys.added] = setOf(packageA.value)
                preferences[UserGameOverrideKeys.hidden] = setOf(packageA.value)
            }
        }

        val flags = read(repository).getValue(packageA)
        assertTrue(flags.added)
        assertTrue(flags.hidden)
        assertEquals(UserOverrideState.HIDDEN, flags.effective)
    }

    @Test
    fun `a stored user added package is classified as a game`() {
        val repository = newRepository()
        runBlocking { repository.add(packageA) }

        val flags = read(repository).getValue(packageA)

        assertEquals(
            GameClassification.Game(GameClassificationSource.USER_ADDED),
            GameClassifier.classify(packageA, GameCategory.UNDEFINED, overrides = flags),
        )
    }

    @Test
    fun `a stored hidden package is excluded even with an allowlist`() {
        val repository = newRepository()
        runBlocking { repository.hide(packageA) }

        val flags = read(repository).getValue(packageA)
        val allowlist = GameAllowlist.of(packageA.value)

        assertEquals(
            GameClassification.NotAGame,
            GameClassifier.classify(
                packageName = packageA,
                category = GameCategory.GAME,
                overrides = flags,
                allowlist = allowlist,
            ),
        )
    }

    @Test
    fun `removing an override restores automatic classification`() {
        val repository = newRepository()

        runBlocking {
            repository.hide(packageA)
            repository.remove(packageA)
        }

        val flags = read(repository)[packageA] ?: UserGameOverrides()

        assertEquals(
            GameClassification.Game(GameClassificationSource.ANDROID_CATEGORY),
            GameClassifier.classify(packageA, GameCategory.GAME, overrides = flags),
        )
    }

    /** In-memory DataStore that fails on purpose, to prove errors are not swallowed. */
    private class FailingDataStore(
        private val readFails: Boolean,
        private val writeFails: Boolean,
    ) : DataStore<Preferences> {

        private var current: Preferences = emptyPreferences()

        override val data = if (readFails) {
            flow<Preferences> { throw IOException("simulated read failure") }
        } else {
            flow { emit(current) }
        }

        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences,
        ): Preferences {
            if (writeFails) throw IOException("simulated write failure")
            val updated = transform(current)
            current = updated
            return updated
        }
    }
}
