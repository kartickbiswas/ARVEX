package com.arvex.gaming.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.arvex.gaming.ui.theme.ARVEXTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Design and responsive quality checks for the adaptive navigation of Tasks 4.1 to 4.4.
 *
 * The shell is hosted in a fixed-size box, so the four representative window configurations are
 * injected deterministically. Width class and compact height are injected as well, because the test
 * window cannot be resized; the boxed size then proves the measured widths, not the decision.
 */
@RunWith(AndroidJUnit4::class)
class ArvexAdaptiveNavigationQualityTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var controller: NavHostController
    private lateinit var inputModeManager: InputModeManager

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private val widthClassState = mutableStateOf(ArvexWidthClass.Compact)
    private val compactHeightState = mutableStateOf(false)
    private val fontScaleState = mutableStateOf(1f)

    private fun labelOf(destination: TopLevelDestination): String =
        context.getString(destination.labelRes)

    private fun launch(
        width: Dp,
        height: Dp,
        widthClass: ArvexWidthClass,
        compactHeight: Boolean,
    ) {
        widthClassState.value = widthClass
        compactHeightState.value = compactHeight
        composeRule.setContent {
            val density = LocalDensity.current
            inputModeManager = LocalInputModeManager.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScaleState.value),
            ) {
                ARVEXTheme {
                    // The test window is narrower than the simulated window, so the shell sits in a
                    // scrollable row and is never clamped to the device width.
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        Box(Modifier.width(width).height(height)) {
                            ArvexAdaptiveNavigation(
                                navController = rememberNavController().also { controller = it },
                                widthClass = widthClassState.value,
                                compactHeight = compactHeightState.value,
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun setFontScale(scale: Float) {
        composeRule.runOnIdle { fontScaleState.value = scale }
        composeRule.waitForIdle()
    }

    private fun nodes(): List<SemanticsNode> =
        composeRule.onAllNodes(isSelectable()).fetchSemanticsNodes()

    private fun widthDp(node: SemanticsNode): Float =
        with(composeRule.density) { node.size.width.toDp().value }

    private fun heightDp(node: SemanticsNode): Float =
        with(composeRule.density) { node.size.height.toDp().value }

    private fun railNode(): SemanticsNode =
        composeRule.onNodeWithTag(ArvexNavigationRailTestTag).fetchSemanticsNode()

    private fun contentNode(): SemanticsNode =
        composeRule.onNodeWithTag(ArvexNavigationContentTestTag).fetchSemanticsNode()

    private fun names(): List<String> =
        nodes().sortedBy { it.boundsInRoot.top }.map { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)
                ?.joinToString(separator = "")
                .orEmpty()
        }

    private fun assertRailLayout(railWidth: Float, windowWidth: Float) {
        // The rail node includes its trailing 1 dp divider.
        assertEquals("rail width plus divider", railWidth + 1f, widthDp(railNode()), 0.5f)
        nodes().forEach { node ->
            assertEquals("rail item width", railWidth, widthDp(node), 0.5f)
        }
        val content = contentNode()
        assertEquals(
            "content starts after the rail and its divider",
            railWidth + 1f,
            with(composeRule.density) { content.boundsInRoot.left.toDp().value },
            1.5f,
        )
        assertEquals(
            "content uses the remaining width",
            windowWidth - railWidth - 1f,
            with(composeRule.density) { content.size.width.toDp().value },
            2f,
        )
        assertTrue(
            "the rail must not overlap the content",
            railNode().boundsInRoot.right <= content.boundsInRoot.left + 1f,
        )
    }

    @Test
    fun compact_portrait_408x850_keeps_the_approved_bottom_bar() {
        launch(
            width = 408.dp,
            height = 850.dp,
            widthClass = ArvexWidthClass.Compact,
            compactHeight = false,
        )

        composeRule.onNodeWithTag(ArvexBottomBarTestTag).assertIsDisplayed()
        composeRule.onNodeWithTag(ArvexNavigationRailTestTag).assertDoesNotExist()
        assertEquals(5, nodes().size)
        listOf("Home", "Games", "Portal", "Store", "Tools").forEach { label ->
            composeRule.onNode(hasText(label) and isSelectable()).assertIsDisplayed()
        }
        val bar = composeRule.onNodeWithTag(ArvexBottomBarTestTag).fetchSemanticsNode()
        assertEquals(408f, widthDp(bar), 1f)
    }

    @Test
    fun landscape_phone_850x408_uses_the_56_dp_icon_only_rail() {
        launch(
            width = 850.dp,
            height = 408.dp,
            widthClass = ArvexWidthClass.Expanded,
            compactHeight = true,
        )

        composeRule.onNodeWithTag(ArvexNavigationRailTestTag).assertIsDisplayed()
        assertRailLayout(railWidth = 56f, windowWidth = 850f)
        assertEquals(TopLevelDestination.entries.map(::labelOf), names())
        nodes().forEach { node ->
            assertNull("no visible labels on the rail", node.config.getOrNull(SemanticsProperties.Text))
            assertEquals(56f, widthDp(node), 0.5f)
        }
    }

    @Test
    fun larger_landscape_1000x600_uses_the_80_dp_icon_only_rail() {
        launch(
            width = 1000.dp,
            height = 600.dp,
            widthClass = ArvexWidthClass.Expanded,
            compactHeight = false,
        )

        assertRailLayout(railWidth = 80f, windowWidth = 1000f)
        nodes().forEach { node ->
            assertNull("no visible labels on the rail", node.config.getOrNull(SemanticsProperties.Text))
            assertEquals(80f, widthDp(node), 0.5f)
        }
    }

    @Test
    fun expanded_tablet_1200x800_uses_the_80_dp_icon_only_rail() {
        launch(
            width = 1200.dp,
            height = 800.dp,
            widthClass = ArvexWidthClass.Expanded,
            compactHeight = false,
        )

        assertRailLayout(railWidth = 80f, windowWidth = 1200f)
        assertEquals(5, nodes().size)
    }

    @Test
    fun rails_stay_icon_only_and_unclipped_at_every_font_scale() {
        launch(
            width = 850.dp,
            height = 408.dp,
            widthClass = ArvexWidthClass.Expanded,
            compactHeight = true,
        )

        listOf(1f, 1.5f, 2f).forEach { scale ->
            setFontScale(scale)

            assertEquals("five items at ${scale}x", 5, nodes().size)
            assertEquals("rail width at ${scale}x", 57f, widthDp(railNode()), 0.5f)
            nodes().sortedBy { it.boundsInRoot.top }.zipWithNext().forEach { (top, bottom) ->
                assertTrue(
                    "items must not overlap at ${scale}x",
                    top.boundsInRoot.bottom <= bottom.boundsInRoot.top,
                )
            }
            nodes().forEach { node ->
                assertNull("no labels at ${scale}x", node.config.getOrNull(SemanticsProperties.Text))
                assertTrue(
                    "touch target at ${scale}x must be at least 48 dp, was ${widthDp(node)}x${heightDp(node)}",
                    widthDp(node) >= 48f && heightDp(node) >= 48f,
                )
            }
            TopLevelDestination.entries.forEach { destination ->
                composeRule.onNode(hasContentDescription(labelOf(destination)) and isSelectable())
                    .assertIsDisplayed()
            }
        }
    }

    @Test
    fun each_destination_is_one_tab_node_with_its_full_name_and_selected_state() {
        launch(
            width = 1200.dp,
            height = 800.dp,
            widthClass = ArvexWidthClass.Expanded,
            compactHeight = false,
        )

        TopLevelDestination.entries.forEach { destination ->
            val node = composeRule
                .onNode(hasContentDescription(labelOf(destination)) and isSelectable())
                .fetchSemanticsNode()
            assertEquals(
                "one name per destination",
                listOf(labelOf(destination)),
                node.config.getOrNull(SemanticsProperties.ContentDescription),
            )
            assertEquals(Role.Tab, node.config.getOrNull(SemanticsProperties.Role))
        }
        assertEquals(TopLevelDestination.entries.map(::labelOf), names())

        val selected = nodes().single { it.config.getOrNull(SemanticsProperties.Selected) == true }
        assertEquals(
            listOf(labelOf(TopLevelDestination.Home)),
            selected.config.getOrNull(SemanticsProperties.ContentDescription),
        )
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun keyboard_focus_and_activation_work_in_the_56_dp_rail() {
        launch(
            width = 850.dp,
            height = 408.dp,
            widthClass = ArvexWidthClass.Expanded,
            compactHeight = true,
        )
        composeRule.runOnIdle { inputModeManager.requestInputMode(InputMode.Keyboard) }
        composeRule.waitForIdle()

        composeRule.onNode(hasContentDescription(labelOf(TopLevelDestination.Home)) and isSelectable())
            .requestFocus()
        composeRule.waitUntil(timeoutMillis = 2_000) {
            composeRule.onNode(
                hasContentDescription(labelOf(TopLevelDestination.Home)) and isSelectable(),
            ).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true
        }

        composeRule.onNode(hasContentDescription(labelOf(TopLevelDestination.Home)) and isSelectable())
            .performKeyInput {
                keyDown(androidx.compose.ui.input.key.Key.DirectionDown)
                keyUp(androidx.compose.ui.input.key.Key.DirectionDown)
            }
        composeRule.waitUntil(timeoutMillis = 2_000) {
            composeRule.onNode(
                hasContentDescription(labelOf(TopLevelDestination.GameSpace)) and isSelectable(),
            ).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true
        }

        composeRule.onNode(
            hasContentDescription(labelOf(TopLevelDestination.GameSpace)) and isSelectable(),
        ).performKeyInput {
            keyDown(androidx.compose.ui.input.key.Key.Enter)
            keyUp(androidx.compose.ui.input.key.Key.Enter)
        }
        composeRule.waitForIdle()
        assertEquals(TopLevelDestination.GameSpace.route, controller.currentDestination?.route)
    }

    /**
     * Portrait, landscape phone, larger landscape, then portrait again. The presentation and the
     * rail width change; the controller, the destination and the back stack stay the same.
     */
    @Test
    fun adaptive_resizing_preserves_the_controller_destination_and_back_stack() {
        val widthClass = mutableStateOf(ArvexWidthClass.Compact)
        val compactHeight = mutableStateOf(false)
        composeRule.setContent {
            ARVEXTheme {
                ArvexAdaptiveNavigation(
                    navController = rememberNavController().also { controller = it },
                    widthClass = widthClass.value,
                    compactHeight = compactHeight.value,
                )
            }
        }
        composeRule.waitForIdle()

        val controllerBefore = controller
        composeRule.onNode(hasText("Store") and isSelectable()).performClick()
        composeRule.waitForIdle()
        assertEquals(TopLevelDestination.Store.route, controller.currentDestination?.route)

        data class Config(val width: ArvexWidthClass, val compactHeight: Boolean, val rail: Float)
        listOf(
            Config(ArvexWidthClass.Expanded, true, 56f),
            Config(ArvexWidthClass.Expanded, false, 80f),
            Config(ArvexWidthClass.Compact, false, 0f),
        ).forEach { next ->
            composeRule.runOnIdle {
                widthClass.value = next.width
                compactHeight.value = next.compactHeight
            }
            composeRule.waitForIdle()

            assertSame(
                "a resize must not recreate the navigation controller",
                controllerBefore,
                controller,
            )
            assertEquals(
                "a resize must keep the destination",
                TopLevelDestination.Store.route,
                controller.currentDestination?.route,
            )
            assertEquals(
                "a resize must keep the back stack",
                listOf(TopLevelDestination.Home.route, TopLevelDestination.Store.route),
                controller.currentBackStack.value.mapNotNull { it.destination.route },
            )
            if (next.rail == 0f) {
                composeRule.onNodeWithTag(ArvexBottomBarTestTag).assertIsDisplayed()
            } else {
                assertEquals(next.rail + 1f, widthDp(railNode()), 0.5f)
            }
        }
    }
}
