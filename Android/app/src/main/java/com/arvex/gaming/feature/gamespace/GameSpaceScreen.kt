package com.arvex.gaming.feature.gamespace

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.arvex.gaming.core.designsystem.component.TemporaryDestinationContent
import com.arvex.gaming.navigation.TopLevelDestination
import com.arvex.gaming.ui.theme.ARVEXTheme

/**
 * TEMPORARY destination screen.
 *
 * Exists only to prove the Game Space route renders and is reachable. Replace when the real Game
 * Space screen lands.
 */
@Composable
fun GameSpaceScreen(modifier: Modifier = Modifier) {
    TemporaryDestinationContent(
        destination = TopLevelDestination.GameSpace,
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
private fun GameSpaceScreenPreview() {
    ARVEXTheme { GameSpaceScreen() }
}
