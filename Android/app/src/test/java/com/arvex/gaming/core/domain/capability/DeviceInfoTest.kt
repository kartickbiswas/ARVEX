package com.arvex.gaming.core.domain.capability

import com.arvex.gaming.core.domain.MetricReading
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceInfoTest {

    @Test
    fun displayMode_rejects_non_positive_dimensions() {
        assertThrows { DisplayMode(0, 10, 60f) }
        assertThrows { DisplayMode(10, 0, 60f) }
        assertThrows { DisplayMode(10, 10, 0f) }
    }

    @Test
    fun displayMode_accepts_valid_values() {
        val mode = DisplayMode(1920, 1080, 120f)
        assertEquals(1920, mode.widthPixels)
        assertEquals(1080, mode.heightPixels)
        assertEquals(120f, mode.refreshRateHz)
    }

    @Test
    fun deviceIdentity_requires_positive_api_level() {
        assertThrows {
            DeviceIdentity("M", "B", "Model", "codename", "14", 0)
        }
    }

    @Test
    fun processorInfo_requires_at_least_one_logical_processor() {
        assertThrows {
            ProcessorInfo(
                socManufacturer = MetricReading.Unavailable(com.arvex.gaming.core.domain.MetricUnavailability.NOT_SUPPORTED),
                socModel = MetricReading.Unavailable(com.arvex.gaming.core.domain.MetricUnavailability.NOT_SUPPORTED),
                hardwarePlatform = "qcom",
                supportedAbis = listOf("arm64-v8a"),
                availableLogicalProcessors = 0,
            )
        }
    }

    @Test
    fun capabilitySupport_has_four_variants() {
        val variants = setOf(
            CapabilitySupport.Available,
            CapabilitySupport.Unsupported,
            CapabilitySupport.Unknown,
            CapabilitySupport.PermissionRequired("android.permission.X"),
        )
        assertEquals(4, variants.size)
    }

    @Test
    fun deviceInfo_holds_independent_field_availability() {
        val info = DeviceInfo(
            device = DeviceIdentity("Nothing", "Nothing", "A069", "Frogger", "17", 37),
            processor = ProcessorInfo(
                socManufacturer = MetricReading.Available("QTI"),
                socModel = MetricReading.Available("SM7635"),
                hardwarePlatform = "qcom",
                supportedAbis = listOf("arm64-v8a"),
                availableLogicalProcessors = 8,
            ),
            graphics = GraphicsInfo(
                gpuVendor = MetricReading.Unavailable(com.arvex.gaming.core.domain.MetricUnavailability.READ_FAILED),
                gpuRenderer = MetricReading.Unavailable(com.arvex.gaming.core.domain.MetricUnavailability.READ_FAILED),
                openGlEsVersion = MetricReading.Unavailable(com.arvex.gaming.core.domain.MetricUnavailability.READ_FAILED),
                vulkanAvailable = true,
                vulkanHardwareVersion = MetricReading.Unavailable(com.arvex.gaming.core.domain.MetricUnavailability.NOT_SUPPORTED),
                vulkanLevel = MetricReading.Unavailable(com.arvex.gaming.core.domain.MetricUnavailability.NOT_SUPPORTED),
                graphicsFeatureFlags = emptySet(),
            ),
            memory = DeviceMemoryInfo(
                totalRamBytes = MetricReading.Available(12L * 1024 * 1024 * 1024),
                storageTotalBytes = MetricReading.Available(256L * 1024 * 1024 * 1024),
            ),
            display = DeviceDisplayInfo(
                displayId = MetricReading.Available(0L),
                supportedModes = MetricReading.Available(emptyList()),
                supportedRefreshRatesHz = MetricReading.Available(emptyList()),
                activeRefreshRateHz = MetricReading.Unavailable(com.arvex.gaming.core.domain.MetricUnavailability.READ_FAILED),
            ),
            sensors = DeviceSensorInfo(
                availableSensorTypes = emptySet(),
                ambientTemperatureAvailable = false,
                accelerometerAvailable = true,
                gyroscopeAvailable = true,
                magnetometerAvailable = true,
            ),
            hardwareFeatures = emptySet(),
            sampledAt = Instant.now(),
        )
        assertTrue(info.graphics.gpuVendor is MetricReading.Unavailable)
        assertTrue(info.memory.totalRamBytes is MetricReading.Available)
    }

    private fun assertThrows(block: () -> Unit) {
        try {
            block()
            throw AssertionError("Expected an exception")
        } catch (e: IllegalArgumentException) {
            // expected
        }
    }
}