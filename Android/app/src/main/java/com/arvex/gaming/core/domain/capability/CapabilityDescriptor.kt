package com.arvex.gaming.core.domain.capability

/** Functional area that owns a capability. */
enum class CapabilityGroup {
    PERFORMANCE,
    DEVICE_INFORMATION,
    DISPLAY_AND_GRAPHICS,
    SENSORS,
    PLATFORM,
}

/**
 * How long the registry keeps support evidence.
 *
 * [STATIC] evidence is cached in memory until the capability is invalidated or refreshed.
 * [DYNAMIC] evidence is re-detected on every request and never cached between requests.
 */
enum class CapabilityCachePolicy {
    STATIC,
    DYNAMIC,
}

/**
 * Future invalidation triggers. A scope is an extension point only; no listener is registered in
 * this task.
 */
enum class CapabilityInvalidationScope {
    DEVICE_INFORMATION,
    DISPLAY_CONFIGURATION,
    GRAPHICS_INFORMATION,
    SENSOR_HARDWARE,
    CONNECTED_HARDWARE,
    PERMISSION,
    PRIVILEGED_ACCESS,
    OEM_COMPATIBILITY,
}

/**
 * Static description of one capability.
 *
 * [definition] states exactly what the capability means, [detectionSource] names the evidence used,
 * [minimumApiLevel] is the API level that introduced the underlying platform API, [cachePolicy]
 * sets cache behavior, [invalidationScopes] lists invalidation triggers, and [knownOemLimitations]
 * records known vendor limits. Permission grants are not part of this descriptor; the future
 * Permission Manager owns access state and support stays independent from it.
 */
data class CapabilityDescriptor(
    val id: CapabilityId,
    val group: CapabilityGroup,
    val definition: String,
    val detectionSource: String,
    val minimumApiLevel: Int,
    val cachePolicy: CapabilityCachePolicy,
    val invalidationScopes: Set<CapabilityInvalidationScope>,
    val knownOemLimitations: String?,
)

/** The complete, fixed catalog of capabilities implemented in Task 2.4D. */
object CapabilityCatalog {

    private val entries: List<CapabilityDescriptor> = listOf(
        CapabilityDescriptor(
            id = CapabilityId.SYSTEM_MEMORY,
            group = CapabilityGroup.PERFORMANCE,
            definition = "Whole-device RAM capacity is readable from ActivityManager.MemoryInfo.",
            detectionSource = "ActivityManager.MemoryInfo via DeviceInfoProvider.memory.totalRamBytes",
            minimumApiLevel = 1,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.DEVICE_INFORMATION),
            knownOemLimitations = null,
        ),
        CapabilityDescriptor(
            id = CapabilityId.APP_VOLUME_STORAGE,
            group = CapabilityGroup.PERFORMANCE,
            definition = "Total capacity of the app-volume filesystem is readable from StatFs.",
            detectionSource = "StatFs on the app files directory via DeviceInfoProvider.memory.storageTotalBytes",
            minimumApiLevel = 18,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.DEVICE_INFORMATION),
            knownOemLimitations = null,
        ),
        CapabilityDescriptor(
            id = CapabilityId.BATTERY_INFORMATION,
            group = CapabilityGroup.PERFORMANCE,
            definition = "Platform support for reading battery percentage and charging state from the sticky ACTION_BATTERY_CHANGED broadcast. This is support evidence, not the current charge value.",
            detectionSource = "ACTION_BATTERY_CHANGED broadcast parsed with the existing batteryReading mapping",
            minimumApiLevel = 1,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.DEVICE_INFORMATION),
            knownOemLimitations = "Some devices omit or delay the sticky broadcast; a failed read stays Unknown and is retryable.",
        ),
        CapabilityDescriptor(
            id = CapabilityId.BATTERY_TEMPERATURE_READING,
            group = CapabilityGroup.PERFORMANCE,
            definition = "The battery temperature extra (tenths of a degree Celsius) is reported by ACTION_BATTERY_CHANGED. This is battery temperature only, never CPU or GPU temperature. A missing reading is current unavailability, not permanent hardware incompatibility.",
            detectionSource = "ACTION_BATTERY_CHANGED EXTRA_TEMPERATURE parsed with the existing batteryReading mapping",
            minimumApiLevel = 1,
            cachePolicy = CapabilityCachePolicy.DYNAMIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.DEVICE_INFORMATION),
            knownOemLimitations = "Some devices omit EXTRA_TEMPERATURE or report a non-positive value; this is reported Unknown, not Unsupported.",
        ),
        CapabilityDescriptor(
            id = CapabilityId.THERMAL_STATUS_API,
            group = CapabilityGroup.PERFORMANCE,
            definition = "Platform support for reading a thermal severity level (not a temperature) from PowerManager.currentThermalStatus on this device. A current unavailable reading is not permanent unsupported evidence.",
            detectionSource = "PowerManager.currentThermalStatus mapped with the existing thermalReading helper",
            minimumApiLevel = 29,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.DEVICE_INFORMATION),
            knownOemLimitations = "Thermal HAL quality varies by OEM; a missing or unexpected current status is reported Unknown and is retryable.",
        ),
        CapabilityDescriptor(
            id = CapabilityId.LOGICAL_PROCESSORS,
            group = CapabilityGroup.PERFORMANCE,
            definition = "The number of available logical processors is readable from Runtime. The count can change with CPU hotplug or cpuset, so it is not treated as permanently fixed.",
            detectionSource = "Runtime.availableProcessors via DeviceInfoProvider.processor.availableLogicalProcessors",
            minimumApiLevel = 1,
            cachePolicy = CapabilityCachePolicy.DYNAMIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.DEVICE_INFORMATION),
            knownOemLimitations = null,
        ),
        CapabilityDescriptor(
            id = CapabilityId.PROCESSOR_ARCHITECTURE,
            group = CapabilityGroup.PERFORMANCE,
            definition = "The supported ABI list is readable from Build.SUPPORTED_ABIS.",
            detectionSource = "Build.SUPPORTED_ABIS via DeviceInfoProvider.processor.supportedAbis",
            minimumApiLevel = 21,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.DEVICE_INFORMATION),
            knownOemLimitations = null,
        ),
        CapabilityDescriptor(
            id = CapabilityId.DEVICE_IDENTITY,
            group = CapabilityGroup.DEVICE_INFORMATION,
            definition = "Manufacturer, brand, model, device codename and Android version are readable from Build.",
            detectionSource = "Build fields via DeviceInfoProvider.device",
            minimumApiLevel = 1,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.DEVICE_INFORMATION),
            knownOemLimitations = null,
        ),
        CapabilityDescriptor(
            id = CapabilityId.SOC_IDENTIFICATION,
            group = CapabilityGroup.DEVICE_INFORMATION,
            definition = "SoC manufacturer and SoC model are readable from Build.SOC_MANUFACTURER and Build.SOC_MODEL.",
            detectionSource = "Build.SOC_MANUFACTURER and Build.SOC_MODEL via DeviceInfoProvider.processor",
            minimumApiLevel = 31,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.DEVICE_INFORMATION),
            knownOemLimitations = "Some OEM builds return blank SoC fields on API 31+.",
        ),
        CapabilityDescriptor(
            id = CapabilityId.GPU_VENDOR_AND_RENDERER,
            group = CapabilityGroup.DEVICE_INFORMATION,
            definition = "GPU vendor and renderer strings are readable through an offscreen EGL context.",
            detectionSource = "GL_VENDOR and GL_RENDERER via DeviceInfoProvider.graphics",
            minimumApiLevel = 17,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.GRAPHICS_INFORMATION),
            knownOemLimitations = "Requires EGL initialization; failure is reported unknown and retryable.",
        ),
        CapabilityDescriptor(
            id = CapabilityId.HARDWARE_FEATURE_ENUMERATION,
            group = CapabilityGroup.DEVICE_INFORMATION,
            definition = "System hardware features can be enumerated from PackageManager.",
            detectionSource = "PackageManager.systemAvailableFeatures via DeviceInfoProvider.hardwareFeatures",
            minimumApiLevel = 1,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.DEVICE_INFORMATION),
            knownOemLimitations = null,
        ),
        CapabilityDescriptor(
            id = CapabilityId.SENSOR_ENUMERATION,
            group = CapabilityGroup.DEVICE_INFORMATION,
            definition = "Installed sensors can be enumerated from SensorManager.",
            detectionSource = "SensorManager.getSensorList(TYPE_ALL) via DeviceInfoProvider.sensors.availableSensorTypes",
            minimumApiLevel = 1,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.SENSOR_HARDWARE),
            knownOemLimitations = null,
        ),
        CapabilityDescriptor(
            id = CapabilityId.DISPLAY_MODE_ENUMERATION,
            group = CapabilityGroup.DISPLAY_AND_GRAPHICS,
            definition = "Supported display modes of the default display can be enumerated from Display.",
            detectionSource = "Display.getSupportedModes via DeviceInfoProvider.display.supportedModes",
            minimumApiLevel = 23,
            cachePolicy = CapabilityCachePolicy.DYNAMIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.DISPLAY_CONFIGURATION),
            knownOemLimitations = null,
        ),
        CapabilityDescriptor(
            id = CapabilityId.SUPPORTED_DISPLAY_RESOLUTIONS,
            group = CapabilityGroup.DISPLAY_AND_GRAPHICS,
            definition = "Physical resolutions reported by the supported display modes are readable.",
            detectionSource = "Display.getSupportedModes via DeviceInfoProvider.display.supportedModes",
            minimumApiLevel = 23,
            cachePolicy = CapabilityCachePolicy.DYNAMIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.DISPLAY_CONFIGURATION),
            knownOemLimitations = null,
        ),
        CapabilityDescriptor(
            id = CapabilityId.SUPPORTED_REFRESH_RATES,
            group = CapabilityGroup.DISPLAY_AND_GRAPHICS,
            definition = "Refresh rates reported by the supported display modes are readable.",
            detectionSource = "Display.getSupportedModes refresh rates via DeviceInfoProvider.display.supportedRefreshRatesHz",
            minimumApiLevel = 23,
            cachePolicy = CapabilityCachePolicy.DYNAMIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.DISPLAY_CONFIGURATION),
            knownOemLimitations = null,
        ),
        CapabilityDescriptor(
            id = CapabilityId.ACTIVE_DISPLAY_MODE_INFORMATION,
            group = CapabilityGroup.DISPLAY_AND_GRAPHICS,
            definition = "The active refresh rate of the default display is readable.",
            detectionSource = "Display.refreshRate via DeviceInfoProvider.display.activeRefreshRateHz",
            minimumApiLevel = 1,
            cachePolicy = CapabilityCachePolicy.DYNAMIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.DISPLAY_CONFIGURATION),
            knownOemLimitations = null,
        ),
        CapabilityDescriptor(
            id = CapabilityId.OPENGL_ES_INFORMATION,
            group = CapabilityGroup.DISPLAY_AND_GRAPHICS,
            definition = "The OpenGL ES version string is readable through an offscreen EGL context.",
            detectionSource = "GL_VERSION via DeviceInfoProvider.graphics.openGlEsVersion",
            minimumApiLevel = 17,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.GRAPHICS_INFORMATION),
            knownOemLimitations = "Requires EGL initialization; failure is reported unknown and retryable.",
        ),
        CapabilityDescriptor(
            id = CapabilityId.VULKAN_AVAILABILITY,
            group = CapabilityGroup.DISPLAY_AND_GRAPHICS,
            definition = "The platform reports Vulkan hardware support through PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL.",
            detectionSource = "PackageManager.hasSystemFeature(FEATURE_VULKAN_HARDWARE_LEVEL) via DeviceInfoProvider.graphics.vulkanAvailable",
            minimumApiLevel = 24,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.GRAPHICS_INFORMATION),
            knownOemLimitations = null,
        ),
        CapabilityDescriptor(
            id = CapabilityId.VULKAN_VERSION_AND_LEVEL,
            group = CapabilityGroup.DISPLAY_AND_GRAPHICS,
            definition = "The Vulkan hardware version and level feature values are reported by PackageManager.",
            detectionSource = "FEATURE_VULKAN_HARDWARE_VERSION and FEATURE_VULKAN_HARDWARE_LEVEL via DeviceInfoProvider.graphics",
            minimumApiLevel = 24,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.GRAPHICS_INFORMATION),
            knownOemLimitations = null,
        ),
        CapabilityDescriptor(
            id = CapabilityId.ACCELEROMETER,
            group = CapabilityGroup.SENSORS,
            definition = "A default accelerometer sensor is present.",
            detectionSource = "SensorManager.getDefaultSensor(TYPE_ACCELEROMETER) via DeviceInfoProvider.sensors.accelerometerAvailable",
            minimumApiLevel = 1,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.SENSOR_HARDWARE),
            knownOemLimitations = null,
        ),
        CapabilityDescriptor(
            id = CapabilityId.GYROSCOPE,
            group = CapabilityGroup.SENSORS,
            definition = "A default gyroscope sensor is present.",
            detectionSource = "SensorManager.getDefaultSensor(TYPE_GYROSCOPE) via DeviceInfoProvider.sensors.gyroscopeAvailable",
            minimumApiLevel = 1,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.SENSOR_HARDWARE),
            knownOemLimitations = null,
        ),
        CapabilityDescriptor(
            id = CapabilityId.MAGNETOMETER,
            group = CapabilityGroup.SENSORS,
            definition = "A default magnetic field sensor is present.",
            detectionSource = "SensorManager.getDefaultSensor(TYPE_MAGNETIC_FIELD) via DeviceInfoProvider.sensors.magnetometerAvailable",
            minimumApiLevel = 1,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.SENSOR_HARDWARE),
            knownOemLimitations = null,
        ),
        CapabilityDescriptor(
            id = CapabilityId.AMBIENT_TEMPERATURE_SENSOR,
            group = CapabilityGroup.SENSORS,
            definition = "A default ambient temperature sensor is present.",
            detectionSource = "SensorManager.getDefaultSensor(TYPE_AMBIENT_TEMPERATURE) via DeviceInfoProvider.sensors.ambientTemperatureAvailable",
            minimumApiLevel = 1,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.SENSOR_HARDWARE),
            knownOemLimitations = "Most phones do not include an ambient temperature sensor; absence is reported Unsupported.",
        ),
        CapabilityDescriptor(
            id = CapabilityId.INPUT_DEVICE_ENUMERATION,
            group = CapabilityGroup.PLATFORM,
            definition = "Connected input devices can be enumerated from InputManager. This is enumeration only, not controller remapping.",
            detectionSource = "InputManager.getInputDeviceIds and getInputDevice through AndroidStandardCapabilityProbe",
            minimumApiLevel = 16,
            cachePolicy = CapabilityCachePolicy.DYNAMIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.CONNECTED_HARDWARE),
            knownOemLimitations = null,
        ),
    )

    /** One descriptor for every [CapabilityId]. */
    val descriptors: Map<CapabilityId, CapabilityDescriptor> = entries.associateBy { it.id }.also { map ->
        require(map.size == CapabilityId.entries.size) {
            "Every CapabilityId must have exactly one descriptor."
        }
    }

    fun descriptor(id: CapabilityId): CapabilityDescriptor =
        descriptors[id] ?: error("Missing descriptor for $id")
}
