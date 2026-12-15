package com.arvex.gaming.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arvex.gaming.R
import com.arvex.gaming.core.data.game.GameIconProvider
import com.arvex.gaming.core.data.game.GameIconStyle
import com.arvex.gaming.core.designsystem.component.ArvexIconTile
import com.arvex.gaming.core.designsystem.component.ArvexScreenScaffold
import com.arvex.gaming.core.designsystem.component.ArvexSectionHeader
import com.arvex.gaming.core.designsystem.component.ArvexStatusChip
import com.arvex.gaming.core.designsystem.component.ArvexStatusTone
import com.arvex.gaming.core.domain.BatteryReading
import com.arvex.gaming.core.domain.CpuUtilizationReading
import com.arvex.gaming.core.domain.FeaturedAction
import com.arvex.gaming.core.domain.FeaturedItem
import com.arvex.gaming.core.domain.FeaturedKind
import com.arvex.gaming.core.domain.MemoryReading
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.MetricUnavailability
import com.arvex.gaming.core.domain.PerformanceSnapshot
import com.arvex.gaming.core.domain.SuggestedGame
import com.arvex.gaming.core.domain.ThermalStatus
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.feature.game.GameHideDialog
import com.arvex.gaming.feature.game.GameManagementSheet
import com.arvex.gaming.feature.game.rememberGameArtwork
import com.arvex.gaming.ui.theme.ARVEXTheme
import com.arvex.gaming.ui.theme.ArvexColors
import com.arvex.gaming.ui.theme.ArvexSpacing
import java.util.Locale

/** Stable hook for the featured banner pager. */
internal const val HomeFeaturedTestTag: String = "arvex.home.featured"

/** Stable hook for the featured pagination dots. */
internal const val HomeFeaturedDotsTestTag: String = "arvex.home.featured.dots"

/** Stable hook for the compact CPU-unavailable explanation. */
internal const val HomeCpuUnavailableTestTag: String = "arvex.home.cpu_unavailable"

/** Stable hook for the recently played row. */
internal const val HomeRecentlyPlayedTestTag: String = "arvex.home.recent"

/** Stable hook for the installed games row. */
internal const val HomeInstalledTestTag: String = "arvex.home.installed"

/** Stable hook for the performance overview. */
internal const val HomePerformanceTestTag: String = "arvex.home.performance"

/** Stable hook for the Performance Center entry. */
internal const val HomePerformanceCenterTestTag: String = "arvex.home.performance_center"

/** Stable hook for the suggestion row. */
internal const val HomeSuggestedTestTag: String = "arvex.home.suggested"

/** Stable hook for the action message. */
internal const val HomeMessageTestTag: String = "arvex.home.message"

/** Stable hook for one icon-only game tile. */
internal fun homeGameTileTestTag(packageName: PackageName): String =
    "arvex.home.tile.${packageName.value}"

/** Stable hook for one suggestion card. */
internal fun homeSuggestionTestTag(id: String): String = "arvex.home.suggestion.$id"

/** Stable hook for one featured banner page. */
internal fun homeFeaturedPageTestTag(id: String): String = "arvex.home.featured.$id"

/** Icon-only tile edge; comfortably above the 48 dp minimum target. */
private val HOME_TILE_SIZE = 76.dp

/**
 * Home, a gaming-launcher dashboard built from real data.
 *
 * Structure, in the approved order (ADR 0010): a compact branded header, the featured banner, then
 * Recently Played, Installed Games, Performance Overview and Suggested Games. The banner is a local
 * editorial carousel with manual paging only; it hides completely when the catalog has nothing
 * valid. There is no advertisement, no sponsored placement and no tracking.
 *
 * Recently Played and Installed Games are icon-only rows on 12 dp rounded squares: the game name is
 * never drawn and exists only for accessibility services. Tap launches the game; long press opens
 * the shared management sheet. Performance Overview shows only values Android actually reported,
 * and adapts to the metrics this device supports. Suggested Games is the bundled editorial catalog,
 * never a paid or tracked placement.
 *
 * The shell owns the window insets, so [ArvexScreenScaffold] adds none. Horizontal padding follows
 * the window width class, and the content is centred and capped at 1200 dp on large windows.
 *
 * @param iconProvider optional; `null` renders the approved fallback artwork, which keeps the
 *   screen testable without `PackageManager`.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onLaunch: (Game) -> Unit,
    onOpenManagement: (Game) -> Unit,
    onDismissManagement: () -> Unit,
    onViewAllGames: () -> Unit,
    onFeaturedAction: (FeaturedItem) -> Unit,
    onSuggestionClick: (SuggestedGame) -> Unit,
    onDismissMessage: () -> Unit,
    onRequestAppInfo: (Game) -> Unit,
    onRequestUninstall: (Game) -> Unit,
    onHide: (Game) -> Unit,
    modifier: Modifier = Modifier,
    onRefresh: () -> Unit = {},
    iconProvider: GameIconProvider? = null,
) {
    var isHideDialogVisible by rememberSaveable { mutableStateOf(false) }
    var isPerformanceDetailsVisible by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalPadding = when {
            maxWidth >= 840.dp -> ArvexSpacing.screenExpanded
            maxWidth >= 600.dp -> ArvexSpacing.screenMedium
            else -> ArvexSpacing.screenCompact
        }
        val fontScale = LocalDensity.current.fontScale
        // A compact-height window is a landscape phone (or a short split screen), not a tablet.
        val compactHeight = maxHeight < 480.dp
        val performanceColumns = homePerformanceColumns(width = maxWidth, fontScale = fontScale)
        val bannerHeight = homeBannerHeight(compactHeight = compactHeight, fontScale = fontScale)
        val sectionSpacing = homeSectionSpacing(compactHeight)
        val sideBySideRows = homeUsesSideBySideRows(maxWidth)

        ArvexScreenScaffold(horizontalPadding = horizontalPadding) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 1200.dp)
                        .fillMaxWidth()
                        .padding(top = ArvexSpacing.extraSmall),
                    verticalArrangement = Arrangement.spacedBy(sectionSpacing),
                ) {
                    HomeHeader()

                    state.message?.let { message ->
                        HomeMessageBar(
                            message = message,
                            onDismiss = onDismissMessage,
                        )
                    }

                    FeaturedSection(
                        items = state.featured,
                        height = bannerHeight,
                        onAction = onFeaturedAction,
                    )

                    // On a medium or wider window the two icon rows pair up side by side, which
                    // keeps the landscape Home short enough to reach the metrics without scrolling
                    // past two half-empty rows. A compact window keeps them stacked.
                    if (sideBySideRows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.extraLarge),
                            verticalAlignment = Alignment.Top,
                        ) {
                            RecentlyPlayedSection(
                                state = state.recent,
                                iconProvider = iconProvider,
                                onLaunch = onLaunch,
                                onOpenManagement = onOpenManagement,
                                modifier = Modifier.weight(1f),
                            )
                            InstalledGamesSection(
                                state = state.installed,
                                iconProvider = iconProvider,
                                onLaunch = onLaunch,
                                onOpenManagement = onOpenManagement,
                                onViewAllGames = onViewAllGames,
                                onRefresh = onRefresh,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        RecentlyPlayedSection(
                            state = state.recent,
                            iconProvider = iconProvider,
                            onLaunch = onLaunch,
                            onOpenManagement = onOpenManagement,
                        )
                        InstalledGamesSection(
                            state = state.installed,
                            iconProvider = iconProvider,
                            onLaunch = onLaunch,
                            onOpenManagement = onOpenManagement,
                            onViewAllGames = onViewAllGames,
                            onRefresh = onRefresh,
                        )
                    }

                    PerformanceOverviewSection(
                        state = state.performance,
                        columns = performanceColumns,
                        onShowDetails = { isPerformanceDetailsVisible = true },
                    )

                    SuggestedGamesSection(
                        state = state.suggested,
                        onSuggestionClick = onSuggestionClick,
                    )
                }
            }
        }
    }

    state.managementGame?.let { game ->
        GameManagementSheet(
            game = game,
            platformLabel = stringResource(R.string.home_platform_android),
            iconProvider = iconProvider,
            onDismiss = {
                isHideDialogVisible = false
                onDismissManagement()
            },
            onAppInfo = { onRequestAppInfo(game) },
            onHide = { isHideDialogVisible = true },
            onUninstall = { onRequestUninstall(game) },
            // Home launches on tap, so the sheet intentionally has no Launch or favorite row.
        )

        if (isHideDialogVisible) {
            GameHideDialog(
                game = game,
                onConfirm = {
                    isHideDialogVisible = false
                    onHide(game)
                },
                onDismiss = { isHideDialogVisible = false },
            )
        }
    }

    if (isPerformanceDetailsVisible) {
        PerformanceDetailsDialog(
            snapshot = (state.performance as? HomePerformanceState.Content)?.snapshot,
            onDismiss = { isPerformanceDetailsVisible = false },
        )
    }
}

/** Compact brand row: the approved ARVEX lockup and the profile/settings entry. */
@Composable
private fun HomeHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
    ) {
        Image(
            painter = painterResource(R.drawable.arvex_brand_lockup),
            contentDescription = stringResource(R.string.home_brand_description),
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(40.dp),
        )
        Box(modifier = Modifier.weight(1f))
        HeaderGlyph(
            iconRes = R.drawable.arvex_icon_profile,
            description = stringResource(R.string.home_brand_profile),
        )
    }
}

/**
 * A header glyph with no click action, because there is no approved destination yet. The
 * description says so instead of pretending the action works.
 */
@Composable
private fun HeaderGlyph(iconRes: Int, description: String) {
    Box(modifier = Modifier.size(ArvexSpacing.huge), contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            tint = ArvexColors.textDisabled,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun RecentlyPlayedSection(
    state: HomeRecentState,
    iconProvider: GameIconProvider?,
    onLaunch: (Game) -> Unit,
    onOpenManagement: (Game) -> Unit,
    modifier: Modifier = Modifier,
) {
    HomeSection(
        title = stringResource(R.string.home_section_recently_played),
        modifier = modifier,
        contentSpacing = ArvexSpacing.small,
    ) {
        when (state) {
            HomeRecentState.Loading -> HomeNotice(
                message = stringResource(R.string.home_loading_recent),
            )

            is HomeRecentState.Content -> if (state.games.isEmpty()) {
                HomeNotice(
                    message = stringResource(R.string.home_empty_recently_played_message),
                )
            } else {
                GameIconRow(
                    games = state.games,
                    iconProvider = iconProvider,
                    onLaunch = onLaunch,
                    onOpenManagement = onOpenManagement,
                    modifier = Modifier.testTag(HomeRecentlyPlayedTestTag),
                )
            }

            HomeRecentState.LibraryUnavailable -> HomeNotice(
                message = stringResource(R.string.home_recent_library_unavailable),
            )

            HomeRecentState.HistoryUnavailable -> HomeNotice(
                message = stringResource(R.string.home_recent_history_unavailable),
            )
        }
    }
}

@Composable
private fun InstalledGamesSection(
    state: HomeInstalledState,
    iconProvider: GameIconProvider?,
    onLaunch: (Game) -> Unit,
    onOpenManagement: (Game) -> Unit,
    onViewAllGames: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HomeSection(
        title = stringResource(R.string.home_section_installed_games),
        modifier = modifier,
        actionLabel = stringResource(R.string.home_view_all),
        onActionClick = onViewAllGames,
        contentSpacing = ArvexSpacing.small,
    ) {
        when (state) {
            HomeInstalledState.Loading -> HomeNotice(
                message = stringResource(R.string.home_loading_installed),
            )

            is HomeInstalledState.Content -> if (state.games.isEmpty()) {
                HomeNotice(
                    title = stringResource(R.string.home_empty_installed_title),
                    message = stringResource(R.string.home_empty_installed_message),
                )
            } else {
                GameIconRow(
                    games = state.games,
                    iconProvider = iconProvider,
                    onLaunch = onLaunch,
                    onOpenManagement = onOpenManagement,
                    modifier = Modifier.testTag(HomeInstalledTestTag),
                )
            }

            is HomeInstalledState.Failed -> HomeNotice(
                title = stringResource(R.string.home_installed_failed_title),
                message = stringResource(
                    when (state.reason) {
                        is HomeLibraryFailure.Discovery ->
                            R.string.home_installed_discovery_failed

                        HomeLibraryFailure.Overrides ->
                            R.string.home_installed_overrides_failed
                    },
                ),
                actionLabel = stringResource(R.string.home_installed_retry),
                onAction = onRefresh,
            )
        }
    }
}

/**
 * One horizontal, icon-only game row.
 *
 * Tiles are keyed by package name, so a library update never reorders artwork by identity. Home
 * asks for the full-bleed style so an adaptive icon fills its 12 dp rounded square instead of
 * arriving with the launcher's own circular mask (ADR 0010). The visible name is never drawn; each
 * tile exposes it through its accessibility description.
 */
@Composable
private fun GameIconRow(
    games: List<Game>,
    iconProvider: GameIconProvider?,
    onLaunch: (Game) -> Unit,
    onOpenManagement: (Game) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
        contentPadding = PaddingValues(vertical = ArvexSpacing.extraSmall),
    ) {
        items(games, key = { game -> game.packageName.value }) { game ->
            val artwork = rememberGameArtwork(
                iconProvider = iconProvider,
                packageName = game.packageName,
                style = GameIconStyle.FullBleed,
            )
            ArvexIconTile(
                gameName = game.displayName,
                artwork = artwork,
                onClick = { onLaunch(game) },
                onLongClick = { onOpenManagement(game) },
                onClickLabel = stringResource(R.string.home_tile_open),
                onLongClickLabel = stringResource(R.string.home_tile_manage),
                modifier = Modifier
                    .width(HOME_TILE_SIZE)
                    .testTag(homeGameTileTestTag(game.packageName)),
            )
        }
    }
}

/** One Home section: its heading and its body, separated by the approved 12 dp gap. */
@Composable
internal fun HomeSection(
    title: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    contentSpacing: Dp = ArvexSpacing.small,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(contentSpacing),
    ) {
        ArvexSectionHeader(
            title = title,
            supportingText = supportingText,
            actionLabel = actionLabel,
            onActionClick = onActionClick,
        )
        content()
    }
}

/**
 * A quiet, compact status panel used where a big empty state would dominate Home. It carries no
 * glyph, so the fallback gamepad is not repeated down the screen.
 */
@Composable
internal fun HomeNotice(
    message: String,
    title: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ArvexColors.surfaceElevated,
        shape = RoundedCornerShape(ArvexSpacing.medium),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ArvexSpacing.large, vertical = ArvexSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall),
        ) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = ArvexColors.onSurface,
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = ArvexColors.onSurfaceVariant,
            )
            if (actionLabel != null && onAction != null) {
                TextButton(
                    onClick = onAction,
                    modifier = Modifier.heightIn(min = ArvexSpacing.minTouchTarget),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = ArvexColors.accentText,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeMessageBar(
    message: HomeMessage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = message.gameName.orEmpty()
    val text = when (message.kind) {
        HomeMessageKind.GameHidden ->
            stringResource(R.string.home_message_hidden, name)

        HomeMessageKind.ActionFailed ->
            stringResource(R.string.home_message_failed)

        // Launch failures name the real reason and never claim that the game started.
        HomeMessageKind.LaunchNotInstalled ->
            stringResource(R.string.gamespace_launch_not_installed, name)

        HomeMessageKind.LaunchDisabled ->
            stringResource(R.string.gamespace_launch_disabled, name)

        HomeMessageKind.LaunchTargetMissing ->
            stringResource(R.string.gamespace_launch_target_missing, name)

        HomeMessageKind.LaunchUnsupportedPlatform ->
            stringResource(R.string.gamespace_launch_unsupported_platform)

        HomeMessageKind.LaunchRestricted ->
            stringResource(R.string.gamespace_launch_restricted, name)

        HomeMessageKind.LaunchFailed ->
            stringResource(R.string.gamespace_launch_failed, name)

        HomeMessageKind.AppInfoUnavailable ->
            stringResource(R.string.gamespace_app_info_unavailable)

        HomeMessageKind.UninstallUnavailable ->
            stringResource(R.string.gamespace_uninstall_unavailable)

        HomeMessageKind.DestinationUnavailable ->
            stringResource(R.string.home_message_destination_unavailable, name)
    }
    val tint = when (message.kind) {
        HomeMessageKind.GameHidden -> ArvexColors.onBackground
        else -> ArvexColors.error
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(HomeMessageTestTag),
        shape = RoundedCornerShape(ArvexSpacing.small),
        color = ArvexColors.surfaceElevated,
        contentColor = ArvexColors.onBackground,
    ) {
        Row(
            modifier = Modifier.padding(
                start = ArvexSpacing.large,
                end = ArvexSpacing.small,
                top = ArvexSpacing.extraSmall,
                bottom = ArvexSpacing.extraSmall,
            ),
            horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = tint,
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = ArvexSpacing.minTouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.gamespace_message_dismiss),
                    style = MaterialTheme.typography.labelLarge,
                    color = ArvexColors.accentText,
                )
            }
        }
    }
}

/** Whole gigabytes with one decimal, using the device locale's separator. */
internal fun formatGigabytes(bytes: Long): String {
    if (bytes <= 0L) return "0"
    val gigabytes = bytes / (1024.0 * 1024.0 * 1024.0)
    return String.format(Locale.getDefault(), "%.1f", gigabytes)
}

@Preview(name = "Home dashboard", widthDp = 360, heightDp = 900, showBackground = true)
@Composable
private fun HomeScreenPreview() {
    ARVEXTheme {
        HomeScreen(
            state = HomeUiState(),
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
