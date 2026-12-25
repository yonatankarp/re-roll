package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import kotlin.test.Test
import kotlin.test.assertEquals

// A line of credit drawn with its addresses and the licences it names as links: each address shown as its site's name,
// unless the line says it is available at it, and each licence name opening the licence's text.
class LinkedTest {
    @Test
    fun `a picture's source is shown as its site's name and opens the picture's page`() {
        // Given
        val credit = "“Camp Fire (1880)” by Winslow Homer (CC0 1.0), " +
            "https://commons.wikimedia.org/wiki/File:Camp_Fire_MET_DT2829.jpg; cropped, resized, WebP"
        val expected = Drawn(
            "“Camp Fire (1880)” by Winslow Homer (CC0 1.0), commons.wikimedia.org; cropped, resized, WebP",
            listOf(
                "CC0 1.0" to CC0,
                "commons.wikimedia.org" to "https://commons.wikimedia.org/wiki/File:Camp_Fire_MET_DT2829.jpg",
            ),
        )

        // When
        val actual = drawn(credit)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules' attribution keeps its words and links each address it is available at`() {
        // Given
        val expected = Drawn(
            SRD_ATTRIBUTION,
            listOf(
                "https://www.dndbeyond.com/srd" to "https://www.dndbeyond.com/srd",
                "Creative Commons Attribution 4.0" to CC_BY_4,
                "https://creativecommons.org/licenses/by/4.0/legalcode" to "https://creativecommons.org/licenses/by/4.0/legalcode",
            ),
        )

        // When
        val actual = drawn(SRD_ATTRIBUTION)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an address in brackets ending a sentence leaves the bracket and the full stop to the sentence`() {
        // Given
        val credit = "Portions of this software are copyright © 1996-2026 The FreeType Project (https://freetype.org). All rights reserved."
        val expected = Drawn(
            "Portions of this software are copyright © 1996-2026 The FreeType Project (freetype.org). All rights reserved.",
            listOf("freetype.org" to "https://freetype.org"),
        )

        // When
        val actual = drawn(credit)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an address with brackets of its own keeps them`() {
        // Given
        val credit = "Paintings by Pieter de Neyn, https://commons.wikimedia.org/wiki/Category:Pieter_de_Neyn_(painter); cropped"
        val expected = Drawn(
            "Paintings by Pieter de Neyn, commons.wikimedia.org; cropped",
            listOf("commons.wikimedia.org" to "https://commons.wikimedia.org/wiki/Category:Pieter_de_Neyn_(painter)"),
        )

        // When
        val actual = drawn(credit)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an address a sentence's bracket closes keeps the bracket it opened`() {
        // Given
        val credit = "“Landscape” (https://commons.wikimedia.org/wiki/File:Landscape_(de_Neyn).webp), cropped"
        val expected = Drawn(
            "“Landscape” (commons.wikimedia.org), cropped",
            listOf("commons.wikimedia.org" to "https://commons.wikimedia.org/wiki/File:Landscape_(de_Neyn).webp"),
        )

        // When
        val actual = drawn(credit)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a site on www is named without it`() {
        // Given
        val credit = "Sounds from https://www.example.org/pack, under CC0 1.0"
        val expected = Drawn("Sounds from example.org, under CC0 1.0", listOf("example.org" to "https://www.example.org/pack", "CC0 1.0" to CC0))

        // When
        val actual = drawn(credit)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a licence's name inside an address is the address's alone`() {
        // Given
        val credit = "Licensed as https://spdx.org/licenses/GPL-3.0-or-later.html says"
        val expected = Drawn("Licensed as spdx.org says", listOf("spdx.org" to "https://spdx.org/licenses/GPL-3.0-or-later.html"))

        // When
        val actual = drawn(credit)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each licence a credit names opens its text`() {
        // Given
        val expected = listOf(CC_BY_3, CC_BY_4, "https://creativecommons.org/licenses/by-sa/4.0/legalcode", CC0, GPL_3)
        val credits = listOf(
            "“Goblin Head” by Delapouite (CC BY 3.0)",
            "under CC BY 4.0",
            "under the CC BY-SA 4.0 licence",
            "under CC0 1.0 (public domain)",
            "This adventure is licensed under GPL-3.0-or-later.",
        )

        // When
        val actual = credits.flatMap { credit -> drawn(credit).links.map { it.second } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a credit naming no address or licence is drawn as written with no link`() {
        // Given
        val credit = "This software is based in part on the work of the Independent JPEG Group."
        val expected = Drawn(credit, emptyList())

        // When
        val actual = drawn(credit)

        // Then
        assertEquals(expected, actual)
    }

    /** What a credit is drawn as: its words, and each link's words and the address it opens, in order. */
    private data class Drawn(val words: String, val links: List<Pair<String, String>>)

    private fun drawn(credit: String): Drawn = drawn(linked(credit, TextLinkStyles()))

    private fun drawn(text: AnnotatedString): Drawn = Drawn(
        text.text,
        text.getLinkAnnotations(0, text.length).map { text.text.substring(it.start, it.end) to (it.item as LinkAnnotation.Url).url },
    )

    private companion object {
        const val CC0 = "https://creativecommons.org/publicdomain/zero/1.0/legalcode"
        const val CC_BY_3 = "https://creativecommons.org/licenses/by/3.0/legalcode"
        const val CC_BY_4 = "https://creativecommons.org/licenses/by/4.0/legalcode"
        const val GPL_3 = "https://www.gnu.org/licenses/gpl-3.0-standalone.html"

        /** The SRD's attribution, worded as its licence asks, as the shipped rules write it. */
        const val SRD_ATTRIBUTION = "This work includes material from the System Reference Document 5.2 (\"SRD 5.2\") by " +
            "Wizards of the Coast LLC, available at https://www.dndbeyond.com/srd. The SRD 5.2 is licensed under the " +
            "Creative Commons Attribution 4.0 International License, available at " +
            "https://creativecommons.org/licenses/by/4.0/legalcode."
    }
}
