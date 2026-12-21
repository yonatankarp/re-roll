package com.yonatankarp.reroll.importer.library

import kotlin.test.Test
import kotlin.test.assertEquals

// A section's kind read from its path and body, with no rule system's word on it.
class KindsTest {
    private val noSystem: (String) -> LibraryKind? = { null }

    @Test
    fun `a section's own heading tells its kind before its parents do`() {
        // Given
        val expected = LibraryKind.Location

        // When
        val actual = kindOf(listOf("Villains of the Wastes", "The Old Tower"), "text", noSystem)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the last three headings of the path are read`() {
        // Given
        val expected = listOf(LibraryKind.Other, LibraryKind.Npc)

        // When
        val actual = listOf(
            kindOf(listOf("Villains", "Ash Roads", "Grey Hills", "The Old Mill"), "text", noSystem),
            kindOf(listOf("Ash Roads", "Grey Hills", "Villains", "The Old Mill"), "text", noSystem),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section whose path tells nothing is an adventure where it holds a read-aloud box and other otherwise`() {
        // Given
        val expected = listOf(LibraryKind.Adventure, LibraryKind.Other)

        // When
        val actual = listOf("text\n> Grey flakes", "text").map { kindOf(listOf("Ash Roads", "The Old Mill"), it, noSystem) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rule system's word on a section comes first`() {
        // Given
        val expected = LibraryKind.Monster

        // When
        val actual = kindOf(listOf("Villains"), "> read aloud", { LibraryKind.Monster })

        // Then
        assertEquals(expected, actual)
    }
}
