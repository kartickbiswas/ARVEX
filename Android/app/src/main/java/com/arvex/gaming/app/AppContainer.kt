package com.arvex.gaming.app

import android.content.Context
import android.util.Log
import androidx.room.Room
import com.arvex.gaming.core.data.activity.ArvexActivityDatabase
import com.arvex.gaming.core.data.activity.RoomGameActivityRepository
import com.arvex.gaming.core.data.game.AndroidGameCandidateSource
import com.arvex.gaming.core.data.game.AndroidGameIconProvider
import com.arvex.gaming.core.data.game.AndroidGameLauncher
import com.arvex.gaming.core.data.game.AndroidInstalledGameDiscovery
import com.arvex.gaming.core.data.game.DataStoreUserGameOverridesRepository
import com.arvex.gaming.core.data.game.DataStoreGameFavoritesRepository
import com.arvex.gaming.core.data.game.DefaultGameLibraryRepository
import com.arvex.gaming.core.data.game.GameIconProvider
import com.arvex.gaming.core.data.game.safePackageNameOrNull
import com.arvex.gaming.core.data.game.userGameOverridesDataStore
import com.arvex.gaming.core.data.game.gameFavoritesDataStore
import com.arvex.gaming.core.data.featured.BundledFeaturedCatalog
import com.arvex.gaming.core.data.performance.AndroidDevicePerformanceRepository
import com.arvex.gaming.core.data.platform.AndroidPlatformIntegration
import com.arvex.gaming.core.data.platform.DefaultGamePlatformRegistry
import com.arvex.gaming.core.data.capability.AndroidCapabilityDetector
import com.arvex.gaming.core.data.capability.AndroidDeviceInfoProvider
import com.arvex.gaming.core.data.capability.AndroidStandardCapabilityProbe
import com.arvex.gaming.core.data.capability.DefaultCapabilityRegistry
import com.arvex.gaming.core.data.onboarding.PermissionManagerStatusSource
import com.arvex.gaming.core.data.permission.AndroidContextPermissionProbe
import com.arvex.gaming.core.data.permission.AndroidPermissionSettings
import com.arvex.gaming.core.data.permission.AndroidPermissionStatusProvider
import com.arvex.gaming.core.data.permission.DefaultPermissionManager
import com.arvex.gaming.core.data.permission.PermissionManifest
import com.arvex.gaming.core.data.permission.PermissionRequestPlanner
import com.arvex.gaming.core.domain.capability.CapabilityRegistry
import com.arvex.gaming.core.domain.permission.PermissionManager
import android.os.Build
import com.arvex.gaming.core.domain.capability.DeviceInfoProvider
import com.arvex.gaming.core.data.onboarding.DataStoreOnboardingRepository
import com.arvex.gaming.core.data.onboarding.onboardingDataStore
import com.arvex.gaming.core.data.suggested.CuratedSuggestedGameCatalog
import com.arvex.gaming.core.domain.ActivityRecordingGameLauncher
import com.arvex.gaming.core.domain.DevicePerformanceRepository
import com.arvex.gaming.core.domain.FeaturedCatalog
import com.arvex.gaming.core.domain.GameActivityRepository
import com.arvex.gaming.core.domain.GameCandidateSource
import com.arvex.gaming.core.domain.DefaultGameLauncher
import com.arvex.gaming.core.domain.GameFavoritesRepository
import com.arvex.gaming.core.domain.GameLaunchCoordinator
import com.arvex.gaming.core.domain.GameLauncher
import com.arvex.gaming.core.domain.GameLibraryRepository
import com.arvex.gaming.core.domain.GamePlatformRegistry
import com.arvex.gaming.core.domain.InstalledGameDiscovery
import com.arvex.gaming.core.domain.SuggestedGameCatalog
import com.arvex.gaming.core.domain.UserGameOverridesRepository
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Provides the one [AppContainer] to Compose routes without another Activity lookup. */
val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("AppContainer is not provided")
}

/**
 * Manual dependency container, created once by [ArvexApplication].
 *
 * It owns every long-lived data dependency: one launcher discovery, one DataStore-backed override
 * repository, one independent favorites repository, one game library repository, one add-game
 * candidate source, one icon cache, one Room activity database and one activity repository. No
 * Activity, ViewModel or UI object is stored here.
 *
 * The container keeps the application context, so it outlives screens and configuration changes. It
 * reads the existing `Context.userGameOverridesDataStore` delegate, which caches one DataStore per
 * process; this class never creates a second DataStore for the same file.
 *
 * [applicationScope] is the only scope that owns long-lived flow work. It uses a [SupervisorJob], so
 * no `GlobalScope` and no Activity-owned scope is introduced.
 */
class AppContainer(context: Context) {

    private val appContext: Context = context.applicationContext

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** The one installed-game discovery used by the app. */
    val installedGameDiscovery: InstalledGameDiscovery =
        AndroidInstalledGameDiscovery(appContext.packageManager)

    /** Persisted add/hide decisions over the existing application DataStore. */
    val userGameOverrides: UserGameOverridesRepository =
        DataStoreUserGameOverridesRepository(appContext.userGameOverridesDataStore)

    /** Favorites have an independent file and cannot affect add/hide decisions. */
    val gameFavorites: GameFavoritesRepository =
        DataStoreGameFavoritesRepository(appContext.gameFavoritesDataStore)

    /** Observable game library; only starts scanning when something collects [GameLibraryRepository.library]. */
    val gameLibrary: GameLibraryRepository = DefaultGameLibraryRepository(
        discovery = installedGameDiscovery,
        overridesRepository = userGameOverrides,
        scope = applicationScope,
    )

    /**
     * Installed apps the user can still add to the library.
     *
     * It reuses the same launcher query as [installedGameDiscovery]; ARVEX itself is excluded
     * because the launcher owns a launcher entry and would otherwise offer itself as a game.
     */
    val gameCandidates: GameCandidateSource = AndroidGameCandidateSource(
        packageManager = appContext.packageManager,
        alwaysExcluded = setOfNotNull(safePackageNameOrNull(appContext.packageName)),
    )

    /** Bounded launcher-icon cache. Icons are read off the main thread, never stored in a game. */
    val gameIcons: GameIconProvider = AndroidGameIconProvider(appContext)

    private val activityDatabase: ArvexActivityDatabase = Room.databaseBuilder(
        appContext,
        ArvexActivityDatabase::class.java,
        ArvexActivityDatabase.NAME,
    ).build()

    /**
     * Local launch history. DataStore still owns every preference; Room owns activity only.
     *
     * The database is private to the app and its name is excluded from backup rules.
     */
    val gameActivity: GameActivityRepository = RoomGameActivityRepository(
        activityDatabase.gameActivityDao(),
    )

    /**
     * Platform-aware game launching, wrapped once so every caller records accepted dispatches.
     *
     * Only Android is registered today. A future Portal integration adds its own
     * `PlatformGameLauncher` here and becomes launchable and trackable without changing Game Space.
     */
    val gameLauncher: GameLauncher = ActivityRecordingGameLauncher(
        delegate = DefaultGameLauncher(
            launchers = listOf(AndroidGameLauncher(appContext)),
        ),
        activityRepository = gameActivity,
        onFailure = { error ->
            // A write failure never turns a dispatched launch into a failure, but it is not silent.
            Log.e(TAG, "Could not record a game launch dispatch", error)
        },
        // No retry scope by design: the recorder makes exactly one cancellation-shielded attempt,
        // so a failure can never duplicate an event or restore cleared history.
    )

    /**
     * The one duplicate-launch gate, shared by Game Space and Home.
     *
     * A per-screen guard would let a rapid screen switch dispatch the same game twice, so the
     * in-flight check and the short post-dispatch window live here instead of in a ViewModel.
     */
    /** Static device information provider. Cached in memory; no background polling. */
    val deviceInfo: DeviceInfoProvider = AndroidDeviceInfoProvider(appContext)

    /**
     * Shared capability registry. Construction performs no detection and starts no coroutine, so
     * startup is unaffected. It reuses [deviceInfo] and the application scope; no feature consumes
     * it yet.
     */
    val capabilityRegistry: CapabilityRegistry = DefaultCapabilityRegistry(
        detector = AndroidCapabilityDetector(
            deviceInfo = deviceInfo,
            probe = AndroidStandardCapabilityProbe(appContext),
        ),
        scope = applicationScope,
    )

    val gameLaunchCoordinator: GameLaunchCoordinator = GameLaunchCoordinator(gameLauncher)

    /**
     * Real Android device metrics for Home's performance overview.
     *
     * It reads only unprivileged platform APIs, collects while Home is visible, and adds no
     * permission. The future Performance Center can reuse the same contract and implementation.
     */
    val devicePerformance: DevicePerformanceRepository = AndroidDevicePerformanceRepository(
        appContext,
    )

    /** The bundled editorial suggestion catalog; no network, account or sponsored placement. */
    val suggestedGames: SuggestedGameCatalog = CuratedSuggestedGameCatalog

    /**
     * The bundled featured banner content.
     *
     * It is local and editorial only: ARVEX announcements and modules today, with no advertising,
     * no tracking and no network (ADR 0010). An empty list hides the banner.
     */
    val featuredContent: FeaturedCatalog = BundledFeaturedCatalog

    /**
     * Observable platform registry for Game Space.
     *
     * Android is registered immediately: it is built in and always visible. Steam, Epic Games,
     * emulators and any other external library register here only after successful Portal
     * configuration, so unconfigured platforms never appear in the selector.
     */
    val gamePlatforms: GamePlatformRegistry = DefaultGamePlatformRegistry().apply {
        register(AndroidPlatformIntegration(gameLibrary))
    }

    /**
     * Onboarding completion flag in its own DataStore file.
     *
     * Only the flag lives here. Permission states stay live Android reads (see [permissionStatuses])
     * and are never persisted, so a revoked grant is seen correctly on the next check.
     */
    val onboarding: com.arvex.gaming.core.domain.OnboardingRepository =
        DataStoreOnboardingRepository(appContext.onboardingDataStore)

    /**
     * Shared permission and special-access manager, one instance per application.
     *
     * Construction performs no read, launches no Settings screen, requests nothing and starts no
     * coroutine. It reuses [applicationScope], holds no Activity reference and never touches
     * [deviceInfo] or [capabilityRegistry]. No authorization state is persisted: every refresh
     * reads live Android state.
     */
    val permissionManager: PermissionManager = DefaultPermissionManager(
        provider = AndroidPermissionStatusProvider(AndroidContextPermissionProbe(appContext)),
        scope = applicationScope,
        planner = PermissionRequestPlanner(
            apiLevel = Build.VERSION.SDK_INT,
            declaredPermissions = PermissionManifest.declaredPermissions(appContext),
            settingsDestinationAvailable = { destination ->
                AndroidPermissionSettings.canOpen(appContext, destination)
            },
        ),
    )

    /**
     * Onboarding's existing view of optional access now reads through [permissionManager].
     * It declares and requests nothing and preserves onboarding's unchanged behavior.
     */
    val permissionStatuses: com.arvex.gaming.core.domain.PermissionStatusSource =
        PermissionManagerStatusSource(permissionManager)

    companion object {
        const val TAG = "ARVEX"
    }
}
