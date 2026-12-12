package com.arvex.gaming.feature.portal

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.arvex.gaming.core.designsystem.component.TemporaryDestinationContent
import com.arvex.gaming.navigation.TopLevelDestination
import com.arvex.gaming.ui.theme.ARVEXTheme

/**
 * TEMPORARY destination screen.
 *
 * Exists only to prove the Portal route renders and is reachable. Replace when the real Portal
 * screen lands.
 */
@Composable
fun PortalScreen(modifier: Modifier = Modifier) {
    TemporaryDestinationContent(
        destination = TopLevelDestination.Portal,
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
private fun PortalScreenPreview() {
    ARVEXTheme { PortalScreen() }
}
