package com.arvex.gaming.core.data.onboarding

import com.arvex.gaming.core.domain.OnboardingCompletion
import com.arvex.gaming.core.domain.shouldCompleteOnboardingImmediately
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreOnboardingRepositoryTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val scopes = mutableListOf<CoroutineScope>()

    @After
    fun tearDown() {
        scopes.forEach { it.cancel() }
    }

    private fun newRepository(fileName: String = "onboarding.preferences_pb", storeScope: CoroutineScope? = null): DataStoreOnboardingRepository {
        val scope = storeScope ?: CoroutineScope(Dispatchers.IO + SupervisorJob()).also { scopes += it }
        return DataStoreOnboardingRepository(createOnboardingDataStore(File(temporaryFolder.root, fileName), scope))
    }

    @Test
    fun `a fresh install is not completed`() {
        val repository = newRepository()
        val completion = runBlocking { repository.observeCompletion().first() }
        assertFalse(completion.completed)
        assertEquals(null, completion.completedAtEpochMillis)
    }

    @Test
    fun `markCompleted writes the flag and the time`() {
        val repository = newRepository()
        runBlocking {
            repository.markCompleted(1_700_000_000_000L)
            val completion = repository.observeCompletion().first()
            assertTrue(completion.completed)
            assertEquals(1_700_000_000_000L, completion.completedAtEpochMillis)
        }
    }

    @Test
    fun `completion survives datastore recreation`() {
        val fileName = "recreation.preferences_pb"
        val firstJob = Job()
        val firstScope = CoroutineScope(Dispatchers.IO + firstJob)
        val first = newRepository(fileName, firstScope)
        runBlocking { first.markCompleted(42L) }
        firstJob.complete()
        runBlocking { firstJob.join() }
        scopes.remove(firstScope)

        val second = newRepository(fileName)
        val completion = runBlocking { second.observeCompletion().first() }
        assertTrue(completion.completed)
        assertEquals(42L, completion.completedAtEpochMillis)
    }

    @Test
    fun `upgraders with existing local data complete immediately, fresh installs do not`() {
        val fresh = OnboardingCompletion(completed = false, completedAtEpochMillis = null)
        val done = OnboardingCompletion(completed = true, completedAtEpochMillis = 1L)

        assertTrue(shouldCompleteOnboardingImmediately(fresh, hasExistingLocalData = true))
        assertFalse(shouldCompleteOnboardingImmediately(fresh, hasExistingLocalData = false))
        assertFalse(shouldCompleteOnboardingImmediately(done, hasExistingLocalData = true))
        assertFalse(shouldCompleteOnboardingImmediately(done, hasExistingLocalData = false))
    }
}
