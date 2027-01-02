package com.yonatankarp.reroll.dnd.dice

import kotlin.test.Test
import kotlin.test.assertEquals

// A d20 roll that rolls a 1 again, as a halfling's Luck does, on dice that show the faces given in turn: what the roll
// came to, and the faces it left unrolled.

/** The roll with [edge] on d20s showing [faces] in turn, a 1 rolled again, and the faces it left. */
private fun rolledWithLuck(edge: Edge, vararg faces: Int): Pair<D20Rolled, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    return dice.d20Rolled(edge, rerollsAOne = true) to dice.left
}

class D20RerolledOneTest {
    @Test
    fun `a 1 is rolled again and the new face stands`() {
        // Given
        val expected = D20Rolled(face(14), setAside = null) to listOf(7)

        // When
        val actual = rolledWithLuck(Edge.None, 1, 14, 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second 1 stands`() {
        // Given
        val expected = D20Rolled(face(1), setAside = null) to listOf(20)

        // When
        val actual = rolledWithLuck(Edge.None, 1, 1, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 2 is not rolled again`() {
        // Given
        val expected = D20Rolled(face(2), setAside = null) to listOf(20)

        // When
        val actual = rolledWithLuck(Edge.None, 2, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with advantage a 1 on the first die is rolled again beside the second`() {
        // Given
        val expected = D20Rolled(face(14), setAside = face(9)) to listOf(7)

        // When
        val actual = rolledWithLuck(Edge.Advantage, 1, 9, 14, 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with disadvantage a 1 on the second die is rolled again beside the first`() {
        // Given
        val expected = D20Rolled(face(9), setAside = face(14)) to listOf(7)

        // When
        val actual = rolledWithLuck(Edge.Disadvantage, 9, 1, 14, 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with disadvantage only the first 1 is rolled again`() {
        // Given: the 14 in the place of one 1, and the other 1 left to count
        val expected = D20Rolled(face(1), setAside = face(14)) to listOf(20)

        // When
        val actual = rolledWithLuck(Edge.Disadvantage, 1, 1, 14, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with advantage and no 1 showing two dice are rolled`() {
        // Given
        val expected = D20Rolled(face(9), setAside = face(2)) to listOf(20)

        // When
        val actual = rolledWithLuck(Edge.Advantage, 2, 9, 20)

        // Then
        assertEquals(expected, actual)
    }
}
