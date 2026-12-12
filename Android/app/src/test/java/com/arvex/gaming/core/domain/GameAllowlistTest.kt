package com.arvex.gaming.core.domain

import com.arvex.gaming.core.model.PackageName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Validation and de-duplication behaviour of the curated game allowlist. */
class GameAllowlistTest {

    @Test
    fun `the default allowlist is empty`() {
        assertEquals(0, GameAllowlist.Empty.size)
        assertFalse(GameAllowlist.Empty.contains(PackageName("com.example.game")))
    }

    @Test
    fun `valid package identifiers are accepted`() {
        val allowlist = GameAllowlist.of("com.example.game", "org.example.puzzle_2")

        assertEquals(2, allowlist.size)
        assertTrue(allowlist.contains(PackageName("com.example.game")))
        assertTrue(allowlist.contains(PackageName("org.example.puzzle_2")))
    }

    @Test
    fun `duplicate identifiers do not change the allowlist`() {
        val allowlist = GameAllowlist.of("com.example.game", "com.example.game")

        assertEquals(1, allowlist.size)
    }

    @Test
    fun `invalid identifiers are rejected`() {
        val invalid = listOf(
            "",
            "game",
            ".com.example",
            "com.example.",
            "com..example",
            "com.1example.game",
            "com.exa mple.game",
            "com.example.game-2",
        )

        invalid.forEach { value ->
            assertThrows("$value must be rejected", IllegalArgumentException::class.java) {
                GameAllowlist.of(value)
            }
        }
    }

    @Test
    fun `contains compares validated package values`() {
        val allowlist = GameAllowlist.of("com.example.game")

        assertTrue(allowlist.contains(PackageName("com.example.game")))
        assertFalse(allowlist.contains(PackageName("com.example.game2")))
    }
}
