package com.arvex.gaming.core.data.performance

import com.arvex.gaming.core.domain.CpuUtilizationReading
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.MetricUnavailability

/** One `/proc/stat` aggregate sample: idle and total CPU ticks. */
internal data class CpuTicks(val idleTicks: Long, val totalTicks: Long)

/** Reads one aggregate CPU sample, or `null` when the counter file is not readable. */
internal fun interface CpuTicksReader {
    fun read(): CpuTicks?
}

/**
 * System-wide CPU utilization from `/proc/stat`, when the device allows it.
 *
 * **One probe per process.** The first read decides whether the platform permits the file. If it
 * does not, the source remembers that and returns [MetricUnavailability.NOT_SUPPORTED] forever, so a
 * blocked read is never attempted again on every sample. On the verified device the file fails with
 * `EACCES`, so this is the normal path there.
 *
 * **A delta, not a level.** Utilization needs two samples. The first supported read has no interval
 * yet and reports [MetricUnavailability.READ_FAILED]; later reads report the busy share of the
 * interval. A counter that went backwards (for example after a reboot) discards the sample instead
 * of showing a spike.
 *
 * This is whole-device CPU time, including other apps. It is never the ARVEX process share
 * (`Process.getElapsedCpuTime`) and it is never CPU headroom. See ADR 0010.
 */
class CpuUtilizationSource internal constructor(
    private val reader: CpuTicksReader = ProcStatCpuTicksReader(),
) {

    @Volatile
    private var supported: Boolean? = null

    private var previous: CpuTicks? = null

    fun read(): MetricReading<CpuUtilizationReading> {
        if (supported == false) return MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED)

        val current = reader.read()
        if (current == null) {
            supported = false
            previous = null
            return MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED)
        }
        supported = true

        val last = previous
        previous = current
        if (last == null || current.totalTicks <= last.totalTicks) {
            return MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
        }

        val totalDelta = current.totalTicks - last.totalTicks
        val idleDelta = (current.idleTicks - last.idleTicks).coerceIn(0L, totalDelta)
        val percent = (((totalDelta - idleDelta) * 100.0) / totalDelta).toInt().coerceIn(0, 100)
        return MetricReading.Available(CpuUtilizationReading(percent))
    }

    /** Whether the file has been readable so far. `null` means it has not been tried yet. */
    internal val isSupported: Boolean? get() = supported
}

/**
 * Reads the aggregate `cpu` line of `/proc/stat`.
 *
 * Android's SELinux policy denies this file to normal apps, so a failure is expected and handled,
 * never logged as an app error.
 */
internal class ProcStatCpuTicksReader(
    private val file: java.io.File = java.io.File("/proc/stat"),
    private val clockTicks: Long = runCatching {
        android.system.Os.sysconf(android.system.OsConstants._SC_CLK_TCK)
    }.getOrDefault(100L),
) : CpuTicksReader {

    override fun read(): CpuTicks? = try {
        val line = file.bufferedReader().use { reader ->
            generateSequence { reader.readLine() }.firstOrNull { it.startsWith("cpu ") }
        }
        parseAggregateCpuLine(line)
    } catch (error: java.io.IOException) {
        null
    } catch (error: SecurityException) {
        null
    }

    /**
     * `cpu user nice system idle iowait irq softirq steal guest guest_nice`; idle time is
     * `idle + iowait`. Values are clock ticks, which is why the tick rate is read but not used for a
     * percentage: only the ratio matters.
     */
    private fun parseAggregateCpuLine(line: String?): CpuTicks? {
        if (line == null) return null
        val values = line.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
        if (values.size < 5) return null
        val idle = values[3] + values[4]
        val total = values.sum()
        return if (total > 0L) CpuTicks(idleTicks = idle, totalTicks = total) else null
    }
}
