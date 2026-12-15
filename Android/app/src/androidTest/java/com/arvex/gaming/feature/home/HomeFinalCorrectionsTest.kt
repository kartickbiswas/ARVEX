package com.arvex.gaming.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.arvex.gaming.core.domain.BatteryReading
import com.arvex.gaming.core.domain.CpuReading
import com.arvex.gaming.core.domain.CpuUtilizationReading
import com.arvex.gaming.core.domain.FeaturedAction
import com.arvex.gaming.core.domain.FeaturedItem
import com.arvex.gaming.core.domain.FeaturedKind
import com.arvex.gaming.core.domain.MemoryReading
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.MetricUnavailability
import com.arvex.gaming.core.domain.PerformanceSnapshot
import com.arvex.gaming.core.domain.PlatformId
import com.arvex.gaming.core.domain.StorageReading
import com.arvex.gaming.core.domain.SuggestedGame
import com.arvex.gaming.core.domain.ThermalStatus
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.GameCategory
import com.arvex.gaming.core.model.GameClassificationSource
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserOverrideState
import com.arvex.gaming.ui.theme.ARVEXTheme
import java.time.Instant
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Regression coverage for the Task 2.2C final corrections, read from the rendered tree:
 *
 * - the banner action stays fully inside its page at 200% font scale, in portrait and landscape;
 * - Recently Played and Installed Games use the same heading-to-content gap, and their icon rows
 *   start at the same height when they sit side by side in landscape;
 * - the CPU-unavailable line keeps readable spacing and can wrap without clipping;
 * - thermal severity is shown in plain words on Home, with Android's own severity kept in Details.
 *
 * Gaps are read from heading-row to content-row bounds taken after a `performScrollTo()` on each
 * heading, so a scrolled parent cannot shift one measurement while the other stays put.
 */
class HomeFinalCorrectionsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun banner_action_stays_fully_inside_the_page_at_200_percent_font() {
        render(
            state = HomeUiState(
                featured = listOf(welcome),
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                performance = HomePerformanceState.Failed,
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
            fontScale = 2f,
        )

        val page = boundsOf(homeFeaturedPageTestTag("welcome"))
        val action = boundsOfText("Open Game Space")
        assertInside(page, action, "Open Game Space")
        val title = boundsOfText("Welcome to ARVEX")
        assertInside(page, title, "Welcome to ARVEX")
        assertInside(page, boundsOfText(welcome.subtitle!!), "banner description")
    }

    @Test
    fun banner_in_landscape_keeps_its_action_and_title_inside_the_page() {
        render(
            state = HomeUiState(
                featured = listOf(welcome),
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                performance = HomePerformanceState.Failed,
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
            widthDp = 720,
            heightDp = 360,
            fontScale = 2f,
        )

        val page = boundsOf(homeFeaturedPageTestTag("welcome"))
        assertInside(page, boundsOfText("Open Game Space"), "Open Game Space")
        assertInside(page, boundsOfText("Welcome to ARVEX"), "Welcome to ARVEX")
    }

    @Test
    fun both_game_rows_use_the_same_heading_gap() {
        render(
            state = HomeUiState(
                recent = HomeRecentState.Content(listOf(amongUs)),
                installed = HomeInstalledState.Content(listOf(minecraftGame)),
                performance = HomePerformanceState.Content(performanceSnapshot()),
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
        )

        val recentGap = gapBelow("Recently Played", HomeRecentlyPlayedTestTag)
        val installedGap = gapBelow("Installed Games", HomeInstalledTestTag)
        assertTrue(
            "heading-to-content gaps must match, was $recentGap and $installedGap",
            abs(recentGap - installedGap) <= 1f,
        )
        // The performance cards follow the same rule, measured with the same helper.
        val performanceGap = gapBelow("Performance Overview", HomePerformanceMetricsTestTag)
        assertTrue(
            "the performance heading gap must match too, was $performanceGap",
            abs(performanceGap - recentGap) <= 1f,
        )
    }

    @Test
    fun side_by_side_game_rows_start_at_the_same_height_in_landscape() {
        render(
            state = HomeUiState(
                recent = HomeRecentState.Content(listOf(amongUs)),
                installed = HomeInstalledState.Content(listOf(minecraftGame)),
                performance = HomePerformanceState.Failed,
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
            widthDp = 720,
            heightDp = 360,
        )

        composeRule.waitForIdle()
        val recentTop = boundsOfText("Recently Played").top
        val installedTop = boundsOfText("Installed Games").top
        assertTrue(
            "both headings must start at one height, was $recentTop and $installedTop",
            abs(recentTop - installedTop) <= 1f,
        )
        val recentTileTop = boundsOf(homeGameTileTestTag(amongUs.packageName)).top
        val installedTileTop = boundsOf(homeGameTileTestTag(minecraftGame.packageName)).top
        assertTrue(
            "both icon rows must start at one height, was $recentTileTop and $installedTileTop",
            abs(recentTileTop - installedTileTop) <= 1f,
        )
    }

    @Test
    fun cpu_unavailable_keeps_readable_spacing_at_200_percent_font() {
        render(
            state = HomeUiState(
                performance = HomePerformanceState.Content(cpuUnavailableSnapshot()),
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
            fontScale = 2f,
        )

        val note = composeRule.onNodeWithTag(HomeCpuUnavailableTestTag)
            .performScrollTo()
            .fetchSemanticsNode()
            .boundsInRoot
        val label = boundsOfText("CPU usage")
        val value = boundsOfText("Unavailable")
        assertTrue(
            "label and value must stay inside the CPU line",
            label.left >= note.left - 1f && value.right <= note.right + 1f,
        )
        assertTrue(
            "label and value must not overlap or touch",
            value.left - label.right > with(composeRule.density) { 4.dp.toPx() },
        )
    }

    @Test
    fun thermal_status_uses_plain_words_on_home_and_android_terms_in_details() {
        render(
            state = HomeUiState(
                performance = HomePerformanceState.Content(lightThermalSnapshot()),
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
            fontScale = 2f,
        )

        composeRule.onNodeWithText("Slightly warm", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithText("Details").performScrollTo().performClick()
        composeRule.onNodeWithTag(HomePerformanceDetailsTestTag).assertIsDisplayed()
        composeRule.onNodeWithText(
            "Android calls this level Light.",
            useUnmergedTree = true,
        ).assertExists()
    }

    private fun boundsOf(tag: String) =
        composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun mergedHeadingBounds(heading: String) =
        composeRule.onNodeWithText(heading).fetchSemanticsNode().boundsInRoot

    private fun boundsOfText(text: String) =
        composeRule.onNodeWithText(text, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot

    private fun assertInside(outer: androidx.compose.ui.geometry.Rect, inner: androidx.compose.ui.geometry.Rect, name: String) {
        assertTrue(
            "$name must stay inside its page",
            inner.left >= outer.left - 1f &&
                inner.top >= outer.top - 1f &&
                inner.right <= outer.right + 1f &&
                inner.bottom <= outer.bottom + 1f,
        )
    }

    /** Distance from the merged heading bottom to the top of the tagged content below it. */
    private fun gapBelow(heading: String, contentTag: String): Float {
        composeRule.onNodeWithText(heading, useUnmergedTree = true).performScrollTo()
        composeRule.waitForIdle()
        // Read both bounds from one idle layout so a scroll cannot shift one of them.
        val headingBottom = mergedHeadingBounds(heading).bottom
        val contentTop = boundsOf(contentTag).top
        return contentTop - headingBottom
    }

    private fun render(
        state: HomeUiState,
        widthDp: Int = 360,
        heightDp: Int = 900,
        fontScale: Float = 1f,
    ) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale),
            ) {
                ARVEXTheme {
                    Box(
                        modifier = Modifier
                            .requiredWidth(widthDp.dp)
                            .requiredHeight(heightDp.dp),
                    ) {
                        HomeScreen(
                            state = state,
                            onLaunch = {},
                            onOpenManagement = {},
                            onDismissManagement = {},
                            onViewAllGames = {},
                            onFeaturedAction = {},
                            onSuggestionClick = {},
                            onDismissMessage = {},
                            onRequestAppInfo = {},
                            onRequestUninstall = {},
                            onHide = {},
                        )
                    }
                }
            }
        }
    }

    private companion object {
        val welcome = FeaturedItem(
            id = "welcome",
            kind = FeaturedKind.Announcement,
            title = "Welcome to ARVEX",
            subtitle = "Your games, launch history and library in one place.",
            artworkKey = "featured_welcome",
            action = FeaturedAction.OpenGameSpace,
        )

        val amongUs = game("Among Us", "com.innersloth.spacemafia")
        val minecraftGame = game("Minecraft", "com.mojang.minecraftpe")

        val minecraftSuggestion = SuggestedGame(
            id = "minecraft",
            title = "Minecraft",
            platformId = PlatformId.Android,
            genre = "Sandbox",
            packageName = PackageName("com.mojang.minecraftpe"),
            officialUrl = "https://www.minecraft.net/en-us",
        )

        fun game(name: String, packageName: String) = Game(
            packageName = PackageName(packageName),
            displayName = name,
            launchComponent = null,
            category = GameCategory.GAME,
            classificationSource = GameClassificationSource.ANDROID_CATEGORY,
            userOverride = UserOverrideState.NONE,
            availability = GameAvailability.AVAILABLE,
        )

        fun performanceSnapshot() = PerformanceSnapshot(
            memory = MetricReading.Available(
                MemoryReading(
                    totalBytes = 8L * 1024 * 1024 * 1024,
                    availableBytes = 2L * 1024 * 1024 * 1024,
                ),
            ),
            battery = MetricReading.Available(
                BatteryReading(percent = 80, isCharging = false, temperatureCelsius = 30f),
            ),
            storage = MetricReading.Available(
                StorageReading(
                    totalBytes = 128L * 1024 * 1024 * 1024,
                    availableBytes = 32L * 1024 * 1024 * 1024,
                ),
            ),
            cpu = MetricReading.Available(
                CpuReading(logicalProcessors = 8, supportedAbis = listOf("arm64-v8a")),
            ),
            cpuUtilization = MetricReading.Available(CpuUtilizationReading(percent = 45)),
            thermal = MetricReading.Available(ThermalStatus.LIGHT),
            sampledAt = Instant.parse("2026-12-14T10:00:00Z"),
        )

        fun cpuUnavailableSnapshot() = performanceSnapshot().copy(
            cpuUtilization = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
        )

        fun lightThermalSnapshot() = performanceSnapshot()
    }
}
