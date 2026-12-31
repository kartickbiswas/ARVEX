# ARVEX — Artwork licensing record

**Status:** Policy recorded 2026-12-14 (ADR 0010). Retained asset provenance and
Android reuse conditions were reviewed 2026-12-31.
**Last updated:** 2026-12-31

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

## Retained branding and launcher assets

The owner confirms that the ARVEX branding was AI-generated specifically for the
ARVEX project. The retained branding files are:

- `Android/app/src/main/res/drawable-nodpi/arvex_brand_lockup.png`
- `Icons/ARVEX Beyond Games Logo(2).png`
- `Icons/ARVEX Beyond Games Logo(3).png`
- `Icons/White ARVEX Beyond Games Logo.png`
- `Icons/arvex_light_transparent.png`

This records owner-reported provenance only. It does not assert copyrightability,
exclusive copyright, trademark clearance, or that every element is free of third-party
rights.

The owner confirms that the retained launcher variants are the default icons generated
by Android Studio: `ic_launcher.webp` and `ic_launcher_round.webp` in the `mipmap-mdpi`,
`mipmap-hdpi`, `mipmap-xhdpi`, `mipmap-xxhdpi`, and `mipmap-xxxhdpi` resource directories.
The images include the Android robot.

The official [Android brand guidelines](https://developer.android.com/distribute/marketing-tools/brand-guidelines)
allow reproduction or modification of the Android robot under
[CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) with the prescribed
attribution. The guidelines also state that Google retains the Android robot trademark,
that users must not claim trademark rights in it, and that creatives using Android or
Google marks require Android Brand Team review and approval.

The [Android SDK License Agreement](https://developer.android.com/studio/terms)
sections 3.4, 3.5, and 3.7 address SDK redistribution, separately licensed open-source
components, and Google trademarks. Those terms do not identify a separate redistribution
license for these exact generated icon files. The official
[Android Studio templates documentation](https://developer.android.com/studio/projects/templates)
describes templates that create code and non-code project files, but does not state
redistribution terms for this icon output. The Android Studio version and exact template
source used for these files are not recorded.

Accordingly, the Android robot component has a documented CC BY 3.0 reuse path when its
attribution conditions are met, but clearance for the complete generated launcher-icon
composition is not established. No Android Brand Team approval is recorded, and the
repository notice alone has not been verified as attribution accompanying the distributed
icon. Do not represent the launcher images as fully cleared for redistribution until
those issues are resolved or the icons are replaced with original ARVEX artwork.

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
- The Task 2.2B UI-review screenshots are excluded from public history. Their exclusion
  does not establish licensing for the separately retained launcher assets.

## Outcome for Task 2.2C (implemented 2026-12-14)

- **Featured banner:** the two vector drawables were deleted. The artwork is now drawn in Compose at
  runtime from each item's `artworkKey` — a six-tile game shelf with one crimson tile, and four bars
  on a baseline. It is still original ARVEX artwork, so no licence record is needed, and no image
  file, font or stock asset was added.
- **Suggested Games:** the fallback is now a single muted initial over a 2 dp crimson rule. It is
  still ARVEX-made, and the catalog still carries no `artworkKey` because no publisher has granted
  permission. The record table stays empty on purpose.
- **Runtime:** no artwork API, account, key, token or network call was added in Task 2.2C.

