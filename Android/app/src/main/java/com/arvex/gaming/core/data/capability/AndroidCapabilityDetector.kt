package com.arvex.gaming.core.data.capability

import com.arvex.gaming.core.domain.BatteryReading
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.MetricUnavailability
import com.arvex.gaming.core.domain.ThermalStatus
import com.arvex.gaming.core.domain.capability.CapabilityDetection
import com.arvex.gaming.core.domain.capability.CapabilityDetector
import com.arvex.gaming.core.domain.capability.CapabilityId
import com.arvex.gaming.core.domain.capability.CapabilityReason
import com.arvex.gaming.core.domain.capability.CapabilitySupport
import com.arvex.gaming.core.domain.capability.DeviceInfoProvider
import com.arvex.gaming.core.domain.capability.DeviceInfoRead
import com.arvex.gaming.core.domain.capability.DeviceInfoSection
import kotlinx.coroutines.CancellationException

/**
 * Standard-Android capability detector.
 *
 * Reuses [DeviceInfoProvider] through narrowly scoped section reads for device, processor, graphics,
 * memory, display, sensor and hardware feature evidence, and [StandardCapabilityProbe] for battery,
 * thermal status and input-device enumeration. Non-graphics requests never ask for the graphics
 * section, so they do not initialize EGL. It reads each source at most once per [detect] call,
 * requests no permission, uses no hidden API, no shell command and no privileged file, and never
 * infers support from a manufacturer name. Failures are isolated per capability; cancellation
 * propagates.
 */
class AndroidCapabilityDetector(
    private val deviceInfo: DeviceInfoProvider,
    private val probe: StandardCapabilityProbe,
) : CapabilityDetector {

    override fun invalidate(ids: Set<CapabilityId>) {
        val sections = ids.flatMap { invalidationSectionsFor(it) }.toSet()
        if (sections.isNotEmpty()) {
            deviceInfo.invalidate(sections)
        }
    }

    override suspend fun detect(
        ids: Set<CapabilityId>,
    ): Map<CapabilityId, CapabilityDetection> {
        if (ids.isEmpty()) return emptyMap()

        val requiredSections = ids.flatMap { sectionsFor(it) }.toSet()
        val needsBattery = ids.any {
            it == CapabilityId.BATTERY_INFORMATION || it == CapabilityId.BATTERY_TEMPERATURE_READING
        }
        val needsThermal = CapabilityId.THERMAL_STATUS_API in ids
        val needsInput = CapabilityId.INPUT_DEVICE_ENUMERATION in ids

        val device: DeviceInfoRead? = if (requiredSections.isNotEmpty()) {
            try {
                deviceInfo.readSections(requiredSections)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }

        val battery: MetricReading<BatteryReading>? = if (needsBattery) {
            try {
                probe.batteryInfo()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
            }
        } else {
            null
        }

        val thermal: MetricReading<ThermalStatus>? = if (needsThermal) {
            try {
                probe.thermalStatus()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
            }
        } else {
            null
        }

        val inputNames: List<String>? = if (needsInput) {
            try {
                probe.inputDeviceNames()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }

        return ids.associateWith { id ->
            detectOne(id, device, battery, thermal, inputNames)
        }
    }

    private fun detectOne(
        id: CapabilityId,
        device: DeviceInfoRead?,
        battery: MetricReading<BatteryReading>?,
        thermal: MetricReading<ThermalStatus>?,
        inputNames: List<String>?,
    ): CapabilityDetection = when (id) {
        CapabilityId.SYSTEM_MEMORY -> fromReading(device?.memory?.totalRamBytes)
        CapabilityId.APP_VOLUME_STORAGE -> fromReading(device?.memory?.storageTotalBytes)
        CapabilityId.BATTERY_INFORMATION -> fromReading(battery)
        CapabilityId.BATTERY_TEMPERATURE_READING -> when (battery) {
            null -> failed()
            is MetricReading.Available -> if (battery.value.temperatureCelsius != null) {
                supported()
            } else {
                // A missing extra is current unavailability, not reliable permanent absence.
                CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.InsufficientEvidence)
            }
            is MetricReading.Unavailable -> fromUnavailableReason(battery.reason)
        }
        CapabilityId.THERMAL_STATUS_API -> when (thermal) {
            null -> failed()
            is MetricReading.Available -> supported()
            is MetricReading.Unavailable -> when (thermal.reason) {
                // An unexpected or missing current status is not reliable absence of the API.
                MetricUnavailability.NOT_SUPPORTED ->
                    CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.InsufficientEvidence)
                MetricUnavailability.READ_FAILED -> failed()
            }
        }
        CapabilityId.LOGICAL_PROCESSORS -> if (device?.processor == null) {
            failed()
        } else {
            supported()
        }
        CapabilityId.PROCESSOR_ARCHITECTURE -> when {
            device?.processor == null -> failed()
            device.processor.supportedAbis.isNotEmpty() -> supported()
            else -> CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.InsufficientEvidence)
        }
        CapabilityId.DEVICE_IDENTITY -> when {
            device?.identity == null -> failed()
            device.identity.manufacturer.isNotBlank() &&
                device.identity.model.isNotBlank() &&
                device.identity.androidVersion.isNotBlank() -> supported()
            else -> CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.InsufficientEvidence)
        }
        CapabilityId.SOC_IDENTIFICATION -> detectSoc(device)
        CapabilityId.GPU_VENDOR_AND_RENDERER -> when {
            device?.graphics == null -> failed()
            else -> fromTwoReadings(device.graphics.gpuVendor, device.graphics.gpuRenderer)
        }
        CapabilityId.HARDWARE_FEATURE_ENUMERATION -> when {
            device?.hardwareFeatures == null -> failed()
            device.hardwareFeatures.isNotEmpty() -> supported()
            else -> CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.InsufficientEvidence)
        }
        CapabilityId.SENSOR_ENUMERATION -> when {
            device?.sensors == null -> failed()
            device.sensors.availableSensorTypes.isNotEmpty() -> supported()
            else -> CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.SystemServiceUnavailable)
        }
        CapabilityId.DISPLAY_MODE_ENUMERATION -> detectDisplayModes(device)
        CapabilityId.SUPPORTED_DISPLAY_RESOLUTIONS -> detectDisplayModes(device)
        CapabilityId.SUPPORTED_REFRESH_RATES -> detectRefreshRates(device)
        CapabilityId.ACTIVE_DISPLAY_MODE_INFORMATION -> when {
            device?.display == null -> failed()
            else -> when (val reading = device.display.activeRefreshRateHz) {
                is MetricReading.Available ->
                    if (reading.value > 0f) supported() else failed()
                is MetricReading.Unavailable -> when (reading.reason) {
                    MetricUnavailability.NOT_SUPPORTED ->
                        CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.SystemServiceUnavailable)
                    MetricUnavailability.READ_FAILED -> failed()
                }
            }
        }
        CapabilityId.OPENGL_ES_INFORMATION -> when {
            device?.graphics == null -> failed()
            else -> fromReading(device.graphics.openGlEsVersion)
        }
        CapabilityId.VULKAN_AVAILABILITY -> when {
            device?.graphics == null -> failed()
            device.graphics.vulkanAvailable -> supported()
            else -> CapabilityDetection(CapabilitySupport.Unsupported, CapabilityReason.NotSupportedByDevice)
        }
        CapabilityId.VULKAN_VERSION_AND_LEVEL -> detectVulkanVersionAndLevel(device)
        CapabilityId.ACCELEROMETER -> detectSensor(device) { it.accelerometerAvailable }
        CapabilityId.GYROSCOPE -> detectSensor(device) { it.gyroscopeAvailable }
        CapabilityId.MAGNETOMETER -> detectSensor(device) { it.magnetometerAvailable }
        CapabilityId.AMBIENT_TEMPERATURE_SENSOR ->
            detectSensor(device) { it.ambientTemperatureAvailable }
        CapabilityId.INPUT_DEVICE_ENUMERATION -> if (inputNames != null) {
            supported()
        } else {
            CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.SystemServiceUnavailable)
        }
    }

    private fun detectSoc(device: DeviceInfoRead?): CapabilityDetection {
        val identity = device?.identity ?: return failed()
        if (identity.apiLevel < SOC_MIN_API_LEVEL) {
            return CapabilityDetection(
                CapabilitySupport.Unsupported,
                CapabilityReason.ApiLevelTooLow(SOC_MIN_API_LEVEL),
            )
        }
        val processor = device.processor ?: return failed()
        return fromTwoReadings(processor.socManufacturer, processor.socModel)
    }

    private fun detectDisplayModes(device: DeviceInfoRead?): CapabilityDetection {
        val display = device?.display ?: return failed()
        return when (val reading = display.supportedModes) {
            is MetricReading.Available -> if (reading.value.isNotEmpty()) {
                supported()
            } else {
                CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.InsufficientEvidence)
            }
            is MetricReading.Unavailable -> when (reading.reason) {
                MetricUnavailability.NOT_SUPPORTED ->
                    CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.SystemServiceUnavailable)
                MetricUnavailability.READ_FAILED -> failed()
            }
        }
    }

    private fun detectRefreshRates(device: DeviceInfoRead?): CapabilityDetection {
        val display = device?.display ?: return failed()
        return when (val reading = display.supportedRefreshRatesHz) {
            is MetricReading.Available -> if (reading.value.isNotEmpty()) {
                supported()
            } else {
                CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.InsufficientEvidence)
            }
            is MetricReading.Unavailable -> when (reading.reason) {
                MetricUnavailability.NOT_SUPPORTED ->
                    CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.SystemServiceUnavailable)
                MetricUnavailability.READ_FAILED -> failed()
            }
        }
    }

    private fun detectVulkanVersionAndLevel(device: DeviceInfoRead?): CapabilityDetection {
        val graphics = device?.graphics ?: return failed()
        if (!graphics.vulkanAvailable) {
            return CapabilityDetection(CapabilitySupport.Unsupported, CapabilityReason.NotSupportedByDevice)
        }
        return fromTwoReadings(
            graphics.vulkanHardwareVersion,
            graphics.vulkanLevel,
        )
    }

    private fun detectSensor(
        device: DeviceInfoRead?,
        available: (com.arvex.gaming.core.domain.capability.DeviceSensorInfo) -> Boolean,
    ): CapabilityDetection {
        val sensors = device?.sensors ?: return failed()
        if (sensors.availableSensorTypes.isEmpty()) {
            // An empty list can mean a missing SensorManager service or a failed read; that is not
            // reliable evidence that the hardware is absent.
            return CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.SystemServiceUnavailable)
        }
        return if (available(sensors)) {
            supported()
        } else {
            CapabilityDetection(CapabilitySupport.Unsupported, CapabilityReason.NotSupportedByDevice)
        }
    }

    private fun fromTwoReadings(
        first: MetricReading<*>,
        second: MetricReading<*>,
    ): CapabilityDetection {
        if (first is MetricReading.Unavailable && first.reason == MetricUnavailability.READ_FAILED) {
            return failed()
        }
        if (second is MetricReading.Unavailable && second.reason == MetricUnavailability.READ_FAILED) {
            return failed()
        }
        if (first is MetricReading.Available && second is MetricReading.Available) return supported()
        if (first is MetricReading.Unavailable &&
            first.reason == MetricUnavailability.NOT_SUPPORTED &&
            second is MetricReading.Unavailable &&
            second.reason == MetricUnavailability.NOT_SUPPORTED
        ) {
            return CapabilityDetection(CapabilitySupport.Unsupported, CapabilityReason.NotSupportedByDevice)
        }
        return CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.InsufficientEvidence)
    }

    private fun fromReading(reading: MetricReading<*>?): CapabilityDetection = when (reading) {
        is MetricReading.Available -> supported()
        is MetricReading.Unavailable -> fromUnavailableReason(reading.reason)
        null -> failed()
    }

    private fun fromUnavailableReason(reason: MetricUnavailability): CapabilityDetection =
        when (reason) {
            MetricUnavailability.NOT_SUPPORTED ->
                CapabilityDetection(CapabilitySupport.Unsupported, CapabilityReason.NotSupportedByDevice)
            MetricUnavailability.READ_FAILED -> failed()
        }

    private fun supported(): CapabilityDetection =
        CapabilityDetection(CapabilitySupport.Available, CapabilityReason.SupportedByEvidence)

    private fun failed(): CapabilityDetection =
        CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.DetectionFailed)

    private companion object {
        const val SOC_MIN_API_LEVEL = 31

        /**
         * Device-info sections each capability needs. Display facts are read fresh by the provider;
         * LOGICAL_PROCESSORS reads the fresh count from the processor section, while the provider
         * keeps the SoC and ABI part of that section cached.
         */
        fun sectionsFor(id: CapabilityId): Set<DeviceInfoSection> = when (id) {
            CapabilityId.SYSTEM_MEMORY,
            CapabilityId.APP_VOLUME_STORAGE,
            -> setOf(DeviceInfoSection.MEMORY)

            CapabilityId.LOGICAL_PROCESSORS,
            CapabilityId.PROCESSOR_ARCHITECTURE,
            -> setOf(DeviceInfoSection.PROCESSOR)

            CapabilityId.DEVICE_IDENTITY -> setOf(DeviceInfoSection.IDENTITY)

            CapabilityId.SOC_IDENTIFICATION ->
                setOf(DeviceInfoSection.IDENTITY, DeviceInfoSection.PROCESSOR)

            CapabilityId.GPU_VENDOR_AND_RENDERER,
            CapabilityId.OPENGL_ES_INFORMATION,
            CapabilityId.VULKAN_AVAILABILITY,
            CapabilityId.VULKAN_VERSION_AND_LEVEL,
            -> setOf(DeviceInfoSection.GRAPHICS)

            CapabilityId.HARDWARE_FEATURE_ENUMERATION -> setOf(DeviceInfoSection.HARDWARE_FEATURES)

            CapabilityId.SENSOR_ENUMERATION,
            CapabilityId.ACCELEROMETER,
            CapabilityId.GYROSCOPE,
            CapabilityId.MAGNETOMETER,
            CapabilityId.AMBIENT_TEMPERATURE_SENSOR,
            -> setOf(DeviceInfoSection.SENSORS)

            CapabilityId.DISPLAY_MODE_ENUMERATION,
            CapabilityId.SUPPORTED_DISPLAY_RESOLUTIONS,
            CapabilityId.SUPPORTED_REFRESH_RATES,
            CapabilityId.ACTIVE_DISPLAY_MODE_INFORMATION,
            -> setOf(DeviceInfoSection.DISPLAY)

            CapabilityId.BATTERY_INFORMATION,
            CapabilityId.BATTERY_TEMPERATURE_READING,
            CapabilityId.THERMAL_STATUS_API,
            CapabilityId.INPUT_DEVICE_ENUMERATION,
            -> emptySet()
        }

        /**
         * Sections to clear when a capability is invalidated or refreshed. Display facts are
         * never cached, and the logical processor count is always read fresh, so those clear no
         * provider cache. Other ids clear only their own section; invalidating a sensor or memory
         * capability never drops the expensive graphics/EGL cache.
         */
        fun invalidationSectionsFor(id: CapabilityId): Set<DeviceInfoSection> = when (id) {
            CapabilityId.DISPLAY_MODE_ENUMERATION,
            CapabilityId.SUPPORTED_DISPLAY_RESOLUTIONS,
            CapabilityId.SUPPORTED_REFRESH_RATES,
            CapabilityId.ACTIVE_DISPLAY_MODE_INFORMATION,
            CapabilityId.LOGICAL_PROCESSORS,
            CapabilityId.BATTERY_INFORMATION,
            CapabilityId.BATTERY_TEMPERATURE_READING,
            CapabilityId.THERMAL_STATUS_API,
            CapabilityId.INPUT_DEVICE_ENUMERATION,
            -> emptySet()

            else -> sectionsFor(id)
        }
    }
}
