package com.arvex.gaming.core.domain

import kotlinx.coroutines.flow.Flow

/** Stable platform identity, independent of any UI or provider naming. */
@JvmInline
value class PlatformId(val value: String) {
    init {
        require(value.isNotBlank()) { "PlatformId must not be blank." }
    }

    companion object {
        val Android = PlatformId("android")
        val Steam = PlatformId("steam")
        val Epic = PlatformId("epic-games")
        val Emulators = PlatformId("emulators")
    }
}

/**
 * A platform that can own a game library in Game Space.
 *
 * The contract is deliberately minimal: future Portal integrations register an implementation
 * here without Game Space depending on Steam, Epic, emulator or cloud specifics. [isAlwaysVisible]
 * marks platforms the application always offers (Android today); every other platform is visible
 * only while its integration reports a successful configuration.
 */
interface GamePlatform {
    val id: PlatformId

    /** True for platforms that are part of the app itself and never need external configuration. */
    val isAlwaysVisible: Boolean get() = false

    /** Real number of games this platform currently provides; `null` when unknown. Never fabricated. */
    val gameCount: Flow<Int?>

    /** True after the integration has been configured successfully, e.g. an account linked. */
    val isConfigured: Flow<Boolean>
}

/** A platform together with its currently known game count, for presentation in one snapshot. */
data class AvailablePlatform(
    val platform: GamePlatform,
    val gameCount: Int?,
)

/**
 * One configured external library source, registered with the application container only after its
 * provider completes configuration. Registering and unregistering must react in the registry flows.
 */
interface PlatformIntegration : GamePlatform {

    /** Marks the integration configured (for example a linked account). */
    fun configure()

    /** Removes the configuration; the platform disappears unless it is always visible. */
    fun unconfigure()
}

/**
 * Observable registry of the platforms Game Space may offer.
 *
 * Implementations expose only visible platforms: always-visible platforms plus successfully
 * configured integrations. Unconfigured integrations are excluded entirely, never shown disabled.
 */
interface GamePlatformRegistry {

    /** Platforms visible right now, in registration order, each with its real count. */
    val availablePlatforms: Flow<List<AvailablePlatform>>

    /** Registers [integration], replacing any integration for the same platform. */
    fun register(integration: PlatformIntegration)

    /** Removes the integration for [id]; always-visible platforms stay regardless. */
    fun unregister(id: PlatformId)
}

/**
 * The platform the UI should show: [selected] while its integration is still registered, otherwise
 * the always-visible Android platform. Pure so the fallback rule can be unit-tested directly.
 */
fun resolveSelectedPlatform(
    selected: PlatformId,
    available: List<AvailablePlatform>,
): PlatformId = when {
    available.any { it.platform.id == selected } -> selected
    else -> available.firstOrNull { it.platform.id == PlatformId.Android }?.platform?.id
        ?: available.firstOrNull()?.platform?.id
        ?: selected
}
