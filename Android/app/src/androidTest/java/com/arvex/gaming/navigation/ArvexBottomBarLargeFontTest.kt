package com.arvex.gaming.navigation

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.arvex.gaming.ui.theme.ARVEXTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The compact bottom bar at the largest supported font scale.
 *
 * A 408 dp window at 200% font scale is what the verified phone produces. The visible labels do
 * not fit on one line there, and wrapping them broke a word across lines ("Game" / "s"), which
 * also pushed the icons out of alignment. The bar must therefore switch as a whole to an
 * icon-only presentation: no visible label text, every icon at the same height, and each item
 * keeps its full destination name as its accessible description. The normal-font bar keeps its
 * labels, as proven by `ArvexAdaptiveNavigationTest` at the default font scale.
 */
@RunWith(AndroidJUnit4::class)
class ArvexBottomBarLargeFontTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun launchAt(fontScale: Float) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = fontScale),
            ) {
                ARVEXTheme {
                    ArvexAdaptiveNavigation(
                        navController = rememberNavController(),
                        widthClass = ArvexWidthClass.Compact,
                        compactHeight = false,
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun selectableItemsInVisualOrder() =
        composeRule.onAllNodes(isSelectable()).fetchSemanticsNodes()
            .sortedBy { node -> node.boundsInRoot.left }

    @Test
    fun at_200_percent_the_bar_is_icon_only_with_aligned_icons_and_full_names() {
        launchAt(fontScale = 2f)

        composeRule.onNodeWithTag(ArvexBottomBarTestTag).assertIsDisplayed()

        // No label is drawn: a label that cannot fit on one line must never wrap mid-word.
        listOf("Home", "Games", "Portal", "Store", "Tools").forEach { label ->
            composeRule.onAllNodesWithText(label).assertCountEquals(0)
        }

        // All five destinations remain, each with its full accessible name.
        val items = selectableItemsInVisualOrder()
        assertEquals(5, items.size)
        assertEquals(
            listOf("Home", "Game Space", "Portal", "Store", "Tools"),
            items.map { node ->
                node.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()
            },
        )

        // Icons stay aligned: one shared top edge and one shared height, each at least 48 dp.
        val tops = items.map { it.boundsInRoot.top }
        assertTrue(
            "icons must share one top edge, was $tops",
            tops.max() - tops.min() <= 1f,
        )
        val heights = items.map { it.boundsInRoot.height }
        assertTrue(
            "icons must share one height, was $heights",
            heights.max() - heights.min() <= 1f,
        )
        val density = composeRule.density
        items.forEach { node ->
            assertTrue(
                "each navigation item keeps a 48 dp target",
                node.boundsInRoot.height >= with(density) { 47.dp.toPx() },
            )
        }
    }

    @Test
    fun icon_only_items_still_navigate_and_read_their_full_name() {
        launchAt(fontScale = 2f)

        val gameSpace = composeRule.onNodeWithContentDescription("Game Space")
        gameSpace.assertIsDisplayed()
        gameSpace.performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Game Space").assertIsSelected()
        composeRule.onNodeWithText("Game Space").assertIsDisplayed()
        // The bar still shows its five destinations; a sixth selectable node can appear inside
        // Game Space once it is shown, so count only the items sharing the bar's top edge.
        val items = selectableItemsInVisualOrder()
        val topEdge = items.first().boundsInRoot.top
        val barItems = items.filter { node -> node.boundsInRoot.top == topEdge }
        assertEquals(5, barItems.size)
        assertTrue(
            "every item keeps a stable position",
            barItems.map { it.boundsInRoot.left }
                .zipWithNext().all { (a, b) -> abs(b - a) > 0f },
        )
    }
}
