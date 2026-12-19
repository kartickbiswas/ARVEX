package com.arvex.gaming.core.data.capability

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.arvex.gaming.app.AppContainer
import com.arvex.gaming.core.domain.capability.CapabilityDetection
import com.arvex.gaming.core.domain.capability.CapabilityDetector
import com.arvex.gaming.core.domain.capability.CapabilityId
import com.arvex.gaming.core.domain.capability.CapabilityReason
import com.arvex.gaming.core.domain.capability.CapabilitySupport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
class CapabilityRegistryAndroidTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun realDetector(): CapabilityDetector = AndroidCapabilityDetector(
        deviceInfo = AndroidDeviceInfoProvider(context),
        probe = AndroidStandardCapabilityProbe(context),
    )

    private class CountingDetector(
        private val delegate: CapabilityDetector,
        private val delayMillis: Long = 0L,
    ) : CapabilityDetector {
        val detectCalls = AtomicInteger(0)

        override suspend fun detect(
            ids: Set<CapabilityId>,
        ): Map<CapabilityId, CapabilityDetection> {
            detectCalls.incrementAndGet()
            if (delayMillis > 0L) kotlinx.coroutines.delay(delayMillis)
            return delegate.detect(ids)
        }

        override fun invalidate(ids: Set<CapabilityId>) = delegate.invalidate(ids)
    }

    @Test
    fun registry_reports_actual_capability_states_on_device() = runBlocking {
        val registry = DefaultCapabilityRegistry(realDetector(), this)
        val all = registry.detect(CapabilityId.entries.toSet())

        for (id in CapabilityId.entries) {
            val status = all.getValue(id)
            Log.i(
                "ARVEX_CAPABILITY",
                "${id.name} support=${status.support} reason=${status.reason} source=${status.evidence?.source}",
            )
        }

        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.SOC_IDENTIFICATION).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.GPU_VENDOR_AND_RENDERER).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.OPENGL_ES_INFORMATION).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.VULKAN_AVAILABILITY).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.VULKAN_VERSION_AND_LEVEL).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.SYSTEM_MEMORY).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.APP_VOLUME_STORAGE).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.BATTERY_INFORMATION).support)
        // Battery temperature and thermal status may be currently unavailable; they must not be
        // reported as permanently unsupported from a missing current reading.
        assertTrue(
            all.getValue(CapabilityId.BATTERY_TEMPERATURE_READING).support !is CapabilitySupport.Unsupported,
        )
        assertTrue(
            all.getValue(CapabilityId.THERMAL_STATUS_API).support !is CapabilitySupport.Unsupported,
        )
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.LOGICAL_PROCESSORS).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.PROCESSOR_ARCHITECTURE).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.DEVICE_IDENTITY).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.HARDWARE_FEATURE_ENUMERATION).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.SENSOR_ENUMERATION).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.DISPLAY_MODE_ENUMERATION).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.SUPPORTED_DISPLAY_RESOLUTIONS).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.SUPPORTED_REFRESH_RATES).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.ACTIVE_DISPLAY_MODE_INFORMATION).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.ACCELEROMETER).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.GYROSCOPE).support)
        assertEquals(CapabilitySupport.Available, all.getValue(CapabilityId.MAGNETOMETER).support)

        val ambient = all.getValue(CapabilityId.AMBIENT_TEMPERATURE_SENSOR)
        assertEquals(CapabilitySupport.Unsupported, ambient.support)
        assertEquals(CapabilityReason.NotSupportedByDevice, ambient.reason)

        // Every Unsupported state must carry a defensible reason.
        for (status in all.values) {
            if (status.support is CapabilitySupport.Unsupported) {
                assertNotEquals(CapabilityReason.NotYetChecked, status.reason)
                assertNotEquals(CapabilityReason.DetectionFailed, status.reason)
                assertNotEquals(CapabilityReason.InsufficientEvidence, status.reason)
            }
            assertTrue(status.evidence != null)
        }
    }

    @Test
    fun registry_construction_is_lazy_and_initial_snapshot_is_unknown() = runBlocking {
        val counting = CountingDetector(realDetector())
        val registry = DefaultCapabilityRegistry(counting, this)
        val snapshot = registry.snapshot.value
        for (id in CapabilityId.entries) {
            assertEquals(CapabilitySupport.Unknown, snapshot.status(id).support)
            assertEquals(CapabilityReason.NotYetChecked, snapshot.status(id).reason)
        }
        assertEquals(0, counting.detectCalls.get())
    }

    @Test
    fun repeated_requests_reuse_static_evidence_and_refresh_dynamic_capability() = runBlocking {
        val counting = CountingDetector(realDetector())
        val registry = DefaultCapabilityRegistry(counting, this)

        registry.detect(CapabilityId.SYSTEM_MEMORY)
        registry.detect(CapabilityId.SYSTEM_MEMORY)
        assertEquals(1, counting.detectCalls.get())

        registry.detect(CapabilityId.ACTIVE_DISPLAY_MODE_INFORMATION)
        registry.detect(CapabilityId.ACTIVE_DISPLAY_MODE_INFORMATION)
        assertEquals(3, counting.detectCalls.get())

        registry.detect(CapabilityId.LOGICAL_PROCESSORS)
        registry.detect(CapabilityId.LOGICAL_PROCESSORS)
        assertEquals(5, counting.detectCalls.get())
    }

    @Test
    fun targeted_refresh_and_invalidation_work_on_device() = runBlocking {
        val counting = CountingDetector(realDetector())
        val registry = DefaultCapabilityRegistry(counting, this)

        val both = registry.detect(
            setOf(CapabilityId.SYSTEM_MEMORY, CapabilityId.APP_VOLUME_STORAGE),
        )
        assertEquals(1, counting.detectCalls.get())
        assertEquals(CapabilitySupport.Available, both.getValue(CapabilityId.SYSTEM_MEMORY).support)
        assertEquals(CapabilitySupport.Available, both.getValue(CapabilityId.APP_VOLUME_STORAGE).support)

        val otherBefore = registry.status(CapabilityId.APP_VOLUME_STORAGE)
        val refreshed = registry.refresh(setOf(CapabilityId.SYSTEM_MEMORY))
        assertEquals(2, counting.detectCalls.get())
        assertEquals(CapabilitySupport.Available, refreshed.getValue(CapabilityId.SYSTEM_MEMORY).support)
        assertEquals(otherBefore, registry.status(CapabilityId.APP_VOLUME_STORAGE))

        registry.invalidate(setOf(CapabilityId.APP_VOLUME_STORAGE))
        assertEquals(
            CapabilityReason.NotYetChecked,
            registry.status(CapabilityId.APP_VOLUME_STORAGE).reason,
        )
        assertEquals(
            CapabilitySupport.Available,
            registry.status(CapabilityId.SYSTEM_MEMORY).support,
        )
        registry.detect(CapabilityId.APP_VOLUME_STORAGE)
        assertEquals(3, counting.detectCalls.get())
    }

    @Test
    fun concurrent_requests_do_not_duplicate_expensive_detection() = runBlocking {
        val counting = CountingDetector(realDetector(), delayMillis = 50L)
        val registry = DefaultCapabilityRegistry(counting, this)
        val results = coroutineScope {
            (1..8).map {
                async { registry.detect(CapabilityId.GPU_VENDOR_AND_RENDERER) }
            }.awaitAll()
        }
        assertEquals(1, counting.detectCalls.get())
        for (status in results) {
            assertEquals(CapabilitySupport.Available, status.support)
        }
    }

    private fun logPerf(name: String, samplesNanos: List<Long>) {
        val sorted = samplesNanos.sorted()
        val median = sorted[sorted.size / 2]
        Log.i(
            "ARVEX_PERF",
            "$name samplesNanos=$sorted medianNs=$median minNs=${sorted.first()} maxNs=${sorted.last()}",
        )
    }

    private inline fun nanos(block: () -> Unit): Long {
        val start = System.nanoTime()
        block()
        return System.nanoTime() - start
    }

    @Test
    fun registry_performance_measurements() = runBlocking {
        val scope = this

        val creationSamples = (1..5).map {
            nanos { DefaultCapabilityRegistry(realDetector(), scope) }
        }
        logPerf("registry_creation", creationSamples)

        val firstNonGraphicsSamples = (1..3).map {
            val cold = DefaultCapabilityRegistry(realDetector(), scope)
            nanos { cold.detect(CapabilityId.SYSTEM_MEMORY) }
        }
        logPerf("first_non_graphics_detection", firstNonGraphicsSamples)

        val firstGraphicsSamples = (1..3).map {
            val cold = DefaultCapabilityRegistry(realDetector(), scope)
            nanos { cold.detect(CapabilityId.GPU_VENDOR_AND_RENDERER) }
        }
        logPerf("first_graphics_detection", firstGraphicsSamples)

        val registry = DefaultCapabilityRegistry(realDetector(), scope)
        registry.detect(CapabilityId.SYSTEM_MEMORY)
        val cachedSamples = (1..5).map {
            nanos { registry.detect(CapabilityId.SYSTEM_MEMORY) }
        }
        logPerf("cached_lookup", cachedSamples)

        val groupedIds = setOf(
            CapabilityId.DISPLAY_MODE_ENUMERATION,
            CapabilityId.SUPPORTED_DISPLAY_RESOLUTIONS,
            CapabilityId.SUPPORTED_REFRESH_RATES,
            CapabilityId.ACTIVE_DISPLAY_MODE_INFORMATION,
        )
        val groupedSamples = (1..3).map {
            val cold = DefaultCapabilityRegistry(realDetector(), scope)
            nanos { cold.detect(groupedIds) }
        }
        logPerf("grouped_detection", groupedSamples)

        val refreshSamples = (1..3).map {
            nanos { registry.refresh(setOf(CapabilityId.SYSTEM_MEMORY)) }
        }
        logPerf("targeted_refresh", refreshSamples)

        val concurrentSamples = (1..3).map {
            val counting = CountingDetector(realDetector())
            val concurrentRegistry = DefaultCapabilityRegistry(counting, scope)
            val elapsed = nanos {
                coroutineScope {
                    (1..8).map {
                        async(Dispatchers.Default) {
                            concurrentRegistry.detect(CapabilityId.GYROSCOPE)
                        }
                    }.awaitAll()
                }
            }
            assertEquals(1, counting.detectCalls.get())
            elapsed
        }
        logPerf("concurrent_requests", concurrentSamples)
    }

    @Test
    fun app_container_exposes_initial_registry_without_detection() = runBlocking {
        val container = AppContainer(context)
        val snapshot = container.capabilityRegistry.snapshot.value
        for (id in CapabilityId.entries) {
            assertEquals(CapabilitySupport.Unknown, snapshot.status(id).support)
            assertEquals(CapabilityReason.NotYetChecked, snapshot.status(id).reason)
        }
    }
}
