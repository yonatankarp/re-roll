package com.yonatankarp.reroll.dnd.dice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The fake is trusted by every scripted test, so what it refuses is pinned too.
class ScriptedDiceTest {
    @Test
    fun `shows the lowest and highest face of a die`() {
        // Given
        val dice = ScriptedDice(listOf(1, 6))
        val expected = listOf(1, 6)

        // When
        val actual = listOf(dice.roll(6), dice.roll(6))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `refuses a face the die does not have`() {
        // Given
        val faces = listOf(0, 7, -1)
        val expected = listOf("A d6 can't show 0", "A d6 can't show 7", "A d6 can't show -1")

        // When
        val actual = faces.map { face ->
            assertFailsWith<IllegalArgumentException> { ScriptedDice(listOf(face)).roll(6) }.message
        }

        // Then
        assertEquals<List<String?>>(expected, actual)
    }
}
