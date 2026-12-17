package com.arvex.gaming.core.domain.capability

import com.arvex.gaming.core.domain.MetricReading
import java.time.Instant

/** A supported display mode of the physical panel. */
data class DisplayMode(
    val widthPixels: Int,
    val heightPixels: Int,
    val refreshRateHz: Float,
) {
    init {
        require(widthPixels > 0) { "Display width must be positive." }
        require(heightPixels > 0) { "Display height must be positive." }
        require(refreshRateHz > 0f) { "Refresh rate must be positive." }
    }
}

/** Static identity of the device. All fields are always available from Build. */
data class DeviceIdentity(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val deviceCodename: String,
    val androidVersion: String,
    val apiLevel: Int,
) {
    init {
        require(apiLevel > 0) { "API level must be positive." }
    }
}

/** Processor information. SoC fields are API-gated and may be unavailable. */
data class ProcessorInfo(
    val socManufacturer: MetricReading<String>,
    val socModel: MetricReading<String>,
    val hardwarePlatform: String,
    val supportedAbis: List<String>,
    val availableLogicalProcessors: Int,
) {
    init {
        require(availableLogicalProcessors > 0) { "A device must report at least one processor." }
    }
}

/** Graphics information. GPU strings come from EGL and may be unavailable. */
data class GraphicsInfo(
    val gpuVendor: MetricReading<String>,
    val gpuRenderer: MetricReading<String>,
    val openGlEsVersion: MetricReading<String>,
    val vulkanAvailable: Boolean,
    val vulkanHardwareVersion: MetricReading<Int>,
    val vulkanLevel: MetricReading<Int>,
    val graphicsFeatureFlags: Set<String>,
)

/** Memory and storage capacity. Reuses the existing metric pattern; not live monitoring. */
data class DeviceMemoryInfo(
    val totalRamBytes: MetricReading<Long>,
    val storageTotalBytes: MetricReading<Long>,
)

/** Display modes and refresh rates of the physical panel. */
data class DeviceDisplayInfo(
    val displayId: MetricReading<Long>,
    val supportedModes: MetricReading<List<DisplayMode>>,
    val supportedRefreshRatesHz: MetricReading<List<Float>>,
    val activeRefreshRateHz: MetricReading<Float>,
)

/** Sensor inventory. No sensors are activated by enumeration. */
data class DeviceSensorInfo(
    val availableSensorTypes: Set<Int>,
    val ambientTemperatureAvailable: Boolean,
    val accelerometerAvailable: Boolean,
    val gyroscopeAvailable: Boolean,
    val magnetometerAvailable: Boolean,
)

/**
 * One consistent read of static device information.
 *
 * [sampledAt] is the wall-clock instant of the read. Field-level availability is carried per field,
 * so one unavailable field never hides the others. No fabricated values are produced.
 */
data class DeviceInfo(
    val device: DeviceIdentity,
    val processor: ProcessorInfo,
    val graphics: GraphicsInfo,
    val memory: DeviceMemoryInfo,
    val display: DeviceDisplayInfo,
    val sensors: DeviceSensorInfo,
    val hardwareFeatures: Set<String>,
    val sampledAt: Instant,
)

/**
 * Contract for reading static device information.
 *
 * Implementations cache in memory and must not poll in the background. [invalidate] clears the cache
 * so the next read re-collects (for example after a configuration or display change).
 */
interface DeviceInfoProvider {
    suspend fun getDeviceInfo(): DeviceInfo
    fun invalidate()
}