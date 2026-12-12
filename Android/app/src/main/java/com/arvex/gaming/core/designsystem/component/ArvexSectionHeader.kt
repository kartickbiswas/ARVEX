package com.arvex.gaming.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.arvex.gaming.R
import com.arvex.gaming.ui.theme.ARVEXTheme
import com.arvex.gaming.ui.theme.ArvexColors
import com.arvex.gaming.ui.theme.ArvexSpacing

/**
 * A Home or feature section heading: title, optional supporting text, and an optional text action.
 *
 * There is no card and no divider: hierarchy comes from type and spacing (Design System §7). The
 * title is marked as a heading so screen readers can jump between sections.
 *
 * @param actionLabel visible text of the optional action; the action is shown only when both
 *   [actionLabel] and [onActionClick] are set.
 */
@Composable
fun ArvexSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) { heading() },
            verticalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (supportingText != null) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (actionLabel != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                contentPadding = PaddingValues(
                    horizontal = ArvexSpacing.medium,
                    vertical = ArvexSpacing.small,
                ),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = ArvexColors.accentText,
                )
            }
        }
    }
}

@Preview(name = "Section header compact", widthDp = 360, showBackground = true)
@Composable
private fun ArvexSectionHeaderPreview() {
    ARVEXTheme {
        ArvexSectionHeader(
            title = stringResource(R.string.preview_section_discover),
            supportingText = stringResource(R.string.preview_section_supporting),
            actionLabel = stringResource(R.string.preview_section_action),
            onActionClick = {},
            modifier = Modifier.padding(ArvexSpacing.large),
        )
    }
}
