package com.arvex.gaming.core.data.platform

import com.arvex.gaming.core.domain.AvailablePlatform
import com.arvex.gaming.core.domain.GamePlatformRegistry
import com.arvex.gaming.core.domain.PlatformId
import com.arvex.gaming.core.domain.PlatformIntegration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/**
 * In-memory observable platform registry.
 *
 * Visibility rule, applied on every emission: a platform is offered when it is always visible or
 * its integration reports a successful configuration. Unconfigured integrations never appear, and
 * unregistering or unconfiguring one removes it immediately, so selection can fall back safely.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DefaultGamePlatformRegistry : GamePlatformRegistry {

    private val integrations = MutableStateFlow<Map<PlatformId, PlatformIntegration>>(emptyMap())

    override val availablePlatforms: Flow<List<AvailablePlatform>> =
        integrations
            .flatMapLatest { registered ->
                val platformFlows = registered.values.map { observePlatform(it) }
                if (platformFlows.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    combine(platformFlows) { snapshots -> snapshots.filterNotNull() }
                }
            }
            .distinctUntilChanged()

    override fun register(integration: PlatformIntegration) {
        integrations.value = integrations.value + (integration.id to integration)
    }

    override fun unregister(id: PlatformId) {
        integrations.value = integrations.value - id
    }

    private fun observePlatform(integration: PlatformIntegration): Flow<AvailablePlatform?> =
        combine(integration.isConfigured, integration.gameCount) { configured, count ->
            if (integration.isAlwaysVisible || configured) {
                AvailablePlatform(integration, count)
            } else {
                null
            }
        }.distinctUntilChanged()
}
