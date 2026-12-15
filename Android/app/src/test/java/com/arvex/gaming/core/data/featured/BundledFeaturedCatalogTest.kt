package com.arvex.gaming.core.data.featured

import com.arvex.gaming.core.domain.FeaturedAction
import com.arvex.gaming.core.domain.FeaturedItem
import com.arvex.gaming.core.domain.FeaturedKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The bundled banner content is editorial and offline. These tests hold the rules that make it safe
 * to render without a backend or a sponsor.
 */
class BundledFeaturedCatalogTest {

    @Test
    fun every_item_has_a_unique_id_and_a_title() {
        val items = BundledFeaturedCatalog.items

        assertTrue(items.isNotEmpty())
        assertEquals(items.size, items.map { it.id }.distinct().size)
        assertTrue(items.all { it.title.isNotBlank() })
    }

    @Test
    fun every_item_has_original_arvex_artwork() {
        // A missing key would render the plain surface fallback, which is not the approved banner.
        assertTrue(BundledFeaturedCatalog.items.all { !it.artworkKey.isNullOrBlank() })
    }

    @Test
    fun no_item_links_to_an_external_site_yet() {
        // No publisher artwork or partner destination is cleared, so nothing may leave the app.
        val external = BundledFeaturedCatalog.items.filter {
            it.action is FeaturedAction.OpenDestination
        }

        assertTrue(external.isEmpty())
    }

    @Test
    fun the_module_item_is_informative_and_not_interactive() {
        val module = BundledFeaturedCatalog.items.single { it.kind == FeaturedKind.Module }

        assertEquals(FeaturedAction.None, module.action)
    }

    @Test
    fun the_announcement_opens_an_approved_internal_destination() {
        val announcement = BundledFeaturedCatalog.items.single {
            it.action == FeaturedAction.OpenGameSpace
        }

        assertEquals(FeaturedKind.Announcement, announcement.kind)
    }

    @Test
    fun an_item_without_a_window_is_visible_now() {
        val item = BundledFeaturedCatalog.items.first()

        assertTrue(item.isVisibleAt(0L))
        assertTrue(item.isVisibleAt(System.currentTimeMillis()))
    }

    @Test
    fun a_validity_window_is_respected() {
        val item = FeaturedItem(
            id = "event",
            kind = FeaturedKind.Event,
            title = "Weekend event",
            action = FeaturedAction.None,
            validFromEpochMillis = 1_000L,
            validUntilEpochMillis = 2_000L,
        )

        assertFalse(item.isVisibleAt(999L))
        assertTrue(item.isVisibleAt(1_000L))
        assertTrue(item.isVisibleAt(1_999L))
        assertFalse(item.isVisibleAt(2_000L))
    }

    @Test(expected = IllegalArgumentException::class)
    fun an_external_action_must_use_https() {
        FeaturedItem(
            id = "insecure",
            kind = FeaturedKind.Game,
            title = "Insecure",
            action = FeaturedAction.OpenDestination("http://example.com"),
        )
    }

    @Test
    fun banner_artwork_keys_differ_so_pages_are_visually_distinct() {
        val keys = BundledFeaturedCatalog.items.mapNotNull { it.artworkKey }

        assertEquals(keys.size, keys.distinct().size)
        assertNotEquals(1, keys.size)
    }
}
