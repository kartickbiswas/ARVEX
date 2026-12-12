package com.arvex.gaming.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.arvex.gaming.navigation.TopLevelDestination

/**
 * TEMPORARY placeholder used by the destination screens until each real screen is built.
 *
 * It shows only the destination's approved label, centred on the themed background, so navigation
 * can be verified end to end without inventing feature content. Delete this component once the five
 * destinations have real screens.
 */
@Composable
fun TemporaryDestinationContent(
    destination: TopLevelDestination,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(destination.labelRes),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(24.dp),
        )
    }
}
