package com.arvex.gaming.feature.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arvex.gaming.R
import com.arvex.gaming.core.data.game.GameIconProvider
import com.arvex.gaming.core.data.game.GameIconStyle
import com.arvex.gaming.core.designsystem.component.ArvexIconTile
import com.arvex.gaming.core.designsystem.component.ArvexScreenScaffold
import com.arvex.gaming.core.domain.PermissionKind
import com.arvex.gaming.core.domain.PermissionState
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.feature.game.rememberGameArtwork
import com.arvex.gaming.ui.theme.ARVEXTheme
import com.arvex.gaming.ui.theme.ArvexColors
import com.arvex.gaming.ui.theme.ArvexSpacing

/** Test tag of the onboarding root. */
const val OnboardingTestTag: String = "arvex.onboarding"

/** Test tag of the step indicator. */
const val OnboardingStepsTestTag: String = "arvex.onboarding.steps"

/** Test tag of the Advanced device tools card, which has no PermissionKind. */
const val OnboardingAdvancedToolsTestTag: String = "arvex.onboarding.permission.advanced"

/** Test tag of one permission card. */
fun onboardingPermissionTestTag(kind: PermissionKind): String =
    "arvex.onboarding.permission.${kind.name.lowercase()}"

/** Test tag of one discovered-game icon on Ready. */
fun onboardingGameTestTag(packageName: String): String = "arvex.onboarding.game.$packageName"

/** Test tag of one Ready summary row; the suffix states whether the row is OK or needs care. */
fun onboardingReadyStatusTestTag(row: String, ok: Boolean): String =
    "arvex.onboarding.ready.$row.${if (ok) "ok" else "warn"}"

/** Test tag of the Enter ARVEX action. */
const val OnboardingEnterTestTag: String = "arvex.onboarding.enter"

/** Test tag of the Get Started action. */
const val OnboardingGetStartedTestTag: String = "arvex.onboarding.get_started"

/** Tile edge of the Ready icon shelf; the shared Home tile component is used at this size. */
private val ReadyShelfTileSize = 76.dp

/** Welcome brand lockup height: about 33% larger than the former 48 dp, keeping proportions. */
private val WelcomeLogoHeight = 64.dp

/**
 * The onboarding screens, adapted from the approved reference board.
 *
 * This screen renders outside the adaptive shell, so it passes [WindowInsets.safeDrawing] to
 * [ArvexScreenScaffold] itself. The background still fills the whole window, and every control
 * stays clear of the status bar, cutout, navigation bar and gesture indicator.
 *
 * The visible steps come from [OnboardingUiState.visibleSteps]: optional setup appears only when
 * a real permission is actionable, so production runs Welcome → Getting ready → Ready. The step
 * bar count and position are derived from that list; no index is hardcoded.
 *
 * Each step keeps a scrollable content area and a fixed action bar. On wide, short windows with a
 * normal font scale it uses two columns: branding and headings on the left, cards and results on
 * the right. Compact screens and large font scales use one scrollable column. Short windows use
 * compact spacing, a smaller Ready badge and a height-adapted icon shelf without reducing text.
 *
 * Every status, count and icon comes from a real read. Features that are not available yet say
 * "Coming soon", optional setup says "Setup later" and never offers a grant button, and the Ready
 * subtitle claims a ready library only when discovery answered.
 */
@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onGetStarted: () -> Unit,
    onContinueFromPermissions: () -> Unit,
    onSkipPreparation: () -> Unit,
    onContinuePreparation: () -> Unit,
    onBack: () -> Unit,
    onEnter: () -> Unit,
    modifier: Modifier = Modifier,
    iconProvider: GameIconProvider? = null,
    onRetryEnter: () -> Unit = onEnter,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize().testTag(OnboardingTestTag)) {
        val horizontalPadding = when {
            maxWidth >= 840.dp -> ArvexSpacing.screenExpanded
            maxWidth >= 600.dp -> ArvexSpacing.screenMedium
            else -> ArvexSpacing.screenCompact
        }
        val twoColumn = onboardingUsesTwoColumns(
            width = maxWidth,
            height = maxHeight,
            fontScale = LocalDensity.current.fontScale,
        )
        val compact = onboardingUsesCompactLayout(height = maxHeight)
        val shelfTileSize = onboardingShelfTileSize(windowHeight = maxHeight)
        val visibleSteps = state.visibleSteps
        val stepProgress = onboardingStepProgress(steps = visibleSteps, step = state.step)
        ArvexScreenScaffold(
            horizontalPadding = horizontalPadding,
            scrollable = false,
            windowInsets = WindowInsets.safeDrawing,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .widthIn(max = 960.dp)
                    .align(Alignment.CenterHorizontally),
            ) {
                when (state.step) {
                    OnboardingStep.Welcome -> WelcomeStep(
                        twoColumn = twoColumn,
                        compact = compact,
                        onGetStarted = onGetStarted,
                    )

                    OnboardingStep.Permissions -> PermissionsStep(
                        twoColumn = twoColumn,
                        compact = compact,
                        stepProgress = stepProgress,
                        onContinue = onContinueFromPermissions,
                        onBack = onBack,
                    )

                    OnboardingStep.Preparation -> PreparationStep(
                        state = state,
                        twoColumn = twoColumn,
                        compact = compact,
                        stepProgress = stepProgress,
                        onSkip = onSkipPreparation,
                        onContinue = onContinuePreparation,
                        onBack = onBack,
                    )

                    OnboardingStep.Ready -> ReadyStep(
                        state = state,
                        twoColumn = twoColumn,
                        compact = compact,
                        stepProgress = stepProgress,
                        shelfTileSize = shelfTileSize,
                        onEnter = onEnter,
                        onRetryEnter = onRetryEnter,
                        onBack = onBack,
                        iconProvider = iconProvider,
                    )
                }
            }
        }
    }
}

/**
 * Shared step frame: optional step bar at the top, a scrollable content area and a fixed action
 * bar at the bottom. In two-column mode the left and right parts sit side by side and scroll on
 * their own; each column centers its content when it fits and scrolls when it does not. In
 * single-column mode they stack in the same scroll area.
 */
@Composable
private fun ColumnScope.StepFrame(
    twoColumn: Boolean,
    compact: Boolean,
    actions: @Composable () -> Unit,
    left: @Composable ColumnScope.() -> Unit,
    right: @Composable ColumnScope.() -> Unit,
    stepProgress: Pair<Int, Int>? = null,
    onBack: () -> Unit = {},
) {
    val columnSpacing = if (compact) ArvexSpacing.medium else ArvexSpacing.large
    val barSpacing = if (compact) ArvexSpacing.small else ArvexSpacing.large
    Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
        if (stepProgress != null) {
            OnboardingStepBar(
                stepIndex = stepProgress.first,
                stepCount = stepProgress.second,
                onBack = onBack,
            )
            Spacer(modifier = Modifier.height(barSpacing))
        }
        if (twoColumn) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag(OnboardingTwoColumnTestTag),
                horizontalArrangement = Arrangement.spacedBy(
                    if (compact) ArvexSpacing.large else ArvexSpacing.extraLarge,
                ),
            ) {
                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .heightIn(min = maxHeight)
                            .padding(end = ArvexSpacing.extraSmall),
                        verticalArrangement = Arrangement.spacedBy(
                            columnSpacing,
                            Alignment.CenterVertically,
                        ),
                        content = left,
                    )
                }
                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .heightIn(min = maxHeight),
                        verticalArrangement = Arrangement.spacedBy(
                            columnSpacing,
                            Alignment.CenterVertically,
                        ),
                        content = right,
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(columnSpacing),
                ) {
                    left()
                    right()
                }
            }
        }
        Spacer(modifier = Modifier.height(barSpacing))
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = if (twoColumn) Alignment.CenterEnd else Alignment.Center,
        ) {
            Box(modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
                actions()
            }
        }
    }
}

@Composable
private fun ColumnScope.WelcomeStep(
    twoColumn: Boolean,
    compact: Boolean,
    onGetStarted: () -> Unit,
) {
    StepFrame(
        twoColumn = twoColumn,
        compact = compact,
        actions = {
            OnboardingPrimaryButton(
                text = stringResource(R.string.onboarding_get_started),
                iconRes = R.drawable.arvex_nav_gamepad,
                onClick = onGetStarted,
                modifier = Modifier.testTag(OnboardingGetStartedTestTag),
            )
        },
        left = {
            Image(
                painter = painterResource(R.drawable.arvex_brand_lockup),
                contentDescription = stringResource(R.string.home_brand_description),
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(WelcomeLogoHeight),
            )
            Column(verticalArrangement = Arrangement.spacedBy(ArvexSpacing.small)) {
                Text(
                    text = stringResource(R.string.onboarding_tagline),
                    style = MaterialTheme.typography.headlineLarge,
                    color = ArvexColors.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(3.dp)
                        .background(ArvexColors.primary, RoundedCornerShape(2.dp)),
                )
                Text(
                    text = stringResource(R.string.onboarding_welcome_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = ArvexColors.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.onboarding_offline_note),
                style = MaterialTheme.typography.bodyMedium,
                color = ArvexColors.onSurfaceVariant,
            )
        },
        right = {
            OnboardingFeatureRow(
                iconRes = R.drawable.arvex_nav_gamepad,
                title = stringResource(R.string.onboarding_feature_gamespace_title),
                subtitle = stringResource(R.string.onboarding_feature_gamespace_subtitle),
                comingSoon = false,
                compact = compact,
            )
            OnboardingFeatureRow(
                iconRes = R.drawable.arvex_icon_cpu,
                title = stringResource(R.string.onboarding_feature_performance_title),
                subtitle = stringResource(R.string.onboarding_feature_performance_subtitle),
                comingSoon = true,
                compact = compact,
            )
            OnboardingFeatureRow(
                iconRes = R.drawable.arvex_icon_layers,
                title = stringResource(R.string.onboarding_feature_gamebar_title),
                subtitle = stringResource(R.string.onboarding_feature_gamebar_subtitle),
                comingSoon = true,
                compact = compact,
            )
        },
    )
}

@Composable
private fun OnboardingFeatureRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    comingSoon: Boolean,
    compact: Boolean,
) {
    val verticalPadding = if (compact) ArvexSpacing.small else ArvexSpacing.medium
    val iconContainerSize = if (compact) 32.dp else 40.dp
    val iconSize = if (compact) 18.dp else 20.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ArvexColors.surface, RoundedCornerShape(ArvexSpacing.medium))
            .border(1.dp, ArvexColors.outline, RoundedCornerShape(ArvexSpacing.medium))
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = ArvexSpacing.medium, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(
            if (compact) ArvexSpacing.small else ArvexSpacing.medium,
        ),
    ) {
        Box(
            modifier = Modifier
                .size(iconContainerSize)
                .background(ArvexColors.surfaceElevated, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = ArvexColors.accentText,
                modifier = Modifier.size(iconSize),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = ArvexColors.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ArvexColors.onSurfaceVariant,
            )
            if (comingSoon) {
                Spacer(modifier = Modifier.height(ArvexSpacing.extraSmall))
                OnboardingPill(text = stringResource(R.string.onboarding_feature_coming_soon))
            }
        }
    }
}

@Composable
private fun ColumnScope.PermissionsStep(
    twoColumn: Boolean,
    compact: Boolean,
    stepProgress: Pair<Int, Int>?,
    onContinue: () -> Unit,
    onBack: () -> Unit,
) {
    StepFrame(
        twoColumn = twoColumn,
        compact = compact,
        stepProgress = stepProgress,
        onBack = onBack,
        actions = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
            ) {
                TextButton(
                    onClick = onContinue,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ArvexSpacing.minTouchTarget),
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_skip_for_now),
                        style = MaterialTheme.typography.labelLarge,
                        color = ArvexColors.accentText,
                        textAlign = TextAlign.Center,
                    )
                }
                OnboardingPrimaryButton(
                    text = stringResource(R.string.onboarding_continue),
                    iconRes = R.drawable.arvex_icon_chevron_right,
                    onClick = onContinue,
                    modifier = Modifier.weight(1f),
                )
            }
        },
        left = {
            StepHeading(
                title = stringResource(R.string.onboarding_permissions_title),
                subtitle = stringResource(R.string.onboarding_permissions_subtitle),
            )
        },
        right = {
            SetupCard(
                title = stringResource(R.string.onboarding_usage_title),
                subtitle = stringResource(R.string.onboarding_usage_subtitle),
                iconRes = R.drawable.arvex_icon_activity,
                pill = stringResource(R.string.onboarding_permission_setup_later),
                compact = compact,
                modifier = Modifier.testTag(onboardingPermissionTestTag(PermissionKind.USAGE_ACCESS)),
            )
            SetupCard(
                title = stringResource(R.string.onboarding_overlay_title),
                subtitle = stringResource(R.string.onboarding_overlay_subtitle),
                iconRes = R.drawable.arvex_icon_layers,
                pill = stringResource(R.string.onboarding_permission_setup_later),
                compact = compact,
                modifier = Modifier.testTag(
                    onboardingPermissionTestTag(PermissionKind.DRAW_OVER_OTHER_APPS),
                ),
            )
            SetupCard(
                title = stringResource(R.string.onboarding_notifications_title),
                subtitle = stringResource(R.string.onboarding_notifications_subtitle),
                iconRes = R.drawable.arvex_icon_bell,
                pill = stringResource(R.string.onboarding_permission_setup_later),
                compact = compact,
                modifier = Modifier.testTag(
                    onboardingPermissionTestTag(PermissionKind.NOTIFICATIONS),
                ),
            )
            SetupCard(
                title = stringResource(R.string.onboarding_shizuku_title),
                subtitle = stringResource(R.string.onboarding_shizuku_subtitle),
                iconRes = R.drawable.arvex_nav_tools,
                pill = stringResource(R.string.onboarding_permission_coming_soon),
                compact = compact,
                modifier = Modifier.testTag(OnboardingAdvancedToolsTestTag),
            )
        },
    )
}

@Composable
private fun SetupCard(
    title: String,
    subtitle: String,
    @DrawableRes iconRes: Int,
    pill: String,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val contentPadding = if (compact) ArvexSpacing.small else ArvexSpacing.medium
    val iconContainerSize = if (compact) 32.dp else 40.dp
    val iconSize = if (compact) 18.dp else 20.dp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(ArvexColors.surfaceElevated, RoundedCornerShape(ArvexSpacing.medium))
            .border(1.dp, ArvexColors.outline, RoundedCornerShape(ArvexSpacing.medium))
            .semantics(mergeDescendants = true) {}
            .padding(contentPadding),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(
            if (compact) ArvexSpacing.small else ArvexSpacing.medium,
        ),
    ) {
        Box(
            modifier = Modifier
                .size(iconContainerSize)
                .background(ArvexColors.surface, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = ArvexColors.accentText,
                modifier = Modifier.size(iconSize),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = ArvexColors.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ArvexColors.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(ArvexSpacing.extraSmall))
            OnboardingPill(text = pill)
        }
    }
}

@Composable
private fun OnboardingPill(text: String) {
    Box(
        modifier = Modifier
            .background(ArvexColors.surface, RoundedCornerShape(50))
            .border(1.dp, ArvexColors.outline, RoundedCornerShape(50))
            .padding(horizontal = ArvexSpacing.medium, vertical = ArvexSpacing.extraSmall),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = ArvexColors.onSurfaceVariant,
        )
    }
}

@Composable
private fun ColumnScope.PreparationStep(
    state: OnboardingUiState,
    twoColumn: Boolean,
    compact: Boolean,
    stepProgress: Pair<Int, Int>?,
    onSkip: () -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit,
) {
    StepFrame(
        twoColumn = twoColumn,
        compact = compact,
        stepProgress = stepProgress,
        onBack = onBack,
        actions = {
            if (state.preparationRunning) {
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ArvexSpacing.minTouchTarget),
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_skip),
                        style = MaterialTheme.typography.labelLarge,
                        color = ArvexColors.accentText,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                OnboardingPrimaryButton(
                    text = stringResource(R.string.onboarding_continue),
                    iconRes = R.drawable.arvex_icon_chevron_right,
                    onClick = onContinue,
                )
            }
        },
        left = {
            StepHeading(
                title = stringResource(R.string.onboarding_preparation_title),
                subtitle = stringResource(R.string.onboarding_preparation_subtitle),
            )
        },
        right = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ArvexColors.surfaceElevated, RoundedCornerShape(ArvexSpacing.medium))
                    .border(1.dp, ArvexColors.outline, RoundedCornerShape(ArvexSpacing.medium))
                    .padding(if (compact) ArvexSpacing.medium else ArvexSpacing.large),
                verticalArrangement = Arrangement.spacedBy(
                    if (compact) ArvexSpacing.small else ArvexSpacing.medium,
                ),
            ) {
                PrepRow(
                    step = state.preferencesLoaded,
                    label = if (state.preferencesLoaded == PrepStepState.Unavailable) {
                        stringResource(R.string.onboarding_prep_unavailable)
                    } else {
                        stringResource(R.string.onboarding_prep_preferences)
                    },
                )
                HorizontalDivider(color = ArvexColors.outline)
                PrepRow(
                    step = state.historyLoaded,
                    label = if (state.historyLoaded == PrepStepState.Unavailable) {
                        stringResource(R.string.onboarding_prep_unavailable)
                    } else {
                        stringResource(R.string.onboarding_prep_history)
                    },
                )
                HorizontalDivider(color = ArvexColors.outline)
                GamesPrepRow(result = state.games)
                HorizontalDivider(color = ArvexColors.outline)
                DevicePrepRow(result = state.device)
            }
        },
    )
}

@Composable
private fun GamesPrepRow(result: PrepGamesResult) {
    val (step, label) = when (result) {
        PrepGamesResult.NotStarted -> PrepStepState.Waiting to
            stringResource(R.string.onboarding_prep_games)
        PrepGamesResult.Scanning -> PrepStepState.Running to
            stringResource(R.string.onboarding_prep_games)
        is PrepGamesResult.Found -> PrepStepState.Done to
            if (result.games.isEmpty()) {
                stringResource(R.string.onboarding_prep_games_zero)
            } else {
                pluralStringResource(
                    R.plurals.onboarding_prep_games_done,
                    result.games.size,
                    result.games.size,
                )
            }
        PrepGamesResult.Failed,
        PrepGamesResult.Skipped,
        -> PrepStepState.Unavailable to
            stringResource(R.string.onboarding_prep_games_failed)
    }
    PrepRow(step = step, label = label)
}

@Composable
private fun DevicePrepRow(result: PrepDeviceResult) {
    val step: PrepStepState
    val label: String
    when (result) {
        PrepDeviceResult.NotStarted, PrepDeviceResult.Checking -> {
            step = PrepStepState.Running
            label = stringResource(R.string.onboarding_prep_device)
        }
        is PrepDeviceResult.Checked -> {
            step = when {
                result.totalCount <= 0 || result.availableCount <= 0 -> PrepStepState.Unavailable
                result.availableCount < result.totalCount -> PrepStepState.Partial
                else -> PrepStepState.Done
            }
            label = pluralStringResource(
                R.plurals.onboarding_prep_device_done,
                result.totalCount,
                result.availableCount,
                result.totalCount,
            )
        }
        PrepDeviceResult.Unavailable, PrepDeviceResult.Skipped -> {
            step = PrepStepState.Unavailable
            label = stringResource(R.string.onboarding_prep_unavailable)
        }
    }
    PrepRow(step = step, label = label)
}

/** One restrained preparation row: small outlined indicator, 14 dp glyph, label. */
@Composable
private fun PrepRow(step: PrepStepState, label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.medium),
    ) {
        when (step) {
            PrepStepState.Done -> Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(ArvexColors.surface, CircleShape)
                    .border(1.dp, ArvexColors.outlineStrong, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.arvex_icon_check),
                    contentDescription = null,
                    tint = ArvexColors.success,
                    modifier = Modifier.size(14.dp),
                )
            }

            PrepStepState.Running -> Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = ArvexColors.primary,
                    strokeWidth = 2.dp,
                )
            }

            PrepStepState.Waiting -> Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(ArvexColors.surface, CircleShape)
                    .border(1.dp, ArvexColors.outlineStrong, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(ArvexColors.onSurfaceVariant, CircleShape),
                )
            }

            PrepStepState.Partial,
            PrepStepState.Unavailable,
            -> Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(ArvexColors.surface, CircleShape)
                    .border(1.dp, ArvexColors.outlineStrong, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.arvex_icon_info),
                    contentDescription = null,
                    tint = ArvexColors.warning,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = if (step == PrepStepState.Done) {
                ArvexColors.onSurface
            } else {
                ArvexColors.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun ColumnScope.ReadyStep(
    state: OnboardingUiState,
    twoColumn: Boolean,
    compact: Boolean,
    stepProgress: Pair<Int, Int>?,
    shelfTileSize: Dp,
    onEnter: () -> Unit,
    onRetryEnter: () -> Unit,
    onBack: () -> Unit,
    iconProvider: GameIconProvider?,
) {
    val centered = !twoColumn
    StepFrame(
        twoColumn = twoColumn,
        compact = compact,
        stepProgress = stepProgress,
        onBack = onBack,
        actions = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
            ) {
                OnboardingPrimaryButton(
                    text = stringResource(R.string.onboarding_enter),
                    iconRes = R.drawable.arvex_nav_gamepad,
                    onClick = if (state.completionFailed) onRetryEnter else onEnter,
                    enabled = !state.isCompleting,
                    modifier = Modifier.testTag(OnboardingEnterTestTag),
                )
                if (state.completionFailed) {
                    Text(
                        text = stringResource(R.string.gamespace_message_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = ArvexColors.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        left = {
            ReadyHero(
                state = state,
                centered = centered,
                compact = compact,
            )
        },
        right = {
            ReadySummaryCard(state = state, compact = compact)
            DiscoveredShelf(
                state = state,
                iconProvider = iconProvider,
                tileSize = shelfTileSize,
            )
            Text(
                text = stringResource(R.string.onboarding_ready_optional_note),
                style = MaterialTheme.typography.bodySmall,
                color = ArvexColors.onSurfaceVariant,
            )
        },
    )
}

@Composable
private fun ReadyHero(state: OnboardingUiState, centered: Boolean, compact: Boolean) {
    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start
    val subtitleRes = when (onboardingReadySubtitleKind(state.games)) {
        OnboardingReadySubtitleKind.LibraryReady -> R.string.onboarding_ready_subtitle
        OnboardingReadySubtitleKind.LibraryNotReady -> R.string.onboarding_ready_subtitle_not_ready
        OnboardingReadySubtitleKind.ScanSkipped -> R.string.onboarding_ready_subtitle_skipped
    }
    val badgeSize = if (compact) 56.dp else 72.dp
    val badgeIconSize = if (compact) 26.dp else 34.dp
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
    ) {
        Box(
            modifier = Modifier
                .size(badgeSize)
                .background(ArvexColors.primaryContainer, CircleShape)
                .border(2.dp, ArvexColors.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.arvex_icon_check),
                contentDescription = null,
                tint = ArvexColors.onPrimary,
                modifier = Modifier.size(badgeIconSize),
            )
        }
        Spacer(modifier = Modifier.height(ArvexSpacing.extraSmall))
        Text(
            text = stringResource(R.string.onboarding_ready_title),
            style = MaterialTheme.typography.headlineSmall,
            color = ArvexColors.onBackground,
            textAlign = textAlign,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(subtitleRes),
            style = MaterialTheme.typography.bodyMedium,
            color = ArvexColors.onSurfaceVariant,
            textAlign = textAlign,
        )
    }
}

@Composable
private fun ReadySummaryCard(state: OnboardingUiState, compact: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ArvexColors.surfaceElevated, RoundedCornerShape(ArvexSpacing.medium))
            .border(1.dp, ArvexColors.outline, RoundedCornerShape(ArvexSpacing.medium))
            .padding(if (compact) ArvexSpacing.medium else ArvexSpacing.large),
        verticalArrangement = Arrangement.spacedBy(
            if (compact) ArvexSpacing.small else ArvexSpacing.medium,
        ),
    ) {
        val gamesOk = state.games is PrepGamesResult.Found
        val gamesLabel = when (val games = state.games) {
            is PrepGamesResult.Found -> if (games.games.isEmpty()) {
                stringResource(R.string.onboarding_ready_games_zero)
            } else {
                pluralStringResource(
                    R.plurals.onboarding_ready_games_found,
                    games.games.size,
                    games.games.size,
                )
            }
            PrepGamesResult.Failed -> stringResource(R.string.onboarding_ready_games_failed)
            PrepGamesResult.Skipped,
            PrepGamesResult.NotStarted,
            PrepGamesResult.Scanning,
            -> stringResource(R.string.onboarding_ready_games_skipped)
        }
        ReadySummaryRow(
            rowKey = "games",
            iconRes = R.drawable.arvex_nav_gamepad,
            label = gamesLabel,
            ok = gamesOk,
        )
        HorizontalDivider(color = ArvexColors.outline)
        val libraryOk = state.preferencesLoaded == PrepStepState.Done &&
            state.historyLoaded == PrepStepState.Done
        ReadySummaryRow(
            rowKey = "library",
            iconRes = R.drawable.arvex_icon_layers,
            label = if (libraryOk) {
                stringResource(R.string.onboarding_ready_library_ok)
            } else {
                stringResource(R.string.onboarding_ready_library_failed)
            },
            ok = libraryOk,
        )
        HorizontalDivider(color = ArvexColors.outline)
        val device = state.device
        // A partial reading count is honest but must not pose as full support: it keeps the
        // warning icon and the explicit "N of M readings available" label.
        val deviceOk = device is PrepDeviceResult.Checked &&
            device.totalCount > 0 &&
            device.availableCount == device.totalCount
        val deviceLabel = when (device) {
            is PrepDeviceResult.Checked -> pluralStringResource(
                R.plurals.onboarding_ready_device,
                device.totalCount,
                device.availableCount,
                device.totalCount,
            )
            else -> stringResource(R.string.onboarding_ready_device_unknown)
        }
        ReadySummaryRow(
            rowKey = "device",
            iconRes = R.drawable.arvex_icon_cpu,
            label = deviceLabel,
            ok = deviceOk,
        )
    }
}

@Composable
private fun ReadySummaryRow(
    rowKey: String,
    @DrawableRes iconRes: Int,
    label: String,
    ok: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(onboardingReadyStatusTestTag(rowKey, ok))
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.medium),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = ArvexColors.accentText,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = if (ok) ArvexColors.onSurface else ArvexColors.onSurfaceVariant,
        )
        Icon(
            painter = painterResource(
                if (ok) R.drawable.arvex_icon_check else R.drawable.arvex_icon_info,
            ),
            contentDescription = null,
            tint = if (ok) ArvexColors.success else ArvexColors.warning,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun DiscoveredShelf(
    state: OnboardingUiState,
    iconProvider: GameIconProvider?,
    tileSize: Dp,
) {
    val discovered = state.discoveredGames
    if (discovered.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(ArvexSpacing.small)) {
        Text(
            text = stringResource(R.string.onboarding_discovered_title),
            style = MaterialTheme.typography.titleMedium,
            color = ArvexColors.onSurface,
        )
        val visible = discovered.take(5)
        val remainder = discovered.size - visible.size
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(visible, key = { it.packageName.value }) { game ->
                ReadyGameIcon(game = game, iconProvider = iconProvider, tileSize = tileSize)
            }
            if (remainder > 0) {
                item(key = "remainder") {
                    Box(
                        modifier = Modifier
                            .size(tileSize)
                            .background(
                                ArvexColors.surfaceElevated,
                                RoundedCornerShape(ArvexSpacing.medium),
                            )
                            .border(
                                1.dp,
                                ArvexColors.outline,
                                RoundedCornerShape(ArvexSpacing.medium),
                            )
                            .semantics(mergeDescendants = true) {},
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_more_games, remainder),
                            style = MaterialTheme.typography.titleMedium,
                            color = ArvexColors.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadyGameIcon(game: Game, iconProvider: GameIconProvider?, tileSize: Dp) {
    val artwork = rememberGameArtwork(
        iconProvider = iconProvider,
        packageName = game.packageName,
        style = GameIconStyle.FullBleed,
    )
    ArvexIconTile(
        gameName = game.displayName,
        artwork = artwork,
        modifier = Modifier
            .width(tileSize)
            .testTag(onboardingGameTestTag(game.packageName.value)),
    )
}

@Composable
private fun StepHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = ArvexColors.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = ArvexColors.onSurfaceVariant,
        )
    }
}

@Composable
private fun OnboardingStepBar(stepIndex: Int, stepCount: Int, onBack: () -> Unit) {
    val description = stepDescription(stepIndex, stepCount)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.medium),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .sizeIn(minWidth = ArvexSpacing.minTouchTarget, minHeight = ArvexSpacing.minTouchTarget),
        ) {
            Icon(
                painter = painterResource(R.drawable.arvex_icon_back),
                contentDescription = stringResource(R.string.onboarding_back),
                tint = ArvexColors.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .testTag(OnboardingStepsTestTag)
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = stepIndex + 1f,
                        range = 1f..stepCount.toFloat(),
                    )
                },
            horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall),
        ) {
            repeat(stepCount) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .background(
                            color = if (onboardingStepFilled(index, stepIndex)) {
                                ArvexColors.primary
                            } else {
                                ArvexColors.surfaceElevated
                            },
                            shape = RoundedCornerShape(50),
                        ),
                )
            }
        }
        Spacer(modifier = Modifier.width(ArvexSpacing.minTouchTarget))
    }
}

/** Step-bar description text for TalkBack. */
@Composable
private fun stepDescription(index: Int, count: Int): String =
    stringResource(R.string.onboarding_step_of, index + 1, count)

@Composable
private fun OnboardingPrimaryButton(
    text: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = ArvexColors.primary,
            contentColor = ArvexColors.onPrimary,
            disabledContainerColor = ArvexColors.surfaceElevated,
            disabledContentColor = ArvexColors.textDisabled,
        ),
        contentPadding = PaddingValues(
            horizontal = ArvexSpacing.extraLarge,
            vertical = ArvexSpacing.medium,
        ),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(ArvexSpacing.small))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
        )
    }
}

/** Pure step-bar fill rule for test harnesses: steps at or before the index are filled. */
internal fun onboardingStepFilled(index: Int, stepIndex: Int): Boolean = index <= stepIndex

@Preview(name = "Onboarding welcome", widthDp = 360, heightDp = 760, showBackground = true)
@Composable
private fun OnboardingWelcomePreview() {
    ARVEXTheme {
        OnboardingScreen(
            state = OnboardingUiState(),
            onGetStarted = {},
            onContinueFromPermissions = {},
            onSkipPreparation = {},
            onContinuePreparation = {},
            onBack = {},
            onEnter = {},
        )
    }
}

@Preview(name = "Onboarding permissions", widthDp = 360, heightDp = 900, showBackground = true)
@Composable
private fun OnboardingPermissionsPreview() {
    ARVEXTheme {
        OnboardingScreen(
            state = OnboardingUiState(
                step = OnboardingStep.Permissions,
                permissions = listOf(
                    OnboardingPermissionRow(
                        PermissionKind.USAGE_ACCESS,
                        PermissionState.NotGranted,
                        actionable = true,
                    ),
                    OnboardingPermissionRow(
                        PermissionKind.DRAW_OVER_OTHER_APPS,
                        PermissionState.NotGranted,
                        actionable = true,
                    ),
                    OnboardingPermissionRow(
                        PermissionKind.NOTIFICATIONS,
                        PermissionState.Unsupported,
                    ),
                ),
            ),
            onGetStarted = {},
            onContinueFromPermissions = {},
            onSkipPreparation = {},
            onContinuePreparation = {},
            onBack = {},
            onEnter = {},
        )
    }
}

@Preview(name = "Onboarding preparation", widthDp = 360, heightDp = 760, showBackground = true)
@Composable
private fun OnboardingPreparationPreview() {
    ARVEXTheme {
        OnboardingScreen(
            state = OnboardingUiState(
                step = OnboardingStep.Preparation,
                preferencesLoaded = PrepStepState.Done,
                historyLoaded = PrepStepState.Done,
                games = PrepGamesResult.Found(emptyList()),
                device = PrepDeviceResult.Checked(availableCount = 5, totalCount = 6),
            ),
            onGetStarted = {},
            onContinueFromPermissions = {},
            onSkipPreparation = {},
            onContinuePreparation = {},
            onBack = {},
            onEnter = {},
        )
    }
}

@Preview(name = "Onboarding ready", widthDp = 360, heightDp = 900, showBackground = true)
@Composable
private fun OnboardingReadyPreview() {
    ARVEXTheme {
        OnboardingScreen(
            state = OnboardingUiState(
                step = OnboardingStep.Ready,
                preferencesLoaded = PrepStepState.Done,
                historyLoaded = PrepStepState.Done,
                games = PrepGamesResult.Found(emptyList()),
                device = PrepDeviceResult.Checked(availableCount = 5, totalCount = 6),
            ),
            onGetStarted = {},
            onContinueFromPermissions = {},
            onSkipPreparation = {},
            onContinuePreparation = {},
            onBack = {},
            onEnter = {},
        )
    }
}
