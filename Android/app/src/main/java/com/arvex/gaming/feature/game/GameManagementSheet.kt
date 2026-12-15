package com.arvex.gaming.feature.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.arvex.gaming.R
import com.arvex.gaming.core.data.game.GameIconProvider
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.ui.theme.ArvexColors
import com.arvex.gaming.ui.theme.ArvexSpacing

/** Stable hook for the management sheet. */
const val GameManagementSheetTestTag: String = "arvex.game.management"

/** Stable hooks for each management action. */
const val GameManageLaunchTestTag: String = "arvex.game.manage.launch"
const val GameManageFavoriteTestTag: String = "arvex.game.manage.favorite"
const val GameManageAppInfoTestTag: String = "arvex.game.manage.app_info"
const val GameManageHideTestTag: String = "arvex.game.manage.hide"
const val GameManageUninstallTestTag: String = "arvex.game.manage.uninstall"

/** Stable hook for the hide confirmation dialog. */
const val GameHideDialogTestTag: String = "arvex.game.hide_dialog"

/** Keeps the sheet readable on wide windows such as a tablet or phone landscape. */
private val SHEET_MAX_WIDTH = 640.dp

/**
 * Management sheet for one game.
 *
 * It is shared by Game Space and Home. Game Space supplies launch and favorite because both are
 * card-level actions there; Home launches on tap and only needs app info, hide and system uninstall,
 * so it omits those two rows instead of duplicating the sheet.
 *
 * It shows only real information: the game's own launcher icon, its title, the selected platform,
 * and the availability the last scan reported. App info, hide and uninstall stay available even when
 * the last scan said the game was unavailable, because Android may have changed since then.
 *
 * The action list scrolls, so a large font scale or a short landscape window never hides an action.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameManagementSheet(
    game: Game,
    platformLabel: String,
    iconProvider: GameIconProvider?,
    onDismiss: () -> Unit,
    onAppInfo: () -> Unit,
    onHide: () -> Unit,
    onUninstall: () -> Unit,
    isFavorite: Boolean = false,
    onLaunch: (() -> Unit)? = null,
    onToggleFavorite: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val artwork = rememberGameArtwork(iconProvider, game.packageName)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ArvexColors.surface,
        contentColor = ArvexColors.onBackground,
        modifier = Modifier.testTag(GameManagementSheetTestTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = SHEET_MAX_WIDTH)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ArvexSpacing.large)
                .padding(bottom = ArvexSpacing.extraLarge),
            verticalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = ArvexSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.large),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(ArvexColors.surfaceElevated),
                    contentAlignment = Alignment.Center,
                ) {
                    if (artwork != null) {
                        Image(
                            painter = artwork,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.arvex_nav_gamepad),
                            contentDescription = null,
                            tint = ArvexColors.onSurfaceVariant,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = game.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = ArvexColors.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.size(ArvexSpacing.extraSmall))
                    Text(
                        text = stringResource(
                            R.string.gamespace_manage_platform_status,
                            platformLabel,
                            stringResource(availabilityLabelRes(game.availability)),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArvexColors.onSurfaceVariant,
                    )
                }
            }

            if (onLaunch != null) {
                Surface(
                    onClick = onLaunch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ArvexSpacing.minTouchTarget)
                        .testTag(GameManageLaunchTestTag),
                    shape = RoundedCornerShape(ArvexSpacing.medium),
                    color = ArvexColors.primary,
                    contentColor = ArvexColors.onPrimary,
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = ArvexSpacing.large,
                            vertical = ArvexSpacing.medium,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arvex_icon_play),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.gamespace_manage_launch),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }
            }

            if (onToggleFavorite != null) {
                ManagementAction(
                    label = stringResource(
                        if (isFavorite) {
                            R.string.gamespace_manage_remove_favorite
                        } else {
                            R.string.gamespace_manage_add_favorite
                        },
                    ),
                    icon = if (isFavorite) {
                        R.drawable.arvex_icon_favorite_filled
                    } else {
                        R.drawable.arvex_icon_favorite_outline
                    },
                    tint = if (isFavorite) ArvexColors.accentText else ArvexColors.onBackground,
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag(GameManageFavoriteTestTag),
                )
            }

            ManagementAction(
                label = stringResource(R.string.gamespace_manage_app_info),
                icon = R.drawable.arvex_icon_info,
                onClick = onAppInfo,
                modifier = Modifier.testTag(GameManageAppInfoTestTag),
            )

            ManagementAction(
                label = stringResource(R.string.gamespace_manage_hide),
                icon = R.drawable.arvex_icon_visibility_off,
                onClick = onHide,
                modifier = Modifier.testTag(GameManageHideTestTag),
            )

            HorizontalDivider(color = ArvexColors.outline)

            ManagementAction(
                label = stringResource(R.string.gamespace_manage_uninstall),
                icon = R.drawable.arvex_icon_delete,
                tint = ArvexColors.error,
                onClick = onUninstall,
                modifier = Modifier.testTag(GameManageUninstallTestTag),
            )
        }
    }
}

/** One management row with a 48 dp target. Destructive rows use the error color. */
@Composable
private fun ManagementAction(
    label: String,
    icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = ArvexColors.onBackground,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ArvexSpacing.minTouchTarget),
        shape = RoundedCornerShape(ArvexSpacing.medium),
        color = ArvexColors.surfaceElevated,
        contentColor = tint,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = ArvexSpacing.large,
                vertical = ArvexSpacing.medium,
            ),
            horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = tint,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = tint,
            )
        }
    }
}

/** Availability wording for the sheet. */
internal fun availabilityLabelRes(availability: GameAvailability): Int = when (availability) {
    GameAvailability.AVAILABLE -> R.string.gamespace_manage_status_available
    GameAvailability.DISABLED -> R.string.gamespace_manage_status_disabled
    GameAvailability.LAUNCH_TARGET_MISSING -> R.string.gamespace_manage_status_missing
}

/**
 * Confirms hiding.
 *
 * The copy says that hiding is not uninstalling and that the game can come back, because the action
 * removes the card from Game Space while the app stays on the phone.
 */
@Composable
fun GameHideDialog(
    game: Game,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(GameHideDialogTestTag),
        containerColor = ArvexColors.surfaceElevated,
        titleContentColor = ArvexColors.onBackground,
        textContentColor = ArvexColors.onSurfaceVariant,
        title = {
            Text(
                text = stringResource(R.string.gamespace_hide_dialog_title, game.displayName),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = { Text(stringResource(R.string.gamespace_hide_dialog_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.gamespace_hide_confirm),
                    color = ArvexColors.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.gamespace_hide_cancel),
                    color = ArvexColors.onSurfaceVariant,
                )
            }
        },
    )
}
