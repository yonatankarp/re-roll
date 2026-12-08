package com.yonatankarp.reroll.dnd.spellcasting

import kotlin.test.Test
import kotlin.test.assertEquals

// The spell levels a caster still has a slot of, with four level 1 slots, three level 2 and two level 3 unless a test
// says otherwise.

private val CLERIC_AT_FIVE = slots(4, 3, 2)

/** The levels of [slots] left with [spent] of each level, as level to count, spent. */
private fun levelsLeft(slots: SpellSlots, vararg spent: Pair<Int, Int>): List<Int> {
    val counts = spent.toMap()
    return slots.levelsLeft { counts[it.value] ?: 0 }.map { it.value }
}

class SpellSlotsLeftTest {
    @Test
    fun `with nothing spent every level with slots is left, lowest first`() {
        // Given
        val expected = listOf(1, 2, 3)

        // When
        val actual = levelsLeft(CLERIC_AT_FIVE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the lowest level with every slot spent is not left`() {
        // Given
        val expected = listOf(2, 3)

        // When
        val actual = levelsLeft(CLERIC_AT_FIVE, 1 to 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a middle level with every slot spent is not left`() {
        // Given
        val expected = listOf(1, 3)

        // When
        val actual = levelsLeft(CLERIC_AT_FIVE, 2 to 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the highest level with every slot spent is not left`() {
        // Given
        val expected = listOf(1, 2)

        // When
        val actual = levelsLeft(CLERIC_AT_FIVE, 3 to 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level with one slot of several left is left`() {
        // Given
        val expected = listOf(1, 2, 3)

        // When
        val actual = levelsLeft(CLERIC_AT_FIVE, 1 to 3, 2 to 2, 3 to 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level of no slots is never left`() {
        // Given
        val expected = listOf(2)

        // When
        val actual = levelsLeft(slots(0, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a caster with no slots has no level left`() {
        // Given
        val expected = emptyList<Int>()

        // When
        val actual = levelsLeft(SpellSlots.None)

        // Then
        assertEquals(expected, actual)
    }
}
