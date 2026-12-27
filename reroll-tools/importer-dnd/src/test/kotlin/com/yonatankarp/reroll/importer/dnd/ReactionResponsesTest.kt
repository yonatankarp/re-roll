package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// What a reaction does, read from its Response's sentences.
class ReactionResponsesTest {
    @Test
    fun `a response's clauses each read as an effect`() {
        // Given
        val entries = listOf(
            "disadvantage and advantage",
            "other half",
            "reduced damage",
            "triggering creature takes damage after effects",
            "unread sentence",
        )
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a response that moves and attacks reaches as far as its trigger`() {
        // Given
        val entries = listOf("bloodied creature damaged", "enemy enters")
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a response with a part it cannot read in full reads nothing`() {
        // Given
        val entries = listOf(
            "only disadvantage",
            "reduced damage unread",
            "triggering creature takes an unknown type",
            "nothing read",
        )
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lead read before a save is the response and the save is left out`() {
        // Given
        val entries = listOf("lead before a save")
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose failure makes the attack miss negates the hit`() {
        // Given
        val entries = listOf("attack misses", "attack misses and nothing more", "attack misses with an unknown ability")
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save the save reader reads keeps what the reader leaves unsaid`() {
        // Given
        val entries = listOf("unread lead before a save", "pushed", "pushed with a push read", "kept size limit")
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon stuck to the bearer grapples its wielder`() {
        // Given
        val entries = listOf("stuck weapon", "stuck weapon with no failure")
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save the save reader cannot read reads nothing`() {
        // Given
        val entries = listOf("save not read", "save read as an attack")
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save aimed back reaches at least as far as its trigger`() {
        // Given
        val entries = listOf("pushed", "pushed with a push read", "touch save from very near", "save aimed at self")
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }
}
