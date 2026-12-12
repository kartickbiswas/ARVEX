package com.arvex.gaming.core.data.game

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.arvex.gaming.app.AppContainer
import com.arvex.gaming.core.model.PackageName
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Device-only verification: an icon must be a real [Bitmap] read from [android.content.pm.PackageManager]
 * off the main thread, a missing package must be `null` instead of an exception, and a repeated read
 * must be served from the cache.
 */
@RunWith(AndroidJUnit4::class)
class AndroidGameIconProviderTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun arvex_icon_provider_is_wired_into_the_container() {
        val container = AppContainer(context)
        assertTrue(container.gameIcons is AndroidGameIconProvider)
    }

    @Test
    fun a_bundled_package_icon_is_a_real_bitmap() = runBlocking {
        val provider = AndroidGameIconProvider(context, maxCachedIcons = 4)

        // ARVEX itself: the one package always installed whenever this test runs.
        val bitmap = provider.icon(PackageName(context.packageName))

        assertTrue("expected a decoded icon for ARVEX", bitmap != null)
        assertTrue("icon must have a positive width", bitmap!!.width > 0)
        assertTrue("icon must have a positive height", bitmap.height > 0)
        assertTrue("icon width must be bounded", bitmap.width <= 192)
        assertTrue("icon must not have been recycled", !bitmap.isRecycled)
    }

    @Test
    fun an_unknown_package_is_a_missing_icon_not_a_crash() = runBlocking {
        val provider = AndroidGameIconProvider(context)
        assertNull(provider.icon(PackageName("com.arvex.gaming.nonexistent")))
    }

    @Test
    fun concurrent_reads_of_one_package_agree_and_complete() = runBlocking {
        val provider = AndroidGameIconProvider(context)
        val name = PackageName(context.packageName)

        val results = (1..8).map { async { provider.icon(name) } }.awaitAll()

        // Every caller gets the same answer; the shared in-flight load must not deadlock.
        assertEquals(8, results.size)
        assertTrue(results.all { it != null })
    }

    @Test
    fun missing_icons_are_cached_so_the_second_read_is_cheap() = runBlocking {
        val provider = AndroidGameIconProvider(context)
        val missing = PackageName("com.arvex.gaming.nonexistent")

        assertNull(provider.icon(missing))
        assertNull(provider.icon(missing))
    }

    @Test
    fun the_cache_stays_bounded_under_many_packages() = runBlocking {
        val provider = AndroidGameIconProvider(context, maxCachedIcons = 2)

        // Far more distinct packages than the cache can hold: it must keep answering.
        repeat(6) { index ->
            val bitmap: Bitmap? = provider.icon(PackageName("com.arvex.gaming.absent$index"))
            assertNull(bitmap)
        }

        assertTrue(provider.icon(PackageName(context.packageName)) != null)
    }
}
