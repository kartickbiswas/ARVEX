package com.arvex.gaming.core.domain.capability

/**
 * Strongly typed identifier for one capability ARVEX can detect.
 *
 * Only capabilities with a verified, standard, unprivileged detection method are listed. Privileged
 * and experimental metrics (CPU/GPU utilization, temperatures, FPS, privileged diagnostics) are not
 * listed until an approved task implements them.
 */
enum class CapabilityId {
    SYSTEM_MEMORY,
    APP_VOLUME_STORAGE,
    BATTERY_INFORMATION,
    BATTERY_TEMPERATURE_READING,
    THERMAL_STATUS_API,
    LOGICAL_PROCESSORS,
    PROCESSOR_ARCHITECTURE,

    DEVICE_IDENTITY,
    SOC_IDENTIFICATION,
    GPU_VENDOR_AND_RENDERER,
    HARDWARE_FEATURE_ENUMERATION,
    SENSOR_ENUMERATION,

    DISPLAY_MODE_ENUMERATION,
    SUPPORTED_DISPLAY_RESOLUTIONS,
    SUPPORTED_REFRESH_RATES,
    ACTIVE_DISPLAY_MODE_INFORMATION,
    OPENGL_ES_INFORMATION,
    VULKAN_AVAILABILITY,
    VULKAN_VERSION_AND_LEVEL,

    ACCELEROMETER,
    GYROSCOPE,
    MAGNETOMETER,
    AMBIENT_TEMPERATURE_SENSOR,

    INPUT_DEVICE_ENUMERATION,
}
