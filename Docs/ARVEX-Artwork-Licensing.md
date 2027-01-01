# ARVEX — Artwork licensing record

**Status:** Policy recorded 2026-12-14 (ADR 0010). No external artwork is bundled yet.
**Last updated:** 2027-01-01

This file records which artwork ARVEX may bundle, what evidence exists, and what is still missing.
It is the reviewer's check that no asset was bundled because it was merely easy to find.

## Policy

Accepted sources, in order:

1. Original ARVEX artwork.
2. Publisher artwork with **documented permission that covers third-party application use**.
3. Neutral fallback artwork.

Every bundled external asset must record: game identifier, publisher, original source URL,
retrieval date, licence or permission, attribution requirements, and redistribution or modification
restrictions. Public availability is not a licence. Editorial press-kit permission is not assumed to
cover redistribution inside an app.

Constraints: no runtime artwork API, no embedded API keys or secrets, no paid service, no backend.

## Candidate evidence (researched 2026-12-14)

| Game / publisher | Terms found | Allows bundling in ARVEX? |
| --- | --- | --- |
| Clash of Clans — Supercell | [Fan Content Policy](https://supercell.com/en/fan-content-policy): non-commercial fan guides and guide apps are named as permitted content; no fee of any kind, including in-app functionality, unless approved; fan kits are provided at fankit.supercell.com | **Only if** ARVEX stays non-commercial in that sense and the use is limited to identifying and discussing Supercell products. Needs owner decision and a saved copy of the terms at retrieval date. |
| Among Us — Innersloth | [Fan Creation Policy](https://www.innersloth.com/fan-creation-policy): personal, non-commercial use only; Innersloth states it will not issue licences for personal use; implying official association is not permitted | **No** for bundled app artwork. |
| Minecraft — Mojang / Microsoft | [EULA](https://www.minecraft.net/en-us/eula) forbids distributing content unless specifically agreed; [Usage Guidelines](http://aka.ms/MCUsageGuidelines) cover screenshots and videos, not app assets | **No** as written. Needs written permission. |
| Genshin Impact / Honkai — HoYoverse | [Fan Creations Guide](https://hsr.hoyoverse.com/en-us/news/125457): non-commercial personal use of materials on a personal fansite, with conditions | **No** for bundled app artwork. |
| Wild Rift — Riot Games | [Legal Jibber Jabber](https://www.riotgames.com/en/legal) prohibits using Riot IP in apps distributed on stores without a written licence or a valid Riot API key | **No** without a written licence. |
| Steam store capsules | [Steam Subscriber Agreement](https://store.steampowered.com/subscriber_agreement) grants personal, non-commercial use; copying and distributing need written consent. Capsule art belongs to each publisher | **No**. Steam access is not a redistribution licence. |
| IGDB | [API docs](https://api-docs.igdb.com/): free for **non-commercial** use under the Twitch Developer Agreement; commercial use needs a partnership; pictures remain publisher property | **No** for a distributed app without an agreement, and the client secret cannot live in the app. |
| RAWG | [API terms](https://api.rawg.io/docs/) and [terms](https://rawg.io/terms): attribution plus an active hyperlink, small-commercial limits, key required; general terms restrict reuse | **No** for bundled pictures. Usable later only with attribution inside a permitted scope. |
| SteamGridDB | Community uploads with unclear per-image rights ([API](https://www.steamgriddb.com/static/openapi.yml)) | **No**. Unverified licences. |
| Official publisher press / media kits | Terms differ per publisher and are often editorial-only | **Only** with written confirmation that third-party app use is allowed, recorded per asset. |

## Decision for Task 2.2B

- **Featured banner:** original ARVEX artwork only. Proposed initial catalog: (1) an ARVEX
  announcement that opens Game Space, (2) a "Performance Center — Coming soon" module item with no
  action. Both use ARVEX-made artwork, so no licence is required.
- **Suggested Games:** keep the neutral fallback artwork until a publisher grants written permission
  and the record above is filled in for that game. Do not bundle Steam, IGDB, RAWG or SteamGridDB
  images.
- No API keys, tokens or vendor accounts are added to the app.

## Launcher artwork closure

- The launcher artwork is owner-provided AI-generated ARVEX branding. It was created
  specifically for this project. The owner confirmation establishes project provenance only;
  it does not establish exclusive copyright ownership or trademark clearance.
- The launcher replacement replaces the Android Studio default
  `ic_launcher.webp` and `ic_launcher_round.webp` resources across the density-specific mipmap
  directories. The default Android adaptive foreground/background resources and their uncertain
  composite artwork are not retained or represented as cleared.
- Standard and round launcher variants are retained at mdpi, hdpi, xhdpi, xxhdpi and xxxhdpi.
  Adaptive foreground and background resources are used for API 26 and newer, with the manifest
  retaining `@mipmap/ic_launcher` and `@mipmap/ic_launcher_round`.
- The existing foreground is a complex branded lockup, not a suitable monochrome glyph. No
  automatic conversion was used. Themed-icon support is deferred until a purpose-built
  monochrome ARVEX mark is supplied.
- The Play Store launcher artwork is retained as owner-provided branded artwork in
  `Android/app/src/main/ic_launcher-playstore.png`; it is not duplicated in the application
  drawable resources.

## Outstanding

- Owner decision on whether ARVEX counts as non-commercial under Supercell's policy; if yes, request
  and record written confirmation before bundling Clash of Clans art.
- Written permission requests for any other game the owner wants illustrated.
- Save a dated copy or archive link of every terms page used as evidence.

## Outcome for Task 2.2B (implemented 2026-12-14)

- **Featured banner:** both items ship with original ARVEX vector compositions
  (`arvex_featured_welcome.xml`, `arvex_featured_performance_center.xml`). No third-party artwork is
  bundled, so no licence record is needed for the banner.
- **Suggested Games:** no publisher has granted permission yet, so the catalog carries no
  `artworkKey` and every card renders the neutral fallback (surface, diagonal crimson band, monogram
  plate, gamepad glyph). No Steam, IGDB, RAWG, SteamGridDB or press-kit image is bundled, and the
  record table above stays empty on purpose.
- **Runtime:** no artwork API, account, key or token was added. Adding a picture later still
  requires the per-asset record above before it can be bundled.
- Screenshots in `UI Reference Images/home-2.2b-review/` show launcher icons, which come from the
  device, and the ARVEX fallback cards. They are review evidence and are not part of the app bundle.

## Outcome for Task 2.2C (implemented 2026-12-14)

- **Featured banner:** the two vector drawables were deleted. The artwork is now drawn in Compose at
  runtime from each item's `artworkKey` — a six-tile game shelf with one crimson tile, and four bars
  on a baseline. It is still original ARVEX artwork, so no licence record is needed, and no image
  file, font or stock asset was added.
- **Suggested Games:** the fallback is now a single muted initial over a 2 dp crimson rule. It is
  still ARVEX-made, and the catalog still carries no `artworkKey` because no publisher has granted
  permission. The record table stays empty on purpose.
- **Runtime:** no artwork API, account, key, token or network call was added in Task 2.2C.

