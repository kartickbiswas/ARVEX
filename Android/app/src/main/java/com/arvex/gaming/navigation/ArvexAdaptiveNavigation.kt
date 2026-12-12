package com.arvex.gaming.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.window.core.layout.WindowSizeClass

/**
 * Test tag of the compact bottom navigation bar.
 *
 * Instrumented UI tests need to prove that the compact presentation is the bar, not just that five
 * selectable nodes exist, because the rail also has five selectable nodes.
 */
const val ArvexBottomBarTestTag: String = "arvex.bottom_bar"

/**
 * Test tag of the navigation content area.
 *
 * The quality tests inject a 700 dp and a 1000 dp window and need to prove that the content gets
 * the width the rail leaves, not the whole window.
 */
const val ArvexNavigationContentTestTag: String = "arvex.navigation_content"

/*
 * Navigation colors, taken from the approved reference screenshot.
 *
 * They are scoped to the navigation surfaces and the window background on purpose: the app-wide
 * design tokens in `Color.kt` stay unchanged, so this correction cannot restyle any other screen.
 * The compact bar and the rail read the same values, so both presentations match.
 */
internal val ArvexNavigationSurfaceColor = Color(0xFF17171F)
internal val ArvexNavigationIndicatorColor = Color(0xFF22222D)
internal val ArvexNavigationSelectedColor = Color(0xFFF44349)
internal val ArvexNavigationUnselectedColor = Color(0xFFA1A1AA)
internal val ArvexWindowBackgroundColor = Color(0xFF0B0B0F)

/**
 * Width classes the shell switches on.
 *
 * The boundary values come from [WindowSizeClass], so this file and the window library cannot
 * disagree about where a class starts.
 */
enum class ArvexWidthClass {
    Compact,
    Medium,
    Expanded,
}

/** Maps a window width in dp to its width class, using the window library breakpoints. */
internal fun arvexWidthClass(widthDp: Int): ArvexWidthClass = when {
    widthDp >= WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND -> ArvexWidthClass.Expanded
    widthDp >= WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND -> ArvexWidthClass.Medium
    else -> ArvexWidthClass.Compact
}

/**
 * Navigation presentation for the current window.
 *
 * `CompactRail` is the narrow icon-only rail for a compact-height window, such as a phone in
 * landscape; `NavigationRail` is the roomier icon-only rail.
 */
internal enum class ArvexNavigationPresentation {
    BottomBar,
    CompactRail,
    NavigationRail,
}

/**
 * Chooses the navigation presentation from the available window size, never from orientation or a
 * device name.
 *
 * Rules, in order:
 * 1. A compact-height window (below 480 dp, below the window height medium breakpoint) gets the
 *    narrow 56 dp rail. A phone in landscape is this case, and so is a short split-screen window.
 * 2. A compact-width window with comfortable height keeps the approved bottom bar.
 * 3. Every other window gets the roomier 80 dp rail, which covers medium and expanded width.
 *
 * Both signals are required, so a landscape phone is not mistaken for a tablet and a portrait
 * tablet is not mistaken for a phone.
 */
internal fun arvexNavigationPresentation(
    widthClass: ArvexWidthClass,
    compactHeight: Boolean,
): ArvexNavigationPresentation = when {
    compactHeight -> ArvexNavigationPresentation.CompactRail
    widthClass == ArvexWidthClass.Compact -> ArvexNavigationPresentation.BottomBar
    else -> ArvexNavigationPresentation.NavigationRail
}

/** The rail width of a rail presentation; the bar has no rail width. */
internal val ArvexNavigationPresentation.railWidth: Dp
    get() = when (this) {
        ArvexNavigationPresentation.CompactRail -> ArvexCompactRailWidth
        ArvexNavigationPresentation.NavigationRail -> ArvexWideRailWidth
        ArvexNavigationPresentation.BottomBar -> 0.dp
    }

/**
 * The width class of the current window, read from the window size class.
 *
 * The decision uses the window width size class, not the device orientation: a landscape phone can
 * still be compact width. `windowSizeClass` is deprecated because it answers a different question
 * (which of three classes), so the width breakpoints are asked for directly.
 */
/**
 * Whether the available window height is compact, below the window height medium breakpoint of
 * 480 dp. A phone in landscape is compact height; a tablet window is not.
 */
@Composable
fun currentArvexCompactHeight(): Boolean = !currentWindowAdaptiveInfo()
    .windowSizeClass
    .isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)

@Composable
fun currentArvexWidthClass(): ArvexWidthClass {
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    return when {
        windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND) ->
            ArvexWidthClass.Expanded

        windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) ->
            ArvexWidthClass.Medium

        else -> ArvexWidthClass.Compact
    }
}

/**
 * The adaptive application shell: one `Scaffold`, one navigation presentation, and the single graph.
 *
 * The controller is passed in, never created here, so changing the width class changes only the
 * presentation and never the back stack. The rail is a sibling of the content inside a `Row`, so it
 * takes leading space and the content uses the remaining width. System insets are applied once: the
 * rail handles the start side and the vertical sides, the content padding handles the rest.
 *
 * @param widthClass injectable so the compact and the rail presentation can be tested separately
 *   without resizing the test window.
 */
@Composable
fun ArvexAdaptiveNavigation(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    widthClass: ArvexWidthClass = currentArvexWidthClass(),
    compactHeight: Boolean = currentArvexCompactHeight(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val selected = TopLevelDestination.fromRoute(backStackEntry?.destination?.route)
        ?: TopLevelDestination.startDestination
    val presentation = arvexNavigationPresentation(widthClass, compactHeight)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ArvexWindowBackgroundColor,
        contentWindowInsets = when (presentation) {
            ArvexNavigationPresentation.BottomBar -> ScaffoldDefaults.contentWindowInsets
            // Both rails draw behind the start inset and consume it, so the content must not add
            // it a second time.
            ArvexNavigationPresentation.CompactRail,
            ArvexNavigationPresentation.NavigationRail,
            -> WindowInsets.safeDrawing.only(
                WindowInsetsSides.End + WindowInsetsSides.Vertical,
            )
        },
        bottomBar = {
            if (presentation == ArvexNavigationPresentation.BottomBar) {
                ArvexBottomNavigationBar(
                    selected = selected,
                    onSelect = navController::navigateToTopLevelDestination,
                )
            }
        },
    ) { innerPadding ->
        when (presentation) {
            ArvexNavigationPresentation.BottomBar -> ArvexNavHost(
                navController = navController,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )

            ArvexNavigationPresentation.CompactRail,
            ArvexNavigationPresentation.NavigationRail,
            -> Row(modifier = Modifier.fillMaxSize()) {
                ArvexNavigationRail(
                    selected = selected,
                    onSelect = navController::navigateToTopLevelDestination,
                    modifier = Modifier.fillMaxHeight(),
                    width = presentation.railWidth,
                )
                ArvexNavHost(
                    navController = navController,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag(ArvexNavigationContentTestTag)
                        .padding(innerPadding),
                )
            }
        }
    }
}

/**
 * The compact Material 3 navigation bar: five items in approved order, one raised pill for the
 * selected destination, and a 1 dp divider that separates the bar from content.
 *
 * Colors come from the navigation-local constants above, never from the theme roles, so the bar
 * matches the reference screenshot without changing a global design token. `tonalElevation` is
 * zero because the scheme's `surfaceTint` is crimson and would otherwise tint the surface.
 *
 * This presentation is approved and must not be redesigned by the rail work.
 */
@Composable
private fun ArvexBottomNavigationBar(
    selected: TopLevelDestination,
    onSelect: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ArvexNavigationSurfaceColor),
    ) {
        // ARVEX `outline` token, which is the Material `outlineVariant` role: decorative only.
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        NavigationBar(
            modifier = Modifier.testTag(ArvexBottomBarTestTag),
            containerColor = ArvexNavigationSurfaceColor,
            tonalElevation = 0.dp,
            windowInsets = NavigationBarDefaults.windowInsets,
        ) {
            TopLevelDestination.entries.forEach { destination ->
                val fullLabel = stringResource(destination.labelRes)
                val compactLabel = stringResource(destination.compactLabelRes)
                NavigationBarItem(
                    selected = destination == selected,
                    onClick = { onSelect(destination) },
                    icon = {
                        Icon(
                            painter = painterResource(destination.iconRes),
                            // The visible label already announces the destination, so the glyph is
                            // decorative. Game Space keeps its full name on the item itself below.
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                    },
                    label = {
                        Text(
                            text = compactLabel,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ArvexNavigationSelectedColor,
                        selectedTextColor = ArvexNavigationSelectedColor,
                        indicatorColor = ArvexNavigationIndicatorColor,
                        unselectedIconColor = ArvexNavigationUnselectedColor,
                        unselectedTextColor = ArvexNavigationUnselectedColor,
                    ),
                    // The compact label is "Games"; the destination identity stays "Game Space" for
                    // accessibility services.
                    modifier = if (fullLabel != compactLabel) {
                        Modifier.semantics { contentDescription = fullLabel }
                    } else {
                        Modifier
                    },
                )
            }
        }
    }
}
