package com.arvex.gaming.core.data.suggested

import com.arvex.gaming.core.domain.PlatformId
import com.arvex.gaming.core.domain.SuggestedGame
import com.arvex.gaming.core.domain.SuggestedGameCatalog
import com.arvex.gaming.core.model.PackageName

/**
 * The bundled ARVEX suggestion catalog.
 *
 * Every entry is a real, currently available Android game. Each package identifier was checked on
 * the game's Google Play listing and each destination is the game's official HTTPS site. Nothing
 * here is personalized, ranked from behaviour, sponsored or paid: this is a small editorial list
 * that can be replaced without touching the Home UI.
 *
 * No cover artwork is bundled, because ARVEX holds no redistribution licence for it. The shared
 * rich card shows the approved fallback artwork instead. The catalog works fully offline; opening a
 * destination uses the browser and needs no service from ARVEX.
 */
object CuratedSuggestedGameCatalog : SuggestedGameCatalog {

    override val games: List<SuggestedGame> = listOf(
        SuggestedGame(
            id = "minecraft",
            title = "Minecraft",
            platformId = PlatformId.Android,
            genre = "Sandbox",
            packageName = PackageName("com.mojang.minecraftpe"),
            officialUrl = "https://www.minecraft.net/en-us",
        ),
        SuggestedGame(
            id = "among-us",
            title = "Among Us",
            platformId = PlatformId.Android,
            genre = "Social deduction",
            packageName = PackageName("com.innersloth.spacemafia"),
            officialUrl = "https://www.innersloth.com/games/among-us/",
        ),
        SuggestedGame(
            id = "clash-of-clans",
            title = "Clash of Clans",
            platformId = PlatformId.Android,
            genre = "Strategy",
            packageName = PackageName("com.supercell.clashofclans"),
            officialUrl = "https://supercell.com/en/games/clashofclans/",
        ),
        SuggestedGame(
            id = "genshin-impact",
            title = "Genshin Impact",
            platformId = PlatformId.Android,
            genre = "Action role-playing",
            packageName = PackageName("com.miHoYo.GenshinImpact"),
            officialUrl = "https://genshin.hoyoverse.com/en/",
        ),
        SuggestedGame(
            id = "roblox",
            title = "Roblox",
            platformId = PlatformId.Android,
            genre = "Game creation",
            packageName = PackageName("com.roblox.client"),
            officialUrl = "https://www.roblox.com/",
        ),
        SuggestedGame(
            id = "pubg-mobile",
            title = "PUBG Mobile",
            platformId = PlatformId.Android,
            genre = "Battle royale",
            packageName = PackageName("com.tencent.ig"),
            officialUrl = "https://www.pubgmobile.com/",
        ),
        SuggestedGame(
            id = "wild-rift",
            title = "League of Legends: Wild Rift",
            platformId = PlatformId.Android,
            genre = "MOBA",
            packageName = PackageName("com.riotgames.league.wildrift"),
            officialUrl = "https://wildrift.leagueoflegends.com/",
        ),
    )

    init {
        require(games.map { it.id }.distinct().size == games.size) {
            "Suggested game ids must be unique."
        }
        require(games.mapNotNull { it.packageName }.distinct().size ==
            games.count { it.packageName != null }) {
            "Suggested game package names must be unique."
        }
        require(games.map { it.officialUrl }.distinct().size == games.size) {
            "Suggested game destinations must be unique."
        }
    }
}
