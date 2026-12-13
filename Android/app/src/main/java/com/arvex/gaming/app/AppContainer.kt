package com.arvex.gaming.app

import android.content.Context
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
import com.arvex.gaming.core.data.platform.AndroidPlatformIntegration
import com.arvex.gaming.core.data.platform.DefaultGamePlatformRegistry
import com.arvex.gaming.core.domain.GameCandidateSource
import com.arvex.gaming.core.domain.DefaultGameLauncher
import com.arvex.gaming.core.domain.GameFavoritesRepository
import com.arvex.gaming.core.domain.GameLauncher
import com.arvex.gaming.core.domain.GameLibraryRepository
import com.arvex.gaming.core.domain.GamePlatformRegistry
import com.arvex.gaming.core.domain.InstalledGameDiscovery
import com.arvex.gaming.core.domain.UserGameOverridesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Manual dependency container, created once by [ArvexApplication].
 *
 * It owns every long-lived data dependency: one launcher discovery, one DataStore-backed override
 * repository, one independent favorites repository, one game library repository, one add-game
 * candidate source and one icon cache. No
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

    /**
     * Platform-aware game launching.
     *
     * Only Android is registered today. A future Portal integration adds its own
     * `PlatformGameLauncher` here and becomes launchable without changing Game Space.
     */
    val gameLauncher: GameLauncher = DefaultGameLauncher(
        launchers = listOf(AndroidGameLauncher(appContext)),
    )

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
}
