package com.arvex.gaming.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.arvex.gaming.ui.theme.ARVEXTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The icon-only navigation rail of the adaptive shell, hosted with the real [ArvexNavHost] graph.
 *
 * Width class and compact height are injected, so the 56 dp and the 80 dp rail are proven
 * deterministically instead of depending on the test device's screen. Assertions read the rendered
 * semantics tree, captured pixels and the real [NavHostController] back stack.
 */
@RunWith(AndroidJUnit4::class)
class ArvexNavigationRailTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var controller: NavHostController

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun labelOf(destination: TopLevelDestination): String =
        context.getString(destination.labelRes)

    private fun launchShell(
        widthClass: ArvexWidthClass = ArvexWidthClass.Medium,
        compactHeight: Boolean = false,
        fontScale: Float = 1f,
    ) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = fontScale),
            ) {
                ARVEXTheme {
                    controller = rememberNavController()
                    ArvexAdaptiveNavigation(
                        navController = controller,
                        modifier = Modifier.fillMaxSize(),
                        widthClass = widthClass,
                        compactHeight = compactHeight,
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun currentRoute(): String? = controller.currentDestination?.route

    private fun backStackRoutes(): List<String> =
        controller.currentBackStack.value.mapNotNull { it.destination.route }

    /** A rail item is a selectable node whose accessible name is the full destination name. */
    private fun railItem(destination: TopLevelDestination) =
        composeRule.onNode(hasContentDescription(labelOf(destination)) and isSelectable())

    private fun railItemsInVisualOrder(): List<SemanticsNode> =
        composeRule.onAllNodes(isSelectable()).fetchSemanticsNodes()
            .sortedBy { node -> node.boundsInRoot.top }

    private fun accessibleNames(): List<String> = railItemsInVisualOrder().map { node ->
        node.config.getOrNull(SemanticsProperties.ContentDescription)
            ?.joinToString(separator = "")
            .orEmpty()
    }

    private fun select(destination: TopLevelDestination) {
        railItem(destination).performClick()
        composeRule.waitForIdle()
    }

    private fun capsule() = composeRule.onNodeWithTag(
        ArvexNavigationRailCapsuleTestTag,
        useUnmergedTree = true,
    )

    private fun widthDp(node: SemanticsNode): Float =
        with(composeRule.density) { node.size.width.toDp().value }

    private fun heightDp(node: SemanticsNode): Float =
        with(composeRule.density) { node.size.height.toDp().value }

    private fun containsColor(image: ImageBitmap, color: Color): Boolean {
        val pixels = image.toPixelMap()
        for (x in 0 until pixels.width) {
            for (y in 0 until pixels.height) {
                if (pixels[x, y] == color) return true
            }
        }
        return false
    }

    @Test
    fun compact_portrait_still_shows_the_approved_bottom_bar() {
        launchShell(widthClass = ArvexWidthClass.Compact, compactHeight = false)

        composeRule.onNodeWithTag(ArvexBottomBarTestTag).assertIsDisplayed()
        composeRule.onNodeWithTag(ArvexNavigationRailTestTag).assertDoesNotExist()
        assertEquals(5, railItemsInVisualOrder().size)
    }

    @Test
    fun compact_height_shows_a_fifty_six_dp_icon_only_rail() {
        // 850 x 408 dp: a landscape phone window.
        launchShell(widthClass = ArvexWidthClass.Expanded, compactHeight = true)

        composeRule.onNodeWithTag(ArvexNavigationRailTestTag).assertIsDisplayed()
        // The rail node includes the trailing 1 dp divider, so 56 + 1.
        assertEquals(
            57f,
            widthDp(composeRule.onNodeWithTag(ArvexNavigationRailTestTag).fetchSemanticsNode()),
            0.5f,
        )
        composeRule.onNodeWithTag(ArvexBottomBarTestTag).assertDoesNotExist()
        assertEquals(5, railItemsInVisualOrder().size)
        railItemsInVisualOrder().forEach { node ->
            assertEquals("rail item width in the narrow rail", 56f, widthDp(node), 0.5f)
        }
    }

    @Test
    fun comfortable_height_medium_and_expanded_windows_show_an_eighty_dp_icon_only_rail() {
        val widthClass = mutableStateOf(ArvexWidthClass.Medium)
        composeRule.setContent {
            ARVEXTheme {
                controller = rememberNavController()
                ArvexAdaptiveNavigation(
                    navController = controller,
                    widthClass = widthClass.value,
                    compactHeight = false,
                )
            }
        }
        composeRule.waitForIdle()

        listOf(ArvexWidthClass.Medium, ArvexWidthClass.Expanded).forEach { current ->
            composeRule.runOnIdle { widthClass.value = current }
            composeRule.waitForIdle()

            composeRule.onNodeWithTag(ArvexNavigationRailTestTag).assertIsDisplayed()
            assertEquals(
                "$current rail node width includes the 1 dp divider",
                81f,
                widthDp(composeRule.onNodeWithTag(ArvexNavigationRailTestTag).fetchSemanticsNode()),
                0.5f,
            )
            composeRule.onNodeWithTag(ArvexBottomBarTestTag).assertDoesNotExist()
            railItemsInVisualOrder().forEach { node ->
                assertEquals("rail item width at $current", 80f, widthDp(node), 0.5f)
            }
        }
    }

    @Test
    fun the_rail_has_no_visible_labels_but_keeps_the_full_accessible_names() {
        launchShell()

        assertEquals(
            TopLevelDestination.entries.map(::labelOf),
            accessibleNames(),
        )
        railItemsInVisualOrder().forEach { node ->
            assertNull(
                "the rail must not draw a visible label",
                node.config.getOrNull(SemanticsProperties.Text),
            )
        }
        assertEquals(5, railItemsInVisualOrder().size)
    }

    @Test
    fun every_destination_exposes_its_full_name_as_one_merged_tab_node() {
        launchShell()

        TopLevelDestination.entries.forEach { destination ->
            val node = railItem(destination).fetchSemanticsNode()
            assertEquals(
                destination.name,
                listOf(labelOf(destination)),
                node.config.getOrNull(SemanticsProperties.ContentDescription),
            )
            assertEquals(Role.Tab, node.config.getOrNull(SemanticsProperties.Role))
            // The icon itself must not announce anything a second time.
            assertTrue(node.config.getOrNull(SemanticsProperties.Text).isNullOrEmpty())
        }
    }

    @Test
    fun the_selected_capsule_and_icon_colors_are_unchanged() {
        launchShell()

        val image = capsule().captureToImage()
        val pixels = image.toPixelMap()
        assertEquals(
            "the selected capsule must be #22222D",
            ArvexNavigationIndicatorColor,
            pixels[pixels.width / 2, 2],
        )
        assertTrue(
            "the selected icon must be drawn in #F44349",
            containsColor(image, ArvexNavigationSelectedColor),
        )
    }

    @Test
    fun the_unselected_icons_use_the_approved_gray() {
        launchShell()

        val rail = composeRule.onNodeWithTag(ArvexNavigationRailTestTag).captureToImage()
        assertTrue(
            "an unselected icon must be drawn in #A1A1AA",
            containsColor(rail, ArvexNavigationUnselectedColor),
        )
    }

    @Test
    fun the_selected_capsule_exists_once_and_moves_with_the_selection() {
        launchShell()

        assertEquals(1, capsuleCount())
        val homeBounds = railItem(TopLevelDestination.Home).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "the capsule must sit inside the selected Home item",
            homeBounds.contains(capsule().fetchSemanticsNode().boundsInRoot.center),
        )

        select(TopLevelDestination.Store)

        assertEquals("only the selected destination may carry a capsule", 1, capsuleCount())
        val storeBounds = railItem(TopLevelDestination.Store).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "the capsule must move into the selected Store item",
            storeBounds.contains(capsule().fetchSemanticsNode().boundsInRoot.center),
        )
    }

    private fun capsuleCount(): Int =
        composeRule.onAllNodesWithTag(ArvexNavigationRailCapsuleTestTag, useUnmergedTree = true)
            .fetchSemanticsNodes().size

    @Test
    fun navigating_to_each_destination_works_and_updates_the_selection() {
        launchShell()
        railItem(TopLevelDestination.Home).assertIsSelected()

        TopLevelDestination.entries
            .filterNot { it == TopLevelDestination.Home }
            .forEach { destination ->
                select(destination)
                assertEquals(destination.route, currentRoute())
                railItem(destination).assertIsSelected()
                railItem(TopLevelDestination.Home).assertIsNotSelected()
            }
    }

    @Test
    fun rail_items_meet_the_48_dp_minimum_target_in_both_rail_widths() {
        val compactHeight = mutableStateOf(true)
        composeRule.setContent {
            ARVEXTheme {
                controller = rememberNavController()
                ArvexAdaptiveNavigation(
                    navController = controller,
                    widthClass = ArvexWidthClass.Expanded,
                    compactHeight = compactHeight.value,
                )
            }
        }
        composeRule.waitForIdle()

        listOf(true, false).forEach { compact ->
            composeRule.runOnIdle { compactHeight.value = compact }
            composeRule.waitForIdle()

            railItemsInVisualOrder().forEach { node ->
                assertTrue(
                    "rail target must be at least 48 dp, was ${widthDp(node)}x${heightDp(node)}",
                    widthDp(node) >= 48f && heightDp(node) >= 48f,
                )
            }
        }
    }

    @Test
    fun back_from_a_selected_destination_returns_home_and_updates_the_selection() {
        launchShell()
        select(TopLevelDestination.Portal)
        assertEquals(
            listOf(TopLevelDestination.Home.route, TopLevelDestination.Portal.route),
            backStackRoutes(),
        )

        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        assertEquals(TopLevelDestination.Home.route, currentRoute())
        railItem(TopLevelDestination.Home).assertIsSelected()
        assertEquals(listOf(TopLevelDestination.Home.route), backStackRoutes())
    }

    @Test
    fun icons_do_not_clip_or_overlap_at_200_percent_font_scale() {
        launchShell(compactHeight = true, fontScale = 2f)

        assertEquals(5, railItemsInVisualOrder().size)
        railItemsInVisualOrder().forEach { node ->
            assertEquals(56f, widthDp(node), 0.5f)
            assertTrue("the icon must keep a 48 dp target", heightDp(node) >= 48f)
        }
        railItemsInVisualOrder().zipWithNext().forEach { (top, bottom) ->
            assertTrue(
                "rail items must not overlap at 200% font scale",
                top.boundsInRoot.bottom <= bottom.boundsInRoot.top,
            )
        }
        TopLevelDestination.entries.forEach { destination ->
            railItem(destination).assertIsDisplayed()
        }
    }

    @Test
    fun the_rail_keeps_the_full_name_while_the_bar_keeps_the_compact_label() {
        val compactHeight = mutableStateOf(false)
        val widthClass = mutableStateOf(ArvexWidthClass.Compact)
        composeRule.setContent {
            ARVEXTheme {
                controller = rememberNavController()
                ArvexAdaptiveNavigation(
                    navController = controller,
                    widthClass = widthClass.value,
                    compactHeight = compactHeight.value,
                )
            }
        }
        composeRule.waitForIdle()

        // Portrait phone: the approved bar, with its visible compact label.
        assertTrue(accessibleNames().contains(labelOf(TopLevelDestination.GameSpace)))

        // Landscape phone: the icon-only rail with the same accessible full name.
        composeRule.runOnIdle { compactHeight.value = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(ArvexNavigationRailTestTag).assertIsDisplayed()
        assertEquals(
            TopLevelDestination.entries.map(::labelOf),
            accessibleNames(),
        )
    }
}
