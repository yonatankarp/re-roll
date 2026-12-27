package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// Reactions written as prose or as a split, not as a trigger and a response.
class OlderReactionsTest {
    @Test
    fun `a split splits the creature once when only large and twice when large or medium`() {
        // Given
        val entries = listOf("large split", "large or medium split", "split that does not split")
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `older prose reads a split damage sent back and a step away`() {
        // Given
        val entries = listOf("older split", "older split with a leading space", "older damage sent back", "older step away")
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `older prose it cannot read reads nothing`() {
        // Given
        val entries = listOf("older damage sent back unread", "older prose unread")
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }
}
