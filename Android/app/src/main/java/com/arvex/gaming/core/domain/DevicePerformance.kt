package com.arvex.gaming.core.domain

import java.time.Instant
import kotlinx.coroutines.flow.Flow

/**
 * Whether one device metric could be read, with no fabricated fallback value.
 *
 * [Unavailable] carries a reason instead of a zero, an estimate or a stale number, so the UI can
 * explain the limitation honestly. A missing platform API and a failed read are kept apart.
 */
sealed interface MetricReading<out T> {
    data class Available<T>(val value: T) : MetricReading<T>
    data class Unavailable(val reason: MetricUnavailability) : MetricReading<Nothing>
}

/** Why a metric could not be read. */
enum class MetricUnavailability {
    /** The Android version or the device does not expose this value. */
    NOT_SUPPORTED,

    /** The platform API exists but returned no usable value this time. */
    READ_FAILED,
}

/**
 * System memory in bytes, as Android reports it.
 *
 * This is whole-device RAM, not the ARVEX process. [availableBytes] is Android's estimate of memory
 * that can be given to new processes, so [usedBytes] is an estimate too; it is never presented as
 * exact process usage.
 */
data class MemoryReading(
    val totalBytes: Long,
    val availableBytes: Long,
) {
    init {
        require(totalBytes > 0) { "Total memory must be positive." }
        require(availableBytes in 0..totalBytes) {
            "Available memory must be between zero and the total."
        }
    }

    /** Whole-device memory Android currently does not consider available. */
    val usedBytes: Long get() = totalBytes - availableBytes

    /** Used percentage, rounded down; `null` only if the total is unusable. */
    val usedPercent: Int? get() = percentageOf(usedBytes, totalBytes)
}

/** Internal-storage capacity of the volume that holds ARVEX's own files. */
data class StorageReading(
    val totalBytes: Long,
    val availableBytes: Long,
) {
    init {
        require(totalBytes > 0) { "Total storage must be positive." }
        require(availableBytes in 0..totalBytes) {
            "Available storage must be between zero and the total."
        }
    }

    val usedBytes: Long get() = totalBytes - availableBytes

    val usedPercent: Int? get() = percentageOf(usedBytes, totalBytes)
}

/**
 * Battery state from the sticky `ACTION_BATTERY_CHANGED` broadcast.
 *
 * [temperatureCelsius] is the **battery** temperature, never a CPU or GPU temperature. It is
 * optional because not every device reports it.
 */
data class BatteryReading(
    val percent: Int,
    /** `null` when Android did not report a valid charging status this time. */
    val isCharging: Boolean?,
    val temperatureCelsius: Float?,
) {
    init {
        require(percent in 0..100) { "Battery percentage must be between 0 and 100." }
    }
}

/**
 * Processor facts Android exposes without privileged access.
 *
 * Live CPU utilization and clock speed are deliberately absent: the platform has no reliable,
 * unprivileged API for them, so no value is invented. [supportedAbis] is the device's ABI list.
 */
data class CpuReading(
    val logicalProcessors: Int,
    val supportedAbis: List<String>,
) {
    init {
        require(logicalProcessors > 0) { "A device must report at least one processor." }
    }
}

/**
 * System-wide CPU utilization, as a whole percentage of the sampling interval.
 *
 * This is the device's busy CPU time, not the ARVEX process. It is only ever produced when a real
 * readable counter exists; otherwise the reading is unavailable (ADR 0010).
 */
data class CpuUtilizationReading(val percent: Int) {
    init {
        require(percent in 0..100) { "CPU utilization must be between 0 and 100." }
    }
}

/** Android's thermal status. It is a severity level, not a temperature in °C. */
enum class ThermalStatus {
    NONE,
    LIGHT,
    MODERATE,
    SEVERE,
    CRITICAL,
    EMERGENCY,
    SHUTDOWN,
}

/**
 * One consistent read of the device metrics Home shows.
 *
 * Every field carries its own availability, so one failed metric never hides the others.
 * [sampledAt] is the wall-clock instant of the read, so the UI can show real provenance for the
 * whole snapshot instead of a fabricated "just now".
 *
 * [storage] and [cpu] are kept for the future Performance Center. Home does not draw them (ADR
 * 0010). [cpuUtilization] is separate from [cpu]: the processor facts are static, the utilization is
 * a measurement that is often unavailable.
 */
data class PerformanceSnapshot(
    val memory: MetricReading<MemoryReading>,
    val battery: MetricReading<BatteryReading>,
    val storage: MetricReading<StorageReading>,
    val cpu: MetricReading<CpuReading>,
    val cpuUtilization: MetricReading<CpuUtilizationReading>,
    val thermal: MetricReading<ThermalStatus>,
    val sampledAt: Instant,
)

/**
 * Reads a device performance overview while somebody observes it.
 *
 * Implementations must read real platform values, never poll in the background, and stop
 * collecting when the flow is cancelled. A failed metric is an [MetricReading.Unavailable] value;
 * the flow itself must not fail for a single unreadable metric.
 */
interface DevicePerformanceRepository {

    /** Fresh snapshots; the first emission happens on collection and repeats only while observed. */
    val snapshot: Flow<PerformanceSnapshot>
}

/** Whole-number percentage of [part] in [total], or `null` when it cannot be computed. */
internal fun percentageOf(part: Long, total: Long): Int? {
    if (total <= 0L || part < 0L) return null
    return ((part.toDouble() / total.toDouble()) * 100.0).toInt().coerceIn(0, 100)
}
