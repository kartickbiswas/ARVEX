package com.arvex.gaming.core.data.performance

import com.arvex.gaming.core.domain.BatteryReading
import com.arvex.gaming.core.domain.CpuReading
import com.arvex.gaming.core.domain.MemoryReading
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.MetricUnavailability
import com.arvex.gaming.core.domain.StorageReading
import com.arvex.gaming.core.domain.ThermalStatus
import com.arvex.gaming.core.domain.percentageOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The mapping layer between Android's raw values and the honest domain readings.
 *
 * The repository's platform reads are thin; these pure functions hold the decisions that matter:
 * an unusable pair becomes an explicit unavailability, a missing charging status is not invented,
 * and a battery temperature is only ever a battery temperature.
 */
class DevicePerformanceMappingTest {

    @Test
    fun `memory is available only when Android returns a usable pair`() {
        assertEquals(
            MetricReading.Available(MemoryReading(totalBytes = 8_000L, availableBytes = 2_000L)),
            memoryReading(totalBytes = 8_000L, availableBytes = 2_000L),
        )
        assertEquals(
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
            memoryReading(totalBytes = 8_000L, availableBytes = 9_000L),
        )
        assertEquals(
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
            memoryReading(totalBytes = 0L, availableBytes = 0L),
        )
        assertEquals(
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
            memoryReading(totalBytes = 8_000L, availableBytes = -1L),
        )
    }

    @Test
    fun `memory usage is derived from the reported values`() {
        val reading = MemoryReading(totalBytes = 8_000L, availableBytes = 2_000L)

        assertEquals(6_000L, reading.usedBytes)
        assertEquals(75, reading.usedPercent)
    }

    @Test
    fun `storage uses the same honest range rules`() {
        assertEquals(
            MetricReading.Available(StorageReading(totalBytes = 100L, availableBytes = 25L)),
            storageReading(totalBytes = 100L, availableBytes = 25L),
        )
        assertEquals(
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
            storageReading(totalBytes = 100L, availableBytes = 101L),
        )
        assertEquals(
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
            storageReading(totalBytes = -1L, availableBytes = 0L),
        )
    }

    @Test
    fun `battery parses level, scale, charging state and temperature`() {
        val reading = batteryReading(
            level = 42,
            scale = 100,
            // 2 is BatteryManager.BATTERY_STATUS_CHARGING; the mapping is pure and platform-free.
            status = 2,
            temperatureTenths = 315,
        )

        assertEquals(
            MetricReading.Available(
                BatteryReading(percent = 42, isCharging = true, temperatureCelsius = 31.5f),
            ),
            reading,
        )
    }

    @Test
    fun `battery keeps an unknown charging state instead of inventing discharging`() {
        val reading = batteryReading(level = 50, scale = 100, status = 99, temperatureTenths = null)

        assertEquals(
            MetricReading.Available(
                BatteryReading(percent = 50, isCharging = null, temperatureCelsius = null),
            ),
            reading,
        )
    }

    @Test
    fun `a non-positive battery temperature is unreported, never zero degrees`() {
        val readings = listOf(0, -1).map { temperature ->
            batteryReading(level = 20, scale = 100, status = null, temperatureTenths = temperature)
        }

        readings.forEach { reading ->
            val battery = (reading as MetricReading.Available).value
            assertNull(battery.temperatureCelsius)
        }
    }

    @Test
    fun `an invalid battery level or scale makes the whole reading unavailable`() {
        listOf(
            batteryReading(level = null, scale = 100, status = null, temperatureTenths = null),
            batteryReading(level = 50, scale = null, status = null, temperatureTenths = null),
            batteryReading(level = 50, scale = 0, status = null, temperatureTenths = null),
            batteryReading(level = 101, scale = 100, status = null, temperatureTenths = null),
        ).forEach { reading ->
            assertEquals(
                MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
                reading,
            )
        }
    }

    @Test
    fun `processor facts require a positive logical processor count`() {
        assertEquals(
            MetricReading.Available(CpuReading(logicalProcessors = 8, supportedAbis = listOf("arm64-v8a"))),
            cpuReading(logicalProcessors = 8, supportedAbis = listOf("arm64-v8a")),
        )
        assertEquals(
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
            cpuReading(logicalProcessors = 0, supportedAbis = emptyList()),
        )
    }

    @Test
    fun `thermal status maps every Android severity and rejects unknown values`() {
        // These are Android's published thermal severity values, including the shutdown value that
        // has no constant on older API levels.
        val expected = mapOf(
            0 to ThermalStatus.NONE,
            1 to ThermalStatus.LIGHT,
            2 to ThermalStatus.MODERATE,
            3 to ThermalStatus.SEVERE,
            4 to ThermalStatus.CRITICAL,
            5 to ThermalStatus.EMERGENCY,
            6 to ThermalStatus.SHUTDOWN,
        )

        expected.forEach { (platformValue, status) ->
            assertEquals(MetricReading.Available(status), thermalReading(platformValue))
        }
        assertEquals(
            MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
            thermalReading(null),
        )
        assertEquals(
            MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
            thermalReading(Int.MAX_VALUE),
        )
    }

    @Test
    fun `percentage rounds down and never reports an impossible share`() {
        assertEquals(0, percentageOf(part = 0, total = 100))
        assertEquals(99, percentageOf(part = 99, total = 100))
        assertEquals(100, percentageOf(part = 100, total = 100))
        assertNull(percentageOf(part = 1, total = 0))
        assertNull(percentageOf(part = -1, total = 100))
    }
}
