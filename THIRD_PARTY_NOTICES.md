# Third-party notices

<!-- Written by `npm run notices`; edit app/cli/notices.ts, not this file. -->

Re-roll is licensed under the GNU General Public License, version 3 or later (see `LICENSE`). It includes or depends on the following third-party work.

## Bundled or required at runtime

- **Kokoro-82M** voice model and its af_heart voice (Apache-2.0), which spoke the shipped adventures' recorded narration (`plugins/adventures/*/narration`). Source: https://huggingface.co/hexgrad/Kokoro-82M
- **Solbera's D&D 5e fonts** (CC BY-SA 4.0): Bookinsanity, Mr Eaves Small Caps, Nodesto Caps Condensed, Scaly Sans and Scaly Sans Caps, unchanged from https://github.com/jonathonf/solbera-dnd-fonts, except that the Kotlin game's copies of Bookinsanity, Nodesto Caps Condensed, Scaly Sans and Scaly Sans Caps set OS/2 fsSelection bit 7 (USE_TYPO_METRICS), with the OS/2 version raised to 4 where it was lower, so Windows lays them out as other systems do (modified 2026-12-11). Their licence is below.
- **Art in the shipped adventures**: public-domain paintings from Wikimedia Commons, and icons by Lorc and Delapouite from game-icons.net (CC BY 3.0), resized or drawn onto tokens and a map. Each file is listed under Music, sounds and art below, and a game's About credits its own.
- **Music and sounds**: Kevin MacLeod's music from incompetech.com (CC BY 4.0) and Kenney's audio packs from kenney.nl (CC0 1.0), trimmed and re-encoded. Each file is listed under Music, sounds and art below, and the game's About credits them.
- **System Reference Document 5.2** (CC BY 4.0) by Wizards of the Coast, the basis of `plugins/rules/srd52` and the shipped adventures' rules. See the attribution in that plugin.
- **System Reference Document 5.2.1** (CC BY 4.0), kept as text in `sources/srd52/text` to check `plugins/rules/srd52` against; not shipped in the game. This work includes material from the System Reference Document 5.2.1 (“SRD 5.2.1”) by Wizards of the Coast LLC, available at https://www.dndbeyond.com/srd. The SRD 5.2.1 is licensed under the Creative Commons Attribution 4.0 International License, available at https://creativecommons.org/licenses/by/4.0/legalcode. Changes: the text was extracted from the PDF with `pdftotext`, one column at a time, and split into files by chapter, so its layout, tables and art are lost (see `sources/srd52/README.md`).
- **Concentus** (BSD-3-Clause), the Java port of the Opus reference library by Logan Stromberg, after the Xiph.Org Foundation, Skype, CSIRO, Octasic, Jean-Marc Valin, Gregory Maxwell, Koen Vos, Timothy B. Terriberry and Mark Borgerding, vendored unmodified in `kotlin/third-party/concentus` from https://github.com/lostromb/concentus at commit 9edc8dcd3ae9f3fa4793c03ff3caeaec1add42c5; the Kotlin desktop game decodes its sounds with it. Its licence is below.
- **The Kotlin desktop game's Maven libraries**: Compose Multiplatform, the Kotlin standard library, kotlinx, AndroidX and the rest, each with its licence in `kotlin/THIRD_PARTY_LIBRARIES.md`, which `./gradlew :reroll-app:desktop:notices` writes from their POMs and the game's installers carry beside this file.

## Music, sounds and art

Each file's credit, from the `credits.json` beside it (`engine/shell/sounds/credits.json`, `plugins/adventures/goblin-ambush/assets/credits.json`, `plugins/adventures/haunted-house/assets/credits.json`, `plugins/systems/dnd5.5e/ui/sounds/credits.json`, `kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/credits.json`). CC0 1.0 is at https://creativecommons.org/publicdomain/zero/1.0/, CC BY 3.0 at https://creativecommons.org/licenses/by/3.0/ and CC BY 4.0 at https://creativecommons.org/licenses/by/4.0/, and PD is the public domain.

| File | Title | Author | Licence | Source | Changes |
| --- | --- | --- | --- | --- | --- |
| engine/shell/sounds/music-explore.ogg | Suonatore di Liuto | Kevin MacLeod (incompetech.com) | CC-BY-4.0 | https://incompetech.com/music/royalty-free/index.html?isrc=USUAN1400023 | the first 100 seconds, loudness-normalised and faded in and out, re-encoded to Opus, with an AAC copy |
| engine/shell/sounds/music-tension.ogg | Gathering Darkness | Kevin MacLeod (incompetech.com) | CC-BY-4.0 | https://incompetech.com/music/royalty-free/index.html?isrc=USUAN1100849 | the first 100 seconds, loudness-normalised and faded in and out, re-encoded to Opus, with an AAC copy |
| engine/shell/sounds/music-combat.ogg | Five Armies | Kevin MacLeod (incompetech.com) | CC-BY-4.0 | https://incompetech.com/music/royalty-free/index.html?isrc=USUAN1100875 | the first 100 seconds, loudness-normalised and faded in and out, re-encoded to Opus, with an AAC copy |
| engine/shell/sounds/level-up.ogg | jingles_PIZZI02 from Music Jingles | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/music-jingles | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| engine/shell/sounds/victory.ogg | jingles_PIZZI12 from Music Jingles | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/music-jingles | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| engine/shell/sounds/defeat.ogg | jingles_PIZZI01 from Music Jingles | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/music-jingles | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| engine/shell/sounds/rest.ogg | jingles_PIZZI13 from Music Jingles | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/music-jingles | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| engine/shell/sounds/shop.ogg | handleCoins2 from RPG Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/rpg-audio | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| engine/shell/sounds/page.ogg | bookFlip2 from RPG Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/rpg-audio | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/adventures/goblin-ambush/assets/cover.webp | Road in a Pine Forest (1870) | Fyodor Vasilyev | PD | https://commons.wikimedia.org/wiki/File:Vasilyev_Road_in_a_pine_forest_1870_grm.jpg | resized, WebP |
| plugins/adventures/goblin-ambush/assets/road.webp | Road in a Pine Forest (1885) | Ivan Shishkin | PD | https://commons.wikimedia.org/wiki/File:%D0%94%D0%BE%D1%80%D0%BE%D0%B3%D0%B0_%D0%B2_%D1%81%D0%BE%D1%81%D0%BD%D0%BE%D0%B2%D0%BE%D0%BC_%D0%BB%D0%B5%D1%81%D1%83_(%D0%A8%D0%B8%D1%88%D0%BA%D0%B8%D0%BD).jpg | cropped, WebP |
| plugins/adventures/goblin-ambush/assets/fight.webp | Landscape with Travelers Ambushed on a Road at the Edge of a Forest | Pieter de Neyn | PD | https://commons.wikimedia.org/wiki/File:Landscape_with_travelers_ambushed_on_a_road_at_the_edge_of_a_forest).webp | cropped, resized, WebP |
| plugins/adventures/goblin-ambush/assets/village.webp | Village Road | Isaac Levitan | PD | https://commons.wikimedia.org/wiki/File:Isaak_Iljit%C5%A1_Levitan_-_Village_Road_-_A_V_4493_-_Finnish_National_Gallery.jpg | cropped, resized, WebP |
| plugins/adventures/goblin-ambush/assets/camp.webp | Camp Fire (1880) | Winslow Homer | CC0-1.0 | https://commons.wikimedia.org/wiki/File:Camp_Fire_MET_DT2829.jpg | cropped, resized, WebP |
| plugins/adventures/goblin-ambush/assets/safe-road.webp | Vladimirka (1892) | Isaac Levitan | PD | https://commons.wikimedia.org/wiki/File:Vladimirka_without_frame.jpg | cropped, resized, WebP |
| plugins/adventures/goblin-ambush/assets/goblin-warrior.webp | Goblin Head | Delapouite | CC-BY-3.0 | https://game-icons.net/1x1/delapouite/goblin-head.html | inked onto a paper ground, WebP |
| plugins/adventures/goblin-ambush/assets/goblin-chief.webp | Goblin Head and Crown | Delapouite (Goblin Head) and Lorc (Crown) | CC-BY-3.0 | https://game-icons.net/1x1/delapouite/goblin-head.html | combined with https://game-icons.net/1x1/lorc/crown.html and inked onto a paper ground, WebP |
| plugins/adventures/goblin-ambush/assets/road-map.webp | Pine Tree, Dead Wood, Stone Pile and Horse Head icons | Lorc (Pine Tree, Dead Wood) and Delapouite (Stone Pile, Horse Head) | CC-BY-3.0 | https://game-icons.net/ | drawn as symbols onto an original battle map of the old road, from https://game-icons.net/1x1/lorc/pine-tree.html, https://game-icons.net/1x1/lorc/dead-wood.html, https://game-icons.net/1x1/delapouite/stone-pile.html and https://game-icons.net/1x1/delapouite/horse-head.html |
| plugins/adventures/haunted-house/assets/cover.webp | Old English House by Moonlight | John Atkinson Grimshaw | PD | https://commons.wikimedia.org/wiki/File:John_Atkinson_Grimshaw_-_Old_English_House_by_Moonlight_-_2013.907_-_Museum_of_Fine_Arts.jpg | resized, WebP |
| plugins/adventures/haunted-house/assets/hallway.webp | Interior. Strandgade 30 (1901) | Vilhelm Hammershøi | PD | https://commons.wikimedia.org/wiki/File:Interior._Strandgade_30_(SM_2402).png | cropped, resized, WebP |
| plugins/adventures/haunted-house/assets/cellar-door.webp | White Doors. Interior from Strandgade 25 (1913) | Vilhelm Hammershøi | PD | https://commons.wikimedia.org/wiki/File:Vilhelm_Hammersh%C3%B8i_-_Hvide_d%C3%B8re._Interi%C3%B8r_fra_Strandgade_25_-_1913.png | cropped, resized, WebP |
| plugins/adventures/haunted-house/assets/footsteps-above.webp | Dust Motes Dancing in the Sunbeams (1900) | Vilhelm Hammershøi | PD | https://commons.wikimedia.org/wiki/File:Hammersh%C3%B8i_Dust_motes_dancing.jpg | cropped, WebP |
| plugins/adventures/haunted-house/assets/doors-seal.webp | White Doors, Open Doors (1905) | Vilhelm Hammershøi | PD | https://commons.wikimedia.org/wiki/File:Vilhelm_Hammersh%C3%B8i-_Wei%C3%9Fe_T%C3%BCren,_offene_T%C3%BCren,_1905.jpg | cropped, resized, WebP |
| plugins/adventures/haunted-house/assets/escape.webp | A Moonlit Lane (1874) | John Atkinson Grimshaw | PD | https://commons.wikimedia.org/wiki/File:John_Atkinson_Grimshaw_-_A_moonlit_lane.jpg | cropped, resized, WebP |
| plugins/systems/dnd5.5e/ui/sounds/fight-won.ogg | jingles_PIZZI10 from Music Jingles | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/music-jingles | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/fight-start.ogg | drawKnife1 from RPG Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/rpg-audio | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/dice-1.ogg | dice-throw-1 from Casino Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/casino-audio | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/dice-2.ogg | dice-throw-2 from Casino Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/casino-audio | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/dice-3.ogg | dice-throw-3 from Casino Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/casino-audio | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/hit-1.ogg | impactPunch_heavy_000 from Impact Sounds | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/impact-sounds | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/hit-2.ogg | impactPunch_heavy_001 from Impact Sounds | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/impact-sounds | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/hit-3.ogg | impactPunch_heavy_002 from Impact Sounds | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/impact-sounds | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/critical.ogg | impactPlate_heavy_000 from Impact Sounds | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/impact-sounds | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/down.ogg | dropLeather from RPG Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/rpg-audio | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/step-1.ogg | footstep00 from RPG Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/rpg-audio | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/step-2.ogg | footstep01 from RPG Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/rpg-audio | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/step-3.ogg | footstep02 from RPG Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/rpg-audio | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/turn.ogg | tick_002 from Interface Sounds | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/interface-sounds | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/status.ogg | glass_002 from Interface Sounds | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/interface-sounds | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/resist.ogg | impactMetal_heavy_000 from Impact Sounds | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/impact-sounds | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/legendary.ogg | impactBell_heavy_000 from Impact Sounds | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/impact-sounds | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/lair.ogg | impactMining_000 from Impact Sounds | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/impact-sounds | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| plugins/systems/dnd5.5e/ui/sounds/coins.ogg | handleCoins from RPG Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/rpg-audio | peak-normalised, re-encoded to mono Opus, with an AAC copy |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/music-explore.ogg | Suonatore di Liuto | Kevin MacLeod (incompetech.com) | CC-BY-4.0 | https://incompetech.com/music/royalty-free/index.html?isrc=USUAN1400023 | the first 100 seconds, loudness-normalised and faded in and out, re-encoded to Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/music-tension.ogg | Gathering Darkness | Kevin MacLeod (incompetech.com) | CC-BY-4.0 | https://incompetech.com/music/royalty-free/index.html?isrc=USUAN1100849 | the first 100 seconds, loudness-normalised and faded in and out, re-encoded to Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/music-combat.ogg | Five Armies | Kevin MacLeod (incompetech.com) | CC-BY-4.0 | https://incompetech.com/music/royalty-free/index.html?isrc=USUAN1100875 | the first 100 seconds, loudness-normalised and faded in and out, re-encoded to Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/victory.ogg | jingles_PIZZI12 from Music Jingles | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/music-jingles | peak-normalised, re-encoded to mono Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/defeat.ogg | jingles_PIZZI01 from Music Jingles | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/music-jingles | peak-normalised, re-encoded to mono Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/page.ogg | bookFlip2 from RPG Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/rpg-audio | peak-normalised, re-encoded to mono Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/dice.ogg | dice-throw-1 from Casino Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/casino-audio | peak-normalised, re-encoded to mono Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/hit.ogg | impactPunch_heavy_000 from Impact Sounds | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/impact-sounds | peak-normalised, re-encoded to mono Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/critical.ogg | impactPlate_heavy_000 from Impact Sounds | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/impact-sounds | peak-normalised, re-encoded to mono Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/down.ogg | dropLeather from RPG Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/rpg-audio | peak-normalised, re-encoded to mono Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/step.ogg | footstep00 from RPG Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/rpg-audio | peak-normalised, re-encoded to mono Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/turn.ogg | tick_002 from Interface Sounds | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/interface-sounds | peak-normalised, re-encoded to mono Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/status.ogg | glass_002 from Interface Sounds | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/interface-sounds | peak-normalised, re-encoded to mono Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/resist.ogg | impactMetal_heavy_000 from Impact Sounds | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/impact-sounds | peak-normalised, re-encoded to mono Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/legendary.ogg | impactBell_heavy_000 from Impact Sounds | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/impact-sounds | peak-normalised, re-encoded to mono Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/lair.ogg | impactMining_000 from Impact Sounds | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/impact-sounds | peak-normalised, re-encoded to mono Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/fight-start.ogg | drawKnife1 from RPG Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/rpg-audio | peak-normalised, re-encoded to mono Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/fight-won.ogg | jingles_PIZZI10 from Music Jingles | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/music-jingles | peak-normalised, re-encoded to mono Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/rest.ogg | jingles_PIZZI13 from Music Jingles | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/music-jingles | peak-normalised, re-encoded to mono Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/shop.ogg | handleCoins2 from RPG Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/rpg-audio | peak-normalised, re-encoded to mono Opus |
| kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/coins.ogg | handleCoins from RPG Audio | Kenney (kenney.nl) | CC0-1.0 | https://kenney.nl/assets/rpg-audio | peak-normalised, re-encoded to mono Opus |

## Licence texts

Used by: Solbera's D&D 5e fonts

```text
Attribution-ShareAlike 4.0 International

=======================================================================

Creative Commons Corporation ("Creative Commons") is not a law firm and
does not provide legal services or legal advice. Distribution of
Creative Commons public licenses does not create a lawyer-client or
other relationship. Creative Commons makes its licenses and related
information available on an "as-is" basis. Creative Commons gives no
warranties regarding its licenses, any material licensed under their
terms and conditions, or any related information. Creative Commons
disclaims all liability for damages resulting from their use to the
fullest extent possible.

Using Creative Commons Public Licenses

Creative Commons public licenses provide a standard set of terms and
conditions that creators and other rights holders may use to share
original works of authorship and other material subject to copyright
and certain other rights specified in the public license below. The
following considerations are for informational purposes only, are not
exhaustive, and do not form part of our licenses.

     Considerations for licensors: Our public licenses are
     intended for use by those authorized to give the public
     permission to use material in ways otherwise restricted by
     copyright and certain other rights. Our licenses are
     irrevocable. Licensors should read and understand the terms
     and conditions of the license they choose before applying it.
     Licensors should also secure all rights necessary before
     applying our licenses so that the public can reuse the
     material as expected. Licensors should clearly mark any
     material not subject to the license. This includes other CC-
     licensed material, or material used under an exception or
     limitation to copyright. More considerations for licensors:
	wiki.creativecommons.org/Considerations_for_licensors

     Considerations for the public: By using one of our public
     licenses, a licensor grants the public permission to use the
     licensed material under specified terms and conditions. If
     the licensor's permission is not necessary for any reason--for
     example, because of any applicable exception or limitation to
     copyright--then that use is not regulated by the license. Our
     licenses grant only permissions under copyright and certain
     other rights that a licensor has authority to grant. Use of
     the licensed material may still be restricted for other
     reasons, including because others have copyright or other
     rights in the material. A licensor may make special requests,
     such as asking that all changes be marked or described.
     Although not required by our licenses, you are encouraged to
     respect those requests where reasonable. More_considerations
     for the public: 
	wiki.creativecommons.org/Considerations_for_licensees

=======================================================================

Creative Commons Attribution-ShareAlike 4.0 International Public
License

By exercising the Licensed Rights (defined below), You accept and agree
to be bound by the terms and conditions of this Creative Commons
Attribution-ShareAlike 4.0 International Public License ("Public
License"). To the extent this Public License may be interpreted as a
contract, You are granted the Licensed Rights in consideration of Your
acceptance of these terms and conditions, and the Licensor grants You
such rights in consideration of benefits the Licensor receives from
making the Licensed Material available under these terms and
conditions.


Section 1 -- Definitions.

  a. Adapted Material means material subject to Copyright and Similar
     Rights that is derived from or based upon the Licensed Material
     and in which the Licensed Material is translated, altered,
     arranged, transformed, or otherwise modified in a manner requiring
     permission under the Copyright and Similar Rights held by the
     Licensor. For purposes of this Public License, where the Licensed
     Material is a musical work, performance, or sound recording,
     Adapted Material is always produced where the Licensed Material is
     synched in timed relation with a moving image.

  b. Adapter's License means the license You apply to Your Copyright
     and Similar Rights in Your contributions to Adapted Material in
     accordance with the terms and conditions of this Public License.

  c. BY-SA Compatible License means a license listed at
     creativecommons.org/compatiblelicenses, approved by Creative
     Commons as essentially the equivalent of this Public License.

  d. Copyright and Similar Rights means copyright and/or similar rights
     closely related to copyright including, without limitation,
     performance, broadcast, sound recording, and Sui Generis Database
     Rights, without regard to how the rights are labeled or
     categorized. For purposes of this Public License, the rights
     specified in Section 2(b)(1)-(2) are not Copyright and Similar
     Rights.

  e. Effective Technological Measures means those measures that, in the
     absence of proper authority, may not be circumvented under laws
     fulfilling obligations under Article 11 of the WIPO Copyright
     Treaty adopted on December 20, 1996, and/or similar international
     agreements.

  f. Exceptions and Limitations means fair use, fair dealing, and/or
     any other exception or limitation to Copyright and Similar Rights
     that applies to Your use of the Licensed Material.

  g. License Elements means the license attributes listed in the name
     of a Creative Commons Public License. The License Elements of this
     Public License are Attribution and ShareAlike.

  h. Licensed Material means the artistic or literary work, database,
     or other material to which the Licensor applied this Public
     License.

  i. Licensed Rights means the rights granted to You subject to the
     terms and conditions of this Public License, which are limited to
     all Copyright and Similar Rights that apply to Your use of the
     Licensed Material and that the Licensor has authority to license.

  j. Licensor means the individual(s) or entity(ies) granting rights
     under this Public License.

  k. Share means to provide material to the public by any means or
     process that requires permission under the Licensed Rights, such
     as reproduction, public display, public performance, distribution,
     dissemination, communication, or importation, and to make material
     available to the public including in ways that members of the
     public may access the material from a place and at a time
     individually chosen by them.

  l. Sui Generis Database Rights means rights other than copyright
     resulting from Directive 96/9/EC of the European Parliament and of
     the Council of 11 March 1996 on the legal protection of databases,
     as amended and/or succeeded, as well as other essentially
     equivalent rights anywhere in the world.

  m. You means the individual or entity exercising the Licensed Rights
     under this Public License. Your has a corresponding meaning.


Section 2 -- Scope.

  a. License grant.

       1. Subject to the terms and conditions of this Public License,
          the Licensor hereby grants You a worldwide, royalty-free,
          non-sublicensable, non-exclusive, irrevocable license to
          exercise the Licensed Rights in the Licensed Material to:

            a. reproduce and Share the Licensed Material, in whole or
               in part; and

            b. produce, reproduce, and Share Adapted Material.

       2. Exceptions and Limitations. For the avoidance of doubt, where
          Exceptions and Limitations apply to Your use, this Public
          License does not apply, and You do not need to comply with
          its terms and conditions.

       3. Term. The term of this Public License is specified in Section
          6(a).

       4. Media and formats; technical modifications allowed. The
          Licensor authorizes You to exercise the Licensed Rights in
          all media and formats whether now known or hereafter created,
          and to make technical modifications necessary to do so. The
          Licensor waives and/or agrees not to assert any right or
          authority to forbid You from making technical modifications
          necessary to exercise the Licensed Rights, including
          technical modifications necessary to circumvent Effective
          Technological Measures. For purposes of this Public License,
          simply making modifications authorized by this Section 2(a)
          (4) never produces Adapted Material.

       5. Downstream recipients.

            a. Offer from the Licensor -- Licensed Material. Every
               recipient of the Licensed Material automatically
               receives an offer from the Licensor to exercise the
               Licensed Rights under the terms and conditions of this
               Public License.

            b. Additional offer from the Licensor -- Adapted Material.
               Every recipient of Adapted Material from You
               automatically receives an offer from the Licensor to
               exercise the Licensed Rights in the Adapted Material
               under the conditions of the Adapter's License You apply.

            c. No downstream restrictions. You may not offer or impose
               any additional or different terms or conditions on, or
               apply any Effective Technological Measures to, the
               Licensed Material if doing so restricts exercise of the
               Licensed Rights by any recipient of the Licensed
               Material.

       6. No endorsement. Nothing in this Public License constitutes or
          may be construed as permission to assert or imply that You
          are, or that Your use of the Licensed Material is, connected
          with, or sponsored, endorsed, or granted official status by,
          the Licensor or others designated to receive attribution as
          provided in Section 3(a)(1)(A)(i).

  b. Other rights.

       1. Moral rights, such as the right of integrity, are not
          licensed under this Public License, nor are publicity,
          privacy, and/or other similar personality rights; however, to
          the extent possible, the Licensor waives and/or agrees not to
          assert any such rights held by the Licensor to the limited
          extent necessary to allow You to exercise the Licensed
          Rights, but not otherwise.

       2. Patent and trademark rights are not licensed under this
          Public License.

       3. To the extent possible, the Licensor waives any right to
          collect royalties from You for the exercise of the Licensed
          Rights, whether directly or through a collecting society
          under any voluntary or waivable statutory or compulsory
          licensing scheme. In all other cases the Licensor expressly
          reserves any right to collect such royalties.


Section 3 -- License Conditions.

Your exercise of the Licensed Rights is expressly made subject to the
following conditions.

  a. Attribution.

       1. If You Share the Licensed Material (including in modified
          form), You must:

            a. retain the following if it is supplied by the Licensor
               with the Licensed Material:

                 i. identification of the creator(s) of the Licensed
                    Material and any others designated to receive
                    attribution, in any reasonable manner requested by
                    the Licensor (including by pseudonym if
                    designated);

                ii. a copyright notice;

               iii. a notice that refers to this Public License;

                iv. a notice that refers to the disclaimer of
                    warranties;

                 v. a URI or hyperlink to the Licensed Material to the
                    extent reasonably practicable;

            b. indicate if You modified the Licensed Material and
               retain an indication of any previous modifications; and

            c. indicate the Licensed Material is licensed under this
               Public License, and include the text of, or the URI or
               hyperlink to, this Public License.

       2. You may satisfy the conditions in Section 3(a)(1) in any
          reasonable manner based on the medium, means, and context in
          which You Share the Licensed Material. For example, it may be
          reasonable to satisfy the conditions by providing a URI or
          hyperlink to a resource that includes the required
          information.

       3. If requested by the Licensor, You must remove any of the
          information required by Section 3(a)(1)(A) to the extent
          reasonably practicable.

  b. ShareAlike.

     In addition to the conditions in Section 3(a), if You Share
     Adapted Material You produce, the following conditions also apply.

       1. The Adapter's License You apply must be a Creative Commons
          license with the same License Elements, this version or
          later, or a BY-SA Compatible License.

       2. You must include the text of, or the URI or hyperlink to, the
          Adapter's License You apply. You may satisfy this condition
          in any reasonable manner based on the medium, means, and
          context in which You Share Adapted Material.

       3. You may not offer or impose any additional or different terms
          or conditions on, or apply any Effective Technological
          Measures to, Adapted Material that restrict exercise of the
          rights granted under the Adapter's License You apply.


Section 4 -- Sui Generis Database Rights.

Where the Licensed Rights include Sui Generis Database Rights that
apply to Your use of the Licensed Material:

  a. for the avoidance of doubt, Section 2(a)(1) grants You the right
     to extract, reuse, reproduce, and Share all or a substantial
     portion of the contents of the database;

  b. if You include all or a substantial portion of the database
     contents in a database in which You have Sui Generis Database
     Rights, then the database in which You have Sui Generis Database
     Rights (but not its individual contents) is Adapted Material,

     including for purposes of Section 3(b); and
  c. You must comply with the conditions in Section 3(a) if You Share
     all or a substantial portion of the contents of the database.

For the avoidance of doubt, this Section 4 supplements and does not
replace Your obligations under this Public License where the Licensed
Rights include other Copyright and Similar Rights.


Section 5 -- Disclaimer of Warranties and Limitation of Liability.

  a. UNLESS OTHERWISE SEPARATELY UNDERTAKEN BY THE LICENSOR, TO THE
     EXTENT POSSIBLE, THE LICENSOR OFFERS THE LICENSED MATERIAL AS-IS
     AND AS-AVAILABLE, AND MAKES NO REPRESENTATIONS OR WARRANTIES OF
     ANY KIND CONCERNING THE LICENSED MATERIAL, WHETHER EXPRESS,
     IMPLIED, STATUTORY, OR OTHER. THIS INCLUDES, WITHOUT LIMITATION,
     WARRANTIES OF TITLE, MERCHANTABILITY, FITNESS FOR A PARTICULAR
     PURPOSE, NON-INFRINGEMENT, ABSENCE OF LATENT OR OTHER DEFECTS,
     ACCURACY, OR THE PRESENCE OR ABSENCE OF ERRORS, WHETHER OR NOT
     KNOWN OR DISCOVERABLE. WHERE DISCLAIMERS OF WARRANTIES ARE NOT
     ALLOWED IN FULL OR IN PART, THIS DISCLAIMER MAY NOT APPLY TO YOU.

  b. TO THE EXTENT POSSIBLE, IN NO EVENT WILL THE LICENSOR BE LIABLE
     TO YOU ON ANY LEGAL THEORY (INCLUDING, WITHOUT LIMITATION,
     NEGLIGENCE) OR OTHERWISE FOR ANY DIRECT, SPECIAL, INDIRECT,
     INCIDENTAL, CONSEQUENTIAL, PUNITIVE, EXEMPLARY, OR OTHER LOSSES,
     COSTS, EXPENSES, OR DAMAGES ARISING OUT OF THIS PUBLIC LICENSE OR
     USE OF THE LICENSED MATERIAL, EVEN IF THE LICENSOR HAS BEEN
     ADVISED OF THE POSSIBILITY OF SUCH LOSSES, COSTS, EXPENSES, OR
     DAMAGES. WHERE A LIMITATION OF LIABILITY IS NOT ALLOWED IN FULL OR
     IN PART, THIS LIMITATION MAY NOT APPLY TO YOU.

  c. The disclaimer of warranties and limitation of liability provided
     above shall be interpreted in a manner that, to the extent
     possible, most closely approximates an absolute disclaimer and
     waiver of all liability.


Section 6 -- Term and Termination.

  a. This Public License applies for the term of the Copyright and
     Similar Rights licensed here. However, if You fail to comply with
     this Public License, then Your rights under this Public License
     terminate automatically.

  b. Where Your right to use the Licensed Material has terminated under
     Section 6(a), it reinstates:

       1. automatically as of the date the violation is cured, provided
          it is cured within 30 days of Your discovery of the
          violation; or

       2. upon express reinstatement by the Licensor.

     For the avoidance of doubt, this Section 6(b) does not affect any
     right the Licensor may have to seek remedies for Your violations
     of this Public License.

  c. For the avoidance of doubt, the Licensor may also offer the
     Licensed Material under separate terms or conditions or stop
     distributing the Licensed Material at any time; however, doing so
     will not terminate this Public License.

  d. Sections 1, 5, 6, 7, and 8 survive termination of this Public
     License.


Section 7 -- Other Terms and Conditions.

  a. The Licensor shall not be bound by any additional or different
     terms or conditions communicated by You unless expressly agreed.

  b. Any arrangements, understandings, or agreements regarding the
     Licensed Material not stated herein are separate from and
     independent of the terms and conditions of this Public License.


Section 8 -- Interpretation.

  a. For the avoidance of doubt, this Public License does not, and
     shall not be interpreted to, reduce, limit, restrict, or impose
     conditions on any use of the Licensed Material that could lawfully
     be made without permission under this Public License.

  b. To the extent possible, if any provision of this Public License is
     deemed unenforceable, it shall be automatically reformed to the
     minimum extent necessary to make it enforceable. If the provision
     cannot be reformed, it shall be severed from this Public License
     without affecting the enforceability of the remaining terms and
     conditions.

  c. No term or condition of this Public License will be waived and no
     failure to comply consented to unless expressly agreed to by the
     Licensor.

  d. Nothing in this Public License constitutes or may be interpreted
     as a limitation upon, or waiver of, any privileges and immunities
     that apply to the Licensor or You, including from the legal
     processes of any jurisdiction or authority.


=======================================================================

Creative Commons is not a party to its public
licenses. Notwithstanding, Creative Commons may elect to apply one of
its public licenses to material it publishes and in those instances
will be considered the “Licensor.” The text of the Creative Commons
public licenses is dedicated to the public domain under the CC0 Public
Domain Dedication. Except for the limited purpose of indicating that
material is shared under a Creative Commons public license or as
otherwise permitted by the Creative Commons policies published at
creativecommons.org/policies, Creative Commons does not authorize the
use of the trademark "Creative Commons" or any other trademark or logo
of Creative Commons without its prior written consent including,
without limitation, in connection with any unauthorized modifications
to any of its public licenses or any other arrangements,
understandings, or agreements concerning use of licensed material. For
the avoidance of doubt, this paragraph does not form part of the
public licenses.

Creative Commons may be contacted at creativecommons.org.
```

Used by: Concentus

```text
Copyright (c) by various holding parties, including (but not limited to): 
Skype Limited, Xiph.Org Foundation, CSIRO, Microsoft Corporation,
Jean-Marc Valin, Gregory Maxwell, Mark Borgerding, Timothy B. Terriberry,
Logan Stromberg. All rights are reserved by their respective holders.

Redistribution and use in source and binary forms, with or without
modification, are permitted provided that the following conditions are met:

* Redistributions of source code must retain the above copyright notice, this
  list of conditions and the following disclaimer.

* Redistributions in binary form must reproduce the above copyright notice,
  this list of conditions and the following disclaimer in the documentation
  and/or other materials provided with the distribution.

* Neither the name of Internet Society, IETF or IETF Trust, nor the
   names of specific contributors, may be used to endorse or promote
   products derived from this software without specific prior written
   permission.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.


This repository and its redistributable packages contain independently compiled
versions of the Opus C reference library, which is maintained by Xiph.org and the
Opus open-source contributors. The source code for these libraries is freely available
at https://gitlab.xiph.org/xiph/opus/-/tags/v1.5.2, and all binaries are being
redistributed to you under the same terms of the general Opus license dictated above.
```
