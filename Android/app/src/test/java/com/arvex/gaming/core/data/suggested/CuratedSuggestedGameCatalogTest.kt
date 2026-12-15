package com.arvex.gaming.core.data.suggested

import com.arvex.gaming.core.domain.PlatformId
import com.arvex.gaming.core.model.PackageName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Integrity checks for the bundled editorial catalog.
 *
 * A suggestion may only ship when it is a real Android game with a well-formed package identity and
 * an official HTTPS destination. The order is asserted because it is the deterministic editorial
 * order Home renders; nothing is re-sorted by user behaviour.
 */
class CuratedSuggestedGameCatalogTest {

    private val games = CuratedSuggestedGameCatalog.games

    @Test
    fun `the catalog has the approved editorial order and ids`() {
        assertEquals(
            listOf(
                "minecraft",
                "among-us",
                "clash-of-clans",
                "genshin-impact",
                "roblox",
                "pubg-mobile",
                "wild-rift",
            ),
            games.map { it.id },
        )
    }

    @Test
    fun `every suggestion is a real Android game with a verified package`() {
        games.forEach { game ->
            assertEquals("${game.id} must be Android", PlatformId.Android, game.platformId)
            assertTrue("${game.id} needs a package", game.packageName != null)
            assertTrue(
                "${game.id} has an invalid package ${game.packageName}",
                PackageName.isValid(game.packageName!!.value),
            )
            assertTrue("${game.id} is missing a genre", game.genre.isNotBlank())
            assertTrue("${game.id} is missing a title", game.title.isNotBlank())
        }
    }

    @Test
    fun `every destination is an explicit official HTTPS site`() {
        games.forEach { game ->
            assertTrue(
                "${game.id} must use HTTPS, was ${game.officialUrl}",
                game.officialUrl.startsWith("https://"),
            )
            assertTrue(
                "${game.id} must not link to a store or tracker",
                !game.officialUrl.contains("play.google.com"),
            )
        }
    }

    @Test
    fun `ids, packages and destinations are unique`() {
        assertEquals(games.size, games.map { it.id }.distinct().size)
        assertEquals(games.size, games.map { it.packageName }.distinct().size)
        assertEquals(games.size, games.map { it.officialUrl }.distinct().size)
    }

    @Test
    fun `known package identities stay stable`() {
        assertEquals(
            PackageName("com.mojang.minecraftpe"),
            games.first { it.id == "minecraft" }.packageName,
        )
        assertEquals(
            PackageName("com.innersloth.spacemafia"),
            games.first { it.id == "among-us" }.packageName,
        )
    }
}
