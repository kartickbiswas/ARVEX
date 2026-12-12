package com.arvex.gaming.feature.tools

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.arvex.gaming.core.designsystem.component.TemporaryDestinationContent
import com.arvex.gaming.navigation.TopLevelDestination
import com.arvex.gaming.ui.theme.ARVEXTheme

/**
 * TEMPORARY destination screen.
 *
 * Exists only to prove the Tools route renders and is reachable. Replace when the real Tools screen
 * lands.
 */
@Composable
fun ToolsScreen(modifier: Modifier = Modifier) {
    TemporaryDestinationContent(
        destination = TopLevelDestination.Tools,
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
private fun ToolsScreenPreview() {
    ARVEXTheme { ToolsScreen() }
}
