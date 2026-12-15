package com.arvex.gaming.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.arvex.gaming.R
import com.arvex.gaming.core.domain.BatteryReading
import com.arvex.gaming.core.domain.CpuUtilizationReading
import com.arvex.gaming.core.domain.MemoryReading
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.MetricUnavailability
import com.arvex.gaming.core.domain.PerformanceSnapshot
import com.arvex.gaming.core.domain.ThermalStatus
import com.arvex.gaming.ui.theme.ArvexColors
import com.arvex.gaming.ui.theme.ArvexSpacing
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Stable hook for the performance details dialog. */
internal const val HomePerformanceDetailsTestTag: String = "arvex.home.performance_details"

/** Stable hook for the measured metric cards grid. */
internal const val HomePerformanceMetricsTestTag: String = "arvex.home.performance.metrics"

/** Built per call so a locale change never leaves the dialog on a stale format. */
private fun sampledAtFormatter(): DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

/**
 * Performance Overview: a compact dashboard of the values Android really reported, plus the
 * Performance Center entry.
 *
 * Nothing here is estimated. A metric that this device or Android version cannot provide says so,
 * and the longer explanation lives in the details dialog instead of taking Home's vertical space.
 *
 * @param onShowDetails opens that dialog; the header action owns the touch target.
 */
@Composable
internal fun PerformanceOverviewSection(
    state: HomePerformanceState,
    columns: Int,
    onShowDetails: () -> Unit,
) {
    HomeSection(
        title = stringResource(R.string.home_section_performance),
        actionLabel = stringResource(R.string.home_section_performance_action),
        onActionClick = onShowDetails,
        modifier = Modifier.testTag(HomePerformanceTestTag),
    ) {
        when (state) {
            HomePerformanceState.Loading -> HomeNotice(
                message = stringResource(R.string.home_performance_loading),
            )

            HomePerformanceState.Failed -> HomeNotice(
                title = stringResource(R.string.home_performance_failed_title),
                message = stringResource(R.string.home_performance_failed_message),
            )

            is HomePerformanceState.Content -> PerformanceMetrics(state.snapshot, columns)
        }

        PerformanceCenterEntry()
    }
}

/**
 * The measured cards, in one grid.
 *
 * Memory, battery, battery temperature and thermal status are always attempted, so the first four
 * cards form two aligned pairs on a phone. CPU utilization joins them only when a readable
 * system-wide counter exists; otherwise one compact line says it is unavailable, and no empty card
 * is reserved.
 */
@Composable
private fun PerformanceMetrics(snapshot: PerformanceSnapshot, columns: Int) {
    val cpuUtilization = snapshot.cpuUtilization
    val cards = buildList<@Composable (Modifier) -> Unit> {
        add { modifier -> MemoryMetric(snapshot.memory, modifier) }
        add { modifier -> BatteryMetric(snapshot.battery, modifier) }
        add { modifier -> TemperatureMetric(snapshot.battery, modifier) }
        add { modifier -> ThermalMetric(snapshot.thermal, modifier) }
        if (cpuUtilization is MetricReading.Available) {
            add { modifier -> CpuUsageMetric(cpuUtilization, modifier) }
        }
    }
    val effectiveColumns = columns.coerceIn(1, cards.size)

    Column(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .testTag(HomePerformanceMetricsTestTag),
        verticalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
    ) {
        cards.chunked(effectiveColumns).forEach { rowCards ->
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
            ) {
                rowCards.forEach { card -> card(Modifier.weight(1f).fillMaxHeight()) }
                if (rowCards.size < effectiveColumns) {
                    repeat(effectiveColumns - rowCards.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
        if (cpuUtilization is MetricReading.Unavailable) {
            CpuUnavailableNote(cpuUtilization.reason)
        }
    }
}

/** One compact metric card: icon, label and big value, optional progress, one detail line. */
@Composable
private fun CompactMetricCard(
    label: String,
    iconRes: Int,
    value: String?,
    detail: String?,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    unavailableReason: String? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ArvexColors.surface,
        shape = RoundedCornerShape(ArvexSpacing.medium),
    ) {
        Column(
            modifier = Modifier.padding(ArvexSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall),
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = ArvexColors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = ArvexColors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (unavailableReason != null) {
                Text(
                    text = stringResource(R.string.component_metric_unavailable),
                    style = MaterialTheme.typography.titleSmall,
                    color = ArvexColors.onSurface,
                )
                Text(
                    text = unavailableReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = ArvexColors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = value.orEmpty(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = ArvexColors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (progress != null) {
                    MetricProgress(progress)
                }
                if (detail != null) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = ArvexColors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * A plain crimson progress bar with no endpoint markers.
 *
 * It is drawn from two boxes instead of the Material indicator so there is no trailing stop dot and
 * no animation cost on a screen that refreshes every 15 s.
 */
@Composable
private fun MetricProgress(progress: Float) {
    val fraction = progress.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(ArvexColors.surfaceElevated),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .background(ArvexColors.accentText),
        )
    }
}

@Composable
private fun unavailableReason(reason: MetricUnavailability): String = stringResource(
    when (reason) {
        MetricUnavailability.NOT_SUPPORTED -> R.string.home_metric_not_supported
        MetricUnavailability.READ_FAILED -> R.string.home_metric_read_failed
    },
)

@Composable
private fun MemoryMetric(reading: MetricReading<MemoryReading>, modifier: Modifier = Modifier) {
    when (reading) {
        is MetricReading.Available -> {
            val memory = reading.value
            val percent = memory.usedPercent
            CompactMetricCard(
                label = stringResource(R.string.home_metric_memory),
                iconRes = R.drawable.arvex_icon_memory,
                value = percent?.let { stringResource(R.string.home_metric_percent_used_value, it) }
                    .orEmpty(),
                detail = stringResource(
                    R.string.home_metric_memory_detail,
                    formatGigabytes(memory.usedBytes),
                    formatGigabytes(memory.totalBytes),
                ),
                modifier = modifier,
                progress = percent?.let { it / 100f },
            )
        }

        is MetricReading.Unavailable -> CompactMetricCard(
            label = stringResource(R.string.home_metric_memory),
            iconRes = R.drawable.arvex_icon_memory,
            value = null,
            detail = null,
            modifier = modifier,
            unavailableReason = unavailableReason(reading.reason),
        )
    }
}

@Composable
private fun BatteryMetric(reading: MetricReading<BatteryReading>, modifier: Modifier = Modifier) {
    when (reading) {
        is MetricReading.Available -> {
            val battery = reading.value
            val stateLabel = stringResource(
                when (battery.isCharging) {
                    true -> R.string.home_battery_charging
                    false -> R.string.home_battery_not_charging
                    null -> R.string.home_battery_charging_unknown
                },
            )
            CompactMetricCard(
                label = stringResource(R.string.home_metric_battery),
                iconRes = R.drawable.arvex_icon_battery,
                value = stringResource(R.string.home_metric_percent_value, battery.percent),
                detail = stateLabel,
                modifier = modifier,
                progress = battery.percent / 100f,
            )
        }

        is MetricReading.Unavailable -> CompactMetricCard(
            label = stringResource(R.string.home_metric_battery),
            iconRes = R.drawable.arvex_icon_battery,
            value = null,
            detail = null,
            modifier = modifier,
            unavailableReason = unavailableReason(reading.reason),
        )
    }
}

/**
 * Battery temperature as its own card, so it can never be read as a CPU or GPU temperature.
 *
 * The label says "Battery temperature", the value carries the °C unit, and an unknown reading is
 * reported as unavailable rather than as a zero.
 */
@Composable
private fun TemperatureMetric(
    reading: MetricReading<BatteryReading>,
    modifier: Modifier = Modifier,
) {
    val temperature = (reading as? MetricReading.Available)?.value?.temperatureCelsius
    when {
        reading is MetricReading.Unavailable -> CompactMetricCard(
            label = stringResource(R.string.home_metric_temperature),
            iconRes = R.drawable.arvex_icon_thermal,
            value = null,
            detail = null,
            modifier = modifier,
            unavailableReason = unavailableReason(reading.reason),
        )

        temperature == null -> CompactMetricCard(
            label = stringResource(R.string.home_metric_temperature),
            iconRes = R.drawable.arvex_icon_thermal,
            value = stringResource(R.string.component_metric_unavailable),
            detail = stringResource(R.string.home_metric_temperature_detail),
            modifier = modifier,
        )

        else -> CompactMetricCard(
            label = stringResource(R.string.home_metric_temperature),
            iconRes = R.drawable.arvex_icon_thermal,
            value = stringResource(
                R.string.home_metric_temperature_value,
                String.format(Locale.getDefault(), "%.1f", temperature),
            ),
            detail = stringResource(R.string.home_metric_temperature_detail),
            modifier = modifier,
        )
    }
}

/**
 * Android's thermal severity.
 *
 * The value is a severity word, never a temperature, so the card cannot be mistaken for a reading in
 * °C. The detail line names it as Android's own severity level.
 */
@Composable
private fun ThermalMetric(
    reading: MetricReading<ThermalStatus>,
    modifier: Modifier = Modifier,
) {
    when (reading) {
        is MetricReading.Available -> CompactMetricCard(
            label = stringResource(R.string.home_metric_thermal),
            iconRes = R.drawable.arvex_icon_thermal_status,
            value = stringResource(reading.value.labelRes()),
            detail = stringResource(R.string.home_metric_thermal_detail),
            modifier = modifier,
        )

        is MetricReading.Unavailable -> CompactMetricCard(
            label = stringResource(R.string.home_metric_thermal),
            iconRes = R.drawable.arvex_icon_thermal_status,
            value = null,
            detail = null,
            modifier = modifier,
            unavailableReason = unavailableReason(reading.reason),
        )
    }
}

/** System-wide CPU utilization, only ever drawn when a real counter was readable. */
@Composable
private fun CpuUsageMetric(
    reading: MetricReading.Available<CpuUtilizationReading>,
    modifier: Modifier = Modifier,
) {
    CompactMetricCard(
        label = stringResource(R.string.home_metric_cpu_usage),
        iconRes = R.drawable.arvex_icon_cpu,
        value = stringResource(R.string.home_metric_percent_used_value, reading.value.percent),
        detail = stringResource(R.string.home_metric_cpu_usage_detail),
        modifier = modifier,
        progress = reading.value.percent / 100f,
    )
}

/** One compact line: the CPU card is not drawn, and the reason is in the details dialog. */
@Composable
private fun CpuUnavailableNote(reason: MetricUnavailability) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(HomeCpuUnavailableTestTag),
        itemVerticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
        verticalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
        ) {
            Icon(
                painter = painterResource(R.drawable.arvex_icon_cpu),
                contentDescription = null,
                tint = ArvexColors.textDisabled,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(R.string.home_metric_cpu_usage),
                style = MaterialTheme.typography.labelMedium,
                color = ArvexColors.onSurfaceVariant,
            )
        }
        Text(
            text = if (reason == MetricUnavailability.NOT_SUPPORTED) {
                stringResource(R.string.home_metric_cpu_unavailable_short)
            } else {
                stringResource(R.string.home_metric_read_failed)
            },
            style = MaterialTheme.typography.bodySmall,
            color = ArvexColors.textDisabled,
        )
    }
}

/**
 * Plain wording for one Android thermal severity, as shown on the Home card.
 *
 * The card avoids Android's severity names so a normal reader does not have to guess what
 * "Light" or "Severe" means. The original Android name stays in the details dialog.
 */
internal fun ThermalStatus.labelRes(): Int = when (this) {
    ThermalStatus.NONE -> R.string.home_thermal_none
    ThermalStatus.LIGHT -> R.string.home_thermal_light
    ThermalStatus.MODERATE -> R.string.home_thermal_moderate
    ThermalStatus.SEVERE -> R.string.home_thermal_severe
    ThermalStatus.CRITICAL -> R.string.home_thermal_critical
    ThermalStatus.EMERGENCY -> R.string.home_thermal_emergency
    ThermalStatus.SHUTDOWN -> R.string.home_thermal_shutdown
}

/** Android's own severity name, kept in the details dialog. */
internal fun ThermalStatus.androidLabelRes(): Int = when (this) {
    ThermalStatus.NONE -> R.string.home_thermal_android_none
    ThermalStatus.LIGHT -> R.string.home_thermal_android_light
    ThermalStatus.MODERATE -> R.string.home_thermal_android_moderate
    ThermalStatus.SEVERE -> R.string.home_thermal_android_severe
    ThermalStatus.CRITICAL -> R.string.home_thermal_android_critical
    ThermalStatus.EMERGENCY -> R.string.home_thermal_android_emergency
    ThermalStatus.SHUTDOWN -> R.string.home_thermal_android_shutdown
}

/**
 * The Performance Center entry.
 *
 * It is one calm row, not a card with a button: the module is not built yet, so it must not look
 * interactive or promise a destination. The "Coming soon" wording is plain text for that reason.
 */
@Composable
private fun PerformanceCenterEntry() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(HomePerformanceCenterTestTag),
        color = ArvexColors.surface,
        shape = RoundedCornerShape(ArvexSpacing.medium),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = ArvexSpacing.medium,
                vertical = ArvexSpacing.small,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
        ) {
            Icon(
                painter = painterResource(R.drawable.arvex_icon_cpu),
                contentDescription = null,
                tint = ArvexColors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.home_performance_center_title),
                style = MaterialTheme.typography.titleSmall,
                color = ArvexColors.onBackground,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.height(ArvexSpacing.none))
            Text(
                text = stringResource(R.string.home_performance_center_status),
                style = MaterialTheme.typography.labelMedium,
                color = ArvexColors.onSurfaceVariant,
            )
        }
    }
}

/**
 * The details dialog.
 *
 * It holds what the compact cards leave out: how often the values refresh, what each one measures,
 * why CPU utilization may be missing, and when the snapshot was taken. Screen readers get the same
 * text as one dialog, and the Close button is the only action.
 *
 * The thermal line keeps Android's own severity name, because the Home card shows a plain wording
 * for the same level.
 */
@Composable
internal fun PerformanceDetailsDialog(
    snapshot: PerformanceSnapshot?,
    onDismiss: () -> Unit,
) {
    val cpuUnavailable = snapshot?.cpuUtilization is MetricReading.Unavailable
    val cpuReadFailed = (snapshot?.cpuUtilization as? MetricReading.Unavailable)?.reason ==
        MetricUnavailability.READ_FAILED
    val thermal = (snapshot?.thermal as? MetricReading.Available)?.value
    val sampledAt = snapshot?.sampledAt?.atZone(ZoneId.systemDefault())?.format(sampledAtFormatter())

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(HomePerformanceDetailsTestTag),
        title = { Text(text = stringResource(R.string.home_performance_details_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(ArvexSpacing.small)) {
                Text(
                    text = stringResource(R.string.home_performance_details_summary),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.home_performance_details_memory),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = stringResource(R.string.home_performance_details_battery),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (thermal != null) {
                    Text(
                        text = stringResource(thermal.androidLabelRes()),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text(
                    text = when {
                        cpuReadFailed -> stringResource(R.string.home_metric_read_failed)
                        cpuUnavailable -> stringResource(R.string.home_metric_cpu_usage_unavailable)
                        else -> stringResource(R.string.home_performance_details_cpu_available)
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
                if (sampledAt != null) {
                    Text(
                        text = stringResource(R.string.home_performance_details_sampled, sampledAt),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.home_performance_details_close),
                    color = ArvexColors.accentText,
                    modifier = Modifier.heightIn(min = ArvexSpacing.minTouchTarget),
                )
            }
        },
        containerColor = ArvexColors.surfaceElevated,
    )
}
