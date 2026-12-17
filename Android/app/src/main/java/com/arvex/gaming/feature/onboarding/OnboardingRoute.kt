package com.arvex.gaming.feature.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.arvex.gaming.app.LocalAppContainer

/**
 * Hosts onboarding outside the adaptive shell.
 *
 * Permission states are re-read on every resume, so returning from Android Settings shows the
 * fresh truth. When the ViewModel writes completion, [onCompleted] leaves this host for Home.
 */
@Composable
fun OnboardingRoute(
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = LocalAppContainer.current
    val viewModel: OnboardingViewModel = viewModel(
        factory = OnboardingViewModel.factory(
            onboardingRepository = container.onboarding,
            permissionStatusSource = container.permissionStatuses,
            libraryRepository = container.gameLibrary,
            overridesRepository = container.userGameOverrides,
            favoritesRepository = container.gameFavorites,
            activityRepository = container.gameActivity,
            performanceRepository = container.devicePerformance,
        ),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.refreshPermissions()
        onPauseOrDispose { }
    }

    LaunchedEffect(viewModel) {
        viewModel.completed.collect { onCompleted() }
    }

    OnboardingScreen(
        state = state,
        onGetStarted = viewModel::onGetStarted,
        onContinueFromPermissions = viewModel::onContinueFromPermissions,
        onSkipPreparation = viewModel::onSkipPreparation,
        onContinuePreparation = viewModel::onContinuePreparation,
        onBack = viewModel::onBack,
        onEnter = viewModel::onEnterArvex,
        modifier = modifier,
        iconProvider = container.gameIcons,
    )
}
