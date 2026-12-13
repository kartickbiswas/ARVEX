package com.arvex.gaming.core.data.platform

import com.arvex.gaming.core.domain.AvailablePlatform
import com.arvex.gaming.core.domain.PlatformId
import com.arvex.gaming.core.domain.PlatformIntegration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Visibility is decided only by registration plus Portal configuration. Android is always
 * visible; every other platform appears only after a successful configuration.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DefaultGamePlatformRegistryTest {

    private val dispatcher = StandardTestDispatcher()

    @Test
    fun `android is visible and an unconfigured platform is not`() = runTest(dispatcher) {
        val registry = DefaultGamePlatformRegistry()
        val latest = observe(registry)
        registry.register(FakeIntegration(PlatformId.Android, isAlwaysVisible = true))
        registry.register(FakeIntegration(PlatformId.Steam))
        advanceUntilIdle()

        assertEquals(
            listOf(PlatformId.Android),
            latest.value.map { it.platform.id },
        )
    }

    @Test
    fun `a configured platform becomes visible with its real count`() = runTest(dispatcher) {
        val registry = DefaultGamePlatformRegistry()
        val latest = observe(registry)
        val steam = FakeIntegration(PlatformId.Steam, count = 5)
        registry.register(FakeIntegration(PlatformId.Android, isAlwaysVisible = true))
        registry.register(steam)
        advanceUntilIdle()
        assertEquals(listOf(PlatformId.Android), latest.value.map { it.platform.id })

        steam.configure()
        advanceUntilIdle()

        assertEquals(
            listOf(PlatformId.Android, PlatformId.Steam),
            latest.value.map { it.platform.id },
        )
        assertEquals(5, latest.value.last().gameCount)
    }

    @Test
    fun `unconfiguring and unregistering remove a platform`() = runTest(dispatcher) {
        val registry = DefaultGamePlatformRegistry()
        val latest = observe(registry)
        val steam = FakeIntegration(PlatformId.Steam, count = 5)
        registry.register(FakeIntegration(PlatformId.Android, isAlwaysVisible = true))
        registry.register(steam)
        steam.configure()
        advanceUntilIdle()
        assertEquals(2, latest.value.size)

        steam.unconfigure()
        advanceUntilIdle()
        assertEquals(listOf(PlatformId.Android), latest.value.map { it.platform.id })

        steam.configure()
        advanceUntilIdle()
        assertEquals(2, latest.value.size)

        registry.unregister(PlatformId.Steam)
        advanceUntilIdle()
        assertEquals(listOf(PlatformId.Android), latest.value.map { it.platform.id })
    }

    @Test
    fun `always visible platforms stay visible without configuration`() = runTest(dispatcher) {
        val registry = DefaultGamePlatformRegistry()
        val latest = observe(registry)
        registry.register(FakeIntegration(PlatformId.Android, isAlwaysVisible = true))
        advanceUntilIdle()

        assertEquals(listOf(PlatformId.Android), latest.value.map { it.platform.id })
    }

    @Test
    fun `count changes propagate without re-registration`() = runTest(dispatcher) {
        val registry = DefaultGamePlatformRegistry()
        val latest = observe(registry)
        val steam = FakeIntegration(PlatformId.Steam, configured = true, count = 5)
        registry.register(steam)
        advanceUntilIdle()
        assertEquals(5, latest.value.single().gameCount)

        steam.countFlow.value = 7
        advanceUntilIdle()

        assertEquals(7, latest.value.single().gameCount)
    }

    private fun TestScope.observe(
        registry: DefaultGamePlatformRegistry,
    ): MutableStateFlow<List<AvailablePlatform>> {
        val latest = MutableStateFlow<List<AvailablePlatform>>(emptyList())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            registry.availablePlatforms.collect { latest.value = it }
        }
        return latest
    }

    private class FakeIntegration(
        override val id: PlatformId,
        override val isAlwaysVisible: Boolean = false,
        configured: Boolean = false,
        count: Int? = null,
    ) : PlatformIntegration {
        private val configuredFlow = MutableStateFlow(configured)
        val countFlow = MutableStateFlow(count)

        override val isConfigured: Flow<Boolean> = configuredFlow
        override val gameCount: Flow<Int?> = countFlow

        override fun configure() {
            configuredFlow.value = true
        }

        override fun unconfigure() {
            configuredFlow.value = false
        }
    }
}
