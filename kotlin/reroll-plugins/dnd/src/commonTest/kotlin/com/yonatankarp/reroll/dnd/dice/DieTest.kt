package com.yonatankarp.reroll.dnd.dice

import kotlin.test.Test
import kotlin.test.assertEquals

class DieTest {
    // The sizes the shipped rules data names. A die added or dropped must change this list on purpose.
    @Test
    fun `the dice are the seven the rules roll and no other`() {
        // Given
        val expected = listOf(4, 6, 8, 10, 12, 20, 100)

        // When
        val actual = Die.entries.map { it.sides }

        // Then
        assertEquals(expected, actual)
    }
}
