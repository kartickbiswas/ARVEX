package com.arvex.gaming.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arvex.gaming.R
import com.arvex.gaming.ui.theme.ARVEXTheme
import com.arvex.gaming.ui.theme.ArvexColors
import com.arvex.gaming.ui.theme.ArvexSpacing

/**
 * State of one measured metric.
 *
 * [Available] requires the value, its unit, the source and the sample time, so a value cannot be
 * drawn without provenance. [Unavailable] carries a reason and no value. There is no state with a
 * fabricated, estimated or hardcoded number.
 */
sealed interface ArvexMetricState {
    data class Available(
        val value: String,
        val unit: String,
        val source: String,
        val sampledAt: String,
    ) : ArvexMetricState

    data class Unavailable(val reason: String) : ArvexMetricState
}

/**
 * One verified performance metric: label, value and unit, source, and sample time, or an explicit
 * unavailable state with a reason (Design System §7).
 *
 * The source and sample time are always shown with a value, so a metric can never be read as
 * generic or invented. Nothing is measured here; the caller passes a verified reading.
 */
@Composable
fun ArvexMetricTile(
    label: String,
    state: ArvexMetricState,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ArvexColors.surface,
        shape = RoundedCornerShape(ArvexSpacing.medium),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .padding(ArvexSpacing.large)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (state) {
                is ArvexMetricState.Available -> {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall),
                    ) {
                        Text(
                            text = state.value,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = state.unit,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = ArvexSpacing.extraSmall),
                        )
                    }
                    Text(
                        text = stringResource(R.string.component_metric_source, state.source),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.component_metric_sampled_at, state.sampledAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                is ArvexMetricState.Unavailable -> {
                    Text(
                        text = stringResource(R.string.component_metric_unavailable),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = state.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Preview(name = "Metric available and unavailable", widthDp = 360, showBackground = true)
@Composable
private fun ArvexMetricTilePreview() {
    ARVEXTheme {
        Column(
            modifier = Modifier.padding(ArvexSpacing.large),
            verticalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
        ) {
            ArvexMetricTile(
                label = stringResource(R.string.preview_metric_label),
                state = ArvexMetricState.Available(
                    value = stringResource(R.string.preview_metric_value),
                    unit = stringResource(R.string.preview_metric_unit),
                    source = stringResource(R.string.preview_metric_source),
                    sampledAt = stringResource(R.string.preview_metric_sampled_at),
                ),
            )
            ArvexMetricTile(
                label = stringResource(R.string.preview_metric_label_secondary),
                state = ArvexMetricState.Unavailable(
                    reason = stringResource(R.string.preview_metric_unavailable_reason),
                ),
            )
        }
    }
}
