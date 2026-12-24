package com.yonatankarp.reroll.importer.world

import kotlin.test.Test
import kotlin.test.assertEquals

// World entities drafted from a book's headings, over invented books, as the old importer drafted them.
class DraftWorldTest {
    private fun drafted(name: String): String {
        val case = WorldCases.case(name)
        return WorldCases.json(draftWorld(case.book, case.source, case.verdicts, case.taken, case.more, case.world))
    }

    // A file taken numbered past, a part's text kept and an entity's left out, an npc in its place and faction, an area
    // under its place, a deity in its pantheon with its marks taken off, an area with no place homeless, another book's
    // place drafted again and the book's own left alone.
    @Test
    fun `lore is named from its heading with its parts text and linked to what it sits in`() {
        // Given
        val name = "lore named from its headings, with its parts' text and what it sits in"
        val expected = WorldCases.recorded(name)

        // When
        val actual = drafted(name)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lore goes in the world plugin and rulings and a system's kinds in the book's`() {
        // Given
        val name = "lore in the world plugin, rulings and a system's kinds in the book's"
        val expected = WorldCases.recorded(name)

        // When
        val actual = drafted(name)

        // Then
        assertEquals(expected, actual)
    }

    // A kind in brackets, a variant's word, a price and a free one taken off; a kind no system names left out; a
    // bracket that is no price kept.
    @Test
    fun `a text kind's label is left out of its id and name`() {
        // Given
        val name = "a text kind's label left out of its id and name"
        val expected = WorldCases.recorded(name)

        // When
        val actual = drafted(name)

        // Then
        assertEquals(expected, actual)
    }
}
