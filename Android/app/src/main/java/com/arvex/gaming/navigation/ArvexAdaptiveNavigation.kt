package com.arvex.gaming.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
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
 * Whether the compact bar may draw its labels.
 *
 * Labels are drawn only when the widest measured label fits on one line inside one item, keeping
 * the item's 2 dp horizontal padding on each side clear. When it would not fit, the whole bar
 * switches to the aligned icon-only presentation instead of wrapping a word across lines.
 */
internal fun bottomBarShowsLabels(itemWidth: Dp, widestLabelWidth: Dp): Boolean =
    widestLabelWidth <= itemWidth - 4.dp

/** Minimum width an item needs before its label is drawn under the icon. */
private val BottomBarLabelMinItemWidth: Dp = 72.dp

/** The selected capsule behind one icon; it matches the rail capsule height. */
private val BottomBarCapsuleWidth: Dp = 56.dp
private val BottomBarCapsuleHeight: Dp = 32.dp

/**
 * The compact navigation bar: five items in approved order, one raised pill behind the selected
 * icon, and a 1 dp divider that separates the bar from content.
 *
 * It is a purpose-built composable rather than Material 3 `NavigationBar` for one reason: the
 * Material bar has a fixed height and single-line labels, so a large font scale truncated the
 * labels to "Gam…". Here the item height follows its content. Labels are measured, not guessed:
 * they are drawn only when the widest one fits on one line inside one item. At the largest font
 * scale the widest label ("Portal") is wider than one item, so the bar switches as a whole to an
 * icon-only presentation instead of wrapping a word across lines ("Game" / "s"). Every item then
 * keeps its full destination name as its accessible description, so TalkBack and switch access
 * still hear all five destinations, and the icons stay on one shared line.
 *
 * Colors come from the navigation-local constants above, never from the theme roles, so the bar
 * matches the reference screenshot without changing a global design token.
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                    ),
                )
                .testTag(ArvexBottomBarTestTag),
        ) {
            val itemWidth = maxWidth / TopLevelDestination.entries.size
            val textMeasurer = rememberTextMeasurer()
            val labelStyle = MaterialTheme.typography.labelMedium
            val density = LocalDensity.current
            // Measured at the current font scale: real labels scale with the user's setting, so
            // the decision must use the scaled style or it never switches at 200%.
            val scaledStyle = labelStyle.copy(
                fontSize = labelStyle.fontSize * density.fontScale,
                lineHeight = labelStyle.lineHeight * density.fontScale,
            )
            val widestLabelWidth = TopLevelDestination.entries
                .map { destination -> stringResource(destination.compactLabelRes) }
                .maxOf { label ->
                    with(density) {
                        textMeasurer.measure(AnnotatedString(label), scaledStyle).size.width.toDp()
                    }
                }
            val showLabels = itemWidth >= BottomBarLabelMinItemWidth &&
                bottomBarShowsLabels(itemWidth, widestLabelWidth)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopLevelDestination.entries.forEach { destination ->
                    ArvexBottomNavigationItem(
                        destination = destination,
                        selected = destination == selected,
                        showLabel = showLabels,
                        onSelect = { onSelect(destination) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/**
 * One bar destination: the icon inside the selected capsule, and the compact label below it.
 *
 * The item is a single selectable node with [Role.Tab], so it reports the selected state, merges its
 * children for TalkBack, and accepts keyboard and D-pad activation. Game Space shows the compact
 * label "Games" but keeps its full destination name as the accessible description.
 */
@Composable
private fun ArvexBottomNavigationItem(
    destination: TopLevelDestination,
    selected: Boolean,
    showLabel: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fullLabel = stringResource(destination.labelRes)
    val compactLabel = stringResource(destination.compactLabelRes)
    val contentColor = if (selected) {
        ArvexNavigationSelectedColor
    } else {
        ArvexNavigationUnselectedColor
    }

    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .selectable(selected = selected, onClick = onSelect, role = Role.Tab)
            .then(
                if (!showLabel || fullLabel != compactLabel) {
                    Modifier.semantics { contentDescription = fullLabel }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .width(BottomBarCapsuleWidth)
                .heightIn(min = BottomBarCapsuleHeight)
                .then(
                    if (selected) {
                        Modifier.background(ArvexNavigationIndicatorColor, CircleShape)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(destination.iconRes),
                // The label announces the destination; the glyph stays decorative.
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp),
            )
        }
        if (showLabel) {
            Text(
                text = compactLabel,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}
