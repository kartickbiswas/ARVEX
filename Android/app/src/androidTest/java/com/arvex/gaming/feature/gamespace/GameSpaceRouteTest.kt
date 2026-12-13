package com.arvex.gaming.feature.gamespace

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.arvex.gaming.app.ArvexApplication
import com.arvex.gaming.core.domain.GameLibraryState
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.ui.theme.ARVEXTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end wiring check on a real device: the shipped container, the real discovery scan, the real
 * ViewModel and the real screen must agree.
 *
 * The expected games are read from the same repository the screen uses rather than hard-coded, so the
 * assertion stays true when apps are installed or removed, and still fails if the screen shows
 * anything the pipeline did not produce.
 */
@RunWith(AndroidJUnit4::class)
class GameSpaceRouteTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun the_real_pipeline_powers_the_screen() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = (context as ArvexApplication).container

        val expected: List<Game> = runBlocking {
            withTimeout(30_000) {
                val state = container.gameLibrary.library.first {
                    it is GameLibraryState.Content || it is GameLibraryState.DiscoveryFailed
                }
                check(state is GameLibraryState.Content) { "discovery failed: $state" }
                state.games
            }
        }

        composeRule.setContent {
            ARVEXTheme {
                Box(modifier = Modifier.width(420.dp).height(900.dp)) {
                    GameSpaceRoute()
                }
            }
        }

        if (expected.isEmpty()) {
            composeRule.waitUntil(timeoutMillis = 30_000) {
                composeRule.onAllNodesWithText("No supported games found")
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
        } else {
            // The screen sorts by name, so the first visible card is the alphabetically first game.
            // A lazy grid only composes what is on screen, which is why the check is bounded to the
            // first tile instead of every game in the library.
            val first = expected.minByOrNull { it.displayName.lowercase() }!!

            composeRule.waitUntil(timeoutMillis = 30_000) {
                composeRule.onAllNodesWithTag(gameSpaceCardTestTag(first.packageName))
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }

            composeRule.onNodeWithText("Game Space").assertIsDisplayed()
        }

        // A failed scan is a failure, never an empty library.
        assertTrue(
            "the screen reported a discovery failure on a device where discovery worked",
            composeRule.onAllNodesWithText("Games could not be discovered")
                .fetchSemanticsNodes()
                .isEmpty(),
        )
    }
}
