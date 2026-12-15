package com.arvex.gaming.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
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
 * The action's text sits on the title's first line so "View all" reads as part of the heading. The
 * action keeps its 48 dp touch target without making the heading row taller than the title
 * column: the target is allowed to extend below the row (drawn, but not measured), so every
 * section keeps the same heading-to-content gap whether it has an action or not. The action is
 * shown only when both [actionLabel] and [onActionClick] are set.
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
            Box(
                modifier = Modifier
                    // The target reaches below the measured row when the title is short, so the
                    // heading height (and with it the heading-to-content gap) stays the same as a
                    // heading without an action.
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, 0) {
                            placeable.placeRelative(0, 0)
                        }
                    }
                    .heightIn(min = ArvexSpacing.minTouchTarget)
                    .clip(RoundedCornerShape(ArvexSpacing.small))
                    .clickable(role = Role.Button, onClick = onActionClick)
                    .padding(
                        horizontal = ArvexSpacing.small,
                        vertical = 2.dp,
                    ),
                contentAlignment = Alignment.TopStart,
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
