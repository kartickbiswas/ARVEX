package com.arvex.gaming.app

import android.content.pm.PackageManager
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.arvex.gaming.core.domain.GameLibraryState
import com.arvex.gaming.core.model.UserGameOverrides
import com.arvex.gaming.core.model.UserOverrideState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Device checks for the application-owned library pipeline.
 *
 * The test reads only. It never writes an override, so the owner's real library is not changed.
 * Only aggregate counts and package identifiers already known to be games are logged.
 */
@RunWith(AndroidJUnit4::class)
class AppContainerGameLibraryTest {

    private val knownGames = listOf(
        "com.innersloth.spacemafia",
        "com.kurogame.wutheringwaves.global",
        "com.elementagames.silverpalace.google",
    )

    private fun application(): ArvexApplication =
        InstrumentationRegistry.getInstrumentation()
            .targetContext
            .applicationContext as ArvexApplication

    @Suppress("DEPRECATION")
    private fun isInstalled(pm: PackageManager, packageName: String): Boolean = try {
        pm.getApplicationInfo(packageName, 0)
        true
    } catch (exception: PackageManager.NameNotFoundException) {
        false
    }

    @Test
    fun the_application_owns_one_container_for_the_process() {
        val app = application()

        assertNotNull("the container is created before any screen", app.container)
        assertSame("the container is created once", app.container, app.container)
        assertSame(app.container.gameLibrary, app.container.gameLibrary)
        assertSame(app.container.userGameOverrides, app.container.userGameOverrides)
    }

    @Test
    fun the_library_flow_reaches_content_with_one_entry_per_package() = runBlocking<Unit> {
        val container = application().container
        val overrides = withTimeout(10_000) { container.userGameOverrides.overrides.first() }

        val started = SystemClock.elapsedRealtime()
        val state = withTimeout(20_000) {
            container.gameLibrary.library.first { it !is GameLibraryState.Loading }
        }
        val elapsedMs = SystemClock.elapsedRealtime() - started

        Log.i("ARVEX_LIBRARY", "ARVEX_LIBRARY elapsedMs=$elapsedMs state=${state::class.simpleName}")
        assertTrue("the pipeline must reach a scan result, not fail", state is GameLibraryState.Content)

        val content = state as GameLibraryState.Content
        Log.i(
            "ARVEX_LIBRARY",
            "games=${content.games.size} excluded=${content.excludedPackageCount} " +
                "invalid=${content.invalidMetadataCount} overrides=${overrides.size}",
        )

        assertEquals(
            "one library entry per package",
            content.games.size,
            content.games.map { it.packageName }.distinct().size,
        )
        assertTrue(
            "the launcher query must return at least one visible app",
            content.games.size + content.excludedPackageCount > 0,
        )
        content.games.forEach { game ->
            assertTrue(
                "hidden packages belong to the repository, not the content list",
                game.userOverride != UserOverrideState.HIDDEN,
            )
        }

        val packageManager = application().packageManager
        knownGames.forEach { packageName ->
            // Only installed games can appear in the library. The real launcher query is the
            // subject under test, so absent packages are logged rather than assumed present.
            if (!isInstalled(packageManager, packageName)) {
                Log.i("ARVEX_LIBRARY", "known pkg=$packageName is not installed")
                return@forEach
            }
            val decision = overrides.entries
                .firstOrNull { it.key.value == packageName }
                ?.value
                ?: UserGameOverrides()
            if (decision.effective == UserOverrideState.HIDDEN) {
                Log.i("ARVEX_LIBRARY", "known pkg=$packageName is hidden by the user")
                return@forEach
            }
            val game = content.games.firstOrNull { it.packageName.value == packageName }
            assertNotNull("$packageName is installed and must be in the library", game)
            Log.i(
                "ARVEX_LIBRARY",
                "known pkg=$packageName label=${game?.displayName} " +
                    "component=${game?.launchComponent} availability=${game?.availability}",
            )
        }
    }

    @Test
    fun refresh_produces_a_fresh_scan_result() = runBlocking<Unit> {
        val container = application().container

        val before = withTimeout(20_000) {
            container.gameLibrary.library.first { it is GameLibraryState.Content }
        } as GameLibraryState.Content
        container.gameLibrary.refresh()
        val after = withTimeout(20_000) {
            container.gameLibrary.library.first { it is GameLibraryState.Content }
        } as GameLibraryState.Content

        assertEquals(
            "the same decisions must produce the same library",
            before.games.map { it.packageName },
            after.games.map { it.packageName },
        )
        Log.i("ARVEX_LIBRARY", "refresh games=${after.games.size} excluded=${after.excludedPackageCount}")
    }
}
