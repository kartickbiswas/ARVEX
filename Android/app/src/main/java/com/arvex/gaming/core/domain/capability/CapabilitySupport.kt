package com.arvex.gaming.core.domain.capability

/**
 * Whether the device and platform support a capability.
 *
 * This is a separate concept from [com.arvex.gaming.core.domain.MetricReading]: a metric reading
 * says whether one value could be read this time, while [CapabilitySupport] says whether the device
 * can support the capability at all. Support is also independent from permission authorization;
 * the future Permission Manager owns current permission grants and denials.
 */
sealed interface CapabilitySupport {
    /** The capability is supported and usable. */
    data object Available : CapabilitySupport

    /** The capability is not supported by this device or API level. */
    data object Unsupported : CapabilitySupport

    /** Support has not been determined yet, or the evidence is not yet sufficient. */
    data object Unknown : CapabilitySupport
}
