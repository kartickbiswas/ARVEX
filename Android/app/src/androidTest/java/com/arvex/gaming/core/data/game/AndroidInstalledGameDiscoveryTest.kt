package com.arvex.gaming.core.data.game

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.arvex.gaming.core.domain.GameAllowlist
import com.arvex.gaming.core.domain.GameDiscoveryResult
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.GameCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Device checks for the real launcher query. Only aggregate counts and the three known package
 * identifiers are logged; the installed-app inventory is never printed.
 */
@RunWith(AndroidJUnit4::class)
class AndroidInstalledGameDiscoveryTest {

    private val knownGames = listOf(
        "com.innersloth.spacemafia",
        "com.kurogame.wutheringwaves.global",
        "com.elementagames.silverpalace.google",
    )

    @Suppress("DEPRECATION")
    private fun isInstalled(pm: PackageManager, packageName: String): Boolean = try {
        pm.getApplicationInfo(packageName, 0)
        true
    } catch (exception: PackageManager.NameNotFoundException) {
        false
    }

    @Test
    fun discovery_returns_unique_games_and_never_drops_a_known_installed_game() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val packageManager = context.packageManager
        val result = AndroidInstalledGameDiscovery(
            packageManager = packageManager,
            allowlist = GameAllowlist.Empty,
        ).discover(emptyMap())

        assertTrue("the scan must not fail", result is GameDiscoveryResult.Discovered)
        val discovered = result as GameDiscoveryResult.Discovered

        assertEquals(
            "one library entry per package",
            discovered.games.size,
            discovered.games.map { it.packageName }.distinct().size,
        )
        assertTrue(
            "the launcher query must return at least one visible app",
            discovered.games.size + discovered.excludedPackageCount > 0,
        )
        discovered.games.forEach { game ->
            if (game.availability == GameAvailability.AVAILABLE) {
                assertNotNull("${game.packageName} must have a launch target", game.launchComponent)
            }
        }

        Log.i(
            "ARVEX_DISCOVERY",
            "games=${discovered.games.size} excluded=${discovered.excludedPackageCount} " +
                "invalid=${discovered.invalidMetadataCount} " +
                "disabled=${discovered.games.count { it.availability == GameAvailability.DISABLED }}",
        )

        knownGames.forEach { packageName ->
            if (!isInstalled(packageManager, packageName)) return@forEach
            val game = discovered.games.firstOrNull { it.packageName.value == packageName }
            assertNotNull("$packageName is installed and launchable and must be discovered", game)
            Log.i(
                "ARVEX_DISCOVERY",
                "known pkg=$packageName label=${game?.displayName} " +
                    "component=${game?.launchComponent} category=${game?.category} " +
                    "availability=${game?.availability}",
            )
        }
    }

    @Test
    fun category_mapping_reports_game_for_a_known_game_when_installed() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val packageManager = context.packageManager

        knownGames.forEach { packageName ->
            if (!isInstalled(packageManager, packageName)) return@forEach
            @Suppress("DEPRECATION")
            val applicationInfo = packageManager.getApplicationInfo(packageName, 0)
            assertEquals(
                "$packageName is expected to declare CATEGORY_GAME on this device",
                GameCategory.GAME,
                AndroidCategoryMapping.toGameCategory(applicationInfo.category),
            )
            assertTrue(
                "the app must not be a system app",
                (applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0,
            )
        }
    }
}
