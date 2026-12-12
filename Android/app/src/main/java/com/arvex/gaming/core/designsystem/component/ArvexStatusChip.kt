package com.arvex.gaming.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arvex.gaming.R
import com.arvex.gaming.ui.theme.ARVEXTheme
import com.arvex.gaming.ui.theme.ArvexColors
import com.arvex.gaming.ui.theme.ArvexSpacing

/** Meaning of a status chip; the tone selects the approved status color. */
enum class ArvexStatusTone {
    Neutral,
    Success,
    Warning,
    Error,
}

/**
 * A compact status label: short text, an optional icon, and a semantic tone color.
 *
 * The label is always drawn, so the status is understandable without color (Design System §3.3,
 * §7). The chip is not interactive.
 *
 * @param icon optional glyph that repeats the meaning, for example a check for Success.
 */
@Composable
fun ArvexStatusChip(
    label: String,
    modifier: Modifier = Modifier,
    tone: ArvexStatusTone = ArvexStatusTone.Neutral,
    icon: Painter? = null,
) {
    val toneColor = tone.color()
    Row(
        modifier = modifier
            .background(color = ArvexColors.surfaceElevated, shape = CircleShape)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = ArvexSpacing.medium, vertical = ArvexSpacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall),
    ) {
        if (icon != null) {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = toneColor,
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = toneColor,
        )
    }
}

/** Approved status color for a tone; never used without the chip label. */
internal fun ArvexStatusTone.color(): Color = when (this) {
    ArvexStatusTone.Neutral -> ArvexColors.onSurfaceVariant
    ArvexStatusTone.Success -> ArvexColors.success
    ArvexStatusTone.Warning -> ArvexColors.warning
    ArvexStatusTone.Error -> ArvexColors.error
}

@Preview(name = "Status chips", showBackground = true)
@Composable
private fun ArvexStatusChipPreview() {
    ARVEXTheme {
        Row(
            modifier = Modifier.padding(ArvexSpacing.large),
            horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
        ) {
            ArvexStatusChip(
                label = stringResource(R.string.preview_status_available),
                tone = ArvexStatusTone.Success,
                icon = painterResource(R.drawable.arvex_nav_gamepad),
            )
            ArvexStatusChip(
                label = stringResource(R.string.preview_status_limited),
                tone = ArvexStatusTone.Warning,
            )
            ArvexStatusChip(
                label = stringResource(R.string.preview_status_unavailable),
                tone = ArvexStatusTone.Error,
            )
        }
    }
}
