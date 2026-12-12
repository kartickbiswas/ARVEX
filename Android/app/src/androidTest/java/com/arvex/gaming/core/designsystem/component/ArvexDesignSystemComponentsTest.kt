package com.arvex.gaming.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arvex.gaming.ui.theme.ARVEXTheme
import com.arvex.gaming.ui.theme.ArvexSpacing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Behaviour and accessibility of the shared design-system components.
 *
 * Each test renders the real component inside [ARVEXTheme] and reads the rendered semantics tree,
 * so a component that loses its accessible name, its target, or its click action fails here.
 */
class ArvexDesignSystemComponentsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setContentAt(
        width: Dp = 360.dp,
        fontScale: Float = 1f,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale),
            ) {
                ARVEXTheme {
                    Box(Modifier.width(width)) { content() }
                }
            }
        }
    }

    @Test
    fun section_header_exposes_a_heading_and_an_optional_action() {
        var actions = 0
        setContentAt {
            ArvexSectionHeader(
                title = "Discover",
                supportingText = "Supporting text",
                actionLabel = "See all",
                onActionClick = { actions++ },
            )
        }

        composeRule.onNodeWithText("Discover").assertIsDisplayed()
        composeRule.onNodeWithText("Supporting text").assertIsDisplayed()
        composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading),
        ).assertIsDisplayed()

        composeRule.onNode(hasClickAction() and hasTextMatcher("See all")).performClick()
        composeRule.waitForIdle()
        assertEquals(1, actions)
    }

    @Test
    fun section_header_hides_the_action_when_no_handler_is_given() {
        setContentAt {
            ArvexSectionHeader(title = "Discover", actionLabel = "See all")
        }

        composeRule.onNode(hasTextMatcher("See all")).assertDoesNotExist()
    }

    @Test
    fun icon_tile_exposes_only_the_game_name_and_runs_its_action() {
        var clicks = 0
        setContentAt {
            Row(horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small)) {
                ArvexIconTile(
                    gameName = "Sample game",
                    onClick = { clicks++ },
                    modifier = Modifier.width(120.dp),
                )
            }
        }

        val tile = composeRule.onNode(
            SemanticsMatcher.expectValue(
                SemanticsProperties.ContentDescription,
                listOf("Sample game"),
            ),
        )
        tile.assertIsDisplayed()
        assertTrue(
            "a tile must not show a visible title, only the accessible name",
            composeRule.onAllNodesWithText("Sample game").fetchSemanticsNodes().isEmpty(),
        )

        tile.performClick()
        composeRule.waitForIdle()
        assertEquals(1, clicks)
    }

    @Test
    fun icon_tile_shows_the_approved_fallback_and_keeps_a_48_dp_target() {
        setContentAt {
            ArvexIconTile(gameName = "Sample game", onClick = {})
        }

        composeRule.onNodeWithTag(ArvexFallbackArtworkTestTag, useUnmergedTree = true)
            .assertIsDisplayed()

        val bounds = composeRule.onNode(
            SemanticsMatcher.expectValue(
                SemanticsProperties.ContentDescription,
                listOf("Sample game"),
            ),
        ).fetchSemanticsNode().boundsInRoot
        val density = composeRule.density.density
        assertTrue(
            "the tile must keep the 48 dp target, was ${bounds.width / density}",
            bounds.width / density >= 48f && bounds.height / density >= 48f,
        )
        assertEquals("the tile must stay square", bounds.width, bounds.height, 1f)
    }

    @Test
    fun icon_tile_without_an_action_is_not_clickable() {
        setContentAt {
            ArvexIconTile(gameName = "Sample game", modifier = Modifier.width(120.dp))
        }

        composeRule.onNode(
            SemanticsMatcher.expectValue(
                SemanticsProperties.ContentDescription,
                listOf("Sample game"),
            ),
        ).assert(hasClickAction().not())
    }

    @Test
    fun rich_media_card_shows_verified_content_only_and_runs_its_action() {
        var clicks = 0
        setContentAt {
            ArvexRichMediaCard(
                title = "Sample game",
                description = "Example description",
                category = "Category",
                statusLabel = "Available",
                statusTone = ArvexStatusTone.Success,
                onClick = { clicks++ },
            )
        }

        composeRule.onNodeWithText("Sample game").assertIsDisplayed()
        composeRule.onNodeWithText("Example description").assertIsDisplayed()
        composeRule.onNodeWithText("Category").assertIsDisplayed()
        composeRule.onNodeWithText("Available").assertIsDisplayed()
        composeRule.onNodeWithText("Sample game").performClick()
        composeRule.waitForIdle()
        assertEquals(1, clicks)
    }

    @Test
    fun status_chip_always_keeps_a_label_for_every_tone() {
        setContentAt {
            Column(verticalArrangement = Arrangement.spacedBy(ArvexSpacing.small)) {
                ArvexStatusChip(label = "Neutral", tone = ArvexStatusTone.Neutral)
                ArvexStatusChip(label = "Available", tone = ArvexStatusTone.Success)
                ArvexStatusChip(label = "Limited", tone = ArvexStatusTone.Warning)
                ArvexStatusChip(label = "Unavailable", tone = ArvexStatusTone.Error)
            }
        }

        listOf("Neutral", "Available", "Limited", "Unavailable").forEach { label ->
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }
    }

    @Test
    fun metric_tile_shows_value_unit_source_and_sample_time_together() {
        setContentAt {
            ArvexMetricTile(
                label = "Frame rate",
                state = ArvexMetricState.Available(
                    value = "60",
                    unit = "fps",
                    source = "ARVEX frame metrics",
                    sampledAt = "2 minutes ago",
                ),
            )
        }

        composeRule.onNodeWithText("Frame rate").assertIsDisplayed()
        composeRule.onNodeWithText("60").assertIsDisplayed()
        composeRule.onNodeWithText("fps").assertIsDisplayed()
        composeRule.onNodeWithText("Source: ARVEX frame metrics").assertIsDisplayed()
        composeRule.onNodeWithText("Sampled 2 minutes ago").assertIsDisplayed()
    }

    @Test
    fun metric_tile_unavailable_state_shows_the_reason_and_no_value() {
        setContentAt {
            ArvexMetricTile(
                label = "Frame rate",
                state = ArvexMetricState.Unavailable(
                    reason = "This device does not report the metric.",
                ),
            )
        }

        composeRule.onNodeWithText("Unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("This device does not report the metric.").assertIsDisplayed()
        composeRule.onNodeWithText("60").assertDoesNotExist()
        composeRule.onNodeWithText("fps").assertDoesNotExist()
    }

    @Test
    fun empty_state_explains_the_gap_and_runs_its_single_action() {
        var actions = 0
        setContentAt {
            ArvexEmptyState(
                title = "No games yet",
                message = "Games appear here after you add or play one.",
                actionLabel = "How games appear",
                onActionClick = { actions++ },
            )
        }

        composeRule.onNodeWithText("No games yet").assertIsDisplayed()
        composeRule.onNodeWithText("Games appear here after you add or play one.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("How games appear").performClick()
        composeRule.waitForIdle()
        assertEquals(1, actions)
    }

    @Test
    fun empty_state_without_an_action_shows_no_button() {
        setContentAt {
            ArvexEmptyState(
                title = "No games yet",
                message = "Games appear here after you add or play one.",
            )
        }

        composeRule.onNodeWithText("No games yet").assertIsDisplayed()
        composeRule.onNode(hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun components_stay_complete_at_100_150_and_200_percent_font_scale() {
        val fontScale = mutableStateOf(1f)
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale.value),
            ) {
                ARVEXTheme {
                    Box(Modifier.width(360.dp).height(2400.dp)) {
                        ArvexScreenScaffold {
                            ArvexSectionHeader(
                                title = "Suggested Games",
                                supportingText = "Supporting text",
                                actionLabel = "See all",
                                onActionClick = {},
                            )
                            ArvexStatusChip(label = "Available", tone = ArvexStatusTone.Success)
                            ArvexRichMediaCard(
                                title = "Sample game",
                                description = "Example description",
                                category = "Category",
                                statusLabel = "Available",
                            )
                            ArvexMetricTile(
                                label = "Frame rate",
                                state = ArvexMetricState.Available(
                                    value = "60",
                                    unit = "fps",
                                    source = "ARVEX frame metrics",
                                    sampledAt = "2 minutes ago",
                                ),
                            )
                            ArvexMetricTile(
                                label = "Battery temperature",
                                state = ArvexMetricState.Unavailable(
                                    reason = "This device does not report the metric.",
                                ),
                            )
                            ArvexEmptyState(
                                title = "No games yet",
                                message = "Games appear here after you add or play one.",
                                actionLabel = "How games appear",
                                onActionClick = {},
                            )
                        }
                    }
                }
            }
        }

        listOf(1f, 1.5f, 2f).forEach { scale ->
            composeRule.runOnIdle { fontScale.value = scale }
            composeRule.waitForIdle()

            listOf(
                "Suggested Games",
                "Supporting text",
                "See all",
                "Sample game",
                "Example description",
                "Frame rate",
                "Source: ARVEX frame metrics",
                "Sampled 2 minutes ago",
                "Battery temperature",
                "This device does not report the metric.",
                "No games yet",
                "How games appear",
            ).forEach { text ->
                composeRule.onNodeWithText(text, substring = false).assertExists()
            }
            // No component may exceed the window width at any scale.
            composeRule.onNodeWithText("Example description").assertIsDisplayed()
            composeRule.onNodeWithText("See all").assertIsDisplayed()
        }
    }

    @Test
    fun components_fit_compact_medium_and_expanded_widths() {
        val width = mutableStateOf(360)
        composeRule.setContent {
            ARVEXTheme {
                Box(Modifier.width(width.value.dp)) {
                    ArvexScreenScaffold(horizontalPadding = ArvexSpacing.screenCompact) {
                        ArvexSectionHeader(title = "Suggested Games", actionLabel = "See all", onActionClick = {})
                        ArvexRichMediaCard(
                            title = "Sample game",
                            description = "Example description",
                        )
                        ArvexMetricTile(
                            label = "Frame rate",
                            state = ArvexMetricState.Unavailable(reason = "No reading."),
                        )
                    }
                }
            }
        }

        listOf(360, 720, 1200).forEach { widthDp ->
            composeRule.runOnIdle { width.value = widthDp }
            composeRule.waitForIdle()

            composeRule.onNodeWithText("Suggested Games").assertIsDisplayed()
            composeRule.onNodeWithText("Sample game").assertIsDisplayed()

            val card = composeRule.onNodeWithText("Sample game").fetchSemanticsNode().boundsInRoot
            assertTrue(
                "content must stay inside the $widthDp dp window",
                card.right <= composeRule.density.density * widthDp + 1f,
            )
        }
    }
}

private fun hasTextMatcher(text: String): SemanticsMatcher =
    SemanticsMatcher("has text $text") { node ->
        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true
    }
