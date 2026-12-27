package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import kotlin.test.Test
import kotlin.test.assertEquals

private const val WARRIORS = "{ monster: 'srd52:monster/goblin-warrior', count: 2 }"

// An encounter's `lair` is whose lair it is fought in: true for the one legendary creature it fields, the id of a
// monster it fields, or false for no one's. An id it does not field, or anything else, is refused.

/** The lair of the encounter fielding two goblin warriors with [lair] written. */
private fun lairOf(lair: String): List<DndEncounter.Lair?> =
    fighting("{ id: e, monsters: [$WARRIORS], lair: $lair }").parts().encounters.map { it.lair }

class EncounterLairReadTest {
    @Test
    fun `a lair written true is the lair of the one legendary creature the encounter fields`() {
        // Given
        val expected = listOf(DndEncounter.Lair.OfItsLegend)

        // When
        val actual = lairOf("true")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lair written as a monster it fields is that monster's`() {
        // Given
        val expected = listOf(DndEncounter.Lair.Of(GOBLIN_WARRIOR))

        // When
        val actual = lairOf("'srd52:monster/goblin-warrior'")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lair written false is no one's`() {
        // Given
        val expected = listOf<DndEncounter.Lair?>(null)

        // When
        val actual = lairOf("false")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lair of a monster the encounter does not field is refused`() {
        // Given
        val expected = listOf("0.lair: not written in any way allowed here")

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIORS], lair: 'srd52:monster/adult-red-dragon' }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lair written as a number is refused`() {
        // Given
        val expected = listOf("0.lair: expected text, found a number")

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIORS], lair: 3 }").told()

        // Then
        assertEquals(expected, actual)
    }
}
