package com.arvex.gaming.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arvex.gaming.R
import com.arvex.gaming.ui.theme.ARVEXTheme
import com.arvex.gaming.ui.theme.ArvexColors
import com.arvex.gaming.ui.theme.ArvexSpacing

/**
 * Honest empty or unavailable state: one glyph, a short reason, and at most one action.
 *
 * It shows no sample games, metrics or offers. The message says how content appears, and the
 * optional action is the single way forward.
 *
 * @param actionLabel visible text of the optional action; shown only with [onActionClick].
 */
@Composable
fun ArvexEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val iconPainter = icon ?: painterResource(R.drawable.arvex_nav_gamepad)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = ArvexSpacing.extraLarge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
    ) {
        Icon(
            painter = iconPainter,
            contentDescription = null,
            tint = ArvexColors.onSurfaceVariant,
            modifier = Modifier.size(ArvexSpacing.huge),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                modifier = Modifier.heightIn(min = ArvexSpacing.minTouchTarget),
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

@Preview(name = "Empty state compact", widthDp = 360, showBackground = true)
@Composable
private fun ArvexEmptyStatePreview() {
    ARVEXTheme {
        ArvexEmptyState(
            title = stringResource(R.string.preview_empty_title),
            message = stringResource(R.string.preview_empty_message),
            actionLabel = stringResource(R.string.preview_empty_action),
            onActionClick = {},
            modifier = Modifier.padding(ArvexSpacing.large),
        )
    }
}
