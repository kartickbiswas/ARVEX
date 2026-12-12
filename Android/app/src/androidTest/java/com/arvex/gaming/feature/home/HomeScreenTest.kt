package com.arvex.gaming.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.arvex.gaming.ui.theme.ARVEXTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * The redesigned Home: a branded header, a featured fallback banner, and exactly five approved
 * sections with honest content. No game is invented and no action pretends to work.
 */
class HomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val approvedSectionTitles = listOf(
        "Recently Played",
        "Installed Games",
        "Performance Overview",
        "Discover",
        "Suggested Games",
    )

    private fun setHome(
        widthDp: Int = 360,
        heightDp: Int? = null,
        fontScale: Float = 1f,
    ) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale),
            ) {
                ARVEXTheme {
                    val width = Modifier.width(widthDp.dp)
                    Box(
                        modifier = if (heightDp == null) {
                            width.fillMaxHeight()
                        } else {
                            width.height(heightDp.dp)
                        },
                    ) {
                        HomeScreen()
                    }
                }
            }
        }
    }

    @Test
    fun home_shows_exactly_the_five_approved_section_headings_in_order() {
        setHome()

        val headings = composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .fetchSemanticsNodes()
            .mapNotNull { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text
            }

        assertEquals(approvedSectionTitles, headings)
        assertTrue(
            "the featured banner must not be a section heading",
            headings.none { it.equals("Featured", ignoreCase = true) },
        )
    }

    @Test
    fun home_shows_the_approved_brand_and_header_glyphs() {
        setHome()

        composeRule.onNodeWithContentDescription("ARVEX, Beyond Games").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Search, not available yet").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Profile and settings, not available yet")
            .assertIsDisplayed()
    }

    @Test
    fun featured_banner_uses_the_branded_fallback_without_a_play_action() {
        setHome()

        composeRule.onNodeWithText("FEATURED").assertIsDisplayed()
        composeRule.onNodeWithText("Your library, in one place").assertIsDisplayed()
        composeRule.onNodeWithText("Your most recent ARVEX launch will be featured here.")
            .assertIsDisplayed()
        composeRule.onAllNodesWithText("Play").assertCountEquals(0)
    }

    @Test
    fun every_section_shows_its_approved_honest_content() {
        setHome()

        listOf(
            "Nothing played yet",
            "Games you launch from ARVEX will appear here.",
            "Your most recent ARVEX launch will be featured here.",
            "No supported games detected",
            "Supported games will appear here when ARVEX can detect them.",
            "Unavailable",
            "Performance monitoring is not available yet.",
        ).distinct().forEach { text ->
            composeRule.onNodeWithText(text).assertExists()
        }

        composeRule.onNodeWithText(
            "Game discovery will be available when an approved catalog source is connected.",
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "Suggestions will appear when a recommendation source is available.",
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun home_shows_no_game_tiles_metrics_or_clickable_actions() {
        setHome()

        composeRule.onAllNodes(hasClickAction()).assertCountEquals(0)
        composeRule.onAllNodesWithText("60").assertCountEquals(0)
        composeRule.onAllNodesWithText("fps").assertCountEquals(0)
        // Only the brand and the two unavailable header glyphs may carry a description; no game
        // tile or fake card exists.
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription))
            .assertCountEquals(3)
    }

    @Test
    fun scrolling_reaches_the_last_section() {
        setHome()

        composeRule.onNodeWithText("Suggested Games").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "Suggestions will appear when a recommendation source is available.",
        ).assertIsDisplayed()
    }

    @Test
    fun home_layout_holds_at_360_700_and_1000_dp() {
        val width = mutableStateOf(360)
        composeRule.setContent {
            ARVEXTheme {
                Box(Modifier.width(width.value.dp).fillMaxHeight()) { HomeScreen() }
            }
        }

        listOf(360, 700, 1000).forEach { widthDp ->
            composeRule.runOnIdle { width.value = widthDp }
            composeRule.waitForIdle()

            composeRule.onNodeWithText("Recently Played").assertExists()
            composeRule.onNodeWithText("Suggested Games").performScrollTo().assertIsDisplayed()

            val note = composeRule.onNodeWithText(
                "Suggestions will appear when a recommendation source is available.",
            ).fetchSemanticsNode().boundsInRoot
            val density = composeRule.density.density
            assertTrue(
                "content must stay inside the $widthDp dp window",
                note.right <= widthDp * density + 1f,
            )
        }
    }

    @Test
    fun home_stays_complete_at_100_150_and_200_percent_font_scale() {
        val fontScale = mutableStateOf(1f)
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale.value),
            ) {
                ARVEXTheme {
                    Box(Modifier.width(360.dp).fillMaxHeight()) { HomeScreen() }
                }
            }
        }

        listOf(1f, 1.5f, 2f).forEach { scale ->
            composeRule.runOnIdle { fontScale.value = scale }
            composeRule.waitForIdle()

            approvedSectionTitles.forEach { title ->
                composeRule.onNodeWithText(title).assertExists()
            }
            composeRule.onNodeWithText("Your library, in one place")
                .performScrollTo()
                .assertIsDisplayed()
            composeRule.onNodeWithText("Your most recent ARVEX launch will be featured here.")
                .performScrollTo()
                .assertIsDisplayed()
            composeRule.onNodeWithText("Nothing played yet").assertExists()
            composeRule.onNodeWithText("No performance data").assertDoesNotExist()
            composeRule.onNodeWithText(
                "Suggestions will appear when a recommendation source is available.",
            ).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun home_works_in_a_compact_height_landscape_window() {
        setHome(widthDp = 640, heightDp = 360)

        composeRule.onNodeWithContentDescription("ARVEX, Beyond Games").assertIsDisplayed()
        composeRule.onNodeWithText("Your library, in one place").assertIsDisplayed()
        composeRule.onNodeWithText("Suggested Games").performScrollTo().assertIsDisplayed()
    }
}
