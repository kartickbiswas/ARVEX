package com.arvex.gaming.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Test tag of the navigation rail, so a test can prove which presentation is on screen. */
const val ArvexNavigationRailTestTag: String = "arvex.navigation_rail"

/**
 * Test tag of the selected capsule only.
 *
 * Exactly one node carries this tag: the capsule behind the selected icon. A test can therefore
 * prove both that the capsule exists and that it belongs to the selected destination.
 */
const val ArvexNavigationRailCapsuleTestTag: String = "arvex.navigation_rail.selected_capsule"

/** Width of the roomier rail, for windows that have comfortable height. */
internal val ArvexWideRailWidth: Dp = 80.dp

/**
 * Width of the narrow rail, for compact-height windows such as a phone in landscape.
 *
 * It is the smallest width that still holds a 48 dp interactive target with the icon centred.
 */
internal val ArvexCompactRailWidth: Dp = 56.dp

/** Capsule width in each rail: it stays behind the icon and never reaches the rail edge. */
private val WideCapsuleWidth = 56.dp
private val CompactCapsuleWidth = 48.dp
private val CapsuleHeight = 32.dp

/** One item is a 48 dp target plus comfortable breathing room. */
private val ItemHeight = 56.dp

/** Gap between two items and around the rail list. */
private val ItemGap = 4.dp

/**
 * The custom icon-only vertical navigation rail for side navigation.
 *
 * This is a purpose-built composable, not Material 3 `NavigationRail`. It draws the five approved
 * destinations as icons only, with the selected capsule behind the selected icon, and a trailing
 * 1 dp divider. Visible labels are gone, so the rail can be narrow; each item still exposes its full
 * destination name to accessibility services, because the name lives in semantics.
 *
 * The rail consumes the start and the vertical window insets itself, so it draws behind the status
 * bar and the navigation bar and the content beside it is never padded twice.
 *
 * @param selected the destination of the current back-stack entry, so the rail always shows the
 *   real screen, not a separate selection state.
 * @param width the rail width of the current window configuration: 56 dp for a compact-height
 *   window, 80 dp otherwise.
 */
@Composable
fun ArvexNavigationRail(
    selected: TopLevelDestination,
    onSelect: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = ArvexWideRailWidth,
) {
    val capsuleWidth = if (width <= ArvexCompactRailWidth) {
        CompactCapsuleWidth
    } else {
        WideCapsuleWidth
    }

    Row(
        modifier = modifier
            .background(ArvexNavigationSurfaceColor)
            .testTag(ArvexNavigationRailTestTag)
            // The inset is added around the rail, never taken out of its fixed width. On a phone
            // in landscape the display cutout can be 54 dp on the start side, and squeezing the
            // rail to the remainder would crush its icons.
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Start + WindowInsetsSides.Vertical,
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .width(width)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(vertical = ItemGap),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ItemGap),
        ) {
            TopLevelDestination.entries.forEach { destination ->
                ArvexNavigationRailItem(
                    destination = destination,
                    selected = destination == selected,
                    capsuleWidth = capsuleWidth,
                    onSelect = { onSelect(destination) },
                )
            }
        }
        // Same subtle divider as the compact bar, which uses the `outlineVariant` role.
        VerticalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

/**
 * One rail destination: the existing icon inside the selected capsule.
 *
 * The item uses `selectable` with [Role.Tab], so it reports the selected state, merges its children
 * into one TalkBack node, and accepts keyboard and D-pad activation. The icon carries no content
 * description; the item itself carries the full destination name, so a screen reader announces
 * "Game Space" even though no visible label exists.
 */
@Composable
private fun ArvexNavigationRailItem(
    destination: TopLevelDestination,
    selected: Boolean,
    capsuleWidth: Dp,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(destination.labelRes)
    val contentColor = if (selected) {
        ArvexNavigationSelectedColor
    } else {
        ArvexNavigationUnselectedColor
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(ItemHeight)
            .selectable(
                selected = selected,
                onClick = onSelect,
                role = Role.Tab,
            )
            .semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = capsuleWidth, height = CapsuleHeight)
                .then(
                    if (selected) {
                        Modifier
                            .background(ArvexNavigationIndicatorColor, CircleShape)
                            .testTag(ArvexNavigationRailCapsuleTestTag)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(destination.iconRes),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
