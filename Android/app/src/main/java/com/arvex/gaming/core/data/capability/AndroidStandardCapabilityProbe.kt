package com.arvex.gaming.core.data.capability

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import com.arvex.gaming.core.data.performance.batteryReading
import com.arvex.gaming.core.data.performance.thermalReading
import com.arvex.gaming.core.domain.BatteryReading
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.MetricUnavailability
import com.arvex.gaming.core.domain.ThermalStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Standard-API reads for capabilities that are not part of [com.arvex.gaming.core.domain.capability.DeviceInfo].
 *
 * Kept behind an interface so the detector can be tested with deterministic fakes and without
 * Android framework classes. All reads use only public, unprivileged APIs and request no permission.
 */
interface StandardCapabilityProbe {
    /** Battery reading from the sticky broadcast; [MetricReading.Unavailable] when it cannot be read. */
    suspend fun batteryInfo(): MetricReading<BatteryReading>

    /** Thermal severity from PowerManager; [MetricReading.Unavailable] carries the reason. */
    suspend fun thermalStatus(): MetricReading<ThermalStatus>

    /** Connected input device names, or `null` when the InputManager service is unavailable. */
    suspend fun inputDeviceNames(): List<String>?
}

/** Android implementation of [StandardCapabilityProbe]. It declares and requests nothing. */
class AndroidStandardCapabilityProbe(
    context: Context,
) : StandardCapabilityProbe {

    private val appContext: Context = context.applicationContext

    override suspend fun batteryInfo(): MetricReading<BatteryReading> = withContext(Dispatchers.Default) {
        try {
            val intent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                ?: return@withContext MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
            batteryReading(
                level = intent.intExtraOrNull(BatteryManager.EXTRA_LEVEL),
                scale = intent.intExtraOrNull(BatteryManager.EXTRA_SCALE),
                status = intent.intExtraOrNull(BatteryManager.EXTRA_STATUS),
                temperatureTenths = intent.intExtraOrNull(BatteryManager.EXTRA_TEMPERATURE),
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: RuntimeException) {
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
        }
    }

    override suspend fun thermalStatus(): MetricReading<ThermalStatus> = withContext(Dispatchers.Default) {
        try {
            val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
                ?: return@withContext MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
            thermalReading(powerManager.currentThermalStatus)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: RuntimeException) {
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
        }
    }

    override suspend fun inputDeviceNames(): List<String>? = withContext(Dispatchers.Default) {
        try {
            val inputManager = appContext.getSystemService(Context.INPUT_SERVICE) as? android.hardware.input.InputManager
                ?: return@withContext null
            inputManager.inputDeviceIds.toList().mapNotNull { id -> inputManager.getInputDevice(id)?.name }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: RuntimeException) {
            null
        }
    }

    private fun Intent.intExtraOrNull(key: String): Int? =
        if (hasExtra(key)) getIntExtra(key, INVALID_INT) else null

    private companion object {
        const val INVALID_INT = Int.MIN_VALUE
    }
}
