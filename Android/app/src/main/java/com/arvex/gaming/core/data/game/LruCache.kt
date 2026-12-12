package com.arvex.gaming.core.data.game

/**
 * A small access-ordered LRU map.
 *
 * It is deliberately framework-free and generic so eviction can be unit-tested on the host JVM
 * without `android.graphics.Bitmap`. It is **not** thread-safe; [AndroidGameIconProvider] guards
 * every access with a mutex.
 */
internal class LruCache<K : Any, V : Any>(private val maxEntries: Int) {

    init {
        require(maxEntries > 0) { "maxEntries must be positive, was $maxEntries" }
    }

    private val entries = object : LinkedHashMap<K, V>(maxEntries, LOAD_FACTOR, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>): Boolean =
            size > maxEntries
    }

    val size: Int get() = entries.size

    /** The cached value, or `null` when the key is absent. A read counts as a use. */
    fun get(key: K): V? = entries[key]

    fun put(key: K, value: V) {
        entries[key] = value
    }

    fun clear() {
        entries.clear()
    }

    private companion object {
        const val LOAD_FACTOR = 0.75f
    }
}
