package com.arvex.gaming.core.domain.capability

/**
 * Whether a capability is available to ARVEX on this device.
 *
 * This is a separate concept from [com.arvex.gaming.core.domain.MetricReading]: a metric reading
 * says whether one value could be read this time, while [CapabilitySupport] says whether the device
 * and the current access level can support the capability at all. Keep the two apart.
 */
sealed interface CapabilitySupport {
    /** The capability is supported and usable. */
    data object Available : CapabilitySupport

    /** The capability is not supported by this device or API level. */
    data object Unsupported : CapabilitySupport

    /** Support has not been determined yet. */
    data object Unknown : CapabilitySupport

    /** The capability needs a permission the user has not granted. */
    data class PermissionRequired(val permission: String) : CapabilitySupport
}