package com.arvex.gaming.feature.store

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.arvex.gaming.core.designsystem.component.TemporaryDestinationContent
import com.arvex.gaming.navigation.TopLevelDestination
import com.arvex.gaming.ui.theme.ARVEXTheme

/**
 * TEMPORARY destination screen.
 *
 * Exists only to prove the Store route renders and is reachable. Replace when the real Store screen
 * lands; no products, prices or offers are shown, per the approved Store scope.
 */
@Composable
fun StoreScreen(modifier: Modifier = Modifier) {
    TemporaryDestinationContent(
        destination = TopLevelDestination.Store,
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
private fun StoreScreenPreview() {
    ARVEXTheme { StoreScreen() }
}
