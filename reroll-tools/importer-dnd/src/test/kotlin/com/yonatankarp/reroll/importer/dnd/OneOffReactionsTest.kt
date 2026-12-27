package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// Reactions no general reader takes, read from their own wording.
class OneOffReactionsTest {
    private val entries = OneOffEntries("reactions")

    @Test
    fun `a reaction to a shape-shift has no combat use`() {
        // Given
        val names = listOf("shape-shift")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLabelled(names, ::oneOffReaction)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hit points regained when a spell is cast near it read with its uses`() {
        // Given
        val names = listOf("spell allergy", "spell allergy with nothing after", "unknown")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLabelled(names, ::oneOffReaction)

        // Then
        assertEquals(expected, actual)
    }
}
