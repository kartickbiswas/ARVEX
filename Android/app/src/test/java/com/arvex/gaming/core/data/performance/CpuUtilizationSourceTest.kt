package com.arvex.gaming.core.data.performance

import com.arvex.gaming.core.domain.CpuUtilizationReading
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.MetricUnavailability
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The system-wide CPU counter is optional. These tests hold the two rules that keep it honest: a
 * blocked file is probed once, and a value only comes from two real samples.
 */
class CpuUtilizationSourceTest {

    @Test
    fun a_blocked_counter_is_probed_once_and_never_retried() {
        var reads = 0
        val source = CpuUtilizationSource {
            reads++
            null
        }

        repeat(5) {
            assertEquals(
                MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
                source.read(),
            )
        }

        assertEquals(1, reads)
        assertEquals(false, source.isSupported)
    }

    @Test
    fun the_first_read_has_no_interval_and_reports_a_failed_reading() {
        val source = CpuUtilizationSource { CpuTicks(idleTicks = 500, totalTicks = 1_000) }

        assertEquals(
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
            source.read(),
        )
    }

    @Test
    fun utilization_is_the_busy_share_of_the_interval() {
        val samples = ArrayDeque(
            listOf(
                CpuTicks(idleTicks = 500, totalTicks = 1_000),
                CpuTicks(idleTicks = 700, totalTicks = 2_000),
                CpuTicks(idleTicks = 1_500, totalTicks = 3_000),
            ),
        )
        val source = CpuUtilizationSource { samples.removeFirst() }

        source.read()

        val first = source.read()
        assertTrue(first is MetricReading.Available)
        assertEquals(80, (first as MetricReading.Available<CpuUtilizationReading>).value.percent)

        val second = source.read()
        assertTrue(second is MetricReading.Available)
        assertEquals(20, (second as MetricReading.Available<CpuUtilizationReading>).value.percent)
    }

    @Test
    fun a_counter_that_went_backwards_discards_the_sample() {
        val samples = ArrayDeque(
            listOf(
                CpuTicks(idleTicks = 500, totalTicks = 1_000),
                CpuTicks(idleTicks = 300, totalTicks = 900),
                CpuTicks(idleTicks = 400, totalTicks = 1_800),
            ),
        )
        val source = CpuUtilizationSource { samples.removeFirst() }

        source.read()

        assertEquals(
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
            source.read(),
        )

        // The bad sample replaced the baseline, so the next good interval works again.
        assertTrue(source.read() is MetricReading.Available)
    }

    @Test
    fun the_aggregate_proc_stat_line_is_parsed_as_idle_and_total_ticks() {
        val file = procStatFile("cpu  100 20 30 800 50 10 5 5 0 0\n")

        val ticks = ProcStatCpuTicksReader(file = file).read()

        // idle = idle + iowait = 800 + 50; total = every counter = 1020.
        assertEquals(CpuTicks(idleTicks = 850, totalTicks = 1_020), ticks)
        file.delete()
    }

    @Test
    fun a_truncated_or_zero_proc_stat_line_is_rejected() {
        val truncated = procStatFile("cpu  100 20\n")
        assertEquals(null, ProcStatCpuTicksReader(file = truncated).read())
        truncated.delete()

        val zero = procStatFile("cpu 0 0 0 0 0\n")
        assertEquals(null, ProcStatCpuTicksReader(file = zero).read())
        zero.delete()
    }

    @Test
    fun a_missing_counter_file_is_not_supported() {
        val missing = File.createTempFile("missing-procstat", ".txt").apply { delete() }

        assertEquals(null, ProcStatCpuTicksReader(file = missing).read())
    }

    private fun procStatFile(content: String): File =
        File.createTempFile("procstat", ".txt").apply { writeText(content) }
}
