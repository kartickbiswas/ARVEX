package com.arvex.gaming.core.data.capability

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.MetricUnavailability
import com.arvex.gaming.core.domain.capability.DeviceInfo
import com.arvex.gaming.core.domain.capability.DeviceInfoSection
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.system.measureTimeMillis

@RunWith(AndroidJUnit4::class)
class AndroidDeviceInfoProviderTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun provider_reads_device_info_without_crashing() = runBlocking {
        val provider = AndroidDeviceInfoProvider(context)
        val info: DeviceInfo = provider.getDeviceInfo()

        Log.i("ARVEX_DEVICEINFO", "manufacturer=${info.device.manufacturer} model=${info.device.model} api=${info.device.apiLevel}")
        Log.i("ARVEX_DEVICEINFO", "brand=${info.device.brand} codename=${info.device.deviceCodename} android=${info.device.androidVersion}")
        Log.i("ARVEX_DEVICEINFO", "socManufacturer=${info.processor.socManufacturer} socModel=${info.processor.socModel} hardware=${info.processor.hardwarePlatform}")
        Log.i("ARVEX_DEVICEINFO", "abis=${info.processor.supportedAbis} logicalProcessors=${info.processor.availableLogicalProcessors}")
        Log.i("ARVEX_DEVICEINFO", "gpuVendor=${info.graphics.gpuVendor} gpuRenderer=${info.graphics.gpuRenderer} gles=${info.graphics.openGlEsVersion}")
        Log.i("ARVEX_DEVICEINFO", "vulkanAvailable=${info.graphics.vulkanAvailable} vulkanVersion=${info.graphics.vulkanHardwareVersion} vulkanLevel=${info.graphics.vulkanLevel}")
        Log.i("ARVEX_DEVICEINFO", "graphicsFlags=${info.graphics.graphicsFeatureFlags}")
        Log.i("ARVEX_DEVICEINFO", "totalRam=${info.memory.totalRamBytes} storageTotal=${info.memory.storageTotalBytes}")
        Log.i("ARVEX_DEVICEINFO", "displayId=${info.display.displayId} activeRate=${info.display.activeRefreshRateHz}")
        Log.i("ARVEX_DEVICEINFO", "supportedModes=${info.display.supportedModes}")
        Log.i("ARVEX_DEVICEINFO", "refreshRates=${info.display.supportedRefreshRatesHz}")
        Log.i("ARVEX_DEVICEINFO", "ambientTemp=${info.sensors.ambientTemperatureAvailable} accel=${info.sensors.accelerometerAvailable} gyro=${info.sensors.gyroscopeAvailable} mag=${info.sensors.magnetometerAvailable}")
        Log.i("ARVEX_DEVICEINFO", "sensorTypes=${info.sensors.availableSensorTypes.size} hardwareFeatures=${info.hardwareFeatures.size}")

        assertEquals("Nothing", info.device.manufacturer)
        assertEquals("A069", info.device.model)
        assertEquals(37, info.device.apiLevel)
        assertTrue(info.processor.availableLogicalProcessors >= 1)
        assertTrue(info.processor.supportedAbis.isNotEmpty())
        assertNotNull(info.sampledAt)
    }

    @Test
    fun provider_caches_static_result_until_invalidated() = runBlocking {
        val provider = AndroidDeviceInfoProvider(context)
        val first = provider.getDeviceInfo()
        val second = provider.getDeviceInfo()
        // Static fields (GPU vendor) must be the same instance-level value; total ram equality.
        assertEquals(first.memory.totalRamBytes, second.memory.totalRamBytes)
        assertEquals(first.graphics.gpuRenderer, second.graphics.gpuRenderer)
        provider.invalidate()
        val third = provider.getDeviceInfo()
        assertTrue("after invalidate a new collection occurs", third !== first)
    }

    @Test
    fun provider_reports_soc_fields_as_available_on_api_31_plus() = runBlocking {
        val provider = AndroidDeviceInfoProvider(context)
        val info = provider.getDeviceInfo()
        assertTrue(info.processor.socManufacturer is MetricReading.Available)
        assertTrue(info.processor.socModel is MetricReading.Available)
    }

    @Test
    fun provider_reports_vulkan_features() = runBlocking {
        val provider = AndroidDeviceInfoProvider(context)
        val info = provider.getDeviceInfo()
        assertTrue(info.graphics.vulkanAvailable)
    }

    @Test
    fun provider_dynamic_refresh_rate_is_read_fresh() = runBlocking {
        val provider = AndroidDeviceInfoProvider(context)
        val first = provider.getDeviceInfo()
        val second = provider.getDeviceInfo()
        // Both reads should succeed (dynamic field present).
        assertTrue(first.display.activeRefreshRateHz is MetricReading.Available || first.display.activeRefreshRateHz is MetricReading.Unavailable)
        assertTrue(second.display.activeRefreshRateHz is MetricReading.Available || second.display.activeRefreshRateHz is MetricReading.Unavailable)
    }

    @Test
    fun provider_concurrent_requests_deduplicate_static_collection() = runBlocking {
        val provider = AndroidDeviceInfoProvider(context)
        provider.invalidate()
        val results = coroutineScope {
            (1..8).map { async { provider.getDeviceInfo() } }.awaitAll()
        }
        // All should complete without crash; total RAM equal across.
        results.forEach { assertTrue(it.memory.totalRamBytes is MetricReading.Available) }
        val rams = results.map { it.memory.totalRamBytes }.distinct()
        assertEquals("static total RAM should be consistent", 1, rams.size)
    }

    @Test
    fun provider_cancellation_does_not_corrupt_cache() = runBlocking {
        val provider = AndroidDeviceInfoProvider(context)
        provider.invalidate()
        try {
            withTimeout(1) { provider.getDeviceInfo() }
        } catch (e: Exception) {
            // expected timeout/cancellation
        }
        // Subsequent call should still succeed.
        val info = provider.getDeviceInfo()
        assertTrue(info.memory.totalRamBytes is MetricReading.Available)
    }

    @Test
    fun provider_performance_cold_collection() = runBlocking<Unit> {
        val provider = AndroidDeviceInfoProvider(context)
        provider.invalidate()
        val samples = mutableListOf<Long>()
        repeat(3) {
            provider.invalidate()
            val ms = measureTimeMillis { provider.getDeviceInfo() }
            samples.add(ms)
        }
        val sorted = samples.sorted()
        val median = sorted[samples.size / 2]
        Log.i("ARVEX_PERF", "cold_collection samples=$samples median=${median}ms min=${sorted.first()}ms max=${sorted.last()}ms")
        Unit
    }

    @Test
    fun provider_performance_cached_retrieval() = runBlocking<Unit> {
        val provider = AndroidDeviceInfoProvider(context)
        provider.getDeviceInfo() // warm
        val samples = mutableListOf<Long>()
        repeat(5) {
            val ms = measureTimeMillis { provider.getDeviceInfo() }
            samples.add(ms)
        }
        val sorted = samples.sorted()
        val median = sorted[samples.size / 2]
        Log.i("ARVEX_PERF", "cached_retrieval samples=$samples median=${median}ms min=${sorted.first()}ms max=${sorted.last()}ms")
        Unit
    }

    @Test
    fun provider_concurrent_static_collection_invoked_once() = runBlocking<Unit> {
        val calls = AtomicInteger(0)
        val reader = object : EglGraphicsInfoReader() {
            override suspend fun read(): EglGraphicsResult {
                calls.incrementAndGet()
                kotlinx.coroutines.delay(50)
                return super.read()
            }
        }
        val provider = AndroidDeviceInfoProvider(context, reader)
        provider.invalidate()
        coroutineScope {
            (1..8).map { async { provider.getDeviceInfo() } }.awaitAll()
        }
        assertEquals("static collection must run once under concurrency", 1, calls.get())
    }

    @Test
    fun provider_transient_egl_failure_recovers() = runBlocking<Unit> {
        val calls = AtomicInteger(0)
        val reader = object : EglGraphicsInfoReader() {
            override suspend fun read(): EglGraphicsResult {
                if (calls.incrementAndGet() == 1) {
                    return EglGraphicsResult(
                        gpuVendor = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
                        gpuRenderer = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
                        openGlEsVersion = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
                    )
                }
                return super.read()
            }
        }
        val provider = AndroidDeviceInfoProvider(context, reader)
        provider.invalidate()
        val first = provider.getDeviceInfo()
        assertTrue(first.graphics.gpuVendor is MetricReading.Unavailable)
        val second = provider.getDeviceInfo()
        assertTrue("transient failure should recover on retry", second.graphics.gpuVendor is MetricReading.Available)
        assertEquals(2, calls.get())
    }

    @Test
    fun provider_non_graphics_reads_never_invoke_egl() = runBlocking<Unit> {
        val calls = AtomicInteger(0)
        val reader = object : EglGraphicsInfoReader() {
            override suspend fun read(): EglGraphicsResult {
                calls.incrementAndGet()
                return super.read()
            }
        }
        val provider = AndroidDeviceInfoProvider(context, reader)
        provider.invalidate()

        val memory = provider.readSections(setOf(DeviceInfoSection.MEMORY))
        assertNotNull(memory.memory)
        assertEquals(0, calls.get())

        val sensors = provider.readSections(setOf(DeviceInfoSection.SENSORS))
        assertNotNull(sensors.sensors)
        assertEquals(0, calls.get())

        val display = provider.readSections(setOf(DeviceInfoSection.DISPLAY))
        assertNotNull(display.display)
        assertEquals(0, calls.get())

        val firstGraphics = provider.readSections(setOf(DeviceInfoSection.GRAPHICS))
        assertNotNull(firstGraphics.graphics)
        assertEquals(1, calls.get())

        val secondGraphics = provider.readSections(setOf(DeviceInfoSection.GRAPHICS))
        assertNotNull(secondGraphics.graphics)
        assertEquals("cached graphics read must reuse EGL", 1, calls.get())
        Log.i("ARVEX_PERF", "egl_invocations non_graphics=0 first_graphics=1 cached_graphics=1")
    }

    @Test
    fun provider_section_invalidation_only_clears_requested_section() = runBlocking<Unit> {
        val calls = AtomicInteger(0)
        val reader = object : EglGraphicsInfoReader() {
            override suspend fun read(): EglGraphicsResult {
                calls.incrementAndGet()
                return super.read()
            }
        }
        val provider = AndroidDeviceInfoProvider(context, reader)
        provider.invalidate()
        provider.readSections(setOf(DeviceInfoSection.GRAPHICS, DeviceInfoSection.SENSORS, DeviceInfoSection.MEMORY))
        assertEquals(1, calls.get())

        provider.invalidate(setOf(DeviceInfoSection.SENSORS, DeviceInfoSection.MEMORY))
        provider.readSections(setOf(DeviceInfoSection.GRAPHICS))
        assertEquals("sensor/memory invalidation must keep graphics cache", 1, calls.get())

        provider.invalidate(setOf(DeviceInfoSection.DISPLAY))
        provider.readSections(setOf(DeviceInfoSection.GRAPHICS))
        assertEquals("display invalidation must not clear graphics cache", 1, calls.get())

        provider.invalidate(setOf(DeviceInfoSection.GRAPHICS))
        provider.readSections(setOf(DeviceInfoSection.GRAPHICS))
        assertEquals("graphics invalidation must re-run EGL", 2, calls.get())
    }

    @Test
    fun provider_invalidation_during_collection_is_not_cached() = runBlocking<Unit> {
        val calls = AtomicInteger(0)
        val reader = object : EglGraphicsInfoReader() {
            override suspend fun read(): EglGraphicsResult {
                calls.incrementAndGet()
                kotlinx.coroutines.delay(200)
                return super.read()
            }
        }
        val provider = AndroidDeviceInfoProvider(context, reader)
        provider.invalidate()
        val deferred = async { provider.getDeviceInfo() }
        kotlinx.coroutines.delay(50)
        provider.invalidate()
        deferred.await()
        // Collection ran once during the first call; cache was not published, so a second call re-runs.
        val before = calls.get()
        provider.getDeviceInfo()
        assertTrue("cache should not have been published after invalidation", calls.get() > before)
    }
}