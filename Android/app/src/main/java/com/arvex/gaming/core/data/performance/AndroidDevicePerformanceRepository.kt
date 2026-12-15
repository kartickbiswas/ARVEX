package com.arvex.gaming.core.data.performance

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.StatFs
import androidx.core.content.ContextCompat
import com.arvex.gaming.core.domain.BatteryReading
import com.arvex.gaming.core.domain.CpuReading
import com.arvex.gaming.core.domain.DevicePerformanceRepository
import com.arvex.gaming.core.domain.MemoryReading
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.MetricUnavailability
import com.arvex.gaming.core.domain.PerformanceSnapshot
import com.arvex.gaming.core.domain.StorageReading
import com.arvex.gaming.core.domain.ThermalStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * Reads the real Android metrics used by Home's performance overview.
 *
 * **No privileged access and no new permission.** Memory comes from [ActivityManager.MemoryInfo],
 * storage from [StatFs] on the volume that holds ARVEX, battery from the sticky
 * `ACTION_BATTERY_CHANGED` broadcast, processors from [Build], and thermal severity from
 * [PowerManager.currentThermalStatus].
 *
 * **Foreground-only work.** The flow registers a battery receiver and emits immediately, then
 * re-reads the non-event metrics on a conservative interval. Everything is cancelled when the last
 * collector goes away, so Home leaving the foreground stops the work; nothing polls in the
 * background.
 *
 * **CPU utilization is capability-aware.** It comes from [CpuUtilizationSource], which probes
 * `/proc/stat` once per process. Android normally denies that file, so the reading is unavailable
 * and the probe is not repeated. The ARVEX process's own CPU time is never used as a substitute, and
 * CPU headroom is never presented as utilization. There is no GPU temperature or FPS source at all,
 * so none is invented.
 *
 * Individual read failures become [MetricReading.Unavailable] values and never fail the flow.
 */
class AndroidDevicePerformanceRepository(
    context: Context,
    private val refreshIntervalMillis: Long = DEFAULT_REFRESH_INTERVAL_MILLIS,
    private val cpuUtilizationSource: CpuUtilizationSource = CpuUtilizationSource(),
) : DevicePerformanceRepository {

    private val appContext = context.applicationContext
    private val activityManager: ActivityManager? =
        appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    private val powerManager: PowerManager? =
        appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager

    override val snapshot: Flow<PerformanceSnapshot> = channelFlow {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receivingContext: Context?, intent: Intent?) {
                trySend(readSnapshot(intent))
            }
        }
        ContextCompat.registerReceiver(
            appContext,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        // An immediate snapshot makes the section useful before the first interval elapses.
        launch {
            while (isActive) {
                trySend(readSnapshot(currentBatteryIntent()))
                delay(refreshIntervalMillis)
            }
        }

        awaitClose { appContext.unregisterReceiver(receiver) }
    }

    private fun currentBatteryIntent(): Intent? =
        try {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (error: RuntimeException) {
            null
        }

    private fun readSnapshot(batteryIntent: Intent?): PerformanceSnapshot = PerformanceSnapshot(
        memory = readMemory(),
        battery = readBattery(batteryIntent),
        storage = readStorage(),
        cpu = readCpu(),
        cpuUtilization = cpuUtilizationSource.read(),
        thermal = readThermal(),
        sampledAt = Instant.now(),
    )

    private fun readMemory(): MetricReading<MemoryReading> = try {
        val manager = activityManager
            ?: return MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED)
        val info = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        memoryReading(info.totalMem, info.availMem)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: RuntimeException) {
        MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
    }

    private fun readBattery(intent: Intent?): MetricReading<BatteryReading> =
        if (intent == null) {
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
        } else {
            batteryReading(
                level = intent.intExtraOrNull(BatteryManager.EXTRA_LEVEL),
                scale = intent.intExtraOrNull(BatteryManager.EXTRA_SCALE),
                status = intent.intExtraOrNull(BatteryManager.EXTRA_STATUS),
                temperatureTenths = intent.intExtraOrNull(BatteryManager.EXTRA_TEMPERATURE),
            )
        }

    private fun readStorage(): MetricReading<StorageReading> = try {
        val stat = StatFs(appContext.filesDir.absolutePath)
        storageReading(
            totalBytes = stat.blockCountLong * stat.blockSizeLong,
            availableBytes = stat.availableBlocksLong * stat.blockSizeLong,
        )
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: RuntimeException) {
        MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
    }

    private fun readCpu(): MetricReading<CpuReading> = try {
        cpuReading(
            logicalProcessors = Runtime.getRuntime().availableProcessors(),
            supportedAbis = Build.SUPPORTED_ABIS.toList(),
        )
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: RuntimeException) {
        MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
    }

    private fun readThermal(): MetricReading<ThermalStatus> = try {
        val status = powerManager?.currentThermalStatus
        thermalReading(status)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: RuntimeException) {
        MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
    }

    private fun Intent.intExtraOrNull(key: String): Int? =
        if (hasExtra(key)) getIntExtra(key, INVALID_INT) else null

    companion object {
        /** Conservative foreground refresh; battery changes still arrive as broadcasts. */
        const val DEFAULT_REFRESH_INTERVAL_MILLIS: Long = 15_000L

        private const val INVALID_INT = Int.MIN_VALUE
    }
}

/** Highest thermal severity; the platform constant is not available on every supported API level. */
private const val THERMAL_STATUS_SHUTDOWN_VALUE = 6

/** Whole-device memory, or an honest reason when Android returned an unusable pair. */
internal fun memoryReading(totalBytes: Long, availableBytes: Long): MetricReading<MemoryReading> =
    if (totalBytes > 0 && availableBytes in 0..totalBytes) {
        MetricReading.Available(MemoryReading(totalBytes, availableBytes))
    } else {
        MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
    }

/** Internal volume capacity, or an honest reason when the filesystem returned unusable values. */
internal fun storageReading(
    totalBytes: Long,
    availableBytes: Long,
): MetricReading<StorageReading> =
    if (totalBytes > 0 && availableBytes in 0..totalBytes) {
        MetricReading.Available(StorageReading(totalBytes, availableBytes))
    } else {
        MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
    }

/**
 * Parses the sticky battery broadcast.
 *
 * A missing or invalid level/scale makes the whole reading unavailable. A missing charging status
 * stays `null` instead of pretending the device is discharging, and a non-positive temperature is
 * treated as "not reported" rather than as a real 0 °C battery.
 */
internal fun batteryReading(
    level: Int?,
    scale: Int?,
    status: Int?,
    temperatureTenths: Int?,
): MetricReading<BatteryReading> {
    if (level == null || scale == null || scale <= 0 || level !in 0..scale) {
        return MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
    }
    val percent = ((level.toDouble() / scale.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    val isCharging = when (status) {
        BatteryManager.BATTERY_STATUS_CHARGING,
        BatteryManager.BATTERY_STATUS_FULL,
        -> true

        BatteryManager.BATTERY_STATUS_DISCHARGING,
        BatteryManager.BATTERY_STATUS_NOT_CHARGING,
        -> false

        else -> null
    }
    val temperature = temperatureTenths
        ?.takeIf { it > 0 }
        ?.let { it / 10f }

    return MetricReading.Available(
        BatteryReading(
            percent = percent,
            isCharging = isCharging,
            temperatureCelsius = temperature,
        ),
    )
}

/** Processor facts, or an honest reason when Android reported no usable processor count. */
internal fun cpuReading(
    logicalProcessors: Int,
    supportedAbis: List<String>,
): MetricReading<CpuReading> =
    if (logicalProcessors > 0) {
        MetricReading.Available(
            CpuReading(
                logicalProcessors = logicalProcessors,
                supportedAbis = supportedAbis,
            ),
        )
    } else {
        MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
    }

/**
 * Maps `PowerManager.currentThermalStatus` to the domain enum.
 *
 * The numeric shutdown value is used for the highest severity because the constant itself is not
 * available on every supported API level. Unknown values are unsupported, never coerced to "none".
 */
internal fun thermalReading(status: Int?): MetricReading<ThermalStatus> = when (status) {
    null -> MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED)
    PowerManager.THERMAL_STATUS_NONE -> MetricReading.Available(ThermalStatus.NONE)
    PowerManager.THERMAL_STATUS_LIGHT -> MetricReading.Available(ThermalStatus.LIGHT)
    PowerManager.THERMAL_STATUS_MODERATE -> MetricReading.Available(ThermalStatus.MODERATE)
    PowerManager.THERMAL_STATUS_SEVERE -> MetricReading.Available(ThermalStatus.SEVERE)
    PowerManager.THERMAL_STATUS_CRITICAL -> MetricReading.Available(ThermalStatus.CRITICAL)
    PowerManager.THERMAL_STATUS_EMERGENCY -> MetricReading.Available(ThermalStatus.EMERGENCY)
    THERMAL_STATUS_SHUTDOWN_VALUE -> MetricReading.Available(ThermalStatus.SHUTDOWN)

    else -> MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED)
}
