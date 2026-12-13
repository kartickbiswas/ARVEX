package com.arvex.gaming.core.data.platform

import com.arvex.gaming.core.domain.GameLibraryRepository
import com.arvex.gaming.core.domain.GameLibraryState
import com.arvex.gaming.core.domain.PlatformId
import com.arvex.gaming.core.domain.PlatformIntegration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * The Android library platform.
 *
 * It is always visible and always configured: ARVEX ships with on-device discovery, so no Portal
 * setup can hide it. The count is the real size of the latest successful library scan; while a
 * scan is loading or has failed the count is unknown (`null`) rather than a fabricated zero.
 */
class AndroidPlatformIntegration(
    gameLibrary: GameLibraryRepository,
) : PlatformIntegration {

    override val id: PlatformId = PlatformId.Android

    override val isAlwaysVisible: Boolean = true

    override val gameCount: Flow<Int?> = gameLibrary.library.map { state ->
        (state as? GameLibraryState.Content)?.games?.size
    }

    private val configured = MutableStateFlow(true)

    override val isConfigured: Flow<Boolean> = configured

    override fun configure() {
        configured.value = true
    }

    override fun unconfigure() {
        // Android is built in; it cannot be unconfigured away.
        configured.value = true
    }
}
