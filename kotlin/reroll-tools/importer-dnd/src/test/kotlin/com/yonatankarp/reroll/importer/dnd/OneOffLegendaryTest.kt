package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// Legendary actions whose text holds what the general readers do not take.
class OneOffLegendaryTest {
    private val entries = OneOffEntries("legendary")
    private val readers = Readers(entries.answers("legendary-saves.json"), entries.answers("legendary-saves.json"))

    @Test
    fun `a save after a lead or an aside is read without them`() {
        // Given
        val names = listOf(
            "a save after a change of shape",
            "a change of shape before an unread effect",
            "a save with disadvantage for what the target holds",
            "a save only underwater",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLegendary(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points and going unseen read as on an action`() {
        // Given
        val names = listOf("temporary hit points for a friend", "going unseen")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLegendary(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage to the cursed and the held reads with whom it afflicts`() {
        // Given
        val names = listOf(
            "sleep for the cursed",
            "a short sleep for the cursed",
            "damage to the engulfed",
            "damage to the engulfed with nothing that engulfs",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLegendary(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hiding and a quake read with what they leave out`() {
        // Given
        val names = listOf("hiding then hurting", "a quake", "unknown")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLegendary(names, readers)

        // Then
        assertEquals(expected, actual)
    }
}
