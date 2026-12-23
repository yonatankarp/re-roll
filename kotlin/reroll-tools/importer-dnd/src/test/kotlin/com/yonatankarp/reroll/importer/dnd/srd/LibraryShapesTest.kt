package com.yonatankarp.reroll.importer.dnd.srd

import com.yonatankarp.reroll.importer.library.LibraryEntry
import com.yonatankarp.reroll.importer.library.LibraryKind
import kotlin.test.Test
import kotlin.test.assertEquals

// The check for a library read badly from a book's pages: each shape it looks for is found where a section has it.
class LibraryShapesTest {
    @Test
    fun `a table set as paragraphs of a few words is found`() {
        // Given
        val text = "### Coins\n\nCoin\n\nValue\n\nCopper\n\n1 CP\n"
        val expected = setOf(LibraryShape.TableAsWords)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paragraph cut off from the one it goes on from is found`() {
        // Given
        val text = "### Resting\n\nA Short Rest lasts at least\n\nan hour, as the rules say.\n"
        val expected = setOf(LibraryShape.CutParagraph)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run-in heading left unmarked is found`() {
        // Given
        val text = "### Cover\n\nHalf Cover. A target has half cover if an obstacle blocks at least half of it.\n"
        val expected = setOf(LibraryShape.UnmarkedRunIn)

        // When
        val actual = shapesOf(text, LibraryKind.Rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster's abilities read across the columns are found`() {
        // Given
        val text = "### Wolf\n\n*Medium Beast, Unaligned*\n\nStr 12 +1 +1 Int 3 −4 −4\n\nDex 15 +2 +2 Wis 12 +1 +1\n"
        val expected = setOf(LibraryShape.AbilitiesInterleaved)

        // When
        val actual = shapesOf(text, LibraryKind.Monster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table of abilities out of their order is found`() {
        // Given
        val rows = listOf("Str", "Int", "Dex", "Wis", "Con", "Cha").joinToString("\n") { "| $it | 10 | +0 | +0 |" }
        val text = "### Wolf\n\n$ABILITY_HEADER\n|---|---|---|---|\n$rows\n"
        val expected = setOf(LibraryShape.AbilitiesInterleaved)

        // When
        val actual = shapesOf(text, LibraryKind.Monster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a path two sections have is found`() {
        // Given
        val entries = listOf(
            LibraryEntry(listOf("Classes", "Level 1: Spellcasting"), "", "0001-a.md", 10, LibraryKind.Rules),
            LibraryEntry(listOf("Classes", "Level 1: Spellcasting"), "", "0002-b.md", 10, LibraryKind.Rules),
            LibraryEntry(listOf("Classes", "Bard", "Level 1: Spellcasting"), "", "0003-c.md", 10, LibraryKind.Rules),
        )
        val expected = listOf(listOf("Classes", "Level 1: Spellcasting"))

        // When
        val actual = repeatedPaths(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section read well has no shape`() {
        // Given
        val rows = ABILITIES.joinToString("\n") { "| $it | 10 | +0 | +0 |" }
        val text = "### Wolf\n\n*Medium Beast, Unaligned*\n\n***Pack Tactics.*** The wolf has Advantage.\n\n" +
            "| Coin | Value |\n|---|---|\n| Copper | 1 CP |\n\n$ABILITY_HEADER\n|---|---|---|---|\n$rows\n"
        val expected = emptySet<LibraryShape>()

        // When
        val actual = shapesOf(text, LibraryKind.Monster)

        // Then
        assertEquals(expected, actual)
    }
}
