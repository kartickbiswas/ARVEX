package com.arvex.gaming.feature.onboarding

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.arvex.gaming.core.domain.DevicePerformanceRepository
import com.arvex.gaming.core.domain.GameActivityRepository
import com.arvex.gaming.core.domain.GameFavoritesRepository
import com.arvex.gaming.core.domain.GameLibraryRepository
import com.arvex.gaming.core.domain.GameLibraryState
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.OnboardingRepository
import com.arvex.gaming.core.domain.PerformanceSnapshot
import com.arvex.gaming.core.domain.PermissionKind
import com.arvex.gaming.core.domain.PermissionState
import com.arvex.gaming.core.domain.PermissionStatusSource
import com.arvex.gaming.core.domain.UserGameOverridesRepository
import com.arvex.gaming.core.model.GameAvailability
import java.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Onboarding presentation logic.
 *
 * It reads only through the shared repositories: permission statuses are live Android reads,
 * preparation reuses the same library, preferences, history and device snapshot the rest of the
 * app uses. Nothing is fabricated: a game count exists only after discovery answers, and device
 * counts come from the six real metric fields of one snapshot.
 *
 * The step survives process death through [SavedStateHandle]; permission states never do, because
 * they are re-read on every resume.
 */
class OnboardingViewModel(
    private val onboardingRepository: OnboardingRepository,
    private val permissionStatusSource: PermissionStatusSource,
    private val libraryRepository: GameLibraryRepository,
    private val overridesRepository: UserGameOverridesRepository,
    private val favoritesRepository: GameFavoritesRepository,
    private val activityRepository: GameActivityRepository,
    private val performanceRepository: DevicePerformanceRepository,
    private val actionablePermissions: Set<PermissionKind> = emptySet(),
    private val clock: Clock = Clock.systemUTC(),
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        OnboardingUiState(step = restoredStep(savedStateHandle)),
    )
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private val _completed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** One-shot event: completion is written, so the host must leave onboarding for Home. */
    val completed: SharedFlow<Unit> = _completed

    private var preparationJob: kotlinx.coroutines.Job? = null
    private var completionStarted = false

    init {
        refreshPermissions()
    }

    /** Re-reads every status from Android. Called on start and on each return from Settings. */
    fun refreshPermissions() {
        viewModelScope.launch {
            val statuses = permissionStatusSource.statuses()
            val rows = PermissionKind.entries.map { kind ->
                val state = statuses.firstOrNull { it.kind == kind }?.state
                OnboardingPermissionRow(
                    kind = kind,
                    state = state,
                    actionable = kind in actionablePermissions && state == PermissionState.NotGranted,
                )
            }
            val current = _uiState.value
            val updated = current.copy(permissions = rows)
            if (updated.step in updated.visibleSteps) {
                _uiState.value = updated
            } else {
                // The current step is no longer visible (for example a permission was granted or
                // restored while hidden). Move forward to the next visible step.
                val next = updated.visibleSteps.firstOrNull {
                    it.ordinal > updated.step.ordinal
                } ?: OnboardingStep.Welcome
                moveTo(next, updated)
                if (next == OnboardingStep.Preparation) startPreparation()
            }
        }
    }

    fun onGetStarted() {
        val state = _uiState.value
        if (state.step == OnboardingStep.Welcome) {
            nextStep(state)?.let { next ->
                moveTo(next)
                if (next == OnboardingStep.Preparation) startPreparation()
            }
        }
    }

    /** Continue and Skip land in the same place: nothing optional is ever required to proceed. */
    fun onContinueFromPermissions() {
        val state = _uiState.value
        if (state.step == OnboardingStep.Permissions) {
            nextStep(state)?.let { next ->
                moveTo(next)
                if (next == OnboardingStep.Preparation) startPreparation()
            }
        }
    }

    fun onBack() {
        val state = _uiState.value
        previousStep(state)?.let { previous ->
            moveTo(previous)
            if (previous == OnboardingStep.Preparation) {
                startPreparation()
            }
        }
    }

    /** Stops waiting and moves on. The shared library keeps its normal lifecycle for Home. */
    fun onSkipPreparation() {
        if (_uiState.value.step != OnboardingStep.Preparation) return
        preparationJob?.cancel()
        preparationJob = null
        _uiState.value = _uiState.value.copy(
            preferencesLoaded = stepOrSkipped(_uiState.value.preferencesLoaded),
            historyLoaded = stepOrSkipped(_uiState.value.historyLoaded),
            games = if (_uiState.value.games is PrepGamesResult.Scanning ||
                _uiState.value.games is PrepGamesResult.NotStarted
            ) {
                PrepGamesResult.Skipped
            } else {
                _uiState.value.games
            },
            device = if (_uiState.value.device is PrepDeviceResult.Checking ||
                _uiState.value.device is PrepDeviceResult.NotStarted
            ) {
                PrepDeviceResult.Skipped
            } else {
                _uiState.value.device
            },
        )
        nextStep(_uiState.value)?.let(::moveTo)
    }

    fun onContinuePreparation() {
        val state = _uiState.value
        if (state.step == OnboardingStep.Preparation) {
            nextStep(state)?.let(::moveTo)
        }
    }

    /** Writes the completion flag once, then asks the host to enter the app. */
    fun onEnterArvex() {
        val state = _uiState.value
        if (state.isCompleting || completionStarted) return
        completionStarted = true
        _uiState.value = state.copy(isCompleting = true, completionFailed = false)
        viewModelScope.launch {
            try {
                onboardingRepository.markCompleted(clock.millis())
                _uiState.value = _uiState.value.copy(isCompleting = false)
                _completed.tryEmit(Unit)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                completionStarted = false
                _uiState.value = _uiState.value.copy(
                    isCompleting = false,
                    completionFailed = true,
                )
            }
        }
    }

    private fun startPreparation() {
        if (preparationJob?.isActive == true) return
        preparationJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                preferencesLoaded = PrepStepState.Running,
                historyLoaded = PrepStepState.Running,
                games = PrepGamesResult.Scanning,
                device = PrepDeviceResult.Checking,
            )
            libraryRepository.refresh()
            val preferences = runCatching {
                overridesRepository.overrides.first()
                favoritesRepository.favorites.first()
            }
            val history = runCatching {
                activityRepository.observeRecent().first()
            }
            _uiState.value = _uiState.value.copy(
                preferencesLoaded = if (preferences.isSuccess) {
                    PrepStepState.Done
                } else {
                    PrepStepState.Unavailable
                },
                historyLoaded = if (history.isSuccess) {
                    PrepStepState.Done
                } else {
                    PrepStepState.Unavailable
                },
            )
            launch {
                try {
                    val snapshot = performanceRepository.snapshot.first()
                    _uiState.value = _uiState.value.copy(device = snapshot.toDeviceResult())
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    _uiState.value = _uiState.value.copy(device = PrepDeviceResult.Unavailable)
                }
            }
            try {
                libraryRepository.library.collect { library ->
                    when (library) {
                        GameLibraryState.Loading -> Unit
                        is GameLibraryState.Content -> {
                            _uiState.value = _uiState.value.copy(
                                games = PrepGamesResult.Found(
                                    library.games.filter {
                                        it.availability == GameAvailability.AVAILABLE
                                    },
                                ),
                            )
                            return@collect
                        }
                        is GameLibraryState.DiscoveryFailed,
                        GameLibraryState.OverridesFailed,
                        -> {
                            _uiState.value = _uiState.value.copy(games = PrepGamesResult.Failed)
                            return@collect
                        }
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(games = PrepGamesResult.Failed)
            }
        }
    }

    private fun moveTo(step: OnboardingStep, base: OnboardingUiState = _uiState.value) {
        _uiState.value = base.copy(step = step)
        savedStateHandle[KEY_STEP] = step.name
    }

    private fun nextStep(state: OnboardingUiState): OnboardingStep? {
        val steps = state.visibleSteps
        val index = steps.indexOf(state.step)
        return if (index >= 0) steps.getOrNull(index + 1) else null
    }

    private fun previousStep(state: OnboardingUiState): OnboardingStep? {
        val steps = state.visibleSteps
        val index = steps.indexOf(state.step)
        return if (index > 0) steps[index - 1] else null
    }

    private fun stepOrSkipped(state: PrepStepState): PrepStepState =
        if (state == PrepStepState.Done) state else PrepStepState.Unavailable

    companion object {
        internal const val KEY_STEP = "onboarding.step"

        /** Counts only metrics Android actually answered in this one snapshot. */
        internal fun PerformanceSnapshot.toDeviceResult(): PrepDeviceResult {
            val readings = listOf(memory, battery, storage, cpu, cpuUtilization, thermal)
            val available = readings.count { it is MetricReading.Available<*> }
            return PrepDeviceResult.Checked(availableCount = available, totalCount = readings.size)
        }

        fun factory(
            onboardingRepository: OnboardingRepository,
            permissionStatusSource: PermissionStatusSource,
            libraryRepository: GameLibraryRepository,
            overridesRepository: UserGameOverridesRepository,
            favoritesRepository: GameFavoritesRepository,
            activityRepository: GameActivityRepository,
            performanceRepository: DevicePerformanceRepository,
            actionablePermissions: Set<PermissionKind> = emptySet(),
            clock: Clock = Clock.systemUTC(),
        ): androidx.lifecycle.ViewModelProvider.Factory = viewModelFactory {
            initializer {
                OnboardingViewModel(
                    onboardingRepository = onboardingRepository,
                    permissionStatusSource = permissionStatusSource,
                    libraryRepository = libraryRepository,
                    overridesRepository = overridesRepository,
                    favoritesRepository = favoritesRepository,
                    activityRepository = activityRepository,
                    performanceRepository = performanceRepository,
                    actionablePermissions = actionablePermissions,
                    clock = clock,
                    savedStateHandle = createSavedStateHandle(),
                )
            }
        }
    }
}

/** Restores only the step. Permission states are never restored; they are re-read from Android. */
private fun restoredStep(savedStateHandle: SavedStateHandle): OnboardingStep =
    OnboardingStep.entries.firstOrNull {
        it.name == savedStateHandle.get<String>(OnboardingViewModel.KEY_STEP)
    } ?: OnboardingStep.Welcome
