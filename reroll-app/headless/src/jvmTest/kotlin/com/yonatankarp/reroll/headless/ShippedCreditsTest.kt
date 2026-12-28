package com.yonatankarp.reroll.headless

import kotlin.test.Test
import kotlin.test.assertEquals

// The credit the shipped goblin ambush's content asks to be given, as About shows it while it is played: the rules'
// attribution, then the licence the adventure names, then its pictures, each credited as its credits file
// writes it.
class ShippedCreditsTest {
    @Test
    fun `the goblin ambush gives the rules' attribution and their pictures' credits, then its own licence and its pictures' credits`() {
        // Given
        val expected = listOf(
            "This work includes material from the System Reference Document 5.2 (\"SRD 5.2\") by Wizards of the Coast LLC, available at https://www.dndbeyond.com/srd. The SRD 5.2 is licensed under the Creative Commons Attribution 4.0 International License, available at https://creativecommons.org/licenses/by/4.0/legalcode.",
            "“Barbarian” by Delapouite (CC BY 3.0), https://game-icons.net/1x1/delapouite/barbarian.html; inked onto a paper ground, WebP",
            "“Lyre” by Lorc (CC BY 3.0), https://game-icons.net/1x1/lorc/lyre.html; inked onto a paper ground, WebP",
            "“Holy Symbol” by Lorc (CC BY 3.0), https://game-icons.net/1x1/lorc/holy-symbol.html; inked onto a paper ground, WebP",
            "“Oak” by Lorc (CC BY 3.0), https://game-icons.net/1x1/lorc/oak.html; inked onto a paper ground, WebP",
            "“Visored Helm” by Lorc (CC BY 3.0), https://game-icons.net/1x1/lorc/visored-helm.html; inked onto a paper ground, WebP",
            "“Monk Face” by Delapouite (CC BY 3.0), https://game-icons.net/1x1/delapouite/monk-face.html; inked onto a paper ground, WebP",
            "“Winged Sword” by Lorc (CC BY 3.0), https://game-icons.net/1x1/lorc/winged-sword.html; inked onto a paper ground, WebP",
            "“Hood” by Lorc (CC BY 3.0), https://game-icons.net/1x1/lorc/hood.html; inked onto a paper ground, WebP",
            "“Cloak and Dagger” by Lorc (CC BY 3.0), https://game-icons.net/1x1/lorc/cloak-dagger.html; inked onto a paper ground, WebP",
            "“Aura” by Lorc (CC BY 3.0), https://game-icons.net/1x1/lorc/aura.html; inked onto a paper ground, WebP",
            "“Cultist” by Lorc (CC BY 3.0), https://game-icons.net/1x1/lorc/cultist.html; inked onto a paper ground, WebP",
            "“Wizard Face” by Delapouite (CC BY 3.0), https://game-icons.net/1x1/delapouite/wizard-face.html; inked onto a paper ground, WebP",
            "This adventure is licensed under GPL-3.0-or-later. Its art and sounds keep their own licences.",
            "“Road in a Pine Forest (1870)” by Fyodor Vasilyev (public domain), https://commons.wikimedia.org/wiki/File:Vasilyev_Road_in_a_pine_forest_1870_grm.jpg; resized, WebP",
            "“Road in a Pine Forest (1885)” by Ivan Shishkin (public domain), https://commons.wikimedia.org/wiki/File:%D0%94%D0%BE%D1%80%D0%BE%D0%B3%D0%B0_%D0%B2_%D1%81%D0%BE%D1%81%D0%BD%D0%BE%D0%B2%D0%BE%D0%BC_%D0%BB%D0%B5%D1%81%D1%83_(%D0%A8%D0%B8%D1%88%D0%BA%D0%B8%D0%BD).jpg; cropped, WebP",
            "“Landscape with Travelers Ambushed on a Road at the Edge of a Forest” by Pieter de Neyn (public domain), https://commons.wikimedia.org/wiki/File:Landscape_with_travelers_ambushed_on_a_road_at_the_edge_of_a_forest).webp; cropped, resized, WebP",
            "“Village Road” by Isaac Levitan (public domain), https://commons.wikimedia.org/wiki/File:Isaak_Iljit%C5%A1_Levitan_-_Village_Road_-_A_V_4493_-_Finnish_National_Gallery.jpg; cropped, resized, WebP",
            "“Camp Fire (1880)” by Winslow Homer (CC0 1.0), https://commons.wikimedia.org/wiki/File:Camp_Fire_MET_DT2829.jpg; cropped, resized, WebP",
            "“Vladimirka (1892)” by Isaac Levitan (public domain), https://commons.wikimedia.org/wiki/File:Vladimirka_without_frame.jpg; cropped, resized, WebP",
            "“Goblin Head” by Delapouite (CC BY 3.0), https://game-icons.net/1x1/delapouite/goblin-head.html; inked onto a paper ground, WebP",
            "“Goblin Head and Crown” by Delapouite (Goblin Head) and Lorc (Crown) (CC BY 3.0), https://game-icons.net/1x1/delapouite/goblin-head.html; combined with https://game-icons.net/1x1/lorc/crown.html and inked onto a paper ground, WebP",
            "“Pine Tree, Dead Wood, Stone Pile and Horse Head icons” by Lorc (Pine Tree, Dead Wood) and Delapouite (Stone Pile, Horse Head) (CC BY 3.0), https://game-icons.net/; drawn as symbols onto an original battle map of the old road, from https://game-icons.net/1x1/lorc/pine-tree.html, https://game-icons.net/1x1/lorc/dead-wood.html, https://game-icons.net/1x1/delapouite/stone-pile.html and https://game-icons.net/1x1/delapouite/horse-head.html",
        )

        // When
        val actual = u8a.sessions.first().credits

        // Then
        assertEquals(expected, actual)
    }
}
