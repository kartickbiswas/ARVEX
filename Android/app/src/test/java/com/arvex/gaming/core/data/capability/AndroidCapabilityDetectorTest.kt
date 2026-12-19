package com.arvex.gaming.core.data.capability

import com.arvex.gaming.core.domain.BatteryReading
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.MetricUnavailability
import com.arvex.gaming.core.domain.ThermalStatus
import com.arvex.gaming.core.domain.capability.CapabilityDetection
import com.arvex.gaming.core.domain.capability.CapabilityId
import com.arvex.gaming.core.domain.capability.CapabilityReason
import com.arvex.gaming.core.domain.capability.CapabilitySupport
import com.arvex.gaming.core.domain.capability.DeviceDisplayInfo
import com.arvex.gaming.core.domain.capability.DeviceIdentity
import com.arvex.gaming.core.domain.capability.DeviceInfo
import com.arvex.gaming.core.domain.capability.DeviceInfoProvider
import com.arvex.gaming.core.domain.capability.DeviceInfoRead
import com.arvex.gaming.core.domain.capability.DeviceInfoSection
import com.arvex.gaming.core.domain.capability.DeviceMemoryInfo
import com.arvex.gaming.core.domain.capability.DeviceSensorInfo
import com.arvex.gaming.core.domain.capability.DisplayMode
import com.arvex.gaming.core.domain.capability.GraphicsInfo
import com.arvex.gaming.core.domain.capability.ProcessorInfo
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class AndroidCapabilityDetectorTest {

    private class FakeDeviceInfoProvider(var info: DeviceInfo) : DeviceInfoProvider {
        var invocations = 0
        val requestedSections = mutableListOf<Set<DeviceInfoSection>>()
        val invalidatedSections = mutableListOf<Set<DeviceInfoSection>>()
        var failure: RuntimeException? = null

        override suspend fun getDeviceInfo(): DeviceInfo {
            invocations += 1
            failure?.let { throw it }
            return info
        }

        override suspend fun readSections(sections: Set<DeviceInfoSection>): DeviceInfoRead {
            invocations += 1
            requestedSections += sections
            failure?.let { throw it }
            return DeviceInfoRead(
                identity = info.device.takeIf { DeviceInfoSection.IDENTITY in sections },
                processor = info.processor.takeIf { DeviceInfoSection.PROCESSOR in sections },
                graphics = info.graphics.takeIf { DeviceInfoSection.GRAPHICS in sections },
                memory = info.memory.takeIf { DeviceInfoSection.MEMORY in sections },
                display = info.display.takeIf { DeviceInfoSection.DISPLAY in sections },
                sensors = info.sensors.takeIf { DeviceInfoSection.SENSORS in sections },
                hardwareFeatures = info.hardwareFeatures.takeIf {
                    DeviceInfoSection.HARDWARE_FEATURES in sections
                },
                sampledAt = info.sampledAt,
            )
        }

        override fun invalidate() {
            invalidatedSections += DeviceInfoSection.entries.toSet()
        }

        override fun invalidate(sections: Set<DeviceInfoSection>) {
            if (sections.isNotEmpty()) invalidatedSections += sections
        }
    }

    private class FakeProbe(
        var battery: MetricReading<BatteryReading> =
            MetricReading.Available(BatteryReading(50, false, 30f)),
        var thermal: MetricReading<ThermalStatus> =
            MetricReading.Available(ThermalStatus.NONE),
        var input: List<String>? = listOf("touchscreen"),
    ) : StandardCapabilityProbe {
        override suspend fun batteryInfo(): MetricReading<BatteryReading> = battery
        override suspend fun thermalStatus(): MetricReading<ThermalStatus> = thermal
        override suspend fun inputDeviceNames(): List<String>? = input
    }

    private fun deviceInfo(
        apiLevel: Int = 37,
        manufacturer: String = "Nothing",
        model: String = "A069",
        androidVersion: String = "17",
        socManufacturer: MetricReading<String> = MetricReading.Available("QTI"),
        socModel: MetricReading<String> = MetricReading.Available("SM7635"),
        abis: List<String> = listOf("arm64-v8a"),
        gpuVendor: MetricReading<String> = MetricReading.Available("Qualcomm"),
        gpuRenderer: MetricReading<String> = MetricReading.Available("Adreno (TM) 810"),
        gles: MetricReading<String> = MetricReading.Available("OpenGL ES 3.2"),
        vulkanAvailable: Boolean = true,
        vulkanHardwareVersion: MetricReading<Int> = MetricReading.Available(4206592),
        vulkanLevel: MetricReading<Int> = MetricReading.Available(1),
        totalRam: MetricReading<Long> = MetricReading.Available(8L * 1024 * 1024 * 1024),
        storageTotal: MetricReading<Long> = MetricReading.Available(256L * 1024 * 1024 * 1024),
        supportedModes: MetricReading<List<DisplayMode>> = MetricReading.Available(
            listOf(DisplayMode(1224, 2720, 120f), DisplayMode(1224, 2720, 60f)),
        ),
        refreshRates: MetricReading<List<Float>> = MetricReading.Available(listOf(60f, 120f)),
        activeRefreshRate: MetricReading<Float> = MetricReading.Available(60f),
        sensorTypes: Set<Int> = setOf(1, 2, 4, 13),
        accelerometer: Boolean = true,
        gyroscope: Boolean = true,
        magnetometer: Boolean = true,
        ambientTemperature: Boolean = true,
        hardwareFeatures: Set<String> = setOf("android.hardware.vulkan.level"),
    ): DeviceInfo = DeviceInfo(
        device = DeviceIdentity(manufacturer, "Nothing", model, "Frogger", androidVersion, apiLevel),
        processor = ProcessorInfo(socManufacturer, socModel, "qcom", abis, 8),
        graphics = GraphicsInfo(
            gpuVendor,
            gpuRenderer,
            gles,
            vulkanAvailable,
            vulkanHardwareVersion,
            vulkanLevel,
            emptySet(),
        ),
        memory = DeviceMemoryInfo(totalRam, storageTotal),
        display = DeviceDisplayInfo(
            MetricReading.Available(0L),
            supportedModes,
            refreshRates,
            activeRefreshRate,
        ),
        sensors = DeviceSensorInfo(
            sensorTypes,
            ambientTemperature,
            accelerometer,
            gyroscope,
            magnetometer,
        ),
        hardwareFeatures = hardwareFeatures,
        sampledAt = Instant.EPOCH,
    )

    private fun detector(
        info: DeviceInfo = deviceInfo(),
        probe: FakeProbe = FakeProbe(),
    ): Pair<AndroidCapabilityDetector, FakeDeviceInfoProvider> {
        val provider = FakeDeviceInfoProvider(info)
        return AndroidCapabilityDetector(provider, probe) to provider
    }

    private suspend fun AndroidCapabilityDetector.one(id: CapabilityId): CapabilityDetection =
        detect(setOf(id)).getValue(id)

    @Test
    fun api_30_reports_soc_unsupported_due_to_api_level() = runTest {
        val (detector, provider) = detector(
            deviceInfo(
                apiLevel = 30,
                socManufacturer = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
                socModel = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
            ),
        )
        val result = detector.one(CapabilityId.SOC_IDENTIFICATION)
        assertEquals(CapabilitySupport.Unsupported, result.support)
        assertEquals(CapabilityReason.ApiLevelTooLow(31), result.reason)
        assertEquals(1, provider.invocations)
    }

    @Test
    fun api_31_plus_reports_soc_supported() = runTest {
        val (detector, _) = detector(deviceInfo(apiLevel = 31))
        val result = detector.one(CapabilityId.SOC_IDENTIFICATION)
        assertEquals(CapabilitySupport.Available, result.support)
        assertEquals(CapabilityReason.SupportedByEvidence, result.reason)
    }

    @Test
    fun soc_with_mixed_available_and_missing_fields_is_insufficient() = runTest {
        val (detector, _) = detector(
            deviceInfo(
                apiLevel = 31,
                socManufacturer = MetricReading.Available("QTI"),
                socModel = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
            ),
        )
        val result = detector.one(CapabilityId.SOC_IDENTIFICATION)
        assertEquals(CapabilitySupport.Unknown, result.support)
        assertEquals(CapabilityReason.InsufficientEvidence, result.reason)
    }

    @Test
    fun partial_device_info_failures_are_isolated_per_field() = runTest {
        val (detector, provider) = detector(
            deviceInfo(
                totalRam = MetricReading.Available(4L * 1024 * 1024 * 1024),
                storageTotal = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
            ),
        )
        val result = detector.detect(
            setOf(CapabilityId.SYSTEM_MEMORY, CapabilityId.APP_VOLUME_STORAGE),
        )
        assertEquals(CapabilitySupport.Available, result.getValue(CapabilityId.SYSTEM_MEMORY).support)
        assertEquals(CapabilitySupport.Unknown, result.getValue(CapabilityId.APP_VOLUME_STORAGE).support)
        assertEquals(
            CapabilityReason.DetectionFailed,
            result.getValue(CapabilityId.APP_VOLUME_STORAGE).reason,
        )
        assertEquals(1, provider.invocations)
    }

    @Test
    fun missing_sensor_service_is_unknown_not_unsupported() = runTest {
        val (detector, _) = detector(
            deviceInfo(
                sensorTypes = emptySet(),
                accelerometer = false,
                gyroscope = false,
                magnetometer = false,
                ambientTemperature = false,
            ),
        )
        val result = detector.detect(
            setOf(
                CapabilityId.SENSOR_ENUMERATION,
                CapabilityId.ACCELEROMETER,
                CapabilityId.GYROSCOPE,
                CapabilityId.MAGNETOMETER,
                CapabilityId.AMBIENT_TEMPERATURE_SENSOR,
            ),
        )
        for (status in result.values) {
            assertEquals(CapabilitySupport.Unknown, status.support)
            assertEquals(CapabilityReason.SystemServiceUnavailable, status.reason)
        }
    }

    @Test
    fun unsupported_sensor_hardware_is_reported_unsupported() = runTest {
        val (detector, _) = detector(
            deviceInfo(
                sensorTypes = setOf(1, 2, 4),
                accelerometer = true,
                gyroscope = true,
                magnetometer = true,
                ambientTemperature = false,
            ),
        )
        val ambient = detector.one(CapabilityId.AMBIENT_TEMPERATURE_SENSOR)
        assertEquals(CapabilitySupport.Unsupported, ambient.support)
        assertEquals(CapabilityReason.NotSupportedByDevice, ambient.reason)
        val accelerometer = detector.one(CapabilityId.ACCELEROMETER)
        assertEquals(CapabilitySupport.Available, accelerometer.support)
    }

    @Test
    fun missing_display_information_is_unknown_system_service() = runTest {
        val (detector, _) = detector(
            deviceInfo(
                supportedModes = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
                refreshRates = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
                activeRefreshRate = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
            ),
        )
        val result = detector.detect(
            setOf(
                CapabilityId.DISPLAY_MODE_ENUMERATION,
                CapabilityId.SUPPORTED_DISPLAY_RESOLUTIONS,
                CapabilityId.SUPPORTED_REFRESH_RATES,
                CapabilityId.ACTIVE_DISPLAY_MODE_INFORMATION,
            ),
        )
        for (status in result.values) {
            assertEquals(CapabilitySupport.Unknown, status.support)
            assertEquals(CapabilityReason.SystemServiceUnavailable, status.reason)
        }
    }

    @Test
    fun display_modes_are_supported_and_read_device_info_once_for_group() = runTest {
        val (detector, provider) = detector()
        val ids = setOf(
            CapabilityId.DISPLAY_MODE_ENUMERATION,
            CapabilityId.SUPPORTED_DISPLAY_RESOLUTIONS,
            CapabilityId.SUPPORTED_REFRESH_RATES,
            CapabilityId.ACTIVE_DISPLAY_MODE_INFORMATION,
        )
        val result = detector.detect(ids)
        for (status in result.values) {
            assertEquals(CapabilitySupport.Available, status.support)
        }
        assertEquals(1, provider.invocations)
        assertEquals(listOf(setOf(DeviceInfoSection.DISPLAY)), provider.requestedSections)
    }

    @Test
    fun empty_display_lists_are_insufficient_evidence() = runTest {
        val (detector, _) = detector(
            deviceInfo(
                supportedModes = MetricReading.Available(emptyList()),
                refreshRates = MetricReading.Available(emptyList()),
            ),
        )
        val modes = detector.one(CapabilityId.DISPLAY_MODE_ENUMERATION)
        assertEquals(CapabilitySupport.Unknown, modes.support)
        assertEquals(CapabilityReason.InsufficientEvidence, modes.reason)
        val rates = detector.one(CapabilityId.SUPPORTED_REFRESH_RATES)
        assertEquals(CapabilitySupport.Unknown, rates.support)
        assertEquals(CapabilityReason.InsufficientEvidence, rates.reason)
    }

    @Test
    fun graphics_failure_is_unknown_and_retryable() = runTest {
        val (detector, _) = detector(
            deviceInfo(
                gpuVendor = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
                gpuRenderer = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
                gles = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
                vulkanAvailable = false,
                vulkanHardwareVersion = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
                vulkanLevel = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
            ),
        )
        val gpu = detector.one(CapabilityId.GPU_VENDOR_AND_RENDERER)
        assertEquals(CapabilitySupport.Unknown, gpu.support)
        assertEquals(CapabilityReason.DetectionFailed, gpu.reason)
        val gles = detector.one(CapabilityId.OPENGL_ES_INFORMATION)
        assertEquals(CapabilitySupport.Unknown, gles.support)
        assertEquals(CapabilityReason.DetectionFailed, gles.reason)
        val vulkan = detector.one(CapabilityId.VULKAN_AVAILABILITY)
        assertEquals(CapabilitySupport.Unsupported, vulkan.support)
        val vulkanVersion = detector.one(CapabilityId.VULKAN_VERSION_AND_LEVEL)
        assertEquals(CapabilitySupport.Unsupported, vulkanVersion.support)
    }

    @Test
    fun graphics_not_supported_is_unsupported_with_reason() = runTest {
        val (detector, _) = detector(
            deviceInfo(
                gpuVendor = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
                gpuRenderer = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
                gles = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
            ),
        )
        val gpu = detector.one(CapabilityId.GPU_VENDOR_AND_RENDERER)
        assertEquals(CapabilitySupport.Unsupported, gpu.support)
        assertEquals(CapabilityReason.NotSupportedByDevice, gpu.reason)
        val gles = detector.one(CapabilityId.OPENGL_ES_INFORMATION)
        assertEquals(CapabilitySupport.Unsupported, gles.support)
        assertEquals(CapabilityReason.NotSupportedByDevice, gles.reason)
    }

    @Test
    fun vulkan_version_and_level_supported_when_reported() = runTest {
        val (detector, _) = detector()
        val result = detector.detect(
            setOf(CapabilityId.VULKAN_AVAILABILITY, CapabilityId.VULKAN_VERSION_AND_LEVEL),
        )
        assertEquals(CapabilitySupport.Available, result.getValue(CapabilityId.VULKAN_AVAILABILITY).support)
        assertEquals(
            CapabilitySupport.Available,
            result.getValue(CapabilityId.VULKAN_VERSION_AND_LEVEL).support,
        )
    }

    @Test
    fun battery_information_and_temperature_supported_when_reported() = runTest {
        val (detector, _) = detector(
            probe = FakeProbe(battery = MetricReading.Available(BatteryReading(50, false, 30f))),
        )
        val result = detector.detect(
            setOf(
                CapabilityId.BATTERY_INFORMATION,
                CapabilityId.BATTERY_TEMPERATURE_READING,
            ),
        )
        assertEquals(CapabilitySupport.Available, result.getValue(CapabilityId.BATTERY_INFORMATION).support)
        assertEquals(
            CapabilitySupport.Available,
            result.getValue(CapabilityId.BATTERY_TEMPERATURE_READING).support,
        )
    }

    @Test
    fun battery_temperature_absent_extra_is_unknown_and_battery_information_stays_supported() = runTest {
        val (detector, _) = detector(
            probe = FakeProbe(battery = MetricReading.Available(BatteryReading(50, false, null))),
        )
        val result = detector.detect(
            setOf(
                CapabilityId.BATTERY_INFORMATION,
                CapabilityId.BATTERY_TEMPERATURE_READING,
            ),
        )
        assertEquals(CapabilitySupport.Available, result.getValue(CapabilityId.BATTERY_INFORMATION).support)
        val temperature = result.getValue(CapabilityId.BATTERY_TEMPERATURE_READING)
        assertEquals(CapabilitySupport.Unknown, temperature.support)
        assertEquals(CapabilityReason.InsufficientEvidence, temperature.reason)
    }

    @Test
    fun battery_temperature_recovers_when_reading_becomes_available() = runTest {
        val probe = FakeProbe(battery = MetricReading.Available(BatteryReading(50, false, null)))
        val (detector, _) = detector(probe = probe)
        val first = detector.one(CapabilityId.BATTERY_TEMPERATURE_READING)
        assertEquals(CapabilitySupport.Unknown, first.support)
        assertEquals(CapabilityReason.InsufficientEvidence, first.reason)

        probe.battery = MetricReading.Available(BatteryReading(50, false, 31f))
        val second = detector.one(CapabilityId.BATTERY_TEMPERATURE_READING)
        assertEquals(CapabilitySupport.Available, second.support)
        assertEquals(CapabilityReason.SupportedByEvidence, second.reason)
    }

    @Test
    fun battery_read_failure_is_unknown_not_unsupported() = runTest {
        val (detector, _) = detector(
            probe = FakeProbe(
                battery = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
            ),
        )
        val result = detector.detect(
            setOf(
                CapabilityId.BATTERY_INFORMATION,
                CapabilityId.BATTERY_TEMPERATURE_READING,
            ),
        )
        for (status in result.values) {
            assertEquals(CapabilitySupport.Unknown, status.support)
            assertEquals(CapabilityReason.DetectionFailed, status.reason)
        }
    }

    @Test
    fun thermal_status_maps_available_failed_and_unexpected_outcomes() = runTest {
        val (available, _) = detector(
            probe = FakeProbe(thermal = MetricReading.Available(ThermalStatus.LIGHT)),
        )
        assertEquals(
            CapabilitySupport.Available,
            available.one(CapabilityId.THERMAL_STATUS_API).support,
        )

        val (unexpected, _) = detector(
            probe = FakeProbe(thermal = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED)),
        )
        val unexpectedResult = unexpected.one(CapabilityId.THERMAL_STATUS_API)
        assertEquals(CapabilitySupport.Unknown, unexpectedResult.support)
        assertEquals(CapabilityReason.InsufficientEvidence, unexpectedResult.reason)

        val (failed, _) = detector(
            probe = FakeProbe(thermal = MetricReading.Unavailable(MetricUnavailability.READ_FAILED)),
        )
        val failedResult = failed.one(CapabilityId.THERMAL_STATUS_API)
        assertEquals(CapabilitySupport.Unknown, failedResult.support)
        assertEquals(CapabilityReason.DetectionFailed, failedResult.reason)
    }

    @Test
    fun input_enumeration_maps_supported_and_missing_service() = runTest {
        val (supported, _) = detector(probe = FakeProbe(input = listOf("touchscreen", "keyboard")))
        assertEquals(
            CapabilitySupport.Available,
            supported.one(CapabilityId.INPUT_DEVICE_ENUMERATION).support,
        )
        val (empty, _) = detector(probe = FakeProbe(input = emptyList()))
        assertEquals(
            CapabilitySupport.Available,
            empty.one(CapabilityId.INPUT_DEVICE_ENUMERATION).support,
        )
        val (missing, _) = detector(probe = FakeProbe(input = null))
        val result = missing.one(CapabilityId.INPUT_DEVICE_ENUMERATION)
        assertEquals(CapabilitySupport.Unknown, result.support)
        assertEquals(CapabilityReason.SystemServiceUnavailable, result.reason)
    }

    @Test
    fun hardware_features_and_architecture_require_evidence() = runTest {
        val (detector, _) = detector(
            deviceInfo(
                hardwareFeatures = emptySet(),
                abis = emptyList(),
                manufacturer = "",
            ),
        )
        val features = detector.one(CapabilityId.HARDWARE_FEATURE_ENUMERATION)
        assertEquals(CapabilitySupport.Unknown, features.support)
        assertEquals(CapabilityReason.InsufficientEvidence, features.reason)
        val arch = detector.one(CapabilityId.PROCESSOR_ARCHITECTURE)
        assertEquals(CapabilitySupport.Unknown, arch.support)
        assertEquals(CapabilityReason.InsufficientEvidence, arch.reason)
        val identity = detector.one(CapabilityId.DEVICE_IDENTITY)
        assertEquals(CapabilitySupport.Unknown, identity.support)
        assertEquals(CapabilityReason.InsufficientEvidence, identity.reason)
    }

    @Test
    fun non_graphics_batch_never_requests_graphics_section() = runTest {
        val (detector, provider) = detector()
        val result = detector.detect(
            setOf(
                CapabilityId.SYSTEM_MEMORY,
                CapabilityId.ACCELEROMETER,
                CapabilityId.DISPLAY_MODE_ENUMERATION,
                CapabilityId.BATTERY_INFORMATION,
                CapabilityId.INPUT_DEVICE_ENUMERATION,
            ),
        )
        for (status in result.values) {
            assertEquals(CapabilitySupport.Available, status.support)
        }
        assertEquals(1, provider.invocations)
        val requested = provider.requestedSections.single()
        assertFalse(DeviceInfoSection.GRAPHICS in requested)
        assertEquals(
            setOf(DeviceInfoSection.MEMORY, DeviceInfoSection.SENSORS, DeviceInfoSection.DISPLAY),
            requested,
        )
    }

    @Test
    fun graphics_batch_requests_only_graphics_section() = runTest {
        val (detector, provider) = detector()
        val result = detector.detect(
            setOf(
                CapabilityId.GPU_VENDOR_AND_RENDERER,
                CapabilityId.OPENGL_ES_INFORMATION,
                CapabilityId.VULKAN_AVAILABILITY,
                CapabilityId.VULKAN_VERSION_AND_LEVEL,
            ),
        )
        for (status in result.values) {
            assertEquals(CapabilitySupport.Available, status.support)
        }
        assertEquals(listOf(setOf(DeviceInfoSection.GRAPHICS)), provider.requestedSections)
    }

    @Test
    fun logical_processors_reads_fresh_processor_section_each_time() = runTest {
        val (detector, provider) = detector()
        assertEquals(
            CapabilitySupport.Available,
            detector.one(CapabilityId.LOGICAL_PROCESSORS).support,
        )
        assertEquals(
            CapabilitySupport.Available,
            detector.one(CapabilityId.LOGICAL_PROCESSORS).support,
        )
        assertEquals(2, provider.invocations)
        assertEquals(
            listOf(setOf(DeviceInfoSection.PROCESSOR), setOf(DeviceInfoSection.PROCESSOR)),
            provider.requestedSections,
        )
    }

    @Test
    fun device_info_provider_is_reused_oncer_per_batch_and_invalidation_is_section_scoped() = runTest {
        val (detector, provider) = detector()
        detector.detect(
            setOf(
                CapabilityId.SYSTEM_MEMORY,
                CapabilityId.GPU_VENDOR_AND_RENDERER,
                CapabilityId.ACCELEROMETER,
            ),
        )
        assertEquals(1, provider.invocations)

        detector.invalidate(setOf(CapabilityId.SYSTEM_MEMORY))
        assertEquals(listOf(setOf(DeviceInfoSection.MEMORY)), provider.invalidatedSections)
        detector.invalidate(setOf(CapabilityId.GPU_VENDOR_AND_RENDERER))
        assertEquals(
            listOf(setOf(DeviceInfoSection.MEMORY), setOf(DeviceInfoSection.GRAPHICS)),
            provider.invalidatedSections,
        )
        detector.invalidate(setOf(CapabilityId.ACCELEROMETER))
        assertEquals(
            listOf(
                setOf(DeviceInfoSection.MEMORY),
                setOf(DeviceInfoSection.GRAPHICS),
                setOf(DeviceInfoSection.SENSORS),
            ),
            provider.invalidatedSections,
        )
        // Dynamic and fresh capabilities do not clear unrelated cached sections.
        val countBefore = provider.invalidatedSections.size
        detector.invalidate(
            setOf(
                CapabilityId.DISPLAY_MODE_ENUMERATION,
                CapabilityId.LOGICAL_PROCESSORS,
                CapabilityId.BATTERY_INFORMATION,
                CapabilityId.THERMAL_STATUS_API,
                CapabilityId.INPUT_DEVICE_ENUMERATION,
            ),
        )
        assertEquals(countBefore, provider.invalidatedSections.size)
    }

    @Test
    fun provider_exception_only_affects_device_info_capabilities() = runTest {
        val (detector, provider) = detector()
        provider.failure = IllegalStateException("provider failed")
        val deviceResult = detector.detect(
            setOf(CapabilityId.SYSTEM_MEMORY, CapabilityId.GPU_VENDOR_AND_RENDERER),
        )
        for (status in deviceResult.values) {
            assertEquals(CapabilitySupport.Unknown, status.support)
            assertEquals(CapabilityReason.DetectionFailed, status.reason)
        }
        val before = provider.invocations
        val battery = detector.one(CapabilityId.BATTERY_INFORMATION)
        assertEquals(CapabilitySupport.Available, battery.support)
        assertEquals(before, provider.invocations)
        assertTrue(provider.invocations >= 1)
    }
}
