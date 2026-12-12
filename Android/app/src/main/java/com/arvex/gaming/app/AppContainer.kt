package com.arvex.gaming.app

import android.content.Context
import com.arvex.gaming.core.data.game.AndroidInstalledGameDiscovery
import com.arvex.gaming.core.data.game.DataStoreUserGameOverridesRepository
import com.arvex.gaming.core.data.game.DefaultGameLibraryRepository
import com.arvex.gaming.core.data.game.userGameOverridesDataStore
import com.arvex.gaming.core.domain.GameLibraryRepository
import com.arvex.gaming.core.domain.InstalledGameDiscovery
import com.arvex.gaming.core.domain.UserGameOverridesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Manual dependency container, created once by [ArvexApplication].
 *
 * It owns every long-lived data dependency: one launcher discovery, one DataStore-backed override
 * repository, and one game library repository. No Activity, ViewModel or UI object is stored here.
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

    /** Persisted add/hide decisions over the single application DataStore. */
    val userGameOverrides: UserGameOverridesRepository =
        DataStoreUserGameOverridesRepository(appContext.userGameOverridesDataStore)

    /** Observable game library; only starts scanning when something collects [GameLibraryRepository.library]. */
    val gameLibrary: GameLibraryRepository = DefaultGameLibraryRepository(
        discovery = installedGameDiscovery,
        overridesRepository = userGameOverrides,
        scope = applicationScope,
    )
}
