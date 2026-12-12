package com.arvex.gaming.core.data.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The icon cache is bounded, so eviction is verified precisely here rather than by watching memory.
 */
class LruCacheTest {

    @Test
    fun `missing key returns null`() {
        assertNull(LruCache<String, String>(maxEntries = 2).get("absent"))
    }

    @Test
    fun `stored value is returned`() {
        val cache = LruCache<String, String>(maxEntries = 2)
        cache.put("a", "1")
        assertEquals("1", cache.get("a"))
        assertEquals(1, cache.size)
    }

    @Test
    fun `overflow evicts the least recently used entry`() {
        val cache = LruCache<String, String>(maxEntries = 2)
        cache.put("a", "1")
        cache.put("b", "2")
        cache.put("c", "3")

        assertNull(cache.get("a"))
        assertEquals("2", cache.get("b"))
        assertEquals("3", cache.get("c"))
        assertEquals(2, cache.size)
    }

    @Test
    fun `a read counts as a use and protects the entry`() {
        val cache = LruCache<String, String>(maxEntries = 2)
        cache.put("a", "1")
        cache.put("b", "2")

        // "a" is now the most recently used, so "b" is the eviction victim.
        cache.get("a")
        cache.put("c", "3")

        assertEquals("1", cache.get("a"))
        assertNull(cache.get("b"))
    }

    @Test
    fun `rewriting a key does not grow the cache and keeps it newest`() {
        val cache = LruCache<String, String>(maxEntries = 2)
        cache.put("a", "1")
        cache.put("b", "2")
        cache.put("a", "1-new")
        cache.put("c", "3")

        assertEquals("1-new", cache.get("a"))
        assertNull(cache.get("b"))
        assertEquals(2, cache.size)
    }

    @Test
    fun `clear empties the cache`() {
        val cache = LruCache<String, String>(maxEntries = 2)
        cache.put("a", "1")
        cache.clear()
        assertEquals(0, cache.size)
        assertNull(cache.get("a"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a non positive capacity is rejected`() {
        LruCache<String, String>(maxEntries = 0)
    }
}
